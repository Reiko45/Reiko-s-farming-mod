package io.github.reiko45.reikosfarming.conveying;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A length of Grain Auger. Only the intake (an auger's first length) does anything: it scoops a batch of one kind of item from behind
 * it every so often ({@code grainAugerBatch} items every {@code grainAugerInterval} ticks, twice as often when a Windmill, Water
 * Wheel or Mill Sweep turns it), carries each batch up the tube ({@link #TICKS_PER_LENGTH} ticks a length) and hands it to whatever
 * is in front of the spout. If that's full, the batches wait in the tube, and once {@link #MAX_BATCHES} are waiting the intake stops
 * scooping.
 *
 * <p>The other lengths keep nothing: what's in the tube is kept by the intake. If a length is added behind the intake, or it's
 * turned, so that it's no longer an intake, it hands what it holds to the auger's new intake.
 */
public class GrainAugerBlockEntity extends BlockEntity {
    /** The longest an auger can be. A longer straight line of lengths jams and moves nothing. */
    public static final int MAX_LENGTH = 64;
    /** How long a batch takes up each length of tube. */
    public static final int TICKS_PER_LENGTH = 2;
    /** How many batches fit in the tube at once, whatever its length. */
    public static final int MAX_BATCHES = 8;
    /** How often the intake checks whether a windmill, water wheel or sweep is turning it. */
    private static final int POWER_CHECK_INTERVAL = 40;

    /** What's on its way up the tube, the first batch nearest the spout. Kept by the intake only. */
    private final List<Batch> batches = new ArrayList<>();
    /** The one item this auger moves, or empty for anything. Kept by the intake only. */
    private ItemStack filter = ItemStack.EMPTY;
    private int cooldown;
    private int powerCheck;
    private MillPower.Power power = MillPower.Power.NONE;
    private final IItemHandler itemHandler = new AugerItemHandler();

    public GrainAugerBlockEntity(BlockPos pos, BlockState state) {
        super(Conveying.GRAIN_AUGER_BLOCK_ENTITY.get(), pos, state);
    }

    /** A batch of one kind of item on its way up the tube, and how many ticks it has still to go. */
    private static final class Batch {
        ItemStack stack;
        int ticksLeft;

        Batch(ItemStack stack, int ticksLeft) {
            this.stack = stack;
            this.ticksLeft = ticksLeft;
        }
    }

    // --- The auger this length is part of

    public Direction getFacing() {
        return getBlockState().getValue(GrainAugerBlock.FACING);
    }

    /** Whether this is the first length of its auger, the one that scoops. */
    public boolean isIntake() {
        return getBlockState().getValue(GrainAugerBlock.INTAKE);
    }

    /**
     * The intake of the auger the length at {@code pos} is part of: back down the tube to its first length. Null if {@code pos}
     * isn't an auger, or it's more than {@link #MAX_LENGTH} lengths from its intake.
     */
    @Nullable
    public static GrainAugerBlockEntity intakeOf(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof GrainAugerBlock)) {
            return null;
        }
        Direction back = state.getValue(GrainAugerBlock.FACING).getOpposite();
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int lengths = 1; lengths <= MAX_LENGTH; lengths++) {
            BlockState here = level.getBlockState(cursor);
            if (here.getValue(GrainAugerBlock.INTAKE)) {
                return level.getBlockEntity(cursor) instanceof GrainAugerBlockEntity intake ? intake : null;
            }
            cursor.move(back);
            if (!level.isLoaded(cursor) || !GrainAugerBlock.continues(level.getBlockState(cursor), back.getOpposite())) {
                return null;
            }
        }
        return null;
    }

    /** How many lengths long this auger is, counted from this intake to its spout, or 0 if it's too long to work. */
    public int length() {
        if (level == null) {
            return 0;
        }
        Direction facing = getFacing();
        BlockPos.MutableBlockPos cursor = worldPosition.mutable();
        for (int lengths = 1; lengths <= MAX_LENGTH; lengths++) {
            cursor.move(facing);
            if (!level.isLoaded(cursor) || !GrainAugerBlock.continues(level.getBlockState(cursor), facing)) {
                return lengths;
            }
        }
        return 0;
    }

    /** Where this auger's spout is: {@code length} lengths up the tube from the intake. */
    private BlockPos spout(int length) {
        return worldPosition.relative(getFacing(), length - 1);
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, GrainAugerBlockEntity auger) {
        auger.tick();
    }

    private void tick() {
        if (level == null) {
            return;
        }
        if (!isIntake()) {
            handOverIfNotIntake();
            return;
        }
        int length = length();
        if (length == 0) {
            return; // Jammed: too long.
        }
        boolean changed = false;
        for (Batch batch : batches) {
            if (batch.ticksLeft > 0) {
                batch.ticksLeft--;
            }
        }
        while (!batches.isEmpty() && batches.getFirst().ticksLeft <= 0) {
            Batch first = batches.getFirst();
            ItemStack left = deliver(spout(length), first.stack);
            if (left.getCount() != first.stack.getCount()) {
                changed = true;
            }
            if (!left.isEmpty()) {
                first.stack = left;
                break;
            }
            batches.removeFirst();
        }
        if (powerCheck-- <= 0) {
            powerCheck = POWER_CHECK_INTERVAL;
            power = MillPower.at(level, worldPosition);
        }
        if (cooldown > 0) {
            cooldown--;
        } else if (batches.size() < MAX_BATCHES && !level.hasNeighborSignal(worldPosition)) {
            cooldown = scoopInterval();
            ItemStack scooped = scoop(Config.GRAIN_AUGER_BATCH.get());
            if (!scooped.isEmpty()) {
                batches.add(new Batch(scooped, length * TICKS_PER_LENGTH));
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private static int interval() {
        return Config.GRAIN_AUGER_INTERVAL.get();
    }

    /** Ticks between scoops: {@code grainAugerInterval}, or half that while a windmill, water wheel or sweep turns the intake. */
    public int scoopInterval() {
        return power.turning() ? Math.max(1, interval() / 2) : interval();
    }

    /** If this length is no longer an intake, hands what it holds to the intake of the auger it's part of now. */
    void handOverIfNotIntake() {
        if (level == null || isIntake() || (batches.isEmpty() && filter.isEmpty())) {
            return;
        }
        GrainAugerBlockEntity intake = intakeOf(level, worldPosition);
        if (intake == null || intake == this) {
            return;
        }
        for (Batch batch : batches) {
            intake.batches.add(new Batch(batch.stack, batch.ticksLeft));
        }
        if (intake.filter.isEmpty() && !filter.isEmpty()) {
            intake.filter = filter;
            intake.showFilter();
        }
        batches.clear();
        if (!filter.isEmpty()) {
            filter = ItemStack.EMPTY;
            showFilter();
        }
        intake.setChanged();
        setChanged();
    }

    // --- Scooping from behind the intake

    /**
     * Takes up to {@code most} items of one kind from behind the intake: from the block there (a silo, mill, press, chest or
     * anything with an item handler on that side), else from a cart, wagon or trailer standing there, else from items lying loose
     * in the intake's mouth.
     */
    private ItemStack scoop(int most) {
        if (level == null || most <= 0) {
            return ItemStack.EMPTY;
        }
        Direction facing = getFacing();
        BlockPos behind = worldPosition.relative(facing.getOpposite());
        if (!level.isLoaded(behind)) {
            return ItemStack.EMPTY;
        }
        IItemHandler from = level.getCapability(Capabilities.ItemHandler.BLOCK, behind, facing);
        if (from == null) {
            from = Conveying.parkedStorage(level, behind, facing);
        }
        if (from != null) {
            return takeFrom(from, most);
        }
        return takeLoose(behind, most);
    }

    /** Up to {@code most} items of the first kind in {@code from} this auger moves. */
    private ItemStack takeFrom(IItemHandler from, int most) {
        ItemStack taken = ItemStack.EMPTY;
        for (int slot = 0; slot < from.getSlots(); slot++) {
            ItemStack there = from.getStackInSlot(slot);
            if (there.isEmpty() || !moves(there) || (!taken.isEmpty() && !ItemStack.isSameItemSameComponents(taken, there))) {
                continue;
            }
            int want = Math.min(most - taken.getCount(), there.getMaxStackSize() - taken.getCount());
            if (want <= 0) {
                break;
            }
            ItemStack can = from.extractItem(slot, want, true);
            if (can.isEmpty() || !moves(can) || (!taken.isEmpty() && !ItemStack.isSameItemSameComponents(taken, can))) {
                continue;
            }
            ItemStack got = from.extractItem(slot, can.getCount(), false);
            if (got.isEmpty()) {
                continue;
            }
            if (taken.isEmpty()) {
                taken = got;
            } else {
                taken.grow(got.getCount());
            }
            if (taken.getCount() >= most) {
                break;
            }
        }
        return taken;
    }

    /** Up to {@code most} items lying loose in the intake's mouth (the block behind it) or on its funnel. */
    private ItemStack takeLoose(BlockPos behind, int most) {
        AABB mouth = new AABB(behind).minmax(new AABB(worldPosition));
        for (ItemEntity loose : level.getEntitiesOfClass(ItemEntity.class, mouth, EntitySelector.ENTITY_STILL_ALIVE)) {
            ItemStack there = loose.getItem();
            if (there.isEmpty() || !moves(there)) {
                continue;
            }
            ItemStack taken = there.split(Math.min(most, there.getMaxStackSize()));
            if (there.isEmpty()) {
                loose.discard();
            } else {
                loose.setItem(there);
            }
            return taken;
        }
        return ItemStack.EMPTY;
    }

    // --- Handing on from the spout

    /**
     * Hands {@code stack} to whatever is in front of the spout at {@code spout}: anything with an item handler on that side (a
     * silo, mill, trough, crate, chest, another auger or a belt), or a cart, wagon or trailer parked there. With nothing there, the
     * spout pours it out onto the ground. A solid block with nowhere to put it blocks the spout. Gives back what couldn't be handed
     * on.
     */
    private ItemStack deliver(BlockPos spout, ItemStack stack) {
        Direction facing = getFacing();
        BlockPos front = spout.relative(facing);
        if (!level.isLoaded(front)) {
            return stack;
        }
        IItemHandler into = level.getCapability(Capabilities.ItemHandler.BLOCK, front, facing.getOpposite());
        if (into != null) {
            if (intakeOf(level, front) == this) {
                return stack; // An auger turned back into itself.
            }
            return ItemHandlerHelper.insertItemStacked(into, stack, false);
        }
        IItemHandler parked = Conveying.parkedStorage(level, front, facing.getOpposite());
        if (parked != null) {
            return ItemHandlerHelper.insertItemStacked(parked, stack, false);
        }
        if (level.getBlockState(front).getCollisionShape(level, front).isEmpty()) {
            Vec3 mouth = Vec3.atCenterOf(spout).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.75));
            ItemEntity poured = new ItemEntity(level, mouth.x, mouth.y - (facing.getAxis().isHorizontal() ? 0.2 : 0.0), mouth.z, stack);
            poured.setDeltaMovement(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.1));
            poured.setDefaultPickUpDelay();
            level.addFreshEntity(poured);
            level.playSound(null, spout, SoundEvents.SAND_FALL, SoundSource.BLOCKS, 0.4F, 1.4F);
            return ItemStack.EMPTY;
        }
        return stack;
    }

    // --- What it moves

    /** Whether this auger moves {@code stack}: anything, unless it's been set to move only one item. */
    public boolean moves(ItemStack stack) {
        return filter.isEmpty() || stack.is(filter.getItem());
    }

    public ItemStack getFilter() {
        return filter;
    }

    /** Sets this auger to move only {@code stack}'s item. If it already did, it moves anything again. Whether it's now set to it. */
    public boolean toggleFilter(ItemStack stack) {
        if (!filter.isEmpty() && stack.is(filter.getItem())) {
            filter = ItemStack.EMPTY;
        } else {
            filter = stack.copyWithCount(1);
        }
        setChanged();
        showFilter();
        return !filter.isEmpty();
    }

    /** Sends the item this auger moves to the client, which shows it on the intake. */
    private void showFilter() {
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** How many items are on their way up the tube. */
    public int itemsInTube() {
        int count = 0;
        for (Batch batch : batches) {
            count += batch.stack.getCount();
        }
        return count;
    }

    /** Whether the batch at the spout is waiting, with nowhere to go. */
    public boolean isBacked() {
        return !batches.isEmpty() && batches.getFirst().ticksLeft <= 0;
    }

    /** Everything in the tube, emptied out of it (when the intake is broken). */
    public List<ItemStack> takeEverything() {
        List<ItemStack> all = new ArrayList<>();
        for (Batch batch : batches) {
            all.add(batch.stack);
        }
        batches.clear();
        return all;
    }

    /**
     * Puts {@code stack} into the tube at the intake, as a new batch with the whole way to go (or onto the last batch, if it's the
     * same item and only just in). Gives back what doesn't fit.
     */
    ItemStack accept(ItemStack stack, boolean simulate) {
        int length = length();
        if (stack.isEmpty() || length == 0) {
            return stack;
        }
        int travel = length * TICKS_PER_LENGTH;
        if (!batches.isEmpty()) {
            Batch last = batches.getLast();
            if (last.ticksLeft >= travel - interval() && ItemStack.isSameItemSameComponents(last.stack, stack)
                    && last.stack.getCount() < last.stack.getMaxStackSize()) {
                int room = last.stack.getMaxStackSize() - last.stack.getCount();
                int moved = Math.min(room, stack.getCount());
                if (!simulate) {
                    last.stack.grow(moved);
                    setChanged();
                }
                return stack.copyWithCount(stack.getCount() - moved);
            }
        }
        if (batches.size() >= MAX_BATCHES) {
            return stack;
        }
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize());
        if (!simulate) {
            batches.add(new Batch(stack.copyWithCount(moved), travel));
            setChanged();
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    // --- Telling the player

    /** How this auger is doing: its length, what's in the tube, what it moves, and what turns it. */
    public Component describe() {
        int length = length();
        if (length == 0) {
            return Component.translatable("block.reikosfarming.grain_auger.too_long", MAX_LENGTH);
        }
        Component moving = filter.isEmpty() ? Component.translatable("block.reikosfarming.grain_auger.anything") : filter.getHoverName();
        MutableComponent message = Component.translatable("block.reikosfarming.grain_auger.status", length, itemsInTube(), moving);
        if (level != null && level.hasNeighborSignal(worldPosition)) {
            message.append(" ").append(Component.translatable("block.reikosfarming.grain_auger.stopped"));
        } else if (isBacked()) {
            message.append(" ").append(Component.translatable("block.reikosfarming.grain_auger.backed_up"));
        } else if (level != null) {
            MillPower.Power turnedBy = MillPower.at(level, worldPosition);
            if (turnedBy.turning()) {
                message.append(" ").append(Component.translatable("block.reikosfarming.grain_auger." + turnedBy.messageKey()));
            }
        }
        return message;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (Batch batch : batches) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", batch.stack.save(registries));
            entry.putInt("Ticks", batch.ticksLeft);
            list.add(entry);
        }
        tag.put("Batches", list);
        if (!filter.isEmpty()) {
            tag.put("Filter", filter.save(registries));
        }
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        batches.clear();
        ListTag list = tag.getList("Batches", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (!stack.isEmpty()) {
                batches.add(new Batch(stack, Math.max(0, entry.getInt("Ticks"))));
            }
        }
        filter = tag.contains("Filter") ? ItemStack.parseOptional(registries, tag.getCompound("Filter")) : ItemStack.EMPTY;
        cooldown = Math.max(0, tag.getInt("Cooldown"));
    }

    /** The client only needs to know what the auger moves. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!filter.isEmpty()) {
            tag.put("Filter", filter.save(registries));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Hoppers, belts and other augers put items into the tube

    /** The item handler on every face of every length: it puts items into the auger's tube at its intake. */
    @Nullable
    public IItemHandler itemHandler(@Nullable Direction side) {
        return itemHandler;
    }

    private final class AugerItemHandler implements IItemHandler {
        @Nullable
        private GrainAugerBlockEntity intake() {
            return level == null ? null : intakeOf(level, worldPosition);
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            GrainAugerBlockEntity intake = intake();
            if (intake == null || stack.isEmpty() || !intake.moves(stack)) {
                return stack;
            }
            return intake.accept(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            GrainAugerBlockEntity intake = intake();
            return intake != null && intake.moves(stack);
        }
    }
}
