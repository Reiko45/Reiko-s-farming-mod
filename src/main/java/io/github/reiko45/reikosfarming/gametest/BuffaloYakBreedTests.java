package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the water buffalo breeds (Murrah, Mediterranean, Carabao, Jafarabadi) and the yak breeds (Tianzhu White, Jiulong,
 * Maiwa, Datong), and what each is good at. Every test removes its animals and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BuffaloYakBreedTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos OTHER = new BlockPos(3, 1, 3);
    private static final double NEAR = 0.0001;

    private BuffaloYakBreedTests() {
    }

    @GameTest(template = "empty")
    public static void buffaloAndYaksHaveBreedsOfTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), ANIMAL);
        helper.assertTrue(Breeds.breed(buffalo) == AnimalBreed.COMMON, "a buffalo that just joins the world is of no breed");
        helper.assertFalse(Breeds.setBreed(buffalo, AnimalBreed.HOLSTEIN), "a buffalo can't be a Holstein");
        helper.assertFalse(Breeds.setBreed(buffalo, AnimalBreed.DATONG), "a buffalo can't be a Datong");
        helper.assertTrue(Breeds.setBreed(buffalo, AnimalBreed.MURRAH), "a buffalo can be a Murrah");
        YakEntity yak = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), OTHER);
        helper.assertFalse(Breeds.setBreed(yak, AnimalBreed.CARABAO), "a yak can't be a Carabao");
        helper.assertTrue(Breeds.setBreed(yak, AnimalBreed.MAIWA), "a yak can be a Maiwa");
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, OTHER);
        helper.assertFalse(Breeds.setBreed(cow, AnimalBreed.JAFARABADI), "a cow can't be a Jafarabadi");

        // Ones from a spawn egg get a breed of their kind, or none.
        for (int i = 0; i < 6; i++) {
            WaterBuffaloEntity spawnedBuffalo = WaterBuffaloes.ENTITY.get().create(level);
            YakEntity spawnedYak = Yaks.ENTITY.get().create(level);
            for (Animal spawned : List.<Animal>of(spawnedBuffalo, spawnedYak)) {
                spawned.moveTo(helper.absoluteVec(OTHER.getCenter()));
                EventHooks.finalizeMobSpawn(spawned, level, level.getCurrentDifficultyAt(spawned.blockPosition()), MobSpawnType.SPAWN_EGG, null);
            }
            AnimalBreed rolled = Breeds.breed(spawnedBuffalo);
            helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == AnimalBreed.Kind.BUFFALO, "a buffalo can't be a " + rolled);
            rolled = Breeds.breed(spawnedYak);
            helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == AnimalBreed.Kind.YAK, "a yak can't be a " + rolled);
            spawnedBuffalo.discard();
            spawnedYak.discard();
        }

        // The breed is kept through a save, and the status and Herd Book go by the breed's name.
        Breeds.setBreed(yak, AnimalBreed.TIANZHU_WHITE);
        YakEntity loaded = Yaks.ENTITY.get().create(level);
        loaded.load(yak.saveWithoutId(new CompoundTag()));
        helper.assertTrue(Breeds.breed(loaded) == AnimalBreed.TIANZHU_WHITE, "the yak should load as a Tianzhu White");
        helper.assertTrue(Breeds.displayName(yak).getContents() instanceof TranslatableContents name
                && name.getKey().equals("breed.reikosfarming.tianzhu_white"), "it goes by its breed: " + Breeds.displayName(yak));
        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(AnimalCare.reasons(buffalo).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("breed.reikosfarming.murrah.strength")), "the status should say what a Murrah is good at");
        }
        cleanUp(helper);
    }

    // --- Water buffalo

    @GameTest(template = "empty")
    public static void murrahsAreMilkedOftenAndMediterraneansGiveRichMilk(GameTestHelper helper) {
        WaterBuffaloEntity murrah = buffalo(helper, AnimalBreed.MURRAH, ANIMAL);
        WaterBuffaloEntity plain = buffalo(helper, AnimalBreed.COMMON, OTHER);
        MilkingParlor.rest(murrah);
        MilkingParlor.rest(plain);
        int rest = Config.COW_MILK_REST_TIME.get();
        helper.assertValueEqual(MilkingParlor.ticksUntilMilk(plain), (long) rest, "a buffalo of no breed should rest cowMilkRestTime");
        helper.assertValueEqual(MilkingParlor.ticksUntilMilk(murrah), (long) (rest / 2), "a Murrah should rest half as long");

        WaterBuffaloEntity mediterranean = buffalo(helper, AnimalBreed.MEDITERRANEAN, new BlockPos(1, 1, 3));
        if (Config.ANIMAL_CARE.get()) {
            for (WaterBuffaloEntity buffalo : List.of(mediterranean, plain)) {
                AnimalCare.setFullness(buffalo, 90.0F);
                AnimalCare.setMood(buffalo, 65.0F); // content
            }
        }
        helper.assertTrue(AnimalCare.milkQuality(plain) == null, "a content buffalo of no breed gives plain milk");
        helper.assertTrue(AnimalCare.milkQuality(mediterranean) == Quality.SILVER, "a content Mediterranean should give silver milk");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(mediterranean, InteractionHand.MAIN_HAND);
        ItemStack milk = player.getMainHandItem();
        helper.assertTrue(milk.is(WaterBuffaloes.BUFFALO_MILK_BUCKET.get()) && CropQuality.get(milk) == Quality.SILVER,
                "milking a Mediterranean by hand should fill silver buffalo milk, got " + milk);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aCarabaoPloughsAWiderStripWithoutTiring(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        WaterBuffaloEntity carabao = buffalo(helper, AnimalBreed.CARABAO, new BlockPos(2, 1, 3));
        carabao.setPlough(true);
        // Facing south, its plough's share is a block and a half behind it: a strip five wide, one block north.
        carabao.setYRot(0.0F);
        carabao.yBodyRot = 0.0F;
        carabao.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 3.5)));
        int turned = carabao.plough(helper.getLevel());
        helper.assertTrue(turned == 3 + Breeds.CARABAO_PLOUGH, "a Carabao should plough five blocks, ploughed " + turned);
        for (int x = 0; x <= 4; x++) {
            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, 1));
        }
        helper.assertTrue(Breeds.isDraft(carabao), "ploughing never makes a Carabao hungrier");
        helper.assertValueEqual(Breeds.ploughWidth(buffalo(helper, AnimalBreed.MURRAH, ANIMAL), 3), 3, "other buffalo plough the usual strip");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void jafarabadisAndJiulongsAreBigAndGiveMoreBeef(GameTestHelper helper) {
        WaterBuffaloEntity plainBuffalo = buffalo(helper, AnimalBreed.COMMON, OTHER);
        WaterBuffaloEntity jafarabadi = buffalo(helper, AnimalBreed.JAFARABADI, ANIMAL);
        helper.assertTrue(Math.abs(jafarabadi.getMaxHealth() - (plainBuffalo.getMaxHealth() + Breeds.CLYDESDALE_HEALTH)) < NEAR
                && Math.abs(jafarabadi.getHealth() - jafarabadi.getMaxHealth()) < NEAR, "a Jafarabadi should have 4 hearts more health, healed");
        YakEntity plainYak = yak(helper, AnimalBreed.COMMON, OTHER);
        YakEntity jiulong = yak(helper, AnimalBreed.JIULONG, ANIMAL);
        helper.assertTrue(Math.abs(jiulong.getMaxHealth() - (plainYak.getMaxHealth() + Breeds.JIULONG_HEALTH)) < NEAR,
                "a Jiulong should have 3 hearts more health");
        Breeds.setBreed(jiulong, AnimalBreed.COMMON);
        helper.assertTrue(Math.abs(jiulong.getMaxHealth() - plainYak.getMaxHealth()) < NEAR && jiulong.getHealth() <= jiulong.getMaxHealth(),
                "a yak that stops being a Jiulong loses the extra health");
        Breeds.setBreed(jiulong, AnimalBreed.JIULONG);

        for (Animal big : List.<Animal>of(jafarabadi, jiulong)) {
            List<ItemStack> beef = drops(helper, big);
            helper.assertTrue(beef.size() == 1 && beef.getFirst().is(Items.BEEF) && beef.getFirst().getCount() >= 1 && beef.getFirst().getCount() <= 2,
                    "a " + Breeds.breed(big) + " should give one or two more beef, gave " + beef);
        }
        YakEntity burning = yak(helper, AnimalBreed.JIULONG, ANIMAL);
        burning.setRemainingFireTicks(100);
        helper.assertTrue(drops(helper, burning).stream().anyMatch(stack -> stack.is(Items.COOKED_BEEF)), "a burning Jiulong gives cooked beef");
        helper.assertTrue(drops(helper, buffalo(helper, AnimalBreed.MURRAH, ANIMAL)).isEmpty(), "a Murrah gives the usual beef");
        cleanUp(helper);
    }

    // --- Yaks

    @GameTest(template = "empty")
    public static void yakBreedsWearTheirOwnCoatAndTianzhuWhitesGiveMoreFiber(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        YakEntity tianzhu = yak(helper, AnimalBreed.TIANZHU_WHITE, ANIMAL);
        tianzhu.setVariant(YakEntity.Variant.BLACK);
        helper.assertTrue(tianzhu.coat() == YakEntity.Variant.WHITE, "a Tianzhu White is white whatever coat it was born with");
        helper.assertValueEqual(Breeds.extraFiber(tianzhu), 1, "a Tianzhu White combs out one more fiber");
        List<ItemStack> fiber = tianzhu.onSheared(null, new ItemStack(Items.SHEARS), level, tianzhu.blockPosition());
        int count = fiber.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(!fiber.isEmpty() && fiber.stream().allMatch(stack -> stack.is(Yaks.YAK_FIBER.get()) && Dyeing.colorOf(stack) == null)
                && count >= YakEntity.MIN_FIBER + 1, "a Tianzhu White gives natural white fiber, at least two, got " + fiber);

        YakEntity jiulong = yak(helper, AnimalBreed.JIULONG, OTHER);
        jiulong.setVariant(YakEntity.Variant.WHITE);
        helper.assertTrue(Dyeing.colorOf(jiulong.onSheared(null, new ItemStack(Items.SHEARS), level, jiulong.blockPosition()).getFirst()) == DyeColor.BLACK,
                "a Jiulong is black, and its fiber too");
        helper.assertTrue(yak(helper, AnimalBreed.MAIWA, OTHER).coat() == YakEntity.Variant.PIED
                && yak(helper, AnimalBreed.DATONG, OTHER).coat() == YakEntity.Variant.BROWN, "a Maiwa is pied and a Datong brown");
        YakEntity plain = yak(helper, AnimalBreed.COMMON, OTHER);
        plain.setVariant(YakEntity.Variant.BROWN);
        helper.assertTrue(plain.coat() == YakEntity.Variant.BROWN && Breeds.extraFiber(plain) == 0, "a yak of no breed keeps its own coat");

        // Two Tianzhu Whites have a white calf, though both were born black.
        YakEntity mother = yak(helper, AnimalBreed.TIANZHU_WHITE, ANIMAL);
        YakEntity father = yak(helper, AnimalBreed.TIANZHU_WHITE, OTHER);
        mother.setVariant(YakEntity.Variant.BLACK);
        father.setVariant(YakEntity.Variant.BLACK);
        mother.spawnChildFromBreeding(level, father);
        List<YakEntity> calves = level.getEntitiesOfClass(YakEntity.class, helper.getBounds().inflate(2), YakEntity::isBaby);
        helper.assertTrue(calves.size() == 1 && Breeds.breed(calves.getFirst()) == AnimalBreed.TIANZHU_WHITE
                && calves.getFirst().getVariant() == YakEntity.Variant.WHITE, "two Tianzhu Whites should have a white Tianzhu White calf");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void maiwasGiveRichMilkAndDatongsAreHornlessCalmAndGrowFast(GameTestHelper helper) {
        YakEntity maiwa = yak(helper, AnimalBreed.MAIWA, ANIMAL);
        YakEntity plain = yak(helper, AnimalBreed.COMMON, OTHER);
        if (Config.ANIMAL_CARE.get()) {
            for (YakEntity yak : List.of(maiwa, plain)) {
                AnimalCare.setFullness(yak, 90.0F);
                AnimalCare.setMood(yak, 65.0F); // content
            }
        }
        helper.assertTrue(AnimalCare.milkQuality(plain) == null, "a content yak of no breed gives plain milk");
        helper.assertTrue(AnimalCare.milkQuality(maiwa) == Quality.SILVER, "a content Maiwa should give silver milk");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(maiwa, InteractionHand.MAIN_HAND);
        ItemStack milk = player.getMainHandItem();
        helper.assertTrue(milk.is(Yaks.YAK_MILK_BUCKET.get()) && CropQuality.get(milk) == Quality.SILVER,
                "milking a Maiwa by hand should fill silver yak milk, got " + milk);

        YakEntity datong = yak(helper, AnimalBreed.DATONG, ANIMAL);
        helper.assertTrue(Breeds.isPolled(datong) && !Breeds.isPolled(maiwa), "a Datong has no horns");
        helper.assertTrue(Breeds.isCalm(datong) && !Breeds.isCalm(maiwa), "a Datong is calm in a crowd");
        for (YakEntity calf : List.of(datong, plain)) {
            calf.setAge(AgeableMob.BABY_START_AGE);
            // On a tick when the breed's growth spurt comes round.
            calf.tickCount = Breeds.GROWTH_INTERVAL - Math.floorMod(calf.getId(), Breeds.GROWTH_INTERVAL);
            Breeds.onEntityTick(new EntityTickEvent.Post(calf));
        }
        helper.assertValueEqual(datong.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "a Datong calf should grow an extra second");
        helper.assertValueEqual(plain.getAge(), AgeableMob.BABY_START_AGE, "a yak calf of no breed grows at the usual pace");
        cleanUp(helper);
    }

    // --- Helpers

    private static WaterBuffaloEntity buffalo(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), pos);
        Breeds.setBreed(buffalo, breed);
        return buffalo;
    }

    private static YakEntity yak(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        YakEntity yak = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), pos);
        Breeds.setBreed(yak, breed);
        return yak;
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
        AABB bounds = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
