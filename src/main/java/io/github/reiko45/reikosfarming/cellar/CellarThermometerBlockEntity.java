package io.github.reiko45.reikosfarming.cellar;

import io.github.reiko45.reikosfarming.Config;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Checks the room a Cellar Thermometer hangs in every {@value #SCAN_INTERVAL} ticks and shows the reading. While the room
 * is a root cellar, everything in it can ask {@link RootCellars#isInCellar}.
 *
 * <p>Nothing is saved: a thermometer checks again soon after its chunk loads.
 */
public class CellarThermometerBlockEntity extends BlockEntity {
    /** Ticks between checks (5 seconds). */
    public static final int SCAN_INTERVAL = 100;

    /** Thermometers whose room is a root cellar right now, by level. Server only. */
    private static final Map<Level, Set<CellarThermometerBlockEntity>> WORKING = new WeakHashMap<>();

    private CellarScan scan = CellarScan.unchecked();
    private int timer;

    public CellarThermometerBlockEntity(BlockPos pos, BlockState state) {
        super(RootCellars.THERMOMETER_BLOCK_ENTITY.get(), pos, state);
        // The first check comes within a second of loading, spread out so thermometers don't all check at once.
        timer = SCAN_INTERVAL - 10 - Math.floorMod(pos.hashCode(), 10);
    }

    /** What the last check found. */
    public CellarScan getScan() {
        return scan;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CellarThermometerBlockEntity thermometer) {
        if (++thermometer.timer >= SCAN_INTERVAL) {
            thermometer.rescan();
        }
    }

    /** Checks the room now, updates the reading, and returns what it found. */
    public CellarScan rescan() {
        timer = 0;
        if (level == null || level.isClientSide()) {
            return scan;
        }
        scan = CellarScan.scan(level, worldPosition, Config.ROOT_CELLAR_MAX_SIZE.get(), Config.ROOT_CELLAR_MIN_EARTH.get());
        Set<CellarThermometerBlockEntity> working = WORKING.computeIfAbsent(level, key -> new HashSet<>());
        if (scan.working()) {
            working.add(this);
        } else {
            working.remove(this);
        }
        BlockState state = getBlockState();
        if (state.hasProperty(CellarThermometerBlock.STATUS) && state.getValue(CellarThermometerBlock.STATUS) != scan.status()) {
            level.setBlock(worldPosition, state.setValue(CellarThermometerBlock.STATUS, scan.status()), Block.UPDATE_ALL);
        }
        return scan;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        stopWorking();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        stopWorking();
    }

    private void stopWorking() {
        if (level != null) {
            Set<CellarThermometerBlockEntity> working = WORKING.get(level);
            if (working != null) {
                working.remove(this);
            }
        }
        scan = CellarScan.unchecked();
    }

    /** Lets go of a level's thermometers when the level closes. */
    public static void forget(LevelAccessor level) {
        WORKING.remove(level);
    }

    /** The thermometers whose room is a root cellar in {@code level}. */
    public static Set<CellarThermometerBlockEntity> working(Level level) {
        return Collections.unmodifiableSet(WORKING.getOrDefault(level, Set.of()));
    }
}
