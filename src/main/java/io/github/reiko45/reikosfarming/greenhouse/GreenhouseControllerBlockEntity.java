package io.github.reiko45.reikosfarming.greenhouse;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tags.ModTags;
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
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * Checks the greenhouse in front of a Greenhouse Controller every {@value #SCAN_INTERVAL} ticks,
 * shows the result on the screen, and runs climate control while the greenhouse is sealed under
 * a glass roof: every crop inside gets an extra chance to grow ({@code greenhouseControllerGrowthChance}).
 *
 * <p>Nothing is saved: a controller checks again soon after its chunk loads.
 */
public class GreenhouseControllerBlockEntity extends BlockEntity {
    /** Ticks between checks (5 seconds). */
    public static final int SCAN_INTERVAL = 100;

    /** Controllers whose greenhouse is working right now, by level. Server only. */
    private static final Map<Level, Set<GreenhouseControllerBlockEntity>> WORKING = new WeakHashMap<>();

    private GreenhouseScan scan = GreenhouseScan.unchecked();
    private int timer;

    public GreenhouseControllerBlockEntity(BlockPos pos, BlockState state) {
        super(IndoorFarming.GREENHOUSE_CONTROLLER_BLOCK_ENTITY.get(), pos, state);
        // The first check comes within a second of loading, spread out so controllers don't all check at once.
        timer = SCAN_INTERVAL - 10 - Math.floorMod(pos.hashCode(), 10);
    }

    /** What the last check found. */
    public GreenhouseScan getScan() {
        return scan;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, GreenhouseControllerBlockEntity controller) {
        if (++controller.timer >= SCAN_INTERVAL) {
            controller.rescan();
        }
    }

    /** Checks the greenhouse now, updates the screen and climate control, and returns what it found. */
    public GreenhouseScan rescan() {
        timer = 0;
        if (level == null || level.isClientSide()) {
            return scan;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(GreenhouseControllerBlock.FACING)) {
            return scan;
        }
        scan = GreenhouseScan.scan(level, worldPosition, state.getValue(GreenhouseControllerBlock.FACING), Config.GREENHOUSE_MAX_SIZE.get());
        Set<GreenhouseControllerBlockEntity> working = WORKING.computeIfAbsent(level, key -> new HashSet<>());
        if (scan.working()) {
            working.add(this);
        } else {
            working.remove(this);
        }
        if (state.getValue(GreenhouseControllerBlock.STATUS) != scan.status()) {
            level.setBlock(worldPosition, state.setValue(GreenhouseControllerBlock.STATUS, scan.status()), Block.UPDATE_ALL);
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
            Set<GreenhouseControllerBlockEntity> working = WORKING.get(level);
            if (working != null) {
                working.remove(this);
            }
        }
        scan = GreenhouseScan.unchecked();
    }

    /** Lets go of a level's controllers when the level closes. */
    public static void forget(LevelAccessor level) {
        WORKING.remove(level);
    }

    /** The controllers whose greenhouse is working in {@code level} (for tests). */
    public static Set<GreenhouseControllerBlockEntity> working(Level level) {
        return Collections.unmodifiableSet(WORKING.getOrDefault(level, Set.of()));
    }

    /**
     * Climate control: a crop inside a working greenhouse that failed its own growth roll (and
     * the glass's) gets another chance. Several controllers in one greenhouse don't add up.
     */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        LevelAccessor accessor = event.getLevel();
        if (!(accessor instanceof Level level) || level.isClientSide() || event.getResult() != CropGrowEvent.Pre.Result.DEFAULT) {
            return;
        }
        Set<GreenhouseControllerBlockEntity> working = WORKING.get(level);
        if (working == null || working.isEmpty() || !event.getState().is(ModTags.Blocks.WATERABLE)) {
            return;
        }
        long pos = event.getPos().asLong();
        for (GreenhouseControllerBlockEntity controller : working) {
            if (controller.scan.inside().contains(pos)) {
                if (level.getRandom().nextDouble() < Config.GREENHOUSE_CONTROLLER_GROWTH_CHANCE.get()) {
                    event.setResult(CropGrowEvent.Pre.Result.GROW);
                }
                return;
            }
        }
    }
}
