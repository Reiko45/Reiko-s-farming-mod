package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.planter.Planters;
import io.github.reiko45.reikosfarming.pottery.FiringRecipe;
import io.github.reiko45.reikosfarming.pottery.Pottery;
import io.github.reiko45.reikosfarming.pottery.PotteryKilnBlock;
import io.github.reiko45.reikosfarming.pottery.PotteryKilnBlockEntity;
import io.github.reiko45.reikosfarming.pottery.PotteryRecipe;
import io.github.reiko45.reikosfarming.pottery.PottersWheelBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for pottery: the Potter's Wheel, the Pottery Kiln and the Clay Jug. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PotteryTests {
    private static final BlockPos WHEEL = new BlockPos(2, 1, 2);
    private static final BlockPos KILN = new BlockPos(2, 1, 2);

    private PotteryTests() {
    }

    @GameTest(template = "empty")
    public static void wheelThrowsGreenwareFromClay(GameTestHelper helper) {
        helper.setBlock(WHEEL, Pottery.POTTERS_WHEEL.get());
        PottersWheelBlockEntity wheel = helper.getBlockEntity(WHEEL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // The shapes come from the pottery recipes, smallest first: the flower pot is the one it starts on.
        List<RecipeHolder<PotteryRecipe>> shapes = PottersWheelBlockEntity.shapes(helper.getLevel());
        helper.assertTrue(shapes.size() >= 6, "the wheel should know the six shapes, not " + shapes.size());
        helper.assertTrue(wheel.currentShape().orElseThrow().value().result().is(Pottery.UNFIRED_FLOWER_POT.get()),
                "the smallest shape, a flower pot, comes first");

        // A clay ball goes on one at a time; sneaking puts on as many clay blocks as fit.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLAY_BALL, 3));
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getClay() == 1 && player.getMainHandItem().getCount() == 2, "one ball of clay goes on");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLAY, 2));
        player.setShiftKeyDown(true);
        PlayerInteractEvent.RightClickBlock event = rightClick(helper, player, WHEEL);
        helper.assertTrue(event.getUseBlock() == TriState.TRUE, "sneaking with clay still uses the wheel");
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getClay() == 1 + PottersWheelBlockEntity.CLAY_PER_BLOCK && player.getMainHandItem().getCount() == 1,
                "only one clay block fits beside the ball, leaving " + wheel.getClay() + " clay on the wheel");

        // Sneaking with an empty hand picks the next shape: the jug.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.currentShape().orElseThrow().value().result().is(Pottery.UNFIRED_JUG.get()), "the jug comes next");
        player.setShiftKeyDown(false);

        // Kicking the wheel round throws it, a turn at a time.
        int turns = PottersWheelBlockEntity.turnsNeeded();
        for (int turn = 1; turn < turns; turn++) {
            helper.useBlock(WHEEL, player);
        }
        helper.assertTrue(wheel.getTurns() == turns - 1 && player.getInventory().countItem(Pottery.UNFIRED_JUG.get()) == 0,
                "the jug is still being thrown after " + (turns - 1) + " turns");
        helper.useBlock(WHEEL, player);
        helper.assertTrue(player.getInventory().countItem(Pottery.UNFIRED_JUG.get()) == 1, "the last turn throws an unfired jug");
        helper.assertTrue(wheel.getClay() == 3 && wheel.getTurns() == 0, "using 2 of the clay, leaving " + wheel.getClay());

        // A crock takes 4 clay: with 3 the wheel doesn't turn.
        helper.assertTrue(wheel.setShape(ReikosFarming.id("pottery/unfired_crock")), "the wheel throws crocks");
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getTurns() == 0 && wheel.getClay() == 3, "not enough clay for a crock");

        // Breaking the wheel gives the clay back.
        helper.destroyBlock(WHEEL);
        helper.assertItemEntityCountIs(Items.CLAY_BALL, WHEEL, 1.5, 3);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kilnFiresGreenwareOnItsShelves(GameTestHelper helper) {
        helper.setBlock(KILN, Pottery.POTTERY_KILN.get());
        PotteryKilnBlockEntity kiln = helper.getBlockEntity(KILN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Every piece of greenware fires into what it was thrown to be.
        expectFiring(helper, kiln, Pottery.UNFIRED_FLOWER_POT.get(), Items.FLOWER_POT);
        expectFiring(helper, kiln, Pottery.UNFIRED_JUG.get(), Pottery.CLAY_JUG.get());
        expectFiring(helper, kiln, Pottery.UNFIRED_VASE.get(), Floristry.FLOWER_VASE_ITEM.get());
        expectFiring(helper, kiln, Pottery.UNFIRED_CROCK.get(), Fermentation.CROCK_ITEM.get());
        expectFiring(helper, kiln, Pottery.UNFIRED_PLANTER.get(), Planters.TERRACOTTA_PLANTER_ITEM.get());
        expectFiring(helper, kiln, Pottery.UNFIRED_CITRUS_POT.get(), GreenhouseFruits.CITRUS_POT_ITEM.get());
        expectFiring(helper, kiln, Items.CLAY_BALL, Items.BRICK);
        expectFiring(helper, kiln, Items.CLAY, Items.TERRACOTTA);
        expectFiring(helper, kiln, Items.BLUE_TERRACOTTA, Items.BLUE_GLAZED_TERRACOTTA);

        // One jug goes on a shelf; sneaking puts the rest on, four to a shelf.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Pottery.UNFIRED_JUG.get(), 6));
        helper.useBlock(KILN, player);
        player.setShiftKeyDown(true);
        helper.assertTrue(rightClick(helper, player, KILN).getUseBlock() == TriState.TRUE, "sneaking with greenware still loads the kiln");
        helper.useBlock(KILN, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "all six jugs go in");
        helper.assertTrue(kiln.getShelf(0).getCount() == 4 && kiln.getShelf(1).getCount() == 2, "four to a shelf");

        // Without fuel nothing happens.
        for (int tick = 0; tick < 20; tick++) {
            kiln.tick();
        }
        helper.assertFalse(kiln.isLit(), "no fuel, no fire");

        // Coal goes in the firebox, and burns while there's something to fire.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 3));
        helper.useBlock(KILN, player);
        helper.assertTrue(kiln.getFuel().getCount() == 3 && player.getMainHandItem().isEmpty(), "the coal goes in the firebox");
        int time = PotteryKilnBlockEntity.firingTime(kiln.recipeFor(kiln.getShelf(0)).orElseThrow().value());
        for (int tick = 1; tick < time; tick++) {
            kiln.tick();
        }
        helper.assertTrue(kiln.isLit() && kiln.getFuel().getCount() == 2, "the kiln is lit on one coal");
        helper.assertBlockProperty(KILN, PotteryKilnBlock.LIT, true);
        helper.assertTrue(kiln.firedCount() == 0, "not fired yet, " + time + " ticks in all");
        kiln.tick();
        helper.assertTrue(kiln.firedCount() == 6 && kiln.unfiredCount() == 0, "all six are fired at once");
        helper.assertTrue(kiln.getShelf(0).is(Pottery.CLAY_JUG.get()), "into clay jugs");

        // With nothing left to fire, the fire burns out and no more coal is lit.
        for (int tick = 0; tick < 1600; tick++) {
            kiln.tick();
        }
        helper.assertFalse(kiln.isLit(), "the fire burns out");
        helper.assertTrue(kiln.getFuel().getCount() == 2, "and the rest of the coal is kept");

        // Hoppers take only what's fired from below, put greenware in from above and fuel in from the sides.
        IItemHandler below = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(KILN), Direction.DOWN);
        IItemHandler above = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(KILN), Direction.UP);
        IItemHandler side = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(KILN), Direction.EAST);
        helper.assertTrue(below != null && above != null && side != null, "the kiln has item handlers");
        ItemStack out = ItemStack.EMPTY;
        for (int slot = 0; slot < below.getSlots() && out.isEmpty(); slot++) {
            out = below.extractItem(slot, 64, false);
        }
        helper.assertTrue(out.is(Pottery.CLAY_JUG.get()) && out.getCount() == 4, "a hopper takes the fired jugs, got " + out);
        helper.assertTrue(insert(above, new ItemStack(Pottery.UNFIRED_VASE.get())).isEmpty(), "greenware goes in from above");
        helper.assertFalse(insert(above, new ItemStack(Items.COAL)).isEmpty(), "but not fuel");
        helper.assertTrue(insert(side, new ItemStack(Items.COAL)).isEmpty() && kiln.getFuel().getCount() == 3, "fuel goes in from the side");
        helper.assertFalse(insert(side, new ItemStack(Pottery.UNFIRED_VASE.get())).isEmpty(), "but not greenware");
        helper.assertFalse(insert(side, new ItemStack(Items.LAVA_BUCKET)).isEmpty(), "and nothing that leaves a bucket behind");

        // The player takes the rest of the fired jugs; the unfired vase stays.
        helper.useBlock(KILN, player);
        helper.assertTrue(player.getInventory().countItem(Pottery.CLAY_JUG.get()) == 2, "the other two jugs come out");
        helper.assertTrue(kiln.unfiredCount() == 1, "the vase stays to be fired");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void charcoalFiresFaster(GameTestHelper helper) {
        helper.setBlock(KILN, Pottery.POTTERY_KILN.get());
        PotteryKilnBlockEntity kiln = helper.getBlockEntity(KILN);
        kiln.addWare(new ItemStack(Pottery.UNFIRED_CROCK.get()), false);
        kiln.addFuel(new ItemStack(Items.CHARCOAL, 2));
        int time = PotteryKilnBlockEntity.firingTime(kiln.recipeFor(kiln.getShelf(0)).orElseThrow().value());
        int ticks = 0;
        while (kiln.firedCount() == 0 && ticks < time) {
            kiln.tick();
            ticks++;
        }
        helper.assertTrue(kiln.firedCount() == 1 && ticks < time, "charcoal should fire the crock in under " + time + " ticks, took " + ticks);
        helper.assertTrue(kiln.getShelf(0).is(Fermentation.CROCK_ITEM.get()), "into a crock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clayJugCarriesWaterLikeABucket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // An empty jug fills from a water source block.
        BlockPos pond = new BlockPos(1, 1, 1);
        helper.setBlock(pond, Blocks.WATER);
        Vec3 over = helper.absoluteVec(Vec3.atBottomCenterOf(pond).add(0, 1.1, 0));
        player.moveTo(over.x, over.y, over.z, 0.0F, 90.0F); // looking straight down
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Pottery.CLAY_JUG.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND,
                player.getMainHandItem().use(level, player, InteractionHand.MAIN_HAND).getObject());
        helper.assertTrue(player.getMainHandItem().is(Pottery.WATER_JUG.get()), "the jug fills at the water, got " + player.getMainHandItem());
        helper.assertBlockNotPresent(Blocks.WATER, pond);

        // Poured into a cauldron it fills it, and comes back an empty jug with no bucket appearing.
        BlockPos cauldron = new BlockPos(3, 1, 3);
        helper.setBlock(cauldron, Blocks.CAULDRON);
        PlayerInteractEvent.RightClickBlock event = rightClick(helper, player, cauldron);
        helper.assertTrue(event.isCanceled(), "the cauldron takes the jug's water");
        helper.assertTrue(helper.getBlockState(cauldron).is(Blocks.WATER_CAULDRON)
                && helper.getBlockState(cauldron).getValue(LayeredCauldronBlock.LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL,
                "filling it to the top");
        helper.assertTrue(player.getMainHandItem().is(Pottery.CLAY_JUG.get()), "the jug comes back empty, got " + player.getMainHandItem());
        helper.assertTrue(player.getInventory().countItem(Items.BUCKET) == 0 && player.getInventory().countItem(Items.WATER_BUCKET) == 0,
                "and no bucket is made");

        // And an empty jug draws it back out.
        event = rightClick(helper, player, cauldron);
        helper.assertTrue(event.isCanceled() && player.getMainHandItem().is(Pottery.WATER_JUG.get()), "the jug draws the water back up");
        helper.assertBlockPresent(Blocks.CAULDRON, cauldron);
        // An empty jug on an empty cauldron does nothing special.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Pottery.CLAY_JUG.get()));
        helper.assertFalse(rightClick(helper, player, cauldron).isCanceled(), "nothing to draw from an empty cauldron");

        // Pipes and tanks see a jug as a bucket of water.
        ItemStack full = new ItemStack(Pottery.WATER_JUG.get());
        IFluidHandlerItem handler = full.getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(handler != null && handler.getFluidInTank(0).getAmount() == 1000, "a full jug holds a bucket of water");
        helper.assertTrue(handler.drain(500, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "it pours all or nothing");
        helper.assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000, "a bucket's worth pours out");
        helper.assertTrue(handler.getContainer().is(Pottery.CLAY_JUG.get()), "leaving an empty jug");
        IFluidHandlerItem empty = handler.getContainer().getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(empty.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "no lava in a clay jug");
        helper.assertTrue(empty.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                && empty.getContainer().is(Pottery.WATER_JUG.get()), "water fills it back up");
        helper.succeed();
    }

    // --- Helpers

    private static void expectFiring(GameTestHelper helper, PotteryKilnBlockEntity kiln, Item greenware, Item fired) {
        FiringRecipe recipe = kiln.recipeFor(new ItemStack(greenware)).map(RecipeHolder::value).orElse(null);
        helper.assertTrue(recipe != null && recipe.result().is(fired), greenware + " should fire into " + fired);
    }

    private static ItemStack insert(IItemHandler handler, ItemStack stack) {
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            stack = handler.insertItem(slot, stack, false);
        }
        return stack;
    }

    private static PlayerInteractEvent.RightClickBlock rightClick(GameTestHelper helper, Player player, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }
}
