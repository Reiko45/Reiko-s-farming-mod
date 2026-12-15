package io.github.reiko45.reikosfarming.pottery;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's on a Pottery Kiln's shelves, and its fire.
 *
 * <p>The kiln has {@link #SHELVES} shelves, each holding up to {@link #PER_SHELF} of one thing a {@link FiringRecipe} fires. While
 * anything on them is unfired it burns fuel from its firebox (any furnace fuel, burning twice as fast as in a furnace, since a
 * kiln burns hot), and each shelf fires through in its recipe's time, all of a shelf at once. Charcoal burns hotter still and
 * fires {@code charcoalStoveBonus} faster. Fired pieces stay on their shelf until they're taken out.
 */
public class PotteryKilnBlockEntity extends BlockEntity {
    public static final int SHELVES = 6;
    public static final int PER_SHELF = 4;
    /** The firebox slot. */
    public static final int FUEL = SHELVES;
    /** A shelf's progress when what's on it is fired. */
    private static final int FIRED = -1;

    private final ItemStackHandler items = new ItemStackHandler(SHELVES + 1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < SHELVES ? PER_SHELF : 64;
        }
    };
    private final RecipeManager.CachedCheck<SingleRecipeInput, FiringRecipe> recipes = RecipeManager.createCheck(Pottery.FIRING_TYPE.get());
    /** How long each shelf has fired, in ticks, or {@link #FIRED}. */
    private final int[] progress = new int[SHELVES];
    /** Ticks the fuel burning now has left. */
    private int burnLeft;
    /** Ticks the fuel burning now has burned, for charcoal's bonus. */
    private int burned;
    /** Whether the fuel burning now is charcoal. */
    private boolean hotFuel;

    private final IItemHandler top = new AutomationHandler(Direction.UP);
    private final IItemHandler side = new AutomationHandler(Direction.NORTH);
    private final IItemHandler bottom = new AutomationHandler(Direction.DOWN);

    public PotteryKilnBlockEntity(BlockPos pos, BlockState state) {
        super(Pottery.POTTERY_KILN_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put things to fire in from above, fuel in from the sides, and take what's fired out from below. */
    public IItemHandler getItemHandler(@Nullable Direction face) {
        if (face == Direction.UP) {
            return top;
        }
        return face == Direction.DOWN ? bottom : side;
    }

    public static double speed() {
        return Config.SPEC.isLoaded() ? Config.POTTERY_KILN_SPEED.get() : Config.POTTERY_KILN_SPEED.getDefault();
    }

    /** How long {@code recipe} takes to fire at the configured speed, in ticks. */
    public static int firingTime(FiringRecipe recipe) {
        return Math.max(1, (int) Math.round(recipe.time() / speed()));
    }

    public boolean isLit() {
        return burnLeft > 0;
    }

    public ItemStack getShelf(int shelf) {
        return items.getStackInSlot(shelf);
    }

    public ItemStack getFuel() {
        return items.getStackInSlot(FUEL);
    }

    public boolean isFired(int shelf) {
        return !getShelf(shelf).isEmpty() && progress[shelf] == FIRED;
    }

    /** The recipe that fires {@code stack}, if there is one. */
    public Optional<RecipeHolder<FiringRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Whether the kiln fires {@code stack}. */
    public boolean isFireable(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Whether {@code stack} burns in the firebox (and isn't something to fire). Fuel that leaves something behind, like a lava
     * bucket, doesn't: the firebox has nowhere to put the bucket.
     */
    public boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.getBurnTime(RecipeType.SMELTING) > 0 && !stack.hasCraftingRemainingItem() && !isFireable(stack);
    }

    /** The shelf {@code stack} would go on: one with the same thing, not yet fired or firing, with room; else an empty one. */
    private int shelfFor(ItemStack stack) {
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            ItemStack on = getShelf(shelf);
            if (!on.isEmpty() && progress[shelf] == 0 && on.getCount() < PER_SHELF && ItemStack.isSameItemSameComponents(on, stack)) {
                return shelf;
            }
        }
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (getShelf(shelf).isEmpty()) {
                return shelf;
            }
        }
        return -1;
    }

    /**
     * Puts one of {@code stack} on a shelf, or as many as fit if {@code all}, if the kiln fires it. Doesn't change {@code stack}:
     * returns how many were taken.
     */
    public int addWare(ItemStack stack, boolean all) {
        if (!isFireable(stack)) {
            return 0;
        }
        int wanted = all ? stack.getCount() : 1;
        int taken = 0;
        while (taken < wanted) {
            int shelf = shelfFor(stack);
            if (shelf < 0) {
                break;
            }
            ItemStack on = getShelf(shelf);
            int put = Math.min(wanted - taken, PER_SHELF - on.getCount());
            items.setStackInSlot(shelf, stack.copyWithCount(on.getCount() + put));
            progress[shelf] = 0;
            taken += put;
        }
        if (taken > 0) {
            changed();
        }
        return taken;
    }

    /** Puts as much of {@code stack} in the firebox as fits, if it's fuel. Doesn't change {@code stack}: returns how many were taken. */
    public int addFuel(ItemStack stack) {
        if (!isFuel(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(FUEL, stack.copy(), false);
        int taken = stack.getCount() - left.getCount();
        if (taken > 0) {
            changed();
        }
        return taken;
    }

    /** Takes everything that's fired off the shelves. */
    public List<ItemStack> takeFired() {
        List<ItemStack> taken = new ArrayList<>();
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (isFired(shelf)) {
                taken.add(getShelf(shelf).copy());
                items.setStackInSlot(shelf, ItemStack.EMPTY);
                progress[shelf] = 0;
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Takes everything off the shelves, fired or not; what was firing will start over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (!getShelf(shelf).isEmpty()) {
                taken.add(getShelf(shelf).copy());
                items.setStackInSlot(shelf, ItemStack.EMPTY);
            }
            progress[shelf] = 0;
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** How many pieces are on the shelves waiting to be fired. */
    public int unfiredCount() {
        int count = 0;
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (!getShelf(shelf).isEmpty() && progress[shelf] != FIRED) {
                count += getShelf(shelf).getCount();
            }
        }
        return count;
    }

    /** How many fired pieces are waiting to be taken out. */
    public int firedCount() {
        int count = 0;
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (isFired(shelf)) {
                count += getShelf(shelf).getCount();
            }
        }
        return count;
    }

    /** How far the firing has come, from 0 to 1: the least fired of the unfired shelves. 1 if nothing's waiting. */
    public float progressFraction() {
        float least = 1.0F;
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            if (getShelf(shelf).isEmpty() || progress[shelf] == FIRED) {
                continue;
            }
            Optional<RecipeHolder<FiringRecipe>> recipe = recipeFor(getShelf(shelf));
            if (recipe.isPresent()) {
                least = Math.min(least, Math.min(1.0F, (float) progress[shelf] / firingTime(recipe.get().value())));
            }
        }
        return least;
    }

    // --- Firing

    public static void serverTick(Level level, BlockPos pos, BlockState state, PotteryKilnBlockEntity kiln) {
        kiln.tick();
    }

    /** One tick: lights fresh fuel if there's anything to fire, and fires every shelf a tick further while it burns. */
    public void tick() {
        if (level == null) {
            return;
        }
        boolean waiting = unfiredCount() > 0;
        if (burnLeft <= 0 && waiting) {
            light();
        }
        if (burnLeft > 0) {
            burnLeft--;
            burned++;
            int heat = 1 + (hotFuel ? HotFires.extra(burned, 1, HotFires.stoveBonus()) : 0);
            if (waiting) {
                fire(heat);
            }
            setChanged();
        }
        setLit(burnLeft > 0);
    }

    /** Takes one fuel from the firebox and lights it. */
    private void light() {
        ItemStack fuel = getFuel();
        int burnTime = fuel.isEmpty() ? 0 : fuel.getBurnTime(RecipeType.SMELTING);
        if (burnTime <= 0) {
            return;
        }
        burnLeft = Math.max(1, burnTime / 2);
        burned = 0;
        hotFuel = HotFires.isHotFuel(fuel);
        items.setStackInSlot(FUEL, fuel.copyWithCount(fuel.getCount() - 1));
        changed();
    }

    /** Fires every unfired shelf {@code ticks} further; a shelf that has had its time turns into what it fires into. */
    public void fire(int ticks) {
        if (level == null) {
            return;
        }
        boolean any = false;
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            ItemStack on = getShelf(shelf);
            if (on.isEmpty() || progress[shelf] == FIRED) {
                continue;
            }
            Optional<RecipeHolder<FiringRecipe>> recipe = recipeFor(on);
            if (recipe.isEmpty()) {
                continue;
            }
            progress[shelf] += ticks;
            if (progress[shelf] >= firingTime(recipe.get().value())) {
                ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(on), level.registryAccess());
                items.setStackInSlot(shelf, result.copyWithCount(result.getCount() * on.getCount()));
                progress[shelf] = FIRED;
                any = true;
            }
        }
        if (any) {
            changed();
        }
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(PotteryKilnBlock.LIT) && state.getValue(PotteryKilnBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(PotteryKilnBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    /** Everything that drops when it's broken. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                contents.add(items.getStackInSlot(slot));
            }
        }
        return contents;
    }

    /** Saves (which also updates comparators). */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putIntArray("Progress", progress);
        tag.putInt("BurnLeft", burnLeft);
        tag.putInt("Burned", burned);
        tag.putBoolean("HotFuel", hotFuel);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        int[] saved = tag.getIntArray("Progress");
        Arrays.fill(progress, 0);
        System.arraycopy(saved, 0, progress, 0, Math.min(saved.length, SHELVES));
        burnLeft = tag.getInt("BurnLeft");
        burned = tag.getInt("Burned");
        hotFuel = tag.getBoolean("HotFuel");
    }

    /** From above: things to fire onto the shelves. From the sides: fuel. From below: only what's fired comes out. */
    private final class AutomationHandler implements IItemHandler {
        private final Direction face;

        AutomationHandler(Direction face) {
            this.face = face;
        }

        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || face == Direction.DOWN) {
                return stack;
            }
            if (slot == FUEL) {
                return face == Direction.UP || !isFuel(stack) ? stack : items.insertItem(FUEL, stack, simulate);
            }
            if (face != Direction.UP || !isFireable(stack)) {
                return stack;
            }
            ItemStack on = getShelf(slot);
            boolean fits = on.isEmpty() || progress[slot] == 0 && ItemStack.isSameItemSameComponents(on, stack);
            if (!fits) {
                return stack;
            }
            int put = Math.min(stack.getCount(), PER_SHELF - on.getCount());
            if (put <= 0) {
                return stack;
            }
            if (!simulate) {
                items.setStackInSlot(slot, stack.copyWithCount(on.getCount() + put));
                progress[slot] = 0;
                changed();
            }
            return stack.copyWithCount(stack.getCount() - put);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (face != Direction.DOWN || slot >= SHELVES || !isFired(slot)) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = items.extractItem(slot, amount, simulate);
            if (!simulate && !taken.isEmpty()) {
                if (getShelf(slot).isEmpty()) {
                    progress[slot] = 0;
                }
                changed();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FUEL ? isFuel(stack) : isFireable(stack);
        }
    }
}
