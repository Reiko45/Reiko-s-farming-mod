package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity.Kind;
import io.github.reiko45.reikosfarming.hummingbird.Hummingbirds;
import io.github.reiko45.reikosfarming.hummingbird.NectarFeederBlock;
import io.github.reiko45.reikosfarming.hummingbird.NectarFeederBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for hummingbirds and the Nectar Feeder: filling and hanging it; wild ones finding it; sipping there and visiting flowers;
 * pollinating trumpet-shaped blossoms; the males' squabbles; going hungry; and sleeping the night away.
 *
 * <p>They run in batches of their own, by day and by night, so the feeders here pollinate no other test's crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HummingbirdTests {
    private static final String BATCH = "hummingbirds";
    private static final String NIGHT = "hummingbirds_at_night";
    private static final int SMALL_GARDEN = 6;
    private static long timeBefore;
    private static int radiusBefore;

    private HummingbirdTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        radiusBefore = Config.HUMMINGBIRD_RADIUS.get();
        WildBirdYard.atTime(level, WildBirdYard.NOON);
        Config.HUMMINGBIRD_RADIUS.set(SMALL_GARDEN);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        Config.HUMMINGBIRD_RADIUS.set(radiusBefore);
        WildBirdYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void byNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        WildBirdYard.atTime(level, WildBirdYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        WildBirdYard.atTime(level, timeBefore);
    }

    // ---- the feeder

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aFeederHangsOrStandsAndHoldsFourBottles(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        BlockState standing = Hummingbirds.NECTAR_FEEDER.get().defaultBlockState();
        helper.assertFalse(standing.canSurvive(level, yard.at(3, 2, 0)), "it won't stand on thin air");
        yard.set(yard.at(3, 3, 0), Blocks.OAK_PLANKS.defaultBlockState());
        helper.assertTrue(standing.setValue(NectarFeederBlock.HANGING, true).canSurvive(level, yard.at(3, 2, 0)), "it hangs from a beam");

        NectarFeederBlockEntity feeder = feeder(yard);
        BlockPos pos = feeder.getBlockPos();
        yard.assertKey(NectarFeederBlock.status(level, feeder), "block.reikosfarming.nectar_feeder.empty", "an empty one says so");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int bottle = 1; bottle <= NectarFeederBlockEntity.BOTTLES; bottle++) {
            helper.assertTrue(pour(yard, pos, player).is(Items.GLASS_BOTTLE), "you get the bottle back");
            helper.assertTrue(level.getBlockState(pos).getValue(NectarFeederBlock.NECTAR) == bottle, bottle + " bottles show");
        }
        helper.assertTrue(feeder.servings() == feeder.capacity() && feeder.percentFull() == 100, "four bottles fill it");
        ItemStack fifth = pour(yard, pos, player);
        helper.assertTrue(fifth.is(Hummingbirds.NECTAR.get()), "a fifth stays in your hand");
        yard.assertKey(NectarFeederBlock.status(level, feeder), "block.reikosfarming.nectar_feeder.no_flowers", "with no flowers about it says so");
        yard.set(yard.at(2, 0, 2), Blocks.GRASS_BLOCK.defaultBlockState());
        yard.set(yard.at(2, 1, 2), Blocks.POPPY.defaultBlockState());
        yard.assertKey(NectarFeederBlock.status(level, feeder), "block.reikosfarming.nectar_feeder.no_birds", "and with one, that they'll come");
        yard.done();
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void wildHummingbirdsFindTheFeeder(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NectarFeederBlockEntity feeder = feeder(yard);
        feeder.add(NectarFeederBlockEntity.SIPS_PER_BOTTLE);
        for (int i = 0; i < NectarFeederBlockEntity.MAX_VISITORS; i++) {
            HummingbirdEntity bird = Hummingbirds.arrive(level, feeder, level.getRandom());
            helper.assertTrue(bird != null && feeder.isHomeOf(bird) && feeder.getBlockPos().equals(bird.getHome()), "one finds it");
            helper.assertTrue(Hummingbirds.kindsAt(level, feeder.getBlockPos()).contains(bird.kind()), "of a kind that lives here");
            yard.bringIn(bird);
        }
        helper.assertTrue(!feeder.hasRoom() && Hummingbirds.arrive(level, feeder, level.getRandom()) == null, "four are enough");
        helper.assertFalse(Hummingbirds.kindsAt(level, feeder.getBlockPos()).contains(Kind.VIOLET_SABREWING), "sabrewings keep to the jungle");
        yard.assertKey(NectarFeederBlock.status(level, feeder), "block.reikosfarming.nectar_feeder.status", "the feeder says who comes");
        yard.done();
    }

    // ---- feeding

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 600)
    public static void aHungryHummingbirdHoversAtTheFeederAndSips(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NectarFeederBlockEntity feeder = feeder(yard);
        feeder.add(NectarFeederBlockEntity.SIPS_PER_BOTTLE);
        HummingbirdEntity bird = yard.put(Hummingbirds.ENTITY.get(), 5, 2, 3);
        feeder.takeIn(bird);
        helper.assertTrue(bird.isHungry(), "it's hungry");
        helper.succeedWhen(() -> {
            helper.assertTrue(feeder.meals() == 1, "it hasn't had a sip, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(feeder.servings() == NectarFeederBlockEntity.SIPS_PER_BOTTLE - 1 && !bird.isHungry(), "one sip less in it");
            helper.assertTrue(bird.isFlying() && bird.distanceToSqr(feeder.getBlockPos().getCenter()) < 4.0, "it hung in the air beside it");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 1200)
    public static void itVisitsAPumpkinVineAndSetsItsBlossom(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NectarFeederBlockEntity feeder = feeder(yard);
        feeder.add(NectarFeederBlockEntity.SIPS_PER_BOTTLE);
        BlockPos vine = pumpkinVine(yard, 4, 2);
        HummingbirdEntity bird = yard.put(Hummingbirds.ENTITY.get(), 2, 3, 2);
        feeder.takeIn(bird);
        bird.setHungry(false);
        helper.assertTrue(vine.equals(bird.findFlower()), "it finds the vine in flower");
        // The chance is turned up only while it looks in: each visit then sets the blossom.
        helper.succeedWhen(() -> {
            if (feeder.blossoms() == 0 && bird.distanceToSqr(vine.getCenter()) < 1.5 * 1.5) {
                double chance = Config.HUMMINGBIRD_BLOSSOM_CHANCE.get();
                try {
                    Config.HUMMINGBIRD_BLOSSOM_CHANCE.set(1.0);
                    helper.assertTrue(bird.pollinate(vine), "the blossom sets");
                } finally {
                    Config.HUMMINGBIRD_BLOSSOM_CHANCE.set(chance);
                }
            }
            helper.assertTrue(feeder.blossoms() >= 1, "it hasn't been to the vine, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(level.getBlockState(vine).getValue(StemBlock.AGE) >= 1, "the vine grew");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void theyPollinateByDayRoundTheirFeederTrumpetsBestOfAll(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NectarFeederBlockEntity feeder = feeder(yard);
        BlockPos vine = pumpkinVine(yard, 3, 0);
        BlockState flower = level.getBlockState(vine);
        HummingbirdEntity bird = yard.still(Hummingbirds.ENTITY.get(), -5, 2, 0);
        helper.runAfterDelay(1, () -> {
            helper.assertFalse(Hummingbirds.isPollinated(level, vine, 2), "with no bird living here, no one pollinates it");
            feeder.takeIn(bird);
            helper.assertTrue(Hummingbirds.isPollinated(level, vine, 2) && Pollination.isPollinated(level, vine), "with one, it's pollinated");
            helper.assertTrue(Hummingbirds.blossomChance(level, vine, flower) == Config.HUMMINGBIRD_BLOSSOM_CHANCE.get(), "pumpkins best of all");
            helper.assertTrue(Hummingbirds.blossomChance(level, vine, Blocks.WHEAT.defaultBlockState()) == 0.0, "wheat has no trumpets");
            double chance = Config.HUMMINGBIRD_BLOSSOM_CHANCE.get();
            boolean on = Config.HUMMINGBIRD_POLLINATION.get();
            long time = level.getDayTime();
            try {
                Config.HUMMINGBIRD_BLOSSOM_CHANCE.set(0.0);
                helper.assertFalse(bird.pollinate(vine), "it doesn't take every time");
                Config.HUMMINGBIRD_BLOSSOM_CHANCE.set(1.0);
                helper.assertTrue(bird.pollinate(vine) && level.getBlockState(vine).getValue(StemBlock.AGE) == 1 && feeder.blossoms() == 1,
                        "when it does the vine grows, and the feeder counts it");
                Config.HUMMINGBIRD_POLLINATION.set(false);
                helper.assertFalse(bird.pollinate(vine) || Hummingbirds.isPollinated(level, vine, 2), "it can be turned off");
                Config.HUMMINGBIRD_POLLINATION.set(true);
                WildBirdYard.atTime(level, WildBirdYard.MIDNIGHT);
                helper.assertFalse(Hummingbirds.isPollinated(level, vine, 2), "at night they sleep");
            } finally {
                Config.HUMMINGBIRD_BLOSSOM_CHANCE.set(chance);
                Config.HUMMINGBIRD_POLLINATION.set(on);
                WildBirdYard.atTime(level, time);
            }
            yard.done();
        });
    }

    // ---- each other

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aMaleChasesOthersOffHisFeeder(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NectarFeederBlockEntity feeder = feeder(yard);
        HummingbirdEntity male = bird(yard, feeder, 4, Kind.RUFOUS, false);
        HummingbirdEntity hen = bird(yard, feeder, 1, Kind.RUFOUS, true);
        helper.assertTrue(male.rival() == null, "a hen of his own kind he lets be");
        HummingbirdEntity other = bird(yard, feeder, -1, Kind.RUBY_THROATED, false);
        helper.assertTrue(male.rival() == other, "another male at the feeder he won't have");
        helper.assertTrue(hen.rival() == null, "hens don't squabble");
        other.scare(male.position(), HummingbirdEntity.CHASED_OFF_TIME);
        helper.assertTrue(other.isScared() && male.rival() == null, "chased off, it keeps away for a while");
        ItemStack nectar = new ItemStack(Hummingbirds.NECTAR.get());
        helper.assertTrue(nectar.is(Hummingbirds.LURES) && new ItemStack(Items.POPPY).is(Hummingbirds.LURES)
                && !new ItemStack(Items.STICK).is(Hummingbirds.LURES), "they come to look at nectar and flowers held out");
        yard.done();
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aFeederLeftEmptyLosesItsBirds(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NectarFeederBlockEntity feeder = feeder(yard);
        HummingbirdEntity bird = bird(yard, feeder, 2, Kind.ANNAS, true);
        yard.assertKey(NectarFeederBlock.status(level, feeder), "block.reikosfarming.nectar_feeder.empty_birds", "it warns its birds go hungry");
        CompoundTag saved = bird.saveWithoutId(new CompoundTag());
        HummingbirdEntity copy = Hummingbirds.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.kind() == Kind.ANNAS && copy.isFemale() && feeder.getBlockPos().equals(copy.getHome()), "it all keeps through a save");
        bird.setStarved(HummingbirdEntity.LEAVE_TIME - 20);
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.isRemoved() && feeder.visitorCount() == 0, "half a day hungry, it flies off for good");
            yard.done();
        });
    }

    // ---- the night

    @GameTest(template = "dog_yard", batch = NIGHT, skyAccess = true, timeoutTicks = 600)
    public static void atNightItSitsOnATwigInTorpor(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NectarFeederBlockEntity feeder = feeder(yard);
        feeder.add(NectarFeederBlockEntity.SIPS_PER_BOTTLE);
        HummingbirdEntity bird = yard.put(Hummingbirds.ENTITY.get(), 3, 3, 1);
        feeder.takeIn(bird);
        helper.succeedWhen(() -> {
            helper.assertTrue(bird.isResting() && !bird.isFlying(), "it isn't asleep, " + AnimalWatch.whatItIsDoing(helper, bird));
            helper.assertTrue(feeder.meals() == 0, "it doesn't feed at night");
            yard.done();
        });
    }

    // ---- setting up

    /** A feeder on a post in the middle of the yard. */
    private static NectarFeederBlockEntity feeder(WildBirdYard yard) {
        yard.set(yard.at(0, 0, 0), Blocks.OAK_FENCE.defaultBlockState());
        BlockPos pos = yard.at(0, 1, 0);
        yard.set(pos, Hummingbirds.NECTAR_FEEDER.get().defaultBlockState());
        return (NectarFeederBlockEntity) yard.level.getBlockEntity(pos);
    }

    private static HummingbirdEntity bird(WildBirdYard yard, NectarFeederBlockEntity feeder, double x, Kind kind, boolean female) {
        HummingbirdEntity bird = yard.still(Hummingbirds.ENTITY.get(), x, 1.5, 0);
        bird.setKind(kind);
        bird.setFemale(female);
        feeder.takeIn(bird);
        return bird;
    }

    /** A young pumpkin vine on wet farmland. */
    private static BlockPos pumpkinVine(WildBirdYard yard, int x, int z) {
        yard.set(yard.at(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        BlockPos vine = yard.at(x, 1, z);
        yard.set(vine, Blocks.PUMPKIN_STEM.defaultBlockState());
        return vine;
    }

    /** {@code player} pours a bottle of Nectar in. Returns what they hold after. */
    private static ItemStack pour(WildBirdYard yard, BlockPos pos, Player player) {
        ItemStack nectar = new ItemStack(Hummingbirds.NECTAR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, nectar);
        yard.level.getBlockState(pos).useItemOn(nectar, yard.level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return held;
    }
}
