package io.github.reiko45.reikosfarming.compost;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What's in a Turning Bin: the pile of scraps, the Manure in it, and the Fertilizer it has made.
 *
 * <ul>
 *   <li>Everything that composts goes in, worth what it would be in a composter: a carrot is 65 points, a seed 30, a
 *       cake or a Manure 100. {@value #BATCH} points (seven composter levels) make one batch, which rots into
 *       {@value #FERTILIZER_PER_BATCH} Fertilizer: twice what the same scraps make in a Compost Bin. The pile holds
 *       {@value #BATCHES_HELD} batches' worth.</li>
 *   <li>A batch takes {@code turningBinTime} ticks while the pile has air. Turning the drum (by hand, a redstone pulse,
 *       or a Windmill above on Mill Shafts) airs it for {@value #AIR_TIME} ticks; left unturned it rots at a quarter of
 *       the speed.</li>
 *   <li>A Manure in the pile heats the batch: a hot batch rots {@value #HOT_SPEED} times as fast. Each batch uses up
 *       the heat of one Manure.</li>
 * </ul>
 */
public class TurningBinBlockEntity extends BlockEntity {
    /** Points an item that always composts (a cake, a Manure) is worth. */
    public static final int POINTS_PER_ITEM = 100;
    /** Points in one batch: seven composter levels, like a Compost Bin's. */
    public static final int BATCH = 700;
    public static final int BATCHES_HELD = 4;
    public static final int MAX_MATTER = BATCH * BATCHES_HELD;
    /** The most Manure the pile holds, to heat the batches to come. */
    public static final int MAX_MANURE = 16;
    /** The most Fertilizer it keeps before it stops: one stack. */
    public static final int MAX_FERTILIZER = 64;
    public static final int FERTILIZER_PER_BATCH = 2;
    /** Ticks a turn keeps the pile aired: a minute. */
    public static final int AIR_TIME = 1200;
    /** How fast a pile that hasn't been turned lately rots. */
    public static final float STALE_SPEED = 0.25F;
    /** How many times as fast a batch with Manure in it rots. */
    public static final float HOT_SPEED = 3.0F;
    /** Block event that spins the drum round once on the client. */
    public static final int SPIN_EVENT = 1;
    /** How far the drum turns each tick while a windmill turns it, and while a hand turn spins it. */
    private static final float WIND_DEGREES = 4.0F;
    private static final float HAND_DEGREES = 24.0F;
    private static final int INTERVAL = 20;

    private final IItemHandler itemHandler = new BinItemHandler();
    /** Points of scraps in the pile, the batch rotting now included. */
    private int matter;
    /** Manure in the pile waiting to heat a batch. */
    private int manure;
    private int fertilizer;
    /** How far the batch has rotted, in ticks at full speed. */
    private float progress;
    /** Whether the batch rotting now has Manure in it. */
    private boolean hot;
    /** Ticks of air left from the last turn. */
    private int air;
    /** Whether a windmill above was turning it when last looked, once a second. */
    private boolean windTurning;
    private int clock;

    // Client only: the drum's angle, and how much of a hand turn it has still to spin.
    private float angle;
    private float lastAngle;
    private float spinLeft;

    public TurningBinBlockEntity(BlockPos pos, BlockState state) {
        super(Composting.TURNING_BIN_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public int getMatter() {
        return matter;
    }

    public int getManure() {
        return manure;
    }

    public int getFertilizer() {
        return fertilizer;
    }

    public float getProgress() {
        return progress;
    }

    public boolean isHot() {
        return hot;
    }

    /** Whether the pile has air: turned within the last minute, or turned by a windmill. */
    public boolean isAired() {
        return air > 0 || windTurning;
    }

    /** Whether a batch is rotting: there's a batch's worth of scraps, and room for its Fertilizer. */
    public boolean isComposting() {
        return matter >= BATCH && fertilizer + FERTILIZER_PER_BATCH <= MAX_FERTILIZER;
    }

    /** How fast the batch rots now: 1 is aired and without Manure. */
    public float speed() {
        return (isAired() ? 1.0F : STALE_SPEED) * (hot ? HOT_SPEED : 1.0F);
    }

    // --- Filling

    /** What {@code stack} is worth in the pile, in points: 0 if it doesn't compost. */
    public static int pointsFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Composting.MANURE.get())) {
            return POINTS_PER_ITEM;
        }
        return Math.round(CompostBinBlock.compostChance(stack) * POINTS_PER_ITEM);
    }

    public static boolean composts(ItemStack stack) {
        return pointsFor(stack) > 0;
    }

    /** How many of {@code stack} fit in the pile. */
    public int room(ItemStack stack) {
        int points = pointsFor(stack);
        if (points <= 0) {
            return 0;
        }
        int fits = Math.min(stack.getCount(), (MAX_MATTER - matter) / points);
        if (stack.is(Composting.MANURE.get())) {
            fits = Math.min(fits, MAX_MANURE - manure);
        }
        return Math.max(0, fits);
    }

    /** Puts as much of {@code stack} in the pile as fits. Doesn't change {@code stack}: returns how many went in. */
    public int add(ItemStack stack, boolean simulate) {
        int fits = room(stack);
        if (fits <= 0 || simulate) {
            return fits;
        }
        matter += fits * pointsFor(stack);
        if (stack.is(Composting.MANURE.get())) {
            manure += fits;
        }
        setChanged();
        updateState();
        return fits;
    }

    /** Takes all the Fertilizer out. */
    public ItemStack takeFertilizer() {
        if (fertilizer <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = new ItemStack(ModRegistries.FERTILIZER.get(), fertilizer);
        fertilizer = 0;
        setChanged();
        updateState();
        return taken;
    }

    // --- Turning and rotting

    /** Turns the drum once: airs the pile for a minute, and spins the drum round for everyone to see. */
    public void turn() {
        air = AIR_TIME;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), SPIN_EVENT, 0);
            level.playSound(null, worldPosition, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.7F, 0.6F);
            level.playSound(null, worldPosition, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.6F, 0.8F);
            updateState();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TurningBinBlockEntity bin) {
        if (++bin.clock >= INTERVAL) {
            bin.clock = 0;
            WindmillBlockEntity windmill = GrainMillBlockEntity.windmillAbove(level, pos);
            boolean turning = windmill != null && windmill.getSpeed() > 0.0F;
            if (turning != bin.windTurning) {
                bin.windTurning = turning;
                bin.updateState();
            }
        }
        bin.rot(1);
    }

    /** Lets the pile rot for {@code ticks} ticks, as it would on its own. Returns the batches finished. */
    public int rot(int ticks) {
        int finished = 0;
        for (int tick = 0; tick < ticks; tick++) {
            if (air > 0) {
                air--;
            }
            if (!isComposting()) {
                continue;
            }
            if (!hot && manure > 0) {
                manure--;
                hot = true;
                updateState();
            }
            progress += speed();
            if (progress >= Composting.turningBinTime()) {
                finishBatch();
                finished++;
            }
        }
        if (ticks > 0) {
            setChanged();
        }
        return finished;
    }

    private void finishBatch() {
        matter -= BATCH;
        fertilizer += FERTILIZER_PER_BATCH;
        progress = 0.0F;
        hot = false;
        if (level != null && !level.isClientSide()) {
            level.playSound(null, worldPosition, SoundEvents.COMPOSTER_READY, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        updateState();
    }

    /** Keeps the block's look in step: steam while a hot batch rots, and the drum turning in the wind. */
    private void updateState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(TurningBinBlock.HOT)) {
            return;
        }
        BlockState after = state.setValue(TurningBinBlock.HOT, hot && isComposting()).setValue(TurningBinBlock.WIND, windTurning);
        if (after != state) {
            level.setBlock(worldPosition, after, Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    /** How the pile is doing, for the player who turns it. */
    public Component status() {
        Component pile;
        if (fertilizer + FERTILIZER_PER_BATCH > MAX_FERTILIZER) {
            pile = Component.translatable("block.reikosfarming.turning_bin.full");
        } else if (matter <= 0) {
            pile = Component.translatable("block.reikosfarming.turning_bin.empty");
        } else if (matter < BATCH) {
            pile = Component.translatable("block.reikosfarming.turning_bin.filling", matter * 100 / BATCH);
        } else {
            int done = Math.min(99, Math.round(progress * 100.0F / Composting.turningBinTime()));
            String key = !isAired() ? "stale" : hot || manure > 0 ? "hot" : "composting";
            pile = Component.translatable("block.reikosfarming.turning_bin." + key, done);
        }
        int batches = matter / BATCH;
        Component waiting = fertilizer > 0 ? Component.translatable("block.reikosfarming.turning_bin.ready", fertilizer)
                : batches > 1 ? Component.translatable("block.reikosfarming.turning_bin.batches", batches)
                : Component.translatable("block.reikosfarming.turning_bin.manure", manure);
        return Component.translatable("block.reikosfarming.turning_bin.status", pile, waiting);
    }

    /** The Turning Bin a windmill at {@code pos} turns, down its column of Mill Shafts, or null. */
    @Nullable
    public static TurningBinBlockEntity binBelow(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int shafts = 0;
        while (true) {
            cursor.move(0, -1, 0);
            if (!level.isLoaded(cursor)) {
                return null;
            }
            BlockState state = level.getBlockState(cursor);
            if (state.is(Milling.MILL_SHAFT.get()) && shafts < Config.MILL_SHAFT_LENGTH.get()) {
                shafts++;
                continue;
            }
            return level.getBlockEntity(cursor) instanceof TurningBinBlockEntity bin ? bin : null;
        }
    }

    // --- The drum, on the client

    public static void clientTick(Level level, BlockPos pos, BlockState state, TurningBinBlockEntity bin) {
        bin.lastAngle = bin.angle;
        if (state.hasProperty(TurningBinBlock.WIND) && state.getValue(TurningBinBlock.WIND)) {
            bin.angle += WIND_DEGREES;
        }
        if (bin.spinLeft > 0.0F) {
            float step = Math.min(bin.spinLeft, HAND_DEGREES);
            bin.angle += step;
            bin.spinLeft -= step;
        }
        if (bin.angle >= 360.0F) {
            bin.angle -= 360.0F;
            bin.lastAngle -= 360.0F;
        }
    }

    /** The drum's angle about its axle, in degrees. */
    public float getAngle(float partialTick) {
        return lastAngle + (angle - lastAngle) * partialTick;
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == SPIN_EVENT) {
            spinLeft += 360.0F;
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Matter", matter);
        tag.putInt("Manure", manure);
        tag.putInt("Fertilizer", fertilizer);
        tag.putFloat("Progress", progress);
        tag.putBoolean("Hot", hot);
        tag.putInt("Air", air);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        matter = Math.clamp(tag.getInt("Matter"), 0, MAX_MATTER);
        manure = Math.clamp(tag.getInt("Manure"), 0, MAX_MANURE);
        fertilizer = Math.clamp(tag.getInt("Fertilizer"), 0, MAX_FERTILIZER);
        progress = tag.getFloat("Progress");
        hot = tag.getBoolean("Hot");
        air = tag.getInt("Air");
    }

    /** Scraps and Manure go in (slot 0), Fertilizer comes out (slot 1); never the other way round. */
    private final class BinItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 1 && fertilizer > 0 ? new ItemStack(ModRegistries.FERTILIZER.get(), fertilizer) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty()) {
                return stack;
            }
            int taken = add(stack, simulate);
            return taken <= 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || fertilizer <= 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, fertilizer);
            if (!simulate) {
                fertilizer -= taken;
                setChanged();
                updateState();
            }
            return new ItemStack(ModRegistries.FERTILIZER.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? MAX_MATTER : MAX_FERTILIZER;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && composts(stack);
        }
    }
}
