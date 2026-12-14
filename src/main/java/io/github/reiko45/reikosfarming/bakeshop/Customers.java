package io.github.reiko45.reikosfarming.bakeshop;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Villagers shopping at a Bakery Counter.
 *
 * <ul>
 *   <li>In the daytime, every {@code bakeryCustomerInterval} ticks, a counter with something to sell calls over the nearest
 *       grown-up villager within {@code bakeryCustomerRange} blocks who hasn't bought anything today (and isn't asleep or
 *       trading). The villager walks over and buys one thing, picked at random from the counter and the Bread Shelves within
 *       {@code bakeryShelfRange} blocks of it, then carries it home: bread feeds a village, and helps it grow.</li>
 *   <li>The price is in hundredths of an emerald: {@code bakeryPricePerHunger} for every hunger point the food fills, half as much
 *       again for bronze, twice as much for silver and three times for gold. Bread that went stale on display sells as Stale
 *       Bread. A cake counts as fourteen hunger points, its seven slices; a Honey Cake or a layer, birthday or
 *       wedding cake as all its slices.</li>
 * </ul>
 */
public final class Customers {
    /** Ticks a villager called over has to reach the counter before the counter gives up on it. */
    public static final int GIVE_UP_TICKS = 600;
    /** How near the middle of the counter a villager has to be to buy, in blocks. */
    public static final double SERVE_DISTANCE = 3.0;
    /** How far above and below a counter villagers are called from. */
    private static final int CUSTOMER_HEIGHT = 4;
    /** A whole cake fills this many hunger points, two for each of its seven slices. */
    public static final int CAKE_HUNGER = 14;
    /** How fast a villager called over walks. */
    private static final float WALK_SPEED = 0.5F;

    /** A spot on a counter or a shelf with something on it to sell. */
    public record Spot(BakeryDisplayBlockEntity display, int slot) {
    }

    private Customers() {
    }

    public static boolean enabled() {
        return Config.BAKERY_SALES.get();
    }

    public static int interval() {
        return Config.BAKERY_CUSTOMER_INTERVAL.get();
    }

    /** Whether the shop is open: in the daytime, when villagers are up and about. */
    public static boolean open(Level level) {
        return level.isDay();
    }

    /** Whether {@code villager} can buy now: grown up, awake, not trading with a player, and not bought anything on {@code today}. */
    public static boolean canShop(Villager villager, int today) {
        return villager.isAlive() && !villager.isBaby() && !villager.isSleeping() && !villager.isTrading()
                && villager.getData(BakeShop.LAST_BAKERY_PURCHASE) != today;
    }

    /** Whether {@code villager} is close enough to the counter at {@code pos} to buy. */
    public static boolean atCounter(Villager villager, BlockPos pos) {
        return villager.distanceToSqr(Vec3.atCenterOf(pos)) <= SERVE_DISTANCE * SERVE_DISTANCE;
    }

    /** The nearest villager who can shop on {@code today}, within {@code bakeryCustomerRange} of the counter at {@code pos}. */
    @Nullable
    public static Villager findCustomer(ServerLevel level, BlockPos pos, int today) {
        int range = Config.BAKERY_CUSTOMER_RANGE.get();
        Vec3 centre = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(range, CUSTOMER_HEIGHT, range),
                        villager -> canShop(villager, today))
                .stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(centre)))
                .orElse(null);
    }

    /** Sends {@code villager} walking to the counter at {@code pos}, looking at it. */
    public static void callOver(Villager villager, BlockPos pos) {
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, WALK_SPEED, 1));
        villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));
    }

    /**
     * Everything the counter can sell on {@code today}: the spots in it, then on the Bread Shelves within
     * {@code bakeryShelfRange} blocks, that have something on them with a price.
     */
    public static List<Spot> stock(Level level, BakeryCounterBlockEntity counter, int today) {
        List<Spot> spots = new ArrayList<>();
        addSpots(spots, counter, today);
        int range = Config.BAKERY_SHELF_RANGE.get();
        if (range > 0) {
            BlockPos pos = counter.getBlockPos();
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-range, -1, -range), pos.offset(range, 2, range))) {
                if (level.isLoaded(near) && level.getBlockEntity(near) instanceof BreadShelfBlockEntity shelf) {
                    addSpots(spots, shelf, today);
                }
            }
        }
        return spots;
    }

    private static void addSpots(List<Spot> spots, BakeryDisplayBlockEntity display, int today) {
        for (int slot = 0; slot < BakeryDisplayBlockEntity.SLOTS; slot++) {
            if (price(display.items().get(slot), today) > 0) {
                spots.add(new Spot(display, slot));
            }
        }
    }

    /**
     * What one of {@code stack} sells for on {@code today}, in hundredths of an emerald: 0 for something that isn't food (such as
     * breadcrumbs), which villagers leave be.
     */
    public static int price(ItemStack stack, int today) {
        if (stack.isEmpty()) {
            return 0;
        }
        ItemStack sold = Staleness.isStale(stack, today) ? new ItemStack(BreadBoxes.STALE_BREAD.get()) : stack;
        int hunger = hunger(sold);
        if (hunger <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(hunger * Config.BAKERY_PRICE_PER_HUNGER.get() * qualityFactor(CropQuality.get(sold))));
    }

    /** How much more a bake of {@code quality} sells for than a plain one. */
    public static double qualityFactor(@Nullable Quality quality) {
        if (quality == null) {
            return 1.0;
        }
        return switch (quality) {
            case BRONZE -> 1.5;
            case SILVER -> 2.0;
            case GOLD -> 3.0;
        };
    }

    /** The hunger points {@code stack} fills: its food's, or a whole cake's (all its slices: a layer cake's are bigger). */
    private static int hunger(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            return food.nutrition();
        }
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof io.github.reiko45.reikosfarming.cake.SlicedCake cake) {
            return cake.wholeNutrition();
        }
        return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof CakeBlock ? CAKE_HUNGER : 0;
    }
}
