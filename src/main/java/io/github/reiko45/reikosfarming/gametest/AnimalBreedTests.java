package io.github.reiko45.reikosfarming.gametest;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.market.MarketPrices;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for animal breeds: where breeds come from (spawning, old animals, babies, coloured eggs), that they're saved, and
 * what each breed is good at. Every test removes its animals and drops before it ends, so neighbours aren't crowded.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnimalBreedTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);
    private static final BlockPos BOX = new BlockPos(2, 1, 1);
    private static final float NEAR = 0.01F;

    private AnimalBreedTests() {
    }

    // --- Where breeds come from

    @GameTest(template = "empty")
    public static void breedsBelongToTheirKind(GameTestHelper helper) {
        for (AnimalBreed.Kind kind : AnimalBreed.Kind.values()) {
            helper.assertTrue(kind.breeds().size() >= 3, kind + " should have at least three breeds");
            for (int i = 0; i < 40; i++) {
                AnimalBreed rolled = Breeds.roll(kind, helper.getLevel().getRandom());
                helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == kind, "a " + kind + " can't be a " + rolled);
            }
        }
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        helper.assertFalse(Breeds.setBreed(cow, AnimalBreed.MERINO), "a cow can't be a Merino");
        helper.assertTrue(Breeds.breed(cow) == AnimalBreed.COMMON, "the cow should be left of no breed");
        helper.assertTrue(Breeds.breed(helper.spawn(EntityType.MOOSHROOM, ANIMAL)) == AnimalBreed.COMMON, "mooshrooms have no breeds");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void newAnimalsAreOfNoBreedButSpawnedAndOldOnesMayBe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow fresh = helper.spawn(EntityType.COW, ANIMAL);
        helper.assertTrue(fresh.hasData(Breeds.BREED) && Breeds.breed(fresh) == AnimalBreed.COMMON,
                "a cow added to the world by the mod (or a test) should be set to no breed");

        // One from a spawn egg goes through finalizeSpawn, and gets a breed of its kind (or none).
        Sheep hatched = EntityType.SHEEP.create(level);
        hatched.moveTo(helper.absoluteVec(ANIMAL.getCenter()));
        EventHooks.finalizeMobSpawn(hatched, level, level.getCurrentDifficultyAt(hatched.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        helper.assertTrue(hatched.hasData(Breeds.BREED), "a spawned sheep should have its breed set");
        AnimalBreed rolled = Breeds.breed(hatched);
        helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == AnimalBreed.Kind.SHEEP, "a sheep can't be a " + rolled);
        hatched.discard();

        // A chicken from an old save, loaded with no breed yet, gets one the same way.
        Chicken old = EntityType.CHICKEN.create(level);
        Breeds.onEntityJoinLevel(new EntityJoinLevelEvent(old, level, true));
        helper.assertTrue(old.hasData(Breeds.BREED), "an old chicken should get its breed when it's loaded");
        rolled = Breeds.breed(old);
        helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == AnimalBreed.Kind.CHICKEN, "a chicken can't be a " + rolled);
        // ...but one that already has one keeps it.
        Breeds.setBreed(old, AnimalBreed.MARANS);
        Breeds.onEntityJoinLevel(new EntityJoinLevelEvent(old, level, true));
        helper.assertTrue(Breeds.breed(old) == AnimalBreed.MARANS, "a Marans should stay a Marans");
        old.discard();
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void babiesTakeAfterTheirParents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Cow mother = helper.spawn(EntityType.COW, ANIMAL);
        Cow father = helper.spawn(EntityType.COW, ANIMAL.east());
        Breeds.setBreed(mother, AnimalBreed.JERSEY);
        Breeds.setBreed(father, AnimalBreed.JERSEY);
        mother.spawnChildFromBreeding(level, father);
        List<Cow> calves = level.getEntitiesOfClass(Cow.class, helper.getBounds(), Cow::isBaby);
        helper.assertTrue(calves.size() == 1, "one calf should be born, found " + calves.size());
        helper.assertTrue(Breeds.breed(calves.getFirst()) == AnimalBreed.JERSEY, "two Jerseys should have a Jersey calf");

        for (int i = 0; i < 20; i++) {
            AnimalBreed mixed = Breeds.inherit(AnimalBreed.HOLSTEIN, AnimalBreed.ANGUS, level.getRandom());
            helper.assertTrue(mixed == AnimalBreed.HOLSTEIN || mixed == AnimalBreed.ANGUS, "a mixed calf takes after a parent, not " + mixed);
            helper.assertTrue(Breeds.inherit(AnimalBreed.COMMON, AnimalBreed.COMMON, level.getRandom()) == AnimalBreed.COMMON,
                    "two cows of no breed have a calf of no breed");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aBreedIsSavedWithTheAnimal(GameTestHelper helper) {
        Sheep sheep = helper.spawn(EntityType.SHEEP, ANIMAL);
        Breeds.setBreed(sheep, AnimalBreed.JACOB);
        CompoundTag saved = new CompoundTag();
        helper.assertTrue(sheep.save(saved), "the sheep should save");
        sheep.discard();
        Entity loaded = EntityType.loadEntityRecursive(saved, helper.getLevel(), entity -> entity);
        helper.assertTrue(loaded instanceof Sheep && Breeds.breed(loaded) == AnimalBreed.JACOB, "the sheep should load as a Jacob");
        helper.assertTrue(AnimalBreed.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("dodo"))
                .getOrThrow() == AnimalBreed.COMMON, "a breed the mod doesn't know loads as no breed");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void colouredEggsHatchIntoTheirBreed(GameTestHelper helper) {
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR);
        ItemStack blue = new ItemStack(Breeds.BLUE_EGG.get());
        helper.assertTrue(blue.is(Tags.Items.EGGS) && new ItemStack(Breeds.BROWN_EGG.get()).is(Tags.Items.EGGS),
                "coloured eggs should be eggs to recipes");
        helper.assertTrue(ChickenCoop.hatchesInto(blue) == EntityType.CHICKEN, "a Blue Egg should hatch into a chicken");
        helper.assertTrue(incubator.add(blue), "a Blue Egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "it should hatch");
        List<Chicken> chicks = helper.getLevel().getEntitiesOfClass(Chicken.class, helper.getBounds());
        helper.assertTrue(chicks.size() == 1 && Breeds.breed(chicks.getFirst()) == AnimalBreed.ARAUCANA,
                "a Blue Egg should hatch into an Araucana chick");

        helper.assertTrue(incubator.add(new ItemStack(Items.EGG)), "a white egg should go in");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "it should hatch");
        chicks = helper.getLevel().getEntitiesOfClass(Chicken.class, helper.getBounds(), chick -> Breeds.breed(chick) == AnimalBreed.COMMON);
        helper.assertTrue(chicks.size() == 1, "a white egg should hatch into a chick of no breed");
        helper.setBlock(INCUBATOR, Blocks.AIR);
        cleanUp(helper);
    }

    // --- Hens

    @GameTest(template = "empty")
    public static void araucanasAndMaransLayColouredEggs(GameTestHelper helper) {
        NestingBoxBlockEntity box = placeBox(helper);
        Chicken araucana = hen(helper, AnimalBreed.ARAUCANA);
        Chicken marans = hen(helper, AnimalBreed.MARANS);
        Chicken plain = hen(helper, AnimalBreed.COMMON);
        layNow(araucana);
        layNow(marans);
        layNow(plain);
        List<ItemStack> eggs = box.takeAll();
        helper.assertTrue(count(eggs, Breeds.BLUE_EGG.get()) == 1, "the Araucana should lay a Blue Egg: " + eggs);
        helper.assertTrue(count(eggs, Breeds.BROWN_EGG.get()) == 1, "the Marans should lay a Brown Egg: " + eggs);
        helper.assertTrue(count(eggs, Items.EGG) == 1, "a hen of no breed should lay a white egg: " + eggs);
        helper.setBlock(BOX, Blocks.AIR);
        helper.assertTrue(MarketPrices.fairValue(new ItemStack(Breeds.BROWN_EGG.get()), 0)
                        > MarketPrices.fairValue(new ItemStack(Breeds.BLUE_EGG.get()), 0)
                        && MarketPrices.fairValue(new ItemStack(Breeds.BLUE_EGG.get()), 0) > MarketPrices.fairValue(new ItemStack(Items.EGG), 0),
                "villagers should pay more for Blue Eggs and the most for Brown Eggs");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void leghornsLaySooner(GameTestHelper helper) {
        placeBox(helper); // so the eggs don't end up in a neighbouring test's box
        Chicken leghorn = hen(helper, AnimalBreed.LEGHORN);
        Chicken plain = hen(helper, AnimalBreed.COMMON);
        for (int i = 0; i < 10; i++) {
            layNow(leghorn);
            layNow(plain);
            helper.assertTrue(leghorn.eggTime >= 4000 && leghorn.eggTime < 8000, "a Leghorn should lay again in 4000-8000 ticks, not " + leghorn.eggTime);
            helper.assertTrue(plain.eggTime >= 6000, "a hen of no breed should take 6000-12000 ticks, not " + plain.eggTime);
        }
        helper.setBlock(BOX, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void araucanasAreHardyAndOrpingtonsCalm(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed(); // animal care is turned off in this world's config
            return;
        }
        Chicken araucana = hen(helper, AnimalBreed.ARAUCANA);
        helper.assertTrue(Breeds.sickness(araucana) == Breeds.HARDY_SICKNESS, "an Araucana should fall sick a quarter as often");
        araucana.discard();

        Chicken orpington = hen(helper, AnimalBreed.ORPINGTON);
        Chicken plain = hen(helper, AnimalBreed.COMMON);
        for (int i = 0; i < Config.ANIMAL_CROWD_LIMIT.get(); i++) {
            hen(helper, AnimalBreed.COMMON);
        }
        ServerLevel level = helper.getLevel();
        helper.assertTrue(AnimalCare.isCrowded(level, orpington) && AnimalCare.isCrowded(level, plain), "the hens should be crowded");
        float calm = AnimalCare.moodTarget(level, orpington);
        float upset = AnimalCare.moodTarget(level, plain);
        helper.assertTrue(Math.abs(calm - upset - 20.0F) < NEAR, "crowding shouldn't upset an Orpington (" + calm + " vs " + upset + ")");
        cleanUp(helper);
    }

    // --- Cows

    @GameTest(template = "empty")
    public static void jerseysGiveRicherMilk(GameTestHelper helper) {
        Cow jersey = cow(helper, AnimalBreed.JERSEY);
        Cow plain = cow(helper, AnimalBreed.COMMON);
        if (Config.ANIMAL_CARE.get()) {
            for (Cow cow : List.of(jersey, plain)) {
                AnimalCare.setFullness(cow, 90.0F);
                AnimalCare.setMood(cow, 65.0F); // content
            }
        }
        helper.assertTrue(AnimalCare.milkQuality(plain) == null, "a content cow of no breed gives plain milk");
        helper.assertTrue(AnimalCare.milkQuality(jersey) == Quality.SILVER, "a content Jersey should give silver milk");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(jersey, InteractionHand.MAIN_HAND);
        ItemStack milk = player.getMainHandItem();
        helper.assertTrue(milk.is(Items.MILK_BUCKET) && CropQuality.get(milk) == Quality.SILVER, "milking a Jersey by hand should fill silver milk, got " + milk);

        if (Config.ANIMAL_CARE.get()) {
            AnimalCare.setMood(jersey, 95.0F); // very happy
            helper.assertTrue(AnimalCare.milkQuality(jersey) == Quality.GOLD, "a very happy Jersey should give gold milk");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void holsteinsRestHalfAsLong(GameTestHelper helper) {
        Cow holstein = cow(helper, AnimalBreed.HOLSTEIN);
        Cow plain = cow(helper, AnimalBreed.COMMON);
        MilkingParlor.rest(holstein);
        MilkingParlor.rest(plain);
        int rest = Config.COW_MILK_REST_TIME.get();
        helper.assertValueEqual(MilkingParlor.ticksUntilMilk(plain), (long) rest, "a cow of no breed should rest cowMilkRestTime");
        helper.assertValueEqual(MilkingParlor.ticksUntilMilk(holstein), (long) (rest / 2), "a Holstein should rest half as long");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void herefordsGrazeTwiceAsWell(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        helper.setBlock(ANIMAL.below(), Blocks.GRASS_BLOCK);
        Cow hereford = cow(helper, AnimalBreed.HEREFORD);
        AnimalCare.setFullness(hereford, 30.0F);
        float drain = CareState.MAX * AnimalCare.CHECK_INTERVAL / Config.ANIMAL_HUNGER_TIME.get();
        AnimalCare.checkOn(helper.getLevel(), hereford);
        float expected = 30.0F - drain + AnimalCare.GRAZE * Breeds.HEREFORD_GRAZING;
        helper.assertTrue(Math.abs(AnimalCare.state(hereford).fullness() - expected) < NEAR,
                "a Hereford should graze twice as well: expected " + expected + ", got " + AnimalCare.state(hereford).fullness());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void meatBreedsGiveMoreMeat(GameTestHelper helper) {
        helper.assertTrue(drops(helper, cow(helper, AnimalBreed.HEREFORD)).stream().anyMatch(stack -> stack.is(Items.BEEF) && stack.getCount() == 1),
                "a Hereford should give one more beef");
        List<ItemStack> angus = drops(helper, cow(helper, AnimalBreed.ANGUS));
        helper.assertTrue(angus.stream().anyMatch(stack -> stack.is(Items.BEEF) && stack.getCount() >= 1 && stack.getCount() <= 2),
                "an Angus should give one or two more beef");
        List<ItemStack> orpington = drops(helper, hen(helper, AnimalBreed.ORPINGTON));
        helper.assertTrue(orpington.stream().anyMatch(stack -> stack.is(Items.CHICKEN)) && orpington.stream().anyMatch(stack -> stack.is(Items.FEATHER)),
                "an Orpington should give more chicken and a feather");
        Sheep suffolk = sheep(helper, AnimalBreed.SUFFOLK);
        suffolk.setRemainingFireTicks(100);
        helper.assertTrue(drops(helper, suffolk).stream().anyMatch(stack -> stack.is(Items.COOKED_MUTTON)), "a burning Suffolk gives cooked mutton");
        helper.assertTrue(drops(helper, cow(helper, AnimalBreed.HOLSTEIN)).isEmpty(), "a Holstein gives the usual beef");
        Cow calf = cow(helper, AnimalBreed.ANGUS);
        calf.setAge(AgeableMob.BABY_START_AGE);
        helper.assertTrue(drops(helper, calf).isEmpty(), "a calf gives nothing");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void angusCalvesAndSuffolkLambsGrowUpFast(GameTestHelper helper) {
        Cow angus = cow(helper, AnimalBreed.ANGUS);
        Sheep suffolk = sheep(helper, AnimalBreed.SUFFOLK);
        Cow plain = cow(helper, AnimalBreed.COMMON);
        for (Animal baby : List.of(angus, suffolk, plain)) {
            baby.setAge(AgeableMob.BABY_START_AGE);
            // On a tick when the breed's growth spurt comes round.
            baby.tickCount = Breeds.GROWTH_INTERVAL - Math.floorMod(baby.getId(), Breeds.GROWTH_INTERVAL);
            Breeds.onEntityTick(new EntityTickEvent.Post(baby));
        }
        helper.assertValueEqual(angus.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "an Angus calf should grow an extra second");
        helper.assertValueEqual(suffolk.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "a Suffolk lamb should grow an extra second");
        helper.assertValueEqual(plain.getAge(), AgeableMob.BABY_START_AGE, "a calf of no breed grows at the usual pace");
        cleanUp(helper);
    }

    // --- Sheep

    @GameTest(template = "empty")
    public static void merinosGrowMoreWoolAndRegrowItFaster(GameTestHelper helper) {
        Sheep merino = sheep(helper, AnimalBreed.MERINO);
        helper.assertTrue(Breeds.extraWool(merino) == 1, "a Merino should give one more wool");
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < 6; i++) {
            merino.setSheared(false);
            least = Math.min(least, wool(merino.onSheared(null, new ItemStack(Items.SHEARS), helper.getLevel(), merino.blockPosition())));
        }
        helper.assertTrue(least >= 2, "a Merino should always give at least two wool, gave " + least);

        helper.setBlock(ANIMAL.below(), Blocks.STONE);
        merino.moveTo(helper.absoluteVec(ANIMAL.getBottomCenter()));
        helper.assertFalse(Breeds.regrowWool(merino, true), "a Merino on stone has nothing to graze");
        helper.setBlock(ANIMAL.below(), Blocks.GRASS_BLOCK);
        helper.assertFalse(Breeds.regrowWool(merino, false), "only a lucky check grows the wool back");
        helper.assertTrue(Breeds.regrowWool(merino, true) && !merino.isSheared(), "a Merino on grass should grow its wool back");
        Sheep plain = sheep(helper, AnimalBreed.COMMON);
        plain.setSheared(true);
        plain.moveTo(helper.absoluteVec(ANIMAL.getBottomCenter()));
        helper.assertFalse(Breeds.regrowWool(plain, true), "a sheep of no breed grows its wool back the usual way");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void jacobsShearIntoBrownWoolToo(GameTestHelper helper) {
        Sheep jacob = sheep(helper, AnimalBreed.JACOB);
        List<ItemStack> wool = jacob.onSheared(null, new ItemStack(Items.SHEARS), helper.getLevel(), jacob.blockPosition());
        helper.assertTrue(wool.getFirst().is(Items.BROWN_WOOL), "a Jacob's first piece of wool should be brown, got " + wool);
        helper.assertTrue(wool.size() < 2 || wool.get(1).is(Items.WHITE_WOOL), "its second piece should be white, got " + wool);
        Sheep plain = sheep(helper, AnimalBreed.COMMON);
        helper.assertTrue(plain.onSheared(null, new ItemStack(Items.SHEARS), helper.getLevel(), plain.blockPosition()).stream()
                .allMatch(stack -> stack.is(Items.WHITE_WOOL)), "a white sheep of no breed gives white wool");
        cleanUp(helper);
    }

    // --- Telling them apart

    @GameTest(template = "empty")
    public static void statusNamesTheBreedAndWhatItsGoodAt(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        Cow jersey = cow(helper, AnimalBreed.JERSEY);
        Component status = AnimalCare.status(jersey);
        helper.assertTrue(status.getContents() instanceof TranslatableContents line && line.getArgs()[0] instanceof Component name
                && name.getContents() instanceof TranslatableContents key && key.getKey().equals("breed.reikosfarming.jersey"),
                "the status should call it a Jersey Cow: " + status);
        helper.assertTrue(AnimalCare.reasons(jersey).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                && key.getKey().equals("breed.reikosfarming.jersey.strength")), "the status should say what a Jersey is good at");
        jersey.setCustomName(Component.literal("Daisy"));
        helper.assertTrue(Breeds.displayName(jersey).getString().equals("Daisy"), "a named cow goes by its name");
        cleanUp(helper);
    }

    // --- Helpers

    private static Cow cow(GameTestHelper helper, AnimalBreed breed) {
        Cow cow = helper.spawn(EntityType.COW, ANIMAL);
        Breeds.setBreed(cow, breed);
        return cow;
    }

    private static Chicken hen(GameTestHelper helper, AnimalBreed breed) {
        Chicken hen = helper.spawn(EntityType.CHICKEN, ANIMAL);
        Breeds.setBreed(hen, breed);
        return hen;
    }

    private static Sheep sheep(GameTestHelper helper, AnimalBreed breed) {
        Sheep sheep = helper.spawn(EntityType.SHEEP, ANIMAL);
        Breeds.setBreed(sheep, breed);
        return sheep;
    }

    /** Makes {@code hen} lay on this tick. */
    private static void layNow(Chicken hen) {
        hen.eggTime = 1;
        hen.aiStep();
    }

    /** A Nesting Box right by the hens, so they lay in it rather than in a neighbouring test's. */
    private static NestingBoxBlockEntity placeBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        return helper.getBlockEntity(BOX);
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** What the breed adds to what {@code animal} drops when it dies (the breed's share only, not the loot table's). */
    private static List<ItemStack> drops(GameTestHelper helper, Animal animal) {
        List<ItemEntity> drops = new ArrayList<>();
        Breeds.onLivingDrops(new LivingDropsEvent(animal, helper.getLevel().damageSources().generic(), drops, false));
        animal.discard();
        return drops.stream().map(ItemEntity::getItem).toList();
    }

    private static int wool(List<ItemStack> drops) {
        return drops.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
