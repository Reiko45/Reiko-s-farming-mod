package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.duck.DuckHouseBlock;
import io.github.reiko45.reikosfarming.duck.DuckHouseBlockEntity;
import io.github.reiko45.reikosfarming.duck.Ducks;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for ducks: laying in a Duck House after a swim, the house itself, ducklings from the Incubator, and ducks
 * eating bugs off crops. The bug test runs on a yard of its own, in a batch of its own, so the duck can't wander into
 * other tests' crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DuckTests {
    private static final String YARD = "dog_yard";
    private static final String BATCH = "ducks";
    private static final int YARD_SIZE = 25;
    private static final BlockPos HOUSE = new BlockPos(3, 1, 3);
    private static final BlockPos DUCK = new BlockPos(1, 1, 1);
    private static final BlockPos POND = new BlockPos(2, 1, 2);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);

    private DuckTests() {
    }

    // --- Eggs

    @GameTest(template = "empty")
    public static void duckLaysInTheDuckHouseAfterASwim(GameTestHelper helper) {
        DuckHouseBlockEntity house = placeHouse(helper);
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), DUCK);
        duck.setLastSwim(helper.getLevel().getGameTime());
        duck.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(house.eggCount() == 1, "the duck's egg should be in the Duck House, it holds " + house.eggCount());
            helper.assertTrue(house.contents().stream().allMatch(stack -> stack.is(Ducks.DUCK_EGG.get())), "it should be a duck egg");
            helper.assertTrue(looseEggs(helper).isEmpty(), "no egg should be lying on the ground");
            helper.assertTrue(helper.getBlockState(HOUSE).getValue(DuckHouseBlock.EGGS) == 1, "the house should show one egg");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aDuckLaysOnlyAfterASwimToday(GameTestHelper helper) {
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), DUCK);
        long now = helper.getLevel().getGameTime();
        duck.setLastSwim(now - DuckEntity.SWIM_MEMORY - 10);
        helper.assertFalse(duck.hadASwimToday(), "a duck that last swam yesterday hasn't had its swim today");
        helper.assertTrue(duck.layEgg() == 0, "a duck that hasn't had a swim today shouldn't lay");
        helper.assertTrue(looseEggs(helper).isEmpty(), "no egg should be laid");

        duck.setLastSwim(now);
        helper.assertTrue(duck.layEgg() == 1, "after a swim a content duck should lay one egg");
        helper.assertTrue(looseEggs(helper).size() == 1, "with no Duck House about, the egg should drop on the ground");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSickDuckLaysNothing(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), DUCK);
        duck.setLastSwim(helper.getLevel().getGameTime());
        AnimalCare.setSick(duck, true);
        helper.assertTrue(duck.layEgg() == 0, "a sick duck shouldn't lay");
        AnimalCare.setSick(duck, false);
        AnimalCare.setFullness(duck, 90.0F);
        AnimalCare.setMood(duck, 95.0F);
        helper.assertTrue(duck.layEgg() == 2, "a very happy, well-fed duck should lay two eggs");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDuckOnTheWaterHasHadItsSwim(GameTestHelper helper) {
        // A one-block pond with stone round it, so the water stays put.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(POND.relative(side), Blocks.STONE);
        }
        helper.setBlock(POND, Blocks.WATER);
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), POND);
        duck.setLastSwim(helper.getLevel().getGameTime() - DuckEntity.SWIM_MEMORY - 10);
        helper.assertFalse(duck.hadASwimToday(), "the duck should start out with no swim today");
        helper.succeedWhen(() -> {
            helper.assertTrue(duck.hadASwimToday(), "a duck on the water should count as having had its swim");
            helper.assertTrue(AnimalCare.isGrazing(duck), "a duck on the water forages, so it fills up like grazing");
            helper.setBlock(POND, Blocks.AIR);
            cleanUp(helper);
        });
    }

    // --- The Duck House

    @GameTest(template = "empty")
    public static void emptyHandCollectsTheEggsAndHoppersTakeThem(GameTestHelper helper) {
        DuckHouseBlockEntity house = placeHouse(helper);
        house.lay(new ItemStack(Ducks.DUCK_EGG.get(), 5));
        helper.assertTrue(helper.getBlockState(HOUSE).getValue(DuckHouseBlock.EGGS) == 3, "five eggs should show as three");
        helper.assertTrue(house.eggCount() == 5, "the house should hold five eggs");

        IItemHandler hopper = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HOUSE), Direction.DOWN);
        helper.assertTrue(hopper != null, "hoppers should reach the Duck House");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Ducks.DUCK_EGG.get()), false).getCount() == 1,
                "hoppers shouldn't put eggs in; only ducks do");
        ItemStack taken = hopper.extractItem(0, 2, false);
        helper.assertTrue(taken.is(Ducks.DUCK_EGG.get()) && taken.getCount() == 2, "a hopper should take eggs out, took " + taken);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(HOUSE, player);
        helper.assertTrue(player.getInventory().countItem(Ducks.DUCK_EGG.get()) == 3, "an empty hand should collect the other three eggs");
        helper.assertTrue(house.eggCount() == 0 && helper.getBlockState(HOUSE).getValue(DuckHouseBlock.EGGS) == 0, "the house should be empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDuckHouseInWaterFloats(GameTestHelper helper) {
        BlockState onLand = Ducks.DUCK_HOUSE.get().defaultBlockState();
        BlockState inWater = onLand.setValue(DuckHouseBlock.WATERLOGGED, true);
        helper.setBlock(HOUSE, inWater);
        helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(HOUSE)).isSource(), "the house should stand in water");
        double landBottom = onLand.getShape(helper.getLevel(), helper.absolutePos(HOUSE)).min(Direction.Axis.Y);
        double waterBottom = helper.getBlockState(HOUSE).getShape(helper.getLevel(), helper.absolutePos(HOUSE)).min(Direction.Axis.Y);
        helper.assertTrue(landBottom == 0.0, "on land the raft sits on the ground");
        helper.assertTrue(waterBottom > 0.75 && waterBottom < 1.0, "in water the raft should float at the surface, not " + waterBottom);
        helper.setBlock(HOUSE, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDuckFarFromTheHouseLaysOnTheGround(GameTestHelper helper) {
        placeHouse(helper);
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), DUCK);
        helper.assertTrue(Ducks.layInHouse(duck, new ItemStack(Ducks.DUCK_EGG.get())), "a duck two blocks from the house should lay in it");
        // Up in the air, so no other test's Duck House is in reach either.
        duck.setPos(duck.getX(), duck.getY() + Config.DUCK_HOUSE_RADIUS.get() + 4, duck.getZ());
        helper.assertFalse(Ducks.layInHouse(duck, new ItemStack(Ducks.DUCK_EGG.get())), "a duck out of reach shouldn't lay in it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheDuckHouseDropsTheEggs(GameTestHelper helper) {
        DuckHouseBlockEntity house = placeHouse(helper);
        house.lay(new ItemStack(Ducks.DUCK_EGG.get(), 4));
        helper.getLevel().destroyBlock(helper.absolutePos(HOUSE), true);
        int eggs = looseEggs(helper).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(eggs == 4, "the house's four eggs should drop when it's broken, dropped " + eggs);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1),
                drop -> drop.getItem().is(Ducks.DUCK_HOUSE_ITEM.get())).size() == 1, "the house itself should drop too");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Ducklings

    @GameTest(template = "empty")
    public static void aDuckEggHatchesIntoADuckling(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Ducks.DUCK_EGG.get());
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == Ducks.ENTITY.get(), "a duck egg should hatch into a duck");
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR);
        helper.assertTrue(incubator.add(egg), "a duck egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "the egg should hatch once it has been warmed long enough");

        List<DuckEntity> ducklings = helper.getLevel().getEntitiesOfClass(DuckEntity.class, helper.getBounds());
        helper.assertTrue(ducklings.size() == 1 && ducklings.getFirst().isBaby(), "a duckling should have hatched, found " + ducklings);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ducklingsTakeAfterAParent(GameTestHelper helper) {
        DuckEntity mallard = helper.spawn(Ducks.ENTITY.get(), DUCK);
        DuckEntity white = helper.spawn(Ducks.ENTITY.get(), DUCK.east());
        mallard.setVariant(DuckEntity.Variant.MALLARD);
        white.setVariant(DuckEntity.Variant.WHITE);
        helper.assertTrue(mallard.isFood(new ItemStack(Items.WHEAT_SEEDS)), "ducks should eat seeds");
        helper.assertFalse(mallard.isFood(new ItemStack(Items.WHEAT)), "ducks shouldn't eat wheat");
        for (int i = 0; i < 8; i++) {
            DuckEntity duckling = (DuckEntity) mallard.getBreedOffspring(helper.getLevel(), white);
            helper.assertTrue(duckling != null, "two ducks should have a duckling");
            helper.assertTrue(Set.of(DuckEntity.Variant.MALLARD, DuckEntity.Variant.WHITE).contains(duckling.getVariant()),
                    "a duckling should look like one of its parents, not " + duckling.getVariant());
        }
        cleanUp(helper);
        helper.succeed();
    }

    // --- Bugs

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 800)
    public static void ducksEatBugsOffCropsButLeaveBlight(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos buggy = new BlockPos(12, 1, 6);
        BlockPos blighted = new BlockPos(14, 1, 6);
        plant(helper, buggy, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        plant(helper, blighted, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(blighted), Affliction.BLIGHT), "the wheat should catch blight");
        DuckEntity duck = helper.spawn(Ducks.ENTITY.get(), new BlockPos(12, 1, 11));
        helper.assertFalse(AnimalCare.hadATreatToday(duck), "the duck hasn't eaten yet");

        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "the duck should eat the bugs");
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(blighted)) == Affliction.BLIGHT,
                    "blight is the Sprayer's job, not the duck's");
            helper.assertTrue(AnimalCare.hadATreatToday(duck), "bugs should count as a treat for the duck");
            duck.discard();
        });
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void ducksLiveByRiversAndInSwamps(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.RIVER, Biomes.SWAMP, Biomes.PLAINS)) {
            var biome = biomes.getHolderOrThrow(key);
            helper.assertTrue(biome.is(Ducks.SPAWNS_IN), key.location() + " should be in the duck biome tag");
            helper.assertTrue(spawnsDucks(biome.value()), "ducks should spawn in " + key.location());
        }
        helper.assertFalse(spawnsDucks(biomes.getOrThrow(Biomes.DESERT)), "ducks shouldn't spawn in the desert");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ReikosFarming.id("duck_spawns")), "the spawn biome modifier should load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void duckEggsAndMeatWorkInRecipes(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Ducks.DUCK_EGG.get()).is(Tags.Items.EGGS), "duck eggs should be in c:eggs, which HarvestCraft's recipes take");
        helper.assertTrue(new ItemStack(Ducks.RAW_DUCK.get()).is(Tags.Items.FOODS_RAW_MEAT), "raw duck should be raw meat");
        helper.assertTrue(new ItemStack(Ducks.ROAST_DUCK.get()).is(Tags.Items.FOODS_COOKED_MEAT), "roast duck should be cooked meat");
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("duck_house", "cake_from_duck_egg", "cooking/roast_duck", "cooking/roast_duck_smoking",
                "cooking/roast_duck_campfire_cooking")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        helper.succeed();
    }

    // --- Helpers

    private static DuckHouseBlockEntity placeHouse(GameTestHelper helper) {
        helper.setBlock(HOUSE, Ducks.DUCK_HOUSE.get());
        return helper.getBlockEntity(HOUSE);
    }

    private static boolean spawnsDucks(Biome biome) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == Ducks.ENTITY.get()) {
                return true;
            }
        }
        return false;
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static void plant(GameTestHelper helper, BlockPos pos, BlockState crop) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, crop);
    }

    private static List<ItemEntity> looseEggs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(Ducks.DUCK_EGG.get()));
    }

    /** Removes the test's ducks and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(DuckEntity.class, helper.getBounds().inflate(1)).forEach(DuckEntity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).forEach(ItemEntity::discard);
    }
}
