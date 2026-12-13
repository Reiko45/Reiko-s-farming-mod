package io.github.reiko45.reikosfarming.drinks;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The nine cubbies of a Bottle Rack, each holding one bottle laid down to age. A bottle that isn't gold yet gets one step better
 * (plain to silver, silver to gold) every {@code bottleRackAgingTime} ticks it lies there: twice as fast in the dark
 * ({@code caskCellarMaxLight}), and faster again in a root cellar. Each bottle keeps its own time, so a new one doesn't hold
 * the others back.
 */
public class BottleRackBlockEntity extends BlockEntity {
    public static final int SLOTS = 9;
    /** Cubbies in each row. */
    public static final int PER_ROW = 3;
    private static final int INTERVAL = 20;

    private final NonNullList<ItemStack> bottles = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Ticks each bottle has aged toward its next step, sped up in the dark and in a root cellar. */
    private final float[] progress = new float[SLOTS];
    private final IItemHandler itemHandler = new RackItemHandler();
    private int clock;

    public BottleRackBlockEntity(BlockPos pos, BlockState state) {
        super(Drinks.BOTTLE_RACK_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether {@code stack} goes in a Bottle Rack: a drink in {@code reikosfarming:rack_drinks}. */
    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Drinks.RACK_DRINKS);
    }

    /** Whether {@code stack} has aged as far as it goes: gold. */
    public static boolean isDone(ItemStack stack) {
        return CropQuality.get(stack) == Quality.GOLD;
    }

    public static int agingTime() {
        return Math.max(1, Config.BOTTLE_RACK_AGING_TIME.get());
    }

    /** What's in each cubby. Don't change the stacks. */
    public NonNullList<ItemStack> bottles() {
        return bottles;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** How far the bottle in {@code slot} is toward its next step, from 0 to 1 (1 once it's gold). */
    public float fraction(int slot) {
        ItemStack bottle = bottles.get(slot);
        if (bottle.isEmpty()) {
            return 0.0F;
        }
        return isDone(bottle) ? 1.0F : Math.min(1.0F, progress[slot] / agingTime());
    }

    public int count() {
        int count = 0;
        for (ItemStack bottle : bottles) {
            if (!bottle.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** Lays one of {@code stack} down in {@code slot}, if it's a rack drink and the cubby is empty. Returns whether it did. */
    public boolean add(int slot, ItemStack stack, boolean simulate) {
        if (!accepts(stack) || slot < 0 || slot >= SLOTS || !bottles.get(slot).isEmpty()) {
            return false;
        }
        if (!simulate) {
            bottles.set(slot, stack.copyWithCount(1));
            progress[slot] = 0.0F;
            changed();
        }
        return true;
    }

    /** Lays one of {@code stack} down in the first empty cubby. Returns the cubby, or -1 if it's full or doesn't take it. */
    public int addAnywhere(ItemStack stack, boolean simulate) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (add(slot, stack, simulate)) {
                return slot;
            }
        }
        return -1;
    }

    /** Takes the bottle out of {@code slot}: it, or empty. */
    public ItemStack take(int slot) {
        ItemStack bottle = bottles.get(slot);
        if (bottle.isEmpty()) {
            return ItemStack.EMPTY;
        }
        bottles.set(slot, ItemStack.EMPTY);
        progress[slot] = 0.0F;
        changed();
        return bottle;
    }

    // --- Ageing

    /** Whether it's dark enough here to count as a cellar. Daylight always counts as bright. */
    public boolean inCellar() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.CASK_CELLAR_MAX_LIGHT.get();
    }

    /** Whether the rack stands in a working root cellar. */
    public boolean inRootCellar() {
        return level != null && RootCellars.isInCellar(level, worldPosition);
    }

    /** How many times as fast bottles age here: twice in the dark, and faster again in a root cellar. */
    public double speed() {
        return level == null ? 1.0 : (inCellar() ? 2 : 1) * RootCellars.agingSpeed(level, worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BottleRackBlockEntity rack) {
        if (++rack.clock >= INTERVAL) {
            rack.clock = 0;
            rack.age(INTERVAL);
        }
    }

    /** Lets {@code ticks} pass: every bottle that isn't gold yet ages that long times {@link #speed}, and steps up once it has. */
    public void age(int ticks) {
        double speed = -1;
        boolean stepped = false;
        boolean aging = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack bottle = bottles.get(slot);
            if (bottle.isEmpty() || isDone(bottle)) {
                continue;
            }
            if (speed < 0) {
                speed = speed();
            }
            aging = true;
            progress[slot] += (float) (ticks * speed);
            if (progress[slot] >= agingTime()) {
                progress[slot] = 0.0F;
                bottles.set(slot, DrinkQuality.withQuality(bottle, DrinkQuality.raise(CropQuality.get(bottle))));
                stepped = true;
            }
        }
        if (stepped) {
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.2F);
                serverLevel.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                        worldPosition.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.0);
            }
            changed();
        } else if (aging) {
            setChanged();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, bottles, true, registries);
        int[] saved = new int[SLOTS];
        for (int slot = 0; slot < SLOTS; slot++) {
            saved[slot] = Math.round(progress[slot]);
        }
        tag.putIntArray("Progress", saved);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bottles.clear();
        ContainerHelper.loadAllItems(tag, bottles, registries);
        int[] saved = tag.getIntArray("Progress");
        for (int slot = 0; slot < SLOTS; slot++) {
            progress[slot] = slot < saved.length ? saved[slot] : 0.0F;
        }
    }

    /** Players nearby see the bottles in the rack. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, bottles, true, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers lay bottles down in empty cubbies and take out only the gold ones, which are done ageing. */
    private final class RackItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return bottles.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return add(slot, stack, simulate) ? stack.copyWithCount(stack.getCount() - 1) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack bottle = bottles.get(slot);
            if (amount <= 0 || !isDone(bottle)) {
                return ItemStack.EMPTY;
            }
            return simulate ? bottle.copy() : take(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return accepts(stack);
        }
    }
}
