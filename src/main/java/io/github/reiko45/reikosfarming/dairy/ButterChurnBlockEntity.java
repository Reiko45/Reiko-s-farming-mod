package io.github.reiko45.reikosfarming.dairy;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The milk in a Butter Churn and how far it has been churned.
 *
 * <p>Each plunge of the dasher (a click, or a redstone pulse) churns the milk poured in first. After
 * its recipe's number of plunges ({@link ChurningRecipe#churns()}), it turns into butter, which
 * waits in the churn until someone takes it. The churn stops while the butter waiting is a full stack.
 * Creamy milk (silver or gold quality, from happy animals) churns into one or two more butter.
 */
public class ButterChurnBlockEntity extends MilkMachineBlockEntity {
    private final RecipeManager.CachedCheck<SingleRecipeInput, ChurningRecipe> recipes = RecipeManager.createCheck(Dairy.CHURNING_TYPE.get());
    /** Plunges so far on the milk poured in first. */
    private int plunges;

    public ButterChurnBlockEntity(BlockPos pos, BlockState state) {
        super(Dairy.BUTTER_CHURN_BLOCK_ENTITY.get(), pos, state);
    }

    /** The churning recipe for {@code stack}, if there is one. */
    public Optional<RecipeHolder<ChurningRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    @Override
    protected int outputLimit() {
        return 64;
    }

    /** Plunges so far on the milk being churned. */
    public int plunges() {
        return plunges;
    }

    /** How many plunges the milk being churned needs in all, or 0 with no milk. */
    public int plungesNeeded() {
        return recipeFor(firstMilk()).map(recipe -> recipe.value().churns()).orElse(0);
    }

    /** Whether the butter waiting has no room for the next batch, so churning has to wait. */
    public boolean isBlocked() {
        ItemStack milk = firstMilk();
        if (milk.isEmpty() || level == null) {
            return false;
        }
        return recipeFor(milk).map(recipe -> !outputFits(butterFrom(recipe.value(), milk))).orElse(false);
    }

    /**
     * One plunge of the dasher. On the last plunge the milk needs, it turns into butter, which is
     * added to what waits in the churn. Without milk, or without room for the butter, nothing
     * happens. Returns which of those it was.
     */
    public Result plunge() {
        ItemStack milk = firstMilk();
        if (milk.isEmpty() || level == null) {
            return Result.NO_MILK;
        }
        Optional<RecipeHolder<ChurningRecipe>> recipe = recipeFor(milk);
        if (recipe.isEmpty()) {
            // The recipe went away (a data pack took it out): give the milk back as it was.
            useFirstMilk();
            addLeftover(milk);
            plunges = 0;
            changed();
            return Result.NO_MILK;
        }
        ItemStack butter = butterFrom(recipe.get().value(), milk);
        if (!outputFits(butter)) {
            return Result.FULL;
        }
        toggleDasher();
        if (++plunges < recipe.get().value().churns()) {
            setChanged();
            return Result.CHURNING;
        }
        plunges = 0;
        useFirstMilk();
        addOutput(butter);
        changed();
        return Result.CHURNED;
    }

    /**
     * What {@code milk} churns into: the recipe's butter, and one more for each step of creaminess (silver quality milk
     * from a happy cow or goat gives one more, gold two more).
     */
    private ItemStack butterFrom(ChurningRecipe recipe, ItemStack milk) {
        ItemStack butter = recipe.assemble(new SingleRecipeInput(milk), level.registryAccess());
        butter.grow(AnimalCare.creaminess(milk));
        return butter;
    }

    /** Puts something back in the empties slot, or drops it if it won't fit. */
    private void addLeftover(ItemStack stack) {
        if (empties().isEmpty()) {
            slots.set(EMPTIES, stack);
        } else if (level != null) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5, stack);
        }
    }

    /** Moves the dasher up or down, to show the plunge. */
    private void toggleDasher() {
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.setBlock(worldPosition, state.cycle(ButterChurnBlock.PLUNGED), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void contentsChanged() {
        // The churn looks the same however much milk is in it; comparators update through setChanged.
    }

    /** What a plunge did. */
    public enum Result {
        /** Nothing to churn. */
        NO_MILK,
        /** The butter waiting is a full stack: take it out first. */
        FULL,
        /** Churned, but not done yet. */
        CHURNING,
        /** That was the last plunge: the milk turned into butter. */
        CHURNED
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Plunges", plunges);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plunges = Math.max(0, tag.getInt("Plunges"));
    }
}
