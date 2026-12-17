package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.conveying.Conveying;
import io.github.reiko45.reikosfarming.conveying.FedFrom;
import io.github.reiko45.reikosfarming.conveying.GrainAugerBlock;
import io.github.reiko45.reikosfarming.conveying.GrainAugerBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloColumn;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlock;
import io.github.reiko45.reikosfarming.mill.WaterWheelBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Grain Auger: carrying items up a column from one chest to another, moving only the item it's set to, stopping for
 * redstone, pouring out of its spout with nothing in front, turning a corner into another auger (an elbow, unless there's something
 * behind the next auger to scoop from), scooping loose items, filling and
 * emptying a silo, unloading a parked wagon, and scooping twice as fast turned by a water wheel.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrainAugerTests {
    private GrainAugerTests() {
    }

    @GameTest(template = "empty")
    public static void anAugerCarriesItemsUpFromOneChestToAnother(GameTestHelper helper) {
        BlockPos below = new BlockPos(2, 1, 2);
        BlockPos above = new BlockPos(2, 5, 2);
        chest(helper, below, new ItemStack(Items.WHEAT, 16));
        for (int y = 2; y <= 4; y++) {
            auger(helper, new BlockPos(2, y, 2), Direction.UP);
        }
        helper.setBlock(above, Blocks.CHEST);
        helper.assertBlockProperty(new BlockPos(2, 2, 2), GrainAugerBlock.INTAKE, true);
        helper.assertBlockProperty(new BlockPos(2, 2, 2), GrainAugerBlock.SPOUT, false);
        helper.assertBlockProperty(new BlockPos(2, 3, 2), GrainAugerBlock.INTAKE, false);
        helper.assertBlockProperty(new BlockPos(2, 3, 2), GrainAugerBlock.SPOUT, false);
        helper.assertBlockProperty(new BlockPos(2, 4, 2), GrainAugerBlock.SPOUT, true);
        GrainAugerBlockEntity intake = helper.getBlockEntity(new BlockPos(2, 2, 2));
        helper.assertTrue(intake.length() == 3, "three lengths make one auger, got " + intake.length());
        helper.assertTrue(GrainAugerBlockEntity.intakeOf(helper.getLevel(), helper.absolutePos(new BlockPos(2, 4, 2))) == intake,
                "the spout's intake is the bottom length");
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(count(helper, above, Items.WHEAT) == 0, "nothing comes out of the spout before it's been up the tube");
                    helper.assertTrue(intake.itemsInTube() > 0, "a batch is on its way up the tube");
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(count(helper, above, Items.WHEAT) == 16, "all 16 wheat should reach the top chest, got "
                            + count(helper, above, Items.WHEAT));
                    helper.assertTrue(count(helper, below, Items.WHEAT) == 0 && intake.itemsInTube() == 0, "and nothing's left behind");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void setToOneItemItMovesOnlyThat(GameTestHelper helper) {
        BlockPos from = new BlockPos(0, 1, 2);
        BlockPos to = new BlockPos(3, 1, 2);
        Container source = chest(helper, from, new ItemStack(Items.WHEAT, 8));
        source.setItem(1, new ItemStack(Items.CARROT, 8));
        auger(helper, new BlockPos(1, 1, 2), Direction.EAST);
        auger(helper, new BlockPos(2, 1, 2), Direction.EAST);
        helper.setBlock(to, Blocks.CHEST);
        GrainAugerBlockEntity intake = helper.getBlockEntity(new BlockPos(1, 1, 2));

        // Right-clicking with carrots sets it to carrots, again clears it, and once more sets it. Clicking the spout sets the intake.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT));
        helper.useBlock(new BlockPos(2, 1, 2), player);
        helper.assertTrue(intake.getFilter().is(Items.CARROT), "right-clicking with a carrot sets the auger to carrots");
        helper.useBlock(new BlockPos(2, 1, 2), player);
        helper.assertTrue(intake.getFilter().isEmpty(), "right-clicking with it again moves anything");
        helper.useBlock(new BlockPos(1, 1, 2), player);
        helper.assertTrue(intake.getFilter().is(Items.CARROT) && player.getMainHandItem().getCount() == 1, "the carrot isn't used up");
        helper.assertFalse(intake.moves(new ItemStack(Items.WHEAT)), "it won't move wheat");

        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, to, Items.CARROT) == 8, "the carrots go through, got " + count(helper, to, Items.CARROT));
            helper.assertTrue(count(helper, to, Items.WHEAT) == 0 && count(helper, from, Items.WHEAT) == 8, "the wheat stays put");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aRedstoneSignalStopsIt(GameTestHelper helper) {
        BlockPos from = new BlockPos(0, 1, 2);
        BlockPos to = new BlockPos(2, 1, 2);
        BlockPos lever = new BlockPos(1, 1, 3);
        chest(helper, from, new ItemStack(Items.WHEAT, 8));
        auger(helper, new BlockPos(1, 1, 2), Direction.EAST);
        helper.setBlock(to, Blocks.CHEST);
        helper.setBlock(lever, Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(40, () -> {
                    helper.assertTrue(count(helper, to, Items.WHEAT) == 0 && count(helper, from, Items.WHEAT) == 8,
                            "a powered auger scoops nothing");
                    helper.setBlock(lever, Blocks.AIR);
                })
                .thenWaitUntil(() -> helper.assertTrue(count(helper, to, Items.WHEAT) == 8, "without the signal the wheat goes through"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void withNothingInFrontTheSpoutPoursItOut(GameTestHelper helper) {
        BlockPos from = new BlockPos(1, 1, 2);
        chest(helper, from, new ItemStack(Items.WHEAT, 8));
        auger(helper, new BlockPos(2, 1, 2), Direction.EAST);
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, from, Items.WHEAT) == 0, "the chest is emptied");
            helper.assertTrue(looseNear(helper, new BlockPos(3, 1, 2), Items.WHEAT) == 8, "the wheat is poured out in front of the spout");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSolidBlockInFrontBacksItUp(GameTestHelper helper) {
        BlockPos from = new BlockPos(1, 1, 2);
        Container source = chest(helper, from, new ItemStack(Items.WHEAT, 64));
        source.setItem(1, new ItemStack(Items.WHEAT, 64));
        auger(helper, new BlockPos(2, 1, 2), Direction.EAST);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        GrainAugerBlockEntity intake = helper.getBlockEntity(new BlockPos(2, 1, 2));
        int full = GrainAugerBlockEntity.MAX_BATCHES * Config.GRAIN_AUGER_BATCH.get();
        helper.runAfterDelay((GrainAugerBlockEntity.MAX_BATCHES + 2) * Config.GRAIN_AUGER_INTERVAL.get(), () -> {
            helper.assertTrue(intake.isBacked(), "the batch at the spout waits");
            helper.assertTrue(intake.itemsInTube() == full, "the tube fills up and the intake stops scooping, got " + intake.itemsInTube());
            helper.assertTrue(count(helper, from, Items.WHEAT) == 128 - full, "the rest stays in the chest");
            helper.assertTrue(looseNear(helper, new BlockPos(2, 1, 2), Items.WHEAT) == 0, "nothing is poured out");
            // Breaking the intake spills what's in the tube.
            helper.destroyBlock(new BlockPos(2, 1, 2));
            helper.assertTrue(looseNear(helper, new BlockPos(2, 1, 2), Items.WHEAT) == full, "breaking the intake spills the tube");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void itScoopsLooseItemsAndTurnsACornerIntoAnotherAuger(GameTestHelper helper) {
        // A sideways auger scoops wheat lying in its mouth, and its spout feeds a second auger standing up, which fills a chest.
        auger(helper, new BlockPos(1, 1, 2), Direction.EAST);
        auger(helper, new BlockPos(2, 1, 2), Direction.UP);
        auger(helper, new BlockPos(2, 2, 2), Direction.UP);
        BlockPos to = new BlockPos(2, 3, 2);
        helper.setBlock(to, Blocks.CHEST);
        // Ground for the wheat to lie on, in front of the mouth.
        helper.setBlock(new BlockPos(0, 0, 2), Blocks.STONE);
        Vec3 mouth = helper.absoluteVec(new Vec3(0.5, 1.1, 2.5));
        ItemEntity loose = new ItemEntity(helper.getLevel(), mouth.x, mouth.y, mouth.z, new ItemStack(Items.WHEAT, 12));
        loose.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(loose);
        // With nothing under the upright auger, the two join in an elbow: no open spout, no funnel.
        helper.assertBlockProperty(new BlockPos(1, 1, 2), GrainAugerBlock.SPOUT, false);
        helper.assertBlockProperty(new BlockPos(2, 1, 2), GrainAugerBlock.INTAKE, true);
        helper.assertBlockProperty(new BlockPos(2, 1, 2), GrainAugerBlock.FED_FROM, FedFrom.WEST);
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, to, Items.WHEAT) == 12, "the loose wheat goes round the corner and up, got " + count(helper, to, Items.WHEAT));
            helper.assertTrue(!loose.isAlive(), "the loose wheat is all scooped up");
        });
    }

    @GameTest(template = "empty")
    public static void anElbowTurnsBackIntoAFunnelWithSomethingBehindItToScoopFrom(GameTestHelper helper) {
        // A sideways auger feeds one pointing down: an elbow, until a chest goes on top of the lower one to scoop from.
        auger(helper, new BlockPos(1, 2, 2), Direction.EAST);
        auger(helper, new BlockPos(2, 2, 2), Direction.DOWN);
        BlockPos lower = new BlockPos(2, 2, 2);
        helper.assertBlockProperty(lower, GrainAugerBlock.FED_FROM, FedFrom.WEST);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.CHEST);
        helper.assertBlockProperty(lower, GrainAugerBlock.FED_FROM, FedFrom.NONE);
        helper.assertBlockProperty(lower, GrainAugerBlock.INTAKE, true);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        helper.assertBlockProperty(lower, GrainAugerBlock.FED_FROM, FedFrom.WEST);
        // Taking the feeding auger away leaves a plain intake with its funnel.
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.AIR);
        helper.assertBlockProperty(lower, GrainAugerBlock.FED_FROM, FedFrom.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itFillsASiloWithCropsAndEmptiesItsFeed(GameTestHelper helper) {
        // Wheat goes from a chest into a silo; a second auger takes the silo's Animal Feed out into another chest.
        BlockPos from = new BlockPos(0, 1, 2);
        BlockPos silo = new BlockPos(2, 1, 2);
        BlockPos to = new BlockPos(4, 1, 2);
        chest(helper, from, new ItemStack(Items.WHEAT, 16));
        auger(helper, new BlockPos(1, 1, 2), Direction.EAST);
        helper.setBlock(silo, Livestock.SILO.get());
        SiloBlockEntity siloBlock = helper.getBlockEntity(silo);
        siloBlock.setContents(0, 24);
        auger(helper, new BlockPos(3, 1, 2), Direction.EAST);
        helper.setBlock(to, Blocks.CHEST);
        helper.succeedWhen(() -> {
            SiloColumn column = SiloColumn.at(helper.getLevel(), helper.absolutePos(silo));
            helper.assertTrue(count(helper, from, Items.WHEAT) == 0, "the wheat goes into the silo");
            helper.assertTrue(column.crops() + column.feed() + count(helper, to, ModRegistries.ANIMAL_FEED.get()) == 16 + 24,
                    "all of it is in the silo or out as feed");
            helper.assertTrue(count(helper, to, ModRegistries.ANIMAL_FEED.get()) >= 24, "the silo's feed comes out, got "
                    + count(helper, to, ModRegistries.ANIMAL_FEED.get()));
            helper.assertTrue(count(helper, to, Items.WHEAT) == 0, "no wheat comes out of the silo");
        });
    }

    @GameTest(template = "empty")
    public static void itUnloadsAWagonParkedAtItsIntake(GameTestHelper helper) {
        BlockPos to = new BlockPos(3, 1, 2);
        auger(helper, new BlockPos(2, 1, 2), Direction.EAST);
        helper.setBlock(to, Blocks.CHEST);
        FarmWagonEntity wagon = FarmWagons.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(1.0, 1.0, 2.5));
        wagon.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
        helper.getLevel().addFreshEntity(wagon);
        wagon.bed().setItem(0, new ItemStack(Items.POTATO, 20));
        helper.succeedWhen(() -> {
            helper.assertTrue(count(helper, to, Items.POTATO) == 20, "the wagon's potatoes go into the chest, got " + count(helper, to, Items.POTATO));
            helper.assertTrue(wagon.bed().isEmpty(), "the wagon is empty");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aWaterWheelMakesItScoopTwiceAsOften(GameTestHelper helper) {
        // A water wheel over a channel running east, its axle pointing north at the auger's intake.
        for (int x = -1; x <= 5; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = z != 2 || x == -1 || x == 5;
                helper.setBlock(new BlockPos(x, 1, z), wall ? Blocks.STONE : Blocks.AIR);
            }
        }
        BlockPos wheelPos = new BlockPos(2, 2, 2);
        helper.setBlock(wheelPos, Milling.WATER_WHEEL.get().defaultBlockState().setValue(WaterWheelBlock.FACING, Direction.NORTH));
        BlockPos intakePos = wheelPos.north();
        auger(helper, intakePos, Direction.WEST);
        GrainAugerBlockEntity intake = helper.getBlockEntity(intakePos);
        int interval = intake.scoopInterval();
        helper.setBlock(new BlockPos(0, 1, 2), Blocks.WATER);
        helper.succeedWhen(() -> {
            helper.assertTrue(intake.scoopInterval() == Math.max(1, interval / 2), "turned by the wheel, it scoops twice as often: every "
                    + intake.scoopInterval() + " ticks, not " + interval);
            helper.assertTrue(MillPower.isMachine(intake) && MillPower.machineKey(intake).equals("grain_auger"), "the intake is a machine");
            WaterWheelBlockEntity wheel = helper.getBlockEntity(wheelPos);
            helper.assertTrue(WaterWheelBlock.describe(helper.getLevel(), helper.absolutePos(wheelPos), wheel).getContents()
                    instanceof TranslatableContents message && message.getKey().equals("block.reikosfarming.water_wheel.turning_grain_auger"),
                    "the wheel says it's turning the auger");
        });
    }

    @GameTest(template = "empty")
    public static void placedItPointsAwayFromWhatItsPlacedAgainstAndSneakingTurnsIt(GameTestHelper helper) {
        BlockPos chest = new BlockPos(1, 1, 2);
        chest(helper, chest, ItemStack.EMPTY);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(chest);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Conveying.GRAIN_AUGER_ITEM.get(), 4));
        BlockHitResult side = new BlockHitResult(Vec3.atCenterOf(at).relative(Direction.EAST, 0.5), Direction.EAST, at, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, side));
        BlockPos placed = new BlockPos(2, 1, 2);
        helper.assertBlockProperty(placed, GrainAugerBlock.FACING, Direction.EAST);
        helper.assertBlockProperty(placed, GrainAugerBlock.INTAKE, true);

        // Placed against the end of the last, the next length runs on from it.
        BlockPos first = helper.absolutePos(placed);
        BlockHitResult end = new BlockHitResult(Vec3.atCenterOf(first).relative(Direction.EAST, 0.5), Direction.EAST, first, false);
        BlockState next = Conveying.GRAIN_AUGER.get().getStateForPlacement(
                new BlockPlaceContext(new UseOnContext(player, InteractionHand.MAIN_HAND, end)));
        helper.assertTrue(next != null && next.getValue(GrainAugerBlock.FACING) == Direction.EAST && !next.getValue(GrainAugerBlock.INTAKE),
                "the next length carries on from the last, got " + next);

        // Sneaking with an empty hand on its top turns it to point up.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(first).relative(Direction.UP, 0.5), Direction.UP, first, false);
        helper.getLevel().getBlockState(first).useWithoutItem(helper.getLevel(), player, top);
        helper.assertBlockProperty(placed, GrainAugerBlock.FACING, Direction.UP);
        helper.succeed();
    }

    // --- Helpers

    /** Places a length of auger at {@code pos} pointing {@code facing}, joined up with any lengths around it. */
    static void auger(GameTestHelper helper, BlockPos pos, Direction facing) {
        BlockPos at = helper.absolutePos(pos);
        helper.getLevel().setBlock(at, GrainAugerBlock.joined(helper.getLevel(), at,
                Conveying.GRAIN_AUGER.get().defaultBlockState().setValue(GrainAugerBlock.FACING, facing)), 3);
    }

    /** Places a chest at {@code pos} holding {@code stack}. */
    static Container chest(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        helper.setBlock(pos, Blocks.CHEST);
        Container chest = helper.getBlockEntity(pos);
        chest.setItem(0, stack);
        return chest;
    }

    /** How many of {@code item} the container at {@code pos} holds. */
    static int count(GameTestHelper helper, BlockPos pos, Item item) {
        return helper.getBlockEntity(pos) instanceof Container container ? container.countItem(item) : 0;
    }

    /** How many of {@code item} lie loose within a block of {@code pos}. */
    static int looseNear(GameTestHelper helper, BlockPos pos, Item item) {
        int count = 0;
        for (ItemEntity loose : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1.0))) {
            if (loose.getItem().is(item)) {
                count += loose.getItem().getCount();
            }
        }
        return count;
    }
}
