package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Bale Stacker on a Farm Tractor: a flat bed on a pair of wheels, with a loading arm on its right that reaches out beside the
 * tractor and lifts bales up onto the bed. Lowered and driven along a line of bales, so they pass {@code -PICKUP_ASIDE} blocks to
 * the right of the tractor's line (where the {@link BaleWrapperEntity Bale Wrapper} sets them down), it picks up the bales lying
 * there ({@link BaleWrapping#STACKER_BALES}: hay and straw bales, wrapped bales and haylage) one at a time, but never one out of
 * a stack. Once it holds {@value #CAPACITY} it tips its bed up and stands them on the ground behind it as one neat stack,
 * {@value #ACROSS} by {@value #ALONG} and {@value #HIGH} high, squared to the way it's heading. The driver's
 * {@link FrontLoaders#KEY_NAME front-loader key} sets down what it holds at any time, as a shorter stack.
 *
 * <p>Wrapped bales on the bed keep how far they've fermented, and carry on once they're set down. Bales on the bed stay with it
 * when it's taken off.
 */
public class BaleStackerEntity extends AttachmentEntity {
    /** A stack is this many bales across, this many long, and this many high. */
    public static final int ACROSS = 2;
    public static final int ALONG = 2;
    public static final int HIGH = 3;
    /** How many bales its bed holds: one stack's worth. */
    public static final int CAPACITY = ACROSS * ALONG * HIGH;
    /** How far to the driver's left of its middle its loading arm reaches (to the right, being negative). */
    public static final double PICKUP_ASIDE = BaleWrapperEntity.DROP_ASIDE;
    /** Half the width its arm picks up from: a block, wherever the arm's line falls. */
    private static final double PICKUP_HALF_WIDTH = 0.25;
    /** How far behind its middle the near end of a stack it sets down is. */
    public static final double STACK_BEHIND = 1.5;
    /** How long its bed takes to tip up and come down again, setting a stack down, in ticks. */
    public static final int TIP_TICKS = 24;
    /** The entity event that tells players nearby it's set a stack down, so its bed tips. */
    private static final byte TIP_EVENT = 70;

    /** The bales on its bed, as players nearby see them: their block states' ids. */
    private static final EntityDataAccessor<CompoundTag> DATA_LOAD = SynchedEntityData.defineId(BaleStackerEntity.class,
            EntityDataSerializers.COMPOUND_TAG);

    /** The bales on its bed, in the order they're stacked: the bottom layer first. */
    private final List<BlockState> load = new ArrayList<>();
    /** Set once the driver's been told there's no room for a stack here, so it isn't said every tick. */
    private boolean saidNoRoom;
    /** How many bales went into the last stack it set down. */
    private int stacked;
    /** On the client: how far through tipping its bed it is, counting down. */
    private int tipping;

    public BaleStackerEntity(EntityType<? extends BaleStackerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LOAD, new CompoundTag());
    }

    @Override
    public Item item() {
        return BaleWrapping.BALE_STACKER.get();
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.bale_stacker.lowered", CAPACITY);
    }

    /** On the back of its bed. */
    @Override
    public double rearHitch() {
        return 20.0 / 16.0;
    }

    /** Its arm picks up one line of bales. */
    @Override
    public double halfWidth() {
        return PICKUP_HALF_WIDTH;
    }

    /** Out to the right, where its arm reaches. */
    @Override
    protected double workAside() {
        return PICKUP_ASIDE;
    }

    /** Its wheels, five pixels across, turn as it goes. */
    @Override
    public float spinPerBlock() {
        return 16.0F / 5.0F;
    }

    /** It has nothing for wings to widen. */
    @Override
    public boolean fitWings(Player player, ItemStack kit) {
        player.displayClientMessage(Component.translatable("attachment.reikosfarming.wings.unfit", getName()), true);
        return false;
    }

    // ---- its load

    /** The bales on its bed, bottom layer first, as this side sees them. */
    public List<BlockState> load() {
        if (!level().isClientSide()) {
            return Collections.unmodifiableList(load);
        }
        List<BlockState> seen = new ArrayList<>();
        for (int id : entityData.get(DATA_LOAD).getIntArray("Bales")) {
            seen.add(Block.stateById(id));
        }
        return seen;
    }

    private void loadChanged() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Bales", load.stream().mapToInt(Block::getId).toArray());
        entityData.set(DATA_LOAD, tag);
    }

    /** Whether its bed holds a whole stack. */
    public boolean isFull() {
        return load.size() >= CAPACITY;
    }

    // ---- picking bales up

    @Override
    protected void serverTick(CarEntity tractor) {
        if (isFull() && tractor.getControllingPassenger() instanceof Player driver) {
            setDown((ServerLevel) level(), driver);
        }
        super.serverTick(tractor);
    }

    @Override
    protected boolean canWork(Player driver) {
        return !isFull();
    }

    /** Picks up the bale lying on {@code ground}, if there's one, it isn't part of a stack, and there's room on the bed. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos spot = ground.above();
        BlockState state = level.getBlockState(spot);
        if (!state.is(BaleWrapping.STACKER_BALES) || level.getBlockState(spot.above()).is(BaleWrapping.STACKER_BALES) || isFull()
                || !mayChange(level, spot, driver)) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, spot, Block.getId(state));
        // Taken away whole: it's on the bed now, not broken, so it drops nothing.
        level.setBlock(spot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_DESTROY, spot, GameEvent.Context.of(driver, state));
        load.add(state);
        loadChanged();
        return true;
    }

    // ---- setting a stack down

    /**
     * The driver's front-loader key, from the seat, when the tractor has a Bale Stacker on it (and no Front Loader, Snow Plow or
     * Grain Cart to work): sets down the bales it holds as a stack, however many.
     */
    public void setDownFromSeat(Player driver) {
        if (load.isEmpty()) {
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.bale_stacker.empty"), true);
            return;
        }
        saidNoRoom = false;
        if (setDown((ServerLevel) level(), driver)) {
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.bale_stacker.stacked", stacked), true);
        }
    }

    /**
     * Sets down the bales on its bed as a stack behind it, on open, level ground (one down or up a slope will do). Returns false,
     * and tells the driver once, if there's no room for it here.
     */
    public boolean setDown(ServerLevel level, Player driver) {
        if (load.isEmpty()) {
            return false;
        }
        List<BlockPos> cells = null;
        for (int dy : new int[] {0, -1, 1}) {
            List<BlockPos> tried = cells(dy, load.size());
            if (fits(level, tried, driver)) {
                cells = tried;
                break;
            }
        }
        if (cells == null) {
            if (!saidNoRoom) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.bale_stacker.no_room"), true);
                saidNoRoom = true;
            }
            return false;
        }
        saidNoRoom = false;
        for (int i = 0; i < cells.size(); i++) {
            BlockState bale = load.get(i);
            level.setBlock(cells.get(i), bale, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_PLACE, cells.get(i), GameEvent.Context.of(driver, bale));
        }
        stacked = cells.size();
        load.clear();
        loadChanged();
        level.broadcastEntityEvent(this, TIP_EVENT);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.7F);
        level.playSound(null, cells.get(0), SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        return true;
    }

    /**
     * Where the bales go in a stack of {@code count} set down behind it, {@code dy} blocks up from where it stands: the bottom layer
     * first, near end first, from the tractor's line out to the right.
     */
    public List<BlockPos> cells(int dy, int count) {
        Direction facing = Direction.fromYRot(getYRot());
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();
        Vec3 near = position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(STACK_BEHIND));
        BlockPos base = BlockPos.containing(near.x, getY() + 0.5, near.z).above(dy);
        List<BlockPos> cells = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int layer = i / (ACROSS * ALONG);
            int cell = i % (ACROSS * ALONG);
            cells.add(base.relative(right, cell % ACROSS).relative(back, cell / ACROSS).above(layer));
        }
        return cells;
    }

    /** Whether a stack fits in {@code cells}: each one open, the bottom ones on firm ground, nobody there, nor a trailer. */
    private static boolean fits(ServerLevel level, List<BlockPos> cells, Player driver) {
        int bottom = cells.get(0).getY();
        for (BlockPos cell : cells) {
            if (!BaleWrapping.isOpen(level, cell) || cell.getY() == bottom && !BaleWrapping.isFirm(level, cell.below())
                    || !BaleWrapping.maySetDown(level, cell, driver)
                    || !level.getEntitiesOfClass(FarmTrailerEntity.class, new AABB(cell)).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ---- the client side

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TIP_EVENT) {
            tipping = TIP_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        if (tipping > 0) {
            tipping--;
        }
    }

    /** How far its bed is tipped up, 0 flat to 1 upright, as it sets a stack down. */
    public float tip(float partialTick) {
        if (tipping <= 0) {
            return 0.0F;
        }
        float done = (TIP_TICKS - tipping + partialTick) / TIP_TICKS;
        return Mth.sin(Mth.clamp(done, 0.0F, 1.0F) * Mth.PI);
    }

    // ---- keeping its load

    /** Loads the bales kept on {@code stack} onto its bed, as many as it holds. */
    @Override
    public void loadFromItem(ItemStack stack) {
        super.loadFromItem(stack);
        for (ItemStack bales : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            if (!(bales.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            BlockState state = bales.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                    .apply(blockItem.getBlock().defaultBlockState());
            for (int i = 0; i < bales.getCount() && !isFull(); i++) {
                load.add(state);
            }
        }
        loadChanged();
    }

    /** Its item, with the bales on its bed kept in it. */
    @Override
    public ItemStack toItem() {
        ItemStack stack = super.toItem();
        if (!load.isEmpty()) {
            List<ItemStack> bales = new ArrayList<>();
            for (BlockState state : load) {
                ItemStack bale = BaleWrapping.asItem(state);
                ItemStack same = bales.stream().filter(held -> ItemStack.isSameItemSameComponents(held, bale)
                        && held.getCount() < held.getMaxStackSize()).findFirst().orElse(null);
                if (same != null) {
                    same.grow(1);
                } else {
                    bales.add(bale);
                }
            }
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(bales));
        }
        return stack;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        load.clear();
        ListTag bales = tag.getList("Bales", Tag.TAG_COMPOUND);
        for (int i = 0; i < bales.size() && !isFull(); i++) {
            BlockState state = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), bales.getCompound(i));
            if (!state.isAir()) {
                load.add(state);
            }
        }
        loadChanged();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!load.isEmpty()) {
            ListTag bales = new ListTag();
            for (BlockState state : load) {
                bales.add(NbtUtils.writeBlockState(state));
            }
            tag.put("Bales", bales);
        }
    }
}
