package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.MIDNIGHT;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.NOON;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerEntity;
import io.github.reiko45.reikosfarming.badger.BadgerSettBlockEntity;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import io.github.reiko45.reikosfarming.petcat.PetBreeding;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.petdog.DachshundEntity;
import io.github.reiko45.reikosfarming.petdog.DalmatianEntity;
import io.github.reiko45.reikosfarming.petdog.DogSledEntity;
import io.github.reiko45.reikosfarming.petdog.GermanShepherdEntity;
import io.github.reiko45.reikosfarming.petdog.GoldenRetrieverEntity;
import io.github.reiko45.reikosfarming.petdog.HuskyEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import io.github.reiko45.reikosfarming.petdog.PoodleEntity;
import io.github.reiko45.reikosfarming.petdog.PugEntity;
import io.github.reiko45.reikosfarming.petdog.SaintBernardEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.WolfVariant;
import net.minecraft.world.entity.animal.WolfVariants;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the pet breeds of dog, one or two for each: the huskies and their Dog Sled, the Dalmatian's spots, horse and fires, the
 * Golden Retriever's chest, the German Shepherd's yard, the Dachshund's setts and silverfish, the poodle's clip and its dancing, the
 * pug's villagers, and the Saint Bernard's barrel; and the Ball, and where puppies come from (nowhere wild).
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a dog to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PetDogTests {
    private static final String AT_ONCE = "pet_dogs";
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private PetDogTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void everyBreedDoesAsItsToldInCoatsOfItsOwn(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        for (var breed : PetDogs.BREEDS) {
            PetDogEntity dog = helper.spawnWithNoFreeWill(breed.get(), MIDDLE);
            String name = breed.getId().getPath();
            dog.tame(owner);
            dog.setMode(FarmDogEntity.Mode.WORK);
            helper.assertTrue(dog.isWorking() && dog.fieldRadius() > 0, name + " works");
            ShoreYard.assertSays(helper, dog.modeMessage(), "dog.reikosfarming.mode.work." + name, name + " says what it'll do");
            helper.assertTrue(dog.coats().size() >= 2, name + " has coats to choose from");
            for (DogCoat coat : dog.coats()) {
                dog.setCoat(coat);
                CompoundTag saved = dog.saveWithoutId(new CompoundTag());
                PetDogEntity loaded = breed.get().create(helper.getLevel());
                loaded.load(saved);
                helper.assertTrue(loaded.getCoat() == coat && loaded.skin().startsWith(coat.getSerializedName()), name + " keeps its " + coat);
            }
            dog.discard();
        }
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void noPetBreedLivesInTheWild(GameTestHelper helper) {
        Set<EntityType<?>> pets = Stream.concat(PetDogs.BREEDS.stream(), PetCats.BREEDS.stream()).map(Supplier::get).collect(Collectors.toSet());
        helper.assertTrue(pets.size() == 14, "eight dogs and six cats");
        for (Holder.Reference<Biome> biome : helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders().toList()) {
            for (MobCategory category : MobCategory.values()) {
                for (MobSpawnSettings.SpawnerData spawn : biome.value().getMobSettings().getMobs(category).unwrap()) {
                    helper.assertFalse(pets.contains(spawn.type), spawn.type + " shouldn't crowd the animals of " + biome.key().location());
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void puppiesOfTameWolvesArePetBreedsNowAndThen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        Wolf mother = wolf(helper, owner, MIDDLE);
        Wolf father = wolf(helper, owner, MIDDLE.east());
        double chance = Config.PET_BREED_CHANCE.get();
        try {
            Config.PET_BREED_CHANCE.set(1.0);
            mother.spawnChildFromBreeding(level, father);
            List<PetDogEntity> litter = level.getEntitiesOfClass(PetDogEntity.class, helper.getBounds());
            helper.assertTrue(litter.size() == 1, "one puppy, of a pet breed: " + litter);
            PetDogEntity puppy = litter.getFirst();
            helper.assertTrue(puppy.isBaby() && puppy.isTame() && owner.getUUID().equals(puppy.getOwnerUUID()), "a puppy, and its mother's owner's");
            helper.assertTrue(puppy.getMode() == FarmDogEntity.Mode.FOLLOW, "that tags along");
            helper.assertTrue(level.getEntitiesOfClass(Wolf.class, helper.getBounds(), Wolf::isBaby).isEmpty(), "and no wolf cub beside it");
            Config.PET_BREED_CHANCE.set(0.0);
            mother.setAge(0);
            father.setAge(0);
            mother.spawnChildFromBreeding(level, father);
            helper.assertTrue(level.getEntitiesOfClass(Wolf.class, helper.getBounds(), Wolf::isBaby).size() == 1, "turned off, wolves have wolves");
        } finally {
            Config.PET_BREED_CHANCE.set(chance);
        }
        // Which breed goes by the parents' coat, more often than not.
        Holder<WolfVariant> spotted = level.registryAccess().registryOrThrow(Registries.WOLF_VARIANT).getHolderOrThrow(WolfVariants.SPOTTED);
        int dalmatians = 0;
        for (int i = 0; i < 200; i++) {
            dalmatians += PetBreeding.dogOf(spotted, level.getRandom()) == PetDogs.DALMATIAN.get() ? 1 : 0;
        }
        helper.assertTrue(dalmatians > 110 && dalmatians < 200, "spotted wolves mostly have Dalmatians, with a surprise now and then: " + dalmatians + " in 200");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPuppyTakesAfterOneParentAndTheTraderSellsThemToo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        PetDogEntity husky = pet(helper, owner, PetDogs.HUSKY.get(), MIDDLE, false);
        PetDogEntity pug = pet(helper, owner, PetDogs.PUG.get(), MIDDLE.east(), false);
        Set<EntityType<?>> puppies = Stream.generate(() -> husky.getBreedOffspring(level, pug)).limit(60).map(puppy -> puppy.getType()).collect(Collectors.toSet());
        helper.assertTrue(puppies.equals(Set.of(PetDogs.HUSKY.get(), PetDogs.PUG.get())), "a husky and a pug have huskies and pugs: " + puppies);

        WanderingTrader trader = helper.spawnWithNoFreeWill(EntityType.WANDERING_TRADER, new BlockPos(4, 2, 4));
        Set<EntityType<?>> sold = Stream.of(VillagerTrades.WANDERING_TRADER_TRADES.get(2)).flatMap(sale -> Stream.generate(() -> sale.getOffer(trader, level.getRandom())).limit(20))
                .filter(Objects::nonNull).map(offer -> WickerCarrierItem.carriedType(offer.getResult())).filter(Objects::nonNull).collect(Collectors.toSet());
        helper.assertTrue(sold.stream().anyMatch(type -> PetDogs.BREEDS.stream().anyMatch(breed -> breed.get() == type))
                && sold.stream().anyMatch(type -> PetCats.BREEDS.stream().anyMatch(breed -> breed.get() == type)), "a wandering trader may have a puppy or a kitten: " + sold);

        ItemStack carrier = WickerCarrierItem.holding(PetDogs.PUG.get());
        PetDogEntity bought = (PetDogEntity) WickerCarrierItem.release(level, carrier, helper.absoluteVec(new Vec3(6.5, 2.0, 6.5)), 0.0F, owner);
        helper.assertTrue(bought instanceof PugEntity && bought.isBaby() && bought.isOwnedBy(owner) && bought.getMode() == FarmDogEntity.Mode.FOLLOW,
                "one from the trader is a puppy, and yours as soon as it's out of the carrier: " + bought);
        helper.assertFalse(WickerCarrierItem.isFull(carrier), "and the carrier's empty");
        done(helper, owner);
    }

    // ---- The Ball

    @GameTest(template = YARD, batch = "pet_dogs_ball", timeoutTicks = 700, skyAccess = true)
    public static void aDogBringsTheBallBack(GameTestHelper helper) {
        fetches(helper, helper.spawn(PetDogs.GOLDEN_RETRIEVER.get(), new BlockPos(12, 2, 6)));
    }

    @GameTest(template = YARD, batch = "pet_dogs_ball_wolf", timeoutTicks = 700, skyAccess = true)
    public static void aTameWolfBringsTheBallBackToo(GameTestHelper helper) {
        fetches(helper, helper.spawn(EntityType.WOLF, new BlockPos(12, 2, 6)));
    }

    private static void fetches(GameTestHelper helper, TamableAnimal dog) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        dog.tame(owner);
        dog.setOrderedToSit(false);
        dog.setInSittingPose(false);
        if (dog instanceof FarmDogEntity farmDog) {
            farmDog.setMode(FarmDogEntity.Mode.FOLLOW);
        }
        owner.setYRot(0.0F);
        owner.setXRot(-10.0F);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PetDogs.BALL.get()));
        PetDogs.BALL.get().use(level, owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getMainHandItem().isEmpty(), "it's thrown");
        boolean[] carried = {false};
        double[] farthest = {0.0};
        helper.onEachTick(() -> {
            carried[0] |= dog.getMainHandItem().is(PetDogs.BALL.get());
            farthest[0] = Math.max(farthest[0], dog.distanceTo(owner));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(carried[0] && farthest[0] > 5.0, "it should have run and picked the ball up: " + PlainsYard.doing(helper, dog));
            List<ItemEntity> balls = level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(3.0), item -> item.getItem().is(PetDogs.BALL.get()));
            helper.assertTrue(balls.size() == 1 && dog.getMainHandItem().isEmpty(), "and dropped it at your feet: " + PlainsYard.doing(helper, dog));
            WetlandBirdTests.gone(level, owner);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Huskies

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void sixHuskiesGoIntoTheTracesOfADogSled(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        ServerPlayer owner = rider(helper, 9.5, 8.5);
        DogSledEntity sled = sled(helper, 12, 6);
        List<HuskyEntity> huskies = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            huskies.add((HuskyEntity) pet(helper, owner, PetDogs.HUSKY.get(), new BlockPos(9 + 2 * i, 2, 11), false));
        }
        HuskyEntity staying = (HuskyEntity) pet(helper, owner, PetDogs.HUSKY.get(), new BlockPos(16, 2, 7), false);
        staying.setMode(FarmDogEntity.Mode.SIT);
        owner.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.team().size() == 4 && huskies.stream().allMatch(FarmDogEntity::isHitched) && !staying.isHitched(),
                "every husky following you goes into the traces, and not the one told to stay: " + sled.team());
        double four = sled.strength();

        PetDogEntity shepherd = pet(helper, owner, PetDogs.GERMAN_SHEPHERD.get(), new BlockPos(9, 2, 10), false);
        shepherd.setLeashedTo(owner, true);
        owner.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(shepherd.isHitched() && !shepherd.isLeashed() && owner.getInventory().countItem(Items.LEAD) == 1, "one led up to it goes in too");
        helper.assertTrue(sled.strength() > four && sled.strength() < four + 1.0, "and pulls, though not like a husky: " + sled.strength());
        PetDogEntity pug = pet(helper, owner, PetDogs.PUG.get(), new BlockPos(14, 2, 10), false);
        helper.assertFalse(sled.hitch(pug, owner), "a pug isn't built for it");
        staying.setMode(FarmDogEntity.Mode.FOLLOW);
        owner.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.team().size() == DogSledEntity.TEAM && staying.isHitched(), "called, the sixth goes in");
        HuskyEntity seventh = (HuskyEntity) pet(helper, owner, PetDogs.HUSKY.get(), new BlockPos(16, 2, 9), false);
        helper.assertFalse(sled.hitch(seventh, owner), "and that's a full team");
        owner.getInventory().clearContent();
        owner.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getVehicle() == sled && sled.getControllingPassenger() == owner && !sled.shouldRiderSit(), "next, you get on, and stand");
        owner.stopRiding();
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        seventh.discard();
        owner.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.team().size() == 5 && !staying.isHitched() && staying.isLeashed(), "a lead takes the last one out again");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theMoreHuskiesTheFasterTheSled(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        double last = 0.0;
        for (int dogs = 1; dogs <= DogSledEntity.TEAM; dogs++) {
            double speed = DogSledEntity.topSpeed(dogs, true);
            helper.assertTrue(speed > last && DogSledEntity.topSpeed(dogs, false) < speed / 2.0, dogs + " pull faster than one fewer, and drag off the snow");
            last = speed;
        }
        helper.assertTrue(Math.abs(last * 20.0 - Config.DOG_SLED_SPEED.get()) < 1.0E-6 && DogSledEntity.topSpeed(0, true) == 0.0,
                "six go flat out, none go nowhere: " + last * 20.0);

        ServerPlayer owner = WetlandBirdTests.present(helper, 9.5, 3.5);
        DogSledEntity sled = sled(helper, 12, 3);
        for (int i = 0; i < 2; i++) {
            helper.assertTrue(sled.hitch(pet(helper, owner, PetDogs.HUSKY.get(), new BlockPos(11 + 2 * i, 2, 7), false), owner), "in it goes");
        }
        sled.box().setItem(26, new ItemStack(Items.COD, 12));
        for (int i = 0; i < 40; i++) {
            sled.drive(1.0F, 0.0F);
        }
        helper.assertTrue(sled.onSnow() && Math.abs(sled.speed() - DogSledEntity.topSpeed(2, true)) < 1.0E-6, "two huskies get it up to speed: " + sled.speed());
        sled.pickUp(owner);
        ItemStack item = owner.getInventory().items.stream().filter(stack -> stack.is(PetDogs.DOG_SLED_ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
        DogSledEntity again = sled(helper, 12, 14);
        again.loadFromItem(item);
        helper.assertTrue(sled.isRemoved() && again.box().getItem(26).getCount() == 12, "picked up and set down again it has its load");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(HuskyEntity.class, helper.getBounds(), husky -> !husky.isHitched()).size() == 2, "and the dogs are loose");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = "pet_dogs_snow", timeoutTicks = 1200, skyAccess = true)
    public static void aHuskyDigsTheSnowAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        for (int x = 10; x <= 14; x += 2) {
            helper.setBlock(new BlockPos(x, 2, 9), Blocks.SNOW);
        }
        HuskyEntity dog = (HuskyEntity) working(helper, PetDogs.HUSKY.get(), MIDDLE);
        helper.assertTrue(!dog.canFreeze(), "it never freezes");
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.dugAway() == 3, "it should have dug the snow away: " + dog.dugAway() + ", " + PlainsYard.doing(helper, dog));
            for (int x = 10; x <= 14; x += 2) {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 2, 9));
            }
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "pet_dogs_howl", timeoutTicks = 300, skyAccess = true)
    public static void oneHuskyHowlsAndTheOthersJoinIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        long before = ShoreYard.setTime(level, NOON);
        HuskyEntity first = helper.spawnWithNoFreeWill(PetDogs.HUSKY.get(), new BlockPos(6, 2, 12));
        HuskyEntity second = helper.spawnWithNoFreeWill(PetDogs.HUSKY.get(), new BlockPos(18, 2, 12));
        HuskyEntity puppy = helper.spawnWithNoFreeWill(PetDogs.HUSKY.get(), new BlockPos(12, 2, 18));
        puppy.setBaby(true);
        helper.assertFalse(first.feelsLikeHowling(), "not by day");
        ShoreYard.setTime(level, MIDNIGHT);
        helper.assertTrue(first.feelsLikeHowling() && !puppy.feelsLikeHowling(), "by night it does");
        first.howl();
        helper.assertTrue(first.getDoing() == PetDogEntity.Doing.HOWLING, "there it goes");
        boolean[] joined = {false, false};
        helper.onEachTick(() -> {
            joined[0] |= second.getDoing() == PetDogEntity.Doing.HOWLING;
            joined[1] |= puppy.getDoing() == PetDogEntity.Doing.HOWLING;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(joined[0] && first.getDoing() == PetDogEntity.Doing.NOTHING && second.getDoing() == PetDogEntity.Doing.NOTHING,
                    "the other joins in, and then it's quiet again");
            helper.assertFalse(joined[1], "the puppy can't howl yet");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Dalmatians

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aDalmatianIsBornWhiteAndRunsWithYourHorse(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = rider(helper, 12.5, 4.5);
        DalmatianEntity dog = (DalmatianEntity) pet(helper, owner, PetDogs.DALMATIAN.get(), MIDDLE, false);
        dog.setAge(PetDogEntity.PUPPY_AGE);
        dog.aiStep();
        helper.assertTrue(dog.getSpots() == 0 && dog.skin().endsWith("_puppy"), "born white: " + dog.skin());
        dog.setAge(PetDogEntity.PUPPY_AGE / 4);
        dog.aiStep();
        helper.assertTrue(dog.getSpots() == 1 && dog.skin().endsWith("_half"), "its spots are coming in: " + dog.skin());
        dog.setAge(0);
        dog.aiStep();
        helper.assertTrue(dog.getSpots() == 2 && dog.skin().equals(dog.getCoat().getSerializedName()), "and there they all are: " + dog.skin());

        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, MIDDLE.offset(3, 0, 0));
        horse.setTamed(true);
        double speed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        owner.startRiding(horse, true);
        PetDogs.checkHorse(owner);
        double withDog = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(dog.isRunningWith(horse) && Math.abs(withDog / speed - 1.0 - Config.DALMATIAN_HORSE_BOOST.get()) < 1.0E-6,
                "with the dog alongside the horse stretches out: " + speed + " to " + withDog);
        dog.setMode(FarmDogEntity.Mode.SIT);
        PetDogs.checkHorse(owner);
        helper.assertTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "left behind, it's no company");
        dog.setMode(FarmDogEntity.Mode.FOLLOW);
        PetDogs.checkHorse(owner);
        owner.stopRiding();
        helper.assertTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "and off its back, that's over");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = "pet_dogs_fire", timeoutTicks = 800, skyAccess = true)
    public static void aDalmatianStampsTheFireOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos fire = new BlockPos(18, 2, 12);
        BlockPos forEver = new BlockPos(12, 2, 18);
        helper.setBlock(forEver.below(), Blocks.NETHERRACK);
        helper.setBlock(forEver, Blocks.FIRE);
        helper.setBlock(fire, Blocks.FIRE);
        DalmatianEntity dog = (DalmatianEntity) working(helper, PetDogs.DALMATIAN.get(), new BlockPos(8, 2, 12));
        helper.assertTrue(dog.nearestFire(null).equals(helper.absolutePos(fire)), "it smells the one that could spread, and not the one that never goes out");
        helper.onEachTick(() -> {
            if (dog.firesOut() == 0 && !helper.getBlockState(fire).is(Blocks.FIRE)) {
                helper.setBlock(fire, Blocks.FIRE); // on stone it would go out by itself
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.firesOut() == 1 && helper.getBlockState(fire).isAir(), "it should have stamped the fire out: " + PlainsYard.doing(helper, dog));
            helper.assertBlockPresent(Blocks.FIRE, forEver);
            helper.assertTrue(PlainsYard.unhurt(dog), "and its paws are fine");
            helper.setBlock(forEver, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Golden Retrievers

    @GameTest(template = YARD, batch = "pet_dogs_chest", timeoutTicks = 1000, skyAccess = true)
    public static void aRetrieverPutsWhatLiesAboutInItsChest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        GoldenRetrieverEntity dog = (GoldenRetrieverEntity) working(helper, PetDogs.GOLDEN_RETRIEVER.get(), new BlockPos(10, 2, 12));
        ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.golden_retriever.no_chest", "it has nowhere to put things");
        BlockPos chest = new BlockPos(8, 2, 12);
        helper.setBlock(chest, Blocks.CHEST);
        ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.golden_retriever", "now it has");
        helper.spawnItem(Items.EGG, new BlockPos(16, 2, 9)).getItem().setCount(5);
        helper.spawnItem(Items.APPLE, new BlockPos(16, 2, 15));
        boolean[] carried = {false};
        helper.onEachTick(() -> carried[0] |= dog.getMainHandItem().is(Items.EGG));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockEntity(chest) instanceof ChestBlockEntity store && store.countItem(Items.EGG) == 5 && store.countItem(Items.APPLE) == 1,
                    "the eggs and the apple should be in the chest: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(carried[0] && dog.fetched() == 6 && dog.getMainHandItem().isEmpty(), "carried there in its mouth: " + dog.fetched());
            helper.setBlock(chest, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- German Shepherds

    @GameTest(template = YARD, batch = "pet_dogs_guard", timeoutTicks = 800, skyAccess = true)
    public static void aGermanShepherdKeepsMonstersOutOfTheYard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        long before = ShoreYard.setTime(level, MIDNIGHT);
        GermanShepherdEntity dog = (GermanShepherdEntity) working(helper, PetDogs.GERMAN_SHEPHERD.get(), new BlockPos(7, 2, 12));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(15, 2, 12));
        for (int z = 8; z <= 16; z++) {
            for (int y = 2; y <= 3; y++) {
                helper.setBlock(new BlockPos(18, y, z), Blocks.COBBLESTONE); // a wall behind it, or it's knocked out of the yard
            }
        }
        Creeper creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(7, 2, 21));
        helper.assertTrue(dog.isIntruder(zombie) && !dog.isIntruder(creeper), "zombies it goes for, creepers it doesn't");
        ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.german_shepherd.busy", "it smells trouble");
        helper.succeedWhen(() -> {
            helper.assertTrue(!zombie.isAlive(), "it should have dealt with the zombie: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(PlainsYard.unhurt(creeper) && creeper.getSwellDir() < 0, "and left the creeper be");
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    /** Mid-fight, its path to a monster in the next block ends where it stands, out of reach of one at that block's far side. */
    @GameTest(template = YARD, batch = "pet_dogs_last_step", timeoutTicks = 200, skyAccess = true)
    public static void aGermanShepherdStepsUpToAMonsterJustOutOfReach(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        long before = ShoreYard.setTime(level, MIDNIGHT);
        PetDogEntity dog = working(helper, PetDogs.GERMAN_SHEPHERD.get(), MIDDLE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE.south(9));
        dog.setTarget(zombie);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(dog.isAggressive(), "it should go for the zombie: " + PlainsYard.doing(helper, dog)))
                .thenExecute(() -> { // the zombie's knocked back to the far side of the next block
                    Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)).add(0.0, 0.0, 0.35);
                    dog.getNavigation().stop();
                    dog.setDeltaMovement(Vec3.ZERO);
                    dog.moveTo(spot.x, spot.y, spot.z);
                    dog.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0); // no stride left over
                    zombie.moveTo(spot.x, spot.y, spot.z - 1.8);
                    helper.assertTrue(!dog.isWithinMeleeAttackRange(zombie), "the zombie should be just out of reach");
                })
                .thenWaitUntil(() -> helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "it should step up and bite: " + PlainsYard.doing(helper, dog)))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "pet_dogs_creeper", timeoutTicks = 400, skyAccess = true)
    public static void creepersKeepAwayFromAGermanShepherd(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        long before = ShoreYard.setTime(level, NOON);
        PetDogEntity dog = working(helper, PetDogs.GERMAN_SHEPHERD.get(), MIDDLE);
        dog.goalSelector.removeAllGoals(goal -> true);
        Creeper creeper = helper.spawn(EntityType.CREEPER, MIDDLE.offset(4, 0, 0));
        helper.succeedWhen(() -> {
            helper.assertTrue(creeper.distanceTo(dog) > 7.0F, "the creeper should have run from the dog: " + PlainsYard.doing(helper, creeper));
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Dachshunds

    @GameTest(template = YARD, batch = "pet_dogs_badgers", timeoutTicks = 800, skyAccess = true)
    public static void aDachshundBoltsTheBadgers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos hole = new BlockPos(17, 2, 12);
        helper.setBlock(hole, Badgers.SETT.get());
        BadgerSettBlockEntity sett = (BadgerSettBlockEntity) helper.getBlockEntity(hole);
        for (int i = 0; i < 2; i++) {
            BadgerEntity badger = helper.spawnWithNoFreeWill(Badgers.ENTITY.get(), new BlockPos(16, 2, 11 + 2 * i));
            helper.assertTrue(sett.join(badger) && sett.admit(badger), "the badgers live there");
        }
        DachshundEntity dog = (DachshundEntity) working(helper, PetDogs.DACHSHUND.get(), new BlockPos(9, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.badgersBolted() >= 2 && !sett.isOccupied() && sett.clanSize() == 0,
                    "it should have bolted the badgers for good: " + PlainsYard.doing(helper, dog));
            helper.setBlock(hole, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "pet_dogs_silverfish", timeoutTicks = 800, skyAccess = true)
    public static void aDachshundNosesOutTheSilverfish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos infested = new BlockPos(13, 1, 12);
        helper.setBlock(infested, Blocks.INFESTED_STONE);
        DachshundEntity dog = (DachshundEntity) working(helper, PetDogs.DACHSHUND.get(), new BlockPos(9, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.silverfishFound() == 1, "it should have found the silverfish: " + PlainsYard.doing(helper, dog));
            helper.assertBlockPresent(Blocks.STONE, infested);
            helper.assertTrue(level.getEntitiesOfClass(Silverfish.class, helper.getBounds()).isEmpty(), "and none got out");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Poodles

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPoodleIsClippedTwiceAndCurlsAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        PoodleEntity dog = (PoodleEntity) pet(helper, owner, PetDogs.POODLE.get(), MIDDLE, false);
        dog.setCoat(DogCoat.APRICOT);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        for (PoodleEntity.Clip clip : List.of(PoodleEntity.Clip.SHOW, PoodleEntity.Clip.SPORTING)) {
            int before = PlainsYard.lying(helper, Items.ORANGE_WOOL);
            owner.interactOn(dog, InteractionHand.MAIN_HAND);
            helper.assertTrue(dog.getClip() == clip && PlainsYard.lying(helper, Items.ORANGE_WOOL) > before, "clipped for the " + clip + ", with wool to show for it");
        }
        helper.assertFalse(dog.isShearable(owner, owner.getMainHandItem(), level, dog.blockPosition()), "there's nothing left to clip");
        CompoundTag tag = dog.saveWithoutId(new CompoundTag());
        tag.putInt("CurlsIn", 1);
        dog.load(tag);
        helper.assertTrue(dog.getClip() == PoodleEntity.Clip.SPORTING, "it keeps its clip");
        dog.aiStep();
        helper.assertTrue(dog.getClip() == PoodleEntity.Clip.CURLY, "till its curls grow back");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = "pet_dogs_dance", timeoutTicks = 900, skyAccess = true)
    public static void aPoodleDancesForTheCows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PoodleEntity dog = (PoodleEntity) working(helper, PetDogs.POODLE.get(), MIDDLE);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE.offset(5, 0, 0));
        AnimalCare.setMood(cow, 40.0F);
        boolean[] danced = {false};
        helper.onEachTick(() -> danced[0] |= dog.getDoing() == PetDogEntity.Doing.DANCING);
        helper.succeedWhen(() -> {
            helper.assertTrue(danced[0] && dog.cheered() == 1, "it should have danced for the cow: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(AnimalCare.state(cow).mood() > 42.0F, "that did it good: " + AnimalCare.state(cow).mood());
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Pugs

    @GameTest(template = YARD, batch = "pet_dogs_pug", timeoutTicks = 1200, skyAccess = true)
    public static void aPugWinsTheVillagersOverAndNodsOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 2.5, 2.5);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(17, 2, 12));
        PugEntity dog = (PugEntity) working(helper, PetDogs.PUG.get(), new BlockPos(9, 2, 12));
        dog.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        dog.setOwnerUUID(owner.getUUID());
        helper.assertTrue(dog.isNewsTo(villager) && villager.getPlayerReputation(owner) == 0, "they haven't met");
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.charmed() == 1 && !dog.isNewsTo(villager), "it should have called on the villager, once: " + dog.charmed() + " " + PlainsYard.doing(helper, dog));
            helper.assertTrue(villager.getPlayerReputation(owner) == Config.PUG_CHARM.get(), "who thinks better of you for it: " + villager.getPlayerReputation(owner));
            helper.assertTrue(dog.isNapping() && dog.skin().endsWith("_asleep"), "and that done, it nods off: " + PlainsYard.doing(helper, dog));
            WetlandBirdTests.gone(level, owner);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Saint Bernards

    @GameTest(template = YARD, batch = "pet_dogs_rescue", timeoutTicks = 600, skyAccess = true)
    public static void aSaintBernardBringsYouASwig(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 8.5, 12.5);
        SaintBernardEntity dog = helper.spawn(PetDogs.SAINT_BERNARD.get(), new BlockPos(9, 2, 12));
        dog.tame(owner);
        dog.setMode(FarmDogEntity.Mode.FOLLOW);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ChocolateMaking.HOT_COCOA.get()));
        owner.interactOn(dog, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dog.hasKeg() && dog.swigs() == 0, "there's nothing to pour it into yet");
        dog.setMode(FarmDogEntity.Mode.FOLLOW);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BARREL));
        owner.interactOn(dog, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.hasKeg() && owner.getMainHandItem().isEmpty(), "it wears the barrel");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ChocolateMaking.HOT_COCOA.get()));
        owner.interactOn(dog, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.swigs() == SaintBernardEntity.SWIGS_PER_DRINK, "with cocoa in it: " + dog.swigs());
        helper.assertTrue(dog.casualty() == null, "you're all right");
        Vec3 off = helper.absoluteVec(new Vec3(19.5, 2.0, 12.5));
        owner.moveTo(off.x, off.y, off.z);
        owner.setHealth(4.0F);
        owner.setTicksFrozen(100);
        helper.assertTrue(dog.casualty() == owner, "now you aren't");
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.rescues() == 1 && dog.swigs() == SaintBernardEntity.SWIGS_PER_DRINK - 1, "it should have come with a swig: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(owner.getHealth() > 4.0F && owner.getTicksFrozen() == 0 && owner.hasEffect(MobEffects.REGENERATION) && owner.hasEffect(Knitting.WARMTH),
                    "that mends you and warms you through");
            WetlandBirdTests.gone(level, owner);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Setting up

    /** A dog of {@code type} that's {@code owner}'s and following them, with its goals if {@code freeWill}. */
    private static PetDogEntity pet(GameTestHelper helper, Player owner, EntityType<? extends PetDogEntity> type, BlockPos pos, boolean freeWill) {
        PetDogEntity dog = freeWill ? helper.spawn(type, pos) : helper.spawnWithNoFreeWill(type, pos);
        dog.tame(owner);
        dog.setMode(FarmDogEntity.Mode.FOLLOW);
        return dog;
    }

    /** A dog of {@code type} at work with its spot at {@code pos}, that keeps to the yard. */
    private static PetDogEntity working(GameTestHelper helper, EntityType<? extends PetDogEntity> type, BlockPos pos) {
        PetDogEntity dog = helper.spawn(type, pos);
        dog.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        dog.setFieldLimit(helper.getBounds());
        dog.setMode(FarmDogEntity.Mode.WORK);
        return dog;
    }

    /** A player in the world who can get on things, unlike the fake ones of the other tests. */
    private static ServerPlayer rider(GameTestHelper helper, double x, double z) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "musher"), ClientInformation.createDefault());
        player.connection = FakePlayerFactory.getMinecraft(level).connection; // which goes nowhere
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        level.addNewPlayer(player);
        return player;
    }

    private static Wolf wolf(GameTestHelper helper, Player owner, BlockPos pos) {
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, pos);
        wolf.tame(owner);
        return wolf;
    }

    /** A sled at {@code x}, {@code z} facing south (+z), the way its team stands. */
    private static DogSledEntity sled(GameTestHelper helper, int x, int z) {
        DogSledEntity sled = PetDogs.DOG_SLED.get().create(helper.getLevel());
        Vec3 pos = helper.absoluteVec(new Vec3(x + 0.5, 2.0, z + 0.5));
        sled.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(sled);
        return sled;
    }

    private static void done(GameTestHelper helper, ServerPlayer owner) {
        owner.stopRiding();
        helper.getLevel().getEntitiesOfClass(DogSledEntity.class, helper.getBounds().inflate(2.0)).forEach(sled -> {
            sled.ejectPassengers();
            sled.discard();
        });
        WetlandBirdTests.gone(helper.getLevel(), owner);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }
}
