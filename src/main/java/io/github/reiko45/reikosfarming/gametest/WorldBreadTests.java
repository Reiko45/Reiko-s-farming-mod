package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import io.github.reiko45.reikosfarming.worldbread.GriddleBlock;
import io.github.reiko45.reikosfarming.worldbread.GriddleBlockEntity;
import io.github.reiko45.reikosfarming.worldbread.GriddleRecipe;
import io.github.reiko45.reikosfarming.worldbread.SteamerBlock;
import io.github.reiko45.reikosfarming.worldbread.SteamerBlockEntity;
import io.github.reiko45.reikosfarming.worldbread.WorldBreads;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for bread from around the world: the Griddle, the Bamboo Steamer, and the new breads in the ovens. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldBreadTests {
    /** The griddle stands on a campfire at the floor of the test. */
    private static final BlockPos GRIDDLE = new BlockPos(2, 2, 2);
    /** The steamers stand on a cauldron that stands on a campfire. */
    private static final BlockPos FIRE = new BlockPos(1, 1, 1);
    private static final BlockPos POT = FIRE.above();
    private static final BlockPos STEAMER = POT.above();
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);

    private WorldBreadTests() {
    }

    /** HarvestCraft's tortilla when Food Extended is there, otherwise this mod's Corn Tortilla. */
    private static Item cornTortilla() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "tortillaitem")
                : WorldBreads.CORN_TORTILLA.get();
    }

    private static GriddleBlockEntity griddle(GameTestHelper helper, boolean lit) {
        helper.setBlock(GRIDDLE.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(GRIDDLE, WorldBreads.GRIDDLE.get());
        return helper.getBlockEntity(GRIDDLE);
    }

    private static SteamerBlockEntity steamer(GameTestHelper helper, int water) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(POT, water == 0 ? Blocks.CAULDRON.defaultBlockState()
                : Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, water));
        helper.setBlock(STEAMER, WorldBreads.BAMBOO_STEAMER.get());
        return helper.getBlockEntity(STEAMER);
    }

    @GameTest(template = "empty")
    public static void theGriddleCooksMasaIntoTortillasOnlyOverAFire(GameTestHelper helper) {
        GriddleBlockEntity griddle = griddle(helper, false);
        helper.assertTrue(griddle.put(new ItemStack(WorldBreads.MASA_DOUGH.get())), "masa goes on the griddle");
        helper.assertFalse(griddle.put(new ItemStack(Items.STICK)), "a stick doesn't cook on a griddle");
        griddle.cook(GriddleRecipe.DEFAULT_TIME * 3);
        helper.assertTrue(griddle.isCooking(0), "masa on a cold griddle stays masa, got " + griddle.items().get(0));
        helper.assertFalse(helper.getBlockState(GRIDDLE).getValue(GriddleBlock.SIZZLING), "a cold griddle doesn't sizzle");

        helper.setBlock(GRIDDLE.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        griddle.cook(GriddleRecipe.DEFAULT_TIME - CookSpotsBlockEntity.STEP);
        helper.assertTrue(griddle.isCooking(0), "not done a step early");
        helper.assertTrue(helper.getBlockState(GRIDDLE).getValue(GriddleBlock.SIZZLING), "a hot griddle sizzles");
        griddle.cook(CookSpotsBlockEntity.STEP);
        List<ItemStack> taken = griddle.takeCooked();
        helper.assertTrue(taken.size() == 1 && taken.get(0).is(cornTortilla()) && taken.get(0).getCount() == 2,
                "masa cooks into two tortillas, got " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGriddleCooksEachDoughItsOwnWayFourAtATime(GameTestHelper helper) {
        GriddleBlockEntity griddle = griddle(helper, true);
        assertCooksInto(helper, griddle, new ItemStack(BakeryOvenTests.dough()), WorldBreads.FLOUR_TORTILLA.get());
        assertCooksInto(helper, griddle, new ItemStack(WorldBreads.SODA_BREAD_DOUGH.get()), WorldBreads.SODA_FARL.get());
        assertCooksInto(helper, griddle, Ingredient.of(CornDrying.CORNMEAL_TAG).getItems()[0], WorldBreads.JOHNNYCAKE.get());
        assertCooksInto(helper, griddle, new ItemStack(BakeryOvenTests.batter()), WorldBreads.CRUMPET.get());

        // A player lays four on it, one a right-click, and takes them all off cooked with an empty hand.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WorldBreads.MASA_DOUGH.get(), 6));
        for (int i = 0; i < CookSpotsBlockEntity.SLOTS + 1; i++) {
            helper.useBlock(GRIDDLE, player);
        }
        helper.assertTrue(griddle.cookingCount() == CookSpotsBlockEntity.SLOTS, "four masa on the griddle, got " + griddle.cookingCount());
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "the fifth stays in hand, got " + player.getMainHandItem());
        griddle.cook(GriddleRecipe.DEFAULT_TIME);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(GRIDDLE, player);
        int tortillas = player.getInventory().countItem(cornTortilla());
        helper.assertTrue(tortillas == CookSpotsBlockEntity.SLOTS * 2 && griddle.freeSlot() == 0, "eight tortillas taken off, got " + tortillas);
        helper.succeed();
    }

    private static void assertCooksInto(GameTestHelper helper, GriddleBlockEntity griddle, ItemStack stack, Item expected) {
        ItemStack cooked = griddle.cookedForm(stack);
        helper.assertTrue(cooked.is(expected) && cooked.getCount() == 2, stack + " should cook into two " + expected + ", got " + cooked);
    }

    @GameTest(template = "empty")
    public static void steamersNeedACauldronOfWaterOverAFireAndStackThreeHigh(GameTestHelper helper) {
        SteamerBlockEntity steamer = steamer(helper, 0);
        helper.assertTrue(steamer.put(new ItemStack(BakeryOvenTests.dough())), "dough goes in the steamer");
        steamer.cook(1000);
        helper.assertTrue(steamer.isCooking(0), "an empty cauldron makes no steam, got " + steamer.items().get(0));

        helper.setBlock(POT, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        steamer.cook(300);
        helper.assertTrue(steamer.isCooked(0) && steamer.items().get(0).is(WorldBreads.STEAMED_BUN.get()),
                "dough steams into a bun, got " + steamer.items().get(0));

        // Up to three steamers share the steam; a fourth gets none. Only the top one wears the lid.
        for (int tier = 1; tier < 4; tier++) {
            helper.setBlock(STEAMER.above(tier), WorldBreads.BAMBOO_STEAMER.get());
        }
        SteamerBlockEntity third = helper.getBlockEntity(STEAMER.above(2));
        SteamerBlockEntity fourth = helper.getBlockEntity(STEAMER.above(3));
        helper.assertTrue(third.isWorking(), "the third steamer up still gets steam");
        helper.assertFalse(fourth.isWorking(), "a fourth steamer is too high for the steam");
        helper.assertFalse(helper.getBlockState(STEAMER).getValue(SteamerBlock.LID), "a steamer with another on it has no lid");
        helper.assertTrue(helper.getBlockState(STEAMER.above(3)).getValue(SteamerBlock.LID), "the top steamer has the lid");

        // A cold fire, no steam.
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertFalse(steamer.isWorking(), "no steam over a cold fire");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steamingBoilsTheWaterAway(GameTestHelper helper) {
        SteamerBlockEntity steamer = steamer(helper, 3);
        int perLevel = SteamerBlockEntity.waterUse();
        helper.assertTrue(perLevel > 0, "steaming uses water by default");
        int steamed = 0;
        while (steamed < perLevel) {
            for (int i = 0; i < CookSpotsBlockEntity.SLOTS; i++) {
                steamer.put(new ItemStack(WorldBreads.RAW_DUMPLINGS.get()));
            }
            steamer.cook(300);
            List<ItemStack> done = steamer.takeCooked();
            helper.assertTrue(done.size() == CookSpotsBlockEntity.SLOTS && done.stream().allMatch(stack -> stack.is(WorldBreads.DUMPLINGS.get())),
                    "four lots of dumplings, got " + done);
            steamed += done.size();
            if (steamed < perLevel) {
                helper.assertBlockProperty(POT, LayeredCauldronBlock.LEVEL, 3);
            }
        }
        helper.assertBlockProperty(POT, LayeredCauldronBlock.LEVEL, 2);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tortillasFoldIntoTacosAndQuesadillas(GameTestHelper helper) {
        ItemStack tortilla = new ItemStack(WorldBreads.CORN_TORTILLA.get());
        ItemStack cheese = Ingredient.of(ModTags.Items.CHEESE).getItems()[0];
        Item taco = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "tacoitem") : WorldBreads.TACO.get();
        Item quesadilla = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "quesadillaitem") : WorldBreads.QUESADILLA.get();
        assertCrafts(helper, List.of(tortilla, new ItemStack(Items.COOKED_BEEF), new ItemStack(Items.CARROT)), taco);
        assertCrafts(helper, List.of(tortilla, cheese, cheese), quesadilla);
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, List<ItemStack> grid, Item expected) {
        CraftingInput input = CraftingInput.of(grid.size(), 1, grid);
        ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(result.is(expected), grid + " should make " + expected + ", made " + result);
    }

    @GameTest(template = "empty")
    public static void challahAndSodaBreadBakeOnAHotHearth(GameTestHelper helper) {
        helper.setBlock(OVEN, Hearth.HEARTH_OVEN.get().defaultBlockState().setValue(HearthOvenBlock.FACING, Direction.NORTH));
        HearthOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        helper.assertTrue(oven.putOnHearth(new ItemStack(WorldBreads.CHALLAH_BRAID.get()), false), "a challah braid goes on");
        helper.assertTrue(oven.putOnHearth(new ItemStack(WorldBreads.SODA_BREAD_DOUGH.get()), false), "soda bread dough goes on");
        oven.setHeat(HeatLevel.MAX);
        for (int i = 0; i < 600; i++) {
            oven.tick();
        }
        helper.assertTrue(oven.isDone(0) && oven.spot(0).is(WorldBreads.CHALLAH.get()), "a challah, got " + oven.spot(0));
        helper.assertTrue(oven.isDone(1) && oven.spot(1).is(WorldBreads.SODA_BREAD.get()), "a soda bread, got " + oven.spot(1));
        helper.succeed();
    }
}
