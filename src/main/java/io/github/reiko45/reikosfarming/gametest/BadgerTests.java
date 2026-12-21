package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerEntity;
import io.github.reiko45.reikosfarming.badger.BadgerSettBlock;
import io.github.reiko45.reikosfarming.badger.BadgerSettBlockEntity;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for badgers and the Badger Sett: eating the bugs (not the crops) at night, snuffle holes in the grass, digging a sett
 * by day and going down into it, a clan sleeping inside and coming out at night, the spoil heap growing and being sifted,
 * cubs, biting back, breaking a sett, the hedgehog's fear of them, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor. A badger with no home moves into any sett within 32 blocks, so the
 * tests that leave one homeless with its wits about it run in batches of their own: foraging at night, digging by day, and
 * biting back (at night, as by day a homeless badger beds down and digs itself a sett). Each test removes its badgers and
 * setts.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BadgerTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "badgers";
    private static final String NIGHT = "badgers_night";
    private static final String DIGGING = "badgers_digging";
    private static final String BITING = "badgers_biting";
    private static final BlockPos SETT = new BlockPos(12, 1, 12);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;

    private BadgerTests() {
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

    @BeforeBatch(batch = DIGGING)
    public static void byDayToDig(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DIGGING)
    public static void afterDigging(ServerLevel level) {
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

    @BeforeBatch(batch = BITING)
    public static void atNightToBite(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = BITING)
    public static void afterBiting(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- foraging

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900)
    public static void atNightABadgerEatsTheBugsOffCropsButLeavesTheCrops(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos buggy = new BlockPos(12, 1, 7);
        plant(helper, buggy);
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        BadgerEntity badger = helper.spawn(Badgers.ENTITY.get(), new BlockPos(12, 1, 16));
        helper.assertTrue(badger.isOut(), "at midnight a badger is out and about");

        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "the badger should eat the bugs");
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertTrue(badger.meals() >= 1, "it counts the meal");
            helper.assertTrue(badger.mealsLeft() == Badgers.appetite() - badger.meals(), "and has that much less appetite tonight");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aBadgerScrapesSnuffleHolesInTheGrassButOnlyAFewANight(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerEntity badger = badger(helper, new BlockPos(4, 1, 4));
        helper.setBlock(new BlockPos(4, 0, 4), Blocks.STONE);
        badger.setOnGround(true);
        helper.assertFalse(badger.scrape(level), "it can't scrape stone");
        int most = badger.scrapesLeft();
        helper.assertTrue(most > 0, "it may scrape a few holes a night");
        for (int i = 0; i <= most; i++) {
            BlockPos ground = new BlockPos(4 + 2 * i, 0, 8);
            helper.setBlock(ground, Blocks.GRASS_BLOCK);
            badger.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(ground.above())));
            badger.setOnGround(true);
            boolean scraped = badger.scrape(level);
            if (i < most) {
                helper.assertTrue(scraped, "it scrapes the grass");
                helper.assertBlockState(ground, state -> state.is(Blocks.DIRT), () -> "the grass should be scraped back to dirt");
            } else {
                helper.assertFalse(scraped, "but no more than " + most + " a night");
                helper.assertBlockState(ground, state -> state.is(Blocks.GRASS_BLOCK), () -> "so the last grass is left be");
            }
        }
        helper.assertTrue(badger.scrapes() == most, "it counts its holes");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the sett

    @GameTest(template = YARD, batch = DIGGING, timeoutTicks = 600)
    public static void byDayAHomelessBadgerDigsASettAndGoesDownIntoIt(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerEntity badger = helper.spawn(Badgers.ENTITY.get(), new BlockPos(12, 1, 12));
        badger.setCoat(BadgerEntity.Coat.GREY);
        helper.assertFalse(badger.isOut(), "by day a badger is abed");

        helper.succeedWhen(() -> {
            List<BadgerSettBlockEntity> setts = Badgers.settsNear(level, helper.absolutePos(SETT), 6);
            helper.assertFalse(setts.isEmpty(), "the badger should dig a sett where it stood");
            BadgerSettBlockEntity sett = setts.getFirst();
            helper.assertTrue(sett.isMember(badger.getUUID()), "it's of the sett's clan");
            helper.assertTrue(sett.isInside(badger.getUUID()), "and goes down into it to sleep");
            helper.assertTrue(badger.isRemoved(), "so it's out of the world");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aClanSleepsInTheSettByDayAndComesOutAtNight(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerSettBlockEntity sett = sett(helper);
        BadgerEntity first = member(helper, sett, new BlockPos(10, 1, 10));
        BadgerEntity second = member(helper, sett, new BlockPos(14, 1, 10));
        helper.assertTrue(sett.clanSize() == 2, "both badgers are of the clan");
        helper.assertTrue(sett.admit(first) && sett.admit(second), "both go in");
        helper.assertTrue(sett.insideCount() == 2 && sett.isOccupied(), "both asleep inside");
        helper.assertFalse(sett.admit(first), "one inside can't go in twice");
        helper.assertTrue(helper.getBlockState(SETT).getValue(BadgerSettBlock.SPOIL) == 0, "no spoil yet");

        sett.tick(level, false);
        int inside = sett.insideCount();
        helper.assertTrue(inside == 2 || inside == 3, "by day they stay in (and a cub may be born), not " + inside);
        sett.tick(level, true);
        helper.assertTrue(sett.insideCount() == 0, "at night they come out");
        List<BadgerEntity> out = badgersAround(helper);
        helper.assertTrue(out.size() == inside, inside + " badgers out of the hole, not " + out.size());
        for (BadgerEntity badger : out) {
            helper.assertTrue(sett.isMember(badger), "still of the clan");
            helper.assertTrue(helper.absolutePos(SETT).equals(badger.getHome()), "living at the sett");
            helper.assertTrue(badger.position().distanceTo(Vec3.atBottomCenterOf(helper.absolutePos(SETT))) < 2.5,
                    "coming out of the hole");
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theSpoilHeapGrowsEachNightTheyDigAndSiftsForFinds(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerSettBlockEntity sett = sett(helper);
        BadgerEntity badger = member(helper, sett, new BlockPos(10, 1, 10));
        BadgerEntity stayedIn = member(helper, sett, new BlockPos(14, 1, 10));
        // The first was out last night (the night's count still stands by day); the second wasn't.
        CompoundTag tag = badger.saveWithoutId(new CompoundTag());
        tag.putLong("LastNightOut", Badgers.nightOf(level));
        badger.load(tag);
        helper.assertTrue(badger.wasOutTonight(), "the first badger was out tonight");
        helper.assertFalse(stayedIn.wasOutTonight(), "the second wasn't");
        helper.assertTrue(sett.admit(stayedIn), "the second goes in");
        helper.assertTrue(sett.spoil() == 0, "one that wasn't out digs nothing out");
        helper.assertTrue(sett.admit(badger), "the first goes in");
        helper.assertTrue(sett.spoil() == 1, "coming home from a night out, it digs out some spoil");

        sett.setSpoil(BadgerSettBlockEntity.MAX_SPOIL);
        helper.assertTrue(helper.getBlockState(SETT).getValue(BadgerSettBlock.SPOIL) == 2, "a full heap shows as a big one");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
        BlockPos at = helper.absolutePos(SETT);
        helper.getBlockState(SETT).useItemOn(shovel, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
        helper.assertTrue(sett.spoil() == BadgerSettBlockEntity.MAX_SPOIL - 1, "sifting takes one lot from the heap");
        helper.assertTrue(shovel.getDamageValue() == 1, "and wears the shovel a little");
        int found = 0;
        for (int i = 0; i < 6; i++) {
            found += BadgerSettBlock.sift(level, sett, player).size();
        }
        helper.assertTrue(found > 0, "the spoil turns things up");
        helper.assertTrue(sett.spoil() == 1, "each sift takes a lot");
        BadgerSettBlock.sift(level, sett, player);
        helper.assertTrue(sett.spoil() == 0, "the last lot is sifted");
        helper.assertTrue(BadgerSettBlock.sift(level, sett, player).isEmpty(), "and then there's none to sift");
        helper.assertTrue(helper.getBlockState(SETT).getValue(BadgerSettBlock.SPOIL) == 0, "and no heap shows");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aSettWithTwoBadgersHasACubThatComesOutWithThem(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerSettBlockEntity sett = sett(helper);
        BadgerEntity sow = member(helper, sett, new BlockPos(10, 1, 10));
        sow.setCoat(BadgerEntity.Coat.GINGER);
        BadgerEntity boar = member(helper, sett, new BlockPos(14, 1, 10));
        boar.setCoat(BadgerEntity.Coat.GINGER);
        helper.assertTrue(sett.admit(sow) && sett.admit(boar), "both go in");
        helper.assertTrue(sett.grownInside() == 2, "two grown badgers asleep inside");
        BadgerEntity cub = sett.addCub(level);
        helper.assertTrue(cub != null, "a cub is born");
        helper.assertTrue(sett.insideCount() == 3 && sett.clanSize() == 3, "the cub sleeps in the sett, one of the clan");
        sett.tick(level, true);
        List<BadgerEntity> cubs = badgersAround(helper).stream().filter(BadgerEntity::isBaby).toList();
        helper.assertTrue(cubs.size() == 1, "the cub comes out at night with the others");
        helper.assertTrue(cubs.getFirst().getCoat() == BadgerEntity.Coat.GINGER, "taking after its ginger parents");
        for (int i = sett.clanSize(); i < BadgerSettBlockEntity.MAX_CLAN; i++) {
            member(helper, sett, new BlockPos(4 + i, 1, 4));
        }
        helper.assertFalse(sett.hasRoom(), "a clan of six is full");
        helper.assertTrue(sett.addCub(level) == null, "so no more cubs");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void breakingASettLetsItsBadgersOutHomeless(GameTestHelper helper) {
        ground(helper);
        BadgerSettBlockEntity sett = sett(helper);
        BadgerEntity badger = member(helper, sett, new BlockPos(10, 1, 10));
        helper.assertTrue(sett.admit(badger), "it goes in");
        helper.setBlock(SETT, Blocks.AIR);
        List<BadgerEntity> out = badgersAround(helper);
        helper.assertTrue(out.size() == 1, "the badger comes out");
        helper.assertTrue(out.getFirst().getHome() == null, "with no home now");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BITING, timeoutTicks = 200)
    public static void aGrownBadgerBitesBackAndACubDoesNot(GameTestHelper helper) {
        ground(helper);
        BadgerEntity badger = helper.spawn(Badgers.ENTITY.get(), new BlockPos(10, 1, 10));
        BadgerEntity cub = helper.spawn(Badgers.ENTITY.get(), new BlockPos(14, 1, 10));
        cub.setBaby(true);
        // A husk, as it doesn't burn by day; not invulnerable, as nothing turns on what can't be hurt.
        Zombie zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(12, 1, 14));
        // Hurt a few ticks in: a blow on a mob's very first tick has the same time stamp a hurt-by goal starts with.
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    badger.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
                    cub.hurt(helper.getLevel().damageSources().mobAttack(zombie), 1.0F);
                    helper.assertFalse(badger.isAsleep(), "a blow wakes it");
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(badger.getTarget() == zombie, "the grown badger turns on whoever hurt it");
                    helper.assertTrue(cub.getTarget() == null, "a cub runs instead");
                })
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aBadgerFrightensAHedgehogAndGrowlsAtAHand(GameTestHelper helper) {
        ground(helper);
        BadgerEntity badger = badger(helper, new BlockPos(12, 1, 12));
        helper.assertTrue(badger.getType().is(Hedgehogs.THREATS), "a hedgehog rolls up at a badger");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(badger.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "it growls at a hand held out");
        helper.assertTrue(badger.isFood(new ItemStack(io.github.reiko45.reikosfarming.soil.Soils.EARTHWORM.get())),
                "badgers breed on earthworms");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- saving

    @GameTest(template = YARD, batch = DAY)
    public static void aSettKeepsItsSleepersClanAndSpoilWhenSaved(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BadgerSettBlockEntity sett = sett(helper);
        BadgerEntity badger = member(helper, sett, new BlockPos(10, 1, 10));
        badger.setCoat(BadgerEntity.Coat.DARK);
        member(helper, sett, new BlockPos(14, 1, 10));
        helper.assertTrue(sett.admit(badger), "one goes in");
        sett.setSpoil(5);
        CompoundTag saved = sett.saveWithoutMetadata(level.registryAccess());
        helper.setBlock(SETT, Blocks.AIR);
        cleanUp(helper);
        helper.setBlock(SETT, Badgers.SETT.get().defaultBlockState().setValue(BadgerSettBlock.FACING, Direction.NORTH));
        BadgerSettBlockEntity loaded = helper.getBlockEntity(SETT);
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.clanSize() == 2, "the clan is kept");
        helper.assertTrue(loaded.insideCount() == 1, "and who's asleep inside");
        helper.assertTrue(loaded.spoil() == 5, "and the spoil heap");
        loaded.tick(level, true);
        List<BadgerEntity> out = badgersAround(helper);
        helper.assertTrue(out.size() == 1 && out.getFirst().getCoat() == BadgerEntity.Coat.DARK, "the sleeper comes out as it was");

        BadgerEntity copy = Badgers.ENTITY.get().create(level);
        copy.load(out.getFirst().saveWithoutId(new CompoundTag()));
        helper.assertTrue(helper.absolutePos(SETT).equals(copy.getHome()), "a badger remembers its sett");
        helper.assertTrue(copy.getCoat() == BadgerEntity.Coat.DARK, "and its coat");
        copy.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A dirt floor over the whole yard, so badgers stand at y 1. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static void plant(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
    }

    /** A Badger Sett in the middle of the yard, its hole facing north. */
    private static BadgerSettBlockEntity sett(GameTestHelper helper) {
        helper.setBlock(SETT, Badgers.SETT.get().defaultBlockState().setValue(BadgerSettBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(SETT);
    }

    private static BadgerEntity badger(GameTestHelper helper, BlockPos pos) {
        BadgerEntity badger = helper.spawnWithNoFreeWill(Badgers.ENTITY.get(), pos);
        badger.setCoat(BadgerEntity.Coat.GREY);
        return badger;
    }

    /** A badger that has joined the clan at {@code sett}. */
    private static BadgerEntity member(GameTestHelper helper, BadgerSettBlockEntity sett, BlockPos pos) {
        BadgerEntity badger = badger(helper, pos);
        helper.assertTrue(sett.join(badger), "the badger joins the clan");
        return badger;
    }

    private static List<BadgerEntity> badgersAround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(BadgerEntity.class, helper.getBounds().inflate(1, 4, 1), BadgerEntity::isAlive);
    }

    /** Takes the test's setts away (letting out whoever's inside) and removes its badgers, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BadgerSettBlockEntity sett : Badgers.settsNear(level, helper.absolutePos(SETT), 14)) {
            level.removeBlock(sett.getBlockPos(), false);
        }
        AABB around = helper.getBounds().inflate(4);
        level.getEntitiesOfClass(BadgerEntity.class, around).forEach(BadgerEntity::discard);
        level.getEntitiesOfClass(Zombie.class, around).forEach(Zombie::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around).forEach(net.minecraft.world.entity.Entity::discard);
    }
}
