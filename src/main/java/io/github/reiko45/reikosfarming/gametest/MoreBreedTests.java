package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.breed.Mohair;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.feature.AnimalFeeding;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the pig, goat, horse and duck breeds and what each is good at, Angora mohair among them. (Pig litters, Boer twins
 * and the Swill Trough are in PigFarmTests.) Every test removes its animals and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MoreBreedTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos OTHER = new BlockPos(3, 1, 3);
    private static final BlockPos STATION = new BlockPos(2, 1, 2);
    private static final double NEAR = 0.0001;

    private MoreBreedTests() {
    }

    @GameTest(template = "empty")
    public static void pigsGoatsHorsesAndDucksHaveBreedsOfTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, ANIMAL);
        helper.assertFalse(Breeds.setBreed(pig, AnimalBreed.SAANEN), "a pig can't be a Saanen");
        helper.assertTrue(Breeds.setBreed(pig, AnimalBreed.TAMWORTH), "a pig can be a Tamworth");
        Goat goat = helper.spawnWithNoFreeWill(EntityType.GOAT, ANIMAL);
        helper.assertTrue(Breeds.setBreed(goat, AnimalBreed.NUBIAN), "a goat can be a Nubian");
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, OTHER);
        helper.assertTrue(Breeds.setBreed(horse, AnimalBreed.FJORD), "a horse can be a Fjord");
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, OTHER);
        helper.assertFalse(Breeds.setBreed(donkey, AnimalBreed.CLYDESDALE), "a donkey has no breeds");
        DuckEntity duck = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), ANIMAL);
        helper.assertTrue(Breeds.setBreed(duck, AnimalBreed.PEKIN), "a duck can be a Pekin");

        // One from a spawn egg gets a breed of its kind, or none.
        Horse spawned = EntityType.HORSE.create(level);
        spawned.moveTo(helper.absoluteVec(OTHER.getCenter()));
        EventHooks.finalizeMobSpawn(spawned, level, level.getCurrentDifficultyAt(spawned.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        AnimalBreed rolled = Breeds.breed(spawned);
        helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == AnimalBreed.Kind.HORSE, "a horse can't be a " + rolled);
        spawned.discard();

        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(AnimalCare.reasons(goat).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("breed.reikosfarming.nubian.strength")), "the status should say what a Nubian is good at");
        }
        cleanUp(helper);
    }

    // --- Pigs

    @GameTest(template = "empty")
    public static void pigBreedsGiveMorePorkGrazeAndGrowWell(GameTestHelper helper) {
        List<ItemStack> berkshire = drops(helper, pig(helper, AnimalBreed.BERKSHIRE));
        helper.assertTrue(berkshire.stream().anyMatch(stack -> stack.is(Items.PORKCHOP) && stack.getCount() >= 1 && stack.getCount() <= 2),
                "a Berkshire should give one or two more pork, gave " + berkshire);
        helper.assertTrue(drops(helper, pig(helper, AnimalBreed.LARGE_WHITE)).isEmpty(), "a Large White gives the usual pork");

        Pig tamworth = pig(helper, AnimalBreed.TAMWORTH);
        helper.assertTrue(Breeds.grazing(tamworth) == 2.0F, "a Tamworth should graze twice as well");
        helper.assertTrue(Math.abs(Breeds.sickness(tamworth) - Breeds.HARDY_SICKNESS) < NEAR, "a Tamworth should be hardy");
        Pig oldSpot = pig(helper, AnimalBreed.OLD_SPOT);
        helper.assertTrue(Breeds.isCalm(oldSpot), "an Old Spot should be calm in a crowd");
        Pig plain = pig(helper, AnimalBreed.COMMON);
        for (Animal baby : List.of(oldSpot, plain)) {
            baby.setAge(AgeableMob.BABY_START_AGE);
            baby.tickCount = Breeds.GROWTH_INTERVAL - Math.floorMod(baby.getId(), Breeds.GROWTH_INTERVAL);
            Breeds.onEntityTick(new EntityTickEvent.Post(baby));
        }
        helper.assertValueEqual(oldSpot.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "an Old Spot piglet should grow fast");
        helper.assertValueEqual(plain.getAge(), AgeableMob.BABY_START_AGE, "a piglet of no breed grows at the usual pace");
        cleanUp(helper);
    }

    // --- Goats

    @GameTest(template = "empty")
    public static void saanenAndNubianGoatsAreDairyBreeds(GameTestHelper helper) {
        Goat saanen = goat(helper, AnimalBreed.SAANEN);
        Goat nubian = goat(helper, AnimalBreed.NUBIAN);
        Goat plain = goat(helper, AnimalBreed.COMMON);
        GoatMilking.milk(saanen);
        GoatMilking.milk(plain);
        long refill = Config.GOAT_MILK_REFILL_TIME.get();
        helper.assertValueEqual(GoatMilking.ticksUntilMilk(plain), refill, "a goat of no breed waits goatMilkRefillTime");
        helper.assertValueEqual(GoatMilking.ticksUntilMilk(saanen), refill / 2, "a Saanen's milk comes back twice as fast");

        if (Config.ANIMAL_CARE.get()) {
            for (Goat goat : List.of(nubian, plain)) {
                AnimalCare.setFullness(goat, 90.0F);
                AnimalCare.setMood(goat, 65.0F); // content
            }
        }
        helper.assertTrue(AnimalCare.milkQuality(nubian) == Quality.SILVER, "a content Nubian should give silver milk");
        helper.assertTrue(AnimalCare.milkQuality(plain) == null, "a content goat of no breed gives plain milk");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void angorasGrowMohairToShear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Goat angora = goat(helper, AnimalBreed.ANGORA);
        Goat plain = goat(helper, AnimalBreed.COMMON);
        if (Config.ANIMAL_CARE.get()) {
            AnimalCare.setFullness(angora, 90.0F);
            AnimalCare.setMood(angora, 65.0F); // content: no extra mohair
        }
        ItemStack shears = new ItemStack(Items.SHEARS);
        helper.assertFalse(((IShearable) plain).isShearable(null, shears, level, plain.blockPosition()), "only Angoras are shorn");
        helper.assertTrue(Mohair.canShear(angora), "an Angora in full coat can be shorn");

        // By hand: shears on the goat.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        player.interactOn(angora, InteractionHand.MAIN_HAND);
        int mohair = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), item -> item.getItem().is(Mohair.MOHAIR.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(mohair >= Mohair.MIN_MOHAIR && mohair <= Mohair.MIN_MOHAIR + Mohair.EXTRA_MOHAIR,
                "shearing an Angora should give 1 to 3 Mohair, gave " + mohair);
        helper.assertTrue(Mohair.looksShorn(angora) && !Mohair.canShear(angora), "a shorn Angora can't be shorn again yet");
        helper.assertValueEqual(Mohair.ticksUntilMohair(angora), (long) Config.MOHAIR_REGROW_TIME.get(),
                "its coat should grow back in mohairRegrowTime");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "shearing wears the shears");

        // Grazing (a feed) grows it back at once, and then a Shearing Station shears it.
        helper.assertTrue(Mohair.needsRegrowing(angora), "a shorn Angora wants a feed to grow its coat back");
        helper.assertTrue(AnimalFeeding.graze(angora), "a shorn Angora should graze");
        helper.assertTrue(Mohair.hasMohair(angora), "grazing should grow its mohair back");
        helper.setBlock(STATION, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(STATION);
        station.putShears(new ItemStack(Items.SHEARS));
        helper.assertTrue(station.shearOne(level, helper.getBounds()) == angora, "the Shearing Station should shear the Angora");
        helper.assertTrue(station.wool().stream().anyMatch(stack -> stack.is(Mohair.MOHAIR.get())), "the station's bin should hold Mohair");
        helper.assertTrue(station.shearOne(level, helper.getBounds()) == null, "nothing else there to shear");
        station.takeWool();
        station.takeShears();
        helper.setBlock(STATION, Blocks.AIR);
        cleanUp(helper);
    }

    // --- Horses

    @GameTest(template = "empty")
    public static void horseBreedsAreStrongFastOrSpringy(GameTestHelper helper) {
        Horse clydesdale = helper.spawnWithNoFreeWill(EntityType.HORSE, ANIMAL);
        double health = clydesdale.getAttributeBaseValue(Attributes.MAX_HEALTH);
        Breeds.setBreed(clydesdale, AnimalBreed.CLYDESDALE);
        helper.assertTrue(Math.abs(clydesdale.getMaxHealth() - (health + Breeds.CLYDESDALE_HEALTH)) < NEAR,
                "a Clydesdale should have four hearts more health");
        helper.assertTrue(Breeds.isDraft(clydesdale), "a Clydesdale is a draft horse");

        Horse arabian = helper.spawnWithNoFreeWill(EntityType.HORSE, ANIMAL);
        double speed = arabian.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        Breeds.setBreed(arabian, AnimalBreed.ARABIAN);
        helper.assertTrue(Math.abs(arabian.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * (1 + Breeds.ARABIAN_SPEED)) < NEAR,
                "an Arabian should be 15% faster");

        Horse appaloosa = helper.spawnWithNoFreeWill(EntityType.HORSE, ANIMAL);
        double jump = appaloosa.getAttributeBaseValue(Attributes.JUMP_STRENGTH);
        Breeds.setBreed(appaloosa, AnimalBreed.APPALOOSA);
        helper.assertTrue(Math.abs(appaloosa.getAttributeValue(Attributes.JUMP_STRENGTH) - jump * (1 + Breeds.APPALOOSA_JUMP)) < NEAR,
                "an Appaloosa should jump 15% higher");

        // Back to no breed, and the extra is gone.
        Breeds.setBreed(arabian, AnimalBreed.COMMON);
        helper.assertTrue(Math.abs(arabian.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < NEAR, "a horse of no breed has its own speed");
        Breeds.setBreed(clydesdale, AnimalBreed.COMMON);
        helper.assertTrue(clydesdale.getHealth() <= clydesdale.getMaxHealth(), "its health should fit its own max again");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void fjordsGetHungryHalfAsFast(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        helper.setBlock(ANIMAL.below(), Blocks.STONE);
        helper.setBlock(OTHER.below(), Blocks.STONE);
        Horse fjord = helper.spawnWithNoFreeWill(EntityType.HORSE, ANIMAL);
        Breeds.setBreed(fjord, AnimalBreed.FJORD);
        Horse plain = helper.spawnWithNoFreeWill(EntityType.HORSE, OTHER);
        Breeds.setBreed(plain, AnimalBreed.COMMON);
        for (Horse horse : List.of(fjord, plain)) {
            AnimalCare.setFullness(horse, 50.0F);
            AnimalCare.checkOn(helper.getLevel(), horse);
        }
        float fjordDrain = 50.0F - AnimalCare.state(fjord).fullness();
        float plainDrain = 50.0F - AnimalCare.state(plain).fullness();
        helper.assertTrue(plainDrain > 0 && Math.abs(fjordDrain - plainDrain * Breeds.FJORD_APPETITE) < 0.001F,
                "a Fjord should get hungry half as fast: " + fjordDrain + " against " + plainDrain);
        cleanUp(helper);
    }

    // --- Ducks

    @GameTest(template = "empty")
    public static void duckBreedsLayRunAndFill(GameTestHelper helper) {
        DuckEntity khaki = duck(helper, AnimalBreed.KHAKI_CAMPBELL);
        helper.assertValueEqual(Breeds.layingTime(khaki, 6000), (int) (6000 * Breeds.LEGHORN_LAYING), "a Khaki Campbell should lay half again as often");

        // A duck lays only after a swim, but a Muscovy lays without one.
        DuckEntity muscovy = duck(helper, AnimalBreed.MUSCOVY);
        DuckEntity plain = duck(helper, AnimalBreed.COMMON);
        long longAgo = helper.getLevel().getGameTime() - 100_000L;
        muscovy.setLastSwim(longAgo);
        plain.setLastSwim(longAgo);
        helper.assertValueEqual(plain.layEgg(), 0, "a duck that hasn't had a swim lays nothing");
        helper.assertTrue(muscovy.layEgg() >= 1, "a Muscovy should lay without a swim");

        DuckEntity runner = duck(helper, AnimalBreed.INDIAN_RUNNER);
        double speed = runner.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Math.abs(runner.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed * (1 + Breeds.RUNNER_SPEED)) < NEAR,
                "an Indian Runner should be 30% faster");
        helper.assertValueEqual(Breeds.pestReach(runner), Breeds.RUNNER_PEST_REACH, "an Indian Runner hunts bugs twice as far");
        helper.assertValueEqual(Breeds.pestReach(plain), 1, "a duck of no breed hunts bugs as far as ever");

        List<ItemStack> pekin = drops(helper, duck(helper, AnimalBreed.PEKIN));
        helper.assertTrue(pekin.stream().anyMatch(stack -> stack.is(Ducks.RAW_DUCK.get()) && stack.getCount() == 1),
                "a Pekin should give one more duck, gave " + pekin);
        cleanUp(helper);
    }

    // --- Helpers

    private static Pig pig(GameTestHelper helper, AnimalBreed breed) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, ANIMAL);
        Breeds.setBreed(pig, breed);
        return pig;
    }

    private static Goat goat(GameTestHelper helper, AnimalBreed breed) {
        Goat goat = helper.spawnWithNoFreeWill(EntityType.GOAT, ANIMAL);
        Breeds.setBreed(goat, breed);
        return goat;
    }

    private static DuckEntity duck(GameTestHelper helper, AnimalBreed breed) {
        DuckEntity duck = helper.spawnWithNoFreeWill(Ducks.ENTITY.get(), ANIMAL);
        Breeds.setBreed(duck, breed);
        return duck;
    }

    /** What the breed adds to what {@code animal} drops when it dies (the breed's share only, not the loot table's). */
    private static List<ItemStack> drops(GameTestHelper helper, Animal animal) {
        List<ItemEntity> drops = new ArrayList<>();
        Breeds.onLivingDrops(new LivingDropsEvent(animal, helper.getLevel().damageSources().generic(), drops, false));
        animal.discard();
        return drops.stream().map(ItemEntity::getItem).toList();
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
