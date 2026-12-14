package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.hearth.PizzaBlock;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Stone Hearth Oven: its fire, the heat its dome holds, what bakes at which heat, the Bread Peel, and pizzas. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HearthOvenTests {
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);
    /** How long Firewood burns, and so how much heat a piece puts in the dome at the default rate. */
    private static final int FIREWOOD = 400;

    private HearthOvenTests() {
    }

    @GameTest(template = "empty")
    public static void aFireHeatsTheDomeAndTheDomeHoldsTheHeat(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Flint and steel won't light an empty oven.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(OVEN, player);
        helper.assertBlockProperty(OVEN, HearthOvenBlock.LIT, false);
        helper.assertTrue(helper.getBlockState(OVEN.north()).isAir(), "no fire is set beside it");

        // Coal isn't hearth fuel; Firewood is, by hand.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
        helper.useBlock(OVEN, player);
        helper.assertTrue(!oven.hasFuel(), "coal doesn't go in");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Woodlot.FIREWOOD.get(), 2));
        helper.useBlock(OVEN, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && oven.getItems().getStackInSlot(HearthOvenBlockEntity.FUEL).getCount() == 2,
                "two firewood go in");
        helper.assertBlockProperty(OVEN, HearthOvenBlock.FUELED, true);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(OVEN, player);
        helper.assertBlockProperty(OVEN, HearthOvenBlock.LIT, true);
        helper.assertTrue(oven.heatLevel() == HeatLevel.COLD, "it starts cold");

        // A degree a tick while the wood burns: hot after 500 ticks, searing once both pieces have burned.
        tick(oven, 500);
        helper.assertTrue(oven.getHeat() == 500 && oven.heatLevel() == HeatLevel.HOT, "hot after 500 ticks, got " + oven.getHeat());
        helper.assertBlockProperty(OVEN, HearthOvenBlock.HEAT, HeatLevel.HOT.ordinal());
        tick(oven, 2 * FIREWOOD - 500);
        helper.assertTrue(oven.getHeat() == 2 * FIREWOOD && oven.heatLevel() == HeatLevel.SEARING, "searing, got " + oven.getHeat());
        helper.assertTrue(!oven.isLit() && !oven.hasFuel(), "the fire has burned out");
        helper.assertBlockProperty(OVEN, HearthOvenBlock.LIT, false);

        // The dome holds its heat a good while after: a degree every hearthCoolingTicks (5).
        tick(oven, 500);
        helper.assertTrue(oven.getHeat() == 2 * FIREWOOD - 100, "it cools slowly, got " + oven.getHeat());
        helper.assertTrue(oven.heatLevel() == HeatLevel.HOT, "and is still hot");

        // Fuel put on the warm coals catches by itself.
        oven.addFuel(new ItemStack(Woodlot.FIREWOOD.get()), false);
        oven.tick();
        helper.assertTrue(oven.isLit(), "the coals light it");
        helper.assertBlockProperty(OVEN, HearthOvenBlock.LIT, true);

        // A shovel rakes the fire out, and then the coals don't light new fuel.
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
        helper.useBlock(OVEN, player);
        helper.assertBlockProperty(OVEN, HearthOvenBlock.LIT, false);
        oven.tick();
        helper.assertTrue(!oven.isLit(), "raked out");
        oven.addFuel(new ItemStack(Woodlot.FIREWOOD.get()), false);
        tick(oven, 5);
        helper.assertTrue(!oven.isLit(), "the raked coals don't light the fuel");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(OVEN, player);
        oven.tick();
        helper.assertTrue(oven.isLit(), "but flint and steel does");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void charcoalHeatsTheDomeFaster(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        helper.assertTrue(oven.addFuel(new ItemStack(Items.CHARCOAL, 20), false) == HearthOvenBlockEntity.FUEL_CAPACITY, "it holds 16 fuel");
        helper.setBlock(OVEN, helper.getBlockState(OVEN).setValue(HearthOvenBlock.LIT, true));
        tick(oven, 400);
        helper.assertTrue(oven.getHeat() == 600, "charcoal heats it half as fast again, got " + oven.getHeat());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doughBakesIntoACountryLoafOnlyWhenTheOvenIsHot(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BakeryOvenTests.dough(), 6));
        for (int i = 0; i < 5; i++) {
            helper.useBlock(OVEN, player);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "four dough go on the hearth, one to a spot");
        helper.assertTrue(!oven.bakes(new ItemStack(Items.COBBLESTONE)), "stone doesn't bake");

        // A warm oven doesn't bake bread.
        oven.setHeat(400);
        tick(oven, 100);
        helper.assertTrue(oven.progress(0) == 0 && !oven.isDone(0), "a warm oven doesn't bake bread");

        // A hot one does, all four at once.
        oven.setHeat(HeatLevel.MAX);
        tick(oven, 599);
        helper.assertTrue(!oven.isDone(0), "not done a tick early");
        oven.tick();
        int today = Staleness.today(helper.getLevel());
        for (int spot = 0; spot < HearthOvenBlockEntity.SPOTS; spot++) {
            ItemStack baked = oven.spot(spot);
            helper.assertTrue(oven.isDone(spot) && baked.is(Hearth.COUNTRY_LOAF.get()), "a country loaf on spot " + spot + ", got " + baked);
            helper.assertTrue(Integer.valueOf(today).equals(baked.get(BreadBoxes.BAKED_DAY.get())), "fresh out of the oven today");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPizzaNeedsASearingOven(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        helper.assertTrue(oven.putOnHearth(new ItemStack(Hearth.Pizza.CHEESE.raw().get()), false), "a raw pizza goes on");
        oven.setHeat(HeatLevel.SEARING.min() - 1);
        tick(oven, 300);
        helper.assertTrue(!oven.isDone(0) && oven.progress(0) == 0, "a merely hot oven doesn't bake pizza");
        oven.setHeat(HeatLevel.MAX);
        tick(oven, 200);
        helper.assertTrue(oven.isDone(0) && oven.spot(0).is(Hearth.Pizza.CHEESE.item().get()), "pizza in 200 ticks, got " + oven.spot(0));
        // Potatoes bake when it's only warm.
        helper.assertTrue(oven.putOnHearth(new ItemStack(Items.POTATO), false), "a potato goes on");
        oven.setHeat(HeatLevel.WARM.min() + 100);
        tick(oven, 400);
        helper.assertTrue(oven.isDone(1) && oven.spot(1).is(Items.BAKED_POTATO), "a baked potato, got " + oven.spot(1));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBreadPeelTakesBreadOutAndABareHandGetsBurned(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        oven.putOnHearth(new ItemStack(BakeryOvenTests.dough()), false);
        oven.setHeat(HeatLevel.MAX);
        tick(oven, 600);
        helper.assertTrue(oven.heatLevel().ordinal() >= HeatLevel.HOT.ordinal(), "still hot");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Hearth.BREAD_PEEL.get()));
        helper.useBlock(OVEN, player);
        helper.assertTrue(player.getInventory().countItem(Hearth.COUNTRY_LOAF.get()) == 1, "the peel takes the loaf out");
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "without a burn");

        oven.putOnHearth(new ItemStack(BakeryOvenTests.dough()), false);
        oven.setHeat(HeatLevel.MAX);
        tick(oven, 600);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(OVEN, player);
        helper.assertTrue(player.getInventory().countItem(Hearth.COUNTRY_LOAF.get()) == 2, "a bare hand takes it out too");
        helper.assertTrue(player.getHealth() == player.getMaxHealth() - 1, "but gets burned, health " + player.getHealth());

        // Nothing to take out: nothing happens to the hand.
        player.setHealth(player.getMaxHealth());
        helper.useBlock(OVEN, player);
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "an empty hearth doesn't burn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedTheHearthAndTakeOnlyWhatsBaked(GameTestHelper helper) {
        HearthOvenBlockEntity oven = oven(helper);
        IItemHandler above = handler(helper, Direction.UP);
        IItemHandler side = handler(helper, Direction.EAST);
        IItemHandler below = handler(helper, Direction.DOWN);
        helper.assertTrue(above != null && side != null && below != null, "the oven should take hoppers");

        helper.assertTrue(above.insertItem(0, new ItemStack(BakeryOvenTests.dough(), 3), false).getCount() == 2, "one dough to a spot from above");
        helper.assertTrue(above.insertItem(1, new ItemStack(Woodlot.FIREWOOD.get()), false).getCount() == 1, "firewood isn't put on the hearth");
        helper.assertTrue(above.insertItem(HearthOvenBlockEntity.FUEL, new ItemStack(Woodlot.FIREWOOD.get()), false).getCount() == 1,
                "nor in the firebox from above");
        helper.assertTrue(side.insertItem(HearthOvenBlockEntity.FUEL, new ItemStack(Woodlot.FIREWOOD.get(), 4), false).isEmpty(),
                "fuel goes in from the side");
        helper.assertTrue(side.insertItem(1, new ItemStack(BakeryOvenTests.dough()), false).getCount() == 1, "but not dough");

        helper.assertTrue(below.extractItem(0, 1, false).isEmpty(), "dough isn't taken out");
        helper.assertTrue(below.extractItem(HearthOvenBlockEntity.FUEL, 1, false).isEmpty(), "nor fuel");
        oven.setHeat(HeatLevel.MAX);
        tick(oven, 600);
        ItemStack loaf = below.extractItem(0, 1, false);
        helper.assertTrue(loaf.is(Hearth.COUNTRY_LOAF.get()), "the loaf comes out below, got " + loaf);
        helper.assertTrue(oven.spot(0).isEmpty(), "leaving the spot free");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPizzaIsEatenASliceAtATime(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Hearth.Pizza.SAUSAGE.block().get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(0);
        for (int slice = 1; slice < PizzaBlock.SLICES; slice++) {
            helper.useBlock(pos, player);
            helper.assertBlockProperty(pos, PizzaBlock.BITES, slice);
        }
        helper.assertTrue(player.getFoodData().getFoodLevel() == 3 * Hearth.Pizza.SAUSAGE.sliceNutrition(), "three slices eaten");
        helper.useBlock(pos, player);
        helper.assertBlockNotPresent(Hearth.Pizza.SAUSAGE.block().get(), pos);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 4 * Hearth.Pizza.SAUSAGE.sliceNutrition(), "the last slice takes it away");

        // A full player doesn't take a slice.
        helper.setBlock(pos, Hearth.Pizza.CHEESE.block().get());
        player.getFoodData().setFoodLevel(20);
        helper.useBlock(pos, player);
        helper.assertBlockProperty(pos, PizzaBlock.BITES, 0);
        helper.succeed();
    }

    // --- Helpers

    private static HearthOvenBlockEntity oven(GameTestHelper helper) {
        helper.setBlock(OVEN, Hearth.HEARTH_OVEN.get().defaultBlockState().setValue(HearthOvenBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(OVEN);
    }

    private static IItemHandler handler(GameTestHelper helper, Direction side) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(OVEN), side);
    }

    private static void tick(HearthOvenBlockEntity oven, int ticks) {
        for (int i = 0; i < ticks; i++) {
            oven.tick();
        }
    }
}
