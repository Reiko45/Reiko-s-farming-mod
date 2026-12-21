package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.coldframe.ColdFrameBlock;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * How bumblebees and mason bees pollinate, next to the honeybees of {@link io.github.reiko45.reikosfarming.bees.Pollination}.
 *
 * <ul>
 *   <li>Under cover (Greenhouse Glass overhead, or a shut Cold Frame) honeybees and mason bees lose their way, so they don't count
 *       there unless {@code honeybeesUnderGlass} is on. Bumblebees and butterflies work there all the same.</li>
 *   <li>A plant is pollinated by bumblebees within {@code bumblebeeRadius} blocks of a Bumblebee Box whose colony has workers, or
 *       within {@code pollinationRadius} of a bumblebee flying.</li>
 *   <li>A plant is pollinated by mason bees within {@code masonBeeRadius} blocks of a Mason Bee House with bees living in it, or of
 *       a mason bee flying. Orchard blossoms they reach get the bigger {@code masonBeeOrchardChance}.</li>
 *   <li>Buzz-pollinated crops with bumblebees about set more fruit: one more of their produce, {@code bumblebeeFruitSetChance} of
 *       the time.</li>
 * </ul>
 */
public final class WildBeePollination {
    private WildBeePollination() {
    }

    /** Whether the plant at {@code pos} is under cover: Greenhouse Glass above it, or the lid of a shut Cold Frame. */
    public static boolean isUnderCover(BlockGetter level, BlockPos pos) {
        return Greenhouse.isUnderGlass(level, pos) || ColdFrameBlock.isShut(level.getBlockState(pos.below()));
    }

    /** Whether honeybees (and mason bees) pollinate the plant at {@code pos}: it's not under cover, or the config lets them. */
    public static boolean honeybeesWorkAt(BlockGetter level, BlockPos pos) {
        return Config.HONEYBEES_UNDER_GLASS.get() || !isUnderCover(level, pos);
    }

    /** Whether bumblebees pollinate the plant at {@code pos}: a box's colony or a flying bumblebee is in reach. */
    public static boolean bumblebeesReach(ServerLevel level, BlockPos pos) {
        int radius = Config.BUMBLEBEE_RADIUS.get();
        boolean box = level.getPoiManager()
                .getInRange(type -> type.is(WildBees.BUMBLEBEE_BOX_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(poi -> level.isLoaded(poi.getPos()) && level.getBlockEntity(poi.getPos()) instanceof BumblebeeBoxBlockEntity colony
                        && colony.isActive());
        return box || !level.getEntitiesOfClass(BumblebeeEntity.class, new AABB(pos).inflate(Config.POLLINATION_RADIUS.get()),
                BumblebeeEntity::isAlive).isEmpty();
    }

    /** Whether mason bees pollinate the plant at {@code pos}: a house with bees in it or a flying mason bee is in reach. */
    public static boolean masonBeesReach(ServerLevel level, BlockPos pos) {
        int radius = Config.MASON_BEE_RADIUS.get();
        boolean house = level.getPoiManager()
                .getInRange(type -> type.is(WildBees.MASON_BEE_HOUSE_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(poi -> level.isLoaded(poi.getPos()) && level.getBlockEntity(poi.getPos()) instanceof MasonBeeHouseBlockEntity nest
                        && nest.isActive());
        return house || !level.getEntitiesOfClass(MasonBeeEntity.class, new AABB(pos).inflate(radius), MasonBeeEntity::isAlive).isEmpty();
    }

    /** Whether wild bees pollinate the plant at {@code pos}: bumblebees anywhere, mason bees out from under cover. */
    public static boolean isPollinated(ServerLevel level, BlockPos pos) {
        return bumblebeesReach(level, pos) || honeybeesWorkAt(level, pos) && masonBeesReach(level, pos);
    }

    /**
     * The chance that the plant at {@code pos}, failing its own growth roll, grows anyway for the mason bees round it: the bigger
     * {@code masonBeeOrchardChance} for orchard blossoms they reach, else 0.
     */
    public static double orchardChance(ServerLevel level, BlockPos pos, BlockState state) {
        double chance = Config.MASON_BEE_ORCHARD_CHANCE.get();
        if (chance <= 0 || !state.is(WildBees.ORCHARD_BLOSSOMS) || !honeybeesWorkAt(level, pos) || !masonBeesReach(level, pos)) {
            return 0.0;
        }
        return chance;
    }

    /** Buzz-pollinated crops with bumblebees about set more fruit: one more of their produce, some of the time. */
    public static ObjectArrayList<ItemStack> addFruitSet(ObjectArrayList<ItemStack> loot, ServerLevel level, BlockPos pos, BlockState state,
            RandomSource random) {
        double chance = Config.BUMBLEBEE_FRUIT_SET_CHANCE.get();
        if (chance <= 0 || !state.is(WildBees.BUZZ_POLLINATED) || random.nextDouble() >= chance || !bumblebeesReach(level, pos)) {
            return loot;
        }
        return SoilFertilizers.addProduce(loot, 0.01, 1);
    }

    /** Whether anything is in flower within {@code radius} blocks of {@code pos}: flowers, or crops and fruit plants bees help grow. */
    public static boolean hasForage(ServerLevel level, BlockPos pos, int radius) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-radius, -2, -radius), pos.offset(radius, 2, radius))) {
            BlockState state = level.getBlockState(near);
            if (state.is(BlockTags.FLOWERS) || state.is(BlockTags.BEE_GROWABLES) || state.is(WildBees.ORCHARD_BLOSSOMS)) {
                return true;
            }
        }
        return false;
    }
}
