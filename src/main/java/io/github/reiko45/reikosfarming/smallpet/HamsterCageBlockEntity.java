package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** A {@link HamsterCageBlock Hamster Cage}'s hamster, the seeds in its bowl, and how long the last one still lasts. */
public class HamsterCageBlockEntity extends BlockEntity {
    /** How many seeds go in the bowl. */
    public static final int SEEDS = 64;

    /** The hamster, or null. */
    @Nullable
    private CompoundTag hamster;
    private ItemStack seeds = ItemStack.EMPTY;
    /** Ticks it goes on running for on the last seed. */
    private int energy;
    private final IItemHandler handler = new SeedHandler();
    /** Client side: the hamster as it's drawn, and how far the wheel has turned, in radians. */
    @Nullable
    private HamsterEntity shown;
    private float turned;
    private float oldTurned;
    private float speed;

    public HamsterCageBlockEntity(BlockPos pos, BlockState state) {
        super(SmallPets.HAMSTER_CAGE_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    public boolean hasHamster() {
        return hamster != null;
    }

    /** The seeds in its bowl. Don't change the stack. */
    public ItemStack seeds() {
        return seeds;
    }

    /** Whether it's time for a run. */
    public boolean isAwake() {
        return level != null && level.isNight();
    }

    public boolean isRunning() {
        return getBlockState().getValue(HamsterCageBlock.RUNNING);
    }

    // --- In and out

    /** The hamster that's {@code stack} goes in. */
    public void putIn(ItemStack stack) {
        CompoundTag tag = KeptAnimal.on(stack);
        if (tag == null) {
            tag = new CompoundTag();
            tag.putString("id", EntityType.getKey(SmallPets.HAMSTER.get()).toString());
            tag.putBoolean("Trusting", true);
        }
        if (stack.has(DataComponents.CUSTOM_NAME) && level != null) {
            tag.putString("CustomName", Component.Serializer.toJson(stack.getHoverName(), level.registryAccess()));
        }
        hamster = tag;
        changed();
    }

    /** And out again. Nothing if there's none. */
    public ItemStack takeOut() {
        HamsterEntity out = level == null ? null : KeptAnimal.unpack(level, hamster, HamsterEntity.class);
        hamster = null;
        changed();
        return out == null ? ItemStack.EMPTY : out.asItem();
    }

    /** Puts as many of {@code stack} in the bowl as fit. Doesn't change {@code stack}: returns how many went in. */
    public int addSeeds(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(SmallPets.HAMSTER_GATHERS) || !seeds.isEmpty() && !ItemStack.isSameItemSameComponents(seeds, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), Math.min(SEEDS, stack.getMaxStackSize()) - seeds.getCount());
        if (taken > 0 && !simulate) {
            seeds = stack.copyWithCount(seeds.getCount() + taken);
            changed();
        }
        return Math.max(0, taken);
    }

    // --- Each tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, HamsterCageBlockEntity cage) {
        cage.pass(level, state);
    }

    /** One tick: at night, with something in it, it runs. */
    private void pass(Level level, BlockState state) {
        boolean run = false;
        if (hasHamster() && isAwake()) {
            if (energy <= 0 && !seeds.isEmpty()) {
                seeds = seeds.copyWithCount(seeds.getCount() - 1);
                energy = SmallPets.hamsterWheelTime();
                level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
            }
            if (energy > 0) {
                energy--;
                run = true;
                setChanged();
            }
        }
        if (run != state.getValue(HamsterCageBlock.RUNNING)) {
            level.setBlock(worldPosition, state.setValue(HamsterCageBlock.RUNNING, run), Block.UPDATE_ALL);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, HamsterCageBlockEntity cage) {
        boolean running = state.getValue(HamsterCageBlock.RUNNING);
        cage.speed += ((running ? 0.42F : 0.0F) - cage.speed) * (running ? 0.08F : 0.05F);
        cage.oldTurned = cage.turned;
        cage.turned += cage.speed;
        if (running && level.getGameTime() % 24L == 0L) {
            level.playLocalSound(pos, SmallPets.HAMSTER_WHEEL.get(), SoundSource.BLOCKS, 0.25F, 0.95F + level.random.nextFloat() * 0.1F, false);
        }
        HamsterEntity hamster = cage.shown();
        if (hamster != null) {
            hamster.poseCaged(!KeptAnimal.isNight(level));
            hamster.walkAnimation.update(running ? 1.1F : 0.0F, 0.4F);
        }
    }

    /** How far the wheel has gone round, in radians. Client side. */
    public float turned(float partialTick) {
        return oldTurned + (turned - oldTurned) * partialTick;
    }

    /** The hamster, for drawing it, or null. Client side. */
    @Nullable
    public HamsterEntity shown() {
        if (hamster == null) {
            shown = null;
        } else if (shown == null && level != null) {
            shown = KeptAnimal.unpack(level, hamster, HamsterEntity.class);
        }
        return shown;
    }

    /** The hamster and its seeds, where the cage was. */
    void spill() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        HamsterEntity out = KeptAnimal.unpack(server, hamster, HamsterEntity.class);
        if (out != null) {
            out.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.05, worldPosition.getZ() + 0.5, server.random.nextFloat() * 360.0F, 0.0F);
            out.setPersistenceRequired();
            server.addFreshEntity(out);
        }
        hamster = null;
        Containers.dropItemStack(server, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), seeds);
        seeds = ItemStack.EMPTY;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hamster != null) {
            tag.put("Hamster", hamster);
        }
        if (!seeds.isEmpty()) {
            tag.put("Seeds", seeds.save(registries));
        }
        tag.putInt("Energy", energy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hamster = tag.contains("Hamster") ? tag.getCompound("Hamster") : null;
        shown = null;
        seeds = tag.contains("Seeds") ? ItemStack.parseOptional(registries, tag.getCompound("Seeds")) : ItemStack.EMPTY;
        energy = tag.getInt("Energy");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers fill its bowl, and leave it at that. */
    private final class SeedHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return seeds;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = addSeeds(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return SEEDS;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(SmallPets.HAMSTER_GATHERS);
        }
    }
}
