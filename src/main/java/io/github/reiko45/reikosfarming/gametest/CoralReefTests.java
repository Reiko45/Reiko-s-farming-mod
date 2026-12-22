package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.lying;
import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.CleanerShrimpEntity;
import io.github.reiko45.reikosfarming.coralreef.ClownfishEntity;
import io.github.reiko45.reikosfarming.coralreef.CoralReef;
import io.github.reiko45.reikosfarming.coralreef.LionfishEntity;
import io.github.reiko45.reikosfarming.coralreef.ParrotfishEntity;
import io.github.reiko45.reikosfarming.coralreef.SeaAnemoneBlock;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.kelpcoast.CuttlefishEntity;
import io.github.reiko45.reikosfarming.kelpcoast.KelpCoast;
import io.github.reiko45.reikosfarming.kelpcoast.SunfishEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the coral reef: clownfish, their families and the sea anemones they live in; lionfish, and why you keep your hands
 * off them; parrotfish, that bite coral, leave sand and sleep in a bubble; and cleaner shrimp, that clean whoever holds still.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoralReefTests {
    /** For the tests that are over within the tick. */
    private static final String AT_ONCE = "coralreef";
    private static final String FAMILY = "coralreef_clownfish_family";
    private static final String SCOLDING = "coralreef_clownfish_scold";
    private static final String BY_NIGHT = "coralreef_clownfish_night";
    private static final String BUBBLE = "coralreef_parrotfish_bubble";
    private static final String BITING = "coralreef_parrotfish_bite";
    private static final BlockPos ANEMONE = new BlockPos(12, 1, 12);
    private static long timeBefore;

    private CoralReefTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = FAMILY)
    public static void familyByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = FAMILY)
    public static void afterTheFamily(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = SCOLDING)
    public static void scoldingByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = SCOLDING)
    public static void afterTheScolding(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BY_NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = BY_NIGHT)
    public static void afterTheNight(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BUBBLE)
    public static void bubbleByNight(ServerLevel level) {
        byNight(level);
    }

    @AfterBatch(batch = BUBBLE)
    public static void afterTheBubble(ServerLevel level) {
        afterTheDay(level);
    }

    @BeforeBatch(batch = BITING)
    public static void bitingByDay(ServerLevel level) {
        byDay(level);
    }

    @AfterBatch(batch = BITING)
    public static void afterTheBite(ServerLevel level) {
        afterTheDay(level);
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void theyreFoundOnWarmReefs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (EntityType<?> type : List.of(CoralReef.CLOWNFISH.get(), CoralReef.LIONFISH.get(), CoralReef.PARROTFISH.get(), CoralReef.CLEANER_SHRIMP.get())) {
            helper.assertTrue(turnsUpIn(level, type, Biomes.WARM_OCEAN) && turnsUpIn(level, type, Biomes.LUKEWARM_OCEAN), type + " in warm seas");
            helper.assertFalse(turnsUpIn(level, type, Biomes.COLD_OCEAN), "but no " + type + " in cold ones");
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theyGoInABucketAndComeOutTheSame(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        Diver diver = Diver.in(helper, 12.5, 1.0, 10.5);
        ClownfishEntity clownfish = tank.still(CoralReef.CLOWNFISH.get(), 10.5, 1.5, 12.5);
        clownfish.setKind(ClownfishEntity.Kind.values()[2]);
        LionfishEntity lionfish = tank.still(CoralReef.LIONFISH.get(), 12.5, 1.5, 14.5);
        lionfish.setKind(LionfishEntity.Kind.values()[2]);
        ParrotfishEntity parrotfish = tank.still(CoralReef.PARROTFISH.get(), 14.5, 1.5, 12.5);
        parrotfish.setKind(ParrotfishEntity.Kind.values()[2]);
        parrotfish.setBright(true);
        CleanerShrimpEntity shrimp = tank.still(CoralReef.CLEANER_SHRIMP.get(), 12.5, 1.0, 12.5);
        shrimp.setKind(CleanerShrimpEntity.Kind.values()[1]);
        CuttlefishEntity cuttlefish = tank.still(KelpCoast.CUTTLEFISH.get(), 16.5, 1.5, 12.5);
        cuttlefish.setKind(CuttlefishEntity.Kind.GIANT);
        helper.assertTrue(bucketed(helper, diver, clownfish, CoralReef.CLOWNFISH_BUCKET.get()).getKind() == ClownfishEntity.Kind.values()[2], "the same clownfish");
        helper.assertTrue(bucketed(helper, diver, lionfish, CoralReef.LIONFISH_BUCKET.get()).getKind() == LionfishEntity.Kind.values()[2], "the same lionfish");
        ParrotfishEntity same = bucketed(helper, diver, parrotfish, CoralReef.PARROTFISH_BUCKET.get());
        helper.assertTrue(same.getKind() == ParrotfishEntity.Kind.values()[2] && same.isBright(), "the same parrotfish, in all its colours");
        helper.assertTrue(bucketed(helper, diver, shrimp, CoralReef.CLEANER_SHRIMP_BUCKET.get()).getKind() == CleanerShrimpEntity.Kind.values()[1], "the same shrimp");
        helper.assertTrue(bucketed(helper, diver, cuttlefish, KelpCoast.CUTTLEFISH_BUCKET.get()).getKind() == CuttlefishEntity.Kind.GIANT, "the same cuttlefish");
        diver.leave();
        tank.empty();
        helper.succeed();
    }

    // ---- Sea anemones

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aSeaAnemoneSplitsTillThereAreEnough(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        anemone(helper, ANEMONE);
        BlockPos at = helper.absolutePos(ANEMONE);
        int split = 0;
        while (split < 20 && SeaAnemoneBlock.split(tank.level, at, tank.level.getRandom()) != null) {
            split++;
        }
        helper.assertTrue(split == SeaAnemoneBlock.CROWD - 1, "it makes a bed of them, and no more: " + split);
        helper.setBlock(ANEMONE, CoralReef.anemone(SeaAnemoneBlock.Colour.GREEN));
        helper.assertTrue(!SeaAnemoneBlock.isOpen(tank.level.getBlockState(at)) && SeaAnemoneBlock.split(tank.level, at, tank.level.getRandom()) == null, "one that's dry stays shut");
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void wildAnemonesComeWithAPairOfClownfish(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        boolean grown = CoralReef.ANEMONE_FEATURE.get().place(NoneFeatureConfiguration.INSTANCE, tank.level, tank.level.getChunkSource().getGenerator(),
                tank.level.getRandom(), helper.absolutePos(ANEMONE));
        helper.assertTrue(grown && SeaAnemoneBlock.isOpen(tank.level.getBlockState(helper.absolutePos(ANEMONE))), "a bed of them grows on the bottom");
        List<ClownfishEntity> pair = SeaAnemoneBlock.residents(tank.level, helper.absolutePos(ANEMONE));
        helper.assertTrue(pair.size() == CoralReef.PAIR && pair.get(0).getKind() == pair.get(1).getKind(), "with a pair living in it: " + pair.size());
        helper.assertTrue(CoralReef.clownfishArrive(tank.level, helper.absolutePos(ANEMONE), tank.level.getRandom()) == 0, "and no more come while they're there");
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "coralreef_anemone_sting", timeoutTicks = 400, skyAccess = true)
    public static void aSeaAnemoneStingsWhatDoesntBelongInTheSea(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        anemone(helper, ANEMONE);
        Pig pig = tank.put(EntityType.PIG, 12.5, 1.1, 12.5);
        Cod cod = tank.put(EntityType.COD, 12.5, 1.2, 12.5);
        cod.goalSelector.removeAllGoals(goal -> true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(pig.getLastDamageSource() != null && pig.getLastDamageSource().is(CoralReef.ANEMONE_STING), "a pig gets stung"))
                .thenExecute(() -> {
                    helper.assertTrue(cod.getHealth() == cod.getMaxHealth(), "a fish doesn't");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Clownfish

    @GameTest(template = YARD, batch = FAMILY, timeoutTicks = 2400, skyAccess = true)
    public static void clownfishLiveInAFamilyWithAMotherAtTheHead(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        anemone(helper, ANEMONE);
        BlockPos home = helper.absolutePos(ANEMONE);
        for (int i = 0; i < 3; i++) {
            tank.put(CoralReef.CLOWNFISH.get(), 11.0 + i, 2.5, 13.0);
        }
        Diver diver = Diver.in(helper, 12.5, 2.0, 18.5);
        ClownfishEntity[] mother = new ClownfishEntity[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    List<ClownfishEntity> family = SeaAnemoneBlock.residents(tank.level, home);
                    helper.assertTrue(family.size() == 3, "they all move in: " + family.size());
                    for (int rank = 0; rank < 3; rank++) {
                        helper.assertTrue(family.get(rank).getRank() == rank, "each with a place of its own: " + family.get(rank).getRank());
                    }
                    mother[0] = family.getFirst();
                })
                .thenExecute(() -> {
                    List<ClownfishEntity> family = SeaAnemoneBlock.residents(tank.level, home);
                    helper.assertTrue(family.get(0).getBbWidth() > family.get(1).getBbWidth() && family.get(1).getBbWidth() > family.get(2).getBbWidth(), "she's the biggest");
                    diver.give(family.get(0), new ItemStack(Items.KELP));
                    diver.give(family.get(1), new ItemStack(Items.KELP));
                    helper.assertTrue(mother[0].isTrusting() && diver.getMainHandItem().isEmpty(), "they'll take food from your hand");
                })
                .thenWaitUntil(() -> helper.assertTrue(mother[0].hasEggs(), "feed the pair of them, and there are eggs"))
                .thenExecute(() -> mother[0].hatchSoon())
                .thenWaitUntil(() -> helper.assertFalse(mother[0].hasEggs(), "that hatch"))
                .thenExecute(() -> {
                    int all = tank.level.getEntitiesOfClass(ClownfishEntity.class, helper.getBounds()).size();
                    helper.assertTrue(all == 5 || all == 6, "two or three of them: " + all);
                    helper.assertTrue(SeaAnemoneBlock.residents(tank.level, home).size() == SeaAnemoneBlock.ROOM, "but there's only room for one more");
                    mother[0].discard();
                })
                .thenWaitUntil(() -> {
                    ClownfishEntity head = SeaAnemoneBlock.residents(tank.level, home).getFirst();
                    helper.assertTrue(head != mother[0] && head.getRank() == 0, "with her gone, the father takes her place");
                })
                .thenExecute(() -> {
                    diver.leave();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = SCOLDING, timeoutTicks = 1200, skyAccess = true)
    public static void aClownfishBumpsWhoeverComesTooClose(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        anemone(helper, ANEMONE);
        ClownfishEntity clownfish = tank.put(CoralReef.CLOWNFISH.get(), 12.5, 2.0, 13.5);
        clownfish.setHome(helper.absolutePos(ANEMONE));
        Diver diver = Diver.in(helper, 12.5, 1.0, 15.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(clownfish.scoldings() > 0, "it comes straight at you: " + doing(helper, clownfish)))
                .thenExecute(() -> {
                    helper.assertTrue(diver.hurts() == 0, "which doesn't hurt");
                    diver.leave();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BY_NIGHT, timeoutTicks = 1200, skyAccess = true)
    public static void aClownfishSleepsInItsAnemone(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        anemone(helper, ANEMONE);
        ClownfishEntity clownfish = tank.put(CoralReef.CLOWNFISH.get(), 15.5, 2.0, 12.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(clownfish.isNestled(), "down among the tentacles: " + doing(helper, clownfish)))
                .thenExecute(() -> {
                    helper.assertTrue(clownfish.blockPosition().equals(helper.absolutePos(ANEMONE)) && clownfish.getHealth() == clownfish.getMaxHealth(), "where nothing stings it");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Lionfish

    @GameTest(template = YARD, batch = "coralreef_lionfish_hunt", timeoutTicks = 2400, skyAccess = true)
    public static void aLionfishCornersAFishAndSwallowsIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        LionfishEntity lionfish = tank.put(CoralReef.LIONFISH.get(), 11.0, 2.0, 12.0);
        Cod cod = tank.put(EntityType.COD, 13.5, 2.0, 12.0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(lionfish.catches() == 1, "in one gulp: " + doing(helper, lionfish) + ", the cod " + doing(helper, cod)))
                .thenExecute(() -> {
                    helper.assertTrue(cod.isRemoved() && !lionfish.isHungry(), "and it's full");
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "coralreef_lionfish_sting", timeoutTicks = 400, skyAccess = true)
    public static void aLionfishStingsWhoeverSwimsIntoIt(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        Settings settings = new Settings().hold(Config.LIONFISH_SPINE_CHANCE, 1.0);
        LionfishEntity lionfish = tank.still(CoralReef.LIONFISH.get(), 12.5, 1.5, 12.5);
        Diver careful = Diver.in(helper, 12.5, 1.0, 12.9);
        careful.setShiftKeyDown(true);
        Diver[] careless = new Diver[1];
        helper.startSequence()
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(lionfish.stings() == 0 && careful.hurts() == 0, "sneak, and it lets you by");
                    careful.leave();
                    careless[0] = Diver.in(helper, 12.5, 1.0, 12.1);
                })
                .thenWaitUntil(() -> helper.assertTrue(lionfish.stings() == 1 && careless[0].hurts() == 1, "blunder into it, and you know it"))
                .thenExecute(() -> {
                    helper.assertTrue(careless[0].hasEffect(MobEffects.POISON), "there's venom in those spines");
                    careless[0].leave();
                    lionfish.hurt(tank.level.damageSources().generic(), 100.0F);
                    helper.assertTrue(lying(helper, CoralReef.LIONFISH_SPINE.get(), 8.0) == 1 && lying(helper, CoralReef.RAW_LIONFISH.get(), 8.0) == 1, "it leaves a spine, and good eating");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Parrotfish

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aParrotfishBringsCoralBackOrWearsItDownToSand(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        BlockPos dead = new BlockPos(12, 1, 12);
        helper.setBlock(dead, Blocks.DEAD_TUBE_CORAL_BLOCK);
        helper.setBlock(dead.east(), Blocks.FIRE_CORAL_BLOCK);
        ParrotfishEntity parrotfish = tank.still(CoralReef.PARROTFISH.get(), 12.5, 2.2, 12.5);
        Settings settings = new Settings().hold(Config.PARROTFISH_RESTORE_CHANCE, 1.0).hold(Config.PARROTFISH_WEAR_CHANCE, 1.0).hold(Config.PARROTFISH_SAND_CHANCE, 1.0);
        parrotfish.bite(tank.level, helper.absolutePos(dead));
        helper.assertBlockPresent(Blocks.TUBE_CORAL_BLOCK, dead);
        parrotfish.bite(tank.level, helper.absolutePos(dead));
        helper.assertBlockPresent(Blocks.TUBE_CORAL_BLOCK, dead); // living coral takes no harm
        BlockPos alone = new BlockPos(16, 1, 12);
        helper.setBlock(alone, Blocks.DEAD_TUBE_CORAL_BLOCK);
        parrotfish.bite(tank.level, helper.absolutePos(alone));
        helper.assertBlockPresent(Blocks.SAND, alone);
        helper.assertTrue(parrotfish.bites() == 3 && !parrotfish.isBright(), "three bites, and still a drab one");
        while (parrotfish.bites() < ParrotfishEntity.BITES_TO_COLOUR) {
            parrotfish.bite(tank.level, helper.absolutePos(dead));
        }
        helper.assertTrue(parrotfish.isBright(), "well fed, it turns all its colours");
        helper.assertFalse(parrotfish.leaveSand(tank.level), "nobody there, no sand");
        Diver diver = Diver.in(helper, 12.5, 1.0, 16.5);
        helper.assertTrue(parrotfish.leaveSand(tank.level) && lying(helper, Items.SAND, 8.0) == 1, "what went in as coral comes out as sand");
        diver.leave();
        settings.back();
        tank.empty();
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BITING, timeoutTicks = 3000, skyAccess = true)
    public static void aParrotfishGoesFromCoralToCoral(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        for (int x = 8; x <= 16; x += 4) {
            helper.setBlock(new BlockPos(x, 1, 12), Blocks.BRAIN_CORAL_BLOCK);
            helper.setBlock(new BlockPos(x, 2, 12), Blocks.BRAIN_CORAL_BLOCK);
        }
        ParrotfishEntity parrotfish = tank.put(CoralReef.PARROTFISH.get(), 12.5, 2.0, 15.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(parrotfish.bites() >= 2, "crunch: " + doing(helper, parrotfish)))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.BRAIN_CORAL_BLOCK, 12, 2, 12);
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = BUBBLE, timeoutTicks = 2400, skyAccess = true)
    public static void aParrotfishSleepsInABubbleThatsSlimeByMorning(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.PARROTFISH_SLIME_CHANCE, 1.0);
        ParrotfishEntity parrotfish = tank.put(CoralReef.PARROTFISH.get(), 12.5, 2.5, 12.5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(parrotfish.getAction() == ParrotfishEntity.Action.SLEEPING, "it settles on the bottom: " + doing(helper, parrotfish)))
                .thenIdle(120)
                .thenExecute(() -> ShoreYard.setTime(tank.level, ShoreYard.NOON))
                .thenWaitUntil(() -> helper.assertTrue(lying(helper, Items.SLIME_BALL, 8.0) == 1, "and leaves a bit of it behind: " + doing(helper, parrotfish)))
                .thenExecute(() -> {
                    helper.assertTrue(parrotfish.getAction() != ParrotfishEntity.Action.SLEEPING, "up and about");
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- Cleaner shrimp

    @GameTest(template = YARD, batch = "coralreef_shrimp_diver", timeoutTicks = 1200, skyAccess = true)
    public static void aCleanerShrimpPutsAStillDiverRight(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 2);
        Settings settings = new Settings().hold(Config.CLEANER_SHRIMP_HEAL, 2.0).hold(Config.CLEANER_SHRIMP_REST_TIME, 1200);
        CleanerShrimpEntity shrimp = tank.put(CoralReef.CLEANER_SHRIMP.get(), 12.5, 1.0, 12.5);
        Diver diver = Diver.in(helper, 13.8, 1.0, 12.5);
        diver.setHealth(10.0F);
        diver.addEffect(new MobEffectInstance(MobEffects.POISON, 12000));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(shrimp.cleanings() == 1, "it goes over you: " + doing(helper, shrimp)))
                .thenExecute(() -> {
                    helper.assertTrue(diver.getHealth() == 12.0F && !diver.hasEffect(MobEffects.POISON), "you feel better for it: " + diver.getHealth());
                    helper.assertTrue(shrimp.isResting(), "and it's had enough for now");
                    diver.leave();
                    settings.back();
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "coralreef_shrimp_sunfish", timeoutTicks = 2400, skyAccess = true)
    public static void aCleanerShrimpRidsASunfishOfItsLice(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        tank.put(CoralReef.CLEANER_SHRIMP.get(), 12.5, 1.0, 12.5);
        SunfishEntity sunfish = tank.put(KelpCoast.SUNFISH.get(), 16.0, 2.0, 12.5);
        sunfish.setItchy(true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sunfish.cleanings() == 1, "it comes to be cleaned: " + KelpCoastTests.doing(helper, sunfish)))
                .thenExecute(() -> {
                    helper.assertFalse(sunfish.isItchy(), "and doesn't itch any more");
                    tank.empty();
                })
                .thenSucceed();
    }

    // ---- helpers

    private static void anemone(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, CoralReef.anemone(SeaAnemoneBlock.Colour.PINK).defaultBlockState().setValue(SeaAnemoneBlock.WATERLOGGED, true));
    }

    /** Has {@code diver} scoop {@code one} up in a water bucket. Returns what comes out of it again. */
    @SuppressWarnings("unchecked")
    private static <T extends Mob & Bucketable> T bucketed(GameTestHelper helper, Diver diver, T one, Item bucket) {
        diver.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        InteractionResult result = one.interact(diver, InteractionHand.MAIN_HAND);
        ItemStack held = diver.getMainHandItem();
        helper.assertTrue(result.consumesAction() && one.isRemoved() && held.is(bucket), one.getType() + " goes in a bucket: " + held);
        T same = (T) one.getType().create(helper.getLevel());
        same.loadFromBucketTag(held.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
        return same;
    }

    private static String doing(GameTestHelper helper, LivingEntity animal) {
        Vec3 at = helper.relativeVec(animal.position());
        String what = animal instanceof ClownfishEntity fish ? "rank " + fish.getRank() + " home " + fish.getHome() + " nestled " + fish.isNestled()
                : animal instanceof LionfishEntity lionfish ? lionfish.getAction() + " hungry " + lionfish.isHungry()
                : animal instanceof ParrotfishEntity parrotfish ? parrotfish.getAction() + " bites " + parrotfish.bites()
                : animal instanceof CleanerShrimpEntity shrimp ? shrimp.getAction() + " cleaned " + shrimp.cleanings() : animal.isAlive() ? "alive" : "gone";
        return String.format("%s at %.1f %.1f %.1f", what, at.x, at.y, at.z);
    }
}
