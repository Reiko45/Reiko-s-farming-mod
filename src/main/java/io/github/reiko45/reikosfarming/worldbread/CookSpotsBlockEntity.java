package io.github.reiko45.reikosfarming.worldbread;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Four spots that each cook one thing by a recipe of {@code R}, while {@link #isWorking} says so: what the Griddle and the Bamboo
 * Steamer share. Something put on a spot cooks for its recipe's time, then waits there, done, until it's taken off. Hoppers and
 * pipes can put things on and take what's done off.
 */
public abstract class CookSpotsBlockEntity<R extends AbstractCookingRecipe> extends BlockEntity {
    /** How many things fit: one on each of four spots. */
    public static final int SLOTS = 4;
    /** Ticks between cooking steps. Each step adds this many ticks of cooking. */
    public static final int STEP = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** How long each spot's item takes to cook, in ticks; 0 when the spot is empty or its item is done. */
    private final int[] cookingTime = new int[SLOTS];
    private final int[] progress = new int[SLOTS];
    private final RecipeManager.CachedCheck<SingleRecipeInput, R> recipes;
    private final IItemHandler itemHandler = new SpotsItemHandler();
    private int clock;

    protected CookSpotsBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, RecipeType<R> recipeType) {
        super(type, pos, state);
        this.recipes = RecipeManager.createCheck(recipeType);
    }

    /** Whether it cooks right now: a fire under the griddle, steam under the steamer. */
    public abstract boolean isWorking();

    /** How many ticks of cooking {@code ticks} ticks are worth now (more over a Charcoal Brazier). */
    protected int heat(int ticks) {
        return ticks;
    }

    /** Called once {@code count} things have finished cooking together. */
    protected void onCooked(int count) {
    }

    /** Shows on the block whether it's cooking, for its steam or sizzle. */
    protected abstract void showWorking(boolean working);

    /** What's on each spot, cooked or not. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Whether the item on {@code slot} is done. */
    public boolean isCooked(int slot) {
        return !items.get(slot).isEmpty() && cookingTime[slot] == 0;
    }

    /** Whether the item on {@code slot} is still cooking. */
    public boolean isCooking(int slot) {
        return !items.get(slot).isEmpty() && cookingTime[slot] > 0;
    }

    /** How far along the item on {@code slot} is, from 0 to 1. */
    public float progressFraction(int slot) {
        if (items.get(slot).isEmpty()) {
            return 0.0F;
        }
        return cookingTime[slot] == 0 ? 1.0F : Math.min(1.0F, progress[slot] / (float) cookingTime[slot]);
    }

    /** How many things are still cooking. */
    public int cookingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isCooking(slot)) {
                count++;
            }
        }
        return count;
    }

    /** How many things are done and wait to be taken off. */
    public int cookedCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isCooked(slot)) {
                count++;
            }
        }
        return count;
    }

    /** Ticks of cooking left on the item that will take longest. */
    public int longestTimeLeft() {
        int longest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isCooking(slot)) {
                longest = Math.max(longest, cookingTime[slot] - progress[slot]);
            }
        }
        return longest;
    }

    /** The recipe that cooks {@code stack} here, if there is one. */
    public Optional<RecipeHolder<R>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack.copyWithCount(1)), level);
    }

    /** What one of {@code stack} cooks into here, or nothing if it doesn't. */
    public ItemStack cookedForm(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
        ItemStack result = recipeFor(stack).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        // Something that cooked into itself would never be done. Fries from russets come out silver.
        return result.is(stack.getItem()) ? ItemStack.EMPTY : io.github.reiko45.reikosfarming.potato.PotatoDishes.cooked(result, List.of(stack));
    }

    /** Whether {@code stack} cooks here. */
    public boolean canCook(ItemStack stack) {
        return !cookedForm(stack).isEmpty();
    }

    private int timeFor(ItemStack stack) {
        return Math.max(1, recipeFor(stack).map(recipe -> recipe.value().getCookingTime()).orElse(1));
    }

    /** The first empty spot, or -1 if every spot is taken. */
    public int freeSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /** Puts one of {@code stack} on the first empty spot, if it cooks here and there is room. Returns whether one was taken. */
    public boolean put(ItemStack stack) {
        int slot = freeSlot();
        if (slot < 0 || !canCook(stack)) {
            return false;
        }
        putOn(slot, stack);
        return true;
    }

    private void putOn(int slot, ItemStack stack) {
        items.set(slot, stack.copyWithCount(1));
        cookingTime[slot] = timeFor(stack);
        progress[slot] = 0;
        changed();
    }

    /** Takes off everything that's done and returns it. */
    public List<ItemStack> takeCooked() {
        return take(true);
    }

    /** Takes off everything, done or not, and returns it. */
    public List<ItemStack> takeAll() {
        return take(false);
    }

    private List<ItemStack> take(boolean onlyCooked) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty() && (!onlyCooked || isCooked(slot))) {
                taken.add(removeSlot(slot));
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    private ItemStack removeSlot(int slot) {
        ItemStack stack = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        cookingTime[slot] = 0;
        progress[slot] = 0;
        return stack;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CookSpotsBlockEntity<?> spots) {
        if (++spots.clock >= STEP) {
            spots.clock = 0;
            spots.cook(STEP);
        }
    }

    /** Cooks everything on the spots for {@code ticks} ticks, if it's working. Things that finish turn into what they cook into. */
    public void cook(int ticks) {
        if (level == null) {
            return;
        }
        boolean working = cookingCount() > 0 && isWorking();
        showWorking(working);
        if (!working) {
            return;
        }
        int heat = heat(ticks);
        int cooked = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isCooking(slot)) {
                continue;
            }
            progress[slot] += heat;
            if (progress[slot] >= cookingTime[slot]) {
                ItemStack stack = items.get(slot);
                ItemStack done = cookedForm(stack);
                // If the recipe is gone (a data pack took it away), the item stays as it is but counts as done.
                items.set(slot, done.isEmpty() ? stack : done);
                cookingTime[slot] = 0;
                progress[slot] = 0;
                cooked++;
            }
        }
        if (cooked > 0) {
            onCooked(cooked);
            changed();
        } else {
            setChanged();
        }
    }

    /** Saves (which also updates comparators), and tells players nearby so the block shows what's on it. */
    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, true, registries);
        tag.putIntArray("CookingTimes", cookingTime);
        tag.putIntArray("CookingProgress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] times = tag.getIntArray("CookingTimes");
        int[] done = tag.getIntArray("CookingProgress");
        for (int slot = 0; slot < SLOTS; slot++) {
            cookingTime[slot] = slot < times.length ? Math.max(0, times[slot]) : 0;
            progress[slot] = slot < done.length ? Math.max(0, done[slot]) : 0;
        }
    }

    /** Players nearby only need to know what's on the spots, to draw it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The four spots, one item each. Hoppers and pipes can put things on empty spots and take what's done off. */
    private final class SpotsItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !items.get(slot).isEmpty() || !canCook(stack)) {
                return stack;
            }
            if (!simulate) {
                putOn(slot, stack);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !isCooked(slot)) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = items.get(slot);
            int count = Math.min(amount, stack.getCount());
            if (simulate) {
                return stack.copyWithCount(count);
            }
            ItemStack taken = count >= stack.getCount() ? removeSlot(slot) : stack.split(count);
            changed();
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canCook(stack);
        }
    }
}
