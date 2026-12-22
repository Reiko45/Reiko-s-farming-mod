package io.github.reiko45.reikosfarming.growlight;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.river.EelTankBlock;
import io.github.reiko45.reikosfarming.smallpet.HamsterCageBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Grow Lights that touch, face to face, edge or end, make one string of lights that shares its power.
 *
 * <p>Every {@value #INTERVAL} ticks each string is looked over once: the Windmills and Water Wheels turning any of its lights add
 * up, with the electric eels in the Eel Tanks beside them, and each at full speed keeps {@code growLightsPerMill} of them lit, the
 * ones nearest the power first. The rest stay dark, as do lights a redstone signal switches off.
 *
 * <p>It also keeps track of which lights are lit, chunk by chunk, so a crop can ask quickly whether one shines on it
 * ({@link #isLitOver}).
 */
public final class GrowLightNetwork {
    /** Ticks between looks at the strings of lights. */
    public static final int INTERVAL = 40;
    /** Most lights one string can hold. Past that, lights further along aren't part of it. */
    public static final int MAX_LIGHTS = 256;

    /** The lights already looked at this tick, in each level, so a string is looked over only once. */
    private static final Map<LevelAccessor, Pass> PASSES = new WeakHashMap<>();
    /** The lit lights in each level, by chunk. */
    private static final Map<LevelAccessor, Long2ObjectMap<LongSet>> LIT = new WeakHashMap<>();

    private record Pass(long time, LongSet done) {
    }

    private GrowLightNetwork() {
    }

    /** One string of lights: its lights, nearest the power first; what powers it; and which of its lights are lit. */
    public record Survey(List<BlockPos> lights, float power, int feeds, MillPower.Source source, int capacity, Set<BlockPos> lit,
            int switchedOff) {
        public int size() {
            return lights.size();
        }
    }

    /** Looks over the string of lights the light at {@code start} belongs to, without changing any. */
    public static Survey survey(Level level, BlockPos start) {
        List<BlockPos> lights = string(level, start);
        float power = 0.0F;
        float strongest = 0.0F;
        MillPower.Source source = MillPower.Source.NONE;
        List<BlockPos> fed = new ArrayList<>();
        for (BlockPos light : lights) {
            MillPower.Power turning = MillPower.at(level, light);
            if (turning.turning()) {
                power += turning.speed();
                fed.add(light);
                if (turning.speed() > strongest) {
                    strongest = turning.speed();
                    source = turning.source();
                }
            }
        }
        // An electric eel keeps as many going as a mill does, and a hamster in its wheel half as many, whichever of them they're beside.
        Set<BlockPos> tanks = new HashSet<>();
        for (BlockPos light : lights) {
            for (Direction side : Direction.values()) {
                BlockPos tank = light.relative(side);
                boolean eel = EelTankBlock.isPowering(level, tank);
                if ((eel || HamsterCageBlock.isPowering(level, tank)) && tanks.add(tank)) {
                    float strength = eel ? 1.0F : HamsterCageBlock.WHEEL_POWER;
                    power += strength;
                    fed.add(light);
                    if (strongest < strength) {
                        strongest = strength;
                        source = eel ? MillPower.Source.EEL : MillPower.Source.HAMSTER;
                    }
                }
            }
        }
        int capacity = (int) Math.floor(power * Config.GROW_LIGHTS_PER_MILL.get() + 1.0E-4);
        List<BlockPos> ordered = nearestPowerFirst(level, lights, fed);
        Set<BlockPos> lit = new HashSet<>();
        int switchedOff = 0;
        for (BlockPos light : ordered) {
            if (level.getBlockState(light).getValue(GrowLightBlock.POWERED)) {
                switchedOff++;
            } else if (lit.size() < capacity) {
                lit.add(light);
            }
        }
        return new Survey(ordered, power, fed.size(), source, capacity, lit, switchedOff);
    }

    /** The lights joined to the one at {@code start}, itself first, then outwards, at most {@value #MAX_LIGHTS}. */
    public static List<BlockPos> string(Level level, BlockPos start) {
        Set<BlockPos> seen = new LinkedHashSet<>();
        if (!(level.getBlockState(start).getBlock() instanceof GrowLightBlock)) {
            return List.of();
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start.immutable());
        queue.add(start.immutable());
        while (!queue.isEmpty() && seen.size() < MAX_LIGHTS) {
            BlockPos pos = queue.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (seen.size() < MAX_LIGHTS && level.isLoaded(next) && !seen.contains(next)
                        && level.getBlockState(next).getBlock() instanceof GrowLightBlock) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return new ArrayList<>(seen);
    }

    /**
     * {@code lights} in the order the power reaches them: out from the {@code fed} ones, a step at a time along the string, the
     * same order whichever light asks. Unpowered strings come in plain order.
     */
    private static List<BlockPos> nearestPowerFirst(Level level, List<BlockPos> lights, List<BlockPos> fed) {
        Comparator<BlockPos> order = Comparator.<BlockPos>comparingInt(pos -> pos.getY()).thenComparingInt(pos -> pos.getX())
                .thenComparingInt(pos -> pos.getZ());
        Set<BlockPos> members = new HashSet<>(lights);
        List<BlockPos> sources = new ArrayList<>(fed);
        sources.sort(order);
        Set<BlockPos> reached = new LinkedHashSet<>(sources);
        List<BlockPos> frontier = sources;
        while (!frontier.isEmpty()) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : frontier) {
                for (Direction side : Direction.values()) {
                    BlockPos near = pos.relative(side);
                    if (members.contains(near) && reached.add(near)) {
                        next.add(near);
                    }
                }
            }
            next.sort(order);
            frontier = next;
        }
        List<BlockPos> rest = new ArrayList<>(members);
        rest.removeAll(reached);
        rest.sort(order);
        List<BlockPos> ordered = new ArrayList<>(reached);
        ordered.addAll(rest);
        return ordered;
    }

    /**
     * Lights or darkens the string of lights the one at {@code pos} belongs to, as its power allows: once a tick for each string,
     * however many of its lights ask.
     */
    public static void update(Level level, BlockPos pos) {
        long now = level.getGameTime();
        Pass pass = PASSES.get(level);
        if (pass == null || pass.time() != now) {
            pass = new Pass(now, new LongOpenHashSet());
            PASSES.put(level, pass);
        }
        if (pass.done().contains(pos.asLong())) {
            return;
        }
        Survey survey = survey(level, pos);
        for (BlockPos light : survey.lights()) {
            pass.done().add(light.asLong());
            BlockState state = level.getBlockState(light);
            boolean on = survey.lit().contains(light);
            if (state.getValue(GrowLightBlock.LIT) != on) {
                level.setBlock(light, state.setValue(GrowLightBlock.LIT, on), Block.UPDATE_ALL);
            }
            setLit(level, light, on);
        }
    }

    // --- Which lights are lit

    /** Notes whether the light at {@code pos} is lit, for {@link #isLitOver}. */
    public static void setLit(LevelAccessor level, BlockPos pos, boolean lit) {
        long chunk = ChunkPos.asLong(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        Long2ObjectMap<LongSet> chunks = LIT.computeIfAbsent(level, key -> new Long2ObjectOpenHashMap<>());
        if (lit) {
            chunks.computeIfAbsent(chunk, key -> new LongOpenHashSet()).add(pos.asLong());
        } else {
            LongSet lights = chunks.get(chunk);
            if (lights != null) {
                lights.remove(pos.asLong());
                if (lights.isEmpty()) {
                    chunks.remove(chunk);
                }
            }
        }
    }

    /** Forgets the lights of a level that's unloading. */
    public static void forget(LevelAccessor level) {
        LIT.remove(level);
        PASSES.remove(level);
    }

    /** Whether a lit Grow Light shines on {@code plant}. */
    public static boolean isLitOver(LevelReader level, BlockPos plant) {
        Long2ObjectMap<LongSet> chunks = LIT.get(level);
        if (chunks == null || chunks.isEmpty()) {
            return false;
        }
        int reach = Config.GROW_LIGHT_REACH.get();
        int radius = Config.GROW_LIGHT_RADIUS.get();
        int far = Math.max(reach, radius);
        int minX = SectionPos.blockToSectionCoord(plant.getX() - far);
        int maxX = SectionPos.blockToSectionCoord(plant.getX() + far);
        int minZ = SectionPos.blockToSectionCoord(plant.getZ() - far);
        int maxZ = SectionPos.blockToSectionCoord(plant.getZ() + far);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                LongSet lights = chunks.get(ChunkPos.asLong(x, z));
                if (lights == null) {
                    continue;
                }
                for (long packed : lights) {
                    BlockPos light = BlockPos.of(packed);
                    if (Math.abs(light.getX() - plant.getX()) > far || Math.abs(light.getY() - plant.getY()) > far
                            || Math.abs(light.getZ() - plant.getZ()) > far || !level.hasChunkAt(light)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(light);
                    if (state.getBlock() instanceof GrowLightBlock && state.getValue(GrowLightBlock.LIT)
                            && covers(light, state.getValue(GrowLightBlock.FACING), plant, reach, radius)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Whether a light at {@code light} facing {@code facing} shines on {@code plant}: 1 to {@code reach} blocks out in front of
     * it, and at most {@code radius} blocks to either side.
     */
    public static boolean covers(BlockPos light, Direction facing, BlockPos plant, int reach, int radius) {
        int dx = plant.getX() - light.getX();
        int dy = plant.getY() - light.getY();
        int dz = plant.getZ() - light.getZ();
        int along = dx * facing.getStepX() + dy * facing.getStepY() + dz * facing.getStepZ();
        if (along < 1 || along > reach) {
            return false;
        }
        return switch (facing.getAxis()) {
            case X -> Math.abs(dy) <= radius && Math.abs(dz) <= radius;
            case Y -> Math.abs(dx) <= radius && Math.abs(dz) <= radius;
            case Z -> Math.abs(dx) <= radius && Math.abs(dy) <= radius;
        };
    }
}
