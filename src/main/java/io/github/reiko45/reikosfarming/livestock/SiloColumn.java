package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A stack of silo blocks, bottom to top, seen as one silo. Each block keeps its own crops and feed
 * and works on them by itself; the column spreads new crops evenly so every block has some to work
 * on, and takes feed from the fullest blocks first.
 */
public final class SiloColumn {
    /** How far up and down a column is followed. Taller towers work, as several silos. */
    public static final int MAX_HEIGHT = 64;

    private final List<SiloBlockEntity> sections;

    private SiloColumn(List<SiloBlockEntity> sections) {
        this.sections = sections;
    }

    /** The column the silo block at {@code pos} belongs to. Empty if there is no silo there. */
    public static SiloColumn at(Level level, BlockPos pos) {
        BlockPos bottom = pos;
        for (int i = 0; i < MAX_HEIGHT && level.getBlockState(bottom.below()).is(Livestock.SILO.get()); i++) {
            bottom = bottom.below();
        }
        List<SiloBlockEntity> sections = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = bottom.mutable();
        while (sections.size() < MAX_HEIGHT && level.getBlockEntity(cursor) instanceof SiloBlockEntity silo) {
            sections.add(silo);
            cursor.move(Direction.UP);
        }
        return new SiloColumn(sections);
    }

    /** How many blocks tall the silo is. */
    public int height() {
        return sections.size();
    }

    public int crops() {
        return sections.stream().mapToInt(SiloBlockEntity::crops).sum();
    }

    public int feed() {
        return sections.stream().mapToInt(SiloBlockEntity::feed).sum();
    }

    /** How many crops fit in the whole silo; the same amount of feed fits too. */
    public int capacity() {
        return height() * SiloBlockEntity.capacity();
    }

    /** How many more crops fit in the whole silo. */
    public int cropRoom() {
        return Math.max(0, capacity() - crops());
    }

    /**
     * Puts as many of {@code stack} in as fit, a crop as one crop and a hay bale as nine (only whole
     * bales go in), and returns how many items went in.
     */
    public int insert(ItemStack stack, boolean simulate) {
        int each = SiloBlockEntity.cropsIn(stack);
        if (each <= 0) {
            return 0;
        }
        int items = Math.min(stack.getCount(), cropRoom() / each);
        if (items > 0) {
            insertCrops(items * each, simulate);
        }
        return Math.max(0, items);
    }

    /**
     * Puts up to {@code amount} crops in, each into the block with the fewest, and returns how many
     * fit.
     */
    public int insertCrops(int amount, boolean simulate) {
        int capacity = SiloBlockEntity.capacity();
        int[] crops = sections.stream().mapToInt(SiloBlockEntity::crops).toArray();
        int moved = 0;
        while (moved < amount) {
            int emptiest = -1;
            for (int i = 0; i < crops.length; i++) {
                if (crops[i] < capacity && (emptiest < 0 || crops[i] < crops[emptiest])) {
                    emptiest = i;
                }
            }
            if (emptiest < 0) {
                break;
            }
            crops[emptiest]++;
            moved++;
        }
        if (moved > 0 && !simulate) {
            for (int i = 0; i < crops.length; i++) {
                SiloBlockEntity section = sections.get(i);
                if (crops[i] != section.crops()) {
                    section.setContents(crops[i], section.feed());
                }
            }
        }
        return moved;
    }

    /** Takes out up to {@code amount} Animal Feed, at most a stack, from the fullest blocks first. */
    public ItemStack extractFeed(int amount, boolean simulate) {
        int wanted = Math.min(amount, ModRegistries.ANIMAL_FEED.get().getDefaultMaxStackSize());
        int[] feed = sections.stream().mapToInt(SiloBlockEntity::feed).toArray();
        int taken = 0;
        while (taken < wanted) {
            int fullest = -1;
            for (int i = 0; i < feed.length; i++) {
                if (feed[i] > 0 && (fullest < 0 || feed[i] > feed[fullest])) {
                    fullest = i;
                }
            }
            if (fullest < 0) {
                break;
            }
            int take = Math.min(wanted - taken, feed[fullest]);
            feed[fullest] -= take;
            taken += take;
        }
        if (taken > 0 && !simulate) {
            for (int i = 0; i < feed.length; i++) {
                SiloBlockEntity section = sections.get(i);
                if (feed[i] != section.feed()) {
                    section.setContents(section.crops(), feed[i]);
                }
            }
        }
        return taken > 0 ? new ItemStack(ModRegistries.ANIMAL_FEED.get(), taken) : ItemStack.EMPTY;
    }

    /** Comparator output: 0 with no feed ready, then 1 to 15 as the feed fills the silo. */
    public int comparatorOutput() {
        int feed = feed();
        return feed == 0 || capacity() == 0 ? 0 : Math.min(15, 1 + (int) ((long) feed * 14 / capacity()));
    }

    /** Tells comparators next to every block of the silo that the feed changed. */
    public void updateComparators(Level level) {
        for (SiloBlockEntity section : sections) {
            level.updateNeighbourForOutputSignal(section.getBlockPos(), Livestock.SILO.get());
        }
    }
}
