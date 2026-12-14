package io.github.reiko45.reikosfarming.smokehouse;

import io.github.reiko45.reikosfarming.woodlot.HotFires;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The six hooks in a Smokehouse, what hangs on each and how far along it is.
 *
 * <p>Meat or fish hung on a hook smokes for its recipe's time while a lit campfire (see
 * {@link Smokehouse#SMOKE_SOURCES}) burns one or two blocks below, then turns into its smoked form
 * and stays on the hook until it is taken down. With no smoke, nothing smokes, and nothing is lost.
 */
public class SmokehouseBlockEntity extends BlockEntity {
    /** How many hooks a Smokehouse has: two rails of three. */
    public static final int SLOTS = 6;
    /** Ticks between smoking steps. Each step adds this many ticks of smoking. */
    public static final int STEP = 10;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** How long each hook's item takes to smoke, in ticks; 0 when the hook is empty or the item has smoked. */
    private final int[] smokingTime = new int[SLOTS];
    private final int[] progress = new int[SLOTS];
    private final RecipeManager.CachedCheck<SingleRecipeInput, SmokehouseRecipe> recipes =
            RecipeManager.createCheck(Smokehouse.SMOKEHOUSE_TYPE.get());
    private final IItemHandler itemHandler = new HookItemHandler();
    private int clock;

    public SmokehouseBlockEntity(BlockPos pos, BlockState state) {
        super(Smokehouse.SMOKEHOUSE_BLOCK_ENTITY.get(), pos, state);
    }

    /** What hangs on each hook, smoked or not. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Whether the item on {@code slot} has smoked. */
    public boolean isSmoked(int slot) {
        return !items.get(slot).isEmpty() && smokingTime[slot] == 0;
    }

    /** Whether the item on {@code slot} is still smoking. */
    public boolean isSmoking(int slot) {
        return !items.get(slot).isEmpty() && smokingTime[slot] > 0;
    }

    /** How many items are still smoking. */
    public int smokingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isSmoking(slot)) {
                count++;
            }
        }
        return count;
    }

    /** How many items have smoked and are waiting to be taken down. */
    public int smokedCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isSmoked(slot)) {
                count++;
            }
        }
        return count;
    }

    /** Ticks of smoking left on the item that will take longest. */
    public int longestTimeLeft() {
        int longest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isSmoking(slot)) {
                longest = Math.max(longest, smokingTime[slot] - progress[slot]);
            }
        }
        return longest;
    }

    /** The recipe that smokes {@code stack}, if there is one. */
    public Optional<RecipeHolder<SmokehouseRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Whether {@code stack} smokes in a Smokehouse. */
    public boolean canSmoke(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** The first empty hook, or -1 if every hook is taken. */
    public int freeSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Hangs one of {@code stack} on the first empty hook, if it smokes and there is room. Doesn't
     * change {@code stack}: returns whether one was taken from it.
     */
    public boolean hang(ItemStack stack) {
        int slot = freeSlot();
        if (slot < 0 || !canSmoke(stack)) {
            return false;
        }
        hangOn(slot, stack);
        return true;
    }

    private void hangOn(int slot, ItemStack stack) {
        items.set(slot, stack.copyWithCount(1));
        smokingTime[slot] = Math.max(1, recipeFor(stack).map(recipe -> recipe.value().getCookingTime()).orElse(SmokehouseRecipe.DEFAULT_TIME));
        progress[slot] = 0;
        changed();
    }

    /** Takes down everything that has smoked and returns it. */
    public List<ItemStack> takeSmoked() {
        return take(true);
    }

    /** Takes down everything, smoked or not, and returns it. */
    public List<ItemStack> takeAll() {
        return take(false);
    }

    private List<ItemStack> take(boolean onlySmoked) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty() && (!onlySmoked || isSmoked(slot))) {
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
        smokingTime[slot] = 0;
        progress[slot] = 0;
        return stack;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, SmokehouseBlockEntity smokehouse) {
        if (++smokehouse.clock >= STEP) {
            smokehouse.clock = 0;
            smokehouse.smoke(STEP);
        }
    }

    /**
     * Smokes everything on the hooks for {@code ticks} ticks, if there is smoke. Items that finish
     * turn into their smoked form. Also shows smoke from the chimney while anything smokes.
     */
    public void smoke(int ticks) {
        if (level == null) {
            return;
        }
        boolean smoking = smokingCount() > 0 && hasSmoke(level, worldPosition);
        updateSmokingState(smoking);
        if (!smoking) {
            return;
        }
        boolean finished = false;
        // A Charcoal Brazier smokes faster than a campfire.
        int heat = HotFires.heat(level, worldPosition, 2, ticks);
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSmoking(slot)) {
                continue;
            }
            progress[slot] += heat;
            if (progress[slot] >= smokingTime[slot]) {
                ItemStack stack = items.get(slot);
                SingleRecipeInput input = new SingleRecipeInput(stack);
                // If the recipe is gone (a data pack took it away), the item stays as it is but counts as smoked.
                ItemStack smoked = recipeFor(stack).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(stack);
                items.set(slot, smoked.isEmpty() ? stack : smoked);
                smokingTime[slot] = 0;
                progress[slot] = 0;
                finished = true;
            }
        }
        if (finished) {
            changed();
            updateSmokingState(smokingCount() > 0);
        } else {
            setChanged();
        }
    }

    private void updateSmokingState(boolean smoking) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(SmokehouseBlock.SMOKING) && state.getValue(SmokehouseBlock.SMOKING) != smoking) {
            level.setBlock(worldPosition, state.setValue(SmokehouseBlock.SMOKING, smoking), Block.UPDATE_ALL);
        }
    }

    /** Whether a lit campfire (or anything else in {@link Smokehouse#SMOKE_SOURCES}) is one or two blocks below {@code pos}. */
    public static boolean hasSmoke(Level level, BlockPos pos) {
        for (int down = 1; down <= 2; down++) {
            BlockState state = level.getBlockState(pos.below(down));
            if (state.is(Smokehouse.SMOKE_SOURCES)
                    && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) {
                return true;
            }
        }
        return false;
    }

    /** Saves (which also updates comparators), and tells players nearby so the Smokehouse shows what hangs in it. */
    private void changed() {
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
        tag.putIntArray("SmokingTimes", smokingTime);
        tag.putIntArray("SmokingProgress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] times = tag.getIntArray("SmokingTimes");
        int[] done = tag.getIntArray("SmokingProgress");
        for (int slot = 0; slot < SLOTS; slot++) {
            smokingTime[slot] = slot < times.length ? Math.max(0, times[slot]) : 0;
            progress[slot] = slot < done.length ? Math.max(0, done[slot]) : 0;
        }
    }

    /** Players nearby only need to know what hangs on the hooks, to draw it. */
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

    /**
     * The six hooks, one item each. Hoppers and pipes can hang meat and fish on empty hooks and
     * take smoked food down; things still smoking stay put.
     */
    private final class HookItemHandler implements IItemHandler {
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
            if (stack.isEmpty() || !items.get(slot).isEmpty() || !canSmoke(stack)) {
                return stack;
            }
            if (!simulate) {
                hangOn(slot, stack);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !isSmoked(slot)) {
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
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canSmoke(stack);
        }
    }
}
