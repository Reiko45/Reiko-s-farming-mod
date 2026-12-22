package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.gone;
import static io.github.reiko45.reikosfarming.gametest.WetlandBirdTests.present;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import io.github.reiko45.reikosfarming.dune.Dunes;
import io.github.reiko45.reikosfarming.dune.SidewinderEntity;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.GuardLivestockGoal;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.wildcat.CaracalEntity;
import io.github.reiko45.reikosfarming.wildcat.FeatherLureItem;
import io.github.reiko45.reikosfarming.wildcat.LynxEntity;
import io.github.reiko45.reikosfarming.wildcat.PallasCatEntity;
import io.github.reiko45.reikosfarming.wildcat.SandCatEntity;
import io.github.reiko45.reikosfarming.wildcat.ServalEntity;
import io.github.reiko45.reikosfarming.wildcat.SmallCatEntity;
import io.github.reiko45.reikosfarming.wildcat.WildCats;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the small wild cats: how one's won over, the Feather Lure, and what each of them is good for. A serval pounces on mice, a caracal
 * swats phantoms out of the air, a lynx keeps the other hunters off, a Pallas's cat plays the stone till you look away, and a sand cat
 * laughs at snakes.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a cat to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmallWildCatTests {
    private static final String AT_ONCE = "small_cats";
    private static final long MIDNIGHT = ShoreYard.MIDNIGHT;
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private SmallWildCatTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    private static Player handing(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** The night's work is done: the yard's cleared, and the time is what it was. */
    private static void end(GameTestHelper helper, long before) {
        ShoreYard.setTime(helper.getLevel(), before);
        ShoreYard.cleanUp(helper);
    }

    // ---- What they share

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void eachCatHasItsOwnCountry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(turnsUpIn(level, WildCats.SERVAL.get(), Biomes.SAVANNA) && turnsUpIn(level, WildCats.CARACAL.get(), Biomes.WOODED_BADLANDS), "servals and caracals where it's dry");
        helper.assertTrue(turnsUpIn(level, WildCats.LYNX.get(), Biomes.SNOWY_TAIGA) && turnsUpIn(level, WildCats.LYNX.get(), Biomes.TAIGA), "lynx in the taiga");
        helper.assertTrue(turnsUpIn(level, WildCats.PALLAS_CAT.get(), Biomes.WINDSWEPT_HILLS) && turnsUpIn(level, WildCats.SAND_CAT.get(), Biomes.DESERT), "Pallas's cats up high and sand cats on the sand");
        helper.assertFalse(turnsUpIn(level, WildCats.LYNX.get(), Biomes.SAVANNA) || turnsUpIn(level, WildCats.SAND_CAT.get(), Biomes.PLAINS), "and nowhere else");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void rawMeatWinsACatOverAndPlayingHelps(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        LynxEntity lynx = helper.spawnWithNoFreeWill(WildCats.LYNX.get(), MIDDLE);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(20, 2, 20));
        Settings settings = new Settings().hold(Config.WILD_CAT_TRUST_CHANCE, 0.0);
        try {
            Player player = handing(helper, new ItemStack(Items.RABBIT, 3));
            lynx.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!lynx.isTrusting() && player.getMainHandItem().getCount() == 2, "it eats out of your hand, and that's all");
            helper.assertTrue(lynx.isPrey(chicken), "a wild one takes chickens");
            for (int i = 0; i < 6; i++) {
                lynx.catchLure();
            }
            helper.assertTrue(Math.abs(lynx.trustChance() - 0.6) < 1.0E-6, "four games count for 0.15 each: " + lynx.trustChance());
            settings.hold(Config.WILD_CAT_TRUST_CHANCE, 1.0);
            lynx.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(lynx.isTrusting() && lynx.blockPosition().equals(lynx.getHome()) && lynx.isPersistenceRequired(), "won over, it lives here now");
            helper.assertFalse(lynx.isPrey(chicken) || lynx.isThreat(player, 16.0), "and leaves the chickens be, and doesn't mind you");

            PallasCatEntity pallas = helper.spawnWithNoFreeWill(WildCats.PALLAS_CAT.get(), new BlockPos(5, 2, 5));
            int left = player.getMainHandItem().getCount();
            pallas.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!pallas.isTrusting() && player.getMainHandItem().getCount() == left, "nobody wins over a Pallas's cat");
        } finally {
            settings.back();
        }

        Player player = handing(helper, ItemStack.EMPTY);
        lynx.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(lynx.isSitting() && !lynx.hunts(), "an empty hand has it sit");
        LynxEntity again = WildCats.LYNX.get().create(helper.getLevel());
        again.load(HighAndDryYard.saved(lynx));
        helper.assertTrue(again.isTrusting() && again.isSitting() && again.plays() == 6 && lynx.getHome().equals(again.getHome()), "it keeps all that");
        lynx.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!lynx.isSitting() && lynx.hunts(), "and get up again");
        LynxEntity mate = helper.spawnWithNoFreeWill(WildCats.LYNX.get(), MIDDLE.east(2));
        helper.assertTrue(lynx.getBreedOffspring(helper.getLevel(), mate) instanceof LynxEntity kitten && kitten.isTrusting(), "its kittens are used to people");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void noMouseMovesInNearACatAndGuardsLeaveYoursAlone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos store = helper.absolutePos(MIDDLE);
        ServalEntity serval = helper.spawnWithNoFreeWill(WildCats.SERVAL.get(), new BlockPos(7, 2, 12));
        helper.assertTrue(WildCats.catWatches(level, store), "at night no mouse moves in near a serval");
        serval.setBaby(true);
        helper.assertFalse(WildCats.catWatches(level, store), "a kitten doesn't count");
        serval.setBaby(false);

        Llama llama = helper.spawnWithNoFreeWill(EntityType.LLAMA, new BlockPos(13, 2, 12));
        helper.assertTrue(GuardLivestockGoal.findIntruder(llama) == serval, "a llama goes for a wild one");
        serval.winOver();
        helper.assertTrue(GuardLivestockGoal.findIntruder(llama) == null, "but not for yours");
        ShoreYard.setTime(level, ShoreYard.NOON);
        helper.assertFalse(WildCats.catWatches(level, store), "and by day they're asleep");
        ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "small_cats_play", timeoutTicks = 1200, skyAccess = true)
    public static void aFeatherLureHasEveryCatComeAndPlay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServalEntity serval = helper.spawn(WildCats.SERVAL.get(), new BlockPos(12, 2, 19));
        Cat house = helper.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(17, 2, 13));
        PallasCatEntity pallas = helper.spawnWithNoFreeWill(WildCats.PALLAS_CAT.get(), new BlockPos(5, 2, 13));
        ServerPlayer player = present(helper, 12.5, 12.5);
        player.setShiftKeyDown(true);
        double far = house.distanceTo(player);
        // Not till they've all got their feet on the ground.
        helper.runAfterDelay(5, () -> {
            int come = FeatherLureItem.twitch(level, player);
            helper.assertTrue(come == 2, "the serval and the house cat want it, and the Pallas's cat doesn't: " + come);
            helper.assertTrue(serval.isPlaying() && !pallas.isPlaying(), "it's after the feathers");
        });
        helper.onEachTick(() -> {
            if (helper.getTick() % 40 == 0 && serval.plays() == 0) {
                FeatherLureItem.twitch(level, player);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(serval.plays() >= 1 && serval.pounces() >= 1, "it creeps up, and springs at them: " + PlainsYard.doing(helper, serval));
            helper.assertTrue(house.distanceTo(player) < far, "the house cat comes as well");
            gone(level, player);
            end(helper, before);
        });
    }

    // ---- What each of them is good for

    @GameTest(template = YARD, batch = "small_cats_serval", timeoutTicks = 1200, skyAccess = true)
    public static void aServalPouncesOnTheMouse(GameTestHelper helper) {
        long before = ShoreYard.setTime(helper.getLevel(), MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServalEntity serval = helper.spawn(WildCats.SERVAL.get(), new BlockPos(7, 2, 12));
        serval.winOver();
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(16, 2, 12));
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(10, 2, 9));
        helper.succeedWhen(() -> {
            helper.assertTrue(serval.kills() == 1 && !mouse.isAlive(), "it has the mouse: " + PlainsYard.doing(helper, serval));
            helper.assertTrue(serval.pounces() >= 1, "with a pounce");
            helper.assertTrue(chicken.isAlive() && !serval.hunts(), "it walks past the chicken, and has a rest");
            end(helper, before);
        });
    }

    @GameTest(template = YARD, batch = "small_cats_caracal", timeoutTicks = 1200, skyAccess = true)
    public static void aCaracalSwatsAPhantomOutOfTheAir(GameTestHelper helper) {
        long before = ShoreYard.setTime(helper.getLevel(), MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        CaracalEntity caracal = helper.spawn(WildCats.CARACAL.get(), new BlockPos(7, 2, 12));
        Phantom high = hovering(helper, new Vec3(12.5, 13.0, 12.5));
        helper.assertTrue(caracal.findFlyer() == null, "eleven blocks up is out of its reach");
        high.discard();
        Phantom phantom = hovering(helper, new Vec3(14.5, 8.0, 12.5));
        helper.assertTrue(caracal.findFlyer() == phantom, "six isn't");
        phantom.setCustomName(net.minecraft.network.chat.Component.literal("Batty"));
        helper.assertTrue(caracal.findFlyer() == null, "somebody's pet phantom it leaves alone");
        phantom.setCustomName(null);
        double[] top = {0.0};
        helper.onEachTick(() -> top[0] = Math.max(top[0], caracal.getY() - helper.absolutePos(MIDDLE).getY()));
        helper.succeedWhen(() -> {
            helper.assertTrue(!phantom.isAlive() && caracal.swats() == 2, "two swats, " + caracal.swats() + ", " + top[0] + " up: " + PlainsYard.doing(helper, caracal));
            helper.assertTrue(top[0] > 3.5 && caracal.getHealth() == caracal.getMaxHealth(), "high off the ground, and down on its feet: " + top[0]);
            end(helper, before);
        });
    }

    /** A phantom that hangs in the air at {@code at}. */
    private static Phantom hovering(GameTestHelper helper, Vec3 at) {
        Phantom phantom = helper.spawnWithNoFreeWill(EntityType.PHANTOM, BlockPos.containing(at));
        phantom.setNoAi(true);
        phantom.setNoGravity(true);
        Vec3 there = helper.absoluteVec(at);
        phantom.moveTo(there.x, there.y, there.z);
        return phantom;
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aLynxKeepsTheOtherHuntersOff(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        LynxEntity lynx = helper.spawnWithNoFreeWill(WildCats.LYNX.get(), MIDDLE);
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(20, 2, 12));
        Mob fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(12, 2, 20));
        ServalEntity yours = helper.spawnWithNoFreeWill(WildCats.SERVAL.get(), new BlockPos(4, 2, 12));
        yours.winOver();
        helper.assertTrue(lynx.isMindingItsPatch() && lynx.seeOffRivals() == 2, "a coyote and a fox think better of it, and your serval stays");
        helper.assertTrue(coyote.isSeenOff() && !yours.isSeenOff(), "for the night");
        helper.assertFalse(lynx.isThreat(coyote, 16.0), "it isn't afraid of them");
        lynx.setAsleep(true);
        helper.assertFalse(lynx.isMindingItsPatch(), "asleep, it keeps nothing off");
        helper.assertTrue(lynx.isOnSnow() && !lynx.canFreeze() && lynx.getType().is(net.minecraft.tags.EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS), "and it's at home in the snow");
        fox.discard();
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "small_cats_pallas_stare", timeoutTicks = 600, skyAccess = true)
    public static void aPallasCatIsAStoneWhileYouLookAtIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PallasCatEntity cat = helper.spawn(WildCats.PALLAS_CAT.get(), new BlockPos(12, 2, 18));
        ServerPlayer player = present(helper, 12.5, 10.5);
        Vec3[] lay = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, cat.position().add(0.0, 0.2, 0.0));
                    helper.assertTrue(cat.isFrozen(), "it goes flat: " + PlainsYard.doing(helper, cat) + (cat.isSeenBy(player) ? " (seen)" : " (not seen)"));
                })
                .thenExecuteAfter(10, () -> lay[0] = cat.position())
                .thenExecuteFor(60, () -> {
                    player.lookAt(EntityAnchorArgument.Anchor.EYES, cat.position().add(0.0, 0.2, 0.0));
                    helper.assertTrue(cat.isFrozen() && cat.position().distanceTo(lay[0]) < 0.1, "it doesn't move a whisker");
                })
                .thenExecute(() -> player.lookAt(EntityAnchorArgument.Anchor.EYES, player.position().add(player.position().subtract(cat.position()))))
                .thenWaitUntil(() -> helper.assertFalse(cat.isFrozen(), "you look away, and it's a cat again"))
                .thenExecute(() -> {
                    player.moveTo(cat.getX() + 2.0, cat.getY(), cat.getZ(), 0.0F, 0.0F);
                    helper.assertTrue(cat.isThreat(player, 16.0), "two blocks off is too near");
                    player.setShiftKeyDown(true);
                    player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
                    helper.assertFalse(cat.isThreat(player, 16.0), "unless you're crouching");
                    gone(level, player);
                    end(helper, before);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "small_cats_pallas_meat", timeoutTicks = 1200, skyAccess = true)
    public static void aPallasCatComesForMeatLeftOutForIt(GameTestHelper helper) {
        long before = ShoreYard.setTime(helper.getLevel(), MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PallasCatEntity cat = helper.spawn(WildCats.PALLAS_CAT.get(), new BlockPos(7, 2, 12));
        Vec3 spot = helper.absoluteVec(new Vec3(14.5, 2.0, 12.5));
        ItemEntity meat = new ItemEntity(helper.getLevel(), spot.x, spot.y, spot.z, new ItemStack(Items.MUTTON, 2), 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(meat);
        int[] tufts = {0};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cat.mealsLeftOut() == 1, "it comes for the meat: " + PlainsYard.doing(helper, cat)))
                .thenExecute(() -> {
                    tufts[0] = PlainsYard.lying(helper, WildCats.PALLAS_FLUFF.get());
                    helper.assertTrue(tufts[0] >= 1 && tufts[0] <= 2, "and leaves some fluff: " + tufts[0]);
                    helper.assertTrue(cat.getHome() != null && !cat.isTrusting() && meat.getItem().getCount() == 1, "it lives here now, and is as wild as ever");
                })
                .thenWaitUntil(() -> helper.assertTrue(cat.mealsLeftOut() == 2, "it has the rest as well: " + PlainsYard.doing(helper, cat)))
                .thenExecute(() -> {
                    helper.assertTrue(PlainsYard.lying(helper, WildCats.PALLAS_FLUFF.get()) == tufts[0], "but has no more fluff to spare today");
                    end(helper, before);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "small_cats_sand_cat", timeoutTicks = 1200, skyAccess = true)
    public static void aSandCatHuntsSnakesAndVenomIsNothingToIt(GameTestHelper helper) {
        long before = ShoreYard.setTime(helper.getLevel(), MIDNIGHT);
        ShoreYard.land(helper, Blocks.SMOOTH_SANDSTONE);
        SandCatEntity cat = helper.spawn(WildCats.SAND_CAT.get(), new BlockPos(7, 2, 12));
        helper.assertFalse(cat.canBeAffected(new MobEffectInstance(MobEffects.POISON, 100)), "what's a snakebite to a sand cat?");
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(20, 2, 20));
        ScorpionEntity scorpion = helper.spawnWithNoFreeWill(Crawlies.SCORPION.get(), new BlockPos(20, 2, 4));
        helper.assertTrue(cat.isPrey(scorpion) && !cat.isPrey(chicken), "wild, it's after scorpions and not chickens");
        scorpion.setTrusting(true);
        helper.assertFalse(cat.isPrey(scorpion), "nor somebody's scorpion");
        SidewinderEntity snake = helper.spawnWithNoFreeWill(Dunes.SIDEWINDER.get(), new BlockPos(15, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(!snake.isAlive() && cat.kills() == 1, "it has the snake: " + PlainsYard.doing(helper, cat));
            helper.assertTrue(chicken.isAlive() && scorpion.isAlive(), "and nothing else");
            end(helper, before);
        });
    }

    /** What a cat kept by the barn is worth: every kind's a mouser, but only some take poultry. */
    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void everyKindIsAMouser(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), MIDDLE);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, MIDDLE.east(3));
        for (var type : List.of(WildCats.SERVAL, WildCats.CARACAL, WildCats.LYNX, WildCats.PALLAS_CAT, WildCats.SAND_CAT)) {
            SmallCatEntity cat = (SmallCatEntity) helper.spawnWithNoFreeWill((EntityType<? extends Mob>) type.get(), new BlockPos(5, 2, 5));
            boolean poacher = !(cat instanceof PallasCatEntity || cat instanceof SandCatEntity);
            helper.assertTrue(cat.isPrey(mouse), cat.getName().getString() + " hunts mice");
            helper.assertTrue(cat.isPrey(chicken) == poacher, cat.getName().getString() + " and poultry");
            cat.setVariant(cat.variantNames().size() - 1);
            SmallCatEntity again = (SmallCatEntity) cat.getType().create(helper.getLevel());
            again.load(HighAndDryYard.saved(cat));
            helper.assertTrue(again.variantName().equals(cat.variantName()), "it keeps its coat");
            cat.discard();
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }
}
