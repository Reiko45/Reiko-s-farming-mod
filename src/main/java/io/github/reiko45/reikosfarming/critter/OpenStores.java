package io.github.reiko45.reikosfarming.critter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The farm's stores a raccoon raids at night, and what it takes from them.
 *
 * <ul>
 *   <li>Anything in {@code reikosfarming:raccoon_raids}: Produce Crates, Nesting Boxes, Pantry, Cellar and Bread Shelves,
 *       Drying Racks and Corn Cribs. It takes one piece of food ({@code reikosfarming:raccoon_food}) at a time, through the
 *       store's own hatch (its item handler, as a hopper would).</li>
 *   <li>Those in {@code reikosfarming:raccoon_lidded_stores} (crates) have a lid it pries off, unless something on top weighs it
 *       down: a block, a slab, another crate.</li>
 *   <li>It has to get there on foot, so a store behind a shut door or gate, or fenced in, is safe from it.</li>
 * </ul>
 */
public final class OpenStores {
    /** How far up and down a raccoon looks for stores. */
    public static final int LOOK_HEIGHT = 4;

    private OpenStores() {
    }

    /** Whether the block at {@code pos} is a store a raccoon raids, lid or no lid. */
    public static boolean isStore(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(NightCritters.RACCOON_RAIDS);
    }

    /** Whether something on top of the store at {@code pos} weighs its lid down: anything with a solid underside. */
    public static boolean isWeighedDown(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN);
    }

    /**
     * Whether a raccoon can get into the store at {@code pos}: it's a store, and if it has a lid, nothing's weighing the lid
     * down.
     */
    public static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(NightCritters.RACCOON_RAIDS) && (!state.is(NightCritters.LIDDED_STORES) || !isWeighedDown(level, pos));
    }

    /** Whether a raccoon eats {@code stack}. */
    public static boolean isRaccoonFood(ItemStack stack) {
        return !stack.isEmpty() && stack.is(NightCritters.RACCOON_FOOD);
    }

    /** Whether there's something in the store at {@code pos} a raccoon would take. */
    public static boolean hasFood(Level level, BlockPos pos) {
        return !foodSlots(level, pos).isEmpty();
    }

    private static List<Integer> foodSlots(Level level, BlockPos pos) {
        List<Integer> slots = new ArrayList<>();
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (items == null) {
            return slots;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (isRaccoonFood(items.extractItem(slot, 1, true))) {
                slots.add(slot);
            }
        }
        return slots;
    }

    /**
     * A raccoon helps itself from the store at {@code pos}: one piece of food comes out, from a slot at random. Returns it, or
     * an empty stack if there's nothing it wants, or it can't get in.
     */
    public static ItemStack steal(Level level, BlockPos pos, RandomSource random) {
        if (!isOpen(level, pos)) {
            return ItemStack.EMPTY;
        }
        List<Integer> slots = foodSlots(level, pos);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        if (slots.isEmpty() || items == null) {
            return ItemStack.EMPTY;
        }
        return items.extractItem(slots.get(random.nextInt(slots.size())), 1, false);
    }

    /**
     * The open stores with food in them within {@code radius} blocks across (and {@value #LOOK_HEIGHT} up or down) of
     * {@code at}, nearest first, leaving out any {@code skip} says to.
     */
    public static List<BlockPos> raidableNear(ServerLevel level, Vec3 at, int radius, Predicate<BlockPos> skip) {
        List<BlockPos> found = new ArrayList<>();
        int minX = SectionPos.blockToSectionCoord(Mth.floor(at.x) - radius);
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(at.x) + radius);
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(at.z) - radius);
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(at.z) + radius);
        double reach = (double) radius * radius;
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity store : chunk.getBlockEntities().values()) {
                    BlockPos pos = store.getBlockPos();
                    double dx = pos.getX() + 0.5 - at.x;
                    double dz = pos.getZ() + 0.5 - at.z;
                    if (dx * dx + dz * dz > reach || Math.abs(pos.getY() - at.y) > LOOK_HEIGHT || skip.test(pos)
                            || !isOpen(level, pos) || !hasFood(level, pos)) {
                        continue;
                    }
                    found.add(pos.immutable());
                }
            }
        }
        found.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(at)));
        return found;
    }
}
