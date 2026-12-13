package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlock;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for the Bakery Oven: whole batches, the fire, its shelves, hoppers, its screen, and HarvestCraft's bakeware recipes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BakeryOvenTests {
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);

    private BakeryOvenTests() {
    }

    /** HarvestCraft's Dough when Food Core is there, otherwise this mod's. Both are in c:dough. */
    static Item dough() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "doughitem")
                : Bakery.DOUGH.get();
    }

    /** HarvestCraft's Batter when Food Core is there, otherwise this mod's. Both are in c:batter. */
    static Item batter() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "batteritem")
                : Bakery.BATTER.get();
    }

    private static BakeryOvenBlockEntity oven(GameTestHelper helper) {
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        return helper.getBlockEntity(OVEN);
    }

    private static void bake(BakeryOvenBlockEntity oven, int ticks) {
        for (int i = 0; i < ticks; i++) {
            oven.tick();
        }
    }

    private static int countOnShelves(BakeryOvenBlockEntity oven, Item item) {
        int count = 0;
        for (int slot = BakeryOvenBlockEntity.FIRST_OUTPUT; slot < BakeryOvenBlockEntity.SLOTS; slot++) {
            ItemStack stack = oven.getItems().getStackInSlot(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @GameTest(template = "empty")
    public static void ovenBakesAWholeBatchOfBreadAtOnce(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        helper.assertTrue(items.insertItem(0, new ItemStack(dough(), 8), false).isEmpty(), "dough goes in");
        helper.assertTrue(items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL), false).isEmpty(), "coal goes in the firebox");
        bake(oven, 1);
        helper.assertTrue(oven.isBaking() && items.getStackInSlot(0).isEmpty(), "all eight dough should go in as one batch");
        helper.assertTrue(oven.bakingResult().is(Items.BREAD) && oven.bakingResult().getCount() == 8, "baking eight loaves, is " + oven.bakingResult());
        helper.assertTrue(items.getStackInSlot(BakeryOvenBlockEntity.FUEL).isEmpty() && oven.isLit(), "the coal should be burning");
        helper.assertBlockProperty(OVEN, BakeryOvenBlock.LIT, true);
        helper.assertTrue(oven.getStatus() == BakeryOvenBlockEntity.Status.BAKING, "it should say it's baking");
        bake(oven, oven.getBakeTime() - 2);
        helper.assertTrue(countOnShelves(oven, Items.BREAD) == 0, "the bread isn't done a tick early");
        bake(oven, 2);
        helper.assertTrue(countOnShelves(oven, Items.BREAD) == 8, "eight loaves should come out together, has " + countOnShelves(oven, Items.BREAD));
        helper.assertTrue(!oven.isBaking() && oven.getStatus() == BakeryOvenBlockEntity.Status.EMPTY, "then it's empty");
        // Sneaking with an empty hand takes all the baking off the shelves.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(OVEN, player);
        helper.assertTrue(player.getInventory().countItem(Items.BREAD) == 8 && countOnShelves(oven, Items.BREAD) == 0, "the bread should be taken");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batchesAreCappedAndCakesWaitForRoomOnTheShelves(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(batter(), 20), false);
        items.insertItem(1, new ItemStack(Items.SUGAR, 10), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 8), false);
        bake(oven, 1);
        int batch = BakeryOvenBlockEntity.batchSize();
        helper.assertTrue(oven.bakingResult().is(Items.CAKE) && oven.bakingResult().getCount() == batch,
                "two batter and a sugar bake a cake, " + batch + " at a time; baking " + oven.bakingResult());
        helper.assertTrue(items.getStackInSlot(0).getCount() == 20 - 2 * batch && items.getStackInSlot(1).getCount() == 10 - batch,
                "the batch takes its batter and sugar at once");
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, Items.CAKE) == batch, "the cakes go on the shelves, one to a shelf");
        // Two cakes' worth is left, but there's only room for one more on nine shelves.
        int room = BakeryOvenBlockEntity.OUTPUT_SLOTS - batch;
        helper.assertTrue(oven.isBaking() && oven.bakingResult().getCount() == Math.min(room, 2), "the next batch fits the room left, is " + oven.bakingResult());
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, Items.CAKE) == batch + Math.min(room, 2), "and comes out");
        if (room < 2) {
            helper.assertTrue(!oven.isBaking() && oven.getStatus() == BakeryOvenBlockEntity.Status.FULL, "then it waits for room, is " + oven.getStatus());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noFireNoBakingAndMismatchesBakeNothing(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(dough(), 2), false);
        bake(oven, 5);
        helper.assertTrue(!oven.isBaking() && oven.getStatus() == BakeryOvenBlockEntity.Status.NO_FUEL, "no fuel, no baking: " + oven.getStatus());
        helper.assertTrue(items.getStackInSlot(0).getCount() == 2, "the dough waits in the grid");
        helper.assertTrue(oven.shownItem().is(Items.BREAD) && oven.shownItem().getCount() == 2, "it shows what it would bake");
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.OAK_PLANKS), false);
        bake(oven, 1);
        helper.assertTrue(oven.isBaking() && oven.isLit(), "with wood in the firebox it bakes");
        // A plank burns for 15 seconds, half the time the bread takes: then the bread waits for more fuel.
        bake(oven, 400);
        helper.assertTrue(oven.isBaking() && !oven.isLit() && oven.getStatus() == BakeryOvenBlockEntity.Status.WAITING
                && oven.getProgress() < oven.getBakeTime(), "the fire went out half way, so the bread waits: " + oven.getStatus());
        helper.assertBlockProperty(OVEN, BakeryOvenBlock.LIT, false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL), false);
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, Items.BREAD) == 2, "with more fuel it finishes the two loaves");
        oven.takeBaked();
        // Berries and an egg make nothing, and things that bake into nothing don't go in at all.
        items.insertItem(0, new ItemStack(Items.SWEET_BERRIES), false);
        items.insertItem(1, new ItemStack(Items.EGG), false);
        bake(oven, 1);
        helper.assertTrue(oven.getStatus() == BakeryOvenBlockEntity.Status.NO_RECIPE, "berries and an egg bake nothing, is " + oven.getStatus());
        helper.assertTrue(items.insertItem(2, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt doesn't go in");
        helper.assertTrue(items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(dough()), false).getCount() == 1, "dough isn't fuel");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void piesBakeFromDoughFruitAndSugar(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false);
        // Pumpkin pie: two from a dough, a pumpkin, a sugar and an egg; molasses sweetens it as well as sugar.
        items.insertItem(0, new ItemStack(dough(), 3), false);
        items.insertItem(1, new ItemStack(Items.PUMPKIN, 3), false);
        items.insertItem(2, new ItemStack(Items.EGG, 3), false);
        items.insertItem(3, new ItemStack(io.github.reiko45.reikosfarming.cane.CanePressing.MOLASSES.get(), 3), false);
        bake(oven, 1);
        helper.assertTrue(oven.bakingResult().is(Items.PUMPKIN_PIE) && oven.bakingResult().getCount() == 6,
                "three batches of two pumpkin pies, is " + oven.bakingResult());
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, Items.PUMPKIN_PIE) == 6, "six pies come out");
        // Apple pie: ours, or HarvestCraft's from its bakeware recipe when Food Core is there.
        Item applePie = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applepieitem")
                : Bakery.APPLE_PIE.get();
        items.insertItem(0, new ItemStack(dough(), 2), false);
        items.insertItem(1, new ItemStack(Items.APPLE, 2), false);
        items.insertItem(2, new ItemStack(Items.SUGAR, 2), false);
        bake(oven, 1);
        helper.assertTrue(oven.bakingResult().is(applePie) && oven.bakingResult().getCount() == 2, "two apple pies, is " + oven.bakingResult());
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, applePie) == 2, "two " + applePie + " come out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ovenBakesHarvestCraftsBakewareRecipes(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        long bakeware = OvenRecipes.all(helper.getLevel()).stream().filter(OvenRecipes.Bake::bakeware).count();
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            helper.assertTrue(bakeware == 0, "without HarvestCraft there are no bakeware recipes, found " + bakeware);
            helper.succeed();
            return;
        }
        helper.assertTrue(bakeware > 100, "HarvestCraft's bakeware recipes should be in the oven, found " + bakeware);
        // Carrot cake: sugar, a carrot and batter, with no bakeware in sight.
        Item carrotCake = MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "carrotcakeitem");
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(Items.SUGAR, 4), false);
        items.insertItem(1, new ItemStack(Items.CARROT, 4), false);
        items.insertItem(2, new ItemStack(batter(), 4), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.CHARCOAL), false);
        bake(oven, 1);
        helper.assertTrue(oven.bakingResult().is(carrotCake) && oven.bakingResult().getCount() == 4, "four carrot cakes, is " + oven.bakingResult());
        bake(oven, oven.getBakeTime());
        helper.assertTrue(countOnShelves(oven, carrotCake) == 4, "the carrot cakes come out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ingredientsCanShareASlotAndEverySlotMustBeUsed(GameTestHelper helper) {
        Ingredient batter = Ingredient.of(batter());
        Ingredient sugar = Ingredient.of(Items.SUGAR);
        List<Ingredient> cake = List.of(batter, batter, sugar);
        List<ItemStack> slots = new ArrayList<>(List.of(new ItemStack(batter(), 7), new ItemStack(Items.SUGAR, 9), ItemStack.EMPTY));
        int[] uses = new int[slots.size()];
        helper.assertTrue(OvenRecipes.batches(cake, slots, 64, uses) == 3 && uses[0] == 2 && uses[1] == 1,
                "seven batter make three cakes, two to a cake");
        // The batter split over two slots: each batter can come from either.
        slots.set(2, new ItemStack(batter(), 5));
        helper.assertTrue(OvenRecipes.batches(cake, slots, 64, null) == 5, "five from batter in two slots of seven and five");
        // Something the recipe doesn't use spoils it.
        slots.set(2, new ItemStack(Items.APPLE));
        helper.assertTrue(OvenRecipes.batches(cake, slots, 64, null) == 0, "an apple left over means it's not a cake");
        helper.assertTrue(OvenRecipes.batches(cake, List.of(new ItemStack(batter(), 4), new ItemStack(Items.SUGAR, 4)), 1, null) == 1,
                "batches stop at the cap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillAndEmptyTheOven(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        IItemHandler top = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(OVEN), Direction.UP);
        IItemHandler side = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(OVEN), Direction.EAST);
        IItemHandler bottom = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(OVEN), Direction.DOWN);
        helper.assertTrue(top != null && side != null && bottom != null, "hoppers should reach the oven on every side");
        helper.assertTrue(top.insertItem(0, new ItemStack(dough(), 4), false).isEmpty(), "dough goes in from above");
        helper.assertTrue(top.insertItem(1, new ItemStack(Items.COAL), false).getCount() == 1, "coal doesn't go in the grid");
        helper.assertTrue(side.insertItem(0, new ItemStack(Items.COAL, 2), false).isEmpty(), "coal goes in from the side");
        helper.assertTrue(side.insertItem(0, new ItemStack(dough()), false).getCount() == 1, "dough doesn't go in the firebox");
        helper.assertTrue(top.extractItem(0, 64, false).isEmpty(), "hoppers don't take the ingredients");
        bake(oven, 1);
        bake(oven, oven.getBakeTime());
        int taken = 0;
        for (int slot = 0; slot < bottom.getSlots(); slot++) {
            ItemStack stack = bottom.extractItem(slot, 64, false);
            helper.assertTrue(stack.isEmpty() || stack.is(Items.BREAD), "only baking comes out below, took " + stack);
            taken += stack.getCount();
        }
        helper.assertTrue(taken == 4, "a hopper below takes the four loaves, took " + taken);
        helper.assertTrue(oven.getItems().getStackInSlot(BakeryOvenBlockEntity.FUEL).getCount() == 1, "and leaves the coal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shiftClickSendsFuelToTheFireboxAndIngredientsToTheGrid(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 5));
        player.getInventory().setItem(10, new ItemStack(dough(), 3));
        AbstractContainerMenu menu = oven.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "the oven should open");
        // The player's main inventory starts right after the oven's slots.
        menu.quickMoveStack(player, BakeryOvenBlockEntity.SLOTS);
        menu.quickMoveStack(player, BakeryOvenBlockEntity.SLOTS + 1);
        helper.assertTrue(oven.getItems().getStackInSlot(BakeryOvenBlockEntity.FUEL).getCount() == 5, "the coal goes in the firebox");
        helper.assertTrue(oven.getItems().getStackInSlot(0).getCount() == 3, "the dough goes in the grid");
        // Broken before it bakes, it gives the dough back.
        bake(oven, 1);
        helper.assertTrue(oven.isBaking(), "the dough is in");
        helper.destroyBlock(OVEN);
        helper.assertItemEntityCountIs(dough(), OVEN, 1.5, 3);
        helper.succeed();
    }
}
