package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.swan.CallDucks;
import io.github.reiko45.reikosfarming.swan.CygnetRideGoal;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import io.github.reiko45.reikosfarming.swan.SwanGuardGoal;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for swans and call ducks: swans pairing for life, wild pairs, cygnets riding on their backs, swans guarding the young
 * pond birds, foxes hunting ducklings ashore, a call duck's alarm and its calling in a wild duck, and a swan through a save.
 *
 * <p>They run on the 25 by 25 dog yard in a batch of their own, the birds in the middle, so no other test's birds are near
 * enough to count. Ponds are dug into the ground under the yard, one block deep on stone.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SwanTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "swans";
    /** The middle of the yard, on the ground (the yard is open air over the test world's grass). */
    private static final BlockPos MIDDLE = new BlockPos(12, 0, 12);

    private SwanTests() {
    }

    private static SwanEntity swan(GameTestHelper helper, BlockPos pos) {
        SwanEntity swan = helper.spawnWithNoFreeWill(Swans.ENTITY.get(), pos);
        swan.setVariant(SwanEntity.Variant.MUTE);
        return swan;
    }

    private static SwanEntity cygnet(GameTestHelper helper, BlockPos pos) {
        SwanEntity cygnet = swan(helper, pos);
        cygnet.setBaby(true);
        return cygnet;
    }

    private static DuckEntity callDuck(GameTestHelper helper, BlockPos pos) {
        DuckEntity duck = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), pos);
        Breeds.setBreed(duck, AnimalBreed.CALL);
        return duck;
    }

    /** Digs a square pond into the ground round {@code centre} (just over the ground), one deep on stone. */
    private static void pond(GameTestHelper helper, BlockPos centre, int radius) {
        BlockPos floor = centre.below();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                helper.setBlock(floor.offset(dx, -1, dz), Blocks.STONE);
                helper.setBlock(floor.offset(dx, 0, dz), Blocks.WATER);
            }
        }
    }

    private static void drain(GameTestHelper helper, BlockPos centre, int radius) {
        BlockPos floor = centre.below();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                helper.setBlock(floor.offset(dx, 0, dz), Blocks.AIR);
            }
        }
    }

    private static boolean hasReason(Animal animal, String key) {
        return AnimalCare.reasons(animal).stream()
                .anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aSwanBreedsOnlyWithItsMateForLife(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwanEntity pen = swan(helper, MIDDLE);
        SwanEntity cob = swan(helper, MIDDLE.east(2));
        SwanEntity other = swan(helper, MIDDLE.west(2));
        helper.assertTrue(pen.isFood(new ItemStack(Items.WHEAT)) && pen.isFood(new ItemStack(Swans.POND_ALGAE_ITEM.get())),
                "swans eat wheat and Pond Algae");
        float alone = AnimalCare.moodTarget(level, pen);
        helper.assertFalse(hasReason(pen, "care.reikosfarming.reason.swan_mate"), "with no mate, no mate to be with");

        pen.pairWith(cob);
        helper.assertTrue(cob.getUUID().equals(pen.mateId()) && pen.getUUID().equals(cob.mateId()), "they're mates");
        helper.assertTrue(pen.findMate() == cob && pen.isWithMate(), "and together");
        helper.assertTrue(Math.abs(AnimalCare.moodTarget(level, pen) - alone - Swans.MOOD_WITH_MATE) < 0.01F,
                "a swan is happier with its mate near");
        helper.assertTrue(hasReason(pen, "care.reikosfarming.reason.swan_mate"), "and says so");

        pen.setInLove(null);
        cob.setInLove(null);
        other.setInLove(null);
        helper.assertTrue(pen.canMate(cob), "mates breed together");
        helper.assertFalse(pen.canMate(other) || other.canMate(pen), "but a swan with a mate won't take another");

        // Its mate lost, it may pair again; the swans that raise a cygnet together are mates.
        cob.discard();
        helper.assertTrue(pen.findMate() == null && !pen.isWithMate(), "its mate is lost");
        helper.assertTrue(pen.canMate(other), "so it would take another");
        pen.spawnChildFromBreeding(level, other);
        helper.assertTrue(other.getUUID().equals(pen.mateId()) && pen.getUUID().equals(other.mateId()),
                "and the two that bred are mates now");
        // (The yard's bounds start a block over the ground, so look a little lower for a cygnet standing on it.)
        List<SwanEntity> cygnets = level.getEntitiesOfClass(SwanEntity.class, helper.getBounds().inflate(0.0, 2.0, 0.0), SwanEntity::isBaby);
        helper.assertTrue(cygnets.size() == 1 && cygnets.get(0).getVariant() == SwanEntity.Variant.MUTE,
                "a mute cygnet hatched, " + cygnets.size());
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void wildSwansComeInMatedPairsOfAKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(MIDDLE);
        SwanEntity first = Swans.ENTITY.get().create(level);
        SwanEntity second = Swans.ENTITY.get().create(level);
        helper.assertTrue(first != null && second != null, "swans can be made");
        first.moveTo(Vec3.atBottomCenterOf(at));
        second.moveTo(Vec3.atBottomCenterOf(at.east()));
        SpawnGroupData group = first.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        second.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, group);
        helper.assertTrue(first.getVariant() == second.getVariant(), "a wild pair are of one kind");
        helper.assertTrue(first.getUUID().equals(second.mateId()) && second.getUUID().equals(first.mateId()), "and mated");
        helper.assertFalse(second.isBaby(), "both grown");

        // Whoopers where it snows, never elsewhere; mute swans most of all where it's mild.
        Biome snowy = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS);
        Biome mild = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        RandomSource random = RandomSource.create(7L);
        List<SwanEntity.Variant> mildOnes = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            helper.assertTrue(SwanEntity.wildVariant(snowy, at, random) == SwanEntity.Variant.WHOOPER, "whoopers in the snow");
            mildOnes.add(SwanEntity.wildVariant(mild, at, random));
        }
        helper.assertTrue(!mildOnes.contains(SwanEntity.Variant.WHOOPER) && mildOnes.contains(SwanEntity.Variant.MUTE),
                "mute swans where it's mild, " + mildOnes);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void cygnetsRideOnASwanOutOnTheWater(GameTestHelper helper) {
        pond(helper, MIDDLE, 1);
        SwanEntity swan = swan(helper, MIDDLE.below());
        SwanEntity first = cygnet(helper, MIDDLE.below().east());
        SwanEntity second = cygnet(helper, MIDDLE.below().west());
        SwanEntity third = cygnet(helper, MIDDLE.below().north());
        SwanEntity ashore = swan(helper, MIDDLE.east(5));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(swan.isInWater(), "the swan is out on the water");
            helper.assertFalse(ashore.hasRoomFor(first), "a swan ashore carries nobody");
            helper.assertFalse(first.hasRoomFor(second), "nor does a cygnet");
            helper.assertTrue(CygnetRideGoal.swanFor(first) == swan, "the cygnet finds the swan on the water");
            helper.assertTrue(CygnetRideGoal.climbOn(first, swan) && first.getVehicle() == swan, "and climbs on its back");
            helper.assertTrue(CygnetRideGoal.climbOn(second, swan), "a second climbs on too");
            helper.assertFalse(CygnetRideGoal.climbOn(third, swan), "but there's room for only two");
            helper.assertTrue(swan.getControllingPassenger() == null, "a cygnet doesn't steer it");
            swan.positionRider(first);
            helper.assertTrue(first.getY() > swan.getY() + 0.4, "the cygnet sits up on its back, " + first.getY() + " over " + swan.getY());
            helper.assertFalse(Swans.isHuntable(first), "and no fox can get at it there");

            // Ashore, the cygnets get down.
            drain(helper, MIDDLE, 1);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(!first.isPassenger() && !second.isPassenger(), "once the swan is ashore its cygnets get down");
                cleanUp(helper);
            });
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aSwanGuardsTheYoungPondBirds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwanEntity swan = swan(helper, MIDDLE);
        DuckEntity duckling = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.east(3));
        duckling.setBaby(true);
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, MIDDLE.west(11));
        helper.assertTrue(SwanGuardGoal.findTrouble(swan) == null, "a fox far off is no trouble");

        // Near the duckling, it is.
        BlockPos nearDuckling = helper.absolutePos(MIDDLE.east(7));
        fox.teleportTo(nearDuckling.getX() + 0.5, nearDuckling.getY(), nearDuckling.getZ() + 0.5);
        helper.assertTrue(SwanGuardGoal.findTrouble(swan) == fox, "a fox near the duckling is trouble");
        float health = fox.getHealth();
        swan.strike(fox);
        helper.assertTrue(fox.getHealth() < health, "a wing strike hurts it, " + health + " -> " + fox.getHealth());
        fox.discard();

        // Nobody's pet is trouble.
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, MIDDLE.east(4));
        pet.setTame(true, false);
        helper.assertFalse(Swans.isPredator(pet), "a pet wolf is no predator");
        helper.assertTrue(SwanGuardGoal.findTrouble(swan) == null, "and no trouble");
        pet.discard();

        // Anyone who hurts the duckling is, players too.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE.south(5))));
        duckling.hurt(level.damageSources().playerAttack(player), 0.5F);
        helper.assertTrue(SwanGuardGoal.findTrouble(swan) == player, "the player who hurt the duckling is trouble");
        swan.warn(player);
        helper.assertTrue(swan.isWarning() && swan.isBusking(), "the swan hisses with its wings arched");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void foxesHuntDucklingsAshoreButNotInTheWater(GameTestHelper helper) {
        pond(helper, MIDDLE.east(4), 1);
        DuckEntity ashore = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.west(3));
        ashore.setBaby(true);
        DuckEntity swimming = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.east(4).below());
        swimming.setBaby(true);
        DuckEntity grown = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.west(5));
        Fox fox = helper.spawn(EntityType.FOX, MIDDLE.north(8));
        Wolf wolf = helper.spawn(EntityType.WOLF, MIDDLE.south(8));
        helper.assertTrue(Swans.knowsAboutSwans(fox) && Swans.knowsAboutSwans(wolf),
                "foxes learn to hunt ducklings, and foxes and wolves to keep clear of swans");
        fox.discard();
        wolf.discard();
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(Swans.isHuntable(ashore), "a duckling ashore is fair game for a fox");
            helper.assertTrue(swimming.isInWater() && !Swans.isHuntable(swimming), "one out on the water is safe");
            helper.assertFalse(Swans.isHuntable(grown), "and a grown duck is too big");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCallDuckSoundsTheAlarmAndSwansAnswer(GameTestHelper helper) {
        pond(helper, MIDDLE.east(5), 1);
        DuckEntity call = callDuck(helper, MIDDLE);
        DuckEntity plain = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.south(6));
        SwanEntity cygnet = cygnet(helper, MIDDLE.south(2));
        SwanEntity swan = swan(helper, MIDDLE.west(8));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, MIDDLE.north(9));
        helper.assertTrue(CallDucks.isCallDuck(call) && !CallDucks.isCallDuck(plain), "only the call duck is one");
        helper.assertTrue(call.getAttributeValue(Attributes.SCALE) < 1.0, "a call duck is small");

        // (A tick or two for them all to land: nothing finds a path in mid-air.)
        helper.runAfterDelay(3, () -> {
            int answered = CallDucks.raiseAlarm(call, fox);
            long first = CallDucks.lastAlarm(call);
            helper.assertTrue(answered == 1 && swan.alarmTarget() == fox, "the swan answers the alarm, " + answered);
            helper.assertTrue(SwanGuardGoal.findTrouble(swan) == fox, "and goes after the fox");
            helper.assertTrue(cygnet.getNavigation().isInProgress(), "the cygnet ashore runs for the water");

            // Left to itself, it keeps calling while the fox is about; a farm duck doesn't.
            helper.runAfterDelay(CallDucks.ALARM_INTERVAL + 20, () -> {
                helper.assertTrue(CallDucks.lastAlarm(call) > first, "the call duck calls again");
                helper.assertTrue(CallDucks.lastAlarm(plain) == Long.MIN_VALUE, "the farm duck never calls the alarm");
                cleanUp(helper);
            });
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCallDuckCallsAWildDuckDownToThePond(GameTestHelper helper) {
        DuckEntity call = callDuck(helper, MIDDLE);
        DuckEntity wild = CallDucks.callInWildDuck(call);
        helper.assertTrue(wild != null, "a wild duck answers the call");
        double dx = wild.getX() - call.getX();
        double dz = wild.getZ() - call.getZ();
        double away = Math.sqrt(dx * dx + dz * dz);
        helper.assertTrue(away >= 6.0 && away <= CallDucks.LURE_RANGE + 2, "it comes down a way off, " + away);
        helper.assertTrue(wild.getY() > call.getY() + 3.0, "out of the sky");
        wild.discard();

        // With ducks enough round it already, none comes.
        List<DuckEntity> flock = new ArrayList<>();
        for (int i = 1; i < CallDucks.lureMaxDucks(); i++) {
            flock.add(helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.east(i % 4 + 1).north(i / 4)));
        }
        helper.assertTrue(CallDucks.callInWildDuck(call) == null, "no wild duck comes to a pond with " + (flock.size() + 1) + " ducks");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aSwanKeepsItsKindAndMateThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SwanEntity swan = swan(helper, MIDDLE);
        SwanEntity mate = swan(helper, MIDDLE.east(2));
        swan.setVariant(SwanEntity.Variant.BLACK);
        swan.pairWith(mate);
        CompoundTag saved = swan.saveWithoutId(new CompoundTag());
        SwanEntity copy = Swans.ENTITY.get().create(level);
        helper.assertTrue(copy != null, "a swan can be made");
        copy.load(saved);
        helper.assertTrue(copy.getVariant() == SwanEntity.Variant.BLACK && mate.getUUID().equals(copy.mateId()),
                "it keeps its kind and its mate");
        cleanUp(helper);
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(0, 8, 0);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(animal -> {
            animal.ejectPassengers();
            animal.discard();
        });
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
