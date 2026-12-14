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
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.goose.GooseEntity;
import io.github.reiko45.reikosfarming.tags.ModTags;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for geese: eggs in the Nesting Box, down, what animal care does to both, goslings, and guarding: honking at a monster
 * (which glows), running at it and pecking it off, standing off from a creeper, and foxes keeping clear. The guarding tests use
 * the big field and a batch of their own, so a goose doesn't see the monsters of the test next door.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GeeseTests {
    private static final String FIELD = "golem_field";
    private static final String GUARD_BATCH = "geese_guard";
    private static final BlockPos BOX = new BlockPos(3, 1, 3);
    private static final BlockPos GOOSE = new BlockPos(1, 1, 1);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);

    private GeeseTests() {
    }

    // --- Eggs and down

    @GameTest(template = "empty")
    public static void aGooseLaysInTheNestingBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(BOX);
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), GOOSE);
        goose.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() >= 1, "the goose's egg should be in the Nesting Box");
            helper.assertTrue(box.contents().stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> stack.is(Geese.GOOSE_EGG.get())),
                    "it should be a goose egg");
            helper.assertTrue(loose(helper, Geese.GOOSE_EGG.get()).isEmpty(), "no egg should be lying on the ground");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aGooseShedsDownNowAndThen(GameTestHelper helper) {
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), GOOSE);
        goose.downTime = 1;
        helper.succeedWhen(() -> {
            helper.assertFalse(loose(helper, Geese.GOOSE_DOWN.get()).isEmpty(), "the goose should shed a tuft of down");
            helper.assertTrue(goose.downTime > 1, "and its next should be a while off");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aGoslingLaysAndShedsNothing(GameTestHelper helper) {
        GooseEntity gosling = helper.spawn(Geese.ENTITY.get(), GOOSE);
        gosling.setBaby(true);
        gosling.eggTime = 1;
        gosling.downTime = 1;
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(loose(helper, Geese.GOOSE_EGG.get()).isEmpty() && loose(helper, Geese.GOOSE_DOWN.get()).isEmpty(),
                    "a gosling is too young to lay or shed down");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSickGooseGivesNothingAndAHappyOneGivesMore(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), GOOSE);
        helper.assertTrue(AnimalCare.isCaredFor(goose), "geese should be farm animals that animal care looks after");
        AnimalCare.setSick(goose, true);
        helper.assertTrue(goose.layEgg() == 0, "a sick goose shouldn't lay");
        helper.assertTrue(goose.shedDown() == 0, "a sick goose shouldn't shed down");
        AnimalCare.setSick(goose, false);
        AnimalCare.setFullness(goose, 90.0F);
        AnimalCare.setMood(goose, 95.0F);
        helper.assertTrue(goose.layEgg() == 2, "a very happy, well-fed goose should lay two eggs");
        helper.assertTrue(goose.shedDown() == 2, "and shed two tufts of down");
        int down = loose(helper, Geese.GOOSE_DOWN.get()).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(down == 2, "the down should drop on the ground, dropped " + down);
        cleanUp(helper);
        helper.succeed();
    }

    // --- Goslings

    @GameTest(template = "empty")
    public static void aGooseEggHatchesIntoAGosling(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Geese.GOOSE_EGG.get());
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == Geese.ENTITY.get(), "a goose egg should hatch into a goose");
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR);
        helper.assertTrue(incubator.add(egg), "a goose egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "the egg should hatch once it has been warmed long enough");
        List<GooseEntity> goslings = helper.getLevel().getEntitiesOfClass(GooseEntity.class, helper.getBounds());
        helper.assertTrue(goslings.size() == 1 && goslings.getFirst().isBaby(), "a gosling should have hatched, found " + goslings);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void goslingsTakeAfterAParent(GameTestHelper helper) {
        GooseEntity grey = helper.spawn(Geese.ENTITY.get(), GOOSE);
        GooseEntity brown = helper.spawn(Geese.ENTITY.get(), GOOSE.east());
        grey.setVariant(GooseEntity.Variant.GREY);
        brown.setVariant(GooseEntity.Variant.BROWN);
        helper.assertTrue(grey.isFood(new ItemStack(Items.WHEAT)), "geese should eat wheat");
        helper.assertTrue(grey.isFood(new ItemStack(Items.WHEAT_SEEDS)), "geese should eat seeds");
        helper.assertTrue(grey.isFood(new ItemStack(CornDrying.CORN_KERNELS.get())), "geese should eat corn kernels");
        helper.assertFalse(grey.isFood(new ItemStack(Items.CARROT)), "geese shouldn't eat carrots");
        Set<GooseEntity.Variant> seen = EnumSet.noneOf(GooseEntity.Variant.class);
        for (int i = 0; i < 40; i++) {
            GooseEntity gosling = (GooseEntity) grey.getBreedOffspring(helper.getLevel(), brown);
            helper.assertTrue(gosling != null, "two geese should have a gosling");
            seen.add(gosling.getVariant());
        }
        helper.assertTrue(seen.equals(EnumSet.of(GooseEntity.Variant.GREY, GooseEntity.Variant.BROWN)),
                "goslings should take after either parent, saw " + seen);
        cleanUp(helper);
        helper.succeed();
    }

    // --- Guarding

    @GameTest(template = FIELD, batch = GUARD_BATCH, timeoutTicks = 300)
    public static void aGooseHonksAtAMonsterAndPecksItAway(GameTestHelper helper) {
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), new BlockPos(4, 1, 7));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 7));
        helper.succeedWhen(() -> {
            helper.assertTrue(goose.lastAlarm() != Long.MIN_VALUE, "the goose should honk the alarm at the husk");
            helper.assertTrue(husk.hasEffect(MobEffects.GLOWING), "the husk should glow, so it can be seen through walls");
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the goose should run at the husk and peck it");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aPeckHurtsAndPushesBack(GameTestHelper helper) {
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), new BlockPos(1, 1, 2));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        husk.setDeltaMovement(0.0, 0.0, 0.0);
        helper.assertTrue(goose.peckAt(husk), "a peck should get through");
        helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "a peck should hurt");
        helper.assertTrue(husk.getDeltaMovement().x > 0.3, "and shove the husk back, away from the goose, got " + husk.getDeltaMovement());
        helper.assertTrue(goose.peckAmount(0.5F) > 0.0F, "the goose darts its neck out");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = FIELD, batch = GUARD_BATCH, timeoutTicks = 200)
    public static void aGooseOnlyHonksAtACreeper(GameTestHelper helper) {
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), new BlockPos(3, 1, 7));
        Creeper creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(9, 1, 7));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(goose.lastAlarm() != Long.MIN_VALUE, "the goose should honk at the creeper");
            helper.assertTrue(creeper.hasEffect(MobEffects.GLOWING), "and the creeper should glow");
            helper.assertTrue(creeper.getHealth() == creeper.getMaxHealth(), "but the goose shouldn't go near enough to peck it");
            helper.assertTrue(goose.distanceTo(creeper) > 3.0F, "it should keep its distance, it's " + goose.distanceTo(creeper) + " away");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = FIELD, batch = GUARD_BATCH, timeoutTicks = 200)
    public static void goslingsDontGuard(GameTestHelper helper) {
        GooseEntity gosling = helper.spawn(Geese.ENTITY.get(), new BlockPos(5, 1, 7));
        gosling.setBaby(true);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 7));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(gosling.lastAlarm() == Long.MIN_VALUE, "a gosling is too small to raise the alarm");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "or peck anything");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void geeseSeeOffMonstersFoxesAndWildWolvesOnly(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        Fox fox = helper.spawnWithNoFreeWill(EntityType.FOX, new BlockPos(2, 1, 1));
        Wolf wild = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 1));
        Wolf pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 3));
        pet.setTame(true, false);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 3));
        GooseEntity other = helper.spawn(Geese.ENTITY.get(), new BlockPos(2, 1, 3));
        helper.assertTrue(Geese.isIntruderKind(husk), "monsters are seen off");
        helper.assertTrue(Geese.isIntruderKind(fox), "foxes are seen off");
        helper.assertTrue(Geese.isIntruderKind(wild), "wild wolves are seen off");
        helper.assertFalse(Geese.isIntruderKind(pet), "but not someone's dog");
        helper.assertFalse(Geese.isIntruderKind(cow), "nor the other farm animals");
        helper.assertFalse(Geese.isIntruderKind(other), "nor other geese");
        helper.assertFalse(Geese.isIntruderKind(player), "nor players");
        helper.assertTrue(Geese.keepsClearOf(helper.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(4, 1, 4))),
                "a goose won't peck a creeper");
        helper.assertFalse(Geese.keepsClearOf(husk), "but will a husk");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foxesAndWildWolvesKeepClearOfGeese(GameTestHelper helper) {
        Fox fox = helper.spawn(EntityType.FOX, new BlockPos(1, 1, 1));
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(3, 1, 1));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 1, 3));
        helper.assertTrue(Geese.isWaryOfGeese(fox), "a fox should learn to keep away from geese");
        helper.assertTrue(Geese.isWaryOfGeese(wolf), "and so should a wolf");
        helper.assertFalse(Geese.isWaryOfGeese(cow), "but a cow needn't");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void geeseLiveByRiversAndInMeadows(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.RIVER, Biomes.PLAINS, Biomes.MEADOW, Biomes.SWAMP)) {
            var biome = biomes.getHolderOrThrow(key);
            helper.assertTrue(biome.is(Geese.SPAWNS_IN), key.location() + " should be in the goose biome tag");
            helper.assertTrue(spawnsGeese(biome.value()), "geese should spawn in " + key.location());
        }
        helper.assertFalse(spawnsGeese(biomes.getOrThrow(Biomes.DESERT)), "geese shouldn't spawn in the desert");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ReikosFarming.id("goose_spawns")), "the spawn biome modifier should load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void geeseAreFarmAnimals(GameTestHelper helper) {
        var type = Geese.ENTITY.get();
        helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed geese");
        helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd geese back to their pen");
        helper.assertTrue(type.is(Composting.MAKES_MANURE), "geese should leave manure in a barn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aGooseDropsDownAndMeat(GameTestHelper helper) {
        GooseEntity goose = helper.spawn(Geese.ENTITY.get(), GOOSE);
        goose.kill();
        int down = loose(helper, Geese.GOOSE_DOWN.get()).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        int meat = loose(helper, Geese.RAW_GOOSE.get()).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(down >= 1, "a goose should drop down, dropped " + down);
        helper.assertTrue(meat >= 1, "a goose should drop raw goose, dropped " + meat);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gooseGoodsWorkInRecipes(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Geese.GOOSE_EGG.get());
        helper.assertTrue(egg.is(Tags.Items.EGGS), "goose eggs should be in c:eggs");
        helper.assertTrue(egg.is(itemTag("c", "egg")), "goose eggs should be in c:egg, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Geese.RAW_GOOSE.get()).is(Tags.Items.FOODS_RAW_MEAT), "raw goose should be raw meat");
        helper.assertTrue(new ItemStack(Geese.RAW_GOOSE.get()).is(itemTag("c", "rawmeats")),
                "raw goose should be in c:rawmeats, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Geese.ROAST_GOOSE.get()).is(Tags.Items.FOODS_COOKED_MEAT), "roast goose should be cooked meat");
        helper.assertTrue(new ItemStack(Geese.GOOSE_DOWN.get()).is(Geese.DOWN), "goose down should be down, for the Sewing Table");
        assertRoasts(helper, RecipeType.SMELTING);
        assertRoasts(helper, RecipeType.SMOKING);
        assertRoasts(helper, RecipeType.CAMPFIRE_COOKING);
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("cake_from_goose_egg")).isPresent(),
                "a cake should bake with a goose egg");
        helper.succeed();
    }

    // --- Helpers

    private static <T extends AbstractCookingRecipe> void assertRoasts(GameTestHelper helper, RecipeType<T> type) {
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Geese.RAW_GOOSE.get())), level);
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(level.registryAccess()).is(Geese.ROAST_GOOSE.get()),
                "raw goose should roast into Roast Goose in a " + type);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static boolean spawnsGeese(Biome biome) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == Geese.ENTITY.get()) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemEntity> loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(item));
    }

    /** Removes the test's animals, monsters and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        AABB area = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Mob.class, area).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
