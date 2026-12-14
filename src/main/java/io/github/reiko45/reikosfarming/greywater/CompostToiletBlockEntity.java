package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The chamber of a Compost Toilet.
 *
 * <p>Each use wants a scoop of cover ({@link Greywater#TOILET_COVERS}) before the next. After {@code compostToiletUses} uses, each
 * covered, the chamber is full and rests for {@code compostToiletTime} ticks (half that with Earthworms in it), then holds
 * {@code compostToiletYield} Humus to take out, by hand or by a hopper below. The worms stay for the next batch.
 */
public class CompostToiletBlockEntity extends BlockEntity {
    private int uses;
    private boolean needsCover;
    private boolean worms;
    private int progress;
    private int humus;

    /** Hoppers: Humus out from the bottom; cover in from the top and sides, a scoop when it's wanted. */
    private final IItemHandler output = new Handler(false);
    private final IItemHandler input = new Handler(true);

    public CompostToiletBlockEntity(BlockPos pos, BlockState state) {
        super(Greywater.COMPOST_TOILET_BLOCK_ENTITY.get(), pos, state);
    }

    /** The item handler hoppers and pipes on {@code side} see. */
    public static IItemHandler itemHandler(CompostToiletBlockEntity toilet, @Nullable Direction side) {
        return side == Direction.DOWN ? toilet.output : toilet.input;
    }

    public int getUses() {
        return uses;
    }

    public boolean needsCover() {
        return needsCover;
    }

    public boolean hasWorms() {
        return worms;
    }

    public int getProgress() {
        return progress;
    }

    /** Humus ready to take out. */
    public int getHumus() {
        return humus;
    }

    /** Whether the chamber is full and resting, turning into Humus. */
    public boolean isComposting() {
        return humus == 0 && !needsCover && uses >= Config.COMPOST_TOILET_USES.get();
    }

    /** Whether it can be used now: not full, not waiting for cover, nothing to empty. */
    public boolean canUse() {
        return humus == 0 && !needsCover && uses < Config.COMPOST_TOILET_USES.get();
    }

    /** One use. It then wants a scoop of cover. Returns false, doing nothing, if it can't be used now. */
    public boolean use() {
        if (!canUse()) {
            return false;
        }
        uses++;
        needsCover = true;
        changed();
        return true;
    }

    /** A scoop of cover over the last use. Returns false, taking nothing, if none is wanted. */
    public boolean cover() {
        if (!needsCover) {
            return false;
        }
        needsCover = false;
        changed();
        return true;
    }

    /** Puts Earthworms in the chamber, to make Humus twice as fast. False if they're already in. */
    public boolean addWorms() {
        if (worms) {
            return false;
        }
        worms = true;
        changed();
        return true;
    }

    /** Takes out all the Humus that's ready, emptying the chamber for the next batch. */
    public ItemStack takeHumus() {
        if (humus <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(Greywater.HUMUS.get(), humus);
        humus = 0;
        uses = 0;
        progress = 0;
        changed();
        return out;
    }

    /** Ticks left until the Humus is ready, while it's composting. */
    public int ticksLeft() {
        int speed = worms ? 2 : 1;
        return Math.max(0, (Config.COMPOST_TOILET_TIME.get() - progress + speed - 1) / speed);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CompostToiletBlockEntity toilet) {
        toilet.compost(1);
    }

    /** Lets {@code ticks} ticks of composting pass (for tests too). Returns whether the Humus got ready. */
    public boolean compost(int ticks) {
        if (!isComposting()) {
            return false;
        }
        progress += ticks * (worms ? 2 : 1);
        if (progress < Config.COMPOST_TOILET_TIME.get()) {
            setChanged();
            return false;
        }
        humus = Config.COMPOST_TOILET_YIELD.get();
        progress = 0;
        changed();
        return true;
    }

    /** What a comparator reads: 15 when there's Humus to take out, 8 to 14 while it composts, and how full it is before that. */
    public int signal() {
        int most = Math.max(1, Config.COMPOST_TOILET_USES.get());
        if (humus > 0) {
            return 15;
        }
        if (isComposting()) {
            return 8 + Math.min(6, progress * 7 / Math.max(1, Config.COMPOST_TOILET_TIME.get()));
        }
        return Math.min(7, uses * 7 / most);
    }

    /** Saves, and opens or shuts the lid: it stands open while it wants cover. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(CompostToiletBlock.LID) && state.getValue(CompostToiletBlock.LID) != needsCover) {
            level.setBlock(worldPosition, state.setValue(CompostToiletBlock.LID, needsCover), Block.UPDATE_ALL);
        } else {
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Uses", uses);
        tag.putBoolean("NeedsCover", needsCover);
        tag.putBoolean("Worms", worms);
        tag.putInt("Progress", progress);
        tag.putInt("Humus", humus);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        uses = tag.getInt("Uses");
        needsCover = tag.getBoolean("NeedsCover");
        worms = tag.getBoolean("Worms");
        progress = tag.getInt("Progress");
        humus = tag.getInt("Humus");
    }

    /** One slot: the Humus that's ready (taken from below), or room for a scoop of cover (put in from above or the sides). */
    private final class Handler implements IItemHandler {
        private final boolean takesCover;

        private Handler(boolean takesCover) {
            this.takesCover = takesCover;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return humus > 0 ? new ItemStack(Greywater.HUMUS.get(), humus) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!takesCover || stack.isEmpty() || !stack.is(Greywater.TOILET_COVERS) || !needsCover) {
                return stack;
            }
            if (!simulate) {
                cover();
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (takesCover || humus <= 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, humus);
            if (!simulate) {
                humus -= taken;
                if (humus == 0) {
                    uses = 0;
                    progress = 0;
                }
                changed();
            }
            return new ItemStack(Greywater.HUMUS.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return takesCover && stack.is(Greywater.TOILET_COVERS);
        }
    }
}
