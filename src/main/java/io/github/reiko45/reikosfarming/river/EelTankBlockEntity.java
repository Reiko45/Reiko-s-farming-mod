package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.shore.Shores;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** An Eel Tank's eel, the fish waiting for it to eat, and how much of its charge is left. */
public class EelTankBlockEntity extends BlockEntity {
    /** How many fish it holds. */
    public static final int FISH = 16;

    /** The eel, as its bucket keeps it, or null. */
    @Nullable
    private CompoundTag eel;
    private ItemStack fish = ItemStack.EMPTY;
    /** Ticks until it's flat. */
    private int charge;
    private int shownCharge;
    private final IItemHandler handler = new FishHandler();

    public EelTankBlockEntity(BlockPos pos, BlockState state) {
        super(RiverLife.EEL_TANK_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    public boolean hasEel() {
        return eel != null;
    }

    public boolean isCharged() {
        return hasEel() && charge > 0;
    }

    public int charge() {
        return charge;
    }

    /** The fish it hasn't eaten yet. Don't change the stack. */
    public ItemStack fish() {
        return fish;
    }

    int comparator() {
        return isCharged() ? Mth.clamp(Mth.ceil(15.0F * charge / RiverLife.eelTankTime()), 1, 15) : 0;
    }

    // --- The eel, and its dinner

    /** The eel in {@code bucket} goes in. */
    public void putIn(ItemStack bucket) {
        eel = bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        charge = 0;
        changed();
    }

    /** The eel comes out, in a bucket, as flat as it needs to be for that. */
    public ItemStack takeOut() {
        ItemStack bucket = new ItemStack(RiverLife.EEL_BUCKET.get());
        if (eel != null && !eel.isEmpty()) {
            eel.putByte("Charge", (byte) 0);
            bucket.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(eel));
        }
        eel = null;
        charge = 0;
        changed();
        return bucket;
    }

    /** Puts as many of {@code stack} in as fit. Doesn't change {@code stack}: returns how many went in. */
    public int addFish(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(Shores.FISH) || !fish.isEmpty() && !ItemStack.isSameItemSameComponents(fish, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), Math.min(FISH, stack.getMaxStackSize()) - fish.getCount());
        if (taken > 0 && !simulate) {
            fish = stack.copyWithCount(fish.getCount() + taken);
            changed();
        }
        return Math.max(0, taken);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EelTankBlockEntity tank) {
        tank.pass(1);
    }

    /** Lets {@code ticks} go by: the charge runs down, and with none left it eats a fish and has a full one again. */
    public void pass(int ticks) {
        if (!hasEel()) {
            return;
        }
        boolean was = isCharged();
        charge = Math.max(0, charge - ticks);
        if (charge == 0 && !fish.isEmpty()) {
            fish = fish.copyWithCount(fish.getCount() - 1);
            charge = RiverLife.eelTankTime();
            if (level instanceof ServerLevel server) {
                server.playSound(null, worldPosition, RiverLife.EEL_ZAP.get(), SoundSource.BLOCKS, 0.4F, 1.4F);
            }
        }
        if (was != isCharged()) {
            changed();
        } else if (shownCharge != comparator()) {
            shownCharge = comparator();
            if (level != null) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
        setChanged();
    }

    /** Lets the eel and the fish out where the tank was. */
    void spill() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (eel != null) {
            ElectricEelEntity out = RiverLife.ELECTRIC_EEL.get().create(server);
            if (out != null) {
                out.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 0.1, worldPosition.getZ() + 0.5, server.random.nextFloat() * 360.0F, 0.0F);
                out.loadFromBucketTag(eel);
                out.setCharge(0);
                out.setFromBucket(true);
                server.addFreshEntity(out);
            }
            eel = null;
        }
        if (!fish.isEmpty()) {
            Containers.dropItemStack(server, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), fish);
            fish = ItemStack.EMPTY;
        }
    }

    /** Shows in the block whether there's an eel in it and whether it's charged, and tells its neighbours. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        shownCharge = comparator();
        BlockState state = getBlockState();
        BlockState now = state.setValue(EelTankBlock.EEL, hasEel()).setValue(EelTankBlock.CHARGED, isCharged());
        if (now != state) {
            level.setBlock(worldPosition, now, Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (eel != null) {
            tag.put("Eel", eel);
        }
        if (!fish.isEmpty()) {
            tag.put("Fish", fish.save(registries));
        }
        tag.putInt("Charge", charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        eel = tag.contains("Eel") ? tag.getCompound("Eel") : null;
        fish = tag.contains("Fish") ? ItemStack.parseOptional(registries, tag.getCompound("Fish")) : ItemStack.EMPTY;
        charge = tag.getInt("Charge");
    }

    /** Hoppers put fish in; there's nothing for them to take out. */
    private final class FishHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return fish;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int taken = addFish(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return FISH;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Shores.FISH);
        }
    }
}
