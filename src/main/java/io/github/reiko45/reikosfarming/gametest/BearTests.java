package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.BearDenBlock;
import io.github.reiko45.reikosfarming.bear.BearDenBlockEntity;
import io.github.reiko45.reikosfarming.bear.BearEntity;
import io.github.reiko45.reikosfarming.bear.BearFishGoal;
import io.github.reiko45.reikosfarming.bear.BearRaidGoal;
import io.github.reiko45.reikosfarming.bear.BearSprayItem;
import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.boar.WildBoarEntity;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for black and grizzly bears: cleaning out a hive and stripping a berry bush, what's worth raiding, a fence keeping them
 * off it, and an appetite that runs out; catching a fish; whom they warn, and the charge that comes of not listening; turning on
 * whoever hurts them; Bear Spray and the Bear Bell; sleeping at night; digging a den and sleeping the winter in it, waking with
 * a cub, being woken early; and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor. Bears are up by day and sleep at night, so they run in batches of their
 * own at noon and at midnight, and the one that needs snow in a batch by itself. Each test removes what it brought, so none is
 * left for another test's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BearTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "bears";
    private static final String WINTER = "bears_winter";
    private static final String NIGHT = "bears_night";
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static long timeBefore;

    private BearTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = WINTER)
    public static void byWinterDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = WINTER)
    public static void afterTheWinter(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- raids

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void aBearLicksOutAHiveAndStripsABerryBush(GameTestHelper helper) {
        ground(helper);
        BlockPos hive = new BlockPos(9, 1, 9);
        BlockPos bush = new BlockPos(15, 1, 9);
        helper.setBlock(hive, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5));
        helper.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        BearEntity bear = helper.spawn(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 17));
        helper.assertTrue(bear.isForaging(), "at noon a bear is out looking for food");

        helper.succeedWhen(() -> {
            helper.assertBlockProperty(hive, BeehiveBlock.HONEY_LEVEL, 0);
            helper.assertBlockProperty(bush, SweetBerryBushBlock.AGE, 1);
            helper.assertTrue(bear.raided() == 2, "that's two raids: " + bear.raided() + ", " + AnimalWatch.whatItIsDoing(helper, bear));
            helper.assertTrue(bear.mealsLeft() == Bears.appetite() - 2, "and two meals");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aFenceKeepsABearOffTheHoneyAndSoDoesAFullBelly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos hive = MIDDLE;
        helper.setBlock(hive, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5));
        fence(helper, MIDDLE, 3);
        BearEntity bear = helper.spawn(Bears.GRIZZLY_BEAR.get(), new BlockPos(12, 1, 20));
        bear.setPersistenceRequired();

        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    helper.assertFalse(new BearRaidGoal(bear).findFood(level), "fenced in, the hive's out of a bear's reach");
                    PathNavigation walk = bear.getNavigation();
                    helper.assertTrue(walk.moveTo(walk.createPath(helper.absolutePos(new BlockPos(18, 1, 20)), 0), 1.0), "it ambles off");
                    helper.assertFalse(new BearRaidGoal(bear).findFood(level), "and doesn't take its stroll for a way to the hive");
                    helper.setBlock(new BlockPos(12, 1, 15), Blocks.AIR);
                    helper.setBlock(new BlockPos(11, 1, 15), Blocks.AIR);
                    helper.setBlock(new BlockPos(13, 1, 15), Blocks.AIR);
                    BearRaidGoal raid = new BearRaidGoal(bear);
                    helper.assertTrue(raid.findFood(level) && helper.absolutePos(hive).equals(raid.find()), "through a gap, it isn't");
                    for (int i = 0; i < Bears.appetite(); i++) {
                        helper.assertTrue(bear.isForaging() && bear.raids(), "still hungry after " + i + " meals");
                        bear.countMeal();
                    }
                    helper.assertFalse(bear.isForaging() || bear.raids(), "full, it's done raiding for the day");
                    helper.assertTrue(bear.mealsLeft() == 0, "with no room for more");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void bearsAreAfterHoneyBerriesAndGrapesAndLeaveThePlantsToGrowBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockState hive = Blocks.BEEHIVE.defaultBlockState();
        helper.assertFalse(Bears.isRaidable(hive.setValue(BeehiveBlock.HONEY_LEVEL, 2)), "a hive with hardly any honey isn't worth the stings");
        helper.assertTrue(Bears.isRaidable(hive.setValue(BeehiveBlock.HONEY_LEVEL, 3)), "one with a good lick in it is");
        BlockState nest = Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5);
        helper.assertTrue(Bears.isRaidable(nest), "and so is a wild nest");
        BlockState bush = Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        helper.assertFalse(Bears.isRaidable(bush.setValue(SweetBerryBushBlock.AGE, 1)), "a bare bush isn't");
        BlockState trellis = Vineyard.GRAPE_TRELLIS.get().defaultBlockState().setValue(GrapeTrellisBlock.AGE, GrapeTrellisBlock.MAX_AGE);
        helper.assertTrue(Bears.isRaidable(trellis.setValue(GrapeTrellisBlock.VINE, VineKind.RED)), "ripe grapes are");
        helper.assertFalse(Bears.isRaidable(trellis.setValue(GrapeTrellisBlock.VINE, VineKind.HOPS)), "ripe hops aren't: bitter");
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.assertFalse(Bears.isRaidable(wheat.getStateForAge(wheat.getMaxAge())), "nor is ripe wheat");

        BearEntity bear = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 15));
        BlockPos vine = new BlockPos(12, 1, 12);
        helper.setBlock(vine, trellis.setValue(GrapeTrellisBlock.VINE, VineKind.GREEN));
        helper.assertTrue(bear.eatAt(level, helper.absolutePos(vine)), "it eats the grapes");
        helper.assertBlockProperty(vine, GrapeTrellisBlock.VINE, VineKind.GREEN);
        helper.assertFalse(GrapeTrellisBlock.isRipe(helper.getBlockState(vine)), "and leaves the vine to grow more");
        helper.assertFalse(bear.eatAt(level, helper.absolutePos(vine)), "so there's nothing left to eat");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).isEmpty(), "it doesn't leave any lying about");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- fishing

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void aBearCatchesASalmonAndEatsItOnTheBank(GameTestHelper helper) {
        ground(helper);
        for (int x = 9; x <= 14; x++) {
            for (int z = 9; z <= 14; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
            }
        }
        helper.assertTrue(BearFishGoal.isFishingSpot(helper.getLevel(), helper.absolutePos(new BlockPos(9, 0, 11))),
                "the shallows by the bank are somewhere to fish from");
        helper.assertFalse(BearFishGoal.isFishingSpot(helper.getLevel(), helper.absolutePos(new BlockPos(11, 0, 11))),
                "the middle of the pond isn't");
        Salmon salmon = helper.spawn(EntityType.SALMON, new BlockPos(11, 0, 11));
        BearEntity bear = helper.spawn(Bears.GRIZZLY_BEAR.get(), new BlockPos(12, 1, 19));

        helper.succeedWhen(() -> {
            helper.assertFalse(salmon.isAlive(), "the bear should catch the salmon, " + AnimalWatch.whatItIsDoing(helper, bear));
            helper.assertTrue(bear.fishEaten() >= 1 && bear.getCatch().isEmpty(), "and eat it, " + AnimalWatch.whatItIsDoing(helper, bear));
            helper.assertTrue(bear.mealsLeft() < Bears.appetite(), "which is a meal");
            cleanUp(helper);
        });
    }

    // ---- temper

    @GameTest(template = YARD, batch = DAY)
    public static void aGrizzlyAndASowWithCubsWontHavePeopleClose(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BearEntity black = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(4, 1, 12));
        black.setMale(false);
        BearEntity grizzly = helper.spawnWithNoFreeWill(Bears.GRIZZLY_BEAR.get(), new BlockPos(20, 1, 12));
        Player byBlack = playerAt(helper, new Vec3(4.5, 1.0, 9.5), GameType.SURVIVAL);
        Player byGrizzly = playerAt(helper, new Vec3(20.5, 1.0, 8.0), GameType.SURVIVAL);
        Player creative = playerAt(helper, new Vec3(20.5, 1.0, 11.0), GameType.CREATIVE);
        Player afar = playerAt(helper, new Vec3(20.5, 1.0, 5.5), GameType.SURVIVAL);

        helper.assertTrue(black.tooClose(List.of(byBlack)) == null, "a black bear on her own doesn't stand her ground");
        helper.assertTrue(black.keepsClearOf(byBlack), "she moves off");
        helper.assertTrue(grizzly.tooClose(List.of(creative, afar, byGrizzly)) == byGrizzly, "a grizzly minds someone four blocks off");
        helper.assertTrue(grizzly.tooClose(List.of(creative, afar)) == null, "but not in creative, or seven blocks off");

        BearEntity cub = black.bearCub(level, level);
        helper.assertTrue(cub != null && cub.isBaby() && black.cubs().contains(cub), "she has a cub");
        helper.assertTrue(black.tooClose(List.of(byBlack)) == byBlack && !black.keepsClearOf(byBlack), "now she stands her ground too");
        helper.assertTrue(cub.tooClose(List.of(byBlack)) == null, "the cub leaves that to her");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 400)
    public static void aChargingBearLeavesOffAfterTwoBlows(GameTestHelper helper) {
        ground(helper);
        BearEntity bear = helper.spawn(Bears.GRIZZLY_BEAR.get(), new BlockPos(12, 1, 18));
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(12, 1, 8));
        float full = golem.getHealth();
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    bear.chargeAfterWarning(golem);
                    helper.assertTrue(bear.getTarget() == golem && !bear.isForaging(), "it charges");
                })
                .thenWaitUntil(() -> helper.assertTrue(bear.getTarget() == null, "it has made its point"))
                .thenExecute(() -> {
                    float lost = full - golem.getHealth();
                    float blow = (float) bear.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
                    helper.assertTrue(lost > blow * 1.5F && lost < blow * 2.5F, "two blows, and no more: " + lost + " of " + blow + " each");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void aHurtBearTurnsOnWhoeverDidItUnlessChargesAreOff(GameTestHelper helper) {
        ground(helper);
        BearEntity bear = helper.spawn(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 14));
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(12, 1, 8));
        helper.startSequence()
                .thenExecuteAfter(5, () -> bear.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F))
                .thenWaitUntil(() -> helper.assertTrue(bear.getTarget() == golem, "hurt, it goes for whoever did it"))
                .thenExecute(() -> {
                    Config.BEARS_CHARGE.set(false);
                    try {
                        bear.aiStep();
                        helper.assertTrue(bear.getTarget() == null, "with bearsCharge off, it leaves them alone");
                    } finally {
                        Config.BEARS_CHARGE.set(true);
                    }
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Bear Spray and the Bear Bell

    @GameTest(template = YARD, batch = DAY)
    public static void bearSpraySendsRaidersRunningAndHarmsNoOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 16.5), GameType.SURVIVAL);
        BearEntity bear = helper.spawnWithNoFreeWill(Bears.GRIZZLY_BEAR.get(), new BlockPos(12, 1, 12));
        bear.setTarget(player);
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(13, 1, 13));
        raccoon.takeLoot(new ItemStack(Items.EGG));
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(11, 1, 13));
        WildBoarEntity boar = helper.spawnWithNoFreeWill(WildBoars.ENTITY.get(), new BlockPos(12, 1, 11));
        BearEntity behind = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 20));
        BearEntity afar = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 5));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(13, 1, 12));
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(11, 1, 12));
        pet.setTame(true, false);
        pet.setOwnerUUID(UUID.randomUUID());

        Vec3 toward = bear.position().subtract(player.position());
        List<Mob> hit = BearSprayItem.puff(level, player.getEyePosition(), toward, player);
        helper.assertTrue(hit.size() == 4 && hit.containsAll(List.of(bear, raccoon, coyote, boar)),
                "it catches the bear, the raccoon, the coyote and the boar, and not those behind, too far off, a cow or a pet: " + hit);
        helper.assertTrue(bear.getTarget() == null && bear.isFleeing() && bear.isSeenOff() && !bear.raids(), "the bear forgets its temper and runs");
        helper.assertTrue(raccoon.isFleeing() && !raccoon.hasLoot() && raccoon.raidsLeft() == 0, "the raccoon drops its loot and is done for the night");
        helper.assertTrue(coyote.isFleeing() && coyote.isSeenOff(), "the coyote's seen off");
        helper.assertTrue(bear.getHealth() == bear.getMaxHealth() && cow.getHealth() == cow.getMaxHealth(), "it hurts nobody");
        helper.assertFalse(behind.isFleeing() || afar.isFleeing(), "the others didn't notice");

        ItemStack can = new ItemStack(Bears.BEAR_SPRAY.get());
        helper.assertTrue(can.getMaxDamage() == BearSprayItem.PUFFS, "a can holds twelve puffs");
        player.setItemInHand(InteractionHand.MAIN_HAND, can);
        helper.assertTrue(can.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "it's sprayed with a right click");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "that's one of them gone");
        helper.assertTrue(player.getCooldowns().isOnCooldown(Bears.BEAR_SPRAY.get()), "with a moment between puffs");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void bearsHearABearBellComingAndMoveOff(GameTestHelper helper) {
        ground(helper);
        BearEntity grizzly = helper.spawnWithNoFreeWill(Bears.GRIZZLY_BEAR.get(), new BlockPos(12, 1, 20));
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 8.5), GameType.SURVIVAL);
        helper.assertFalse(Bears.canBeHeard(player) || grizzly.keepsClearOf(player), "it doesn't hear a quiet walker, or make way for one");
        player.getInventory().setItem(20, new ItemStack(Bears.BEAR_BELL.get()));
        helper.assertTrue(Bears.canBeHeard(player) && grizzly.keepsClearOf(player), "a bell in the pack carries: it moves off, twelve blocks away");
        player.setPose(Pose.CROUCHING);
        helper.assertFalse(Bears.canBeHeard(player), "creeping keeps it still");
        player.setPose(Pose.STANDING);

        Vec3 near = helper.absoluteVec(new Vec3(12.5, 1.0, 15.5));
        player.moveTo(near.x, near.y, near.z, 0.0F, 0.0F);
        helper.assertTrue(grizzly.tooClose(List.of(player)) == null, "and someone it heard coming can be five blocks off without a warning");
        player.getInventory().clearContent();
        helper.assertTrue(grizzly.tooClose(List.of(player)) == player, "someone it didn't can't");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- night and winter

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400)
    public static void aBearSleepsAtNightAndWakesIfYouBlunderUpToIt(GameTestHelper helper) {
        ground(helper);
        BearEntity bear = helper.spawn(Bears.BLACK_BEAR.get(), MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bear.isAsleep(), "at midnight a bear lies down and sleeps, "
                        + AnimalWatch.whatItIsDoing(helper, bear)))
                .thenExecute(() -> {
                    Vec3 beside = bear.position().add(2.0, 0.0, 0.0);
                    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                    player.moveTo(beside.x, beside.y, beside.z, 0.0F, 0.0F);
                    helper.assertTrue(bear.wakerAmong(List.of(player)) == player, "someone walking up to it would wake it");
                    player.setPose(Pose.CROUCHING);
                    helper.assertTrue(bear.wakerAmong(List.of(player)) == null, "someone creeping past wouldn't");
                    helper.assertFalse(bear.isForaging(), "it doesn't look for food at night");
                    bear.hurt(helper.getLevel().damageSources().generic(), 1.0F);
                    helper.assertFalse(bear.isAsleep(), "a blow wakes it");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = WINTER, timeoutTicks = 1200)
    public static void whereItSnowsAFatBearDigsADenAndGoesInForTheWinter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BearEntity bear = helper.spawn(Bears.GRIZZLY_BEAR.get(), MIDDLE);
        bear.setCoat(BearEntity.Coat.SILVERTIP);
        bear.setMale(false);
        bear.setFat(BearEntity.WINTER_FAT);
        helper.assertFalse(bear.isDrowsy(), "it doesn't get drowsy where there's no snow");
        BearEntity cub = bear.bearCub(level, level);
        helper.assertTrue(cub != null && !cub.isDrowsy(), "she has a cub");
        Holder<Biome> before = level.getBiome(helper.absolutePos(MIDDLE));
        fillBiome(helper, level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.SNOWY_TAIGA));
        helper.assertTrue(bear.isDrowsy() && !bear.isForaging(), "in the snow she's ready for bed");

        helper.succeedWhen(() -> {
            List<BearDenBlockEntity> dens = Bears.densNear(level, helper.absolutePos(MIDDLE), 12);
            helper.assertTrue(dens.size() == 1, "she digs a den, one: " + dens.size() + ", " + AnimalWatch.whatItIsDoing(helper, bear));
            BearDenBlockEntity den = dens.getFirst();
            helper.assertTrue(den.insideCount() == 2 && den.isGrizzly() && bear.isRemoved() && cub.isRemoved(),
                    "and goes in, with her cub, " + AnimalWatch.whatItIsDoing(helper, bear));
            BlockState state = den.getBlockState();
            helper.assertTrue(level.getBlockState(den.getBlockPos()).getValue(BearDenBlock.OCCUPIED) && state.getValue(BearDenBlock.SNOWY),
                    "it's a den under the snow with somebody in it");
            helper.assertTrue(den.daysLeft() == Bears.winterDays(), "for the winter: " + den.daysLeft());
            assertStatus(helper, den, "asleep_with_cubs", "a look inside");
            fillBiome(helper, before);
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void whenTheWintersOverASowComesOutWithACub(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BearDenBlockEntity den = den(helper, MIDDLE);
        assertStatus(helper, den, "empty", "nobody in it yet");
        BearEntity sow = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 16));
        sow.setMale(false);
        sow.setCoat(BearEntity.Coat.CINNAMON);
        sow.setFat(BearEntity.WINTER_FAT);
        UUID who = sow.getUUID();
        helper.assertTrue(den.admit(sow) && den.isOccupied() && sow.isRemoved(), "in she goes");
        BearEntity late = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(18, 1, 16));
        helper.assertFalse(den.admit(late), "there's no room for another");
        assertStatus(helper, den, "asleep", "asleep for days yet");

        long now = level.getDayTime();
        double chance = Config.BEAR_CUB_CHANCE.get();
        Config.BEAR_CUB_CHANCE.set(1.0);
        try {
            den.tick(level);
            helper.assertTrue(den.isOccupied(), "she sleeps on");
            level.setDayTime(now + (Bears.winterDays() - 1) * 24000L);
            assertStatus(helper, den, "asleep_last_day", "the last day of it");
            level.setDayTime(now + Bears.winterDays() * 24000L);
            helper.setBlock(MIDDLE.north(), Blocks.STONE);
            den.tick(level);
            helper.assertTrue(den.isOccupied(), "she can't come out with a rock in the way");
            helper.setBlock(MIDDLE.north(), Blocks.AIR);
            den.tick(level);
        } finally {
            level.setDayTime(now);
            Config.BEAR_CUB_CHANCE.set(chance);
        }
        helper.assertFalse(den.isOccupied(), "then the winter's over");
        helper.assertBlockProperty(MIDDLE, BearDenBlock.OCCUPIED, false);
        helper.assertTrue(level.getEntity(who) instanceof BearEntity up && up.getCoat() == BearEntity.Coat.CINNAMON && up.fat() == 0
                && !up.isDrowsy() && !up.cubs().isEmpty() && up.cubs().size() <= 2, "out she comes, thin, with a cub or two");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aBearWokenEarlyComesOutAngry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 9.5), GameType.SURVIVAL);
        BearDenBlockEntity den = den(helper, MIDDLE);
        BearEntity bear = helper.spawnWithNoFreeWill(Bears.BLACK_BEAR.get(), new BlockPos(12, 1, 16));
        helper.assertTrue(den.admit(bear), "a bear goes in");
        CompoundTag saved = den.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(den.getBlockPos(), den.getBlockState(), saved, level.registryAccess());
        helper.assertTrue(loaded instanceof BearDenBlockEntity copy && copy.isOccupied() && copy.insideCount() == 1 && !copy.isGrizzly(),
                "and it's still in there after a save");

        List<BearEntity> out = den.disturb(level, player);
        helper.assertTrue(out.size() == 1 && out.getFirst().getTarget() == player, "hit the den and out it comes, after you");
        helper.assertTrue(den.disturb(level, player).isEmpty(), "that's everyone");
        helper.assertTrue(den.admit(out.getFirst()), "it goes back in");
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertTrue(level.getEntitiesOfClass(BearEntity.class, helper.getBounds()).size() == 1, "breaking the den lets it out as well");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- saving

    @GameTest(template = YARD, batch = DAY)
    public static void bearsKeepTheirCoatsMealsAndCatchWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BearEntity bear = helper.spawnWithNoFreeWill(Bears.GRIZZLY_BEAR.get(), MIDDLE);
        bear.setCoat(BearEntity.Coat.BLOND);
        bear.setMale(true);
        bear.setFat(3);
        bear.countMeal();
        bear.setCatch(new ItemStack(Items.SALMON));
        bear.spray(bear.position().add(1.0, 0.0, 0.0));
        helper.assertTrue(bear.getCatch().isEmpty(), "sprayed, it drops its fish");
        bear.setCatch(new ItemStack(Items.COD));
        CompoundTag data = new CompoundTag();
        bear.saveWithoutId(data);
        BearEntity copy = Bears.GRIZZLY_BEAR.get().create(level);
        helper.assertTrue(copy != null, "a grizzly can be made");
        copy.load(data);
        helper.assertTrue(copy.getCoat() == BearEntity.Coat.BLOND && copy.isMale() && copy.fat() == bear.fat()
                && copy.mealsLeft() == Bears.appetite() - 1 && copy.isSeenOff() && copy.getCatch().is(Items.COD), "it keeps all of it");
        helper.assertTrue(BearEntity.Coat.byName("blond", false) == BearEntity.Coat.BLACK, "a black bear can't have a grizzly's coat");
        helper.assertTrue(bear.isMale() && !bear.canFallInLove() && !bear.canBeLeashed(), "and stays wild");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A dirt floor over the whole yard, so the animals stand at y 1. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** A square of fence round {@code middle}, {@code radius} blocks out from it. */
    private static void fence(GameTestHelper helper, BlockPos middle, int radius) {
        for (int i = -radius; i <= radius; i++) {
            for (BlockPos pos : List.of(middle.offset(i, 0, -radius), middle.offset(i, 0, radius), middle.offset(-radius, 0, i),
                    middle.offset(radius, 0, i))) {
                helper.setBlock(pos, Blocks.OAK_FENCE);
            }
        }
    }

    /** An empty den at {@code pos}, its mouth to the north. */
    private static BearDenBlockEntity den(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Bears.DEN.get());
        return helper.getBlockEntity(pos);
    }

    /** Changes the biome of the whole yard, and of the ground under it: the game blurs the edges of biomes together. */
    private static void fillBiome(GameTestHelper helper, Holder<Biome> biome) {
        AABB bounds = helper.getBounds();
        FillBiomeCommand.fill(helper.getLevel(), BlockPos.containing(bounds.minX, bounds.minY - 4, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.minY + 6, bounds.maxZ), biome).ifRight(error -> {
            throw new IllegalStateException("couldn't change the biome: " + error.getMessage());
        });
    }

    /** A pretend player of {@code mode}, standing at {@code at} in the yard. */
    private static Player playerAt(GameTestHelper helper, Vec3 at, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    private static void assertStatus(GameTestHelper helper, BearDenBlockEntity den, String key, String message) {
        Component status = BearDenBlock.status(den);
        String expected = "block.reikosfarming.bear_den." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    /** Takes the test's dens away and removes its animals and dropped items, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds();
        BlockPos.betweenClosedStream(bounds).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(Bears.DEN.get()) || state.is(Blocks.BEEHIVE)) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        });
        AABB around = bounds.inflate(2);
        level.getEntitiesOfClass(Animal.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(IronGolem.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Salmon.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
    }
}
