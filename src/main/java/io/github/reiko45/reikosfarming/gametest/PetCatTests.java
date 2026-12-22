package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.MIDNIGHT;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.NOON;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.petcat.BengalEntity;
import io.github.reiko45.reikosfarming.petcat.PersianEntity;
import io.github.reiko45.reikosfarming.petcat.PetBreeding;
import io.github.reiko45.reikosfarming.petcat.PetCatEntity;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.petcat.ScottishFoldEntity;
import io.github.reiko45.reikosfarming.petcat.SiameseEntity;
import io.github.reiko45.reikosfarming.petcat.SphynxEntity;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the pet breeds of cat: a Maine Coon that keeps mice twice as far off, a Siamese that yowls at what's after you, a Persian with
 * fluff to spare, a Sphynx in a sweater by the fire, a Bengal that goes fishing, and a Scottish Fold with a present in the morning; and
 * where kittens come from.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a cat to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PetCatTests {
    private static final String AT_ONCE = "pet_cats";
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private PetCatTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void kittensOfTameCatsArePetBreedsNowAndThen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        Cat mother = helper.spawnWithNoFreeWill(EntityType.CAT, MIDDLE);
        Cat father = helper.spawnWithNoFreeWill(EntityType.CAT, MIDDLE.east());
        mother.tame(owner);
        father.tame(owner);
        double chance = Config.PET_BREED_CHANCE.get();
        try {
            Config.PET_BREED_CHANCE.set(1.0);
            mother.spawnChildFromBreeding(level, father);
            List<PetCatEntity> litter = level.getEntitiesOfClass(PetCatEntity.class, helper.getBounds());
            helper.assertTrue(litter.size() == 1 && litter.getFirst().isBaby() && owner.getUUID().equals(litter.getFirst().getOwnerUUID()) && litter.getFirst().isTame(),
                    "one kitten, of a pet breed, and yours: " + litter);
            helper.assertTrue(level.getEntitiesOfClass(Cat.class, helper.getBounds(), Cat::isBaby).size() == 1, "and no other beside it");
            Config.PET_BREED_CHANCE.set(0.0);
            mother.spawnChildFromBreeding(level, father);
            helper.assertTrue(level.getEntitiesOfClass(Cat.class, helper.getBounds(), cat -> cat.isBaby() && !(cat instanceof PetCatEntity)).size() == 1,
                    "turned off, cats have cats");
        } finally {
            Config.PET_BREED_CHANCE.set(chance);
        }
        int coons = 0;
        for (int i = 0; i < 200; i++) {
            coons += PetBreeding.catOf(BuiltInRegistries.CAT_VARIANT.getHolderOrThrow(CatVariant.TABBY), level.getRandom()) == PetCats.MAINE_COON.get() ? 1 : 0;
        }
        helper.assertTrue(coons > 110 && coons < 200, "tabbies mostly have Maine Coons, with a surprise now and then: " + coons + " in 200");

        // Two breeds, or a breed and any other cat: each kitten's one or the other.
        PetCatEntity bengal = pet(helper, owner, PetCats.BENGAL.get(), MIDDLE.offset(4, 0, 0), false);
        bengal.setCoat("silver");
        PetCatEntity persian = pet(helper, owner, PetCats.PERSIAN.get(), MIDDLE.offset(5, 0, 0), false);
        List<Cat> kittens = Stream.generate(() -> bengal.getBreedOffspring(level, persian)).limit(60).toList();
        helper.assertTrue(kittens.stream().map(Cat::getType).collect(Collectors.toSet()).equals(Set.of(PetCats.BENGAL.get(), PetCats.PERSIAN.get())),
                "a Bengal and a Persian have Bengals and Persians");
        helper.assertTrue(kittens.stream().allMatch(kitten -> !(kitten instanceof BengalEntity small) || small.getCoat().equals("silver")), "a silver Bengal's are silver");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void eachBreedKeepsItsCoat(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        for (var breed : PetCats.BREEDS) {
            PetCatEntity cat = helper.spawnWithNoFreeWill(breed.get(), MIDDLE);
            helper.assertTrue(cat.coats().size() == 3, breed.getId() + " comes in three coats");
            for (String coat : cat.coats()) {
                cat.setCoat(coat);
                PetCatEntity loaded = breed.get().create(helper.getLevel());
                loaded.load(cat.saveWithoutId(new CompoundTag()));
                helper.assertTrue(loaded.getCoat().equals(coat) && loaded.skin().equals(coat), breed.getId() + " keeps its coat: " + loaded.getCoat());
            }
            cat.discard();
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "pet_cats_mice", skyAccess = true)
    public static void aMaineCoonKeepsMiceTwiceAsFarOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        PetCatEntity persian = helper.spawnWithNoFreeWill(PetCats.PERSIAN.get(), new BlockPos(1, 2, 12));
        BlockPos store = helper.absolutePos(new BlockPos(1, 2, 12)).offset(0, 0, Mice.guardRadius() + 6);
        helper.assertTrue(!Mice.guards(level, store).contains(persian), "any cat sees only so far");
        PetCatEntity coon = helper.spawnWithNoFreeWill(PetCats.MAINE_COON.get(), new BlockPos(1, 2, 12));
        helper.assertTrue(Mice.guards(level, store).contains(coon) && !Mice.guards(level, store).contains(persian) && Mice.isGuarded(level, store),
                "a Maine Coon keeps watch further off");
        helper.assertTrue(Mice.guards(level, helper.absolutePos(new BlockPos(1, 2, 8))).containsAll(List.of(coon, persian)), "close by they both do");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "pet_cats_yowl", timeoutTicks = 200, skyAccess = true)
    public static void aSiameseYowlsAtWhatComesForYou(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 4.5);
        SiameseEntity cat = (SiameseEntity) pet(helper, owner, PetCats.SIAMESE.get(), new BlockPos(12, 2, 6), false);
        cat.setBaby(true);
        helper.assertTrue(cat.skin().endsWith("_kitten"), "a kitten's cream all over: " + cat.skin());
        cat.setBaby(false);
        helper.assertTrue(!cat.skin().endsWith("_kitten"), "and darkens as it grows up: " + cat.skin());
        Zombie after = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 2, 20));
        Zombie idle = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 2, 20));
        after.targetSelector.removeAllGoals(goal -> true);
        idle.targetSelector.removeAllGoals(goal -> true);
        helper.assertTrue(cat.threats().isEmpty(), "nothing's after you yet");
        after.setTarget(owner);
        helper.assertTrue(cat.threats().equals(List.of(after)), "now something is");
        helper.succeedWhen(() -> {
            helper.assertTrue(after.hasEffect(MobEffects.GLOWING) && !idle.hasEffect(MobEffects.GLOWING), "what's after you should glow, and nothing else: " + after.getActiveEffects() + " " + idle.getActiveEffects());
            WetlandBirdTests.gone(level, owner);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPersianIsBrushedForItsFluff(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 9.5);
        PersianEntity cat = (PersianEntity) pet(helper, owner, PetCats.PERSIAN.get(), MIDDLE, false);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        owner.interactOn(cat, InteractionHand.MAIN_HAND);
        int fluff = PlainsYard.lying(helper, PetCats.CAT_FLUFF.get());
        helper.assertTrue(fluff >= 1 && fluff <= 2 && !cat.isFluffy() && !cat.isOrderedToSit(), "it gives you some fluff: " + fluff);
        owner.interactOn(cat, InteractionHand.MAIN_HAND);
        helper.assertTrue(PlainsYard.lying(helper, PetCats.CAT_FLUFF.get()) == fluff, "but not twice in a row");
        helper.assertTrue(new ItemStack(PetCats.CAT_FLUFF.get()).is(Geese.DOWN), "soft enough to stuff a pillow");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aSphynxWearsItsSweater(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 9.5);
        SphynxEntity cat = (SphynxEntity) pet(helper, owner, PetCats.SPHYNX.get(), MIDDLE, false);
        PetCatEntity persian = pet(helper, owner, PetCats.PERSIAN.get(), MIDDLE.offset(2, 0, 0), false);
        ItemStack sweater = new ItemStack(PetCats.CAT_SWEATER.get());
        helper.assertTrue(sweater.is(ItemTags.DYEABLE), "a sweater can be dyed");
        sweater.set(DataComponents.DYED_COLOR, new DyedItemColor(0x3366AA, true));
        owner.setItemInHand(InteractionHand.MAIN_HAND, sweater.copy());
        owner.interactOn(persian, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getMainHandItem().getCount() == 1, "a Persian won't be seen dead in it");
        owner.interactOn(cat, InteractionHand.MAIN_HAND);
        helper.assertTrue(owner.getMainHandItem().isEmpty() && (cat.sweaterColor() & 0xFFFFFF) == 0x3366AA, "the Sphynx puts it on");
        SphynxEntity loaded = PetCats.SPHYNX.get().create(helper.getLevel());
        loaded.load(cat.saveWithoutId(new CompoundTag()));
        helper.assertTrue(ItemStack.isSameItemSameComponents(loaded.getSweater(), sweater), "and keeps it on");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        owner.interactOn(cat, InteractionHand.MAIN_HAND);
        helper.assertTrue(cat.getSweater().isEmpty() && PlainsYard.lying(helper, PetCats.CAT_SWEATER.get()) == 1, "shears take it off again");
        done(helper, owner);
    }

    @GameTest(template = YARD, batch = "pet_cats_fire", timeoutTicks = 800, skyAccess = true)
    public static void aSphynxCurlsUpByTheFireAndKeepsYouWarm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos fire = new BlockPos(16, 2, 12);
        helper.setBlock(fire, Blocks.CAMPFIRE);
        ServerPlayer owner = WetlandBirdTests.present(helper, 17.5, 15.5);
        SphynxEntity cat = (SphynxEntity) pet(helper, owner, PetCats.SPHYNX.get(), new BlockPos(11, 2, 12), true);
        helper.assertTrue(helper.absolutePos(fire).equals(cat.nearestFire()), "it feels the fire: " + cat.nearestFire());
        boolean[] warmed = {false};
        helper.onEachTick(() -> warmed[0] |= owner.hasEffect(Knitting.WARMTH));
        helper.succeedWhen(() -> {
            helper.assertTrue(cat.isLying() && cat.distanceToSqr(helper.absoluteVec(Vec3.atBottomCenterOf(fire))) < 12.0,
                    "it should be curled up by the fire: " + PlainsYard.doing(helper, cat));
            helper.assertTrue(PlainsYard.unhurt(cat), "and not in it");
            owner.moveTo(cat.getX() + 1.0, cat.getY(), cat.getZ());
            helper.assertTrue(warmed[0], "beside you, it keeps you warm");
            helper.setBlock(fire, Blocks.AIR);
            WetlandBirdTests.gone(level, owner);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "pet_cats_fish", timeoutTicks = 1200, skyAccess = true)
    public static void aBengalBringsYouAFish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.pool(helper, Blocks.DIRT, 12, 18, 2);
        ServerPlayer owner = WetlandBirdTests.present(helper, 4.5, 6.5);
        BengalEntity cat = (BengalEntity) pet(helper, owner, PetCats.BENGAL.get(), new BlockPos(8, 2, 12), true);
        helper.assertTrue(cat.bank() != null, "there's a bank to fish from");
        cat.feelLikeFishing();
        boolean[] watched = {false};
        helper.onEachTick(() -> watched[0] |= cat.isInSittingPose() && cat.fishCaught() == 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(cat.fishCaught() == 1 && watched[0], "it should have sat, watched and caught one: " + PlainsYard.doing(helper, cat));
            List<ItemEntity> fish = level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(5.0), item -> item.getItem().is(ItemTags.FISHES));
            helper.assertTrue(fish.size() == 1, "and brought it to you: " + PlainsYard.doing(helper, cat));
            WetlandBirdTests.gone(level, owner);
            PlainsYard.cleanUp(helper);
            ShoreYard.setTime(level, before);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aScottishFoldHasAPresentForYouInTheMorning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.5, 9.5);
        double chance = Config.FOLD_GIFT_CHANCE.get();
        try {
            Config.FOLD_GIFT_CHANCE.set(1.0);
            helper.assertFalse(PetCats.wakeWithFolds(level, owner), "no fold, no present");
            ScottishFoldEntity cat = (ScottishFoldEntity) pet(helper, owner, PetCats.SCOTTISH_FOLD.get(), MIDDLE, false);
            pet(helper, owner, PetCats.SCOTTISH_FOLD.get(), MIDDLE.east(), false);
            helper.assertTrue(PetCats.wakeWithFolds(level, owner), "it has been out in the night");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).size() == 1, "one present, however many of them there are");
            for (int i = 0; i < 60; i++) {
                List<ItemStack> present = cat.givePresent(level, owner);
                helper.assertTrue(present.size() == 1 && !present.getFirst().isEmpty(), "there's always something in it: " + present);
            }
            Config.FOLD_GIFT_CHANCE.set(0.0);
            helper.assertFalse(PetCats.wakeWithFolds(level, owner), "turned off, it sleeps the night through too");
        } finally {
            Config.FOLD_GIFT_CHANCE.set(chance);
        }
        done(helper, owner);
    }

    // ---- Setting up

    /** A cat of {@code type} that's {@code owner}'s and up on its feet, with its goals if {@code freeWill}. */
    private static PetCatEntity pet(GameTestHelper helper, Player owner, EntityType<? extends PetCatEntity> type, BlockPos pos, boolean freeWill) {
        PetCatEntity cat = freeWill ? helper.spawn(type, pos) : helper.spawnWithNoFreeWill(type, pos);
        cat.tame(owner);
        cat.setOrderedToSit(false);
        cat.setInSittingPose(false);
        return cat;
    }

    private static void done(GameTestHelper helper, ServerPlayer owner) {
        WetlandBirdTests.gone(helper.getLevel(), owner);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }
}
