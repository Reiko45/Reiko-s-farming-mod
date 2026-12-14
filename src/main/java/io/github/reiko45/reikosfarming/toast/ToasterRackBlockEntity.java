package io.github.reiko45.reikosfarming.toast;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.sandwich.SandwichItem;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * The four sides of a Toaster Rack, what leans on each and how far along it is.
 *
 * <p>A loaf (or a sandwich) leaned on the rack toasts for its recipe's time while something hot burns right below it (see
 * {@link Toasting#HEAT_SOURCES}), then waits on the rack as toast. Toast left over the fire for {@code toastBurnTime} more ticks
 * burns. With no fire, nothing toasts and nothing burns.
 */
public class ToasterRackBlockEntity extends BlockEntity {
    /** How many things lean on the rack: one on each of its four sides. */
    public static final int SLOTS = 4;
    /** Ticks between toasting steps. Each step adds this many ticks of toasting. */
    public static final int STEP = 5;
    /** Ticks a sandwich takes to toast. */
    public static final int SANDWICH_TIME = 200;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** How long each side's item takes to toast, in ticks; 0 when the side is empty or the item has toasted. */
    private final int[] toastingTime = new int[SLOTS];
    private final int[] progress = new int[SLOTS];
    /** How long each side's toast has sat over the fire since it was done. */
    private final int[] charring = new int[SLOTS];
    private final RecipeManager.CachedCheck<SingleRecipeInput, ToastingRecipe> recipes = RecipeManager.createCheck(Toasting.TOASTING_TYPE.get());
    private final IItemHandler itemHandler = new RackItemHandler();
    private int clock;

    public ToasterRackBlockEntity(BlockPos pos, BlockState state) {
        super(Toasting.TOASTER_RACK_BLOCK_ENTITY.get(), pos, state);
    }

    /** What leans on each side, toasted or not. Don't change the stacks. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Whether the item on {@code slot} has toasted (or burnt). */
    public boolean isToasted(int slot) {
        return !items.get(slot).isEmpty() && toastingTime[slot] == 0;
    }

    /** Whether the item on {@code slot} is still toasting. */
    public boolean isToasting(int slot) {
        return !items.get(slot).isEmpty() && toastingTime[slot] > 0;
    }

    /** How many things are still toasting. */
    public int toastingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isToasting(slot)) {
                count++;
            }
        }
        return count;
    }

    /** How many things have toasted and wait to be taken off. */
    public int toastedCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isToasted(slot)) {
                count++;
            }
        }
        return count;
    }

    /** Ticks of toasting left on the item that will take longest. */
    public int longestTimeLeft() {
        int longest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isToasting(slot)) {
                longest = Math.max(longest, toastingTime[slot] - progress[slot]);
            }
        }
        return longest;
    }

    /** The recipe that toasts {@code stack}, if there is one. */
    public Optional<RecipeHolder<ToastingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** What {@code stack} toasts into, or nothing if it doesn't toast. A loaf gives two slices. */
    public ItemStack toastedForm(ItemStack stack) {
        ItemStack sandwich = SandwichItem.toastedCopy(stack);
        if (!sandwich.isEmpty()) {
            return sandwich;
        }
        if (level == null) {
            return ItemStack.EMPTY;
        }
        SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
        ItemStack result = recipeFor(stack).map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        // Toast that's also bread (to some mod) would toast into more toast forever.
        return result.is(stack.getItem()) ? ItemStack.EMPTY : result;
    }

    /** Whether {@code stack} toasts on the rack: a loaf, or a sandwich not yet toasted. */
    public boolean canToast(ItemStack stack) {
        return !toastedForm(stack).isEmpty();
    }

    private int timeFor(ItemStack stack) {
        if (!SandwichItem.toastedCopy(stack).isEmpty()) {
            return SANDWICH_TIME;
        }
        return Math.max(1, recipeFor(stack).map(recipe -> recipe.value().getCookingTime()).orElse(ToastingRecipe.DEFAULT_TIME));
    }

    /** The first empty side, or -1 if every side is taken. */
    public int freeSlot() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    /** Leans one of {@code stack} on the first empty side, if it toasts and there is room. Returns whether one was taken. */
    public boolean put(ItemStack stack) {
        int slot = freeSlot();
        if (slot < 0 || !canToast(stack)) {
            return false;
        }
        putOn(slot, stack);
        return true;
    }

    private void putOn(int slot, ItemStack stack) {
        items.set(slot, stack.copyWithCount(1));
        toastingTime[slot] = timeFor(stack);
        progress[slot] = 0;
        charring[slot] = 0;
        changed();
    }

    /** Takes off everything that has toasted and returns it. */
    public List<ItemStack> takeToasted() {
        return take(true);
    }

    /** Takes off everything, toasted or not, and returns it. */
    public List<ItemStack> takeAll() {
        return take(false);
    }

    private List<ItemStack> take(boolean onlyToasted) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty() && (!onlyToasted || isToasted(slot))) {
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
        toastingTime[slot] = 0;
        progress[slot] = 0;
        charring[slot] = 0;
        return stack;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, ToasterRackBlockEntity rack) {
        if (++rack.clock >= STEP) {
            rack.clock = 0;
            rack.toast(STEP);
        }
    }

    /** Ticks toast can sit over the fire before it burns, or 0 if it never does. */
    public static int burnTime() {
        return Config.SPEC.isLoaded() ? Config.TOAST_BURN_TIME.get() : Config.TOAST_BURN_TIME.getDefault();
    }

    /**
     * Toasts everything on the rack for {@code ticks} ticks, if there's a fire below. Things that finish turn into their toasted
     * form; toast left on too long burns.
     */
    public void toast(int ticks) {
        if (level == null) {
            return;
        }
        boolean heated = isHeated(level, worldPosition);
        int burnTime = burnTime();
        boolean working = heated && (toastingCount() > 0 || (burnTime > 0 && burningCount() > 0));
        updateToastingState(working);
        if (!working) {
            return;
        }
        // A Charcoal Brazier toasts faster than a campfire.
        int heat = HotFires.heat(level, worldPosition, 1, ticks);
        boolean toasted = false;
        boolean burnt = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items.get(slot);
            if (isToasting(slot)) {
                progress[slot] += heat;
                if (progress[slot] >= toastingTime[slot]) {
                    ItemStack done = toastedForm(stack);
                    // If the recipe is gone (a data pack took it away), the item stays as it is but counts as toasted.
                    items.set(slot, done.isEmpty() ? stack : done);
                    toastingTime[slot] = 0;
                    progress[slot] = 0;
                    charring[slot] = 0;
                    toasted = true;
                }
            } else if (burnTime > 0 && burns(slot)) {
                charring[slot] += heat;
                if (charring[slot] >= burnTime) {
                    items.set(slot, new ItemStack(Toasting.BURNT_TOAST.get(), stack.getCount()));
                    charring[slot] = 0;
                    burnt = true;
                }
            }
        }
        if (toasted || burnt) {
            if (toasted) {
                level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 0.7F);
            }
            if (burnt) {
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.4F);
            }
            changed();
        } else {
            setChanged();
        }
    }

    /** Whether the toast on {@code slot} is done and will burn if it's left over the fire. */
    private boolean burns(int slot) {
        return isToasted(slot) && items.get(slot).is(Toasting.BURNS_ON_RACK);
    }

    private int burningCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (burns(slot)) {
                count++;
            }
        }
        return count;
    }

    private void updateToastingState(boolean toasting) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(ToasterRackBlock.TOASTING) && state.getValue(ToasterRackBlock.TOASTING) != toasting) {
            level.setBlock(worldPosition, state.setValue(ToasterRackBlock.TOASTING, toasting), Block.UPDATE_ALL);
        }
    }

    /** Whether something hot and lit is right below {@code pos} (see {@link Toasting#HEAT_SOURCES}). */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Toasting.HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /** Saves (which also updates comparators), and tells players nearby so the rack shows what leans on it. */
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
        tag.putIntArray("ToastingTimes", toastingTime);
        tag.putIntArray("ToastingProgress", progress);
        tag.putIntArray("Charring", charring);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] times = tag.getIntArray("ToastingTimes");
        int[] done = tag.getIntArray("ToastingProgress");
        int[] charred = tag.getIntArray("Charring");
        for (int slot = 0; slot < SLOTS; slot++) {
            toastingTime[slot] = slot < times.length ? Math.max(0, times[slot]) : 0;
            progress[slot] = slot < done.length ? Math.max(0, done[slot]) : 0;
            charring[slot] = slot < charred.length ? Math.max(0, charred[slot]) : 0;
        }
    }

    /** Players nearby only need to know what leans on the rack, to draw it. */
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

    /** The four sides, one item each. Hoppers and pipes can lean bread on empty sides and take toast off; toasting stays put. */
    private final class RackItemHandler implements IItemHandler {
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
            if (stack.isEmpty() || !items.get(slot).isEmpty() || !canToast(stack)) {
                return stack;
            }
            if (!simulate) {
                putOn(slot, stack);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !isToasted(slot)) {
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
            return canToast(stack);
        }
    }
}
