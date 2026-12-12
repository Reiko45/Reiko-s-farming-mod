package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlock;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the chicken coop: hens laying in Nesting Boxes, and the Incubator hatching chicks.
 *
 * <p>Each test removes its chickens and loose items before it ends, so they don't lay in, or crowd,
 * the boxes and incubators of tests running next to it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChickenCoopTests {
    private static final BlockPos BOX = new BlockPos(3, 1, 3);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);
    /** Where a chick steps out of an Incubator at {@link #INCUBATOR} facing north. */
    private static final BlockPos IN_FRONT = INCUBATOR.north();

    private ChickenCoopTests() {
    }

    // --- Nesting Box

    @GameTest(template = "empty")
    public static void henLaysHerEggInTheNestingBox(GameTestHelper helper) {
        NestingBoxBlockEntity box = placeBox(helper);
        Chicken hen = helper.spawn(EntityType.CHICKEN, new BlockPos(1, 1, 1));
        hen.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() == 1, "the hen's egg should be in the box, it holds " + box.eggCount());
            helper.assertTrue(looseEggs(helper).isEmpty(), "no egg should be lying on the ground");
            helper.assertTrue(helper.getBlockState(BOX).getValue(NestingBoxBlock.EGGS) == 1, "the box should show one egg in the straw");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aFullBoxLeavesTheEggOnTheGround(GameTestHelper helper) {
        NestingBoxBlockEntity box = placeBox(helper);
        for (int i = 0; i < NestingBoxBlockEntity.SLOTS; i++) {
            helper.assertTrue(box.lay(new ItemStack(Items.EGG, 16)), "a stack of eggs should fit in slot " + i);
        }
        helper.assertFalse(box.lay(new ItemStack(Items.EGG)), "a 65th egg shouldn't fit");
        Chicken hen = helper.spawn(EntityType.CHICKEN, new BlockPos(1, 1, 1));
        hen.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertFalse(looseEggs(helper).isEmpty(), "with the box full, the hen should lay on the ground");
            helper.assertTrue(box.eggCount() == NestingBoxBlockEntity.SLOTS * 16, "the box should still hold 64 eggs");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aHenFarFromAnyBoxLaysOnTheGround(GameTestHelper helper) {
        placeBox(helper);
        Chicken hen = helper.spawn(EntityType.CHICKEN, new BlockPos(1, 1, 1));
        helper.assertTrue(ChickenCoop.layInNest(hen, new ItemStack(Items.EGG)), "a hen two blocks from the box should lay in it");
        hen.setPos(hen.getX() + Config.NESTING_BOX_RADIUS.get() + 4, hen.getY(), hen.getZ());
        helper.assertFalse(ChickenCoop.layInNest(hen, new ItemStack(Items.EGG)), "a hen out of reach of the box shouldn't lay in it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyHandCollectsTheEggsAndHoppersTakeThem(GameTestHelper helper) {
        NestingBoxBlockEntity box = placeBox(helper);
        box.lay(new ItemStack(Items.EGG, 5));
        helper.assertTrue(helper.getBlockState(BOX).getValue(NestingBoxBlock.EGGS) == 3, "five eggs should show as three in the straw");

        IItemHandler hopper = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BOX), Direction.DOWN);
        helper.assertTrue(hopper != null, "hoppers should reach the box");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.EGG), false).getCount() == 1, "hoppers shouldn't put eggs in; only hens do");
        ItemStack taken = hopper.extractItem(0, 2, false);
        helper.assertTrue(taken.is(Items.EGG) && taken.getCount() == 2, "a hopper should take eggs out, took " + taken);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(BOX, player);
        helper.assertTrue(player.getInventory().countItem(Items.EGG) == 3, "an empty hand should collect the other three eggs");
        helper.assertTrue(box.eggCount() == 0 && helper.getBlockState(BOX).getValue(NestingBoxBlock.EGGS) == 0, "the box should be empty");
        helper.succeed();
    }

    // --- Incubator

    @GameTest(template = "empty")
    public static void anEggHatchesIntoAChickInFront(GameTestHelper helper) {
        IncubatorBlockEntity incubator = placeIncubator(helper);
        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(Items.EGG)) == EntityType.CHICKEN, "a hen's egg should hatch into a chicken");
        helper.assertTrue(incubator.add(new ItemStack(Items.EGG)), "an egg should go in");
        helper.assertTrue(helper.getBlockState(INCUBATOR).getValue(IncubatorBlock.EGGS) == 1, "the incubator should show the egg");
        helper.assertTrue(helper.getBlockState(INCUBATOR).getLightEmission() > 0, "the lamp should light up while it has eggs");

        int hatchTime = Config.INCUBATOR_HATCH_TIME.get();
        helper.assertTrue(incubator.warm(hatchTime - IncubatorBlockEntity.STEP) == 0, "the egg shouldn't hatch early");
        helper.assertTrue(incubator.warm(IncubatorBlockEntity.STEP) == 1, "the egg should hatch once it has been warmed long enough");

        List<Chicken> chicks = helper.getLevel().getEntitiesOfClass(Chicken.class, helper.getBounds());
        helper.assertTrue(chicks.size() == 1 && chicks.getFirst().isBaby(), "one baby chick should have hatched, found " + chicks);
        helper.assertTrue(chicks.getFirst().blockPosition().equals(helper.absolutePos(IN_FRONT)), "the chick should step out in front");
        helper.assertTrue(incubator.eggCount() == 0, "the egg should be gone");
        helper.assertTrue(helper.getBlockState(INCUBATOR).getLightEmission() == 0, "the lamp should go out with no eggs left");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void incubatorTakesFourEggsAndNothingElse(GameTestHelper helper) {
        IncubatorBlockEntity incubator = placeIncubator(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EGG, 6));
        for (int i = 0; i < IncubatorBlockEntity.SLOTS + 1; i++) {
            helper.useBlock(INCUBATOR, player);
        }
        helper.assertTrue(incubator.eggCount() == IncubatorBlockEntity.SLOTS, "four eggs should go in, " + incubator.eggCount());
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "the fifth click shouldn't take an egg");
        helper.assertFalse(incubator.add(new ItemStack(Items.WHEAT_SEEDS)), "seeds don't hatch");
        helper.assertFalse(IncubatorBlockEntity.canHatch(new ItemStack(Items.DIRT)), "dirt doesn't hatch");

        // Sneaking with an empty hand takes the eggs back out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        helper.useBlock(INCUBATOR, player);
        helper.assertTrue(incubator.eggCount() == 0 && player.getInventory().countItem(Items.EGG) == IncubatorBlockEntity.SLOTS,
                "sneaking should take all four eggs back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersPutEggsInButCantTakeThemOut(GameTestHelper helper) {
        IncubatorBlockEntity incubator = placeIncubator(helper);
        IItemHandler hopper = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(INCUBATOR), Direction.UP);
        helper.assertTrue(hopper != null, "hoppers should reach the incubator");
        ItemStack rest = hopper.insertItem(0, new ItemStack(Items.EGG, 3), false);
        helper.assertTrue(rest.getCount() == 2 && incubator.eggCount() == 1, "one egg per spot should go in");
        helper.assertTrue(hopper.insertItem(1, new ItemStack(Items.FEATHER), false).getCount() == 1, "a feather shouldn't go in");
        helper.assertTrue(hopper.extractItem(0, 1, false).isEmpty(), "a hopper shouldn't take a warming egg out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCrowdedCoopWaitsToHatch(GameTestHelper helper) {
        IncubatorBlockEntity incubator = placeIncubator(helper);
        incubator.add(new ItemStack(Items.EGG));
        for (int i = 0; i < Config.INCUBATOR_CROWD_LIMIT.get(); i++) {
            helper.spawn(EntityType.CHICKEN, new BlockPos(i % 2 == 0 ? 0 : 4, 1, i % 5));
        }
        helper.assertTrue(incubator.isCrowded(), "the incubator should see it's crowded");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 0, "no chick should hatch in a crowded coop");
        helper.assertTrue(incubator.eggCount() == 1, "the egg should wait, warm");

        helper.getLevel().getEntitiesOfClass(Chicken.class, helper.getBounds()).forEach(Chicken::discard);
        helper.assertTrue(incubator.warm(IncubatorBlockEntity.STEP) == 1, "once the crowd is gone, the egg should hatch");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingCoopBlocksDropsTheEggs(GameTestHelper helper) {
        NestingBoxBlockEntity box = placeBox(helper);
        box.lay(new ItemStack(Items.EGG, 3));
        IncubatorBlockEntity incubator = placeIncubator(helper);
        incubator.add(new ItemStack(Items.EGG));
        helper.getLevel().destroyBlock(helper.absolutePos(BOX), true);
        helper.getLevel().destroyBlock(helper.absolutePos(INCUBATOR), true);
        int eggs = looseEggs(helper).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(eggs == 4, "all four eggs should drop, " + eggs + " did");
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ChickenCoop.NESTING_BOX_ITEM.get())), "the box should drop");
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ChickenCoop.INCUBATOR_ITEM.get())), "the incubator should drop");
        cleanUp(helper);
        helper.succeed();
    }

    private static NestingBoxBlockEntity placeBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        return helper.getBlockEntity(BOX);
    }

    /** An incubator at {@link #INCUBATOR}, facing north. */
    private static IncubatorBlockEntity placeIncubator(GameTestHelper helper) {
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(INCUBATOR);
    }

    private static List<ItemEntity> looseEggs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(Items.EGG));
    }

    /** Removes the test's chickens and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(Chicken.class, helper.getBounds().inflate(1)).forEach(Chicken::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).forEach(ItemEntity::discard);
    }
}
