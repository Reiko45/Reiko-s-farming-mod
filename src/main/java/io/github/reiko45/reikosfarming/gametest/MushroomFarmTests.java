package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the mushroom farm: planting on a Mushroom Bed, growing only in the dark, picking, the
 * truffles ripe mushrooms turn up, and Black Truffles counting as mushrooms for HarvestCraft.
 *
 * <p>Dark spots are built as sealed stone pockets, and the tests wait for the light engine to
 * catch up before ticking the crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MushroomFarmTests {
    private static final BlockPos BED = new BlockPos(2, 0, 2);
    private static final BlockPos CROP = BED.above();
    /** Random ticks to give a crop: far more than it needs to ripen at the default growth chance. */
    private static final int TICKS = 400;

    private MushroomFarmTests() {
    }

    @GameTest(template = "empty")
    public static void rightClickingABedWithAMushroomPlantsIt(GameTestHelper helper) {
        helper.setBlock(BED, MushroomFarm.MUSHROOM_BED.get());
        FakePlayer player = player(helper);

        ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS);
        helper.assertFalse(use(helper, player, seeds).consumesAction(), "wheat seeds don't grow on a Mushroom Bed");
        helper.assertBlockNotPresent(Blocks.WHEAT, CROP);

        ItemStack mushrooms = new ItemStack(Items.RED_MUSHROOM, 2);
        helper.assertTrue(use(helper, player, mushrooms).consumesAction(), "a red mushroom should plant");
        helper.assertBlockState(CROP, state -> state.is(MushroomFarm.RED_MUSHROOM_CROP.get()) && cropAge(state) == 0,
                () -> "a young red mushroom should be on the bed");
        helper.assertTrue(mushrooms.getCount() == 1, "planting should use up one mushroom, not " + (2 - mushrooms.getCount()));

        ItemStack truffle = new ItemStack(MushroomFarm.BLACK_TRUFFLE.get());
        helper.assertFalse(use(helper, player, truffle).consumesAction(), "the bed already has a mushroom on it");
        helper.assertTrue(truffle.getCount() == 1, "nothing should be used when there is no room");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mushroomsOnlyGrowOnAMushroomBed(GameTestHelper helper) {
        BlockState young = MushroomFarm.BROWN_MUSHROOM_CROP.get().defaultBlockState();
        helper.setBlock(BED, Blocks.FARMLAND);
        helper.assertFalse(young.canSurvive(helper.getLevel(), helper.absolutePos(CROP)), "mushrooms can't be planted on farmland");

        helper.setBlock(BED, MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(CROP, young);
        helper.setBlock(BED, Blocks.STONE);
        helper.assertBlockNotPresent(MushroomFarm.BROWN_MUSHROOM_CROP.get(), CROP);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mushroomsDoNotGrowInTheLight(GameTestHelper helper) {
        MushroomCropBlock brown = MushroomFarm.BROWN_MUSHROOM_CROP.get();
        helper.setBlock(BED, MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(CROP, brown.getStateForAge(0));
        helper.setBlock(CROP.east(), Blocks.GLOWSTONE);

        helper.succeedWhen(() -> {
            helper.assertTrue(light(helper, CROP) > Config.MUSHROOM_MAX_LIGHT.get(), "waiting for the glowstone to light the mushroom");
            helper.assertFalse(brown.isValidBonemealTarget(helper.getLevel(), helper.absolutePos(CROP), helper.getBlockState(CROP)),
                    "bone meal shouldn't work in the light either");
            randomTicks(helper, CROP);
            helper.assertBlockState(CROP, state -> cropAge(state) == 0, () -> "a mushroom in the light should not grow");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mushroomsAndTrufflesGrowInTheDark(GameTestHelper helper) {
        if (Config.MUSHROOM_GROWTH_CHANCE.get() <= 0.0) {
            helper.succeed();
            return;
        }
        BlockPos mushroom = new BlockPos(1, 1, 1);
        BlockPos truffle = new BlockPos(3, 1, 3);
        darkPocket(helper, mushroom, MushroomFarm.BROWN_MUSHROOM_CROP.get());
        darkPocket(helper, truffle, MushroomFarm.BLACK_TRUFFLE_CROP.get());

        helper.succeedWhen(() -> {
            helper.assertTrue(light(helper, mushroom) == 0 && light(helper, truffle) == 0, "waiting for the pockets to go dark");
            randomTicks(helper, mushroom);
            randomTicks(helper, truffle);
            helper.assertBlockState(mushroom, state -> cropAge(state) == MushroomCropBlock.MAX_AGE, () -> "the mushroom should ripen in the dark");
            helper.assertBlockState(truffle, state -> cropAge(state) == MushroomCropBlock.MAX_AGE, () -> "the truffle should ripen in the dark");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void trufflesNeedDeeperDarkThanMushrooms(GameTestHelper helper) {
        int dim = Config.TRUFFLE_MAX_LIGHT.get() + 1;
        if (dim > Config.MUSHROOM_MAX_LIGHT.get() || dim > 14 || Config.MUSHROOM_GROWTH_CHANCE.get() <= 0.0) {
            helper.succeed(); // the config leaves no light level between the two
            return;
        }
        // A sealed room two crops long, lit between them by an invisible light block so both get `dim`.
        BlockPos truffle = new BlockPos(1, 1, 2);
        BlockPos lamp = new BlockPos(2, 1, 2);
        BlockPos mushroom = new BlockPos(3, 1, 2);
        helper.setBlock(truffle.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(mushroom.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(lamp.below(), Blocks.STONE);
        for (BlockPos pos : List.of(truffle, lamp, mushroom)) {
            helper.setBlock(pos.north(), Blocks.STONE);
            helper.setBlock(pos.south(), Blocks.STONE);
            helper.setBlock(pos.above(), Blocks.STONE);
        }
        helper.setBlock(truffle.west(), Blocks.STONE);
        helper.setBlock(mushroom.east(), Blocks.STONE);
        helper.setBlock(truffle, MushroomFarm.BLACK_TRUFFLE_CROP.get().getStateForAge(0));
        helper.setBlock(mushroom, MushroomFarm.BROWN_MUSHROOM_CROP.get().getStateForAge(0));
        helper.setBlock(lamp, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, dim + 1));

        helper.succeedWhen(() -> {
            helper.assertTrue(light(helper, truffle) == dim && light(helper, mushroom) == dim, "waiting for the light to settle at " + dim);
            randomTicks(helper, truffle);
            randomTicks(helper, mushroom);
            helper.assertBlockState(truffle, state -> cropAge(state) == 0, () -> "a truffle at light " + dim + " should not grow");
            helper.assertBlockState(mushroom, state -> cropAge(state) == MushroomCropBlock.MAX_AGE,
                    () -> "a mushroom at light " + dim + " should still ripen");
        });
    }

    @GameTest(template = "empty")
    public static void ripeMushroomsArePickedAndReplanted(GameTestHelper helper) {
        MushroomCropBlock red = MushroomFarm.RED_MUSHROOM_CROP.get();
        helper.setBlock(BED, MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(CROP, red.getStateForAge(MushroomCropBlock.MAX_AGE));

        BlockPos pos = helper.absolutePos(CROP);
        helper.assertTrue(RightClickHarvest.harvest(helper.getLevel(), pos, helper.getBlockState(CROP), null, ItemStack.EMPTY),
                "a ripe mushroom should be harvestable like a crop");
        helper.assertBlockState(CROP, state -> state.is(red) && cropAge(state) == 0, () -> "the mushroom should replant itself");
        helper.assertItemEntityPresent(Items.RED_MUSHROOM, CROP, 1.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeMushroomsSometimesTurnUpATruffle(GameTestHelper helper) {
        MushroomCropBlock brown = MushroomFarm.BROWN_MUSHROOM_CROP.get();
        helper.setBlock(BED, MushroomFarm.MUSHROOM_BED.get());
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CROP);

        List<ItemStack> young = Block.getDrops(brown.getStateForAge(1), level, pos, null);
        helper.assertTrue(young.size() == 1 && young.get(0).is(Items.BROWN_MUSHROOM) && young.get(0).getCount() == 1,
                "a young mushroom should give back just the mushroom, not " + young);

        // A 1 in 20 chance each: 300 tries all missing is less likely than one in a million.
        int truffles = 0;
        int mushrooms = 0;
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : Block.getDrops(brown.getStateForAge(MushroomCropBlock.MAX_AGE), level, pos, null)) {
                truffles += stack.is(MushroomFarm.BLACK_TRUFFLE.get()) ? stack.getCount() : 0;
                mushrooms += stack.is(Items.BROWN_MUSHROOM) ? stack.getCount() : 0;
            }
        }
        helper.assertTrue(truffles > 0, "ripe mushrooms should now and then give a Black Truffle");
        helper.assertTrue(truffles < 60, "truffles should stay rare, not " + truffles + " in 300 harvests");
        helper.assertTrue(mushrooms >= 600, "a ripe mushroom should give at least 2 mushrooms; got " + mushrooms + " from 300");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blackTrufflesAreMushroomsAndCanBeQualityProduce(GameTestHelper helper) {
        ItemStack truffle = new ItemStack(MushroomFarm.BLACK_TRUFFLE.get());
        helper.assertTrue(truffle.is(Tags.Items.MUSHROOMS), "a Black Truffle should be in c:mushrooms");
        helper.assertTrue(truffle.is(ModTags.Items.TRUFFLES), "a Black Truffle should be in c:mushrooms/truffle");
        helper.assertTrue(new ItemStack(Items.BROWN_MUSHROOM).is(ModTags.Items.CRATE_STORABLE), "mushrooms should fit in Produce Crates");
        helper.assertTrue(CropQuality.isQualityCrop(MushroomFarm.BLACK_TRUFFLE_CROP.get().getStateForAge(MushroomCropBlock.MAX_AGE))
                && CropQuality.canHaveQuality(truffle), "ripe Black Truffles should be able to come out silver or gold");
        helper.assertFalse(MushroomFarm.BROWN_MUSHROOM_CROP.get().defaultBlockState().is(ModTags.Blocks.DISEASE_PRONE),
                "mushrooms should not catch crop blight");

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)) {
            // HarvestCraft's mushroom risotto asks for any #c:mushrooms.
            ResourceLocation risotto = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "mushroomrisottoitem");
            Optional<RecipeHolder<?>> recipe = helper.getLevel().getRecipeManager().byKey(risotto);
            helper.assertTrue(recipe.isPresent(), "HarvestCraft's mushroom risotto recipe should be loaded");
            boolean takesTruffle = recipe.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(truffle));
            helper.assertTrue(takesTruffle, "HarvestCraft's mushroom risotto should take a Black Truffle as its mushroom");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void truffleMushroomStewIsCraftedAndGivesTheBowlBack(GameTestHelper helper) {
        List<ItemStack> grid = new ArrayList<>(List.of(new ItemStack(Items.BOWL), new ItemStack(MushroomFarm.BLACK_TRUFFLE.get()),
                new ItemStack(Items.BROWN_MUSHROOM), new ItemStack(Items.RED_MUSHROOM)));
        CraftingInput input = CraftingInput.of(2, 2, grid);
        Optional<RecipeHolder<CraftingRecipe>> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "a bowl, a truffle and two mushrooms should make a recipe");
        ItemStack stew = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(stew.is(MushroomFarm.TRUFFLE_MUSHROOM_STEW.get()), "they should make Truffle Mushroom Stew, not " + stew);

        var food = stew.getFoodProperties(null);
        helper.assertTrue(food != null && food.usingConvertsTo().filter(bowl -> bowl.is(Items.BOWL)).isPresent(),
                "eating the stew should give the bowl back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theAlmanacSaysToGrowMushroomsOnABed(GameTestHelper helper) {
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        for (MushroomCropBlock crop : MushroomFarm.CROPS.stream().map(holder -> holder.get()).toList()) {
            Optional<Almanac.Entry> entry = entries.stream().filter(e -> e.seed() == crop.spawn().asItem()).findFirst();
            helper.assertTrue(entry.isPresent() && entry.get().kind() == Almanac.Kind.CELLAR && entry.get().stages() == 4,
                    crop.spawn().asItem() + " should have a Mushroom Bed page in four stages; got " + entry);
        }
        helper.succeed();
    }

    // --- Helpers

    /** A Mushroom Bed under {@code pos} with a young {@code crop} on it, closed in by stone on every side. */
    private static void darkPocket(GameTestHelper helper, BlockPos pos, MushroomCropBlock crop) {
        helper.setBlock(pos.below(), MushroomFarm.MUSHROOM_BED.get());
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) {
                helper.setBlock(pos.relative(side), Blocks.STONE);
            }
        }
        helper.setBlock(pos, crop.getStateForAge(0));
    }

    private static void randomTicks(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        for (int i = 0; i < TICKS; i++) {
            level.getBlockState(abs).randomTick(level, abs, level.random);
        }
    }

    private static int light(GameTestHelper helper, BlockPos pos) {
        return MushroomCropBlock.lightAt(helper.getLevel(), helper.absolutePos(pos));
    }

    private static int cropAge(BlockState state) {
        return state.getBlock() instanceof MushroomCropBlock crop ? crop.getAge(state) : -1;
    }

    private static FakePlayer player(GameTestHelper helper) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "mushroom-test"));
    }

    private static ItemInteractionResult use(GameTestHelper helper, FakePlayer player, ItemStack stack) {
        BlockPos pos = helper.absolutePos(BED);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        return helper.getBlockState(BED).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }
}
