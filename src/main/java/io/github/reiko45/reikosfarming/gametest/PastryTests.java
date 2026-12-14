package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.fruit.BananaPlantBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.pastry.HoneyCakeBlock;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the pastries and sweet breads from the Bakery Oven, and the Honey Cake eaten a slice at a time. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PastryTests {
    private static final BlockPos CAKE = new BlockPos(2, 2, 2);

    private PastryTests() {
    }

    private static boolean foodExtended() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
    }

    /** Asserts the oven bakes {@code count} {@code result} from {@code ingredients}, and returns what it leaves besides. */
    private static List<ItemStack> assertBakes(GameTestHelper helper, ServerLevel level, Item result, int count, ItemStack... ingredients) {
        List<ItemStack> slots = CulturedDairyTests.ovenSlots(ingredients);
        var match = OvenRecipes.find(level, slots, 1);
        ItemStack baked = match.map(found -> found.bake().result()).orElse(ItemStack.EMPTY);
        helper.assertTrue(baked.is(result) && baked.getCount() == count, "should bake " + count + " " + result + ", got " + baked);
        return match.map(found -> OvenRecipes.leftovers(found, slots)).orElse(List.of());
    }

    @GameTest(template = "empty")
    public static void puffPastryBakesIntoCroissants(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack butter = new ItemStack(CulturedDairyTests.butterItem());
        ItemStack pastry = CulturedDairyTests.craft(level, new ItemStack(BakeryOvenTests.dough()), butter, butter);
        helper.assertTrue(pastry.is(Pastries.PUFF_PASTRY.get()) && pastry.getCount() == 2,
                "dough folded round two butters makes two Puff Pastry, got " + pastry);

        ItemStack puff = new ItemStack(Pastries.PUFF_PASTRY.get());
        Item croissant = foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "croissantitem") : Pastries.CROISSANT.get();
        assertBakes(helper, level, croissant, 2, puff, new ItemStack(Items.EGG));
        assertBakes(helper, level, Pastries.CHOCOLATE_CROISSANT.get(), 2, puff, new ItemStack(ChocolateMaking.DARK_CHOCOLATE.get()));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void danishesAreFilledWithJamOrCheese(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack puff = new ItemStack(Pastries.PUFF_PASTRY.get());
        ItemStack sugar = new ItemStack(Items.SUGAR);
        List<ItemStack> left = assertBakes(helper, level, Pastries.FRUIT_DANISH.get(), 2, puff, new ItemStack(Canning.BERRY_JAM.get()), sugar);
        helper.assertTrue(left.size() == 1 && left.get(0).is(Canning.GLASS_JAR.get()), "the jam's jar comes back, got " + left);
        Item cheeseDanish = foodExtended()
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cheesedanishitem") : Pastries.CHEESE_DANISH.get();
        assertBakes(helper, level, cheeseDanish, 2, puff, new ItemStack(Dairy.AGED_CHEESE.get()), sugar);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cinnamonRollsAndBananaBread(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item rolls = foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cinnamonrollitem") : Pastries.CINNAMON_ROLL.get();
        assertBakes(helper, level, rolls, 4, new ItemStack(BakeryOvenTests.dough()), new ItemStack(CulturedDairyTests.butterItem()),
                new ItemStack(SpiceGarden.GROUND_CINNAMON.get()), new ItemStack(Items.SUGAR));
        // Bananas from a Potted Banana Plant (HarvestCraft Trees' when it's installed) bake Banana Bread in any game.
        ItemStack banana = new ItemStack(BananaPlantBlock.produce());
        assertBakes(helper, level, Pastries.BANANA_BREAD.get(), 2, new ItemStack(BakeryOvenTests.batter()), banana, banana,
                new ItemStack(Items.SUGAR));
        ItemStack ownBanana = new ItemStack(GreenhouseFruits.BANANA.get());
        assertBakes(helper, level, Pastries.BANANA_BREAD.get(), 2, new ItemStack(BakeryOvenTests.batter()), ownBanana, ownBanana,
                new ItemStack(Items.SUGAR));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHoneyCakeIsEatenASliceAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack batter = new ItemStack(BakeryOvenTests.batter());
        List<ItemStack> left = assertBakes(helper, level, Pastries.HONEY_CAKE_ITEM.get(), 1, batter, batter, new ItemStack(Items.HONEY_BOTTLE),
                new ItemStack(Items.EGG));
        helper.assertTrue(left.size() == 1 && left.get(0).is(Items.GLASS_BOTTLE), "the honey's bottle comes back, got " + left);

        helper.setBlock(CAKE.below(), Blocks.STONE);
        helper.setBlock(CAKE, Pastries.HONEY_CAKE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(6);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 6 + HoneyCakeBlock.NUTRITION,
                "a slice fills " + HoneyCakeBlock.NUTRITION + ", food is " + player.getFoodData().getFoodLevel());

        // Candles don't go on a honey cake, even a whole one.
        helper.setBlock(CAKE, Pastries.HONEY_CAKE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CANDLE));
        helper.useBlock(CAKE, player);
        helper.assertBlockPresent(Pastries.HONEY_CAKE.get(), CAKE);
        helper.succeed();
    }
}
