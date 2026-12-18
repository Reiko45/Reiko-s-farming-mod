package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.alpaca.AlpacaShade;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.turkey.TurkeyEntity;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the alpaca breeds (Huacaya, Suri, Paco-Vicuña), the camel breeds (Bactrian, Majaheem, Mahari, Bikaneri) and the turkey
 * breeds (Broad Breasted White, Narragansett, Royal Palm, Black Spanish), and what each is good at. Every test removes its animals
 * and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlpacaCamelTurkeyBreedTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos OTHER = new BlockPos(3, 1, 3);
    private static final double NEAR = 0.0001;

    private AlpacaCamelTurkeyBreedTests() {
    }

    @GameTest(template = "empty")
    public static void alpacasCamelsAndTurkeysHaveBreedsOfTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity alpaca = alpaca(helper, AnimalBreed.COMMON, ANIMAL);
        helper.assertTrue(Breeds.breed(alpaca) == AnimalBreed.COMMON, "an alpaca that just joins the world is of no breed");
        helper.assertFalse(Breeds.setBreed(alpaca, AnimalBreed.MERINO), "an alpaca can't be a Merino");
        helper.assertFalse(Breeds.setBreed(alpaca, AnimalBreed.BACTRIAN), "an alpaca can't be a Bactrian");
        helper.assertTrue(Breeds.setBreed(alpaca, AnimalBreed.SURI), "an alpaca can be a Suri");
        Camel camel = camel(helper, AnimalBreed.COMMON, OTHER);
        helper.assertFalse(Breeds.setBreed(camel, AnimalBreed.ROYAL_PALM), "a camel can't be a Royal Palm");
        helper.assertTrue(Breeds.setBreed(camel, AnimalBreed.MAJAHEEM), "a camel can be a Majaheem");
        TurkeyEntity turkey = turkey(helper, AnimalBreed.COMMON, OTHER);
        helper.assertFalse(Breeds.setBreed(turkey, AnimalBreed.LEGHORN), "a turkey can't be a Leghorn");
        helper.assertTrue(Breeds.setBreed(turkey, AnimalBreed.NARRAGANSETT), "a turkey can be a Narragansett");
        helper.assertFalse(Breeds.setBreed(helper.spawnWithNoFreeWill(EntityType.LLAMA, OTHER), AnimalBreed.HUACAYA),
                "a llama is no alpaca");

        // Ones from a spawn egg get a breed of their kind, or none.
        for (int i = 0; i < 6; i++) {
            List<Animal> spawned = List.of(Alpacas.ENTITY.get().create(level), EntityType.CAMEL.create(level), Turkeys.ENTITY.get().create(level));
            List<AnimalBreed.Kind> kinds = List.of(AnimalBreed.Kind.ALPACA, AnimalBreed.Kind.CAMEL, AnimalBreed.Kind.TURKEY);
            for (int k = 0; k < spawned.size(); k++) {
                Animal animal = spawned.get(k);
                animal.moveTo(helper.absoluteVec(OTHER.getCenter()));
                EventHooks.finalizeMobSpawn(animal, level, level.getCurrentDifficultyAt(animal.blockPosition()), MobSpawnType.SPAWN_EGG, null);
                AnimalBreed rolled = Breeds.breed(animal);
                helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == kinds.get(k), "a " + kinds.get(k) + " can't be a " + rolled);
                animal.discard();
            }
        }

        // The breed is kept through a save, and the status and Herd Book go by the breed's name.
        Breeds.setBreed(camel, AnimalBreed.BACTRIAN);
        Camel loaded = EntityType.CAMEL.create(level);
        loaded.load(camel.saveWithoutId(new CompoundTag()));
        helper.assertTrue(Breeds.breed(loaded) == AnimalBreed.BACTRIAN, "the camel should load as a Bactrian");
        helper.assertTrue(Breeds.displayName(turkey).getContents() instanceof TranslatableContents name
                && name.getKey().equals("breed.reikosfarming.narragansett"), "it goes by its breed: " + Breeds.displayName(turkey));
        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(AnimalCare.reasons(alpaca).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("breed.reikosfarming.suri.strength")), "the status should say what a Suri is good at");
        }
        cleanUp(helper);
    }

    // --- Alpacas

    @GameTest(template = "empty")
    public static void huacayasGiveMoreFiberAndSurisGrowItBackFast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity huacaya = alpaca(helper, AnimalBreed.HUACAYA, ANIMAL);
        huacaya.setShade(AlpacaShade.BROWN);
        helper.assertValueEqual(Breeds.extraFiber(huacaya), 1, "a Huacaya gives one more fiber");
        List<ItemStack> fiber = huacaya.onSheared(null, new ItemStack(Items.SHEARS), level, huacaya.blockPosition());
        int count = fiber.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(fiber.size() == 1 && Alpacas.shadeOf(fiber.getFirst()) == AlpacaShade.BROWN && count >= Alpacas.MIN_FIBER + 1,
                "a brown Huacaya should give at least three brown fiber, got " + fiber);

        AlpacaEntity suri = alpaca(helper, AnimalBreed.SURI, OTHER);
        AlpacaEntity plain = alpaca(helper, AnimalBreed.COMMON, new BlockPos(1, 1, 3));
        for (AlpacaEntity alpaca : List.of(suri, plain)) {
            alpaca.onSheared(null, new ItemStack(Items.SHEARS), level, alpaca.blockPosition());
        }
        int regrow = Alpacas.fleeceRegrowTime();
        helper.assertValueEqual(plain.ticksUntilFleece(), (long) regrow, "an alpaca of no breed grows its fleece back in the usual time");
        helper.assertValueEqual(suri.ticksUntilFleece(), (long) (regrow / 2), "a Suri's locks grow back in half the time");
        helper.assertValueEqual(Breeds.extraFiber(suri), 0, "a Suri gives the usual fiber");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void pacoVicunasAreFawnHardyAndPassItOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity mother = alpaca(helper, AnimalBreed.PACO_VICUNA, ANIMAL);
        AlpacaEntity father = alpaca(helper, AnimalBreed.PACO_VICUNA, OTHER);
        mother.setShade(AlpacaShade.WHITE);
        father.setShade(AlpacaShade.BLACK);
        helper.assertTrue(mother.fleeceShade() == AlpacaShade.FAWN, "a Paco-Vicuña is vicuña fawn whatever shade it was born");
        List<ItemStack> fiber = mother.onSheared(null, new ItemStack(Items.SHEARS), level, mother.blockPosition());
        helper.assertTrue(!fiber.isEmpty() && Alpacas.shadeOf(fiber.getFirst()) == AlpacaShade.FAWN, "and its fiber is fawn, got " + fiber);
        helper.assertTrue(Breeds.sickness(mother) == Breeds.HARDY_SICKNESS, "a Paco-Vicuña is hardy");
        helper.assertTrue(Breeds.sickness(alpaca(helper, AnimalBreed.HUACAYA, OTHER)) == 1.0, "a Huacaya falls sick as often as any");

        mother.spawnChildFromBreeding(level, father);
        List<AlpacaEntity> crias = level.getEntitiesOfClass(AlpacaEntity.class, helper.getBounds().inflate(2), AlpacaEntity::isBaby);
        helper.assertTrue(crias.size() == 1 && Breeds.breed(crias.getFirst()) == AnimalBreed.PACO_VICUNA
                && crias.getFirst().getShade() == AlpacaShade.FAWN, "two Paco-Vicuñas should have a fawn Paco-Vicuña cria");
        cleanUp(helper);
    }

    /** In a batch of its own, so no other test's alpacas are near enough to count as its herd. */
    @GameTest(template = "empty", batch = "alpaca_breed_herd")
    public static void aPacoVicunaIsContentWithOneCompanion(GameTestHelper helper) {
        AlpacaEntity paco = alpaca(helper, AnimalBreed.PACO_VICUNA, ANIMAL);
        AlpacaEntity plain = alpaca(helper, AnimalBreed.COMMON, OTHER);
        helper.assertValueEqual(Alpacas.herdMood(paco), 0.0F, "a Paco-Vicuña with one companion is content");
        helper.assertValueEqual(Alpacas.herdMood(plain), Alpacas.MOOD_PAIR, "an alpaca of no breed with only one other is uneasy");
        plain.discard();
        helper.assertValueEqual(Alpacas.herdMood(paco), Alpacas.MOOD_ALONE, "but a Paco-Vicuña on its own is lonely too");
        cleanUp(helper);
    }

    // --- Camels

    @GameTest(template = "empty", skyAccess = true)
    public static void bactriansGiveMoreHairAndMindNoColdAndMajaheemsAreMilkedOften(GameTestHelper helper) {
        Camel bactrian = camel(helper, AnimalBreed.BACTRIAN, ANIMAL);
        List<ItemStack> hair = Camels.shear(bactrian, null);
        int count = hair.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(!hair.isEmpty() && hair.getFirst().is(Camels.CAMEL_HAIR.get()) && count >= Camels.MIN_HAIR + 1,
                "a Bactrian should give at least two Camel Hair, got " + hair);
        helper.assertTrue(Breeds.mindsNoCold(bactrian), "the cold never makes a Bactrian miserable");

        Camel majaheem = camel(helper, AnimalBreed.MAJAHEEM, OTHER);
        Camel plain = camel(helper, AnimalBreed.COMMON, new BlockPos(1, 1, 4));
        helper.assertFalse(Breeds.mindsNoCold(plain), "a camel of no breed hates the snow");
        Camels.milk(majaheem);
        Camels.milk(plain);
        int refill = Config.CAMEL_MILK_REFILL_TIME.get();
        helper.assertValueEqual(Camels.ticksUntilMilk(plain), (long) refill, "a camel of no breed has its milk back in camelMilkRefillTime");
        helper.assertValueEqual(Camels.ticksUntilMilk(majaheem), (long) (refill / 2), "a Majaheem has hers back in half the time");
        cleanUp(helper);
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void mahariRunFastAndBikaneriAreBigAndHardy(GameTestHelper helper) {
        Camel plain = camel(helper, AnimalBreed.COMMON, ANIMAL);
        Camel mahari = camel(helper, AnimalBreed.MAHARI, OTHER);
        helper.assertTrue(Math.abs(mahari.getAttributeValue(Attributes.MOVEMENT_SPEED)
                        - mahari.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * (1.0 + Breeds.MAHARI_SPEED)) < NEAR,
                "a Mahari should run 15% faster than its own speed, got " + mahari.getAttributeValue(Attributes.MOVEMENT_SPEED));
        helper.assertTrue(Math.abs(plain.getAttributeValue(Attributes.MOVEMENT_SPEED) - plain.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)) < NEAR,
                "a camel of no breed runs at its own speed");

        Camel bikaneri = camel(helper, AnimalBreed.BIKANERI, new BlockPos(1, 1, 4));
        helper.assertTrue(Math.abs(bikaneri.getMaxHealth() - (bikaneri.getAttributeBaseValue(Attributes.MAX_HEALTH) + Breeds.BIKANERI_HEALTH)) < NEAR
                && Math.abs(bikaneri.getHealth() - bikaneri.getMaxHealth()) < NEAR, "a Bikaneri should have 4 hearts more health, healed");
        helper.assertTrue(Math.abs(bikaneri.getScale() - (1.0 + Breeds.BIKANERI_SIZE)) < NEAR, "a Bikaneri is a size bigger, got " + bikaneri.getScale());
        helper.assertTrue(Breeds.sickness(bikaneri) == Breeds.HARDY_SICKNESS, "and hardy");
        Breeds.setBreed(bikaneri, AnimalBreed.COMMON);
        helper.assertTrue(Math.abs(bikaneri.getScale() - 1.0) < NEAR
                        && Math.abs(bikaneri.getMaxHealth() - bikaneri.getAttributeBaseValue(Attributes.MAX_HEALTH)) < NEAR,
                "a camel that stops being a Bikaneri loses its size and extra health");
        cleanUp(helper);
    }

    // --- Turkeys

    @GameTest(template = "empty")
    public static void broadBreastedWhitesAreBigTableBirds(GameTestHelper helper) {
        TurkeyEntity white = turkey(helper, AnimalBreed.BROAD_BREASTED_WHITE, ANIMAL);
        helper.assertTrue(Math.abs(white.getScale() - (1.0 + Breeds.BROAD_BREASTED_SIZE)) < NEAR, "a Broad Breasted White is bigger");
        List<ItemStack> meat = drops(helper, white);
        helper.assertTrue(meat.size() == 1 && meat.getFirst().is(Turkeys.RAW_TURKEY.get()) && meat.getFirst().getCount() >= 1
                && meat.getFirst().getCount() <= 2, "a Broad Breasted White should give one or two more raw turkey, gave " + meat);
        TurkeyEntity burning = turkey(helper, AnimalBreed.BROAD_BREASTED_WHITE, ANIMAL);
        burning.setRemainingFireTicks(100);
        helper.assertTrue(drops(helper, burning).stream().anyMatch(stack -> stack.is(Turkeys.ROAST_TURKEY.get())),
                "a burning Broad Breasted White gives roast turkey");
        helper.assertTrue(drops(helper, turkey(helper, AnimalBreed.NARRAGANSETT, ANIMAL)).isEmpty(), "a Narragansett gives the usual meat");

        TurkeyEntity poult = turkey(helper, AnimalBreed.BROAD_BREASTED_WHITE, OTHER);
        TurkeyEntity plain = turkey(helper, AnimalBreed.COMMON, OTHER);
        for (TurkeyEntity young : List.of(poult, plain)) {
            young.setAge(AgeableMob.BABY_START_AGE);
            // On a tick when the breed's growth spurt comes round.
            young.tickCount = Breeds.GROWTH_INTERVAL - Math.floorMod(young.getId(), Breeds.GROWTH_INTERVAL);
            Breeds.onEntityTick(new EntityTickEvent.Post(young));
        }
        helper.assertValueEqual(poult.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "a Broad Breasted White poult grows an extra second");
        helper.assertValueEqual(plain.getAge(), AgeableMob.BABY_START_AGE, "a poult of no breed grows at the usual pace");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void narragansettsLayOftenAndRoyalPalmsShedFeathers(GameTestHelper helper) {
        TurkeyEntity narragansett = turkey(helper, AnimalBreed.NARRAGANSETT, ANIMAL);
        TurkeyEntity royalPalm = turkey(helper, AnimalBreed.ROYAL_PALM, OTHER);
        TurkeyEntity plain = turkey(helper, AnimalBreed.COMMON, OTHER);
        helper.assertValueEqual(Breeds.layingTime(narragansett, 24000), 16000, "a Narragansett lays half again as often");
        helper.assertValueEqual(Breeds.layingTime(plain, 24000), 24000, "a turkey of no breed lays at the usual pace");
        helper.assertValueEqual(Breeds.featherTime(royalPalm, 12000), 6000, "a Royal Palm drops feathers twice as often");
        helper.assertValueEqual(Breeds.featherTime(plain, 12000), 12000, "a turkey of no breed sheds at the usual pace");
        helper.assertTrue(Breeds.isCalm(royalPalm) && !Breeds.isCalm(narragansett), "a Royal Palm never minds a crowd");

        // Its next egg is sooner once it has laid.
        narragansett.eggTime = 1;
        royalPalm.featherTime = 1;
        narragansett.aiStep();
        royalPalm.aiStep();
        helper.assertTrue(narragansett.eggTime > 1 && narragansett.eggTime <= 16000, "a Narragansett's next egg comes sooner, in " + narragansett.eggTime);
        helper.assertTrue(royalPalm.featherTime > 1 && royalPalm.featherTime <= 6000, "a Royal Palm's next feather comes sooner, in " + royalPalm.featherTime);

        TurkeyEntity blackSpanish = turkey(helper, AnimalBreed.BLACK_SPANISH, ANIMAL);
        helper.assertTrue(Breeds.grazing(blackSpanish) == Breeds.HEREFORD_GRAZING && Breeds.grazing(plain) == 1.0F,
                "a Black Spanish fills up twice as fast grazing");
        helper.assertTrue(Breeds.sickness(blackSpanish) == Breeds.HARDY_SICKNESS && Breeds.sickness(plain) == 1.0, "and is hardy");
        cleanUp(helper);
    }

    // --- Helpers

    private static AlpacaEntity alpaca(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        AlpacaEntity alpaca = helper.spawnWithNoFreeWill(Alpacas.ENTITY.get(), pos);
        Breeds.setBreed(alpaca, breed);
        return alpaca;
    }

    private static Camel camel(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        Camel camel = helper.spawnWithNoFreeWill(EntityType.CAMEL, pos);
        Breeds.setBreed(camel, breed);
        return camel;
    }

    private static TurkeyEntity turkey(GameTestHelper helper, AnimalBreed breed, BlockPos pos) {
        TurkeyEntity turkey = helper.spawnWithNoFreeWill(Turkeys.ENTITY.get(), pos);
        Breeds.setBreed(turkey, breed);
        return turkey;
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
