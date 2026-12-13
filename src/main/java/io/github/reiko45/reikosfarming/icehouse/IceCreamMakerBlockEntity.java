package io.github.reiko45.reikosfarming.icehouse;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.MilkMachineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The milk, sugar and ice in an Ice Cream Maker, and how far the crank has turned.
 *
 * <p>Each turn of the crank (a click, or a redstone pulse) churns the milk poured in first. After its recipe's number of
 * turns ({@link IceCreamRecipe#turns()}) it uses up that bucket of milk, one sweetener and one block of ice (the maker's own,
 * or else one from an Ice Box right beside it) and makes the recipe's ice cream, which waits in the maker until someone takes
 * it. Creamy milk (silver or gold quality, from happy animals) makes one or two more.
 *
 * <p>Hoppers and pipes see five slots: 0 takes milk in, 1 gives the ice cream, 2 gives the empty buckets, 3 takes sugar in and
 * 4 takes ice in.
 */
public class IceCreamMakerBlockEntity extends MilkMachineBlockEntity {
    /** How much sugar the maker holds. */
    public static final int MAX_SWEETENER = 16;
    /** How many blocks of ice the maker holds itself. */
    public static final int MAX_ICE = 16;

    private final IItemHandler itemHandler = new MakerItemHandler();
    private ItemStack sweetener = ItemStack.EMPTY;
    /** Blocks of ice packed round the can. */
    private int ice;
    /** Turns of the crank so far on the milk poured in first. */
    private int turns;

    public IceCreamMakerBlockEntity(BlockPos pos, BlockState state) {
        super(IceHouse.ICE_CREAM_MAKER_BLOCK_ENTITY.get(), pos, state);
    }

    private List<RecipeHolder<IceCreamRecipe>> recipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(IceHouse.ICE_CREAM_TYPE.get());
    }

    /** The recipe for the milk poured in first and the sweetener in the maker, if they make anything. */
    public Optional<RecipeHolder<IceCreamRecipe>> recipe() {
        if (level == null || firstMilk().isEmpty() || sweetener.isEmpty()) {
            return Optional.empty();
        }
        return level.getRecipeManager().getRecipeFor(IceHouse.ICE_CREAM_TYPE.get(), new IceCreamRecipe.Input(firstMilk(), sweetener), level);
    }

    /** Milk: anything some ice cream recipe takes as its base. */
    @Override
    public boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && recipes().stream().anyMatch(recipe -> recipe.value().base().test(stack));
    }

    /** Whether {@code stack} sweetens some ice cream recipe, and fits with the sweetener already in. */
    public boolean acceptsSweetener(ItemStack stack) {
        if (stack.isEmpty() || (!sweetener.isEmpty() && !ItemStack.isSameItemSameComponents(sweetener, stack))) {
            return false;
        }
        return recipes().stream().anyMatch(recipe -> recipe.value().sweetener().test(stack));
    }

    @Override
    protected int outputLimit() {
        return 64;
    }

    @Override
    protected void contentsChanged() {
        // The maker looks the same however full it is; comparators update through setChanged.
    }

    @Override
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public ItemStack sweetener() {
        return sweetener;
    }

    /** Blocks of ice the maker holds itself. */
    public int ice() {
        return ice;
    }

    public int turns() {
        return turns;
    }

    /** Turns the milk being churned needs in all, or 0 when there's nothing to churn. */
    public int turnsNeeded() {
        return recipe().map(recipe -> recipe.value().turns()).orElse(0);
    }

    /** Adds as much of {@code stack} as fits as sweetener. Doesn't change {@code stack}: returns how many went in. */
    public int addSweetener(ItemStack stack, boolean simulate) {
        if (!acceptsSweetener(stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), MAX_SWEETENER - sweetener.getCount());
        if (taken > 0 && !simulate) {
            sweetener = stack.copyWithCount(sweetener.getCount() + taken);
            changed();
        }
        return Math.max(0, taken);
    }

    /** Packs in as much of {@code stack} as fits as ice. Doesn't change {@code stack}: returns how many went in. */
    public int addIce(ItemStack stack, boolean simulate) {
        int value = IceHouse.iceValue(stack);
        if (value <= 0) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), (MAX_ICE - ice) / value);
        if (taken > 0 && !simulate) {
            ice += taken * value;
            changed();
        }
        return Math.max(0, taken);
    }

    /** An Ice Box right beside the maker with ice in it, or null. */
    @Nullable
    public IceBoxBlockEntity iceBoxBeside() {
        if (level == null) {
            return null;
        }
        for (Direction side : Direction.values()) {
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof IceBoxBlockEntity box && box.ice() > 0) {
                return box;
            }
        }
        return null;
    }

    /** Whether there's a block of ice to use: the maker's own, or one in an Ice Box beside it. */
    public boolean hasIce() {
        return ice > 0 || iceBoxBeside() != null;
    }

    /**
     * One turn of the crank. On the last turn the milk needs, it uses up the milk, a sweetener and a block of ice and makes
     * ice cream, which is added to what waits in the maker. Returns what happened.
     */
    public Result crank() {
        if (level == null || firstMilk().isEmpty()) {
            return Result.NO_MILK;
        }
        if (sweetener.isEmpty()) {
            return Result.NO_SWEETENER;
        }
        Optional<RecipeHolder<IceCreamRecipe>> recipe = recipe();
        if (recipe.isEmpty()) {
            return Result.NO_RECIPE;
        }
        if (!hasIce()) {
            return Result.NO_ICE;
        }
        ItemStack made = madeFrom(recipe.get().value());
        if (!outputFits(made)) {
            return Result.FULL;
        }
        toggleCrank();
        if (++turns < recipe.get().value().turns()) {
            setChanged();
            return Result.TURNING;
        }
        turns = 0;
        useFirstMilk();
        sweetener.shrink(1);
        if (sweetener.isEmpty()) {
            sweetener = ItemStack.EMPTY;
        }
        if (ice > 0) {
            ice--;
        } else {
            IceBoxBlockEntity box = iceBoxBeside();
            if (box != null) {
                box.takeIce();
            }
        }
        addOutput(made);
        changed();
        return Result.MADE;
    }

    /** What the recipe makes, and one more for each step of creaminess of the milk (silver one more, gold two more). */
    private ItemStack madeFrom(IceCreamRecipe recipe) {
        ItemStack made = recipe.assemble(new IceCreamRecipe.Input(firstMilk(), sweetener), level.registryAccess());
        made.grow(AnimalCare.creaminess(firstMilk()));
        return made;
    }

    /** Turns the crank a quarter round, to show it moving. */
    private void toggleCrank() {
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.setBlock(worldPosition, state.cycle(IceCreamMakerBlock.CRANKED), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything inside, to drop when the maker is broken: the milk, ice cream and buckets, the sugar and the ice. */
    public List<ItemStack> allContents() {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack stack : contents()) {
            if (!stack.isEmpty()) {
                all.add(stack.copy());
            }
        }
        if (!sweetener.isEmpty()) {
            all.add(sweetener.copy());
        }
        if (ice > 0) {
            all.add(new ItemStack(Items.ICE, ice));
        }
        return all;
    }

    /** What a turn of the crank did. */
    public enum Result {
        /** No milk to churn. */
        NO_MILK,
        /** No sugar in. */
        NO_SWEETENER,
        /** The milk and the sweetener in don't make anything together. */
        NO_RECIPE,
        /** No ice: none in the maker, and no Ice Box beside it with any. */
        NO_ICE,
        /** The ice cream waiting is a full stack: take it out first. */
        FULL,
        /** Turned, but not done yet. */
        TURNING,
        /** That was the last turn: the milk froze into ice cream. */
        MADE
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sweetener.isEmpty()) {
            tag.put("Sweetener", sweetener.save(registries));
        }
        tag.putInt("IceBlocks", ice);
        tag.putInt("Turns", turns);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sweetener = tag.contains("Sweetener") ? ItemStack.parseOptional(registries, tag.getCompound("Sweetener")) : ItemStack.EMPTY;
        ice = Math.max(0, tag.getInt("IceBlocks"));
        turns = Math.max(0, tag.getInt("Turns"));
    }

    /** Slots 0 to 2 are the milk machine's (milk in, ice cream out, empty buckets out); 3 takes sugar in and 4 ice. */
    private final class MakerItemHandler implements IItemHandler {
        private final IItemHandler milk = IceCreamMakerBlockEntity.super.getItemHandler();

        @Override
        public int getSlots() {
            return 5;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return switch (slot) {
                case 0, 1, 2 -> milk.getStackInSlot(slot);
                case 3 -> sweetener;
                default -> ItemStack.EMPTY;
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < 3) {
                return milk.insertItem(slot, stack, simulate);
            }
            int taken = slot == 3 ? addSweetener(stack, simulate) : addIce(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < 3 ? milk.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < 3 ? milk.getSlotLimit(slot) : slot == 3 ? MAX_SWEETENER : 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < 3) {
                return milk.isItemValid(slot, stack);
            }
            return slot == 3 ? acceptsSweetener(stack) : IceHouse.iceValue(stack) > 0;
        }
    }
}
