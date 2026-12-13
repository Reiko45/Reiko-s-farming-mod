package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.turkey.TurkeyEntity;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for turkeys: eggs in the Nesting Box, feathers, what animal care does to both, poults from the Incubator and
 * from breeding, the strut, where they live, and their goods in recipes (HarvestCraft's too: it has no turkey of its
 * own, so the turkey joins the tags its recipes ask for).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TurkeyTests {
    private static final BlockPos BOX = new BlockPos(3, 1, 3);
    private static final BlockPos TURKEY = new BlockPos(1, 1, 1);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);

    private TurkeyTests() {
    }

    // --- Eggs and feathers

    @GameTest(template = "empty")
    public static void aTurkeyLaysInTheNestingBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(BOX);
        TurkeyEntity turkey = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        turkey.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() >= 1, "the turkey's egg should be in the Nesting Box");
            helper.assertTrue(box.contents().stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> stack.is(Turkeys.TURKEY_EGG.get())), "it should be a turkey egg");
            helper.assertTrue(loose(helper, Turkeys.TURKEY_EGG.get()).isEmpty(), "no egg should be lying on the ground");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aTurkeyDropsAFeatherNowAndThen(GameTestHelper helper) {
        TurkeyEntity turkey = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        turkey.featherTime = 1;
        helper.succeedWhen(() -> {
            helper.assertFalse(loose(helper, Items.FEATHER).isEmpty(), "the turkey should drop a feather");
            helper.assertTrue(turkey.featherTime > 1, "and its next feather should be a while off");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aPoultLaysAndShedsNothing(GameTestHelper helper) {
        TurkeyEntity poult = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        poult.setBaby(true);
        poult.eggTime = 1;
        poult.featherTime = 1;
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(loose(helper, Turkeys.TURKEY_EGG.get()).isEmpty() && loose(helper, Items.FEATHER).isEmpty(),
                    "a poult is too young to lay or shed");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSickTurkeyGivesNothingAndAHappyOneGivesMore(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        TurkeyEntity turkey = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        helper.assertTrue(AnimalCare.isCaredFor(turkey), "turkeys should be farm animals that animal care looks after");
        AnimalCare.setSick(turkey, true);
        helper.assertTrue(turkey.layEgg() == 0, "a sick turkey shouldn't lay");
        helper.assertTrue(turkey.dropFeathers() == 0, "a sick turkey shouldn't drop feathers");
        AnimalCare.setSick(turkey, false);
        AnimalCare.setFullness(turkey, 90.0F);
        AnimalCare.setMood(turkey, 95.0F);
        helper.assertTrue(turkey.layEgg() == 2, "a very happy, well-fed turkey should lay two eggs");
        helper.assertTrue(turkey.dropFeathers() == 2, "and drop two feathers");
        int feathers = loose(helper, Items.FEATHER).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(feathers == 2, "the feathers should drop on the ground, dropped " + feathers);
        cleanUp(helper);
        helper.succeed();
    }

    // --- Poults

    @GameTest(template = "empty")
    public static void aTurkeyEggHatchesIntoAPoult(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Turkeys.TURKEY_EGG.get());
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == Turkeys.ENTITY.get(), "a turkey egg should hatch into a turkey");
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR);
        helper.assertTrue(incubator.add(egg), "a turkey egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "the egg should hatch once it has been warmed long enough");
        List<TurkeyEntity> poults = helper.getLevel().getEntitiesOfClass(TurkeyEntity.class, helper.getBounds());
        helper.assertTrue(poults.size() == 1 && poults.getFirst().isBaby(), "a poult should have hatched, found " + poults);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poultsTakeAfterAParent(GameTestHelper helper) {
        TurkeyEntity bronze = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        TurkeyEntity red = helper.spawn(Turkeys.ENTITY.get(), TURKEY.east());
        bronze.setVariant(TurkeyEntity.Variant.BRONZE);
        red.setVariant(TurkeyEntity.Variant.RED);
        helper.assertTrue(bronze.isFood(new ItemStack(Items.WHEAT_SEEDS)), "turkeys should eat seeds");
        helper.assertTrue(bronze.isFood(new ItemStack(CornDrying.CORN_KERNELS.get())), "turkeys should eat corn kernels");
        helper.assertFalse(bronze.isFood(new ItemStack(Items.WHEAT)), "turkeys shouldn't eat wheat");
        Set<TurkeyEntity.Variant> seen = EnumSet.noneOf(TurkeyEntity.Variant.class);
        for (int i = 0; i < 40; i++) {
            TurkeyEntity poult = (TurkeyEntity) bronze.getBreedOffspring(helper.getLevel(), red);
            helper.assertTrue(poult != null, "two turkeys should have a poult");
            seen.add(poult.getVariant());
        }
        helper.assertTrue(Set.of(TurkeyEntity.Variant.BRONZE, TurkeyEntity.Variant.RED, TurkeyEntity.Variant.WHITE).containsAll(seen),
                "a poult should look like a parent (or now and then come out white), not " + seen);
        helper.assertTrue(seen.contains(TurkeyEntity.Variant.BRONZE) && seen.contains(TurkeyEntity.Variant.RED),
                "poults should take after either parent, saw " + seen);
        cleanUp(helper);
        helper.succeed();
    }

    // --- The strut

    @GameTest(template = "empty")
    public static void aStruttingTurkeyFansItsTail(GameTestHelper helper) {
        TurkeyEntity turkey = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        turkey.setNoAi(true); // so it doesn't start a strut of its own in between
        helper.assertTrue(turkey.fanAmount(1.0F) == 0.0F, "a turkey starts with its tail folded");
        turkey.setStrutting(true);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(turkey.fanAmount(1.0F) == 1.0F, "a strutting turkey should have its tail fanned out, it's at "
                    + turkey.fanAmount(1.0F));
            turkey.setStrutting(false);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(turkey.fanAmount(1.0F) == 0.0F, "the tail should fold again after the strut");
                cleanUp(helper);
                helper.succeed();
            });
        });
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void turkeysLiveInWoodsAndMeadows(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.FOREST, Biomes.MEADOW, Biomes.PLAINS, Biomes.BIRCH_FOREST)) {
            var biome = biomes.getHolderOrThrow(key);
            helper.assertTrue(biome.is(Turkeys.SPAWNS_IN), key.location() + " should be in the turkey biome tag");
            helper.assertTrue(spawnsTurkeys(biome.value()), "turkeys should spawn in " + key.location());
        }
        helper.assertFalse(spawnsTurkeys(biomes.getOrThrow(Biomes.DESERT)), "turkeys shouldn't spawn in the desert");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ReikosFarming.id("turkey_spawns")), "the spawn biome modifier should load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turkeysAreFarmAnimals(GameTestHelper helper) {
        var type = Turkeys.ENTITY.get();
        helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed turkeys");
        helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd turkeys back to their pen");
        helper.assertTrue(type.is(Composting.MAKES_MANURE), "turkeys should leave manure in a barn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTurkeyDropsFeathersAndMeat(GameTestHelper helper) {
        TurkeyEntity turkey = helper.spawn(Turkeys.ENTITY.get(), TURKEY);
        turkey.kill();
        int feathers = loose(helper, Items.FEATHER).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        int meat = loose(helper, Turkeys.RAW_TURKEY.get()).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(feathers >= 1 && feathers <= 4, "a turkey should drop 1 to 3 feathers, dropped " + feathers);
        helper.assertTrue(meat >= 1, "a turkey should drop raw turkey, dropped " + meat);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turkeyGoodsWorkInRecipes(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Turkeys.TURKEY_EGG.get());
        helper.assertTrue(egg.is(Tags.Items.EGGS), "turkey eggs should be in c:eggs");
        helper.assertTrue(egg.is(itemTag("c", "egg")), "turkey eggs should be in c:egg, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Turkeys.RAW_TURKEY.get()).is(Tags.Items.FOODS_RAW_MEAT), "raw turkey should be raw meat");
        helper.assertTrue(new ItemStack(Turkeys.RAW_TURKEY.get()).is(itemTag("c", "rawmeats")),
                "raw turkey should be in c:rawmeats, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Turkeys.ROAST_TURKEY.get()).is(Tags.Items.FOODS_COOKED_MEAT), "roast turkey should be cooked meat");
        helper.assertTrue(new ItemStack(Turkeys.TURKEY_DINNER.get()).is(Tags.Items.FOODS), "a Turkey Dinner should be food");
        assertRoasts(helper, RecipeType.SMELTING);
        assertRoasts(helper, RecipeType.SMOKING);
        assertRoasts(helper, RecipeType.CAMPFIRE_COOKING);
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("cake_from_turkey_egg", "turkey_dinner")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        helper.succeed();
    }

    // --- Helpers

    private static <T extends AbstractCookingRecipe> void assertRoasts(GameTestHelper helper, RecipeType<T> type) {
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Turkeys.RAW_TURKEY.get())), level);
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(level.registryAccess()).is(Turkeys.ROAST_TURKEY.get()),
                "raw turkey should roast into Roast Turkey in a " + type);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static boolean spawnsTurkeys(Biome biome) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == Turkeys.ENTITY.get()) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemEntity> loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(item));
    }

    /** Removes the test's turkeys and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(TurkeyEntity.class, helper.getBounds().inflate(1)).forEach(TurkeyEntity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).forEach(ItemEntity::discard);
    }
}
