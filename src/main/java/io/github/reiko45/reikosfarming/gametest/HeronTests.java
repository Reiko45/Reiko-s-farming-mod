package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.heron.HeronEntity;
import io.github.reiko45.reikosfarming.heron.Herons;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for herons and the Heron Decoy: a hungry heron wading out and spearing a fish, making do with a minnow when there's none, and
 * taking a mouse; what it may take from a Fish Feeder's pond; one flying in to a stocked pond (and not one with a decoy by it); who
 * puts it up and what a fish from the hand does about that; roosting at night; and kinds and saving.
 *
 * <p>They run on the 25 by 25 dog yard with a 9 by 9 pool one block deep in the middle, so a heron can stand anywhere in it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeronTests {
    private static final String DAY = "herons";
    /** On its own: the heron flies in from outside the yard, and comes to no pond with another heron near it. */
    private static final String VISITS = "heron_visits";
    /** On its own: a decoy keeps herons off the yards next door too. */
    private static final String DECOYS = "heron_decoys";
    private static final String NIGHT = "herons_night";
    private static final int POOL_FROM = 8;
    private static final int POOL_TO = 16;
    private static final BlockPos FEEDER = new BlockPos(12, 1, 10);
    private static long timeBefore;

    private HeronTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = VISITS)
    public static void byDayForAVisit(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = VISITS)
    public static void afterTheVisit(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = DECOYS)
    public static void byDayWithADecoy(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DECOYS)
    public static void afterTheDecoy(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- fishing

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800)
    public static void aHungryHeronWadesOutAndSpearsAFish(GameTestHelper helper) {
        pool(helper);
        HeronEntity heron = heron(helper, new BlockPos(5, 2, 12));
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(13, 1, 12));
        helper.assertTrue(heron.isHungry(), "a new heron is hungry");
        helper.succeedWhen(() -> {
            helper.assertFalse(cod.isAlive(), "the heron spears the cod: " + doing(helper, heron));
            helper.assertTrue(heron.caught() == 1, "one fish caught");
            helper.assertTrue(heron.getCarried().isEmpty() && !heron.isHungry(), "and swallows it whole: " + doing(helper, heron));
            helper.assertTrue(heron.minnows() == 0, "it had no need of a minnow");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1600)
    public static void withNoFishAboutAHeronStandsStillAndMakesDoWithAMinnow(GameTestHelper helper) {
        pool(helper);
        HeronEntity heron = heron(helper, new BlockPos(6, 2, 12));
        boolean[] stalked = {false};
        helper.onEachTick(() -> stalked[0] |= heron.getAction() == HeronEntity.Action.STALKING && heron.isInWater());
        helper.succeedWhen(() -> {
            helper.assertTrue(heron.minnows() == 1, "in the end it takes a minnow: " + doing(helper, heron));
            helper.assertTrue(stalked[0], "after standing like a post in the shallows");
            helper.assertFalse(heron.isHungry(), "and it's fed");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aHeronTakesAMouseOnLand(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.DIRT);
        HeronEntity heron = heron(helper, new BlockPos(8, 2, 12));
        Entity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(13, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertFalse(mouse.isAlive(), "the heron takes the mouse: " + doing(helper, heron));
            helper.assertTrue(heron.caught() == 1 && !heron.isHungry(), "in one gulp");
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- fish ponds and decoys

    @GameTest(template = YARD, batch = DAY)
    public static void aHeronLeavesFourOfAKindInAFishPondAndTheConfigCanStopIt(GameTestHelper helper) {
        pool(helper);
        List<Entity> cod = cod(helper, 5);
        Entity salmon = helper.spawnWithNoFreeWill(EntityType.SALMON, new BlockPos(14, 1, 14));
        Entity squid = helper.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(10, 1, 14));
        helper.startSequence()
                .thenIdle(1) // so the fish know they're in the water
                .thenExecute(() -> {
                    helper.assertTrue(Herons.isPrey(cod.get(0)) && Herons.isPrey(salmon), "wild fish are fair game");
                    helper.assertFalse(Herons.isPrey(squid), "a squid isn't");
                    feeder(helper);
                })
                .thenIdle(1) // Fish Feeders are found as points of interest, which count a tick after they're set down.
                .thenExecute(() -> {
                    helper.assertTrue(Herons.isPrey(cod.get(0)), "with five cod in a fish pond, a heron may take one");
                    helper.assertFalse(Herons.isPrey(salmon), "but not the only salmon");
                    cod.get(1).setCustomName(Component.literal("Finn"));
                    helper.assertFalse(Herons.isPrey(cod.get(1)), "never a fish with a name");
                    boolean raidBefore = Config.HERON_RAID_FISH_PONDS.get();
                    try {
                        Config.HERON_RAID_FISH_PONDS.set(false);
                        helper.assertFalse(Herons.isPrey(cod.get(0)), "nor any, if herons may not raid fish ponds");
                    } finally {
                        Config.HERON_RAID_FISH_PONDS.set(raidBefore);
                    }
                    cod.get(4).discard();
                    helper.assertFalse(Herons.isPrey(cod.get(0)), "with four left, a heron leaves them be");
                    helper.setBlock(FEEDER, Blocks.WATER);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = VISITS, timeoutTicks = 1200, skyAccess = true)
    public static void aHeronFliesInToAStockedFishPondAndTakesAFish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        cod(helper, 5);
        feeder(helper);
        BlockPos feeder = helper.absolutePos(FEEDER);
        HeronEntity[] visitor = {null};
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    visitor[0] = Herons.visit(level, feeder, RandomSource.create(7L));
                    helper.assertTrue(visitor[0] != null, "a heron comes");
                    helper.assertTrue(visitor[0].isFlying() && visitor[0].isVisiting(), "flying in for a visit");
                    helper.assertTrue(level.getBlockState(BlockPos.containing(visitor[0].getLanding())).is(Blocks.WATER),
                            "to come down in the shallows");
                    helper.assertTrue(Herons.visit(level, feeder, RandomSource.create(8L)) == null, "only one at a time");
                })
                .thenWaitUntil(() -> helper.assertFalse(visitor[0].isFlying(), "it comes down: " + doing(helper, visitor[0])))
                .thenExecute(() -> helper.assertTrue(helper.getBounds().inflate(1.0).intersects(visitor[0].getBoundingBox()),
                        "at the pond: " + doing(helper, visitor[0])))
                .thenWaitUntil(() -> helper.assertTrue(visitor[0].caught() == 1 && !visitor[0].isHungry(),
                        "and spears a cod: " + doing(helper, visitor[0])))
                .thenExecute(() -> {
                    helper.assertTrue(helper.getEntities(EntityType.COD).size() == 4, "four cod are left");
                    helper.setBlock(FEEDER, Blocks.WATER);
                    visitor[0].discard();
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DECOYS, timeoutTicks = 300, skyAccess = true)
    public static void aHeronDecoyKeepsHeronsOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        cod(helper, 6);
        feeder(helper);
        BlockPos shallows = helper.absolutePos(new BlockPos(12, 1, 12));
        BlockPos decoy = new BlockPos(7, 2, 7);
        HeronEntity[] heron = {null};
        helper.assertTrue(HeronEntity.isFishingSpot(level, shallows), "a heron could fish in the shallows");
        helper.assertTrue(HeronEntity.isFishingSpot(level, helper.absolutePos(new BlockPos(7, 2, 12))), "or on the bank by them");
        helper.assertFalse(HeronEntity.isFishingSpot(level, helper.absolutePos(new BlockPos(4, 2, 12))), "but not away from the water");
        helper.setBlock(decoy, Herons.DECOY.get());
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(helper.absolutePos(decoy).equals(Herons.decoyNear(level, shallows)), "the decoy's in reach of the pond");
                    helper.assertFalse(HeronEntity.isFishingSpot(level, shallows), "so no heron fishes there");
                    helper.assertTrue(Herons.visit(level, helper.absolutePos(FEEDER), RandomSource.create(7L)) == null, "and none flies in");
                    heron[0] = heron(helper, new BlockPos(10, 2, 5));
                    heron[0].fed(); // so it isn't off to fish out of the decoy's reach by itself
                })
                .thenWaitUntil(() -> helper.assertTrue(heron[0].flushes() == 1 && heron[0].isFlying(), "one that's by it flies off: " + doing(helper, heron[0])))
                .thenExecute(() -> {
                    BlockPos landing = BlockPos.containing(heron[0].getLanding());
                    helper.assertFalse(Herons.isDecoyNear(level, landing), "to somewhere out of its reach: " + landing);
                    heron[0].discard();
                    helper.setBlock(decoy, Blocks.AIR);
                    helper.setBlock(FEEDER, Blocks.WATER);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- being wary

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void aHeronIsWaryOfPeopleAndWolvesUntilItsHandFed(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.DIRT);
        HeronEntity heron = helper.spawnWithNoFreeWill(Herons.ENTITY.get(), new BlockPos(12, 2, 12));
        heron.fed();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(16.5, 2.0, 12.5)));
        helper.assertTrue(heron.isWaryOf(player), "it's wary of someone four blocks off");
        player.moveTo(helper.absoluteVec(new Vec3(22.5, 2.0, 12.5)));
        helper.assertFalse(heron.isWaryOf(player), "but not of someone ten blocks off");
        player.moveTo(helper.absoluteVec(new Vec3(16.5, 2.0, 12.5)));
        player.setShiftKeyDown(true);
        helper.assertFalse(heron.isWaryOf(player), "nor of someone creeping up");
        player.setShiftKeyDown(false);
        ItemStack cod = new ItemStack(Items.COD, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, cod);
        helper.assertFalse(heron.isWaryOf(player), "nor of someone holding out a fish");

        helper.assertTrue(heron.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "it takes the fish");
        helper.assertTrue(cod.getCount() == 1 && !heron.isHungry(), "and eats it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        heron.resetLove();
        helper.assertTrue(heron.isTrusting() && !heron.isWaryOf(player), "and from then on it trusts people");

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(heron.flushes() == 0, "nothing has put it up yet");
                    helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(15, 2, 12));
                })
                .thenWaitUntil(() -> helper.assertTrue(heron.flushes() == 1 && heron.isFlying(), "a wolf puts it up all the same"))
                .thenExecute(() -> {
                    heron.discard();
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- night

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600)
    public static void atNightAHeronRoostsOnOneLegByTheWater(GameTestHelper helper) {
        pool(helper);
        HeronEntity heron = heron(helper, new BlockPos(5, 2, 12));
        helper.assertFalse(heron.isOut(), "herons are about by day, not at night");
        helper.succeedWhen(() -> {
            helper.assertTrue(heron.getAction() == HeronEntity.Action.ROOSTING, "the heron roosts: " + doing(helper, heron));
            helper.assertTrue(HeronEntity.isFishingSpot(helper.getLevel(), heron.blockPosition()), "by the water: " + doing(helper, heron));
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- kinds and saving

    @GameTest(template = YARD, batch = DAY)
    public static void egretsLikeItWarmAndAHeronKeepsItsKindAndTrustWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Biome swamp = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.MANGROVE_SWAMP);
        Biome river = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.RIVER);
        helper.assertTrue(egrets(swamp.getBaseTemperature() >= 0.9F ? swamp : level.registryAccess().registryOrThrow(Registries.BIOME)
                .getOrThrow(Biomes.JUNGLE)) > 180, "most herons in the warm are egrets");
        int inRivers = egrets(river);
        helper.assertTrue(inRivers > 0 && inRivers < 120, "few along cool rivers: " + inRivers);

        ShoreYard.land(helper, Blocks.DIRT);
        HeronEntity heron = helper.spawnWithNoFreeWill(Herons.ENTITY.get(), new BlockPos(12, 2, 12));
        heron.setKind(HeronEntity.Kind.GREAT_EGRET);
        heron.setTrusting(true);
        heron.fed();
        heron.carry(new ItemStack(Items.SALMON));
        CompoundTag saved = new CompoundTag();
        heron.saveWithoutId(saved);
        HeronEntity copy = Herons.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getKind() == HeronEntity.Kind.GREAT_EGRET, "its kind keeps");
        helper.assertTrue(copy.isTrusting() && !copy.isHungry(), "and its trust, and its supper");
        helper.assertTrue(copy.getCarried().is(Items.SALMON), "and the fish in its bill");
        copy.discard();

        HeronEntity chick = (HeronEntity) heron.getBreedOffspring(level, heron);
        helper.assertTrue(chick != null && chick.getKind() == HeronEntity.Kind.GREAT_EGRET, "a chick takes after its parents");
        chick.setBaby(true);
        helper.assertFalse(chick.flyTo(chick.position().add(5.0, 0.0, 0.0), 4.0), "and can't fly yet");
        chick.discard();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static int egrets(Biome biome) {
        RandomSource random = RandomSource.create(3L);
        int egrets = 0;
        for (int i = 0; i < 400; i++) {
            if (HeronEntity.Kind.wild(biome, random) == HeronEntity.Kind.GREAT_EGRET) {
                egrets++;
            }
        }
        return egrets;
    }

    private static void pool(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.DIRT, POOL_FROM, POOL_TO, 1);
    }

    /** A Fish Feeder in the pool, with all of it in reach. */
    private static void feeder(GameTestHelper helper) {
        helper.setBlock(FEEDER, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
    }

    /** {@code count} cod in a row in the pool, holding still. */
    private static List<Entity> cod(GameTestHelper helper, int count) {
        List<Entity> cod = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cod.add(helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(9 + i, 1, 12)));
        }
        return cod;
    }

    private static HeronEntity heron(GameTestHelper helper, BlockPos pos) {
        HeronEntity heron = helper.spawn(Herons.ENTITY.get(), pos);
        heron.setKind(HeronEntity.Kind.GREAT_BLUE);
        return heron;
    }

    private static String doing(GameTestHelper helper, HeronEntity heron) {
        return heron.getAction() + (heron.isFlying() ? ", flying to " + heron.getLanding() : "") + (heron.isHungry() ? ", hungry" : "")
                + ", put up " + heron.flushes() + " times, " + AnimalWatch.whatItIsDoing(helper, heron);
    }
}
