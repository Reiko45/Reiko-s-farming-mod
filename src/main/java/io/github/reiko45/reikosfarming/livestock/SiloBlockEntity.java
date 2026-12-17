package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * One silo block's crops and feed. While it has crops and room for feed, it turns one crop into one
 * Animal Feed every {@code siloFermentTime} ticks. A hay bale goes in as nine crops. The contents stay
 * on the item when it is broken.
 *
 * <p>Hoppers, pipes and players reach the whole column through any of its blocks (see
 * {@link SiloColumn}): crops go in, feed comes out.
 */
public class SiloBlockEntity extends BlockEntity {
    /** How quickly a second click must follow putting crops in, to put in every one of them you carry. */
    public static final int DOUBLE_CLICK_TICKS = 10;

    private int crops;
    private int feed;
    private int progress;
    private final IItemHandler itemHandler = new SiloItemHandler();

    // Who last put crops in, when, and which crop: a quick second click puts in all of that crop. Not saved.
    @Nullable
    private UUID lastInsertPlayer;
    private long lastInsertTime;
    @Nullable
    private Item lastInsertItem;

    public SiloBlockEntity(BlockPos pos, BlockState state) {
        super(Livestock.SILO_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether a silo takes this item: any crop in {@code reikosfarming:silo_crops}, or a hay bale. */
    public static boolean isSiloCrop(ItemStack stack) {
        return cropsIn(stack) > 0;
    }

    /**
     * How many crops one of {@code stack} counts as in a silo: one for a crop, {@value HayBaling#FEED_PER_BALE} for a hay
     * bale (it makes as much feed as the wheat it was baled from), {@value HayBaling#HAYLAGE_FEED} for a Haylage Bale, none for
     * anything a silo doesn't take.
     */
    public static int cropsIn(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (HayBaling.isHayBale(stack)) {
            return HayBaling.feedPerBale(stack);
        }
        return stack.is(Livestock.SILO_CROPS) ? 1 : 0;
    }

    /** How many crops fit in one block, and how much feed. */
    public static int capacity() {
        return Config.SILO_CAPACITY.getAsInt();
    }

    public int crops() {
        return crops;
    }

    public int feed() {
        return feed;
    }

    public SiloContents contents() {
        return new SiloContents(crops, feed);
    }

    public void setContents(int newCrops, int newFeed) {
        boolean feedChanged = newFeed != feed;
        crops = Math.max(0, newCrops);
        feed = Math.max(0, newFeed);
        setChanged();
        if (feedChanged && level != null && !level.isClientSide()) {
            SiloColumn.at(level, worldPosition).updateComparators(level);
        }
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, SiloBlockEntity silo) {
        if (silo.crops <= 0 || silo.feed >= capacity()) {
            return;
        }
        if (++silo.progress >= Config.SILO_FERMENT_TIME.get()) {
            silo.progress = 0;
            silo.setContents(silo.crops - 1, silo.feed + 1);
        }
    }

    // --- The double click that puts in every crop of a kind

    public void markInserted(Player player, Item item) {
        lastInsertPlayer = player.getUUID();
        lastInsertTime = level != null ? level.getGameTime() : 0;
        lastInsertItem = item;
    }

    /** The crop this player put in just now, if this click comes straight after; otherwise null. */
    @Nullable
    public Item doubleClickItem(Player player) {
        boolean quick = level != null && player.getUUID().equals(lastInsertPlayer)
                && level.getGameTime() - lastInsertTime <= DOUBLE_CLICK_TICKS;
        return quick ? lastInsertItem : null;
    }

    /**
     * Puts every {@code item} the player carries into the column, as far as it fits. Returns how
     * many went in.
     */
    public int insertAllFrom(Player player, Item item) {
        if (level == null) {
            return 0;
        }
        SiloColumn column = SiloColumn.at(level, worldPosition);
        int total = 0;
        for (List<ItemStack> section : List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : section) {
                if (stack.is(item) && isSiloCrop(stack)) {
                    int moved = column.insert(stack, false);
                    stack.shrink(moved);
                    total += moved;
                }
            }
        }
        if (total > 0) {
            player.getInventory().setChanged();
        }
        return total;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Crops", crops);
        tag.putInt("Feed", feed);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        crops = Math.max(0, tag.getInt("Crops"));
        feed = Math.max(0, tag.getInt("Feed"));
        progress = Math.max(0, tag.getInt("Progress"));
    }

    // --- Keeping the crops and feed on the silo item when it is broken and placed again

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        SiloContents kept = input.getOrDefault(Livestock.SILO_CONTENTS.get(), SiloContents.EMPTY);
        crops = kept.crops();
        feed = kept.feed();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (crops > 0 || feed > 0) {
            components.set(Livestock.SILO_CONTENTS.get(), contents());
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Crops");
        tag.remove("Feed");
        tag.remove("Progress");
    }

    /**
     * Two slots for the whole column: slot 0 holds the Animal Feed, which can only be taken out;
     * slot 1 takes crops in and always looks empty, so a hopper can keep filling it.
     */
    private final class SiloItemHandler implements IItemHandler {
        private static final int FEED_SLOT = 0;
        private static final int CROP_SLOT = 1;

        private SiloColumn column() {
            return level != null ? SiloColumn.at(level, worldPosition) : null;
        }

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            SiloColumn column = column();
            if (slot != FEED_SLOT || column == null) {
                return ItemStack.EMPTY;
            }
            int ready = column.feed();
            // May be larger than a normal stack; the item handler rules allow that.
            return ready > 0 ? new ItemStack(ModRegistries.ANIMAL_FEED.get(), ready) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            SiloColumn column = column();
            if (slot != CROP_SLOT || column == null || !isSiloCrop(stack)) {
                return stack;
            }
            int moved = column.insert(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            SiloColumn column = column();
            if (slot != FEED_SLOT || column == null || amount <= 0) {
                return ItemStack.EMPTY;
            }
            return column.extractFeed(amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            SiloColumn column = column();
            return slot == FEED_SLOT && column != null ? Math.max(1, column.capacity()) : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CROP_SLOT && isSiloCrop(stack);
        }
    }
}
