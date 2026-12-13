package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cart.PushCartEntity;
import io.github.reiko45.reikosfarming.cart.WheelbarrowEntity;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.drill.SeedDrillEntity;
import io.github.reiko45.reikosfarming.drill.SeedDrills;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the hand-pushed Wheelbarrow, on the plow's field (9 wide, 22 long). The player pushing it is walked by moving
 * them a quarter block a tick, as the server sees a player walking.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WheelbarrowTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private WheelbarrowTests() {
    }

    @GameTest(template = FIELD)
    public static void pushedWheelbarrowGathersLooseItemsInItsWay(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 2.5);
        WheelbarrowEntity barrow = park(helper, 2.5 + WheelbarrowEntity.REACH);
        drop(helper, new Vec3(4.5, 1.0, 8.5), new ItemStack(Items.WHEAT, 12));
        drop(helper, new Vec3(4.8, 1.0, 11.5), new ItemStack(Items.POTATO, 7));
        drop(helper, new Vec3(1.5, 1.0, 10.5), new ItemStack(Items.CARROT, 5)); // off to the side: it isn't passed over
        player.interactOn(barrow, InteractionHand.MAIN_HAND);
        helper.assertTrue(barrow.isPushedBy(player), "right-clicking it should take hold of the handles");

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(player, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(barrow.tub().countItem(Items.WHEAT) == 12, "the wheat it rolled over should be in the tub");
                    helper.assertTrue(barrow.tub().countItem(Items.POTATO) == 7, "and the potatoes");
                    helper.assertTrue(barrow.tub().countItem(Items.CARROT) == 0, "but not the carrots off to the side");
                    helper.assertTrue(items(helper, Items.CARROT) == 5 && items(helper, Items.WHEAT) == 0, "only the carrots are left lying");
                    double ahead = barrow.getZ() - player.getZ();
                    helper.assertTrue(Math.abs(ahead - WheelbarrowEntity.REACH) < 0.05, "it should stay in front of the player, not " + ahead);
                    helper.assertTrue(barrow.fill() > 0.0F && barrow.shown().size() == 2, "players nearby should see the load in the tub");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void rightClickingAChestWhilePushingTipsTheLoadIn(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 4.5);
        WheelbarrowEntity barrow = park(helper, 4.5 + WheelbarrowEntity.REACH);
        barrow.load(new ItemStack(Items.WHEAT, 40));
        barrow.load(new ItemStack(Items.BEETROOT, 9));
        BlockPos chestPos = new BlockPos(4, 1, 7);
        helper.setBlock(chestPos, Blocks.CHEST);
        player.interactOn(barrow, InteractionHand.MAIN_HAND);

        PlayerInteractEvent.RightClickBlock click = rightClick(helper, player, chestPos);
        helper.assertTrue(click.isCanceled(), "the chest shouldn't open: the load is tipped in instead");
        Container chest = (Container) helper.getBlockEntity(chestPos);
        helper.assertTrue(chest.countItem(Items.WHEAT) == 40 && chest.countItem(Items.BEETROOT) == 9, "the whole load should be in the chest");
        helper.assertTrue(barrow.tub().isEmpty(), "and the tub empty");

        // With something in hand, or not holding the handles, the chest works as usual.
        barrow.load(new ItemStack(Items.CARROT, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(rightClick(helper, player, chestPos).isCanceled(), "a full hand opens the chest");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        barrow.letGo();
        helper.assertFalse(rightClick(helper, player, chestPos).isCanceled(), "so does letting go of the handles");
        helper.assertTrue(barrow.tub().countItem(Items.CARROT) == 3, "and the carrots stay in the tub");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aFullChestTakesWhatFits(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 4.5);
        WheelbarrowEntity barrow = park(helper, 4.5 + WheelbarrowEntity.REACH);
        barrow.load(new ItemStack(Items.WHEAT, 64));
        barrow.load(new ItemStack(Items.WHEAT, 20));
        BlockPos chestPos = new BlockPos(4, 1, 7);
        helper.setBlock(chestPos, Blocks.CHEST);
        Container chest = (Container) helper.getBlockEntity(chestPos);
        for (int slot = 1; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        player.interactOn(barrow, InteractionHand.MAIN_HAND);

        rightClick(helper, player, chestPos);
        helper.assertTrue(chest.countItem(Items.WHEAT) == 64, "one slot's worth should go in");
        helper.assertTrue(barrow.tub().countItem(Items.WHEAT) == 20, "and the rest stay in the tub");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void rightClickingAFarmTrailerTipsTheLoadIn(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 3.5);
        WheelbarrowEntity barrow = park(helper, 3.5 + WheelbarrowEntity.REACH);
        barrow.load(new ItemStack(Items.POTATO, 30));
        FarmTrailerEntity trailer = FarmTrailers.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 8.5));
        trailer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(trailer);
        player.interactOn(barrow, InteractionHand.MAIN_HAND);

        player.interactOn(trailer, InteractionHand.MAIN_HAND);
        helper.assertTrue(trailer.bed().countItem(Items.POTATO) == 30, "the potatoes should be tipped into the trailer's bed");
        helper.assertTrue(barrow.tub().isEmpty(), "and the tub empty");
        helper.assertTrue(barrow.isPushedBy(player), "still holding the handles");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void hittingTheWheelbarrowPicksItUpWithItsLoad(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 4.5);
        WheelbarrowEntity barrow = park(helper, 8.5);
        barrow.load(new ItemStack(Items.WHEAT, 30));
        barrow.load(new ItemStack(Items.PUMPKIN, 4));
        helper.assertFalse(barrow.tub().canPlaceItem(0, new ItemStack(Wheelbarrows.ITEM.get())), "a wheelbarrow doesn't go in a wheelbarrow");
        helper.assertTrue(barrow.tub().canPlaceItem(0, new ItemStack(Items.CARROT)), "crops do");

        barrow.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(barrow.isRemoved(), "a hit should knock it over");
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, PlowTests.field(helper),
                item -> item.getItem().is(Wheelbarrows.ITEM.get()));
        helper.assertTrue(dropped.size() == 1, "it should drop as an item");
        ItemStack stack = dropped.get(0).getItem();
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(contents.stream().filter(item -> item.is(Items.WHEAT)).mapToInt(ItemStack::getCount).sum() == 30,
                "the item should keep the wheat");
        helper.assertFalse(stack.getItem().canFitInsideContainerItems(), "a loaded wheelbarrow shouldn't go in a shulker box");
        dropped.get(0).discard();

        // Stood back down, facing the way the player looks, it has its load again.
        player.setYRot(-90.0F); // looking east (+x)
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos ground = helper.absolutePos(new BlockPos(4, 0, 14));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        List<WheelbarrowEntity> barrows = helper.getLevel().getEntitiesOfClass(WheelbarrowEntity.class, PlowTests.field(helper),
                WheelbarrowEntity::isAlive);
        helper.assertTrue(barrows.size() == 1, "the item should stand a wheelbarrow on the ground");
        WheelbarrowEntity placed = barrows.get(0);
        helper.assertTrue(placed.tub().countItem(Items.WHEAT) == 30 && placed.tub().countItem(Items.PUMPKIN) == 4,
                "the wheelbarrow should have its load back");
        helper.assertTrue(placed.getYRot() == -90.0F, "it should face the way the player looked");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aHopperUnderAParkedWheelbarrowEmptiesIt(GameTestHelper helper) {
        ground(helper);
        BlockPos hopper = new BlockPos(4, 0, 6);
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        WheelbarrowEntity barrow = park(helper, 6.5);
        barrow.load(new ItemStack(Items.CARROT, 10));

        helper.succeedWhen(() -> {
            HopperBlockEntity entity = (HopperBlockEntity) helper.getBlockEntity(hopper);
            helper.assertTrue(entity.countItem(Items.CARROT) > 0, "the hopper should take carrots out of the wheelbarrow");
        });
    }

    @GameTest(template = FIELD)
    public static void takingHoldOfTheWheelbarrowLetsGoOfTheSeedDrill(GameTestHelper helper) {
        ground(helper);
        Player player = player(helper, 4.5);
        SeedDrillEntity drill = SeedDrills.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 4.5 + SeedDrillEntity.REACH));
        drill.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drill);
        WheelbarrowEntity barrow = park(helper, 7.5);

        player.interactOn(drill, InteractionHand.MAIN_HAND);
        helper.assertTrue(drill.isPushedBy(player), "the player should push the drill first");
        player.interactOn(barrow, InteractionHand.MAIN_HAND);
        helper.assertTrue(barrow.isPushedBy(player), "then take hold of the wheelbarrow");
        helper.assertFalse(drill.isPushed(), "letting go of the drill: one pair of hands, one cart");
        helper.assertTrue(PushCartEntity.pushedBy(player) == barrow, "the wheelbarrow is the cart they're pushing");
        player.interactOn(barrow, InteractionHand.MAIN_HAND);
        helper.assertFalse(barrow.isPushed(), "right-clicking it again lets go");
        helper.succeed();
    }

    // ---- helpers

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** A wheelbarrow standing on the line down the field at {@code z}, facing down it (+z). */
    private static WheelbarrowEntity park(GameTestHelper helper, double z) {
        WheelbarrowEntity barrow = Wheelbarrows.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        barrow.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(barrow);
        return barrow;
    }

    /** A survival player standing on the line at {@code z}, looking down the field (+z). */
    private static Player player(GameTestHelper helper, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        return player;
    }

    private static void walk(Player player, double dz) {
        player.setPos(player.getX(), player.getY(), player.getZ() + dz);
    }

    /** Drops {@code stack} lying still at {@code at} (relative to the test). */
    private static void drop(GameTestHelper helper, Vec3 at, ItemStack stack) {
        Vec3 abs = helper.absoluteVec(at);
        ItemEntity item = new ItemEntity(helper.getLevel(), abs.x, abs.y, abs.z, stack, 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(item);
    }

    private static int items(GameTestHelper helper, net.minecraft.world.item.Item kind) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, PlowTests.field(helper), item -> item.getItem().is(kind))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** {@code player} right-clicks the top of the block at {@code pos} with their main hand. */
    private static PlayerInteractEvent.RightClickBlock rightClick(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false);
        return CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, abs, hit);
    }
}
