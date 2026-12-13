package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.vineyard.WinePressBlock;
import io.github.reiko45.reikosfarming.vineyard.WinePressBlockEntity;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the vineyard: grape vines on trellises, wild grapes, and the Wine Press. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VineyardTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos LOWER = new BlockPos(2, 1, 2);
    private static final BlockPos UPPER = new BlockPos(2, 2, 2);
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    /** Fruit a batch of juice takes, and the juice it makes. */
    private static final int FRUIT_PER_BATCH = 3;
    private static final int JUICE_PER_BATCH = 2;

    private VineyardTests() {
    }

    // --- Vines

    @GameTest(template = "empty")
    public static void grapesPlantOnlyAtTheFootOfATrellis(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(LOWER, Vineyard.GRAPE_TRELLIS.get());
        helper.setBlock(UPPER, Vineyard.GRAPE_TRELLIS.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.RED.produce(), 3));

        helper.useBlock(UPPER, player);
        helper.assertBlockProperty(UPPER, GrapeTrellisBlock.VINE, VineKind.NONE);
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "grapes shouldn't be used up on a trellis with no soil under it");

        helper.useBlock(LOWER, player);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.VINE, VineKind.RED);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.AGE, 0);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "planting should use one grape");
        // Farmland under a trellis stays farmland, so fertilizer can go under a vine.
        helper.assertTrue(Blocks.FARMLAND.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(SOIL)),
                "farmland under a trellis shouldn't turn to dirt");

        // Green grapes plant a green vine, on plain dirt too.
        BlockPos dirt = new BlockPos(0, 0, 0);
        helper.setBlock(dirt, Blocks.DIRT);
        helper.setBlock(dirt.above(), Vineyard.GRAPE_TRELLIS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.GREEN.produce(), 1));
        helper.useBlock(dirt.above(), player);
        helper.assertBlockProperty(dirt.above(), GrapeTrellisBlock.VINE, VineKind.GREEN);

        // Not on stone.
        BlockPos stone = new BlockPos(4, 0, 4);
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(stone.above(), Vineyard.GRAPE_TRELLIS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.RED.produce(), 1));
        helper.useBlock(stone.above(), player);
        helper.assertBlockProperty(stone.above(), GrapeTrellisBlock.VINE, VineKind.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vineRipensAndClimbs(GameTestHelper helper) {
        plantVine(helper, VineKind.RED, 0);
        helper.setBlock(UPPER, Vineyard.GRAPE_TRELLIS.get());
        ServerLevel level = helper.getLevel();
        GrapeTrellisBlock trellis = Vineyard.GRAPE_TRELLIS.get();
        BlockPos lower = helper.absolutePos(LOWER);
        BlockPos upper = helper.absolutePos(UPPER);

        helper.assertFalse(trellis.isValidBonemealTarget(level, upper, level.getBlockState(upper)), "bone meal does nothing to an empty trellis");
        for (int i = 0; i < GrapeTrellisBlock.MAX_AGE; i++) {
            helper.assertTrue(trellis.isValidBonemealTarget(level, lower, level.getBlockState(lower)), "a young vine should take bone meal");
            trellis.performBonemeal(level, level.getRandom(), lower, level.getBlockState(lower));
        }
        helper.assertTrue(GrapeTrellisBlock.isRipe(level.getBlockState(lower)), "the vine should be ripe after " + GrapeTrellisBlock.MAX_AGE + " bone meal");
        helper.assertFalse(trellis.isValidBonemealTarget(level, lower, level.getBlockState(lower)), "a ripe vine takes no more bone meal");
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(lower)), "ripe grapes should be right-click harvestable");

        helper.assertTrue(GrapeTrellisBlock.climb(level, lower, level.getBlockState(lower)), "the vine should climb into the empty trellis above");
        helper.assertBlockProperty(UPPER, GrapeTrellisBlock.VINE, VineKind.RED);
        helper.assertBlockProperty(UPPER, GrapeTrellisBlock.AGE, 0);
        helper.assertFalse(GrapeTrellisBlock.climb(level, lower, level.getBlockState(lower)), "it can't climb into a trellis that has a vine");
        helper.assertTrue(helper.absolutePos(SOIL).equals(GrapeTrellisBlock.rootSoil(level, upper)),
                "the upper vine should grow from the soil under the lower trellis");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cutOffVinesWither(GameTestHelper helper) {
        plantVine(helper, VineKind.GREEN, 2);
        helper.setBlock(UPPER, vine(VineKind.GREEN, GrapeTrellisBlock.MAX_AGE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));

        // Shears cut the lower vine, and the vine above it, now with no roots, withers.
        helper.useBlock(LOWER, player);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.VINE, VineKind.NONE);
        helper.assertBlockProperty(UPPER, GrapeTrellisBlock.VINE, VineKind.NONE);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "cutting a vine should wear the shears");

        // A vine on a trellis that stands on stone withers on its next random tick.
        BlockPos stone = new BlockPos(0, 0, 0);
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(stone.above(), vine(VineKind.RED, 2));
        ServerLevel level = helper.getLevel();
        BlockPos rootless = helper.absolutePos(stone.above());
        level.getBlockState(rootless).randomTick(level, rootless, level.getRandom());
        helper.assertBlockProperty(stone.above(), GrapeTrellisBlock.VINE, VineKind.NONE);

        // Breaking a trellis takes the ones stacked on it down too.
        helper.setBlock(LOWER, Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, UPPER);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pickingGrapesKeepsTheVine(GameTestHelper helper) {
        for (VineKind kind : List.of(VineKind.RED, VineKind.GREEN)) {
            plantVine(helper, kind, GrapeTrellisBlock.MAX_AGE);
            ServerLevel level = helper.getLevel();
            BlockPos lower = helper.absolutePos(LOWER);
            List<ItemStack> picked = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, lower, level.getBlockState(lower), null, ItemStack.EMPTY, picked::add),
                    "ripe " + kind.getSerializedName() + " grapes should come off");
            int grapes = count(picked, kind.produce());
            helper.assertTrue(grapes >= 2 && grapes <= 3 && grapes == picked.stream().mapToInt(ItemStack::getCount).sum(),
                    "a bunch should be 2 or 3 " + kind.produce() + ", got " + picked);
            helper.assertBlockProperty(LOWER, GrapeTrellisBlock.VINE, kind);
            helper.assertBlockProperty(LOWER, GrapeTrellisBlock.AGE, GrapeTrellisBlock.PICKED_AGE);
            helper.assertFalse(RightClickHarvest.harvest(level, lower, level.getBlockState(lower), null, ItemStack.EMPTY, picked::add),
                    "a picked vine has nothing more to pick");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerUnderTheVineFeedsTheWholeVine(GameTestHelper helper) {
        int harvests = Config.FERTILIZER_HARVESTS.get();
        helper.setBlock(SOIL, Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.YIELD)
                .setValue(FertilizedFarmlandBlock.HARVESTS, harvests));
        helper.setBlock(LOWER, vine(VineKind.RED, 1));
        helper.setBlock(UPPER, vine(VineKind.RED, GrapeTrellisBlock.MAX_AGE));

        ServerLevel level = helper.getLevel();
        BlockPos upper = helper.absolutePos(UPPER);
        List<ItemStack> picked = new ArrayList<>();
        helper.assertTrue(GrapeTrellisBlock.harvest(level, upper, level.getBlockState(upper), null, picked::add), "the top vine should be picked");
        int grapes = count(picked, VineKind.RED.produce());
        helper.assertTrue(grapes >= 3, "Yield Fertilizer at the foot of the vine should add grapes, got " + picked);
        helper.assertTrue(helper.getBlockState(SOIL).getValue(FertilizedFarmlandBlock.HARVESTS) == harvests - 1,
                "picking should use up one harvest of the fertilizer at the foot of the vine");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildVinesSometimesDropGrapes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOWER);
        int red = 0;
        int green = 0;
        for (int i = 0; i < 300; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.VINE.defaultBlockState(), level, pos, null)) {
                if (stack.is(VineKind.RED.produce())) {
                    red += stack.getCount();
                } else if (stack.is(VineKind.GREEN.produce())) {
                    green += stack.getCount();
                } else {
                    helper.fail("breaking a vine by hand should drop only grapes, got " + stack);
                }
            }
        }
        // About 30 of 300 at the default 1 in 10; both kinds should turn up.
        helper.assertTrue(red > 0 && green > 0, "300 wild vines should give both kinds of grapes, got " + red + " red and " + green + " green");
        helper.succeed();
    }

    // --- The Wine Press

    @GameTest(template = "empty")
    public static void pressSqueezesGrapesIntoJuice(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        helper.assertFalse(press.canPress(new ItemStack(Items.DIRT)), "dirt doesn't press");
        helper.assertTrue(press.addFruit(new ItemStack(Items.DIRT)) == 0, "dirt shouldn't go in");
        helper.assertTrue(press.turn() == WinePressBlockEntity.Turn.EMPTY, "an empty press has nothing to press");

        helper.assertTrue(press.addFruit(new ItemStack(VineKind.RED.produce(), 5)) == 5, "five grapes should go in");
        helper.assertTrue(press.addFruit(new ItemStack(VineKind.GREEN.produce(), 1)) == 0, "green grapes shouldn't go in with red ones");
        pressBatch(helper, press);
        assertJuice(helper, press.getJuice(), redJuice());
        helper.assertTrue(press.getFruit().getCount() == 5 - FRUIT_PER_BATCH, "a batch should use " + FRUIT_PER_BATCH + " grapes");
        helper.assertBlockProperty(PRESS, WinePressBlock.PRESS, 0);
        helper.assertTrue(press.turn() == WinePressBlockEntity.Turn.NOT_ENOUGH, "2 grapes aren't enough for a batch");

        // Green grapes make green grape juice, once the red is out of the way.
        press.takeAll();
        press.addFruit(new ItemStack(VineKind.GREEN.produce(), FRUIT_PER_BATCH));
        pressBatch(helper, press);
        assertJuice(helper, press.getJuice(), greenJuice());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClicksFillTurnAndEmptyThePress(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.RED.produce(), FRUIT_PER_BATCH));
        helper.useBlock(PRESS, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && press.getFruit().getCount() == FRUIT_PER_BATCH,
                "a click with grapes should put them all in");

        // An empty hand turns the screw, one turn a click, then takes the juice.
        for (int i = 0; i < turns(); i++) {
            helper.useBlock(PRESS, player);
        }
        assertJuice(helper, press.getJuice(), redJuice());
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getJuice().isEmpty() && player.getInventory().countItem(redJuice()) == JUICE_PER_BATCH,
                "the next click should take the juice");

        // Sneaking takes back fruit that's waiting.
        player.getInventory().clearContent();
        press.addFruit(new ItemStack(VineKind.RED.produce(), 2));
        player.setShiftKeyDown(true);
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getFruit().isEmpty() && player.getInventory().countItem(VineKind.RED.produce()) == 2,
                "sneaking should take the grapes back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneAndTreadingTurnTheScrew(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        press.addFruit(new ItemStack(VineKind.RED.produce(), 2 * FRUIT_PER_BATCH));
        BlockPos beside = PRESS.east();
        for (int i = 0; i < turns(); i++) {
            helper.setBlock(beside, Blocks.REDSTONE_BLOCK);
            helper.assertBlockProperty(PRESS, WinePressBlock.POWERED, true);
            helper.setBlock(beside, Blocks.AIR);
        }
        assertJuice(helper, press.getJuice(), redJuice());

        // Jumping on it treads the grapes: a turn a jump, if the jump is high enough.
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PRESS);
        Pig pig = helper.spawn(EntityType.PIG, PRESS.above());
        WinePressBlock block = Vineyard.WINE_PRESS.get();
        block.fallOn(level, level.getBlockState(pos), pos, pig, 0.25F);
        helper.assertTrue(press.getTurns() == 0, "stepping onto the press shouldn't turn it");
        for (int i = 0; i < turns(); i++) {
            block.fallOn(level, level.getBlockState(pos), pos, pig, 1.25F);
        }
        pig.discard();
        helper.assertTrue(press.getJuice().getCount() == 2 * JUICE_PER_BATCH, "treading should press a second batch, has " + press.getJuice());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillThePressAndTakeTheJuice(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(PRESS), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the press");
        helper.assertTrue(handler.insertItem(WinePressBlockEntity.FRUIT, new ItemStack(VineKind.RED.produce(), FRUIT_PER_BATCH), false).isEmpty(),
                "grapes should go in");
        helper.assertTrue(handler.insertItem(WinePressBlockEntity.FRUIT, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't go in");
        helper.assertTrue(handler.insertItem(WinePressBlockEntity.JUICE, new ItemStack(redJuice()), false).getCount() == 1,
                "nothing goes in under the spout");
        helper.assertTrue(handler.extractItem(WinePressBlockEntity.FRUIT, 64, false).isEmpty(), "hoppers shouldn't take the fruit");

        pressBatch(helper, press);
        ItemStack juice = handler.extractItem(WinePressBlockEntity.JUICE, 64, false);
        assertJuice(helper, juice, redJuice());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressMakesHarvestCraftJuices(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        var recipes = helper.getLevel().getRecipeManager();
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        helper.assertTrue(recipes.byKey(ReikosFarming.id("pressing/grape_juice")).isPresent() != foodExtended,
                "this mod's grape juice recipe should only be there without Food Extended");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("pressing/grape_juice_harvestcraft")).isPresent() == foodExtended,
                "the HarvestCraft grape juice recipe should only be there with Food Extended");

        // Apples press into Food Core's apple juice, or without it into the winery's own (see WineryTests), never both.
        press.addFruit(new ItemStack(Items.APPLE, FRUIT_PER_BATCH));
        pressBatch(helper, press);
        assertJuice(helper, press.getJuice(), HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applejuiceitem")
                : Winery.APPLE_JUICE.get());
        if (foodExtended) {
            press.takeAll();
            Item orange = harvestCraftItem(HarvestCraftCompat.TREES, "orangeitem");
            if (orange != Items.AIR) {
                press.addFruit(new ItemStack(orange, FRUIT_PER_BATCH));
                pressBatch(helper, press);
                assertJuice(helper, press.getJuice(), harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "orangejuiceitem"));
            }
        }
        helper.succeed();
    }

    // --- Helpers

    /** A vine of {@code kind} at {@code age} on a trellis over dirt. */
    private static void plantVine(GameTestHelper helper, VineKind kind, int age) {
        helper.setBlock(SOIL, Blocks.DIRT);
        helper.setBlock(LOWER, vine(kind, age));
    }

    private static WinePressBlockEntity placePress(GameTestHelper helper) {
        helper.setBlock(PRESS, Vineyard.WINE_PRESS.get());
        return helper.getBlockEntity(PRESS);
    }

    private static int turns() {
        return Math.max(1, Config.WINE_PRESS_TURNS.get());
    }

    /** Turns the screw until a batch is pressed, checking the plate goes down on the way. */
    private static void pressBatch(GameTestHelper helper, WinePressBlockEntity press) {
        for (int i = 1; i < turns(); i++) {
            helper.assertTrue(press.turn() == WinePressBlockEntity.Turn.TURNED, "turn " + i + " should only turn the screw");
        }
        if (turns() > 1) {
            helper.assertTrue(helper.getBlockState(PRESS).getValue(WinePressBlock.PRESS) > 0, "the plate should have gone down");
        }
        helper.assertTrue(press.turn() == WinePressBlockEntity.Turn.PRESSED, "the last turn should press the batch");
    }

    private static void assertJuice(GameTestHelper helper, ItemStack juice, Item expected) {
        helper.assertTrue(juice.is(expected) && juice.getCount() == JUICE_PER_BATCH,
                "a batch should make " + JUICE_PER_BATCH + " " + expected + ", got " + juice);
    }

    /** Food Extended's grape juice when it's there (its recipes ask for it), otherwise this mod's. */
    private static Item redJuice() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejuiceitem")
                : Vineyard.GRAPE_JUICE.get();
    }

    private static Item greenJuice() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejuiceitem")
                : Vineyard.GREEN_GRAPE_JUICE.get();
    }

    private static Item harvestCraftItem(String modId, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(modId, path));
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static BlockState vine(VineKind kind, int age) {
        return Vineyard.GRAPE_TRELLIS.get().defaultBlockState().setValue(GrapeTrellisBlock.VINE, kind).setValue(GrapeTrellisBlock.AGE, age);
    }
}
