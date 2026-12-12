package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.TurningBinBlock;
import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.WormComposterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the compost heap's upgrades: the Turning Bin, and the Manure farm animals leave round a Feeding Trough. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompostHeapTests {
    private static final BlockPos BIN = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);
    private static final BlockPos TROUGH = new BlockPos(2, 1, 2);
    /** Wheat composts 65% of the time, so it's worth 65 points: eleven make a batch of 700. */
    private static final int WHEAT_PER_BATCH = 11;

    private CompostHeapTests() {
    }

    // --- Turning Bin

    @GameTest(template = "empty")
    public static void turningBinMakesTwiceTheFertilizerOfACompostBin(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        helper.assertTrue(bin.add(new ItemStack(Items.WHEAT, WHEAT_PER_BATCH), false) == WHEAT_PER_BATCH, "the wheat should all go in");
        helper.assertTrue(bin.getMatter() == WHEAT_PER_BATCH * 65, "eleven wheat are worth 715 points, has " + bin.getMatter());
        helper.assertTrue(bin.isComposting(), "a batch's worth of scraps should start composting");

        bin.turn();
        helper.assertTrue(bin.isAired() && bin.speed() == 1.0F, "a freshly turned pile rots at full speed");
        int finished = bin.rot(Composting.turningBinTime());
        helper.assertTrue(finished == 1, "one batch should be done after turningBinTime ticks, finished " + finished);
        helper.assertTrue(bin.getFertilizer() == TurningBinBlockEntity.FERTILIZER_PER_BATCH,
                "a batch should make two Fertilizer, made " + bin.getFertilizer());
        helper.assertTrue(bin.getMatter() == 15, "the batch should use 700 points, leaving 15, has " + bin.getMatter());
        helper.assertFalse(bin.isComposting(), "15 points is not enough for another batch");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anUnturnedPileRotsAtAQuarterOfTheSpeed(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        bin.add(new ItemStack(Items.WHEAT, WHEAT_PER_BATCH), false);
        helper.assertFalse(bin.isAired(), "a new bin hasn't been turned yet");
        helper.assertTrue(bin.speed() == TurningBinBlockEntity.STALE_SPEED, "unturned, it rots at a quarter speed, " + bin.speed());

        int time = Composting.turningBinTime();
        helper.assertTrue(bin.rot(time) == 0, "an unturned pile shouldn't finish a batch in turningBinTime ticks");
        helper.assertTrue(Math.abs(bin.getProgress() - time * TurningBinBlockEntity.STALE_SPEED) < 0.5F,
                "it should be a quarter done, progress " + bin.getProgress());
        // A turn airs it for a minute: then it catches up at full speed.
        bin.turn();
        helper.assertTrue(bin.rot((int) Math.ceil(time * (1.0F - TurningBinBlockEntity.STALE_SPEED))) == 1,
                "turned, the batch should finish in the time that's left at full speed");
        // The air runs out after a minute.
        bin.rot(TurningBinBlockEntity.AIR_TIME);
        helper.assertFalse(bin.isAired(), "a minute after its turn the pile needs turning again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void manureMakesABatchRotThreeTimesAsFast(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        bin.add(new ItemStack(Items.WHEAT, WHEAT_PER_BATCH), false);
        helper.assertTrue(bin.add(new ItemStack(Composting.MANURE.get(), 1), false) == 1, "Manure should go in");
        helper.assertTrue(bin.getMatter() == WHEAT_PER_BATCH * 65 + 100, "Manure composts too, worth 100 points: " + bin.getMatter());
        bin.turn();

        bin.rot(1);
        helper.assertTrue(bin.isHot() && bin.getManure() == 0, "the batch should take the Manure and heat up");
        helper.assertTrue(bin.speed() == TurningBinBlockEntity.HOT_SPEED, "a hot batch should rot three times as fast, " + bin.speed());
        helper.assertBlockProperty(BIN, TurningBinBlock.HOT, true);

        int time = Composting.turningBinTime();
        helper.assertTrue(bin.rot((int) Math.ceil(time / TurningBinBlockEntity.HOT_SPEED)) == 1,
                "a hot batch should be done in a third of the time");
        helper.assertTrue(bin.getFertilizer() == 2 && !bin.isHot(), "it should make two Fertilizer and cool down");
        helper.assertBlockProperty(BIN, TurningBinBlock.HOT, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turningBinTakesOnlyWhatComposts(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        helper.assertTrue(bin.add(new ItemStack(Items.COBBLESTONE, 8), false) == 0, "cobblestone doesn't compost");
        // Sixteen Manure at most wait to heat batches.
        helper.assertTrue(bin.add(new ItemStack(Composting.MANURE.get(), 64), false) == TurningBinBlockEntity.MAX_MANURE,
                "only " + TurningBinBlockEntity.MAX_MANURE + " Manure should go in");
        // Then the drum fills up with scraps: 2800 points in all.
        int room = (TurningBinBlockEntity.MAX_MATTER - bin.getMatter()) / 65;
        helper.assertTrue(bin.add(new ItemStack(Items.WHEAT, 64), false) == room, "the drum should take " + room + " more wheat");
        helper.assertTrue(bin.add(new ItemStack(Items.WHEAT, 64), false) == 0, "a full drum takes no more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickingFillsTurnsAndEmptiesTheBin(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wheat = new ItemStack(Items.WHEAT, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, wheat);
        BlockState state = helper.getBlockState(BIN);
        ItemInteractionResult result = state.useItemOn(wheat, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));
        helper.assertTrue(result.consumesAction(), "wheat should go in by hand");
        helper.assertTrue(wheat.getCount() == 64 - 43, "the drum should take the 43 wheat it has room for, left " + wheat.getCount());

        // 43 wheat are 2795 points: three batches, and 695 left over for the next.
        for (int batch = 0; batch < 4; batch++) {
            bin.turn();
            bin.rot(Composting.turningBinTime());
        }
        helper.assertTrue(bin.getFertilizer() == 6, "three batches should make six Fertilizer, made " + bin.getFertilizer());
        // An empty hand turns the drum and takes the Fertilizer.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.getBlockState(BIN).useWithoutItem(helper.getLevel(), player, hit(helper));
        helper.assertTrue(player.getInventory().countItem(ModRegistries.FERTILIZER.get()) == 6, "the player should get the six Fertilizer");
        helper.assertTrue(bin.getFertilizer() == 0 && bin.isAired(), "the drum should be empty of Fertilizer, and freshly turned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheBinAndTakeTheFertilizer(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        IItemHandler top = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BIN), Direction.UP);
        helper.assertTrue(top != null, "hoppers should reach the bin");
        ItemStack left = top.insertItem(0, new ItemStack(Items.CARROT, 20), false);
        helper.assertTrue(left.isEmpty() && bin.getMatter() == 20 * 65, "carrots should go in from a hopper, " + left);
        helper.assertTrue(top.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1, "stone shouldn't go in");
        helper.assertTrue(top.insertItem(1, new ItemStack(Items.CARROT), false).getCount() == 1, "nothing goes into the Fertilizer slot");

        bin.turn();
        bin.rot(Composting.turningBinTime());
        IItemHandler bottom = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BIN), Direction.DOWN);
        helper.assertTrue(bottom.extractItem(0, 64, false).isEmpty(), "scraps can't be taken back out");
        ItemStack taken = bottom.extractItem(1, 64, false);
        helper.assertTrue(taken.is(ModRegistries.FERTILIZER.get()) && taken.getCount() == 2, "a hopper should take the Fertilizer, " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRedstonePulseTurnsTheDrum(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        helper.assertFalse(bin.isAired(), "a new bin hasn't been turned");
        helper.setBlock(BIN.east(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(bin.isAired(), "power coming on should turn the drum");
        helper.assertBlockProperty(BIN, TurningBinBlock.POWERED, true);
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 400)
    public static void aWindmillKeepsTheDrumTurning(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        helper.setBlock(BIN.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(BIN.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        helper.assertTrue(TurningBinBlockEntity.binBelow(helper.getLevel(), helper.absolutePos(WINDMILL)) == bin,
                "the windmill should find the bin down its shafts");
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(BIN, TurningBinBlock.WIND, true);
            helper.assertTrue(bin.isAired(), "a windmill should keep the pile aired");
        });
    }

    @GameTest(template = "empty")
    public static void breakingTheBinSpillsItsFertilizer(GameTestHelper helper) {
        TurningBinBlockEntity bin = placeBin(helper);
        bin.add(new ItemStack(Items.WHEAT, WHEAT_PER_BATCH), false);
        bin.turn();
        bin.rot(Composting.turningBinTime());
        helper.destroyBlock(BIN);
        AABB around = new AABB(helper.absolutePos(BIN)).inflate(2.0);
        int spilled = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, item -> item.getItem().is(ModRegistries.FERTILIZER.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(spilled == 2, "the two Fertilizer should spill out, spilled " + spilled);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
        helper.succeed();
    }

    // --- Manure

    @GameTest(template = "empty")
    public static void grownAnimalsByATroughLeaveManure(GameTestHelper helper) {
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(TROUGH);
        helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 0));
        helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(4, 1, 4));
        Cow calf = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(0, 1, 4));
        calf.setAge(-24000);
        helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(4, 1, 0));
        AABB area = helper.getBounds();

        int left = trough.dropManure(helper.getLevel(), area, 1.0);
        helper.assertTrue(left == 2, "the grown cow and sheep should each leave Manure (not the calf or the rabbit), left " + left);
        helper.assertTrue(manureAround(helper, area) == 2, "two Manure should lie by the trough");
        helper.assertTrue(trough.dropManure(helper.getLevel(), area, 0.0) == 0, "with no chance, none is left");
        // No more than eight lie about at once.
        for (int i = 0; i < 10; i++) {
            trough.dropManure(helper.getLevel(), area, 1.0);
        }
        helper.assertTrue(manureAround(helper, area) == FeedingTroughBlockEntity.MAX_MANURE_AROUND,
                "only " + FeedingTroughBlockEntity.MAX_MANURE_AROUND + " Manure should pile up, found " + manureAround(helper, area));
        helper.setBlock(TROUGH, Blocks.AIR);
        helper.getLevel().getEntitiesOfClass(Animal.class, area).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void manureCompostsEverywhere(GameTestHelper helper) {
        ItemStack manure = new ItemStack(Composting.MANURE.get());
        helper.assertTrue(CompostBinBlock.compostChance(manure) == 1.0F, "Manure should always count in a Compost Bin");
        helper.assertTrue(WormComposterBlockEntity.scrapValue(manure) == 4, "Manure should be a worm's best meal, 4 scraps");
        helper.assertTrue(TurningBinBlockEntity.pointsFor(manure) == TurningBinBlockEntity.POINTS_PER_ITEM, "Manure is worth 100 points");
        helper.succeed();
    }

    private static TurningBinBlockEntity placeBin(GameTestHelper helper) {
        helper.setBlock(BIN, Composting.TURNING_BIN.get());
        return helper.getBlockEntity(BIN);
    }

    private static int manureAround(GameTestHelper helper, AABB area) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, item -> item.getItem().is(Composting.MANURE.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static BlockHitResult hit(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(BIN);
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }
}
