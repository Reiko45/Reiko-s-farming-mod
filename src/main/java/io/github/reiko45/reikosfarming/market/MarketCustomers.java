package io.github.reiko45.reikosfarming.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.bakeshop.Customers;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Villagers at the market.
 *
 * <ul>
 *   <li>On market day, every {@code marketCustomerInterval} ticks (100), a stall with something on it calls over the nearest
 *       grown-up villager within {@code marketCustomerRange} blocks (32) who still has visits to make today, isn't asleep,
 *       trading, or on its way to another stall. Up to {@code marketCrowd} villagers (3) can be on their way to one stall at
 *       once.</li>
 *   <li>Each villager visits {@code marketVisits} stalls (2) a market day, and buys up to {@code marketItemsPerVisit} things
 *       (3) on each visit, looking over everything on the stall in turn. Whether it buys depends on the price: see
 *       {@link MarketPrices#buyChance}.</li>
 * </ul>
 */
public final class MarketCustomers {
    /** Ticks a villager called over has to reach the stall before the stall gives up on it. */
    public static final int GIVE_UP_TICKS = 600;
    /** How near the middle of the stall a villager has to be to shop, in blocks. */
    public static final double SERVE_DISTANCE = 3.0;
    /** How far above and below a stall villagers are called from. */
    private static final int CUSTOMER_HEIGHT = 4;

    /** How many stalls a villager has visited on {@code day}. */
    public record Visits(int day, int count) {
        public static final Visits NONE = new Visits(-1, 0);
        public static final Codec<Visits> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("day").forGetter(Visits::day),
                Codec.INT.fieldOf("count").forGetter(Visits::count)
        ).apply(instance, Visits::new));

        /** Stalls visited on {@code today}: none if the last visits were on another day. */
        public int on(int today) {
            return day == today ? count : 0;
        }
    }

    private MarketCustomers() {
    }

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.MARKET_SALES.get() : Config.MARKET_SALES.getDefault();
    }

    public static int interval() {
        return Config.MARKET_CUSTOMER_INTERVAL.get();
    }

    public static int crowd() {
        return Config.MARKET_CROWD.get();
    }

    public static int itemsPerVisit() {
        return Config.MARKET_ITEMS_PER_VISIT.get();
    }

    /** How many stalls {@code villager} has visited on {@code today}. */
    public static int visits(Villager villager, int today) {
        return villager.getData(Market.MARKET_VISITS).on(today);
    }

    /** Notes that {@code villager} has visited one more stall on {@code today}. */
    public static void noteVisit(Villager villager, int today) {
        villager.setData(Market.MARKET_VISITS, new Visits(today, visits(villager, today) + 1));
    }

    /** Whether {@code villager} can shop on {@code today}: grown up, awake, not trading with a player, with a visit left to make. */
    public static boolean canShop(Villager villager, int today) {
        return villager.isAlive() && !villager.isBaby() && !villager.isSleeping() && !villager.isTrading()
                && visits(villager, today) < Config.MARKET_VISITS.get();
    }

    /** Whether {@code villager} is on its way to a stall at {@code now} (the game time). */
    public static boolean onErrand(Villager villager, long now) {
        return villager.getData(Market.MARKET_ERRAND) > now;
    }

    /** Marks {@code villager} as on its way to a stall until {@code until} (the game time); 0 frees it. */
    public static void setErrand(Villager villager, long until) {
        villager.setData(Market.MARKET_ERRAND, until);
    }

    /** Whether {@code villager} is close enough to the stall at {@code pos} to shop. */
    public static boolean atStall(Villager villager, BlockPos pos) {
        return villager.distanceToSqr(Vec3.atCenterOf(pos)) <= SERVE_DISTANCE * SERVE_DISTANCE;
    }

    /**
     * The nearest villager who can shop on {@code today} and isn't on its way to a stall at {@code now}, within
     * {@code marketCustomerRange} of the stall at {@code pos}, leaving out {@code already} (the stall's own customers).
     */
    @Nullable
    public static Villager findCustomer(ServerLevel level, BlockPos pos, int today, long now, Set<UUID> already) {
        int range = Config.MARKET_CUSTOMER_RANGE.get();
        Vec3 centre = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(range, CUSTOMER_HEIGHT, range),
                        villager -> canShop(villager, today) && !onErrand(villager, now) && !already.contains(villager.getUUID()))
                .stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(centre)))
                .orElse(null);
    }

    /** Sends {@code villager} walking to the stall at {@code pos}, looking at it. */
    public static void callOver(Villager villager, BlockPos pos) {
        Customers.callOver(villager, pos);
    }
}
