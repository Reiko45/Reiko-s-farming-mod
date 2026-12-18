package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.goose.GooseEntity;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.peafowl.PeafowlEntity;
import io.github.reiko45.reikosfarming.quail.QuailCageBlock;
import io.github.reiko45.reikosfarming.quail.QuailCageBlockEntity;
import io.github.reiko45.reikosfarming.quail.QuailEntity;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.ratite.OstrichEntity;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Tests for the farm bird breeds: geese (Toulouse, Embden, Chinese, Pomeranian), guinea fowl (French, Vulturine, Crested), quail
 * (Jumbo, Tibetan, Bobwhite, King), peafowl (Spalding, Black-Shouldered, Cameo) and ostriches (African Black, Red-Necked,
 * Blue-Necked), and what each is good at. Every test removes its animals and drops before it ends.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmBirdBreedTests {
    private static final BlockPos ANIMAL = new BlockPos(1, 1, 1);
    private static final BlockPos OTHER = new BlockPos(3, 1, 3);
    private static final BlockPos CAGE = new BlockPos(2, 1, 1);
    private static final double NEAR = 0.0001;

    private FarmBirdBreedTests() {
    }

    @GameTest(template = "empty")
    public static void farmBirdsHaveBreedsOfTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GooseEntity goose = bird(helper, Geese.ENTITY.get(), AnimalBreed.COMMON, ANIMAL);
        helper.assertTrue(Breeds.breed(goose) == AnimalBreed.COMMON, "a goose that just joins the world is of no breed");
        helper.assertFalse(Breeds.setBreed(goose, AnimalBreed.LEGHORN), "a goose can't be a Leghorn");
        helper.assertFalse(Breeds.setBreed(goose, AnimalBreed.FRENCH), "a goose can't be a French guinea fowl");
        helper.assertTrue(Breeds.setBreed(goose, AnimalBreed.EMBDEN), "a goose can be an Embden");
        GuineaFowlEntity guinea = bird(helper, GuineaFowl.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertFalse(Breeds.setBreed(guinea, AnimalBreed.KING), "a guinea fowl can't be a King quail");
        helper.assertTrue(Breeds.setBreed(guinea, AnimalBreed.CRESTED), "a guinea fowl can be a Crested");
        QuailEntity quail = bird(helper, Quails.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertTrue(Breeds.setBreed(quail, AnimalBreed.BOBWHITE), "a quail can be a Bobwhite");
        PeafowlEntity peafowl = bird(helper, Peafowl.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertTrue(Breeds.setBreed(peafowl, AnimalBreed.CAMEO), "a peafowl can be a Cameo");
        OstrichEntity ostrich = bird(helper, Ratites.OSTRICH.get(), AnimalBreed.COMMON, OTHER);
        helper.assertFalse(Breeds.setBreed(ostrich, AnimalBreed.SPALDING), "an ostrich can't be a Spalding");
        helper.assertTrue(Breeds.setBreed(ostrich, AnimalBreed.RED_NECKED), "an ostrich can be a Red-Necked");
        helper.assertFalse(Breeds.setBreed(helper.spawnWithNoFreeWill(Ratites.EMU.get(), OTHER), AnimalBreed.AFRICAN_BLACK),
                "emus come in no breeds");

        // Ones from a spawn egg get a breed of their kind, or none.
        List<EntityType<? extends Animal>> types = List.of(Geese.ENTITY.get(), GuineaFowl.ENTITY.get(), Quails.ENTITY.get(),
                Peafowl.ENTITY.get(), Ratites.OSTRICH.get());
        List<AnimalBreed.Kind> kinds = List.of(AnimalBreed.Kind.GOOSE, AnimalBreed.Kind.GUINEA_FOWL, AnimalBreed.Kind.QUAIL,
                AnimalBreed.Kind.PEAFOWL, AnimalBreed.Kind.OSTRICH);
        for (int i = 0; i < 6; i++) {
            for (int k = 0; k < types.size(); k++) {
                Animal animal = types.get(k).create(level);
                animal.moveTo(helper.absoluteVec(OTHER.getCenter()));
                EventHooks.finalizeMobSpawn(animal, level, level.getCurrentDifficultyAt(animal.blockPosition()), MobSpawnType.SPAWN_EGG, null);
                AnimalBreed rolled = Breeds.breed(animal);
                helper.assertTrue(rolled == AnimalBreed.COMMON || rolled.kind() == kinds.get(k), "a " + kinds.get(k) + " can't be a " + rolled);
                animal.discard();
            }
        }

        // The breed is kept through a save, and the status goes by the breed's name and says what it's good at.
        Breeds.setBreed(quail, AnimalBreed.TIBETAN);
        QuailEntity loaded = Quails.ENTITY.get().create(level);
        loaded.load(quail.saveWithoutId(new CompoundTag()));
        helper.assertTrue(Breeds.breed(loaded) == AnimalBreed.TIBETAN, "the quail should load as a Tibetan");
        helper.assertTrue(Breeds.breedOf(quail.saveWithoutId(new CompoundTag())) == AnimalBreed.TIBETAN,
                "a quail's breed can be read from its saved data");
        helper.assertTrue(Breeds.displayName(goose).getContents() instanceof TranslatableContents name
                && name.getKey().equals("breed.reikosfarming.embden"), "it goes by its breed: " + Breeds.displayName(goose));
        if (Config.ANIMAL_CARE.get()) {
            helper.assertTrue(AnimalCare.reasons(guinea).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("breed.reikosfarming.crested.strength")), "the status should say what a Crested is good at");
        }
        cleanUp(helper);
    }

    // --- Geese

    @GameTest(template = "empty")
    public static void toulousesAreBigCalmTableGeeseAndEmbdensShedDown(GameTestHelper helper) {
        GooseEntity toulouse = bird(helper, Geese.ENTITY.get(), AnimalBreed.TOULOUSE, ANIMAL);
        helper.assertTrue(Math.abs(toulouse.getScale() - (1.0 + Breeds.TOULOUSE_SIZE)) < NEAR, "a Toulouse is a size bigger");
        helper.assertTrue(Breeds.isCalm(toulouse), "a Toulouse never minds a crowd");
        List<ItemStack> meat = drops(helper, toulouse);
        helper.assertTrue(meat.size() == 1 && meat.getFirst().is(Geese.RAW_GOOSE.get()) && meat.getFirst().getCount() >= 1
                && meat.getFirst().getCount() <= 2, "a Toulouse should give one or two more raw goose, gave " + meat);
        GooseEntity burning = bird(helper, Geese.ENTITY.get(), AnimalBreed.TOULOUSE, ANIMAL);
        burning.setRemainingFireTicks(100);
        helper.assertTrue(drops(helper, burning).stream().anyMatch(stack -> stack.is(Geese.ROAST_GOOSE.get())),
                "a burning Toulouse gives roast goose");

        GooseEntity embden = bird(helper, Geese.ENTITY.get(), AnimalBreed.EMBDEN, OTHER);
        GooseEntity plain = bird(helper, Geese.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertValueEqual(Breeds.featherTime(embden, 12000), 6000, "an Embden sheds its down twice as often");
        helper.assertValueEqual(Breeds.featherTime(plain, 12000), 12000, "a goose of no breed sheds at the usual pace");
        embden.downTime = 1;
        embden.aiStep();
        helper.assertTrue(embden.downTime > 1 && embden.downTime <= 6000, "an Embden's next down comes sooner, in " + embden.downTime);
        helper.assertTrue(drops(helper, embden).isEmpty(), "an Embden gives the usual meat");

        GooseEntity gosling = bird(helper, Geese.ENTITY.get(), AnimalBreed.EMBDEN, OTHER);
        GooseEntity plainGosling = bird(helper, Geese.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        for (GooseEntity young : List.of(gosling, plainGosling)) {
            young.setAge(AgeableMob.BABY_START_AGE);
            // On a tick when the breed's growth spurt comes round.
            young.tickCount = Breeds.GROWTH_INTERVAL - Math.floorMod(young.getId(), Breeds.GROWTH_INTERVAL);
            Breeds.onEntityTick(new EntityTickEvent.Post(young));
        }
        helper.assertValueEqual(gosling.getAge(), AgeableMob.BABY_START_AGE + Breeds.GROWTH_INTERVAL, "an Embden gosling grows an extra second");
        helper.assertValueEqual(plainGosling.getAge(), AgeableMob.BABY_START_AGE, "a gosling of no breed grows at the usual pace");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void chineseGeeseLayOftenAndGuardFurtherAndPomeraniansGraze(GameTestHelper helper) {
        GooseEntity chinese = bird(helper, Geese.ENTITY.get(), AnimalBreed.CHINESE, ANIMAL);
        GooseEntity plain = bird(helper, Geese.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertValueEqual(Breeds.layingTime(chinese, 24000), 16000, "a Chinese goose lays half again as often");
        chinese.eggTime = 1;
        chinese.aiStep();
        helper.assertTrue(chinese.eggTime > 1 && chinese.eggTime <= 16000, "a Chinese goose's next egg comes sooner, in " + chinese.eggTime);
        int radius = Config.GOOSE_GUARD_RADIUS.get();
        helper.assertTrue(Math.abs(Geese.guardRadius(chinese) - radius * Breeds.CHINESE_GUARD) < NEAR, "a Chinese goose guards half again as far");
        helper.assertTrue(Math.abs(Geese.guardRadius(plain) - radius) < NEAR, "a goose of no breed guards gooseGuardRadius round");

        GooseEntity pomeranian = bird(helper, Geese.ENTITY.get(), AnimalBreed.POMERANIAN, OTHER);
        helper.assertTrue(Breeds.grazing(pomeranian) == Breeds.HEREFORD_GRAZING && Breeds.grazing(plain) == 1.0F,
                "a Pomeranian fills up twice as fast grazing");
        helper.assertTrue(Breeds.sickness(pomeranian) == Breeds.HARDY_SICKNESS && Breeds.sickness(plain) == 1.0, "and is hardy");
        cleanUp(helper);
    }

    // --- Guinea fowl

    /** In a batch of its own, so no other test's guinea fowl are near enough to keep the ticks off. */
    @GameTest(template = "empty", batch = "guinea_breed_reach")
    public static void frenchGuineaFowlAreBigAndVulturinesWatchAndCrestedsForageFurther(GameTestHelper helper) {
        GuineaFowlEntity french = bird(helper, GuineaFowl.ENTITY.get(), AnimalBreed.FRENCH, ANIMAL);
        helper.assertTrue(Math.abs(french.getScale() - (1.0 + Breeds.FRENCH_SIZE)) < NEAR, "a French guinea fowl is a size bigger");
        List<ItemStack> meat = drops(helper, french);
        helper.assertTrue(meat.size() == 1 && meat.getFirst().is(GuineaFowl.RAW_GUINEA_FOWL.get()),
                "a French guinea fowl should give more raw guinea fowl, gave " + meat);
        helper.assertTrue(Breeds.growsFast(AnimalBreed.FRENCH), "and its keets grow up fast");

        GuineaFowlEntity vulturine = bird(helper, GuineaFowl.ENTITY.get(), AnimalBreed.VULTURINE, ANIMAL);
        GuineaFowlEntity plain = bird(helper, GuineaFowl.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        helper.assertTrue(Math.abs(vulturine.watchRadius() - GuineaFowl.alarmRadius() * Breeds.VULTURINE_WATCH) < NEAR,
                "a Vulturine sees trouble half again as far off, got " + vulturine.watchRadius());
        helper.assertTrue(Math.abs(plain.watchRadius() - GuineaFowl.alarmRadius()) < NEAR, "a guinea fowl of no breed sees guineaAlarmRadius off");

        // A Crested keeps the ticks off twice as wide a ring: a spot one and a half times guineaForageRadius off is guarded by it,
        // and not by a guinea fowl of no breed.
        plain.discard();
        vulturine.discard();
        GuineaFowlEntity crested = bird(helper, GuineaFowl.ENTITY.get(), AnimalBreed.CRESTED, ANIMAL);
        helper.assertTrue(Math.abs(crested.forageRadius() - GuineaFowl.forageRadius() * Breeds.CRESTED_FORAGE) < NEAR,
                "a Crested forages twice as far afield");
        BlockPos far = BlockPos.containing(crested.position().add(GuineaFowl.forageRadius() * 1.5, 0.0, 0.0));
        ServerLevel level = helper.getLevel();
        helper.assertTrue(Ticks.guarded(level, far), "a Crested keeps the ticks off further round");
        Breeds.setBreed(crested, AnimalBreed.COMMON);
        helper.assertFalse(Ticks.guarded(level, far), "a guinea fowl of no breed doesn't reach so far");
        cleanUp(helper);
    }

    // --- Quail

    @GameTest(template = "empty")
    public static void jumbosAreBigKingsAreTinyAndTameAndBobwhitesGraze(GameTestHelper helper) {
        QuailEntity jumbo = bird(helper, Quails.ENTITY.get(), AnimalBreed.JUMBO, ANIMAL);
        helper.assertTrue(Math.abs(jumbo.getScale() - (1.0 + Breeds.JUMBO_SIZE)) < NEAR, "a Jumbo is a size bigger");
        List<ItemStack> meat = drops(helper, jumbo);
        helper.assertTrue(meat.size() == 1 && meat.getFirst().is(Quails.RAW_QUAIL.get()) && meat.getFirst().getCount() == 1,
                "a Jumbo should give one more raw quail, gave " + meat);

        QuailEntity king = bird(helper, Quails.ENTITY.get(), AnimalBreed.KING, ANIMAL);
        QuailEntity wild = bird(helper, Quails.ENTITY.get(), AnimalBreed.COMMON, OTHER);
        king.setTame(false);
        wild.setTame(false);
        helper.assertTrue(king.isTame() && !wild.isTame(), "a wild King quail is never shy, where another wild quail is");
        helper.assertTrue(Math.abs(king.getScale() - (1.0 + Breeds.KING_SIZE)) < NEAR, "a King quail is smaller, got " + king.getScale());
        helper.assertTrue(Breeds.isCalm(king) && !Breeds.isCalm(wild), "and never minds a crowd");

        QuailEntity bobwhite = bird(helper, Quails.ENTITY.get(), AnimalBreed.BOBWHITE, OTHER);
        helper.assertTrue(Breeds.grazing(bobwhite) == Breeds.HEREFORD_GRAZING && Breeds.sickness(bobwhite) == Breeds.HARDY_SICKNESS,
                "a Bobwhite is a hardy forager");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void tibetanQuailLayOftenInACageToo(GameTestHelper helper) {
        QuailEntity tibetan = bird(helper, Quails.ENTITY.get(), AnimalBreed.TIBETAN, ANIMAL);
        helper.assertValueEqual(Breeds.layingTime(tibetan, 6000), 4000, "a Tibetan lays half again as often");
        tibetan.eggTime = 1;
        tibetan.aiStep();
        int longest = 2 * Config.QUAIL_EGG_TIME.get();
        helper.assertTrue(tibetan.eggTime > 1 && tibetan.eggTime <= longest * 2 / 3, "a Tibetan's next egg comes sooner, in " + tibetan.eggTime);

        helper.setBlock(CAGE, Quails.QUAIL_CAGE.get().defaultBlockState().setValue(QuailCageBlock.FACING, Direction.NORTH));
        QuailCageBlockEntity cage = helper.getBlockEntity(CAGE);
        cage.addQuail(tibetan.saveWithoutId(new CompoundTag()));
        tibetan.discard();
        helper.assertTrue(cage.shown().size() == 1 && cage.shown().getFirst().breed() == AnimalBreed.TIBETAN,
                "the cage shows its Tibetan as one");
        cage.getItemHandler().insertItem(0, new ItemStack(Items.MELON_SEEDS, 8), false);
        cage.readyToLay();
        helper.assertValueEqual(cage.tend(helper.getLevel(), QuailCageBlockEntity.TICK_INTERVAL), 1, "the Tibetan lays in the cage");
        CompoundTag out = cage.takeQuail();
        helper.assertTrue(out != null && Breeds.breedOf(out) == AnimalBreed.TIBETAN, "and comes out of it a Tibetan");
        int next = out.getInt("EggLayTime");
        helper.assertTrue(next > 0 && next <= longest * 2 / 3, "its next egg in the cage comes sooner too, in " + next);
        cleanUp(helper);
    }

    // --- Peafowl

    @GameTest(template = "empty")
    public static void spaldingsAreBigAndBlackShoulderedsDropFeathers(GameTestHelper helper) {
        PeafowlEntity spalding = bird(helper, Peafowl.ENTITY.get(), AnimalBreed.SPALDING, ANIMAL);
        helper.assertTrue(Math.abs(spalding.getScale() - (1.0 + Breeds.SPALDING_SIZE)) < NEAR, "a Spalding is a size bigger");
        helper.assertTrue(Breeds.sickness(spalding) == Breeds.HARDY_SICKNESS, "and hardy");
        spalding.setMale(true);
        spalding.setVariant(PeafowlEntity.Variant.WHITE);
        helper.assertTrue(spalding.featherItem() == Peafowl.PEACOCK_FEATHER.get(), "a Spalding born white still drops coloured feathers");
        Breeds.setBreed(spalding, AnimalBreed.COMMON);
        helper.assertTrue(spalding.featherItem() == Peafowl.WHITE_PEACOCK_FEATHER.get(), "a white peacock of no breed drops white ones");

        PeafowlEntity blackShouldered = bird(helper, Peafowl.ENTITY.get(), AnimalBreed.BLACK_SHOULDERED, OTHER);
        helper.assertValueEqual(Breeds.featherTime(blackShouldered, 12000), 6000, "a Black-Shouldered drops feathers twice as often");
        blackShouldered.featherTime = 1;
        blackShouldered.aiStep();
        helper.assertTrue(blackShouldered.featherTime > 1 && blackShouldered.featherTime <= Peafowl.featherTime(),
                "its next feather comes sooner, in " + blackShouldered.featherTime);
        PeafowlEntity cameo = bird(helper, Peafowl.ENTITY.get(), AnimalBreed.CAMEO, OTHER);
        helper.assertTrue(Breeds.isCalm(cameo) && Breeds.growsFast(AnimalBreed.CAMEO), "a Cameo is calm, and its chicks grow up fast");
        cleanUp(helper);
    }

    // --- Ostriches

    @GameTest(template = "empty")
    public static void ostrichBreedsShedKickAndLay(GameTestHelper helper) {
        OstrichEntity africanBlack = bird(helper, Ratites.OSTRICH.get(), AnimalBreed.AFRICAN_BLACK, ANIMAL);
        helper.assertValueEqual(Breeds.featherTime(africanBlack, 24000), 12000, "an African Black sheds plumes twice as often");
        helper.assertTrue(Breeds.isCalm(africanBlack), "and is calm");

        OstrichEntity redNecked = bird(helper, Ratites.OSTRICH.get(), AnimalBreed.RED_NECKED, OTHER);
        helper.assertTrue(Math.abs(redNecked.getMaxHealth() - (redNecked.getAttributeBaseValue(Attributes.MAX_HEALTH) + Breeds.RED_NECKED_HEALTH)) < NEAR
                && Math.abs(redNecked.getHealth() - redNecked.getMaxHealth()) < NEAR, "a Red-Necked should have 4 hearts more health, healed");
        helper.assertTrue(Math.abs(redNecked.getAttributeValue(Attributes.ATTACK_DAMAGE)
                        - redNecked.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * (1.0 + Breeds.RED_NECKED_KICK)) < NEAR,
                "a Red-Necked kicks half again as hard");
        helper.assertTrue(Math.abs(redNecked.getScale() - (1.0 + Breeds.RED_NECKED_SIZE)) < NEAR, "and is a size bigger");
        Breeds.setBreed(redNecked, AnimalBreed.COMMON);
        helper.assertTrue(Math.abs(redNecked.getAttributeValue(Attributes.ATTACK_DAMAGE) - redNecked.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)) < NEAR
                && Math.abs(redNecked.getMaxHealth() - redNecked.getAttributeBaseValue(Attributes.MAX_HEALTH)) < NEAR,
                "an ostrich that stops being a Red-Necked loses its kick and health");

        OstrichEntity blueNecked = bird(helper, Ratites.OSTRICH.get(), AnimalBreed.BLUE_NECKED, OTHER);
        blueNecked.setHen(true);
        helper.assertValueEqual(Breeds.layingTime(blueNecked, 24000), 16000, "a Blue-Necked hen lays half again as often");
        blueNecked.eggTime = 1;
        int before = blueNecked.eggTime;
        blueNecked.aiStep();
        helper.assertTrue(blueNecked.eggTime > before, "she lays, and waits again");
        cleanUp(helper);
    }

    // --- Helpers

    private static <T extends Animal> T bird(GameTestHelper helper, EntityType<T> type, AnimalBreed breed, BlockPos pos) {
        T bird = helper.spawnWithNoFreeWill(type, pos);
        Breeds.setBreed(bird, breed);
        return bird;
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
