package io.github.reiko45.reikosfarming.fryer;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Fryer's pot of oil and the four things frying in it. Oil is poured in a bottle at a time (see {@link #pourOil}); over something
 * hot and lit below (see {@link Frying#FRYER_HEAT_SOURCES}) it heats up, and once it's hot (see {@link #isHot}) what's in it fries
 * by its {@link FryingRecipe}, each thing using a little of the oil. Out of the fire, the oil cools again.
 */
public class FryerBlockEntity extends CookSpotsBlockEntity<FryingRecipe> {
    /** What's left of the oil, in things it can still fry. */
    private int oil;
    /** How hot the oil is, from 0 (cold) to {@link #maxHeat}. */
    private int heat;

    private final IItemHandler handler = new OilAndSpotsHandler();

    public FryerBlockEntity(BlockPos pos, BlockState state) {
        super(Frying.FRYER_BLOCK_ENTITY.get(), pos, state, Frying.FRYING_TYPE.get());
    }

    // --- Oil

    /** Things a bottle of oil fries ({@code fryerFriesPerOil}); 0 means it never runs out. */
    public static int friesPerOil() {
        return Config.FRYER_FRIES_PER_OIL.get();
    }

    /** Things a full fryer fries before it runs dry. */
    public static int capacity() {
        return Math.max(1, Config.FRYER_OIL_CAPACITY.get()) * Math.max(1, friesPerOil());
    }

    /** Ticks of fire the oil takes to get hot ({@code fryerHeatUpTime}). */
    public static int maxHeat() {
        return Config.FRYER_HEAT_UP_TIME.get();
    }

    public static boolean isOil(ItemStack stack) {
        return stack.is(ModTags.Items.COOKING_OIL);
    }

    /** What's left of the oil, in things it can still fry. */
    public int oil() {
        return oil;
    }

    public int heat() {
        return heat;
    }

    /** Whether another bottle of oil fits. */
    public boolean hasRoomForOil() {
        return oil + Math.max(1, friesPerOil()) <= capacity();
    }

    /** Pours one bottle of {@code stack} in, if it's oil and there's room. Returns whether it went in. */
    public boolean pourOil(ItemStack stack) {
        if (!isOil(stack) || !hasRoomForOil()) {
            return false;
        }
        oil += Math.max(1, friesPerOil());
        showOil();
        setChanged();
        return true;
    }

    /** Sets what's left of the oil and how hot it is, as a test might. */
    public void setOil(int oil, int heat) {
        this.oil = Math.clamp(oil, 0, capacity());
        this.heat = Math.clamp(heat, 0, maxHeat());
        showOil();
        setChanged();
    }

    /** How full the pot looks, 0 to 4. */
    public int oilLevel() {
        if (oil <= 0) {
            return 0;
        }
        return Math.clamp((oil * FryerBlock.MAX_OIL + capacity() - 1) / capacity(), 1, FryerBlock.MAX_OIL);
    }

    /** Whether the oil is hot enough to fry in. */
    public boolean isHot() {
        return oil > 0 && heat >= maxHeat();
    }

    /** Whether something hot and lit is right below {@code pos} (see {@link Frying#FRYER_HEAT_SOURCES}). */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Frying.FRYER_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /** Whether there's a fire under it now. */
    public boolean isOverAFire() {
        return level != null && isHeated(level, worldPosition);
    }

    // --- Frying

    /** Called every tick on the server: the oil heats or cools, then what's in it fries. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, FryerBlockEntity fryer) {
        fryer.warm(1);
        CookSpotsBlockEntity.serverTick(level, pos, state, fryer);
    }

    /** {@code ticks} of the fire heating the oil (a Charcoal Brazier heats it faster), or of it cooling with no fire. */
    public void warm(int ticks) {
        if (level == null) {
            return;
        }
        int was = heat;
        if (oil > 0 && isOverAFire()) {
            heat = Math.min(maxHeat(), heat + HotFires.heat(level, worldPosition, 1, ticks));
        } else {
            heat = Math.max(0, heat - ticks);
        }
        if (heat != was) {
            setChanged();
        }
        showOil();
    }

    @Override
    public boolean isWorking() {
        return isHot() && isOverAFire();
    }

    @Override
    protected int heat(int ticks) {
        return level == null ? ticks : HotFires.heat(level, worldPosition, 1, ticks);
    }

    /** Each thing fried uses a little of the oil. */
    @Override
    protected void onCooked(int count) {
        if (friesPerOil() > 0) {
            oil = Math.max(0, oil - count);
            if (oil == 0) {
                heat = 0;
            }
            showOil();
        }
    }

    @Override
    protected void showWorking(boolean working) {
        showOil();
    }

    /** Shows on the block how full the pot is, and whether the oil is hot. */
    private void showOil() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(FryerBlock.OIL)) {
            return;
        }
        BlockState shown = state.setValue(FryerBlock.OIL, oilLevel()).setValue(FryerBlock.HOT, isHot());
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
    }

    // --- Hoppers and pipes

    /** The four spots, and a fifth slot that takes oil. */
    @Override
    public IItemHandler getItemHandler() {
        return handler;
    }

    private final class OilAndSpotsHandler implements IItemHandler {
        private static final int OIL_SLOT = SLOTS;

        private IItemHandler spots() {
            return FryerBlockEntity.super.getItemHandler();
        }

        @Override
        public int getSlots() {
            return SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == OIL_SLOT ? ItemStack.EMPTY : spots().getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != OIL_SLOT) {
                return spots().insertItem(slot, stack, simulate);
            }
            if (stack.isEmpty() || !isOil(stack) || !hasRoomForOil()) {
                return stack;
            }
            // Only oil with nothing left over goes in by hopper: a bottle would have nowhere to go.
            if (stack.hasCraftingRemainingItem()) {
                return stack;
            }
            if (!simulate) {
                pourOil(stack);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OIL_SLOT ? ItemStack.EMPTY : spots().extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == OIL_SLOT ? 1 : spots().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == OIL_SLOT ? isOil(stack) : spots().isItemValid(slot, stack);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Oil", oil);
        tag.putInt("Heat", heat);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        oil = Math.max(0, tag.getInt("Oil"));
        heat = Math.max(0, tag.getInt("Heat"));
    }
}
