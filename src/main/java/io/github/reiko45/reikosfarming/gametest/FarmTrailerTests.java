package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.LINE_X;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.registry.ModEntities;
import com.reiko.cars.trailer.TrailerEntity;
import com.reiko.cars.trailer.TrailerType;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.HarvesterEntity;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Trailer on Reiko's Car Mod's Farm Tractor. As in {@link PlowTests}, the tractor's driven by moving
 * it a quarter block a tick.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmTrailerTests {
    private FarmTrailerTests() {
    }

    @GameTest(template = FIELD)
    public static void trailerHitchesToTheTowBall(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);

        Vec3 ball = tractor.hitchPoint();
        helper.assertTrue(horizontal(trailer.coupler(), ball) < 1.0E-6, "the coupler should sit on the tow ball");
        helper.assertTrue(trailer.getYRot() == tractor.getYRot(), "it should start out straight behind");
        helper.assertTrue(trailer.getZ() < tractor.getZ() - 3.5, "it should be behind the tractor");
        helper.assertTrue(FarmTrailerEntity.of(tractor) == trailer, "the tractor should know its trailer");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void trailerSwingsRoundBehindTheTractor(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 4.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        drive(helper, tractor);

        // An S-bend: an eighth of a turn one way, then back the other, then straight on.
        helper.startSequence()
                .thenExecuteFor(15, () -> {
                    checkOnTheHitch(helper, tractor, trailer);
                    tractor.setYRot(tractor.getYRot() + 3.0F);
                    forward(tractor);
                })
                .thenExecute(() -> helper.assertTrue(Math.abs(Mth.wrapDegrees(trailer.getYRot() - tractor.getYRot())) > 10.0F,
                        "coming out of the bend, the trailer should still be swinging round"))
                .thenExecuteFor(15, () -> {
                    checkOnTheHitch(helper, tractor, trailer);
                    tractor.setYRot(tractor.getYRot() - 3.0F);
                    forward(tractor);
                })
                .thenExecuteFor(30, () -> {
                    checkOnTheHitch(helper, tractor, trailer);
                    forward(tractor);
                })
                .thenExecute(() -> helper.assertTrue(Math.abs(Mth.wrapDegrees(trailer.getYRot() - tractor.getYRot())) < 5.0F,
                        "on the straight, it should line up behind again"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void backingUpJackknifesNoFurtherThanItsLimit(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        drive(helper, tractor);
        trailer.setYRot(10.0F); // a little off straight: backing up makes it worse
        trailer.setPos(FarmTrailerEntity.middleFor(FarmTrailerEntity.hitchPoint(tractor, 1.0F), 10.0F));

        helper.startSequence()
                .thenExecuteFor(30, () -> {
                    move(tractor, -STEP);
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(trailer.getYRot() - tractor.getYRot())) <= FarmTrailerEntity.MAX_SWING + 1.0E-3,
                            "it should never swing further round than its limit");
                })
                .thenExecute(() -> helper.assertTrue(Math.abs(Mth.wrapDegrees(trailer.getYRot() - tractor.getYRot())) > 20.0F,
                        "backing up, it should have swung further off straight"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void trailerHitchesBehindTheHarvester(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        AttachmentHitching.hitch(tractor, player, new ItemStack(ModRegistries.HARVESTER.get()));
        FarmTrailerEntity trailer = hitch(helper, tractor);
        AttachmentEntity harvester = AttachmentEntity.of(tractor);

        helper.runAfterDelay(2, () -> {
            Vec3 back = harvester.position().add(0.0, 0.0, -harvester.rearHitch());
            helper.assertTrue(horizontal(trailer.coupler(), back) < 1.0E-6, "the coupler should sit on the hitch at the back of the harvester");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD)
    public static void harvesterSpillsIntoTheTrailerOnceItsBinIsFull(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 8.5);
        farmland(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int z = 8; z <= 14; z++) {
            for (int x = 3; x <= 5; x++) {
                helper.setBlock(new BlockPos(x, 1, z), wheat.getStateForAge(wheat.getMaxAge()));
            }
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        AttachmentHitching.hitch(tractor, player, new ItemStack(ModRegistries.HARVESTER.get()));
        HarvesterEntity harvester = (HarvesterEntity) AttachmentEntity.of(tractor);
        for (int slot = 0; slot < harvester.storage().getContainerSize(); slot++) {
            harvester.storage().setItem(slot, new ItemStack(Items.DIRT, 64)); // a full bin
        }
        harvester.setLowered(true);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(36, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(wheat.getAge(helper.getBlockState(new BlockPos(4, 1, 10))) == 0, "the wheat should be harvested");
                    helper.assertTrue(trailer.bed().countItem(Items.WHEAT) >= 15, "the wheat should be in the trailer");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void seederSowsFromTheTrailerWhenItsBoxIsEmpty(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 8.5);
        farmland(helper);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        AttachmentHitching.hitch(tractor, player, new ItemStack(ModRegistries.SEEDER.get()));
        SeederEntity seeder = (SeederEntity) AttachmentEntity.of(tractor);
        seeder.setLowered(true);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        trailer.load(new ItemStack(Items.WHEAT_SEEDS, 64));
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(20, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(4, 1, 8));
                    helper.assertTrue(trailer.bed().countItem(Items.WHEAT_SEEDS) < 64, "the seeds should come out of the trailer");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void driversKeyUnhitchesTheTrailerAndBackingUpHitchesItAgain(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        Player driver = drive(helper, tractor);

        AttachmentHitching.toggleFromSeat(driver); // nothing to lower: it unhitches the trailer
        helper.assertFalse(trailer.isHitched(), "the key should unhitch the trailer");

        helper.startSequence()
                .thenExecuteFor(5, () -> helper.assertFalse(trailer.isHitched(), "it shouldn't hitch itself straight back on"))
                .thenExecuteFor(12, () -> move(tractor, STEP)) // pull away 3 blocks
                .thenExecute(() -> helper.assertFalse(trailer.isHitched(), "it should stay parked"))
                .thenExecuteFor(14, () -> move(tractor, -STEP)) // and back up to it again
                .thenExecute(() -> helper.assertTrue(trailer.isHitchedTo(tractor), "backing up to it should hitch it"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void aParkedTrailerOnlyHitchesToADrivenTractor(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity trailer = park(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(5, () -> helper.assertFalse(trailer.isHitched(), "nobody's driving: it shouldn't hitch"))
                .thenExecute(() -> drive(helper, tractor))
                .thenExecuteFor(2, () -> {
                })
                .thenExecute(() -> helper.assertTrue(trailer.isHitchedTo(tractor), "with a driver, it should hitch"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void sneakingUnhitchesThenPicksUpTheTrailerWithItsLoad(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        trailer.load(new ItemStack(Items.CARROT, 40));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);

        player.interactOn(trailer, InteractionHand.MAIN_HAND);
        helper.assertFalse(trailer.isHitched(), "sneak-right-clicking should unhitch it");
        helper.assertFalse(trailer.isRemoved(), "unhitched, it should stay parked");

        player.interactOn(trailer, InteractionHand.MAIN_HAND);
        helper.assertTrue(trailer.isRemoved(), "sneak-right-clicking it parked should pick it up");
        ItemStack item = player.getInventory().items.stream().filter(stack -> stack.is(FarmTrailers.ITEM.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(!item.isEmpty(), "the trailer should go into the inventory");
        int carrots = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(carrots, 40, "carrots kept in the trailer item");

        // Parked again from the item, it still has them.
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos ground = helper.absolutePos(new BlockPos(4, 0, 4));
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false)));
        List<FarmTrailerEntity> parked = trailers(helper);
        helper.assertTrue(parked.size() == 1 && parked.get(0).bed().countItem(Items.CARROT) == 40, "the parked trailer should have its carrots");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aHopperUnderAParkedTrailerEmptiesIt(GameTestHelper helper) {
        tractor(helper, 18.5);
        BlockPos hopper = new BlockPos(4, 0, 6);
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        FarmTrailerEntity trailer = FarmTrailers.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 1.0, 6.5));
        trailer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(trailer);
        trailer.load(new ItemStack(Items.POTATO, 10));

        helper.succeedWhen(() -> {
            HopperBlockEntity entity = (HopperBlockEntity) helper.getBlockEntity(hopper);
            helper.assertTrue(entity.countItem(Items.POTATO) > 0, "the hopper should take potatoes out of the trailer");
        });
    }

    @GameTest(template = FIELD)
    public static void theCarModsTrailerTakesTheTowBall(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity farmTrailer = hitch(helper, tractor);
        TrailerEntity trailer = ModEntities.trailer(TrailerType.LIVESTOCK_TRAILER).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 5.5));
        trailer.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(trailer);

        trailer.startRiding(tractor, true); // what the car mod's hitch key does
        helper.assertTrue(tractor.trailer() == trailer, "the car mod's trailer should be hitched");
        helper.assertFalse(farmTrailer.isHitched(), "the Farm Trailer should be unhitched");
        helper.assertFalse(farmTrailer.isRemoved(), "and left parked");

        // With the car mod's trailer on, a Farm Trailer can't go on.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(FarmTrailers.hitch(tractor, player, new ItemStack(FarmTrailers.ITEM.get())), "no Farm Trailer while a trailer's on");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void onlyAFarmTractorTowsIt(GameTestHelper helper) {
        PlowTests.tractor(helper, 12.5).discard();
        CarEntity pickup = ModEntities.car(CarType.HEAVY_PICKUP).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 12.5));
        pickup.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(pickup);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(FarmTrailers.ITEM.get());

        helper.assertFalse(FarmTrailers.hitch(pickup, player, stack), "a pickup shouldn't take a Farm Trailer");
        helper.assertTrue(stack.getCount() == 1, "the player should keep the trailer");
        helper.assertTrue(trailers(helper).isEmpty(), "no trailer should appear");
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void trailerStaysParkedWhenItsTractorIsGone(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 12.5);
        FarmTrailerEntity trailer = hitch(helper, tractor);
        tractor.discard(); // picked up as an item, say

        helper.succeedWhen(() -> {
            helper.assertFalse(trailer.isHitched(), "the trailer should be left unhitched");
            helper.assertFalse(trailer.isRemoved(), "and parked where it was");
        });
    }

    // ---- helpers

    private static FarmTrailerEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(FarmTrailers.hitch(tractor, player, new ItemStack(FarmTrailers.ITEM.get())), "the trailer should hitch");
        FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
        helper.assertTrue(trailer != null, "the hitched trailer should be found");
        return trailer;
    }

    /** Parks a trailer behind {@code tractor} with its coupler right under the tow ball, but not hitched. */
    private static FarmTrailerEntity park(GameTestHelper helper, CarEntity tractor) {
        FarmTrailerEntity trailer = FarmTrailers.ENTITY.get().create(helper.getLevel());
        Vec3 middle = FarmTrailerEntity.middleFor(FarmTrailerEntity.hitchPoint(tractor, 1.0F), tractor.getYRot());
        trailer.moveTo(middle.x, tractor.getY(), middle.z, tractor.getYRot(), 0.0F);
        helper.getLevel().addFreshEntity(trailer);
        return trailer;
    }

    /** Moves the tractor a quarter block the way it's facing. */
    private static void forward(CarEntity tractor) {
        Vec3 step = FarmTrailerEntity.forward(tractor.getYRot()).scale(STEP);
        tractor.setPos(tractor.position().add(step));
    }

    /** The trailer's coupler should be right on the tractor's hitch, and it no further round than it can swing. */
    private static void checkOnTheHitch(GameTestHelper helper, CarEntity tractor, FarmTrailerEntity trailer) {
        helper.assertTrue(horizontal(trailer.coupler(), FarmTrailerEntity.hitchPoint(tractor, 1.0F)) < 1.0E-6,
                "the coupler should stay on the tow ball");
        helper.assertTrue(Math.abs(Mth.wrapDegrees(trailer.getYRot() - tractor.getYRot())) <= FarmTrailerEntity.MAX_SWING + 1.0E-3,
                "it should never swing further round than its limit");
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.sqrt(Mth.square(a.x - b.x) + Mth.square(a.z - b.z));
    }

    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
    }

    private static List<FarmTrailerEntity> trailers(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(FarmTrailerEntity.class, field(helper), FarmTrailerEntity::isAlive);
    }
}
