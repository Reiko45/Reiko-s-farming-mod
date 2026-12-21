package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.songbird.BirdFeederBlock;
import io.github.reiko45.reikosfarming.songbird.BirdFeederBlockEntity;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity.Species;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for songbirds and the Bird Feeder: a feeder standing on a post or hanging, filling with one bird food; each bird coming
 * for its own food; wild birds flying in (cardinals in pairs) until the feeder's full; eating there, with a blue jay chasing
 * the others off; eating the bugs off crops by day; a jay's alarm at a cat; birdsong cheering the farm animals; a hungry bird
 * flying off; and a broken feeder, and a save.
 *
 * <p>They run in a batch of their own, at noon: a lived-in feeder keeps the bugs off the crops round it by day, which mustn't
 * touch other tests' crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SongbirdTests {
    private static final String BATCH = "songbirds";
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    /** A feeder standing on a fence post, and one hung under a plank. */
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);
    private static final BlockPos HUNG = new BlockPos(0, 1, 0);
    private static final BlockPos BIRD = new BlockPos(2, 1, 1);
    private static final BlockPos CROP = new BlockPos(4, 1, 4);
    private static long timeBefore;

    private SongbirdTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- the feeder

    @GameTest(template = "empty", batch = BATCH)
    public static void aFeederStandsOnAPostOrHangsAndHoldsOneFood(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState standing = Songbirds.BIRD_FEEDER.get().defaultBlockState();
        helper.assertFalse(standing.canSurvive(level, helper.absolutePos(FEEDER)), "a feeder won't stand on thin air");
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        helper.assertBlockProperty(FEEDER, BirdFeederBlock.FOOD, 0);
        assertKey(helper, BirdFeederBlock.status(level, feeder), "block.reikosfarming.bird_feeder.empty", "an empty feeder says so");

        ItemStack left = feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 10));
        helper.assertTrue(left.isEmpty() && feeder.food().getCount() == 10, "ten Bird Seed go in");
        helper.assertBlockProperty(FEEDER, BirdFeederBlock.FOOD, BirdFeederBlockEntity.fillLevel(10));
        helper.assertTrue(BirdFeederBlockEntity.fillLevel(10) == 1 && BirdFeederBlockEntity.fillLevel(64) == 3, "the tray heaps up");
        ItemStack stone = new ItemStack(Items.STONE, 3);
        helper.assertTrue(feeder.fill(stone) == stone && feeder.food().getCount() == 10, "stone isn't bird food");
        helper.assertFalse(feeder.accepts(new ItemStack(Sunflowers.SUNFLOWER_SEEDS.get())), "one food at a time");
        ItemStack more = feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 64));
        helper.assertTrue(feeder.food().getCount() == BirdFeederBlockEntity.CAPACITY && more.getCount() == 10,
                "it holds a stack, the rest is left over: " + more.getCount());
        helper.assertBlockProperty(FEEDER, BirdFeederBlock.FOOD, 3);
        assertKey(helper, BirdFeederBlock.status(level, feeder), "block.reikosfarming.bird_feeder.status",
                "with seed in it and cardinals about, it says what's in it and who comes");
        ItemStack out = feeder.empty();
        helper.assertTrue(out.is(Songbirds.BIRD_SEED.get()) && out.getCount() == 64 && feeder.food().isEmpty(), "it empties out");
        helper.assertBlockProperty(FEEDER, BirdFeederBlock.FOOD, 0);
        ItemStack piped = feeder.getItemHandler().insertItem(0, new ItemStack(Peanuts.PEANUT.get(), 5), false);
        helper.assertTrue(piped.isEmpty() && feeder.food().is(Peanuts.PEANUT.get()), "a hopper can fill it");

        // Hung under a plank by its cord; take the plank away and it falls.
        helper.setBlock(HUNG.above(), Blocks.OAK_PLANKS);
        BlockState hanging = standing.setValue(BirdFeederBlock.HANGING, true);
        helper.assertTrue(hanging.canSurvive(level, helper.absolutePos(HUNG)), "it hangs from the plank above");
        helper.setBlock(HUNG, hanging);
        helper.setBlock(HUNG.above(), Blocks.AIR);
        helper.assertFalse(helper.getBlockState(HUNG).is(Songbirds.BIRD_FEEDER.get()), "with nothing to hang from, it falls");
        cleanUp(helper);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void eachSongbirdComesForItsOwnFood(GameTestHelper helper) {
        ItemStack seed = new ItemStack(Songbirds.BIRD_SEED.get());
        ItemStack worm = new ItemStack(Soils.EARTHWORM.get());
        helper.assertTrue(Songbirds.speciesFor(worm, false, true).equals(List.of(Species.ROBIN)), "robins come for earthworms");
        helper.assertTrue(Songbirds.speciesFor(new ItemStack(Items.SWEET_BERRIES), false, true).equals(List.of(Species.ROBIN)),
                "and berries");
        helper.assertTrue(Songbirds.speciesFor(worm, true, true).isEmpty(), "but not where it snows");
        helper.assertTrue(Songbirds.speciesFor(seed, false, true).equals(List.of(Species.CARDINAL, Species.BLUE_JAY)),
                "cardinals and blue jays come for Bird Seed, robins don't");
        helper.assertTrue(Songbirds.speciesFor(seed, false, false).equals(List.of(Species.CARDINAL)), "jays only where there are trees");
        helper.assertTrue(Songbirds.speciesFor(new ItemStack(Peanuts.PEANUT.get()), false, true).equals(List.of(Species.BLUE_JAY)),
                "peanuts are for jays");
        helper.assertTrue(Songbirds.speciesFor(new ItemStack(Items.WHEAT_SEEDS), false, true).equals(List.of(Species.CARDINAL)),
                "wheat seeds for cardinals");
        helper.assertTrue(Songbirds.speciesFor(new ItemStack(Items.STONE), false, true).isEmpty(), "and nobody eats stone");

        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Soils.EARTHWORM.get(), 4));
        SongbirdEntity robin = helper.spawnWithNoFreeWill(Songbirds.ROBIN.get(), BIRD);
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), BIRD);
        helper.assertTrue(feeder.suits(Species.ROBIN) && !feeder.suits(Species.CARDINAL), "a feeder of worms suits robins only");
        helper.assertTrue(robin.eatAt(feeder) && feeder.food().getCount() == 3, "the robin eats a worm");
        helper.assertFalse(cardinal.eatAt(feeder), "the cardinal won't");
        // (Nothing left out for robins: no other test's bird may come to it.)
        feeder.empty();
        cleanUp(helper);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void wildCardinalsFlyInInPairsUntilTheFeederIsFull(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        helper.assertTrue(Songbirds.arrive(level, feeder, level.getRandom()).isEmpty(), "no bird comes to an empty feeder");
        feeder.fill(new ItemStack(Items.WHEAT_SEEDS, 32));
        List<SongbirdEntity> pair = Songbirds.arrive(level, feeder, level.getRandom());
        helper.assertTrue(pair.size() == 2 && pair.stream().allMatch(bird -> bird.species() == Species.CARDINAL),
                "a pair of cardinals comes for the seed, " + pair);
        helper.assertTrue(pair.get(0).isFemale() != pair.get(1).isFemale(), "a cock and a hen");
        for (SongbirdEntity bird : pair) {
            helper.assertTrue(feeder.isHomeOf(bird) && helper.absolutePos(FEEDER).equals(bird.getHome()) && bird.isPersistenceRequired(),
                    "they make it their feeder");
            double distance = Math.sqrt(bird.distanceToSqr(helper.absolutePos(FEEDER).getCenter()));
            helper.assertTrue(distance >= 10.0, "flying in from " + Math.round(distance) + " blocks off");
        }
        for (int i = 0; i < 5 && feeder.hasRoom(); i++) {
            Songbirds.arrive(level, feeder, level.getRandom());
        }
        helper.assertTrue(feeder.visitorCount() == BirdFeederBlockEntity.MAX_VISITORS && feeder.count(Species.CARDINAL) == 6,
                "it draws up to six, " + feeder.visitorCount());
        helper.assertTrue(Songbirds.arrive(level, feeder, level.getRandom()).isEmpty(), "and no more come");
        // They flew in from up to twenty blocks off.
        BlockPos home = helper.absolutePos(FEEDER);
        level.getEntitiesOfClass(SongbirdEntity.class, helper.getBounds().inflate(24), bird -> home.equals(bird.getHome()))
                .forEach(SongbirdEntity::discard);
        cleanUp(helper);
    }

    // ---- eating

    @GameTest(template = "empty", batch = BATCH)
    public static void birdsEatAtTheFeederAndAJayChasesTheOthersOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 8));
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), FEEDER);
        SongbirdEntity jay = helper.spawnWithNoFreeWill(Songbirds.BLUE_JAY.get(), FEEDER);
        SongbirdEntity robin = helper.spawnWithNoFreeWill(Songbirds.ROBIN.get(), FEEDER);
        helper.assertTrue(feeder.takeIn(cardinal) && feeder.takeIn(jay), "a cardinal and a jay come to the feeder");
        helper.assertFalse(feeder.visitedToday(level), "nothing's eaten here yet");
        helper.assertTrue(cardinal.isHungry(), "the cardinal's hungry");
        helper.assertTrue(cardinal.eatAt(feeder) && feeder.food().getCount() == 7 && feeder.meals() == 1, "it eats a seed");
        helper.assertTrue(!cardinal.isHungry() && feeder.visitedToday(level), "then it's had its fill for a while");
        helper.assertFalse(robin.eatAt(feeder), "a robin won't eat seed");
        helper.assertTrue(jay.eatAt(feeder) && cardinal.isScared(), "the jay eats, and chases the cardinal off");
        helper.assertFalse(jay.isScared(), "the jay stays");
        assertKey(helper, BirdFeederBlock.status(level, feeder), "block.reikosfarming.bird_feeder.status", "the feeder says who comes");
        while (!feeder.food().isEmpty()) {
            feeder.feed(jay);
        }
        assertKey(helper, BirdFeederBlock.status(level, feeder), "block.reikosfarming.bird_feeder.empty_birds",
                "emptied, it says its birds go hungry");
        cleanUp(helper);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void songbirdsEatTheBugsOffTheCropsByDay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        BlockPos crop = plantCrop(helper);
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 8));
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), BIRD);
        // (A placed feeder is found nearby a tick later.)
        helper.runAfterDelay(1, () -> {
            double chance = Config.SONGBIRD_PEST_CHANCE.get();
            long time = level.getDayTime();
            try {
                Config.SONGBIRD_PEST_CHANCE.set(0.0);
                atTime(level, NOON);
                helper.assertTrue(CropDiseases.infect(level, crop, Affliction.PESTS), "bugs settle on the wheat");
                helper.assertTrue(cardinal.spotPests() == null || cardinal.spotPests().equals(crop), "a bird with no feeder still looks");
                helper.assertTrue(feeder.takeIn(cardinal), "the cardinal comes to the feeder");
                helper.assertTrue(crop.equals(cardinal.spotPests()), "it spots the buggy wheat near its feeder");
                helper.assertTrue(cardinal.eatPests(crop) && CropDiseases.getAffliction(level, crop) == null, "and picks the bugs off");
                helper.assertTrue(feeder.pestsEaten() == 1, "its feeder counts it");
                helper.assertFalse(cardinal.eatPests(crop), "there are none left");

                Config.SONGBIRD_PEST_CHANCE.set(1.0);
                helper.assertTrue(Songbirds.livedInFeederNear(level, crop), "the wheat is near a lived-in feeder");
                helper.assertFalse(CropDiseases.infect(level, crop, Affliction.PESTS), "by day the birds eat new bugs before they settle");
                helper.assertTrue(CropDiseases.infect(level, crop, Affliction.BLIGHT), "they do nothing about blight");
                CropDiseases.forget(level, crop);
                atTime(level, MIDNIGHT);
                helper.assertFalse(Songbirds.eatBugs(level, crop, level.getRandom()), "at night they roost");
                helper.assertTrue(CropDiseases.infect(level, crop, Affliction.PESTS), "and bugs settle");
            } finally {
                Config.SONGBIRD_PEST_CHANCE.set(chance);
                atTime(level, time);
                CropDiseases.forget(level, crop);
            }
            cleanUp(helper);
        });
    }

    // ---- the jay's alarm

    @GameTest(template = "empty", batch = BATCH)
    public static void aBlueJayScreamsAtACatAndTheOthersScatter(GameTestHelper helper) {
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 8));
        SongbirdEntity jay = helper.spawnWithNoFreeWill(Songbirds.BLUE_JAY.get(), BIRD);
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), FEEDER);
        feeder.takeIn(jay);
        feeder.takeIn(cardinal);
        Cat cat = helper.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(4, 1, 4));
        helper.assertTrue(cat.getType().is(Songbirds.PREDATORS), "a cat is a songbird's enemy");
        helper.assertTrue(jay.spotPredator() == cat, "the jay spots the cat");
        helper.assertTrue(jay.raiseAlarm(cat) >= 1, "it screams, and the birds round it scatter");
        helper.assertTrue(cat.hasEffect(MobEffects.GLOWING), "the cat stands out");
        helper.assertTrue(cardinal.isScared(), "the cardinal keeps off the feeder a while");
        cat.removeAllEffects();
        cat.setTame(true, false);
        cat.setOrderedToSit(true);
        helper.assertTrue(jay.spotPredator() == null, "a pet cat told to sit is let be");
        cleanUp(helper);
    }

    // ---- birdsong

    @GameTest(template = "empty", batch = BATCH)
    public static void birdsongCheersTheFarmAnimalsNearAFeederVisitedToday(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed(); // animal care is turned off in this world's config
            return;
        }
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 8));
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), BIRD);
        feeder.takeIn(cardinal);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, CROP);
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(AnimalCare.isCaredFor(cow), "a cow is cared for");
            helper.assertTrue(Songbirds.moodShift(level, cow) == 0.0F && !hasReason(cow), "no bird has eaten here yet: no song");
            cardinal.eatAt(feeder);
            helper.assertTrue(Songbirds.birdsongNear(level, cow.blockPosition()), "birds ate at the feeder today: they sing round it");
            helper.assertTrue(Songbirds.moodShift(level, cow) == Songbirds.MOOD_BIRDSONG, "the cow's cheered by birdsong");
            helper.assertTrue(hasReason(cow), "and the reason says so");
            feeder.setLastMeal(level.getGameTime() - AnimalCare.DAY);
            helper.assertTrue(Songbirds.moodShift(level, cow) == 0.0F, "a day after the last meal, the song's moved on");
            cleanUp(helper);
        });
    }

    // ---- going hungry

    @GameTest(template = "empty", batch = BATCH)
    public static void aBirdThatFindsNoFoodFliesOff(GameTestHelper helper) {
        SongbirdEntity robin = helper.spawnWithNoFreeWill(Songbirds.ROBIN.get(), BIRD);
        SongbirdEntity named = helper.spawnWithNoFreeWill(Songbirds.ROBIN.get(), BIRD.east());
        named.setCustomName(Component.literal("Rob"));
        robin.setStarved(SongbirdEntity.LEAVE_TIME - 20);
        named.setStarved(SongbirdEntity.LEAVE_TIME - 20);
        helper.succeedWhen(() -> {
            helper.assertTrue(robin.isRemoved(), "a robin with no food about flies off to find some");
            helper.assertFalse(named.isRemoved(), "one with a name stays");
            helper.assertTrue(named.starved() >= SongbirdEntity.LEAVE_TIME, "though it's hungry");
            named.discard();
        });
    }

    // ---- breaking and saving

    @GameTest(template = "empty", batch = BATCH)
    public static void aBrokenFeederDropsItsFoodAndItAllKeepsThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BirdFeederBlockEntity feeder = placeFeeder(helper);
        feeder.fill(new ItemStack(Songbirds.BIRD_SEED.get(), 12));
        SongbirdEntity cardinal = helper.spawnWithNoFreeWill(Songbirds.CARDINAL.get(), BIRD);
        cardinal.setFemale(true);
        feeder.takeIn(cardinal);
        cardinal.eatAt(feeder);
        feeder.recordPests();

        CompoundTag saved = feeder.saveWithFullMetadata(level.registryAccess());
        BirdFeederBlockEntity copy = new BirdFeederBlockEntity(feeder.getBlockPos(), feeder.getBlockState());
        copy.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(copy.food().getCount() == 11 && copy.food().is(Songbirds.BIRD_SEED.get()), "the seed keeps");
        helper.assertTrue(copy.isHomeOf(cardinal) && copy.meals() == 1 && copy.pestsEaten() == 1, "and its birds, meals and bugs eaten");

        CompoundTag bird = new CompoundTag();
        cardinal.saveWithoutId(bird);
        SongbirdEntity loaded = Songbirds.CARDINAL.get().create(level);
        loaded.load(bird);
        helper.assertTrue(helper.absolutePos(FEEDER).equals(loaded.getHome()) && loaded.isFemale() && !loaded.isHungry(),
                "a saved bird keeps its feeder, its sex and its last meal");
        loaded.discard();

        helper.destroyBlock(FEEDER);
        AABB around = new AABB(helper.absolutePos(FEEDER)).inflate(2);
        int seed = level.getEntitiesOfClass(ItemEntity.class, around, item -> item.getItem().is(Songbirds.BIRD_SEED.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(seed == 11, "breaking it spills its seed, " + seed);
        helper.assertTrue(cardinal.homeFeeder() == null, "and its birds have no feeder");
        cleanUp(helper);
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A Bird Feeder standing on a fence post. */
    private static BirdFeederBlockEntity placeFeeder(GameTestHelper helper) {
        helper.setBlock(FEEDER.below(), Blocks.OAK_FENCE);
        helper.setBlock(FEEDER, Songbirds.BIRD_FEEDER.get().defaultBlockState());
        return helper.getBlockEntity(FEEDER);
    }

    private static BlockPos plantCrop(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
        return helper.absolutePos(CROP);
    }

    private static boolean hasReason(Cow cow) {
        return AnimalCare.reasons(cow).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("care.reikosfarming.reason.birdsong"));
    }

    private static void assertKey(GameTestHelper helper, Component note, String key, String message) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ", it says " + note);
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : List.of(FEEDER, HUNG)) {
            BlockPos at = helper.absolutePos(pos);
            if (level.getBlockEntity(at) instanceof BirdFeederBlockEntity feeder) {
                feeder.empty();
                level.removeBlockEntity(at);
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        AABB near = helper.getBounds().inflate(3);
        level.getEntitiesOfClass(SongbirdEntity.class, near).forEach(SongbirdEntity::discard);
        level.getEntitiesOfClass(Cow.class, near).forEach(Cow::discard);
        level.getEntitiesOfClass(Cat.class, near).forEach(Cat::discard);
        level.getEntitiesOfClass(ItemEntity.class, near).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
