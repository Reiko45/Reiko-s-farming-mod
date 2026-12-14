package io.github.reiko45.reikosfarming.dairy;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The milk in a Butter Churn and how far it has been churned.
 *
 * <p>Each plunge of the dasher (a click, or a redstone pulse) churns the milk poured in first. After
 * its recipe's number of plunges ({@link ChurningRecipe#churns()}), it turns into butter, which
 * waits in the churn until someone takes it. The churn stops while the butter waiting is a full stack.
 * Creamy milk (silver or gold quality, from happy animals) churns into one or two more butter.
 *
 * <p>Churning leaves buttermilk behind (its recipe's {@link ChurningRecipe#buttermilk()} bottles for each one churned), up
 * to {@code buttermilkCapacity} bottles; past that it runs off. A glass bottle draws one off. Hoppers and pipes see two more
 * slots than the other dairy machines: 3 takes glass bottles, which are filled at once while there's buttermilk, and 4 gives
 * the bottles of buttermilk.
 */
public class ButterChurnBlockEntity extends MilkMachineBlockEntity {
    private final RecipeManager.CachedCheck<SingleRecipeInput, ChurningRecipe> recipes = RecipeManager.createCheck(Dairy.CHURNING_TYPE.get());
    /** Plunges so far on the milk poured in first. */
    private int plunges;
    /** Bottles of buttermilk left in the churn. */
    private int buttermilk;
    /** Bottles of buttermilk a hopper filled, waiting to be taken out. */
    private ItemStack bottled = ItemStack.EMPTY;
    private final IItemHandler churnHandler = new ChurnItemHandler();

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
        addButtermilk(recipe.get().value().buttermilk());
        changed();
        return Result.CHURNED;
    }

    // --- Buttermilk

    /** Bottles of buttermilk in the churn. */
    public int buttermilk() {
        return buttermilk;
    }

    /** The most bottles of buttermilk a churn holds. */
    public static int buttermilkCapacity() {
        return Config.BUTTERMILK_CAPACITY.get();
    }

    /** Adds {@code bottles} of buttermilk, as much as there's room for: the rest runs off. */
    private void addButtermilk(int bottles) {
        buttermilk = Math.min(buttermilkCapacity(), buttermilk + Math.max(0, bottles));
    }

    /** Draws off a bottle of buttermilk, for a glass bottle: the bottle of buttermilk, or empty if there's none. */
    public ItemStack drawButtermilk() {
        if (buttermilk <= 0) {
            return ItemStack.EMPTY;
        }
        buttermilk--;
        changed();
        return new ItemStack(CulturedDairy.BUTTERMILK.get());
    }

    /** Bottles of buttermilk a hopper filled, waiting to be taken out. Don't change the stack. */
    public ItemStack bottled() {
        return bottled;
    }

    @Override
    public IItemHandler getItemHandler() {
        return churnHandler;
    }

    @Override
    public NonNullList<ItemStack> contents() {
        NonNullList<ItemStack> all = NonNullList.create();
        all.addAll(super.contents());
        all.add(bottled);
        return all;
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
        tag.putInt("Buttermilk", buttermilk);
        if (!bottled.isEmpty()) {
            tag.put("Bottled", bottled.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plunges = Math.max(0, tag.getInt("Plunges"));
        buttermilk = Math.max(0, tag.getInt("Buttermilk"));
        bottled = tag.contains("Bottled") ? ItemStack.parseOptional(registries, tag.getCompound("Bottled")) : ItemStack.EMPTY;
    }

    /**
     * The dairy machine's three slots (milk in, butter out, empties out), then 3: glass bottles in, filled with buttermilk as they
     * go in (only while there's buttermilk), and 4: the bottles of buttermilk out.
     */
    private final class ChurnItemHandler implements IItemHandler {
        private static final int BOTTLES_IN = 3;
        private static final int BUTTERMILK_OUT = 4;

        private IItemHandler base() {
            return ButterChurnBlockEntity.super.getItemHandler();
        }

        @Override
        public int getSlots() {
            return 5;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < BOTTLES_IN) {
                return base().getStackInSlot(slot);
            }
            return slot == BUTTERMILK_OUT ? bottled : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < BOTTLES_IN) {
                return base().insertItem(slot, stack, simulate);
            }
            if (slot != BOTTLES_IN || !stack.is(Items.GLASS_BOTTLE) || buttermilk <= 0) {
                return stack;
            }
            int room = bottled.isEmpty() ? CulturedDairy.BUTTERMILK.get().getDefaultMaxStackSize()
                    : bottled.getMaxStackSize() - bottled.getCount();
            int filled = Math.min(Math.min(stack.getCount(), buttermilk), room);
            if (filled <= 0) {
                return stack;
            }
            if (!simulate) {
                buttermilk -= filled;
                if (bottled.isEmpty()) {
                    bottled = new ItemStack(CulturedDairy.BUTTERMILK.get(), filled);
                } else {
                    bottled.grow(filled);
                }
                changed();
            }
            return stack.copyWithCount(stack.getCount() - filled);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < BOTTLES_IN) {
                return base().extractItem(slot, amount, simulate);
            }
            if (slot != BUTTERMILK_OUT || amount <= 0 || bottled.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int count = Math.min(amount, bottled.getCount());
            if (simulate) {
                return bottled.copyWithCount(count);
            }
            ItemStack taken = bottled.split(count);
            changed();
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < BOTTLES_IN ? base().getSlotLimit(slot) : 16;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < BOTTLES_IN ? base().isItemValid(slot, stack) : slot == BOTTLES_IN && stack.is(Items.GLASS_BOTTLE);
        }
    }
}
