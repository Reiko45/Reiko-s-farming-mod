package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cane.CanePressBlockEntity;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.MillShaftBlock;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlock;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlockEntity;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Water Wheel and the Mill Shafts that carry its turning sideways. Each wheel hangs over a stone channel
 * running east and west under it, its axle pointing north, so a stream flowing east runs across its face.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WaterWheelTests {
    private static final BlockPos WHEEL = new BlockPos(2, 2, 2);
    /** Right beside the hub, on the axle's side. */
    private static final BlockPos BESIDE = WHEEL.north();

    private WaterWheelTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void streamAcrossTheWheelTurnsIt(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        streamFlowing(helper, Direction.EAST);
        helper.succeedWhen(() -> {
            WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
            helper.assertTrue(flow.status() == WaterWheelBlockEntity.Status.TURNING, "a stream across the wheel should turn it, got " + flow);
            helper.assertTrue(flow.speed() > 0.9F && flow.speed() <= 1.0F + 1.0E-4F, "three blocks of stream should turn it at full speed, got " + flow);
            helper.assertTrue(flow.direction() == 1, "the bottom paddles should go the way the stream flows, got " + flow);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void streamTheOtherWayTurnsItBackwards(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        streamFlowing(helper, Direction.WEST);
        helper.succeedWhen(() -> {
            WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
            helper.assertTrue(flow.turning() && flow.direction() == -1, "a stream flowing west should turn it the other way, got " + flow);
        });
    }

    @GameTest(template = "empty")
    public static void stillWaterAndNoWaterLeaveItStill(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        helper.assertTrue(wheel.measureFlow().status() == WaterWheelBlockEntity.Status.DRY, "a dry channel shouldn't turn it");
        // A pond: water sources under the wheel, walled in so they can't run anywhere.
        helper.setBlock(new BlockPos(0, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.STONE);
        for (int x = 1; x <= 3; x++) {
            helper.setBlock(new BlockPos(x, 1, 2), Blocks.WATER);
        }
        WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
        helper.assertTrue(flow.status() == WaterWheelBlockEntity.Status.DRY && flow.speed() == 0.0F, "still water shouldn't turn it, got " + flow);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void streamAlongTheAxleSlipsPast(GameTestHelper helper) {
        // A channel three wide, and the wheel turned to face along it: its axle points east, the way the stream runs.
        for (int x = -1; x <= 5; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = z == 0 || z == 4 || x == -1 || x == 5;
                helper.setBlock(new BlockPos(x, 1, z), wall ? Blocks.STONE : Blocks.AIR);
            }
        }
        helper.setBlock(WHEEL, Milling.WATER_WHEEL.get().defaultBlockState().setValue(WaterWheelBlock.FACING, Direction.EAST));
        WaterWheelBlockEntity wheel = helper.getBlockEntity(WHEEL);
        for (int z = 1; z <= 3; z++) {
            helper.setBlock(new BlockPos(0, 1, z), Blocks.WATER);
        }
        helper.succeedWhen(() -> {
            WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
            helper.assertTrue(flow.status() == WaterWheelBlockEntity.Status.ALONG_AXLE, "a stream along the axle shouldn't turn it, got " + flow);
        });
    }

    @GameTest(template = "empty")
    public static void somethingSolidInTheWayStopsIt(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        helper.setBlock(WHEEL.east().above(), Blocks.OAK_PLANKS);
        helper.assertTrue(wheel.measureFlow().status() == WaterWheelBlockEntity.Status.BLOCKED, "a block where the paddles turn should stop it");
        helper.setBlock(WHEEL.east().above(), Blocks.AIR);
        helper.setBlock(WHEEL.west(), Blocks.OAK_FENCE);
        helper.assertTrue(wheel.measureFlow().status() == WaterWheelBlockEntity.Status.BLOCKED, "a fence beside the hub should stop it");
        helper.setBlock(WHEEL.west(), Blocks.AIR);
        helper.assertTrue(wheel.measureFlow().status() == WaterWheelBlockEntity.Status.DRY, "with the way clear it's just dry");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void waterfallDownOneSideTurnsIt(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        // A spring above the east side of the wheel: the water falls past the east paddles, then runs off west under it.
        helper.setBlock(new BlockPos(3, 4, 2), Blocks.WATER);
        helper.succeedWhen(() -> {
            WaterWheelBlockEntity.Flow flow = wheel.measureFlow();
            helper.assertTrue(flow.turning(), "a waterfall should turn it, got " + flow);
            helper.assertTrue(flow.direction() == -1, "falling past the east side should swing the bottom west, got " + flow);
            helper.assertTrue(flow.speed() > 1.0F, "the waterfall and the stream it makes should turn it faster than a stream alone, got " + flow);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 800)
    public static void waterWheelGrindsWheatInTheMillBesideIt(GameTestHelper helper) {
        buildWheel(helper);
        helper.setBlock(BESIDE, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(BESIDE);
        helper.assertTrue(mill.addGrain(new ItemStack(Items.WHEAT, 2)) == 2, "wheat should go in");
        streamFlowing(helper, Direction.EAST);
        Item flour = MillTests.flour();
        helper.succeedWhen(() -> {
            helper.assertTrue(mill.getDrive().source() == MillPower.Source.WATER_WHEEL, "the water wheel should be turning the mill, got " + mill.getDrive());
            helper.assertTrue(mill.getFlour().is(flour) && mill.getFlour().getCount() == 2, "the water should grind two flour, has " + mill.getFlour());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void millShaftsOnTheirSideCarryTheTurning(GameTestHelper helper) {
        WaterWheelBlockEntity wheel = buildWheel(helper);
        BlockPos press = BESIDE.north(2);
        for (BlockPos shaft : new BlockPos[] {BESIDE, BESIDE.north()}) {
            helper.setBlock(shaft, Milling.MILL_SHAFT.get().defaultBlockState().setValue(MillShaftBlock.AXIS, Direction.Axis.Z));
        }
        helper.setBlock(press, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity oilPress = helper.getBlockEntity(press);
        var level = helper.getLevel();
        helper.assertTrue(MillPower.machineTurnedBy(level, helper.absolutePos(WHEEL), Direction.NORTH) == oilPress,
                "the wheel should find the press along the shafts");
        helper.assertTrue(MillPower.wheelAt(level, helper.absolutePos(press), Direction.SOUTH) == wheel,
                "the press should find the wheel along the shafts");
        // An upright shaft in the line breaks it.
        helper.setBlock(BESIDE.north(), Milling.MILL_SHAFT.get());
        helper.assertTrue(MillPower.wheelAt(level, helper.absolutePos(press), Direction.SOUTH) == null, "an upright shaft shouldn't carry it sideways");
        helper.setBlock(BESIDE.north(), Milling.MILL_SHAFT.get().defaultBlockState().setValue(MillShaftBlock.AXIS, Direction.Axis.Z));

        // The Cane Press and the Turning Bin go on the end of the axle too.
        helper.setBlock(press, CanePressing.CANE_PRESS.get());
        helper.assertTrue(MillPower.machineTurnedBy(level, helper.absolutePos(WHEEL), Direction.NORTH) instanceof CanePressBlockEntity,
                "the wheel should turn a Cane Press");
        helper.setBlock(press, Composting.TURNING_BIN.get());
        helper.assertTrue(MillPower.machineTurnedBy(level, helper.absolutePos(WHEEL), Direction.NORTH) instanceof TurningBinBlockEntity,
                "the wheel should turn a Turning Bin");
        helper.setBlock(press, OilPressing.OIL_PRESS.get());
        OilPressBlockEntity again = helper.getBlockEntity(press);
        streamFlowing(helper, Direction.EAST);
        helper.succeedWhen(() -> {
            helper.assertTrue(again.getDrive().source() == MillPower.Source.WATER_WHEEL && again.getPower() > 0.9F,
                    "the water wheel should turn the press through the shafts, got " + again.getDrive());
        });
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 300)
    public static void theFasterOfWindmillAndWaterWheelTurnsTheMill(GameTestHelper helper) {
        buildWheel(helper);
        helper.setBlock(BESIDE, Milling.GRAIN_MILL.get());
        helper.setBlock(BESIDE.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(BESIDE.above(2), Milling.MILL_SHAFT.get());
        // The windmill's sails face north, out over clear air, away from the wheel.
        helper.setBlock(BESIDE.above(3), Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        GrainMillBlockEntity mill = helper.getBlockEntity(BESIDE);
        var level = helper.getLevel();
        streamFlowing(helper, Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(MillPower.at(level, helper.absolutePos(BESIDE)).source() == MillPower.Source.WATER_WHEEL,
                        "down here, the stream turns faster than the wind: got " + MillPower.at(level, helper.absolutePos(BESIDE))))
                .thenExecute(() -> {
                    // Block the wheel: the windmill takes over.
                    helper.setBlock(WHEEL.east().above(), Blocks.OAK_PLANKS);
                    ((WaterWheelBlockEntity) helper.getBlockEntity(WHEEL)).update();
                })
                .thenWaitUntil(() -> helper.assertTrue(mill.getDrive().source() == MillPower.Source.WINDMILL,
                        "with the wheel blocked, the windmill should turn the mill, got " + mill.getDrive()))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void placingFollowsTheFaceClicked(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 0), Milling.GRAIN_MILL.get());
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        // A shaft placed against the side of the mill lies on its side, pointing away from it.
        place(helper, player, new ItemStack(Milling.MILL_SHAFT_ITEM.get()), new BlockPos(2, 1, 0), Direction.SOUTH);
        helper.assertBlockProperty(new BlockPos(2, 1, 1), MillShaftBlock.AXIS, Direction.Axis.Z);
        // One placed on top stands up.
        place(helper, player, new ItemStack(Milling.MILL_SHAFT_ITEM.get()), new BlockPos(2, 1, 0), Direction.UP);
        helper.assertBlockProperty(new BlockPos(2, 2, 0), MillShaftBlock.AXIS, Direction.Axis.Y);
        // A wheel placed against the end of the shaft points its axle into it.
        place(helper, player, new ItemStack(Milling.WATER_WHEEL_ITEM.get()), new BlockPos(2, 1, 1), Direction.SOUTH);
        helper.assertBlockProperty(new BlockPos(2, 1, 2), WaterWheelBlock.FACING, Direction.NORTH);
        helper.succeed();
    }

    // --- Helpers

    /**
     * Lays a stone channel along x, from x 0 to 4 at y 1 between walls (closed at both ends), and hangs a wheel over its
     * middle with its axle pointing north.
     */
    private static WaterWheelBlockEntity buildWheel(GameTestHelper helper) {
        for (int x = -1; x <= 5; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = z != 2 || x == -1 || x == 5;
                helper.setBlock(new BlockPos(x, 1, z), wall ? Blocks.STONE : Blocks.AIR);
            }
        }
        helper.setBlock(WHEEL, Milling.WATER_WHEEL.get().defaultBlockState().setValue(WaterWheelBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(WHEEL);
    }

    /** Puts a spring at the end of the channel the stream runs away from: it runs the length of the channel. */
    private static void streamFlowing(GameTestHelper helper, Direction flow) {
        helper.setBlock(new BlockPos(flow == Direction.EAST ? 0 : 4, 1, 2), Blocks.WATER);
    }

    /** Right-clicks face {@code face} of the block at {@code against} with {@code stack}, as {@code player}. */
    private static void place(GameTestHelper helper, Player player, ItemStack stack, BlockPos against, Direction face) {
        BlockPos pos = helper.absolutePos(against);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
    }
}
