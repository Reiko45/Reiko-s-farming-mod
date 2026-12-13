package io.github.reiko45.reikosfarming.vineyard;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The fruit in a Wine Press's tub and the juice under its spout. Each turn of the screw brings the
 * plate down; after {@code winePressTurns} turns it squeezes one batch of fruit (as many as its
 * {@link PressingRecipe} asks for) into juice, and the plate comes back up.
 */
public class WinePressBlockEntity extends BlockEntity {
    public static final int FRUIT = 0;
    public static final int JUICE = 1;

    private final RecipeManager.CachedCheck<SingleRecipeInput, PressingRecipe> recipes = RecipeManager.createCheck(Vineyard.PRESSING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == JUICE || canPress(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** Turns of the screw so far on this batch. */
    private int turns;

    public WinePressBlockEntity(BlockPos pos, BlockState state) {
        super(Vineyard.WINE_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put fruit in from any side and take juice out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getFruit() {
        return items.getStackInSlot(FRUIT);
    }

    public ItemStack getJuice() {
        return items.getStackInSlot(JUICE);
    }

    public int getTurns() {
        return turns;
    }

    /** The recipe that presses {@code stack}, if there is one. */
    public Optional<RecipeHolder<PressingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canPress(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Puts as much of {@code stack} in the tub as fits: fruit that presses, the same kind as what's
     * there. Doesn't change {@code stack}: returns how many were taken.
     */
    public int addFruit(ItemStack stack) {
        if (!canPress(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(FRUIT, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the juice from under the spout. */
    public ItemStack takeJuice() {
        return items.extractItem(JUICE, getJuice().getCount(), false);
    }

    /** Takes everything out: the juice, then the fruit. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {JUICE, FRUIT}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        setTurns(0);
        return taken;
    }

    /** What one turn of the screw did. */
    public enum Turn {
        /** No fruit that presses. */
        EMPTY,
        /** Not enough fruit for a batch yet. */
        NOT_ENOUGH,
        /** The juice under the spout has no room for another batch, or is a different juice. */
        FULL,
        /** The plate went down a notch. */
        TURNED,
        /** The plate reached the bottom and squeezed a batch into juice. */
        PRESSED
    }

    /** Turns the screw once: by hand, by a redstone pulse, or by someone jumping on the press. */
    public Turn turn() {
        ItemStack fruit = getFruit();
        Optional<RecipeHolder<PressingRecipe>> found = recipeFor(fruit);
        if (found.isEmpty()) {
            return Turn.EMPTY;
        }
        PressingRecipe recipe = found.get().value();
        if (fruit.getCount() < recipe.count()) {
            return Turn.NOT_ENOUGH;
        }
        // Silver or gold fruit gives silver or gold juice.
        ItemStack result = DrinkQuality.carry(fruit, recipe.assemble(new SingleRecipeInput(fruit), level.registryAccess()));
        if (!fits(result)) {
            return Turn.FULL;
        }
        if (turns + 1 < Math.max(1, Config.WINE_PRESS_TURNS.get())) {
            setTurns(turns + 1);
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 0.6F);
            return Turn.TURNED;
        }
        items.extractItem(FRUIT, recipe.count(), false);
        items.insertItem(JUICE, result, false);
        setTurns(0);
        level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fruit.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 10, 0.25, 0.05, 0.25, 0.05);
        }
        return Turn.PRESSED;
    }

    /** Whether {@code result} fits under the spout with the juice already there. */
    private boolean fits(ItemStack result) {
        ItemStack juice = getJuice();
        return juice.isEmpty()
                || ItemStack.isSameItemSameComponents(juice, result) && juice.getCount() + result.getCount() <= juice.getMaxStackSize();
    }

    private void setTurns(int value) {
        turns = value;
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(WinePressBlock.PRESS)) {
            return;
        }
        int stage = Mth.clamp(turns * (WinePressBlock.MAX_PRESS + 1) / Math.max(1, Config.WINE_PRESS_TURNS.get()), 0, WinePressBlock.MAX_PRESS);
        if (state.getValue(WinePressBlock.PRESS) != stage) {
            level.setBlock(worldPosition, state.setValue(WinePressBlock.PRESS, stage), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getFruit(), getJuice());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Turns", turns);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        turns = tag.getInt("Turns");
    }

    /** Fruit goes in, juice comes out; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == FRUIT ? items.insertItem(FRUIT, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == JUICE ? items.extractItem(JUICE, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FRUIT && items.isItemValid(FRUIT, stack);
        }
    }
}
