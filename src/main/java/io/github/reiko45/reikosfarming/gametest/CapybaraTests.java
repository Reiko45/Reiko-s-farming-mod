package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.capybara.CapybaraEntity;
import io.github.reiko45.reikosfarming.capybara.CapybaraSoakGoal;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.capybara.LoungeByCapybaraGoal;
import io.github.reiko45.reikosfarming.capybara.RideCapybaraGoal;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigEntity;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for capybaras: calming the cared-for animals round them and keeping lone ones company, petting and flopping, soaking,
 * small animals riding on their backs and others lounging beside them, and keeping it all through a save.
 *
 * <p>They run on the 25 by 25 dog yard in a batch of their own, the animals in the middle, so no other test's capybaras are
 * near enough to count.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CapybaraTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "capybaras";
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    private CapybaraTests() {
    }

    private static CapybaraEntity capybara(GameTestHelper helper, BlockPos pos) {
        CapybaraEntity capybara = helper.spawnWithNoFreeWill(Capybaras.ENTITY.get(), pos);
        capybara.setCoat(CapybaraEntity.Coat.BROWN);
        return capybara;
    }

    private static boolean hasReason(Animal animal, String key) {
        return AnimalCare.reasons(animal).stream()
                .anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    private static boolean hasGoal(PathfinderMob mob, Class<? extends Goal> type) {
        return mob.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).anyMatch(type::isInstance);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCapybaraCalmsTheAnimalsRoundItAndKeepsLoneOnesCompany(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE);
        AlpacaEntity alpaca = helper.spawnWithNoFreeWill(Alpacas.ENTITY.get(), MIDDLE.north(3));
        GuineaPigEntity pig = helper.spawnWithNoFreeWill(GuineaPigs.ENTITY.get(), MIDDLE.south(3));
        float cowBefore = AnimalCare.moodTarget(level, cow);
        helper.assertTrue(Alpacas.herdMood(alpaca) == Alpacas.MOOD_ALONE, "an alpaca on its own is lonely");
        helper.assertTrue(GuineaPigs.isLonely(pig), "and so is a guinea pig");

        // A capybara too far off does nothing.
        CapybaraEntity far = capybara(helper, MIDDLE.east((int) Capybaras.calmRadius() + 3));
        helper.assertTrue(AnimalCare.moodTarget(level, cow) == cowBefore && !Capybaras.keepsCompany(cow), "one far off does nothing");
        far.discard();

        CapybaraEntity capybara = capybara(helper, MIDDLE.east(3));
        float cowAfter = AnimalCare.moodTarget(level, cow);
        helper.assertTrue(Math.abs(cowAfter - cowBefore - Capybaras.MOOD_CALMED) < 0.01F,
                "a capybara nearby calms the cow, " + cowBefore + " -> " + cowAfter);
        helper.assertTrue(hasReason(cow, "care.reikosfarming.reason.capybara_calm"), "and the cow says so");
        helper.assertTrue(Alpacas.herdMood(alpaca) == 0.0F, "the alpaca isn't lonely with a capybara by");
        helper.assertFalse(GuineaPigs.isLonely(pig), "nor the guinea pig");
        helper.assertFalse(hasReason(capybara, "care.reikosfarming.reason.capybara_group"), "one capybara on its own has no group");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aPettedCapybaraFlopsOverAndPurrs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CapybaraEntity capybara = capybara(helper, MIDDLE);
        float before = AnimalCare.moodTarget(level, capybara);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.interactOn(capybara, InteractionHand.MAIN_HAND);
        helper.assertTrue(capybara.getRest() == CapybaraEntity.Rest.FLOP && capybara.restTicks() > 0, "it flops on its side");
        helper.assertTrue(capybara.pettedToday() && hasReason(capybara, "care.reikosfarming.reason.petted"), "it was petted today");
        helper.assertTrue(AnimalCare.moodTarget(level, capybara) > before, "and it's happier for it");
        capybara.stopRest();
        helper.assertFalse(capybara.isResting(), "and gets up again");
        cleanUp(helper);
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aSoakCheersACapybara(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CapybaraEntity dry = capybara(helper, MIDDLE);
        helper.assertTrue(!dry.soakedToday() && hasReason(dry, "care.reikosfarming.reason.capybara_no_soak"), "no soak today yet");
        float without = AnimalCare.moodTarget(level, dry);
        dry.setLastSoak(level.getGameTime());
        helper.assertTrue(dry.soakedToday() && dry.soakedLately(), "after a soak it has had one");
        helper.assertTrue(Math.abs(AnimalCare.moodTarget(level, dry) - without - (Capybaras.MOOD_SOAKED - Capybaras.MOOD_NO_SOAK)) < 0.01F,
                "and it's happier for it");
        dry.setLastSoak(level.getGameTime() - AnimalCare.DAY - 1);
        helper.assertFalse(dry.soakedToday(), "a soak yesterday doesn't count today");

        // It finds water nearby to go and soak in (a pond dug into the yard's floor); and standing in water, it soaks.
        BlockPos pond = MIDDLE.east(4).below();
        helper.setBlock(pond.below(), Blocks.STONE);
        for (BlockPos side : new BlockPos[] {pond.east(), pond.west(), pond.north(), pond.south()}) {
            helper.setBlock(side, Blocks.DIRT);
        }
        helper.setBlock(pond, Blocks.WATER);
        BlockPos found = CapybaraSoakGoal.findWater(level, dry.blockPosition());
        helper.assertTrue(helper.absolutePos(pond).equals(found), "it finds the pond, found " + found);
        CapybaraEntity wet = capybara(helper, pond);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE.east(7));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(wet.isSoaking() && wet.soakedToday(), "a capybara standing in water soaks");
            helper.assertFalse(wet.hasRoomFor(chicken), "nobody rides it in the water");
            helper.setBlock(pond, Blocks.DIRT);
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void smallAnimalsRideARestingCapybara(GameTestHelper helper) {
        CapybaraEntity capybara = capybara(helper, MIDDLE);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE.east(2));
        Rabbit rabbit = helper.spawnWithNoFreeWill(EntityType.RABBIT, MIDDLE.west(2));
        Animal duck = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), MIDDLE.north(2));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE.south(3));

        // (Animals with their free will taken away have no goals at all, so these two keep theirs.)
        Chicken freeChicken = helper.spawn(EntityType.CHICKEN, MIDDLE.east(9));
        Cow freeCow = helper.spawn(EntityType.COW, MIDDLE.west(9));
        helper.assertTrue(hasGoal(freeChicken, RideCapybaraGoal.class), "small animals know to ride a capybara");
        helper.assertTrue(hasGoal(freeCow, LoungeByCapybaraGoal.class) && !hasGoal(freeCow, RideCapybaraGoal.class),
                "a cow knows to lounge beside one instead");
        freeChicken.discard();
        freeCow.discard();
        helper.assertTrue(RideCapybaraGoal.capybaraFor(chicken) == null, "it only climbs on a resting capybara");

        capybara.startRest(CapybaraEntity.Rest.SIT, CapybaraEntity.REST_TIME);
        helper.assertTrue(RideCapybaraGoal.capybaraFor(chicken) == capybara, "a resting one is a seat");
        helper.assertTrue(RideCapybaraGoal.climbOn(chicken, capybara) && chicken.getVehicle() == capybara, "the chicken climbs on");
        helper.assertTrue(capybara.rideEnds(chicken) > helper.getLevel().getGameTime(), "for a while");
        helper.assertTrue(RideCapybaraGoal.climbOn(rabbit, capybara), "a rabbit climbs on too");
        helper.assertFalse(RideCapybaraGoal.climbOn((PathfinderMob) duck, capybara), "but there's room for only two");
        helper.assertFalse(capybara.hasRoomFor(cow), "and never for a cow");
        helper.assertTrue(capybara.getControllingPassenger() == null, "a chicken doesn't steer it");
        capybara.positionRider(chicken);
        Vec3 seat = chicken.position();
        helper.assertTrue(seat.y > capybara.getY() + 0.4, "the chicken sits up on its back, at " + seat.y + " over " + capybara.getY());

        // A cow lounging by it finds a spot beside it.
        Vec3 spot = LoungeByCapybaraGoal.spotBeside(cow, capybara);
        helper.assertTrue(spot != null && spot.distanceTo(capybara.position()) < 2.5, "there's a spot beside it, " + spot);
        cow.teleportTo(spot.x, spot.y, spot.z);
        helper.assertTrue(LoungeByCapybaraGoal.isBeside(cow, capybara), "and once there the cow is beside it");

        // Hurt, it shakes them off.
        capybara.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(!chicken.isPassenger() && !rabbit.isPassenger(), "a hurt capybara shakes its riders off");
            CapybaraEntity pup = capybara(helper, MIDDLE.east(5));
            pup.setBaby(true);
            helper.assertFalse(pup.hasRoomFor(chicken), "a pup carries nobody");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCapybaraKeepsItsCoatAndSoakThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CapybaraEntity capybara = capybara(helper, MIDDLE);
        capybara.setCoat(CapybaraEntity.Coat.DARK);
        capybara.setLastSoak(level.getGameTime() - 100);
        CompoundTag saved = capybara.saveWithoutId(new CompoundTag());
        CapybaraEntity copy = Capybaras.ENTITY.get().create(level);
        helper.assertTrue(copy != null, "a capybara can be made");
        copy.load(saved);
        helper.assertTrue(copy.getCoat() == CapybaraEntity.Coat.DARK && copy.soakedToday(), "it keeps its coat and its soak");
        cleanUp(helper);
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(0, 4, 0);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(animal -> {
            animal.ejectPassengers();
            animal.discard();
        });
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
