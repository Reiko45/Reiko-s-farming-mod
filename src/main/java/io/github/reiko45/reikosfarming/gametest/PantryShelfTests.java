package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlock;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Pantry Shelves: what goes on them, which spot a click picks, taking things off, hoppers and comparators. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PantryShelfTests {
    private static final BlockPos SHELF = new BlockPos(2, 1, 2);

    private PantryShelfTests() {
    }

    private static PantryShelfBlockEntity shelf(GameTestHelper helper, Direction facing) {
        helper.setBlock(SHELF, Pantry.OAK_PANTRY_SHELF.get().defaultBlockState().setValue(PantryShelfBlock.FACING, facing));
        return helper.getBlockEntity(SHELF);
    }

    /** A point on the open front of the shelf: {@code across} from its left as you face it, {@code up} from its foot. */
    private static Vec3 front(GameTestHelper helper, Direction facing, double across, double up) {
        BlockPos pos = helper.absolutePos(SHELF);
        Direction left = facing.getClockWise();
        Vec3 centre = Vec3.atCenterOf(pos);
        return new Vec3(centre.x + facing.getStepX() * 0.5 + left.getStepX() * (0.5 - across), pos.getY() + up,
                centre.z + facing.getStepZ() * 0.5 + left.getStepZ() * (0.5 - across));
    }

    @GameTest(template = "empty")
    public static void foodJarsCheeseAndBottlesGoOnTheShelf(GameTestHelper helper) {
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Canning.BERRY_JAM.get())), "jam goes on a pantry shelf");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Canning.GLASS_JAR.get())), "so do empty jars");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Dairy.AGED_CHEESE_WHEEL_ITEM.get())), "and cheese wheels");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Items.HONEY_BOTTLE)), "and honey");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Items.GLASS_BOTTLE)), "and bottles");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Items.EGG)), "and eggs");
        helper.assertTrue(PantryShelfBlockEntity.accepts(new ItemStack(Items.BREAD)), "and anything to eat");
        helper.assertFalse(PantryShelfBlockEntity.accepts(new ItemStack(Items.DIAMOND_SWORD)), "but not swords");
        helper.assertFalse(PantryShelfBlockEntity.accepts(new ItemStack(Items.DIRT)), "or dirt");
        PantryShelfBlockEntity shelf = shelf(helper, Direction.NORTH);
        helper.assertTrue(shelf.add(0, new ItemStack(Items.DIRT), false) == 0, "dirt doesn't go on");
        helper.assertTrue(shelf.add(0, new ItemStack(Canning.BERRY_JAM.get(), 20), false) == 16, "a spot holds a stack of jam (16)");
        helper.assertTrue(shelf.add(0, new ItemStack(Canning.FRUIT_JAM.get()), false) == 0, "and only one thing");
        helper.assertTrue(shelf.addAnywhere(new ItemStack(Canning.BERRY_JAM.get(), 4), false) == 4, "more of it goes on the next spot");
        helper.assertTrue(shelf.items().get(1).getCount() == 4, "the next spot along has the rest");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aClickPicksTheSpotItLandsOn(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            shelf(helper, facing);
            BlockState state = helper.getBlockState(SHELF);
            BlockPos pos = helper.absolutePos(SHELF);
            double[] across = {0.15, 0.5, 0.85};
            for (int column = 0; column < 3; column++) {
                int upper = PantryShelfBlock.slotAt(state, pos, front(helper, facing, across[column], 0.75));
                int lower = PantryShelfBlock.slotAt(state, pos, front(helper, facing, across[column], 0.25));
                helper.assertTrue(upper == column && lower == 3 + column,
                        "facing " + facing + ", column " + column + " should be spots " + column + " and " + (3 + column) + ", got " + upper + " and " + lower);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyHandTakesTheStackAndSneakingTakesOne(GameTestHelper helper) {
        PantryShelfBlockEntity shelf = shelf(helper, Direction.NORTH);
        shelf.add(1, new ItemStack(Canning.GRAPE_JELLY.get(), 6), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockState state = helper.getBlockState(SHELF);
        BlockHitResult middle = new BlockHitResult(front(helper, Direction.NORTH, 0.5, 0.75), Direction.NORTH, helper.absolutePos(SHELF), false);
        player.setShiftKeyDown(true);
        state.useWithoutItem(helper.getLevel(), player, middle);
        helper.assertTrue(player.getInventory().countItem(Canning.GRAPE_JELLY.get()) == 1 && shelf.items().get(1).getCount() == 5,
                "sneaking takes one jar");
        player.setShiftKeyDown(false);
        state.useWithoutItem(helper.getLevel(), player, middle);
        helper.assertTrue(player.getInventory().countItem(Canning.GRAPE_JELLY.get()) == 6 && shelf.items().get(1).isEmpty(),
                "an empty hand takes the rest");
        // Holding jam, a click puts it all where it lands.
        ItemStack jam = new ItemStack(Canning.BERRY_JAM.get(), 7);
        BlockHitResult leftLower = new BlockHitResult(front(helper, Direction.NORTH, 0.15, 0.25), Direction.NORTH, helper.absolutePos(SHELF), false);
        state.useItemOn(jam, helper.getLevel(), player, InteractionHand.MAIN_HAND, leftLower);
        helper.assertTrue(jam.isEmpty() && shelf.items().get(3).is(Canning.BERRY_JAM.get()) && shelf.items().get(3).getCount() == 7,
                "the jam should go on the lower left spot");
        // A sword isn't for the pantry: it's left in hand and the shelf is left alone.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        state.useItemOn(sword, helper.getLevel(), player, InteractionHand.MAIN_HAND, leftLower);
        helper.assertTrue(!sword.isEmpty() && shelf.items().get(3).getCount() == 7, "a sword neither goes on nor takes anything off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersComparatorsAndBreakingIt(GameTestHelper helper) {
        PantryShelfBlockEntity shelf = shelf(helper, Direction.NORTH);
        BlockPos pos = helper.absolutePos(SHELF);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        helper.assertTrue(items != null && items.getSlots() == PantryShelfBlockEntity.SLOTS, "hoppers should reach the shelf's six spots");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.COBBLESTONE), false).getCount() == 1, "hoppers can't put cobblestone on");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.APPLE, 64), false).isEmpty(), "but can put apples on");
        BlockState state = helper.getBlockState(SHELF);
        int signal = state.getAnalogOutputSignal(helper.getLevel(), pos);
        helper.assertTrue(signal > 0 && signal < 15, "one full spot of six gives a weak signal, got " + signal);
        for (int slot = 1; slot < PantryShelfBlockEntity.SLOTS; slot++) {
            items.insertItem(slot, new ItemStack(Items.APPLE, 64), false);
        }
        helper.assertTrue(state.getAnalogOutputSignal(helper.getLevel(), pos) == 15, "a full shelf gives a full signal");
        helper.assertTrue(items.extractItem(2, 10, false).getCount() == 10 && shelf.items().get(2).getCount() == 54, "hoppers take things off");
        helper.setBlock(SHELF, Blocks.AIR);
        int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertTrue(dropped == 6 * 64 - 10, "breaking it should drop everything on it, dropped " + dropped);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWoodHasAShelf(GameTestHelper helper) {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            var block = Pantry.SHELVES.get(wood.ordinal()).get();
            helper.assertTrue(BuiltInRegistries.BLOCK.getKey(block).getPath().equals(wood.woodName() + "_pantry_shelf"),
                    "the " + wood.woodName() + " shelf should be named for its wood");
            helper.assertTrue(Pantry.PANTRY_SHELF_BLOCK_ENTITY.get().isValid(block.defaultBlockState()), "every shelf keeps things");
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id(wood.woodName() + "_pantry_shelf")).isPresent(),
                    "every shelf has a recipe");
        }
        helper.succeed();
    }
}
