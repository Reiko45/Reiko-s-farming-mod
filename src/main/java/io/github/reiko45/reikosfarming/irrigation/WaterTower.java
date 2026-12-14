package io.github.reiko45.reikosfarming.irrigation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * The Water Tower Tank blocks that touch each other, seen as one tower: one tank of water. Each block keeps its share of
 * the water, but the tower moves it about like water does, so it always stands level: the bottom layer fills first, every
 * block of a layer holds the same, and the tower drains from the top. Tanks join on all six sides, whatever shape they're
 * built in, up to {@value #MAX_BLOCKS} blocks; a bigger build works as more than one tower.
 */
public final class WaterTower {
    /** The most tank blocks one tower is made of. */
    public static final int MAX_BLOCKS = 125;

    /** The tower's blocks, bottom layer first. */
    private final List<WaterTowerTankBlockEntity> tanks;

    private WaterTower(List<WaterTowerTankBlockEntity> tanks) {
        this.tanks = tanks;
    }

    /** The tower the tank block at {@code pos} is part of. Empty if there's no tank there. */
    public static WaterTower at(Level level, BlockPos pos) {
        List<WaterTowerTankBlockEntity> found = new ArrayList<>();
        if (!(level.getBlockEntity(pos) instanceof WaterTowerTankBlockEntity first)) {
            return new WaterTower(found);
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(pos.immutable());
        queue.add(pos.immutable());
        found.add(first);
        while (!queue.isEmpty() && found.size() < MAX_BLOCKS) {
            BlockPos at = queue.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (found.size() < MAX_BLOCKS && seen.add(next) && level.isLoaded(next)
                        && level.getBlockEntity(next) instanceof WaterTowerTankBlockEntity tank && !tank.isRemoved()) {
                    found.add(tank);
                    queue.add(next);
                }
            }
        }
        found.sort(Comparator.comparingInt((WaterTowerTankBlockEntity tank) -> tank.getBlockPos().getY())
                .thenComparingInt(tank -> tank.getBlockPos().getX())
                .thenComparingInt(tank -> tank.getBlockPos().getZ()));
        return new WaterTower(found);
    }

    /** No tower at all. */
    public static WaterTower none() {
        return new WaterTower(List.of());
    }

    /** Whether one of its blocks has been broken since it was found, so it must be found again. */
    boolean hasRemovedBlock() {
        for (WaterTowerTankBlockEntity tank : tanks) {
            if (tank.isRemoved()) {
                return true;
            }
        }
        return false;
    }

    /** How many tank blocks it's made of. */
    public int size() {
        return tanks.size();
    }

    public boolean isEmpty() {
        return tanks.isEmpty();
    }

    /** Its blocks, bottom layer first. */
    public List<WaterTowerTankBlockEntity> tanks() {
        return tanks;
    }

    /** The water in the whole tower, in mB. */
    public long water() {
        long total = 0;
        for (WaterTowerTankBlockEntity tank : tanks) {
            total += tank.water();
        }
        return total;
    }

    /** How much water the whole tower holds when full, in mB. */
    public long capacity() {
        return (long) tanks.size() * WaterTowerTankBlockEntity.capacity();
    }

    /** The height of the bottom of its lowest block, or {@link Integer#MAX_VALUE} for no tower. */
    public int bottomY() {
        return tanks.isEmpty() ? Integer.MAX_VALUE : tanks.get(0).getBlockPos().getY();
    }

    /** Pours up to {@code amount} mB of water in, as much as there's room for, and returns how much went in. */
    public int fill(int amount, boolean simulate) {
        if (amount <= 0 || tanks.isEmpty()) {
            return 0;
        }
        long water = water();
        int poured = (int) Math.min(amount, capacity() - water);
        if (poured > 0 && !simulate) {
            spread(water + poured);
        }
        return Math.max(0, poured);
    }

    /** Takes up to {@code amount} mB of water out, and returns how much it took. */
    public int drain(int amount, boolean simulate) {
        if (amount <= 0 || tanks.isEmpty()) {
            return 0;
        }
        long water = water();
        int taken = (int) Math.min(amount, water);
        if (taken > 0 && !simulate) {
            spread(water - taken);
        }
        return Math.max(0, taken);
    }

    /** Lets the water settle, as after a block was added or taken away: level, from the bottom up. */
    public void settle() {
        if (!tanks.isEmpty()) {
            spread(water());
        }
    }

    /**
     * Shares {@code total} mB out over the tower the way water lies in it: each layer from the bottom up is filled before
     * the next gets any, and the blocks of a layer share theirs evenly.
     */
    private void spread(long total) {
        int perBlock = WaterTowerTankBlockEntity.capacity();
        long left = Math.max(0, total);
        int start = 0;
        while (start < tanks.size()) {
            int y = tanks.get(start).getBlockPos().getY();
            int end = start;
            while (end < tanks.size() && tanks.get(end).getBlockPos().getY() == y) {
                end++;
            }
            int count = end - start;
            long layer = Math.min(left, (long) count * perBlock);
            left -= layer;
            long each = layer / count;
            long extra = layer % count;
            for (int i = start; i < end; i++) {
                tanks.get(i).setWater((int) (each + (i - start < extra ? 1 : 0)));
            }
            start = end;
        }
    }
}
