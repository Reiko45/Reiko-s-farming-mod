package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlock;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlockEntity;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.OpenStores;
import io.github.reiko45.reikosfarming.critter.OpossumEntity;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.critter.SkunkEntity;
import io.github.reiko45.reikosfarming.critter.SkunkedEffect;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for raccoons, skunks, opossums and the Live Trap: a raccoon raiding an open crate at night and washing what it took at
 * the pond, a weighed-down lid keeping it out, dropping its loot when startled, sleeping under cover by day; a skunk's warning
 * and spray, who frightens it, the smell (milk won't shift it, a swim and Skunk Wash will), villagers refusing to trade and
 * animals shying away, digging the grubs out of crops; an opossum playing dead (and a fox losing interest), its joeys riding,
 * picking ticks and scavenging; and the trap: what its bait draws, catching at night, keeping its animal when broken, letting
 * it go, a skunk spraying out of an uncovered one, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor. Their time of day matters, so they run in two batches of their own,
 * one at noon and one at midnight. Each test removes its animals, stores and traps, so none are left for another test's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NightCritterTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "night_critters";
    private static final String NIGHT = "night_critters_night";
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private NightCritterTests() {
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

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- raccoons

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightARaccoonRaidsAnOpenCrateAndWashesWhatItTookAtThePond(GameTestHelper helper) {
        ground(helper);
        BlockPos cratePos = new BlockPos(12, 1, 12);
        IItemHandler crate = crate(helper, cratePos, 6);
        helper.setBlock(new BlockPos(12, 0, 6), Blocks.WATER);
        RaccoonEntity raccoon = helper.spawn(NightCritters.RACCOON.get(), new BlockPos(12, 1, 16));
        helper.assertTrue(raccoon.isOut() && raccoon.raidsLeft() > 0, "at midnight a raccoon is out, with raids left in it");

        helper.succeedWhen(() -> {
            helper.assertTrue(raccoon.stolen() >= 1, "the raccoon should take something from the open crate");
            helper.assertTrue(crate.getStackInSlot(0).getCount() <= 5, "one carrot fewer in the crate");
            helper.assertTrue(raccoon.washed() >= 1, "it washes what it took at the water's edge");
            helper.assertTrue(raccoon.eaten() >= 1 && !raccoon.hasLoot(), "and eats it");
            helper.assertTrue(raccoon.raidsLeft() < NightCritters.raccoonRaidsPerNight(), "it counts the raid");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aLidWeighedDownKeepsRaccoonsOutOfACrateButNotOutOfANestingBox(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos cratePos = new BlockPos(12, 1, 12);
        IItemHandler crate = crate(helper, cratePos, 4);
        BlockPos at = helper.absolutePos(cratePos);
        helper.assertTrue(OpenStores.isOpen(level, at) && OpenStores.hasFood(level, at), "an open crate of carrots is fair game");

        helper.setBlock(cratePos.above(), Blocks.STONE);
        helper.assertTrue(OpenStores.isWeighedDown(level, at) && !OpenStores.isOpen(level, at), "a stone on its lid keeps it shut");
        helper.assertTrue(OpenStores.steal(level, at, level.getRandom()).isEmpty(), "so nothing comes out of it");
        helper.assertTrue(crate.getStackInSlot(0).getCount() == 4, "and the crate keeps its carrots");
        helper.setBlock(cratePos.above(), Blocks.AIR);
        ItemStack taken = OpenStores.steal(level, at, level.getRandom());
        helper.assertTrue(taken.is(Items.CARROT) && taken.getCount() == 1, "lid off, a raccoon takes one carrot: " + taken);
        helper.assertTrue(crate.getStackInSlot(0).getCount() == 3, "one fewer in the crate");

        // A Nesting Box has no lid: a block over it doesn't keep a raccoon out.
        BlockPos nest = new BlockPos(6, 1, 12);
        helper.setBlock(nest, ChickenCoop.NESTING_BOX.get());
        helper.setBlock(nest.above(), Blocks.STONE);
        helper.assertTrue(OpenStores.isOpen(level, helper.absolutePos(nest)), "a nesting box is open whatever's above it");

        // It looks only at stores with food in them, nearest first.
        BlockPos empty = new BlockPos(16, 1, 12);
        crate(helper, empty, 0);
        BlockPos far = new BlockPos(20, 1, 12);
        crate(helper, far, 2);
        List<BlockPos> raidable = OpenStores.raidableNear(level, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(13, 1, 12))), 16,
                pos -> false);
        helper.assertTrue(raidable.size() == 2 && raidable.get(0).equals(at) && raidable.get(1).equals(helper.absolutePos(far)),
                "it sees the two crates with carrots in them, nearest first, and not the empty one: " + raidable);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aStartledRaccoonDropsWhatItWasCarryingAndRuns(GameTestHelper helper) {
        ground(helper);
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(12, 1, 12));
        raccoon.takeLoot(new ItemStack(Items.EGG));
        helper.assertTrue(raccoon.hasLoot() && raccoon.stolen() == 1, "it carries off an egg");
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 13.5), GameType.SURVIVAL);
        raccoon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(raccoon.hasLoot(), "grabbed at, it drops the egg");
        helper.assertTrue(raccoon.isFleeing(), "and runs off");
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, raccoon.getBoundingBox().inflate(2.0),
                item -> item.getItem().is(Items.EGG));
        helper.assertTrue(dropped.size() == 1, "the egg lies where it dropped it");

        // Crouching and holding out a hand, a player gets chittered at instead.
        RaccoonEntity calm = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(6, 1, 12));
        calm.takeLoot(new ItemStack(Items.CARROT));
        Player crouching = playerAt(helper, new Vec3(6.5, 1.0, 13.5), GameType.SURVIVAL);
        crouching.setShiftKeyDown(true);
        calm.mobInteract(crouching, InteractionHand.MAIN_HAND);
        helper.assertTrue(calm.hasLoot() && !calm.isFleeing(), "it keeps its carrot and stays put");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 400)
    public static void byDayARaccoonBedsDownBesideCoverAndSleeps(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(new BlockPos(12, 1, 8), Blocks.FERN);
        RaccoonEntity raccoon = helper.spawn(NightCritters.RACCOON.get(), new BlockPos(12, 1, 12));
        helper.assertFalse(raccoon.isOut(), "at noon a raccoon isn't out");

        helper.succeedWhen(() -> {
            helper.assertTrue(raccoon.isAsleep(), "by day the raccoon should curl up and sleep");
            helper.assertTrue(raccoon.isCover(raccoon.blockPosition()), "under or beside cover: the fern");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void aSleepingRaccoonWakesAtNight(GameTestHelper helper) {
        ground(helper);
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(12, 1, 12));
        raccoon.setAsleep(true);
        raccoon.aiStep();
        helper.assertFalse(raccoon.isAsleep(), "at night it's awake");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- skunks

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void aSkunkStampsAWarningThenSpraysAFoxThatStays(GameTestHelper helper) {
        ground(helper);
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), new BlockPos(12, 1, 12));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 1, 15));
        helper.assertTrue(skunk.canSpray(), "a skunk is ready to spray");

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(skunk.isWarning(), "a fox close by: it stamps and raises its tail"))
                .thenExecute(() -> helper.assertFalse(fox.hasEffect(NightCritters.SKUNKED), "it warns before it sprays"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(fox.hasEffect(NightCritters.SKUNKED), "the fox didn't leave: it gets sprayed");
                    helper.assertTrue(skunk.sprays() == 1 && !skunk.canSpray(), "the skunk has to reload now");
                    helper.assertFalse(skunk.isWarning(), "and stops stamping");
                    helper.assertTrue(skunk.isFleeing(), "and runs off");
                })
                .thenExecute(() -> {
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(AreaEffectCloud.class, helper.getBounds().inflate(2.0))
                            .size() == 1, "the smell hangs in the air a while");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aSkunkMindsASprintingOrBlunderingPlayerButNotOneCreepingPast(GameTestHelper helper) {
        ground(helper);
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), new BlockPos(12, 1, 12));
        double range = SkunkEntity.WARN_RANGE;
        Player near = playerAt(helper, new Vec3(12.5, 1.0, 14.0), GameType.SURVIVAL);
        helper.assertTrue(skunk.isThreat(near, range), "a player walking right up to it frightens it");
        near.setPose(Pose.CROUCHING);
        helper.assertFalse(skunk.isThreat(near, range), "a crouching one doesn't");
        Player further = playerAt(helper, new Vec3(12.5, 1.0, 16.0), GameType.SURVIVAL);
        helper.assertFalse(skunk.isThreat(further, range), "a player walking past a few blocks off doesn't");
        further.setSprinting(true);
        helper.assertTrue(skunk.isThreat(further, range), "a sprinting one does");
        Player spectator = playerAt(helper, new Vec3(12.5, 1.0, 13.0), GameType.SPECTATOR);
        helper.assertFalse(skunk.isThreat(spectator, range), "a spectator never does");
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 1, 15));
        helper.assertTrue(skunk.isThreat(fox, range), "a fox does");
        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(13, 1, 12));
        helper.assertFalse(skunk.isThreat(opossum, range), "another night wanderer doesn't");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aGrabbedSkunkSpraysAtOnceThenHasToReloadAndRuns(GameTestHelper helper) {
        ground(helper);
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), new BlockPos(12, 1, 12));
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 13.5), GameType.SURVIVAL);
        Player sniffer = playerAt(helper, new Vec3(11.5, 1.0, 12.5), GameType.SURVIVAL);
        sniffer.setShiftKeyDown(true);
        skunk.mobInteract(sniffer, InteractionHand.MAIN_HAND);
        helper.assertTrue(skunk.sprays() == 0 && !sniffer.hasEffect(NightCritters.SKUNKED), "a crouching hand gets sniffed, not sprayed");

        skunk.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.hasEffect(NightCritters.SKUNKED), "a grabbing hand gets sprayed, with no warning");
        helper.assertTrue(player.hasEffect(MobEffects.CONFUSION), "and the player's eyes water");
        helper.assertTrue(player.getEffect(NightCritters.SKUNKED).getDuration() == NightCritters.skunkSmellTime(),
                "the smell lasts the configured time");
        helper.assertTrue(skunk.sprays() == 1 && !skunk.canSpray(), "then it has to reload");
        skunk.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(skunk.sprays() == 1 && skunk.isFleeing(), "with nothing left to spray, it runs");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void milkDoesntShiftTheSkunkSmellButASwimAndSkunkWashDo(GameTestHelper helper) {
        ground(helper);
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 12.5), GameType.SURVIVAL);
        helper.assertTrue(SkunkedEffect.drench(player, null), "a player gets drenched");
        player.removeEffectsCuredBy(EffectCures.MILK);
        helper.assertTrue(player.hasEffect(NightCritters.SKUNKED), "milk doesn't take the smell off");
        int before = player.getEffect(NightCritters.SKUNKED).getDuration();
        SkunkedEffect.rinse(player, 40);
        helper.assertTrue(player.getEffect(NightCritters.SKUNKED).getDuration() == before - 40, "a swim wears it off faster");

        ItemStack wash = new ItemStack(NightCritters.SKUNK_WASH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wash);
        InteractionResultHolder<ItemStack> used = wash.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(used.getResult().consumesAction(), "Skunk Wash can be used on yourself");
        helper.assertFalse(player.hasEffect(NightCritters.SKUNKED), "and takes the smell right off");
        helper.assertTrue(used.getObject().is(Items.GLASS_BOTTLE), "leaving the empty bottle: " + used.getObject());
        ItemStack another = new ItemStack(NightCritters.SKUNK_WASH.get());
        helper.assertFalse(another.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "and isn't wasted on someone who doesn't smell");

        // It washes an animal too.
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 8));
        SkunkedEffect.drench(cow, null);
        ItemStack forCow = new ItemStack(NightCritters.SKUNK_WASH.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, forCow);
        forCow.interactLivingEntity(player, cow, InteractionHand.MAIN_HAND);
        helper.assertFalse(cow.hasEffect(NightCritters.SKUNKED), "Skunk Wash washes a skunked cow");
        helper.assertTrue(player.getMainHandItem().is(NightCritters.SKUNK_WASH.get()) && player.getMainHandItem().getCount() == 1,
                "using one of the two");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void villagersWontTradeAndAnimalsShyAwayFromSomeoneWhoSmellsOfSkunk(GameTestHelper helper) {
        ground(helper);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(12, 1, 12));
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 14.0), GameType.SURVIVAL);
        helper.assertTrue(CommonHooks.onInteractEntity(player, villager, InteractionHand.MAIN_HAND) == null,
                "a villager will trade with someone who smells fine");
        SkunkedEffect.drench(player, null);
        InteractionResult refused = CommonHooks.onInteractEntity(player, villager, InteractionHand.MAIN_HAND);
        helper.assertTrue(refused != null && refused.consumesAction(), "but not with someone who smells of skunk");
        helper.assertTrue(villager.getUnhappyCounter() > 0, "it shakes its head");

        // Farm animals near them move off; not a pet, or one on a lead.
        player.moveTo(helper.absoluteVec(new Vec3(12.5, 1.0, 20.5)));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(12, 1, 17));
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(10, 1, 18));
        pet.setOwnerUUID(UUID.randomUUID());
        pet.setTame(true, false);
        Cow tied = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(15, 1, 18));
        tied.setLeashedTo(villager, true);
        List<Animal> sentOff = SkunkedEffect.scareAnimals(helper.getLevel(), player);
        helper.assertTrue(sentOff.contains(cow), "the loose cow is sent off");
        helper.assertFalse(sentOff.contains(pet), "not the pet");
        helper.assertFalse(sentOff.contains(tied), "or the cow on a lead");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightASkunkDigsTheGrubsOutOfCropsWithPests(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos buggy = new BlockPos(12, 1, 8);
        plant(helper, buggy);
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        SkunkEntity skunk = helper.spawn(NightCritters.SKUNK.get(), new BlockPos(12, 1, 15));

        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "the skunk should dig the grubs out");
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertTrue(skunk.meals() >= 1 && skunk.mealsLeft() < SkunkEntity.APPETITE, "it counts the meal");
            cleanUp(helper);
        });
    }

    // ---- opossums

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void anOpossumPlaysDeadWhenAFoxComesCloseAndGetsUpOnceItsGone(GameTestHelper helper) {
        ground(helper);
        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 12));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 1, 14));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(opossum.isPlayingDead(), "a fox close by: the opossum plays dead"))
                .thenExecute(() -> {
                    helper.assertTrue(opossum.faints() == 1, "it counts the faint");
                    fox.discard();
                })
                .thenWaitUntil(() -> helper.assertFalse(opossum.isPlayingDead(), "once all's quiet, it gets up"))
                .thenExecute(() -> {
                    helper.assertTrue(opossum.isFleeing(), "and hurries off");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aFoxHuntingAnOpossumLosesInterestWhenItPlaysDead(GameTestHelper helper) {
        ground(helper);
        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 12));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 1, 18));
        fox.setTarget(opossum);
        opossum.playDead(fox);
        helper.assertTrue(opossum.isPlayingDead(), "it keels over");
        helper.assertTrue(fox.getTarget() == null, "and the fox loses interest");

        // A grabbing hand makes another play dead; a crouching one gets sniffed.
        OpossumEntity other = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(6, 1, 12));
        Player crouching = playerAt(helper, new Vec3(6.5, 1.0, 13.5), GameType.SURVIVAL);
        crouching.setShiftKeyDown(true);
        other.mobInteract(crouching, InteractionHand.MAIN_HAND);
        helper.assertFalse(other.isPlayingDead(), "a crouching hand gets sniffed");
        Player grabbing = playerAt(helper, new Vec3(6.5, 1.0, 13.5), GameType.SURVIVAL);
        other.mobInteract(grabbing, InteractionHand.MAIN_HAND);
        helper.assertTrue(other.isPlayingDead(), "a grabbing one makes it play dead");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void joeysRideOnTheirMothersBackUntilTheyGrowUp(GameTestHelper helper) {
        ground(helper);
        OpossumEntity mother = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 12));
        OpossumEntity joey = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 12));
        joey.setBaby(true);

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(joey.getVehicle() == mother, "the joey climbs onto its mother's back"))
                .thenExecute(() -> {
                    helper.assertFalse(mother.canCarryJoey(mother), "a grown opossum doesn't ride");
                    joey.setAge(0);
                    helper.assertFalse(joey.isPassenger(), "grown up, it gets down");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightAnOpossumPicksTheTicksOffACow(GameTestHelper helper) {
        if (!Ticks.enabled()) {
            helper.succeed(); // ticks are turned off in this world's config
            return;
        }
        ground(helper);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(12, 1, 8));
        helper.assertTrue(Ticks.infest(cow), "the cow picks up ticks");
        OpossumEntity opossum = helper.spawn(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 15));

        helper.succeedWhen(() -> {
            helper.assertFalse(Ticks.hasTicks(cow), "the opossum should pick the cow's ticks off");
            helper.assertTrue(opossum.groomed() >= 1, "it counts the cow it groomed");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightAnOpossumEatsTheRottenFleshLyingAbout(GameTestHelper helper) {
        ground(helper);
        ItemEntity flesh = helper.spawnItem(Items.ROTTEN_FLESH, new Vec3(12.5, 1.0, 9.5));
        ItemEntity bread = helper.spawnItem(Items.BREAD, new Vec3(16.5, 1.0, 12.5));
        OpossumEntity opossum = helper.spawn(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 15));

        helper.succeedWhen(() -> {
            helper.assertFalse(flesh.isAlive(), "the opossum should eat the rotten flesh");
            helper.assertTrue(opossum.scavenged() == 1, "it counts what it scavenged");
            helper.assertTrue(bread.isAlive(), "it leaves good food alone");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theyComeInLitters(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(12, 1, 12));
        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(8, 1, 12));
        for (int i = 0; i < 40; i++) {
            int kits = NightCritters.extraBabies(raccoon, level) + 1;
            int joeys = NightCritters.extraBabies(opossum, level) + 1;
            helper.assertTrue(kits >= 3 && kits <= 5, "raccoon kits come three to five: " + kits);
            helper.assertTrue(joeys >= 4 && joeys <= Litters.MAX_LITTER, "opossum joeys four to six: " + joeys);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the Live Trap

    @GameTest(template = YARD, batch = DAY)
    public static void aTrapDrawsOnlyWhatLikesItsBait(GameTestHelper helper) {
        ground(helper);
        LiveTrapBlockEntity trap = trap(helper, new BlockPos(12, 1, 12));
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(12, 1, 6));
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), new BlockPos(8, 1, 6));
        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(16, 1, 6));
        assertStatus(helper, trap, "unbaited", "set but not baited");
        helper.assertFalse(trap.canCatch(raccoon), "an unbaited trap draws nothing");

        trap.setBait(new ItemStack(Items.COD));
        assertStatus(helper, trap, "waiting", "set and baited");
        helper.assertTrue(trap.canCatch(raccoon), "fish draws a raccoon");
        helper.assertFalse(trap.canCatch(skunk) || trap.canCatch(opossum), "but not a skunk or an opossum");
        trap.setBait(new ItemStack(Soils.EARTHWORM.get()));
        helper.assertTrue(trap.canCatch(skunk) && !trap.canCatch(raccoon), "an earthworm draws a skunk");
        trap.setBait(new ItemStack(Items.APPLE));
        helper.assertTrue(trap.canCatch(opossum) && !trap.canCatch(skunk), "an apple an opossum");
        helper.assertFalse(LiveTrapBlockEntity.isBait(new ItemStack(Items.STONE)), "a stone is no bait");

        trap.setDoor(false);
        helper.assertFalse(trap.canCatch(opossum), "a sprung trap catches nothing");
        assertStatus(helper, trap, "shut", "sprung");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightARaccoonWalksIntoABaitedTrapAndTheDoorDrops(GameTestHelper helper) {
        ground(helper);
        LiveTrapBlockEntity trap = trap(helper, new BlockPos(12, 1, 12));
        trap.setBait(new ItemStack(Items.COD));
        RaccoonEntity raccoon = helper.spawn(NightCritters.RACCOON.get(), new BlockPos(12, 1, 5));
        raccoon.setVariant(2);

        helper.succeedWhen(() -> {
            helper.assertTrue(trap.hasAnimal() && trap.animalType() == NightCritters.RACCOON.get(), "the trap should catch the raccoon");
            helper.assertFalse(raccoon.isAlive(), "it's in the trap, not about");
            helper.assertFalse(trap.isSet(), "the door's dropped");
            helper.assertBlockProperty(new BlockPos(12, 1, 12), LiveTrapBlock.SET, false);
            helper.assertTrue(trap.bait().isEmpty(), "it ate the bait");
            helper.assertTrue(trap.caught() == 1, "it counts the catch");
            helper.assertTrue(trap.animal().getString("Variant").equals("cinnamon"), "the trap holds that raccoon, in its coat");
            assertStatus(helper, trap, "holds", "holding a raccoon");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aBrokenTrapKeepsItsAnimalToLetGoSomewhereElse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos first = new BlockPos(8, 1, 12);
        LiveTrapBlockEntity trap = trap(helper, first);
        trap.setBait(new ItemStack(Items.COD));
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(8, 1, 10));
        raccoon.setVariant(2);
        helper.assertTrue(trap.catchAnimal(raccoon), "the trap catches the raccoon");

        BlockState state = helper.getBlockState(first);
        List<ItemStack> drops = Block.getDrops(state, level, helper.absolutePos(first), trap);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(NightCritters.LIVE_TRAP_ITEM.get()), "it drops itself: " + drops);
        ItemStack carried = drops.get(0);
        helper.assertTrue(carried.has(NightCritters.TRAPPED_ANIMAL.get()), "with the raccoon still in it");
        helper.setBlock(first, Blocks.AIR);

        // Set down elsewhere, it's shut, with the raccoon in it.
        BlockPos second = new BlockPos(16, 1, 12);
        Player player = playerAt(helper, new Vec3(16.5, 1.0, 9.5), GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
        BlockPos floor = helper.absolutePos(second.below());
        InteractionResult placed = carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false)));
        helper.assertTrue(placed.consumesAction(), "the trap goes down");
        helper.assertBlockPresent(NightCritters.LIVE_TRAP.get(), second);
        helper.assertBlockProperty(second, LiveTrapBlock.SET, false);
        LiveTrapBlockEntity moved = helper.getBlockEntity(second);
        helper.assertTrue(moved.hasAnimal() && moved.animalType() == NightCritters.RACCOON.get(), "the raccoon's in it");

        // Sneak and right-click: out it comes, in its own coat, and the trap's set again.
        player.setShiftKeyDown(true);
        BlockPos at = helper.absolutePos(second);
        helper.getBlockState(second).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
        helper.assertFalse(moved.hasAnimal(), "the trap is empty");
        helper.assertTrue(moved.isSet(), "and set again");
        List<RaccoonEntity> out = level.getEntitiesOfClass(RaccoonEntity.class, new AABB(at).inflate(2.0));
        helper.assertTrue(out.size() == 1 && out.get(0).getVariant() == 2, "the cinnamon raccoon is let go");
        helper.assertTrue(out.get(0).isFleeing(), "and runs off");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aSkunkLetOutOfAnUncoveredTrapSpraysButNotOutOfACoveredOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos bare = new BlockPos(6, 1, 12);
        BlockPos covered = new BlockPos(12, 1, 12);
        BlockPos picked = new BlockPos(18, 1, 12);
        LiveTrapBlockEntity bareTrap = trapWithSkunk(helper, bare);
        LiveTrapBlockEntity coveredTrap = trapWithSkunk(helper, covered);
        LiveTrapBlockEntity pickedTrap = trapWithSkunk(helper, picked);
        assertStatus(helper, bareTrap, "holds_skunk", "an uncovered trap with a skunk in it");
        Player wool = playerAt(helper, new Vec3(12.5, 1.0, 10.5), GameType.SURVIVAL);
        ItemStack cloth = new ItemStack(Items.WHITE_WOOL, 2);
        wool.setItemInHand(InteractionHand.MAIN_HAND, cloth);
        BlockPos coveredAt = helper.absolutePos(covered);
        helper.getBlockState(covered).useItemOn(cloth, level, wool, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(coveredAt), Direction.UP, coveredAt, false));
        helper.assertTrue(coveredTrap.isCovered() && cloth.getCount() == 1, "wool goes over the trap");
        helper.assertBlockProperty(covered, LiveTrapBlock.COVERED, true);
        assertStatus(helper, coveredTrap, "holds", "a covered trap with a skunk in it");

        Player first = playerAt(helper, new Vec3(6.5, 1.0, 10.5), GameType.SURVIVAL);
        Entity sprayer = bareTrap.release(first);
        helper.assertTrue(sprayer instanceof SkunkEntity skunk && skunk.sprays() == 1, "out of an uncovered trap, the skunk sprays");
        helper.assertTrue(first.hasEffect(NightCritters.SKUNKED), "whoever let it out");
        Player second = playerAt(helper, new Vec3(12.5, 1.0, 10.5), GameType.SURVIVAL);
        Entity calm = coveredTrap.release(second);
        helper.assertTrue(calm instanceof SkunkEntity skunk && skunk.sprays() == 0 && skunk.isFleeing(),
                "out of a covered one, it just runs off");
        helper.assertFalse(second.hasEffect(NightCritters.SKUNKED), "and its opener smells fine");

        // Picking up an uncovered trap with a skunk in it gets you sprayed too.
        Player third = playerAt(helper, new Vec3(18.5, 1.0, 10.5), GameType.SURVIVAL);
        BlockPos pickedAt = helper.absolutePos(picked);
        helper.getBlockState(picked).getBlock().playerWillDestroy(level, pickedAt, helper.getBlockState(picked), third);
        helper.assertTrue(third.hasEffect(NightCritters.SKUNKED), "the skunk sprays out through the mesh");
        helper.assertTrue(pickedTrap.holdsSkunk(), "and stays in the trap");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void trapsAndTheirAnimalsKeepEverythingWhenSavedAndLoaded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos pos = new BlockPos(12, 1, 12);
        LiveTrapBlockEntity trap = trap(helper, pos);
        trap.cover(new ItemStack(Papermaking.CANVAS.get()));
        trap.setBait(new ItemStack(Items.SWEET_BERRIES));
        CompoundTag saved = trap.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(trap.getBlockPos(), trap.getBlockState(), saved, level.registryAccess());
        helper.assertTrue(loaded instanceof LiveTrapBlockEntity copy && copy.isCovered() && copy.bait().is(Items.SWEET_BERRIES)
                && !copy.hasAnimal(), "a trap keeps its cover and bait");

        OpossumEntity opossum = helper.spawnWithNoFreeWill(NightCritters.OPOSSUM.get(), new BlockPos(12, 1, 8));
        opossum.setVariant(2);
        helper.assertTrue(trap.catchAnimal(opossum), "sweet berries draw an opossum");
        saved = trap.saveWithFullMetadata(level.registryAccess());
        loaded = BlockEntity.loadStatic(trap.getBlockPos(), trap.getBlockState(), saved, level.registryAccess());
        helper.assertTrue(loaded instanceof LiveTrapBlockEntity copy && copy.animalType() == NightCritters.OPOSSUM.get()
                && copy.animal().getString("Variant").equals("pale"), "and the animal in it");

        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(6, 1, 6));
        raccoon.setVariant(1);
        raccoon.setAsleep(true);
        CompoundTag data = new CompoundTag();
        raccoon.saveWithoutId(data);
        RaccoonEntity copy = NightCritters.RACCOON.get().create(level);
        helper.assertTrue(copy != null, "a raccoon can be made");
        copy.load(data);
        helper.assertTrue(copy.getVariant() == 1 && copy.variantName().equals("dark") && copy.isAsleep(),
                "a raccoon keeps its coat and its sleep");
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), new BlockPos(18, 1, 6));
        skunk.mobInteract(playerAt(helper, new Vec3(18.5, 1.0, 7.5), GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        CompoundTag skunkData = new CompoundTag();
        skunk.saveWithoutId(skunkData);
        SkunkEntity skunkCopy = NightCritters.SKUNK.get().create(level);
        helper.assertTrue(skunkCopy != null, "a skunk can be made");
        skunkCopy.load(skunkData);
        helper.assertFalse(skunkCopy.canSpray(), "a skunk that's just sprayed is still reloading after a load");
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

    private static void plant(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        BlockState wheat = ((CropBlock) Blocks.WHEAT).getStateForAge(3);
        helper.setBlock(pos, wheat);
    }

    /** A Produce Crate at {@code pos} with {@code carrots} carrots in it; its hatch. */
    private static IItemHandler crate(GameTestHelper helper, BlockPos pos, int carrots) {
        helper.setBlock(pos, ModRegistries.PRODUCE_CRATE.get());
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(items != null, "a crate has a hatch");
        if (carrots > 0) {
            helper.assertTrue(items.insertItem(0, new ItemStack(Items.CARROT, carrots), false).isEmpty(), "carrots go in the crate");
        }
        return items;
    }

    /** A Live Trap at {@code pos}, its door to the north, set. */
    private static LiveTrapBlockEntity trap(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, NightCritters.LIVE_TRAP.get().defaultBlockState().setValue(LiveTrapBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(pos);
    }

    /** A Live Trap at {@code pos} with a skunk caught in it. */
    private static LiveTrapBlockEntity trapWithSkunk(GameTestHelper helper, BlockPos pos) {
        LiveTrapBlockEntity trap = trap(helper, pos);
        trap.setBait(new ItemStack(Soils.EARTHWORM.get()));
        SkunkEntity skunk = helper.spawnWithNoFreeWill(NightCritters.SKUNK.get(), pos.north(2));
        helper.assertTrue(trap.catchAnimal(skunk), "the trap catches a skunk");
        return trap;
    }

    /** A pretend player of {@code mode}, standing at {@code at} in the yard. */
    private static Player playerAt(GameTestHelper helper, Vec3 at, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    private static void assertStatus(GameTestHelper helper, LiveTrapBlockEntity trap, String key, String message) {
        Component status = trap.status();
        String expected = "block.reikosfarming.live_trap." + key;
        helper.assertTrue(status.getContents() instanceof TranslatableContents contents && contents.getKey().equals(expected),
                message + ": it says " + status);
    }

    /** Takes the test's stores and traps away and removes its animals, dropped items and clouds, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds();
        BlockPos.betweenClosedStream(bounds).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(NightCritters.LIVE_TRAP.get()) || state.is(ModRegistries.PRODUCE_CRATE.get())
                    || state.is(ChickenCoop.NESTING_BOX.get())) {
                level.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
            }
        });
        AABB around = bounds.inflate(4);
        level.getEntitiesOfClass(NightCritter.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Fox.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Cow.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Wolf.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(Villager.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
        level.getEntitiesOfClass(AreaEffectCloud.class, around).forEach(Entity::discard);
    }
}
