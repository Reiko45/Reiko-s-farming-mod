package io.github.reiko45.reikosfarming.woodlot;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The wood stacked in a Charcoal Kiln, and the charcoal and ash it leaves.
 *
 * <p>Load it with logs or Firewood (anything a {@link CharringRecipe} chars), up to {@code kilnCapacity} pieces, and light it.
 * Sealed in with too little air to burn away, the wood smoulders for {@code kilnBurnTime} ticks and chars through: a log into a
 * charcoal, two Firewood into one, with no fuel spent on it as a furnace would. A little Wood Ash is left with the charcoal.
 * Pieces that don't make up a whole recipe (a single Firewood) are left as they were, to go in with the next load.
 */
public class CharcoalKilnBlockEntity extends BlockEntity {
    /** Stacks of wood in the chamber. */
    public static final int WOOD_SLOTS = 9;
    /** Where the charcoal collects. */
    public static final int CHARCOAL = WOOD_SLOTS;
    /** Where the ash collects. */
    public static final int ASH = WOOD_SLOTS + 1;

    private final ItemStackHandler items = new ItemStackHandler(WOOD_SLOTS + 2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final RecipeManager.CachedCheck<SingleRecipeInput, CharringRecipe> recipes =
            RecipeManager.createCheck(Woodlot.CHARRING_TYPE.get());
    private final IItemHandler automation = new AutomationHandler();
    /** How long this load has smouldered, in ticks; 0 while it isn't lit. */
    private int progress;

    public CharcoalKilnBlockEntity(BlockPos pos, BlockState state) {
        super(Woodlot.CHARCOAL_KILN_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes load wood in (only while it's cold) and take the charcoal and ash out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public static int capacity() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.KILN_CAPACITY.get() : Config.KILN_CAPACITY.getDefault());
    }

    public static int burnTime() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.KILN_BURN_TIME.get() : Config.KILN_BURN_TIME.getDefault());
    }

    public static int woodPerAsh() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.KILN_WOOD_PER_ASH.get() : Config.KILN_WOOD_PER_ASH.getDefault());
    }

    public boolean isLit() {
        BlockState state = getBlockState();
        return state.hasProperty(CharcoalKilnBlock.LIT) && state.getValue(CharcoalKilnBlock.LIT);
    }

    public int getProgress() {
        return progress;
    }

    /** Ticks this load has left to smoulder. */
    public int timeLeft() {
        return Math.max(0, burnTime() - progress);
    }

    public ItemStack getCharcoal() {
        return items.getStackInSlot(CHARCOAL);
    }

    public ItemStack getAsh() {
        return items.getStackInSlot(ASH);
    }

    /** The stacks of wood in the chamber, empty ones included. Don't change them. */
    public List<ItemStack> wood() {
        List<ItemStack> wood = new ArrayList<>(WOOD_SLOTS);
        for (int slot = 0; slot < WOOD_SLOTS; slot++) {
            wood.add(items.getStackInSlot(slot));
        }
        return wood;
    }

    /** How many pieces of wood are in the chamber. */
    public int woodCount() {
        int count = 0;
        for (int slot = 0; slot < WOOD_SLOTS; slot++) {
            count += items.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** The recipe that chars {@code stack}, if there is one. */
    public Optional<RecipeHolder<CharringRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Whether {@code stack} is wood the kiln chars. */
    public boolean isWood(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Stacks as much of {@code stack} into the chamber as there's room for, if it's wood the kiln chars and the kiln is cold.
     * Doesn't change {@code stack}: returns how many were taken.
     */
    public int addWood(ItemStack stack) {
        if (isLit() || !isWood(stack)) {
            return 0;
        }
        int room = capacity() - woodCount();
        if (room <= 0) {
            return 0;
        }
        ItemStack left = stack.copyWithCount(Math.min(room, stack.getCount()));
        int wanted = left.getCount();
        for (int slot = 0; slot < WOOD_SLOTS && !left.isEmpty(); slot++) {
            left = items.insertItem(slot, left, false);
        }
        int taken = wanted - left.getCount();
        if (taken > 0) {
            changed();
        }
        return taken;
    }

    /** Takes out the charcoal and ash, if there is any. */
    public List<ItemStack> takeOutput() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {CHARCOAL, ASH}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Takes the uncharred wood back out, if the kiln is cold. */
    public List<ItemStack> takeWood() {
        List<ItemStack> taken = new ArrayList<>();
        if (isLit()) {
            return taken;
        }
        for (int slot = 0; slot < WOOD_SLOTS; slot++) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Why the kiln can't be lit now, or {@link Ready#READY} if it can. */
    public Ready readiness() {
        if (isLit()) {
            return Ready.BURNING;
        }
        List<ItemStack> charred = charredLoad();
        if (charred.isEmpty()) {
            return woodCount() > 0 ? Ready.TOO_LITTLE : Ready.EMPTY;
        }
        return fits(charred) ? Ready.READY : Ready.FULL;
    }

    public enum Ready {
        READY, EMPTY, TOO_LITTLE, FULL, BURNING
    }

    /** What the wood in the chamber would char into now, charcoal and ash, or nothing if no whole recipe's worth is in. */
    public List<ItemStack> charredLoad() {
        List<ItemStack> results = new ArrayList<>();
        int charred = 0;
        for (int slot = 0; slot < WOOD_SLOTS; slot++) {
            ItemStack wood = items.getStackInSlot(slot);
            Optional<RecipeHolder<CharringRecipe>> recipe = recipeFor(wood);
            if (recipe.isEmpty()) {
                continue;
            }
            int times = wood.getCount() / recipe.get().value().count();
            if (times == 0) {
                continue;
            }
            charred += times * recipe.get().value().count();
            ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(wood), level.registryAccess());
            add(results, result.copyWithCount(result.getCount() * times));
        }
        if (charred > 0) {
            add(results, new ItemStack(Woodlot.WOOD_ASH.get(), Math.max(1, charred / woodPerAsh())));
        }
        return results;
    }

    private static void add(List<ItemStack> stacks, ItemStack stack) {
        for (ItemStack existing : stacks) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
                return;
            }
        }
        stacks.add(stack);
    }

    /** Whether {@code results} would all fit in the charcoal and ash slots. */
    private boolean fits(List<ItemStack> results) {
        ItemStack charcoal = getCharcoal().copy();
        ItemStack ash = getAsh().copy();
        for (ItemStack result : results) {
            int slot = result.is(Woodlot.WOOD_ASH.get()) ? ASH : CHARCOAL;
            ItemStack in = slot == ASH ? ash : charcoal;
            if (in.isEmpty()) {
                in = result.copy();
            } else if (ItemStack.isSameItemSameComponents(in, result)) {
                in.grow(result.getCount());
            } else {
                return false;
            }
            if (in.getCount() > in.getMaxStackSize()) {
                return false;
            }
            if (slot == ASH) {
                ash = in;
            } else {
                charcoal = in;
            }
        }
        return true;
    }

    // --- Smouldering

    public static void serverTick(Level level, BlockPos pos, BlockState state, CharcoalKilnBlockEntity kiln) {
        kiln.tick();
    }

    /** One tick: while lit, the load smoulders, and when it has smouldered long enough it chars through and the kiln goes out. */
    public void tick() {
        if (level == null) {
            return;
        }
        if (!isLit()) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return;
        }
        if (charredLoad().isEmpty()) {
            // Nothing in it to char (it was lit empty by a dispenser, or a data pack took the recipe away): it goes out.
            setLit(false);
            return;
        }
        progress++;
        setChanged();
        if (progress >= burnTime()) {
            charThrough();
        }
    }

    /** Chars the load through: the wood that makes up whole recipes turns to charcoal and ash, and the kiln goes out. */
    public void charThrough() {
        if (level == null) {
            return;
        }
        List<ItemStack> results = charredLoad();
        for (int slot = 0; slot < WOOD_SLOTS; slot++) {
            ItemStack wood = items.getStackInSlot(slot);
            Optional<RecipeHolder<CharringRecipe>> recipe = recipeFor(wood);
            if (recipe.isEmpty()) {
                continue;
            }
            int left = wood.getCount() % recipe.get().value().count();
            items.setStackInSlot(slot, left == 0 ? ItemStack.EMPTY : wood.copyWithCount(left));
        }
        for (ItemStack result : results) {
            int slot = result.is(Woodlot.WOOD_ASH.get()) ? ASH : CHARCOAL;
            ItemStack left = items.insertItem(slot, result, false);
            if (!left.isEmpty()) {
                // Only a data pack's odd recipe gets here: what doesn't fit comes out on top.
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, left);
            }
        }
        progress = 0;
        setLit(false);
        level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.8F);
        changed();
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(CharcoalKilnBlock.LIT) && state.getValue(CharcoalKilnBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(CharcoalKilnBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    /** How far this load has smouldered, from 0 to 1. */
    public float progressFraction() {
        return Mth.clamp((float) progress / burnTime(), 0.0F, 1.0F);
    }

    /** Everything that drops when it's broken: the wood (charred or not) and what it made. */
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
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getInt("Progress");
    }

    /** Slots 0-8 take wood while the kiln is cold; slots 9 and 10 give out the charcoal and the ash. */
    private final class AutomationHandler implements IItemHandler {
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
            if (slot >= WOOD_SLOTS || stack.isEmpty() || isLit() || !isWood(stack)) {
                return stack;
            }
            int room = capacity() - woodCount();
            if (room <= 0) {
                return stack;
            }
            int offered = Math.min(room, stack.getCount());
            ItemStack left = items.insertItem(slot, stack.copyWithCount(offered), simulate);
            int taken = offered - left.getCount();
            if (!simulate && taken > 0) {
                changed();
            }
            return stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < WOOD_SLOTS) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = items.extractItem(slot, amount, simulate);
            if (!simulate && !taken.isEmpty()) {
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
            return slot < WOOD_SLOTS && isWood(stack);
        }
    }
}
