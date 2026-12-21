package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.CarpEntity;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.warmfish.CatfishEntity;
import io.github.reiko45.reikosfarming.warmfish.TilapiaEntity;
import io.github.reiko45.reikosfarming.warmfish.WarmWater;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import io.github.reiko45.reikosfarming.woodlot.BrazierBlock;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the warm-water fish: catfish and tilapia that only grow and breed in warm water (a warm biome, or a pond with enough
 * heaters), catfish eating bait in the water, tilapia hatching two at a time and grazing Pond Algae, and their foods.
 *
 * <p>The test world is plains, warm enough by itself; tests that need a cold pond raise {@code warmWaterTemperature} above it and
 * put it back afterwards. Each builds the same 3x3 pond two deep as {@link FishFarmingTests} (18 water blocks with the feeder, so
 * two heaters' worth) and cleans up in the same tick.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WarmWaterFishTests {
    private static final BlockPos FEEDER = new BlockPos(2, 2, 2);
    /** Warmer than any biome: makes every pond cold unless it's heated. */
    private static final double TOO_WARM_FOR_ANY_BIOME = 2.5;

    private WarmWaterFishTests() {
    }

    @GameTest(template = "empty")
    public static void heatersWarmAColdPond(GameTestHelper helper) {
        buildPond(helper);
        ServerLevel level = helper.getLevel();
        AABB pond = helper.getBounds();
        BlockPos middle = helper.absolutePos(FEEDER);
        helper.assertTrue(WarmWater.isWarmBiome(level, middle) && WarmWater.isWarm(level, pond, middle), "plains are warm enough by themselves");
        double before = Config.WARM_WATER_TEMPERATURE.get();
        Config.WARM_WATER_TEMPERATURE.set(TOO_WARM_FOR_ANY_BIOME);
        try {
            helper.assertFalse(WarmWater.isWarm(level, pond, middle), "somewhere colder, an unheated pond is cold");
            int water = FishFeederBlockEntity.waterBlocks(level, pond);
            helper.assertTrue(water == 18 && WarmWater.heatersNeeded(water) == 2, "18 water blocks need two heaters, " + water);

            helper.setBlock(new BlockPos(0, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            helper.setBlock(new BlockPos(4, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            helper.setBlock(new BlockPos(2, 1, 0), Woodlot.CHARCOAL_BRAZIER.get().defaultBlockState().setValue(BrazierBlock.LIT, false));
            helper.assertTrue(WarmWater.heaters(level, pond) == 1, "only the lit campfire heats it, " + WarmWater.heaters(level, pond));
            helper.assertFalse(WarmWater.isWarm(level, pond, middle), "one heater isn't enough for 18 blocks of water");

            helper.setBlock(new BlockPos(2, 1, 0), Woodlot.CHARCOAL_BRAZIER.get().defaultBlockState().setValue(BrazierBlock.LIT, true));
            helper.assertTrue(WarmWater.isWarm(level, pond, middle), "a lit brazier makes two: warm");
            helper.setBlock(new BlockPos(2, 1, 0), Blocks.STONE);
            helper.setBlock(new BlockPos(2, 0, 2), Blocks.MAGMA_BLOCK);
            helper.assertTrue(WarmWater.heaters(level, pond) == 2, "magma under the water heats it too");
        } finally {
            Config.WARM_WATER_TEMPERATURE.set(before);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void warmWaterFryDontGrowInAColdPond(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(FishFarming.FISH_FOOD.get(), 4), false);
        CatfishEntity catfish = fry(helper, WarmWaterFish.CATFISH.get(), new BlockPos(1, 1, 1));
        CarpEntity carp = fry(helper, FishFarming.CARP.get(), new BlockPos(3, 1, 3));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FishFarming.FISH_FOOD.get(), 2));
        double before = Config.WARM_WATER_TEMPERATURE.get();
        Config.WARM_WATER_TEMPERATURE.set(TOO_WARM_FOR_ANY_BIOME);
        try {
            helper.assertTrue(feeder.feedFry(helper.getLevel(), helper.getBounds()) == 1, "in a cold pond only the carp fry eats");
            helper.assertTrue(carp.meals() == 1 && catfish.meals() == 0, "the catfish fry shouldn't have eaten, " + catfish.meals());
            catfish.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(catfish.meals() == 0 && player.getMainHandItem().getCount() == 2,
                    "nor take Fish Food from the hand, " + player.getMainHandItem().getCount() + " left");

            helper.setBlock(new BlockPos(0, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            helper.setBlock(new BlockPos(4, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            helper.assertTrue(feeder.feedFry(helper.getLevel(), helper.getBounds()) == 2, "heated, both fry eat");
            catfish.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(catfish.meals() == 2 && player.getMainHandItem().getCount() == 1, "and it eats from the hand too");
        } finally {
            Config.WARM_WATER_TEMPERATURE.set(before);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void tilapiaOnlyBreedInWarmWater(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        helper.spawn(WarmWaterFish.TILAPIA.get(), new BlockPos(1, 1, 1));
        helper.spawn(WarmWaterFish.TILAPIA.get(), new BlockPos(3, 1, 3));
        double before = Config.WARM_WATER_TEMPERATURE.get();
        Config.WARM_WATER_TEMPERATURE.set(TOO_WARM_FOR_ANY_BIOME);
        try {
            helper.assertTrue(feeder.feedPond(helper.getLevel(), helper.getBounds()) == null && feeder.food() == 10,
                    "tilapia don't breed in a cold pond, and the food is saved");
            helper.setBlock(new BlockPos(0, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            helper.setBlock(new BlockPos(4, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            helper.assertTrue(feeder.feedPond(helper.getLevel(), helper.getBounds()) instanceof TilapiaEntity,
                    "with two campfires by the water they breed");
        } finally {
            Config.WARM_WATER_TEMPERATURE.set(before);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void tilapiaHatchTwoAndGrowInThreeMeals(GameTestHelper helper) {
        FishFeederBlockEntity feeder = buildPond(helper);
        feeder.insert(new ItemStack(Items.WHEAT_SEEDS, 10), false);
        helper.spawn(WarmWaterFish.TILAPIA.get(), new BlockPos(1, 1, 1));
        helper.spawn(WarmWaterFish.TILAPIA.get(), new BlockPos(3, 1, 3));

        Mob child = feeder.feedPond(helper.getLevel(), helper.getBounds());
        List<TilapiaEntity> fry = fish(helper).stream()
                .filter(mob -> mob instanceof TilapiaEntity tilapia && tilapia.isFry()).map(TilapiaEntity.class::cast).toList();
        helper.assertTrue(child instanceof TilapiaEntity && fry.size() == 2, "a pair of tilapia should hatch two fry, got " + fry.size());
        helper.assertTrue(feeder.food() == 9, "for one food, " + feeder.food() + " left");
        helper.assertTrue(feeder.feedPond(helper.getLevel(), helper.getBounds()) == null, "four fish fill the 18-block pond");

        int meals = Config.TILAPIA_FRY_MEALS.get();
        helper.assertTrue(meals < Config.FRY_MEALS.get(), "tilapia fry need fewer meals than carp");
        feeder.insert(new ItemStack(FishFarming.FISH_FOOD.get(), meals), false);
        for (int meal = 1; meal < meals; meal++) {
            feeder.feedFry(helper.getLevel(), helper.getBounds());
        }
        helper.assertTrue(fry.stream().allMatch(FarmFishEntity::isFry), "one meal short, they're still fry");
        feeder.feedFry(helper.getLevel(), helper.getBounds());
        helper.assertTrue(fry.stream().noneMatch(FarmFishEntity::isFry), "after " + meals + " meals they're grown");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void catfishEatBaitInTheWater(GameTestHelper helper) {
        buildPond(helper);
        CatfishEntity catfish = fry(helper, WarmWaterFish.CATFISH.get(), new BlockPos(1, 1, 1));
        ItemEntity worms = drop(helper, new ItemStack(Soils.EARTHWORM.get(), 2), new BlockPos(3, 1, 1));
        ItemEntity wheat = drop(helper, new ItemStack(Items.WHEAT), new BlockPos(1, 1, 2));
        ItemEntity ashore = drop(helper, new ItemStack(Items.ROTTEN_FLESH), new BlockPos(1, 3, 1));

        helper.assertTrue(catfish.eatBait(), "the catfish should find the worms");
        helper.assertTrue(worms.getItem().getCount() == 1 && catfish.meals() == 1, "it eats one, and a fry grows a meal on it");
        helper.assertTrue(catfish.eatBait() && worms.isRemoved() && catfish.meals() == 2, "then the other");
        helper.assertFalse(catfish.eatBait(), "wheat isn't bait, and rotten flesh on dry land is out of its reach");
        helper.assertTrue(wheat.isAlive() && ashore.isAlive() && ashore.getItem().getCount() == 1, "both are left alone");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPIDER_EYE, 2));
        catfish.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(catfish.meals() == 3 && player.getMainHandItem().getCount() == 1, "a catfish fry eats bait from the hand");
        helper.assertTrue(new ItemStack(Soils.EARTHWORM.get()).is(WarmWaterFish.CATFISH_BAIT), "earthworms are catfish bait");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void tilapiaGrazePondAlgae(GameTestHelper helper) {
        buildPond(helper);
        ServerLevel level = helper.getLevel();
        TilapiaEntity tilapia = fry(helper, WarmWaterFish.TILAPIA.get(), new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 3, 1), Swans.POND_ALGAE.get());
        helper.setBlock(new BlockPos(3, 3, 3), Swans.POND_ALGAE.get());

        helper.assertTrue(tilapia.grazeAlgae(), "the tilapia grazes the algae above it");
        helper.assertTrue(level.getBlockState(helper.absolutePos(new BlockPos(1, 3, 1))).isAir(), "the nearest patch is gone");
        helper.assertTrue(tilapia.meals() == 1, "and a fry grows a meal on it");
        helper.assertTrue(tilapia.grazeAlgae() && level.getBlockState(helper.absolutePos(new BlockPos(3, 3, 3))).isAir(), "then the other");
        helper.assertFalse(tilapia.grazeAlgae(), "the pond is clear");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Swans.POND_ALGAE_ITEM.get()));
        tilapia.interact(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(tilapia.isFry(), "Pond Algae from the hand is its third meal: grown, " + tilapia.meals());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void catfishAndTilapiaCook(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var pair : List.of(List.of(WarmWaterFish.RAW_CATFISH.get(), WarmWaterFish.COOKED_CATFISH.get()),
                List.of(WarmWaterFish.RAW_TILAPIA.get(), WarmWaterFish.COOKED_TILAPIA.get()))) {
            SingleRecipeInput input = new SingleRecipeInput(new ItemStack(pair.get(0)));
            ItemStack cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(cooked.is(pair.get(1)), pair.get(0) + " should cook into " + pair.get(1) + ", got " + cooked);
        }
        SingleRecipeInput raw = new SingleRecipeInput(new ItemStack(WarmWaterFish.RAW_CATFISH.get()));
        ItemStack fried = level.getRecipeManager().getRecipeFor(Frying.FRYING_TYPE.get(), raw, level)
                .map(recipe -> recipe.value().assemble(raw, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(fried.is(WarmWaterFish.FRIED_CATFISH.get()), "raw catfish should fry into Fried Catfish, got " + fried);

        CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(WarmWaterFish.COOKED_TILAPIA.get()),
                new ItemStack(HotPeppers.JALAPENO.pepper().get()), new ItemStack(SpiceGarden.BLACK_PEPPER.get())));
        ItemStack blackened = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(blackened.is(WarmWaterFish.BLACKENED_TILAPIA.get()),
                "cooked tilapia, a hot pepper and black pepper should make Blackened Tilapia, got " + blackened);
        helper.assertTrue(new ItemStack(WarmWaterFish.RAW_CATFISH.get()).is(ItemTags.FISHES)
                && new ItemStack(WarmWaterFish.RAW_TILAPIA.get()).is(ItemTags.FISHES), "they're fish, for cats");
        helper.succeed();
    }

    // --- Helpers

    /** Lays the test pond with an empty Fish Feeder in the middle of its top layer. */
    private static FishFeederBlockEntity buildPond(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
        helper.setBlock(FEEDER, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
        return helper.getBlockEntity(FEEDER);
    }

    private static <T extends FarmFishEntity> T fry(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T fish = helper.spawn(type, pos);
        fish.setFry(true);
        return fish;
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(pos));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0.0, 0.0, 0.0);
        item.setNoGravity(true);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static List<Mob> fish(GameTestHelper helper) {
        return PondFishing.fishIn(helper.getLevel(), helper.getBounds());
    }

    /** Takes the pond's feeder, fish and items away, so nothing carries on into other tests. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        if (helper.getLevel().getBlockEntity(helper.absolutePos(FEEDER)) instanceof FishFeederBlockEntity) {
            helper.setBlock(FEEDER, Blocks.AIR);
        }
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                BlockPos pos = new BlockPos(x, 3, z);
                if (helper.getBlockState(pos).is(Swans.POND_ALGAE.get())) {
                    helper.setBlock(pos, Blocks.AIR);
                }
            }
        }
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds, mob -> mob.getType().is(FishPonds.POND_FISH)).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
