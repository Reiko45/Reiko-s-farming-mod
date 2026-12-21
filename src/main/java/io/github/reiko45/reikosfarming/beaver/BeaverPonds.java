package io.github.reiko45.reikosfarming.beaver;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;

/**
 * How beavers raise their pond: the water round a lodge one block higher, over the low ground about it.
 *
 * <p>{@link #plan} works out, from the lodge outward, which spots one block above the water's surface the raised pond would fill
 * (open spots, or ones with only grass on them, standing on soil or on the water below, within {@code beaverRadius} of the
 * lodge and no more than {@code beaverPondSize} of them) and where the water would run out of it: at the edge of its reach, over
 * a drop, or into a crop, a fence or anything else water would wash away or flow into. A dam goes in each of those. Solid
 * ground (and dams, and the lodge) holds the water by itself. Only once every dam stands is the pond filled.
 */
public final class BeaverPonds {
    private BeaverPonds() {
    }

    /**
     * What raising the pond takes: the dams still to build (each the top of a section, at the raised level, built down to the
     * bed), the spots of the raised pond (filled or not), and those still to fill.
     */
    public record Plan(int level, List<BlockPos> dams, List<BlockPos> pond, List<BlockPos> toFill) {
        public static final Plan NONE = new Plan(Integer.MIN_VALUE, List.of(), List.of(), List.of());

        public boolean isDone() {
            return dams.isEmpty() && toFill.isEmpty();
        }

        public boolean needsDams() {
            return !dams.isEmpty();
        }
    }

    /** Whether {@code state} holds water back by itself: a dam, the lodge, or anything solid that isn't flooded. */
    public static boolean holdsWater(Level level, BlockPos pos, BlockState state) {
        if (state.is(Beavers.DAM.get()) || state.is(Beavers.LODGE.get())) {
            return true;
        }
        return !state.canBeReplaced() && state.isCollisionShapeFullBlock(level, pos);
    }

    /** Whether the raised pond may fill {@code pos}: open, or only water or grass there, nothing built or growing to wash away. */
    public static boolean isFillable(Level level, BlockPos pos, BlockState state) {
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER)) {
            return false;
        }
        if (state.isAir() || state.is(Blocks.WATER)) {
            return true;
        }
        return state.canBeReplaced() && !state.hasBlockEntity() && !(state.getBlock() instanceof SugarCaneBlock);
    }

    /** Whether water set at {@code pos} would stay put on what's below it: still water, or solid ground. */
    private static boolean isSupported(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        FluidState fluid = level.getFluidState(below);
        if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
            return true;
        }
        BlockState state = level.getBlockState(below);
        return state.isFaceSturdy(level, below, Direction.UP);
    }

    /**
     * The plan for the pond round the lodge whose lower half is at {@code lodge}, raised to {@code level} (one above the water
     * the lodge was set in), within {@code radius} blocks of it and up to {@code size} blocks of water.
     */
    public static Plan plan(Level level, BlockPos lodge, int pondLevel, int radius, int size) {
        if (size <= 0) {
            return Plan.NONE;
        }
        Set<BlockPos> seen = new HashSet<>();
        Set<BlockPos> pond = new LinkedHashSet<>();
        Set<BlockPos> dams = new LinkedHashSet<>();
        Set<BlockPos> unsafe = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        BlockPos top = new BlockPos(lodge.getX(), pondLevel, lodge.getZ());
        seen.add(top);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = top.relative(side);
            seen.add(next);
            queue.add(next);
        }
        double reach = (double) radius * radius + 0.5;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState state = level.getBlockState(at);
            if (holdsWater(level, at, state)) {
                continue;
            }
            if (!isFillable(level, at, state)) {
                unsafe.add(at);
                continue;
            }
            double dx = at.getX() - lodge.getX();
            double dz = at.getZ() - lodge.getZ();
            if (dx * dx + dz * dz > reach || pond.size() >= size || !isSupported(level, at)) {
                dams.add(at);
                continue;
            }
            pond.add(at);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(side);
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        // Where the water would reach a crop, a fence or the like, it's dammed off one short of it instead.
        if (!unsafe.isEmpty()) {
            List<BlockPos> guarded = new ArrayList<>();
            for (BlockPos at : pond) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (unsafe.contains(at.relative(side))) {
                        guarded.add(at);
                        break;
                    }
                }
            }
            guarded.forEach(pond::remove);
            dams.addAll(guarded);
        }
        List<BlockPos> damList = new ArrayList<>(dams);
        damList.sort((a, b) -> Double.compare(a.distSqr(lodge), b.distSqr(lodge)));
        List<BlockPos> pondList = new ArrayList<>(pond);
        List<BlockPos> toFill = new ArrayList<>();
        for (BlockPos at : pondList) {
            FluidState fluid = level.getFluidState(at);
            if (!(fluid.is(FluidTags.WATER) && fluid.isSource())) {
                toFill.add(at);
            }
        }
        toFill.sort((a, b) -> Double.compare(a.distSqr(lodge), b.distSqr(lodge)));
        return new Plan(pondLevel, damList, pondList, toFill);
    }

    /**
     * Builds the dam section whose top is at {@code top}: Beaver Dam from the bed (or as far down as {@value Beavers#MAX_DAM_DEPTH}
     * blocks of water) up to the raised level. Returns how many blocks it set (0 if the spot's no longer open).
     */
    public static int buildDam(ServerLevel level, BlockPos top) {
        BlockState there = level.getBlockState(top);
        if (!isFillable(level, top, there)) {
            return 0;
        }
        BlockPos bottom = top;
        for (int depth = 1; depth <= Beavers.MAX_DAM_DEPTH; depth++) {
            BlockPos below = top.below(depth);
            if (!isFillable(level, below, level.getBlockState(below))) {
                break; // the bed, or the bank
            }
            bottom = below;
        }
        int set = 0;
        for (BlockPos pos = bottom; pos.getY() <= top.getY(); pos = pos.above()) {
            level.setBlock(pos, Beavers.DAM.get().defaultBlockState(), 3);
            set++;
        }
        level.playSound(null, top, Beavers.DAM.get().defaultBlockState().getSoundType().getPlaceSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
        return set;
    }

    /**
     * Fills one spot of the raised pond with water: what's growing there goes under, and the grass or soil it floods becomes mud.
     * A waterloggable lodge there takes the water in.
     */
    public static void fill(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            level.setBlock(at, state.setValue(BlockStateProperties.WATERLOGGED, true), 3);
        } else {
            level.setBlock(at, Blocks.WATER.defaultBlockState(), 3);
        }
        BlockPos below = at.below();
        if (level.getBlockState(below).is(Beavers.FLOODABLE) && !level.getBlockState(below).is(Blocks.MUD)
                && level.getBlockState(below).is(net.minecraft.tags.BlockTags.DIRT)) {
            level.setBlock(below, Blocks.MUD.defaultBlockState(), 3);
        }
    }

    /**
     * Once the pond is full, the wetland grows: reeds (sugar cane) on a bank beside the new water, or a lily pad on it. Picks a
     * spot of {@code plan}'s pond at random; returns whether anything came up.
     */
    public static boolean growWetland(ServerLevel level, Plan plan) {
        if (plan.pond().isEmpty()) {
            return false;
        }
        var random = level.getRandom();
        BlockPos water = plan.pond().get(random.nextInt(plan.pond().size()));
        if (random.nextBoolean()) {
            BlockPos pad = water.above();
            if (level.getFluidState(water).isSource() && level.getBlockState(pad).isAir()) {
                level.setBlock(pad, Blocks.LILY_PAD.defaultBlockState(), 3);
                return true;
            }
            return false;
        }
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos bank = water.relative(side);
        BlockPos reed = bank.above();
        if (level.getBlockState(bank).is(Beavers.FLOODABLE) && level.getBlockState(reed).isAir()
                && Blocks.SUGAR_CANE.defaultBlockState().canSurvive(level, reed)) {
            level.setBlock(reed, Blocks.SUGAR_CANE.defaultBlockState(), 3);
            return true;
        }
        return false;
    }
}
