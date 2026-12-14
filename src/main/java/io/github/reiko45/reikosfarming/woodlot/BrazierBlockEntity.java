package io.github.reiko45.reikosfarming.woodlot;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The charcoal in a Charcoal Brazier. Lit, it burns one piece at a time, {@code brazierBurnTime} ticks for a charcoal (longer
 * for fuels that burn longer in a furnace, such as a block of charcoal), and goes out when the last has burned away.
 */
public class BrazierBlockEntity extends BlockEntity {
    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return capacity();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updateLook();
        }
    };
    /** Ticks left of the piece burning now. */
    private int burnLeft;

    public BrazierBlockEntity(BlockPos pos, BlockState state) {
        super(Woodlot.BRAZIER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put charcoal in. */
    public IItemHandler getItemHandler() {
        return fuel;
    }

    public static int capacity() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.BRAZIER_CAPACITY.get() : Config.BRAZIER_CAPACITY.getDefault());
    }

    /** Whether {@code stack} burns in a brazier: charcoal ({@code #reikosfarming:brazier_fuels}). */
    public static boolean isFuel(ItemStack stack) {
        return stack.is(Woodlot.BRAZIER_FUELS);
    }

    /** How long one of {@code stack} burns in a brazier: {@code brazierBurnTime} for a charcoal, in step with furnace burn times. */
    public static int burnTimeOf(ItemStack stack) {
        int perCharcoal = Math.max(1, Config.SPEC.isLoaded() ? Config.BRAZIER_BURN_TIME.get() : Config.BRAZIER_BURN_TIME.getDefault());
        int furnace = stack.getBurnTime(RecipeType.SMELTING);
        return furnace <= 0 ? perCharcoal : Math.max(1, (int) ((long) perCharcoal * furnace / CHARCOAL_FURNACE_TIME));
    }

    /** How long a charcoal burns in a furnace. */
    private static final int CHARCOAL_FURNACE_TIME = 1600;

    public ItemStack getFuel() {
        return fuel.getStackInSlot(0);
    }

    public int getBurnLeft() {
        return burnLeft;
    }

    public boolean isLit() {
        BlockState state = getBlockState();
        return state.hasProperty(BrazierBlock.LIT) && state.getValue(BrazierBlock.LIT);
    }

    /** Whether there's anything to burn: a piece half burned, or charcoal. */
    public boolean hasFuel() {
        return burnLeft > 0 || !getFuel().isEmpty();
    }

    /** Ticks it will burn for on what it holds now. */
    public int timeLeft() {
        ItemStack held = getFuel();
        return burnLeft + (held.isEmpty() ? 0 : burnTimeOf(held) * held.getCount());
    }

    /** Puts as much of {@code stack} in as fits, if it's charcoal. Doesn't change {@code stack}: returns how many were taken. */
    public int addFuel(ItemStack stack) {
        if (!isFuel(stack)) {
            return 0;
        }
        ItemStack left = fuel.insertItem(0, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes out the charcoal that hasn't started burning. */
    public ItemStack takeFuel() {
        return fuel.extractItem(0, getFuel().getCount(), false);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BrazierBlockEntity brazier) {
        brazier.tick();
    }

    /** One tick: a lit brazier burns its charcoal down, starting the next piece when one burns away, and goes out when it's all gone. */
    public void tick() {
        if (level == null || !isLit()) {
            return;
        }
        if (burnLeft > 0) {
            burnLeft--;
            setChanged();
            if (burnLeft > 0) {
                return;
            }
        }
        ItemStack next = getFuel();
        if (next.isEmpty()) {
            setLit(false);
            return;
        }
        burnLeft = burnTimeOf(next);
        fuel.extractItem(0, 1, false);
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(BrazierBlock.LIT) && state.getValue(BrazierBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(BrazierBlock.LIT, lit).setValue(BrazierBlock.FILLED, hasFuel()), Block.UPDATE_ALL);
        }
    }

    /** Shows coals in the basket while there's any charcoal in it. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(BrazierBlock.FILLED) && state.getValue(BrazierBlock.FILLED) != hasFuel()) {
            level.setBlock(worldPosition, state.setValue(BrazierBlock.FILLED, hasFuel()), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Fuel", fuel.serializeNBT(registries));
        tag.putInt("BurnLeft", burnLeft);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel.deserializeNBT(registries, tag.getCompound("Fuel"));
        burnLeft = tag.getInt("BurnLeft");
    }
}
