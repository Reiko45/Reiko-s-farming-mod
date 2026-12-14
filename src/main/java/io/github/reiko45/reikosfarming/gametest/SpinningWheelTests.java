package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlock;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Spinning Wheel: what it spins into which yarn, in which colour, by hand, by redstone and through hoppers. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpinningWheelTests {
    private static final BlockPos WHEEL = new BlockPos(1, 1, 1);

    private SpinningWheelTests() {
    }

    @GameTest(template = "empty")
    public static void woolSpinsIntoFourYarnOfItsColourInFourTurns(GameTestHelper helper) {
        SpinningWheelBlockEntity wheel = placeWheel(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Blue wool goes on the distaff.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_WOOL, 2));
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getFiber().is(Items.BLUE_WOOL) && wheel.getFiber().getCount() == 2, "the wool should go on the wheel");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "out of the player's hand");
        helper.assertTrue(wheel.spinsNeeded() == 4, "wool takes four turns, not " + wheel.spinsNeeded());

        // Three turns spin, the fourth makes the yarn.
        for (int turn = 1; turn <= 3; turn++) {
            helper.useBlock(WHEEL, player);
            helper.assertTrue(wheel.getSpins() == turn, "turn " + turn + " should count");
            helper.assertTrue(wheel.getYarn().isEmpty(), "no yarn before the last turn");
        }
        helper.assertTrue(wheel.bobbinFill() == 1, "some yarn shows on the bobbin while it spins");
        helper.useBlock(WHEEL, player);
        ItemStack yarn = wheel.getYarn();
        helper.assertTrue(yarn.is(Knitting.WOOL_YARN.get()) && yarn.getCount() == 4, "one wool should spin into four yarn, got " + yarn);
        helper.assertTrue(yarn.get(Dyeing.DYE_COLOR.get()) == DyeColor.BLUE, "blue wool spins blue yarn");
        helper.assertTrue(wheel.getFiber().getCount() == 1 && wheel.getSpins() == 0, "a wool used and the next batch started");
        helper.assertTrue(wheel.bobbinColor() == (DyeColor.BLUE.getTextureDiffuseColor() & 0xFFFFFF), "the bobbin shows blue yarn");

        // An empty hand takes the yarn.
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getYarn().isEmpty(), "the yarn should come off");
        helper.assertTrue(player.getInventory().countItem(Knitting.WOOL_YARN.get()) == 4, "and into the player's inventory");

        // White wool spins plain wool yarn, with no colour of its own.
        wheel.takeAll();
        SpinningWheelBlockEntity.Spin spin = spinBatch(wheel, new ItemStack(Items.WHITE_WOOL), true);
        helper.assertTrue(spin == SpinningWheelBlockEntity.Spin.FINISHED, "white wool spins, " + spin);
        helper.assertFalse(wheel.getYarn().has(Dyeing.DYE_COLOR.get()), "into undyed yarn");
        helper.assertTrue(SpinningWheelBlockEntity.colorOf(wheel.getYarn()) == YarnKind.WOOL.naturalColor(), "which shows white");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void llamaFiberSilkAndRabbitFurSpinIntoTheirYarns(GameTestHelper helper) {
        SpinningWheelBlockEntity wheel = placeWheel(helper);

        // A brown llama's fiber spins into brown Llama Yarn, two from two.
        ItemStack brownFiber = Dyeing.dyed(new ItemStack(LlamaFleece.LLAMA_FIBER.get(), 2), DyeColor.BROWN);
        helper.assertTrue(spinBatch(wheel, brownFiber, true) == SpinningWheelBlockEntity.Spin.FINISHED, "llama fiber should spin");
        helper.assertTrue(wheel.getYarn().is(Knitting.LLAMA_YARN.get()) && wheel.getYarn().getCount() == 2, "into two Llama Yarn");
        helper.assertTrue(wheel.getYarn().get(Dyeing.DYE_COLOR.get()) == DyeColor.BROWN, "brown, like the fiber");
        wheel.takeAll();

        // A cocoon reels into two Silk Yarn; two Silk Thread twist into one, in two turns.
        helper.assertTrue(spinBatch(wheel, new ItemStack(Sericulture.SILK_COCOON.get()), true) == SpinningWheelBlockEntity.Spin.FINISHED,
                "a cocoon should spin");
        helper.assertTrue(wheel.getYarn().is(Knitting.SILK_YARN.get()) && wheel.getYarn().getCount() == 2, "into two Silk Yarn");
        wheel.addFiber(new ItemStack(Sericulture.SILK_THREAD.get(), 2));
        helper.assertTrue(wheel.spinsNeeded() == 2, "thread takes two turns");
        wheel.spin();
        helper.assertTrue(wheel.spin() == SpinningWheelBlockEntity.Spin.FINISHED, "two turns spin the thread");
        helper.assertTrue(wheel.getYarn().getCount() == 3 && wheel.getFiber().isEmpty(), "into one more Silk Yarn");
        wheel.takeAll();

        // Rabbit fur spins into Wool Yarn.
        helper.assertTrue(spinBatch(wheel, new ItemStack(RabbitHutches.RABBIT_FUR.get(), 2), true) == SpinningWheelBlockEntity.Spin.FINISHED,
                "rabbit fur should spin");
        helper.assertTrue(wheel.getYarn().is(Knitting.WOOL_YARN.get()) && wheel.getYarn().getCount() == 2, "into two Wool Yarn");
        helper.assertTrue(YarnKind.of(wheel.getYarn()) == YarnKind.WOOL, "which is wool yarn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWheelNeedsEnoughFiberAndRoomOnTheBobbin(GameTestHelper helper) {
        SpinningWheelBlockEntity wheel = placeWheel(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // An empty wheel, and things that don't spin.
        helper.assertTrue(wheel.spin() == SpinningWheelBlockEntity.Spin.EMPTY, "nothing to spin on an empty wheel");
        helper.assertFalse(wheel.canSpin(new ItemStack(Items.DIRT)), "dirt doesn't spin");
        helper.assertTrue(wheel.addFiber(new ItemStack(Items.STRING, 4)) == 0, "string doesn't go on the distaff");

        // One llama fiber isn't a batch; another kind of fiber can't go on with it.
        helper.assertTrue(wheel.addFiber(new ItemStack(LlamaFleece.LLAMA_FIBER.get())) == 1, "a llama fiber goes on");
        helper.assertTrue(wheel.spin() == SpinningWheelBlockEntity.Spin.NOT_ENOUGH, "but one isn't enough to spin");
        helper.assertTrue(wheel.addFiber(new ItemStack(Items.WHITE_WOOL)) == 0, "wool doesn't go on with llama fiber");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHITE_WOOL));
        helper.useBlock(WHEEL, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "so the player keeps it");

        // A bobbin of another yarn has no room for this batch.
        wheel.takeAll();
        wheel.addFiber(new ItemStack(Items.WHITE_WOOL, 20));
        for (int batch = 0; batch < 16; batch++) {
            for (int turn = 0; turn < 4; turn++) {
                wheel.spin();
            }
        }
        helper.assertTrue(wheel.getYarn().getCount() == 64, "sixteen wool fill the bobbin with 64 yarn, got " + wheel.getYarn().getCount());
        helper.assertTrue(wheel.bobbinFill() == 3, "and it looks full");
        helper.assertTrue(wheel.spin() == SpinningWheelBlockEntity.Spin.FULL, "a full bobbin takes no more");

        // Sneaking takes everything off.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(WHEEL, player);
        helper.assertTrue(wheel.getYarn().isEmpty() && wheel.getFiber().isEmpty(), "sneaking with an empty hand takes it all");
        helper.assertTrue(player.getInventory().countItem(Items.WHITE_WOOL) == 4, "the wool left over comes back");
        helper.assertTrue(player.getInventory().countItem(Knitting.WOOL_YARN.get()) == 64, "with the yarn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneTurnsTheWheelAndHoppersLoadAndEmptyIt(GameTestHelper helper) {
        SpinningWheelBlockEntity wheel = placeWheel(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(WHEEL), Direction.UP);
        helper.assertTrue(handler != null, "the wheel should take hoppers");

        // Fiber goes into the distaff, not the bobbin; nothing that doesn't spin goes in.
        helper.assertTrue(handler.insertItem(SpinningWheelBlockEntity.YARN, new ItemStack(Items.WHITE_WOOL), false).getCount() == 1,
                "nothing goes onto the bobbin");
        helper.assertTrue(handler.insertItem(SpinningWheelBlockEntity.FIBER, new ItemStack(Items.DIRT), false).getCount() == 1,
                "dirt doesn't go on");
        helper.assertTrue(handler.insertItem(SpinningWheelBlockEntity.FIBER, new ItemStack(Items.WHITE_WOOL, 3), false).isEmpty(),
                "wool goes on");

        // Four redstone pulses spin a batch.
        for (int pulse = 0; pulse < 4; pulse++) {
            helper.setBlock(WHEEL.east(), Blocks.REDSTONE_BLOCK);
            helper.setBlock(WHEEL.east(), Blocks.AIR);
        }
        helper.assertTrue(wheel.getYarn().getCount() == 4, "four pulses spin a wool, got " + wheel.getYarn().getCount() + " yarn");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(WHEEL)).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(WHEEL)) > 0, "a comparator reads the yarn waiting");

        // Hoppers take yarn out, never fiber.
        helper.assertTrue(handler.extractItem(SpinningWheelBlockEntity.FIBER, 1, false).isEmpty(), "fiber doesn't come out");
        helper.assertTrue(handler.extractItem(SpinningWheelBlockEntity.YARN, 64, false).getCount() == 4, "yarn does");

        // Broken, it drops itself and what's on it.
        helper.getLevel().destroyBlock(helper.absolutePos(WHEEL), true);
        helper.runAfterDelay(1, () -> {
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(WHEEL)).inflate(2));
            helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Knitting.SPINNING_WHEEL_ITEM.get())), "the wheel drops itself");
            helper.assertTrue(drops.stream().anyMatch(item -> item.getItem().is(Items.WHITE_WOOL) && item.getItem().getCount() == 2),
                    "and the wool left on it");
            helper.succeed();
        });
    }

    private static SpinningWheelBlockEntity placeWheel(GameTestHelper helper) {
        helper.setBlock(WHEEL, Knitting.SPINNING_WHEEL.get().defaultBlockState().setValue(SpinningWheelBlock.FACING, Direction.SOUTH));
        return (SpinningWheelBlockEntity) helper.getBlockEntity(WHEEL);
    }

    /** Puts {@code fiber} on the wheel if {@code load}, and turns it until a batch is done or it can't. Returns the last turn. */
    private static SpinningWheelBlockEntity.Spin spinBatch(SpinningWheelBlockEntity wheel, ItemStack fiber, boolean load) {
        if (load) {
            wheel.addFiber(fiber);
        }
        SpinningWheelBlockEntity.Spin spin;
        do {
            spin = wheel.spin();
        } while (spin == SpinningWheelBlockEntity.Spin.SPUN);
        return spin;
    }
}
