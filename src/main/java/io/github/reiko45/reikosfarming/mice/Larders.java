package io.github.reiko45.reikosfarming.mice;

import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloColumn;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The food stores mice come to, and what a bite takes from each:
 *
 * <ul>
 *   <li>a Silo: a crop waiting to turn into feed, or else an Animal Feed (anywhere in its column);</li>
 *   <li>a Cellar Shelf: one of the crops on it in {@code reikosfarming:mouse_food};</li>
 *   <li>a Pantry Shelf: one piece of food in {@code reikosfarming:mouse_food} (bread, cheese, fruit; never a sealed jar or a
 *       bottle);</li>
 *   <li>a Produce Crate: one of what it holds, if that's in {@code reikosfarming:mouse_food}.</li>
 * </ul>
 */
public final class Larders {
    private Larders() {
    }

    /** Whether {@code blockEntity} is a store mice can come to, food or no food. */
    public static boolean isStore(BlockEntity blockEntity) {
        return blockEntity instanceof SiloBlockEntity || blockEntity instanceof CellarShelfBlockEntity
                || blockEntity instanceof PantryShelfBlockEntity || blockEntity instanceof ProduceCrateBlockEntity;
    }

    /**
     * Where a mouse gets into the store at {@code pos}: the bottom block of a silo, or the store itself. Each store counts
     * once for mice moving in, however tall it is.
     */
    public static BlockPos entrance(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SiloBlockEntity)) {
            return pos;
        }
        BlockPos bottom = pos;
        for (int i = 0; i < SiloColumn.MAX_HEIGHT && level.getBlockEntity(bottom.below()) instanceof SiloBlockEntity; i++) {
            bottom = bottom.below();
        }
        return bottom;
    }

    /** Whether there's a store at {@code pos} with something in it a mouse would eat. */
    public static boolean hasFood(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockEntity store = level.getBlockEntity(pos);
        if (store instanceof SiloBlockEntity) {
            SiloColumn column = SiloColumn.at(level, pos);
            return column.crops() > 0 || column.feed() > 0;
        }
        if (store instanceof CellarShelfBlockEntity shelf) {
            return shelf.items().stream().anyMatch(Larders::isMouseFood);
        }
        if (store instanceof PantryShelfBlockEntity shelf) {
            return shelf.items().stream().anyMatch(Larders::isMouseFood);
        }
        if (store instanceof ProduceCrateBlockEntity crate) {
            return isMouseFood(crate.extract(1, true));
        }
        return false;
    }

    /** Whether a mouse eats {@code stack}: whatever's in {@code reikosfarming:mouse_food}. */
    public static boolean isMouseFood(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Mice.MOUSE_FOOD);
    }

    /**
     * A mouse takes one bite from the store at {@code pos}: one crop, feed or piece of food comes out and is gone. Returns
     * what it ate (one), or an empty stack if there was nothing for it.
     */
    public static ItemStack nibble(Level level, BlockPos pos, RandomSource random) {
        if (!level.isLoaded(pos)) {
            return ItemStack.EMPTY;
        }
        BlockEntity store = level.getBlockEntity(pos);
        if (store instanceof SiloBlockEntity) {
            return nibbleSilo(level, pos);
        }
        if (store instanceof CellarShelfBlockEntity shelf) {
            List<Integer> slots = foodSlots(shelf.items());
            return slots.isEmpty() ? ItemStack.EMPTY : shelf.takeOne(slots.get(random.nextInt(slots.size())));
        }
        if (store instanceof PantryShelfBlockEntity shelf) {
            List<Integer> slots = foodSlots(shelf.items());
            return slots.isEmpty() ? ItemStack.EMPTY : shelf.take(slots.get(random.nextInt(slots.size())), 1);
        }
        if (store instanceof ProduceCrateBlockEntity crate) {
            return isMouseFood(crate.extract(1, true)) ? crate.extract(1, false) : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    private static List<Integer> foodSlots(List<ItemStack> items) {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < items.size(); slot++) {
            if (isMouseFood(items.get(slot))) {
                slots.add(slot);
            }
        }
        return slots;
    }

    /**
     * A crop from the lowest block of the silo at {@code pos} that has one (mice get in at the bottom), or else an Animal
     * Feed. What it ate shows as wheat or feed.
     */
    private static ItemStack nibbleSilo(Level level, BlockPos pos) {
        BlockPos bottom = pos;
        for (int i = 0; i < SiloColumn.MAX_HEIGHT && level.getBlockEntity(bottom.below()) instanceof SiloBlockEntity; i++) {
            bottom = bottom.below();
        }
        SiloBlockEntity withFeed = null;
        BlockPos.MutableBlockPos cursor = bottom.mutable();
        for (int i = 0; i < SiloColumn.MAX_HEIGHT && level.getBlockEntity(cursor) instanceof SiloBlockEntity silo; i++) {
            if (silo.crops() > 0) {
                silo.setContents(silo.crops() - 1, silo.feed());
                return new ItemStack(Items.WHEAT);
            }
            if (withFeed == null && silo.feed() > 0) {
                withFeed = silo;
            }
            cursor.move(Direction.UP);
        }
        if (withFeed != null) {
            withFeed.setContents(withFeed.crops(), withFeed.feed() - 1);
            return new ItemStack(ModRegistries.ANIMAL_FEED.get());
        }
        return ItemStack.EMPTY;
    }
}
