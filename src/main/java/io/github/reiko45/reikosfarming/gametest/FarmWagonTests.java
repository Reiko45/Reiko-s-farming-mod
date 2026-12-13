package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Wagon, on the plow's field (9 wide, 22 long). The horse has no mind of its own here: it's walked by
 * moving it a quarter block a tick, as a rider would.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmWagonTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private FarmWagonTests() {
    }

    @GameTest(template = FIELD)
    public static void ridingUpToAWagonHitchesIt(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        FarmWagonEntity wagon = park(helper, 9.5);
        Player rider = ride(helper, horse);

        rider.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertTrue(wagon.isHitchedTo(horse), "right-clicking it from the saddle should hitch it");
        helper.assertTrue(FarmWagonEntity.of(horse) == wagon, "the horse should know its wagon");
        checkInTheShafts(helper, horse, wagon);
        helper.assertTrue(wagon.getYRot() == horse.yBodyRot, "it should start out straight behind");
        helper.assertTrue(wagon.getZ() < horse.getZ() - 2.0, "it should be behind the horse");
        rider.stopRiding();
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void wagonFollowsTheHorseRoundABend(GameTestHelper helper) {
        Horse horse = horse(helper, 4.5);
        FarmWagonEntity wagon = hitch(helper, horse);
        helper.startSequence()
                .thenExecuteFor(15, () -> {
                    checkInTheShafts(helper, horse, wagon);
                    walk(horse, 4.0F);
                })
                .thenExecuteFor(15, () -> {
                    checkInTheShafts(helper, horse, wagon);
                    walk(horse, -4.0F);
                })
                .thenExecuteFor(30, () -> {
                    checkInTheShafts(helper, horse, wagon);
                    walk(horse, 0.0F);
                })
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(wagon.getYRot() - horse.yBodyRot)) < 3.0F,
                            "going straight on, it should straighten up behind the horse: " + wagon.getYRot() + " vs " + horse.yBodyRot);
                    helper.assertTrue(Math.abs(wagon.frontTurn(1.0F)) < 3.0F, "and the front axle with it");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void leadingAHorseUpToAWagonHitchesIt(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        FarmWagonEntity wagon = park(helper, 9.5);
        Player player = player(helper, 14.5);
        horse.setLeashedTo(player, true);

        player.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertTrue(wagon.isHitchedTo(horse), "right-clicking it while leading a horse should hitch the horse");
        helper.assertTrue(horse.isLeashed(), "the horse stays on its lead");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void onlyAHorseCloseByIsHitched(GameTestHelper helper) {
        FarmWagonEntity wagon = park(helper, 9.5);
        Player player = player(helper, 14.5);
        Cow cow = helper.spawn(EntityType.COW, new Vec3(LINE_X, 1.0, 12.5));
        cow.setNoAi(true);
        cow.setLeashedTo(player, true);
        player.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertFalse(wagon.isHitched(), "a cow can't pull a wagon");
        player.closeContainer();

        Horse far = horse(helper, 20.5);
        Player rider = ride(helper, far);
        rider.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertFalse(wagon.isHitched(), "a horse 9 blocks off is too far away to hitch");
        rider.stopRiding();
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void wagonItemHitchesStraightToAHorse(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        Player player = player(helper, 14.5);
        ItemStack stack = new ItemStack(FarmWagons.ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        FarmWagonEntity wagon = FarmWagonEntity.of(horse);
        helper.assertTrue(wagon != null, "right-clicking a horse with the wagon should hitch one on");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the wagon item should be used up");
        helper.assertFalse(horse.isVehicle(), "the player shouldn't have mounted the horse");
        helper.assertFalse(FarmWagons.hitch(horse, player, new ItemStack(FarmWagons.ITEM.get())), "a horse pulls one wagon at a time");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void sneakingUnhitchesThenPicksUpTheWagonWithItsLoad(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        FarmWagonEntity wagon = hitch(helper, horse);
        wagon.load(new ItemStack(Items.CARROT, 40));
        Player player = player(helper, 6.5);
        player.setShiftKeyDown(true);

        player.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertFalse(wagon.isHitched(), "sneak-right-clicking should unhitch it");
        helper.assertFalse(wagon.isRemoved(), "unhitched, it should stay parked");

        player.interactOn(wagon, InteractionHand.MAIN_HAND);
        helper.assertTrue(wagon.isRemoved(), "sneak-right-clicking it parked should pick it up");
        ItemStack item = player.getInventory().items.stream().filter(stack -> stack.is(FarmWagons.ITEM.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(!item.isEmpty(), "the wagon should go into the inventory");
        int carrots = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(carrots, 40, "carrots kept in the wagon item");
        helper.assertFalse(item.getItem().canFitInsideContainerItems(), "a loaded wagon shouldn't go in a shulker box");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void wagonIsLeftParkedWhenItsHorseIsGone(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        FarmWagonEntity wagon = hitch(helper, horse);
        horse.discard();
        // It waits LOST_TICKS once the chunks round it have their entities loaded, which in a fresh test area can take a few
        // ticks more: so wait for it to park rather than look at a fixed tick.
        helper.succeedWhen(() -> {
            helper.assertFalse(wagon.isRemoved(), "it should stay where it is");
            helper.assertFalse(wagon.isHitched(), "with its horse gone it should be left parked");
        });
    }

    @GameTest(template = FIELD)
    public static void aHorseInTheShaftsStandsAndWaits(GameTestHelper helper) {
        Horse horse = horse(helper, 12.5);
        horse.setNoAi(false);
        FarmWagonEntity wagon = hitch(helper, horse);
        Vec3 start = horse.position();
        horse.getNavigation().moveTo(start.x, start.y, start.z + 6.0, 1.0);
        helper.startSequence()
                .thenExecuteFor(40, () -> {
                })
                .thenExecute(() -> {
                    double moved = Math.hypot(horse.getX() - start.x, horse.getZ() - start.z);
                    helper.assertTrue(moved < 0.75, "nobody's driving it: the horse should stay put, moved " + horse.position().subtract(start));
                    helper.assertTrue(wagon.isHitchedTo(horse), "still hitched");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void aHopperUnderAParkedWagonEmptiesIt(GameTestHelper helper) {
        BlockPos hopper = new BlockPos(4, 0, 6);
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        FarmWagonEntity wagon = park(helper, 6.5);
        wagon.load(new ItemStack(Items.POTATO, 10));
        helper.succeedWhen(() -> {
            HopperBlockEntity entity = (HopperBlockEntity) helper.getBlockEntity(hopper);
            helper.assertTrue(entity.countItem(Items.POTATO) > 0, "the hopper should take potatoes out of the wagon");
        });
    }

    // ---- helpers

    /** A tame, saddled horse on the line down the field at {@code z}, facing down it (+z), with its AI off. */
    private static Horse horse(GameTestHelper helper, double z) {
        Horse horse = helper.spawn(EntityType.HORSE, new Vec3(LINE_X, 1.0, z));
        horse.setNoAi(true);
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        face(horse, 0.0F);
        return horse;
    }

    private static void face(Horse horse, float yaw) {
        horse.setYRot(yaw);
        horse.yRotO = yaw;
        horse.yBodyRot = yaw;
        horse.yBodyRotO = yaw;
        horse.setYHeadRot(yaw);
    }

    /** Walks the horse a step on, turning {@code turn} degrees first. */
    private static void walk(Horse horse, float turn) {
        float yaw = horse.yBodyRot + turn;
        face(horse, yaw);
        Vec3 step = FarmWagonEntity.forward(yaw).scale(STEP);
        horse.setPos(horse.getX() + step.x, horse.getY(), horse.getZ() + step.z);
    }

    /** A wagon parked on the line at {@code z}, its shafts pointing down the field (+z). */
    private static FarmWagonEntity park(GameTestHelper helper, double z) {
        FarmWagonEntity wagon = FarmWagons.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        wagon.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(wagon);
        return wagon;
    }

    /** A wagon hitched to {@code horse} straight from the item. */
    private static FarmWagonEntity hitch(GameTestHelper helper, Horse horse) {
        Player player = player(helper, 2.0);
        helper.assertTrue(FarmWagons.hitch(horse, player, new ItemStack(FarmWagons.ITEM.get())), "the wagon should hitch");
        FarmWagonEntity wagon = FarmWagonEntity.of(horse);
        helper.assertTrue(wagon != null, "the horse should have a wagon");
        return wagon;
    }

    /** A player standing beside the line at {@code z}. */
    private static Player player(GameTestHelper helper, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X + 2.0, 1.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static Player ride(GameTestHelper helper, Horse horse) {
        Player rider = player(helper, 2.0);
        rider.startRiding(horse, true);
        helper.assertTrue(rider.getVehicle() == horse, "the player should be riding the horse");
        return rider;
    }

    /** Checks the wagon's front axle is where the shafts on the horse put it, and the bed hasn't swung round too far. */
    private static void checkInTheShafts(GameTestHelper helper, Horse horse, FarmWagonEntity wagon) {
        Vec3 kingpin = FarmWagonEntity.kingpinFor(FarmWagonEntity.hitchPoint(horse, 1.0F), horse.yBodyRot);
        helper.assertTrue(Math.hypot(wagon.kingpin().x - kingpin.x, wagon.kingpin().z - kingpin.z) < 1.0E-6,
                "the front axle should be on the end of the shafts");
        helper.assertTrue(Math.abs(Mth.wrapDegrees(wagon.getYRot() - horse.yBodyRot)) <= FarmWagonEntity.MAX_SWING + 1.0E-3,
                "it shouldn't swing round past the limit");
    }
}
