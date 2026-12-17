package io.github.reiko45.reikosfarming.conveying;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * What's on a Conveyor Belt, and how far along it each lot has got. Each lot is a stack of one kind of item; there's room for
 * {@link #MOST} lots on a belt, {@link #SPACING} apart. They move {@link #SPEED} of a block a tick until they come up behind the
 * lot in front, and at the end of the belt they're handed on.
 *
 * <p>The server sends what's on the belt to the client whenever a lot comes on or goes off; in between, the client moves them along
 * itself, the same way, so they slide smoothly.
 */
public class ConveyorBeltBlockEntity extends BlockEntity {
    /** How far along a belt a lot moves each tick: two and a half blocks a second. The belt's texture runs at the same speed. */
    public static final float SPEED = 0.125F;
    /** How close behind one another two lots can be. */
    public static final float SPACING = 0.25F;
    /** How many lots fit on a belt. */
    public static final int MOST = 4;
    /** How often the belt picks up items dropped on it. */
    private static final int PICK_UP_INTERVAL = 4;

    /** The lots on the belt, the one furthest along first. */
    private final List<Lot> lots = new ArrayList<>();
    private int pickUpTimer;
    private final IItemHandler[] handlers = new IItemHandler[7];

    public ConveyorBeltBlockEntity(BlockPos pos, BlockState state) {
        super(Conveying.CONVEYOR_BELT_BLOCK_ENTITY.get(), pos, state);
    }

    /**
     * A stack of one kind of item on the belt: {@code progress} from 0 where the belt starts to 1 at its end, and {@code side} how
     * far off the middle it still is, having come on from the side (positive toward the belt's right, as it runs).
     */
    public static final class Lot {
        private ItemStack stack;
        private float progress;
        private float side;
        private float lastProgress;
        private float lastSide;

        Lot(ItemStack stack, float progress, float side) {
            this.stack = stack;
            this.progress = progress;
            this.side = side;
            this.lastProgress = progress;
            this.lastSide = side;
        }

        public ItemStack stack() {
            return stack;
        }

        /** How far along the belt it is, between the last tick and this one. */
        public float progress(float partialTick) {
            return Mth.lerp(partialTick, lastProgress, progress);
        }

        /** How far off the middle it is, between the last tick and this one. */
        public float side(float partialTick) {
            return Mth.lerp(partialTick, lastSide, side);
        }
    }

    public Direction getFacing() {
        return getBlockState().getValue(ConveyorBeltBlock.FACING);
    }

    /** The lots on the belt, the one furthest along first. Not to be changed. */
    public List<Lot> lots() {
        return Collections.unmodifiableList(lots);
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, ConveyorBeltBlockEntity belt) {
        belt.move();
        boolean changed = belt.handOn();
        if (--belt.pickUpTimer <= 0) {
            belt.pickUpTimer = PICK_UP_INTERVAL;
            changed |= belt.pickUpLoose();
        }
        if (changed) {
            belt.changed();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ConveyorBeltBlockEntity belt) {
        belt.move();
    }

    /** Moves each lot along: back to the middle first if it came on from the side, then on toward the end. */
    private void move() {
        for (int i = 0; i < lots.size(); i++) {
            Lot lot = lots.get(i);
            lot.lastProgress = lot.progress;
            lot.lastSide = lot.side;
            if (lot.side != 0.0F) {
                lot.side = lot.side > 0.0F ? Math.max(0.0F, lot.side - SPEED) : Math.min(0.0F, lot.side + SPEED);
                continue;
            }
            float limit = 1.0F;
            if (i > 0) {
                limit = lots.get(i - 1).progress - SPACING;
            } else {
                ConveyorBeltBlockEntity next = inLine();
                if (next != null) {
                    limit = Math.min(limit, 1.0F + next.lastInLine() - SPACING);
                }
            }
            if (lot.progress < limit) {
                lot.progress = Math.min(lot.progress + SPEED, limit);
            }
        }
    }

    /** The belt this one runs on into, where what it hands on comes on at the start (straight on, or round its corner), or null. */
    @Nullable
    private ConveyorBeltBlockEntity inLine() {
        if (level == null) {
            return null;
        }
        BlockPos front = worldPosition.relative(getFacing());
        return level.isLoaded(front) && level.getBlockEntity(front) instanceof ConveyorBeltBlockEntity next
                && next.startsFrom(getFacing().getOpposite()) ? next : null;
    }

    /** Whether what comes on from its side {@code from} comes on at the start of the belt: from behind, or round its corner. */
    private boolean startsFrom(@Nullable Direction from) {
        Direction facing = getFacing();
        return from == null || from == facing.getOpposite() || from == getBlockState().getValue(ConveyorBeltBlock.CORNER).from(facing);
    }

    /** How far along the hindmost lot in the middle of the belt is, or more than 1 if there's none. */
    private float lastInLine() {
        float last = 2.0F;
        for (Lot lot : lots) {
            if (lot.side == 0.0F) {
                last = Math.min(last, lot.progress);
            }
        }
        return last;
    }

    /** Hands the lot at the end of the belt on, if it can. Whether anything was handed on. */
    private boolean handOn() {
        if (lots.isEmpty()) {
            return false;
        }
        Lot first = lots.getFirst();
        if (first.progress < 1.0F || first.side != 0.0F) {
            return false;
        }
        ItemStack left = deliver(first.stack);
        if (left.getCount() == first.stack.getCount()) {
            return false;
        }
        if (left.isEmpty()) {
            lots.removeFirst();
        } else {
            first.stack = left;
        }
        return true;
    }

    /**
     * Hands {@code stack} on at the end of the belt: onto the next belt, into whatever is there with an item handler (a silo, mill,
     * trough, crate, chest or auger), into a cart, wagon or trailer parked there, or off the end onto the ground if there's nothing
     * in the way. Gives back what couldn't be handed on.
     */
    private ItemStack deliver(ItemStack stack) {
        Direction facing = getFacing();
        BlockPos front = worldPosition.relative(facing);
        if (level == null || !level.isLoaded(front)) {
            return stack;
        }
        if (level.getBlockEntity(front) instanceof ConveyorBeltBlockEntity next) {
            return next.accept(stack, facing.getOpposite(), false);
        }
        IItemHandler into = level.getCapability(Capabilities.ItemHandler.BLOCK, front, facing.getOpposite());
        if (into == null) {
            into = Conveying.parkedStorage(level, front, facing.getOpposite());
        }
        if (into != null) {
            return ItemHandlerHelper.insertItemStacked(into, stack, false);
        }
        VoxelShape inTheWay = level.getBlockState(front).getCollisionShape(level, front);
        if (inTheWay.isEmpty() || inTheWay.max(Direction.Axis.Y) <= ConveyorBeltBlock.HEIGHT / 16.0) {
            Vec3 along = Vec3.atLowerCornerOf(facing.getNormal());
            Vec3 off = Vec3.atBottomCenterOf(worldPosition).add(along.scale(0.6)).add(0.0, ConveyorBeltBlock.HEIGHT / 16.0 + 0.05, 0.0);
            ItemEntity dropped = new ItemEntity(level, off.x, off.y, off.z, stack, along.x * SPEED, 0.0, along.z * SPEED);
            dropped.setDefaultPickUpDelay();
            level.addFreshEntity(dropped);
            return ItemStack.EMPTY;
        }
        return stack;
    }

    /** Picks up items lying on the belt. Whether it picked any up. */
    private boolean pickUpLoose() {
        if (level == null) {
            return false;
        }
        double top = worldPosition.getY() + ConveyorBeltBlock.HEIGHT / 16.0;
        AABB onTop = new AABB(worldPosition.getX(), top - 0.05, worldPosition.getZ(), worldPosition.getX() + 1, top + 0.5,
                worldPosition.getZ() + 1);
        boolean picked = false;
        Vec3 corner = Vec3.atLowerCornerOf(worldPosition);
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, onTop, EntitySelector.ENTITY_STILL_ALIVE)) {
            ItemStack stack = loose.getItem();
            if (stack.isEmpty()) {
                continue;
            }
            float progress = BeltPath.progressAt(getBlockState(), loose.position().subtract(corner));
            ItemStack left = acceptAt(stack, progress, 0.0F, false);
            if (left.getCount() != stack.getCount()) {
                picked = true;
                if (left.isEmpty()) {
                    loose.discard();
                } else {
                    loose.setItem(left);
                }
            }
        }
        return picked;
    }

    // --- Putting items on and taking them off

    /**
     * Puts {@code stack} on the belt, coming from its side {@code from}: at its start if it comes from behind or round the corner
     * (or {@code from} is null), in the middle if it's dropped from above, or in the middle at the edge if it comes from the side.
     * Nothing comes on at the belt's end. Gives back what didn't fit.
     */
    public ItemStack accept(ItemStack stack, @Nullable Direction from, boolean simulate) {
        Direction facing = getFacing();
        if (startsFrom(from)) {
            return acceptAt(stack, 0.0F, 0.0F, simulate);
        } else if (from == facing) {
            return stack;
        } else if (from.getAxis() == Direction.Axis.Y) {
            return acceptAt(stack, 0.5F, 0.0F, simulate);
        }
        return acceptAt(stack, 0.5F, from == facing.getClockWise() ? 0.5F : -0.5F, simulate);
    }

    /** Puts {@code stack} on the belt at {@code progress} and {@code side}, if there's room. Gives back what didn't fit. */
    private ItemStack acceptAt(ItemStack stack, float progress, float side, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        for (Lot lot : lots) {
            if (Math.abs(lot.progress - progress) < SPACING) {
                // Only onto a lot of the same that's just come on there.
                if (Math.abs(lot.side - side) < 0.01F && ItemStack.isSameItemSameComponents(lot.stack, stack)
                        && lot.stack.getCount() < lot.stack.getMaxStackSize() && Math.abs(lot.progress - progress) < SPEED) {
                    int moved = Math.min(stack.getCount(), lot.stack.getMaxStackSize() - lot.stack.getCount());
                    if (!simulate) {
                        lot.stack.grow(moved);
                        changed();
                    }
                    return stack.copyWithCount(stack.getCount() - moved);
                }
                return stack;
            }
        }
        if (lots.size() >= MOST) {
            return stack;
        }
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize());
        if (!simulate) {
            Lot lot = new Lot(stack.copyWithCount(moved), progress, side);
            int at = 0;
            while (at < lots.size() && lots.get(at).progress >= progress) {
                at++;
            }
            lots.add(at, lot);
            changed();
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    /** The lot waiting at the end of the belt, which a hopper under it can take. Empty if none is there yet. */
    private ItemStack waiting() {
        if (lots.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Lot first = lots.getFirst();
        return first.progress >= 1.0F && first.side == 0.0F ? first.stack : ItemStack.EMPTY;
    }

    /** Everything on the belt, taken off it. */
    public List<ItemStack> takeEverything() {
        List<ItemStack> all = new ArrayList<>();
        for (Lot lot : lots) {
            all.add(lot.stack);
        }
        if (!lots.isEmpty()) {
            lots.clear();
            changed();
        }
        return all;
    }

    /** How many items are on the belt. */
    public int count() {
        int count = 0;
        for (Lot lot : lots) {
            count += lot.stack.getCount();
        }
        return count;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving and sending to the client

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveLots(tag, registries);
    }

    private void saveLots(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Lot lot : lots) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", lot.stack.save(registries));
            entry.putFloat("Progress", lot.progress);
            entry.putFloat("Side", lot.side);
            list.add(entry);
        }
        tag.put("Lots", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        lots.clear();
        ListTag list = tag.getList("Lots", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && lots.size() < MOST; i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (!stack.isEmpty()) {
                lots.add(new Lot(stack, Mth.clamp(entry.getFloat("Progress"), 0.0F, 1.0F), Mth.clamp(entry.getFloat("Side"), -0.5F, 0.5F)));
            }
        }
        lots.sort((a, b) -> Float.compare(b.progress, a.progress));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveLots(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Hoppers, augers and other mods' pipes

    /** The item handler on the belt's side {@code side}: items put in come on from that side, and the lot at the end can be taken. */
    public IItemHandler itemHandler(@Nullable Direction side) {
        int index = side == null ? 6 : side.ordinal();
        if (handlers[index] == null) {
            handlers[index] = new BeltItemHandler(side);
        }
        return handlers[index];
    }

    private final class BeltItemHandler implements IItemHandler {
        @Nullable
        private final Direction side;

        BeltItemHandler(@Nullable Direction side) {
            this.side = side;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return waiting();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return accept(stack, side, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack waiting = waiting();
            if (waiting.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, waiting.getCount());
            ItemStack out = waiting.copyWithCount(taken);
            if (!simulate) {
                waiting.shrink(taken);
                if (waiting.isEmpty()) {
                    lots.removeFirst();
                }
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }
    }
}
