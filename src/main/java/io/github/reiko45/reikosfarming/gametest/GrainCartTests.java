package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.FarmTrailerEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity;
import io.github.reiko45.reikosfarming.tractor.GrainCartEntity;
import io.github.reiko45.reikosfarming.tractor.GrainCartMenu;
import io.github.reiko45.reikosfarming.tractor.GrainCarts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Grain Cart on Reiko's Car Mod's Farm Tractor: hitching it like a Farm Trailer, its bin taking only crops, grain and
 * seeds, its screen's auger button, the driver's key swinging the auger out over the left side and folding it, and the auger pouring
 * the bin into a chest or a parked Farm Trailer under its spout, and waiting with nothing there.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrainCartTests {
    private GrainCartTests() {
    }

    @GameTest(template = FIELD)
    public static void aGrainCartHitchesAndHoldsOnlyCropsGrainAndSeeds(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        GrainCartEntity cart = hitch(helper, tractor);
        Vec3 ball = tractor.hitchPoint();
        helper.assertTrue(horizontal(cart.coupler(), ball) < 1.0E-6, "the coupler should sit on the tow ball");
        helper.assertTrue(cart.getZ() < ball.z - GrainCartEntity.COUPLER_FORWARD + 0.01, "it should be behind the tractor");
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertFalse(FarmTrailers.hitch(tractor, player, new ItemStack(FarmTrailers.ITEM.get())),
                "a tractor tows a Grain Cart or a Farm Trailer, not both");

        helper.assertTrue(cart.load(new ItemStack(Items.WHEAT, 64)).isEmpty(), "wheat goes in");
        helper.assertTrue(cart.load(new ItemStack(Items.WHEAT_SEEDS, 10)).isEmpty(), "seeds go in");
        helper.assertTrue(cart.load(new ItemStack(Items.COBBLESTONE, 5)).getCount() == 5, "cobblestone doesn't");
        IItemHandler handler = cart.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, null);
        helper.assertTrue(handler != null && handler.getSlots() == GrainCartEntity.ROWS * 9, "its bin has " + GrainCartEntity.ROWS * 9 + " slots");
        helper.assertTrue(handler.insertItem(5, new ItemStack(Items.BREAD), false).getCount() == 1, "nor does bread, by a hopper");
        helper.assertTrue(handler.insertItem(5, new ItemStack(Items.CARROT, 3), false).isEmpty(), "but carrots do");

        // Its screen: the auger button swings the auger out, and shift-clicking cobblestone in does nothing.
        Player opener = helper.makeMockPlayer(GameType.SURVIVAL);
        opener.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 8));
        GrainCartMenu menu = new GrainCartMenu(1, opener.getInventory(), cart);
        int cobblestoneSlot = GrainCartEntity.ROWS * 9;
        helper.assertTrue(menu.quickMoveStack(opener, cobblestoneSlot).isEmpty() && opener.getInventory().getItem(9).getCount() == 8,
                "cobblestone isn't shift-clicked into the bin");
        helper.assertTrue(menu.clickMenuButton(opener, GrainCartMenu.AUGER_BUTTON) && cart.isAugerOut(), "the button swings the auger out");

        // Picked up, its item keeps the load.
        ItemStack item = cart.toItem();
        helper.assertTrue(item.is(GrainCarts.ITEM.get()), "it's picked up as a Grain Cart");
        helper.assertTrue(item.getOrDefault(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                .nonEmptyStream().mapToInt(ItemStack::getCount).sum() == 77, "with its load inside");
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void theDriversKeySwingsTheAugerOutOverTheLeftSideAndFoldsIt(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        GrainCartEntity cart = hitch(helper, tractor);
        Player driver = drive(helper, tractor);
        // Folded, the spout is across the front of the bin; out, it's well out past the left side (east, facing south).
        Vec3 folded = cart.spout(0.0F).subtract(cart.position());
        helper.assertTrue(Math.abs(folded.x) < GrainCartEntity.BODY_WIDTH / 2.0 + 0.3 && folded.z > 0.9,
                "folded, the spout is in front of the bin: " + folded);
        Vec3 out = cart.spout(1.0F).subtract(cart.position());
        helper.assertTrue(out.x > GrainCartEntity.BODY_WIDTH / 2.0 + 1.0, "swung out, the spout is out past the left side: " + out);

        FrontLoaderEntity.useFromSeat(driver);
        helper.assertTrue(cart.isAugerOut(), "the driver's key swings the auger out");
        helper.startSequence()
                .thenExecute(() -> helper.assertTrue(cart.augerStatus() == GrainCartEntity.AugerStatus.SWINGING
                        || cart.augerSwing(1.0F) < 1.0F, "it takes a while to swing round"))
                .thenWaitUntil(() -> helper.assertTrue(cart.augerStatus() == GrainCartEntity.AugerStatus.EMPTY,
                        "swung out over an empty bin, it says so"))
                .thenExecute(() -> {
                    FrontLoaderEntity.useFromSeat(driver);
                    helper.assertFalse(cart.isAugerOut(), "pressed again, it folds the auger");
                })
                .thenWaitUntil(() -> helper.assertTrue(cart.augerStatus() == GrainCartEntity.AugerStatus.FOLDED
                        && cart.augerSwing(1.0F) == 0.0F, "it folds up again"))
                .thenSucceed();
    }

    /** With sky access: the test's barrier roof would otherwise come between the spout, high over the field, and the chest. */
    @GameTest(template = FIELD, timeoutTicks = 200, skyAccess = true)
    public static void theAugerPoursTheBinIntoAChestUnderItsSpout(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        GrainCartEntity cart = hitch(helper, tractor);
        cart.load(new ItemStack(Items.WHEAT, 64));
        cart.load(new ItemStack(Items.WHEAT, 40));
        cart.load(new ItemStack(Items.BEETROOT_SEEDS, 20));
        BlockPos chestAt = underSpout(cart, tractor);
        helper.getLevel().setBlock(chestAt, Blocks.CHEST.defaultBlockState(), 3);
        Container chest = (Container) helper.getLevel().getBlockEntity(chestAt);
        cart.toggleAuger(null);
        boolean[] pouring = {false};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    pouring[0] |= cart.augerStatus() == GrainCartEntity.AugerStatus.UNLOADING && !cart.pouring().isEmpty();
                    helper.assertTrue(chest.countItem(Items.WHEAT) == 104 && chest.countItem(Items.BEETROOT_SEEDS) == 20,
                            "the bin pours into the chest, got " + chest.countItem(Items.WHEAT) + " wheat, " + cart.augerStatus());
                })
                .thenWaitUntil(() -> helper.assertTrue(cart.augerStatus() == GrainCartEntity.AugerStatus.EMPTY, "then it's empty"))
                .thenExecute(() -> {
                    helper.assertTrue(pouring[0], "it said it was pouring while it poured");
                    helper.assertTrue(cart.bed().isEmpty(), "nothing's left in the bin");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void withNothingUnderItTheAugerWaitsThenFillsATrailerParkedThere(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 14.5);
        GrainCartEntity cart = hitch(helper, tractor);
        cart.load(new ItemStack(Items.CARROT, 30));
        cart.toggleAuger(null);
        Vec3 spout = cart.spout(1.0F);
        helper.startSequence()
                .thenExecuteAfter(45, () -> {
                    helper.assertTrue(cart.augerStatus() == GrainCartEntity.AugerStatus.NOTHING_UNDER, "with nothing under the spout it says so");
                    helper.assertTrue(cart.bed().countItem(Items.CARROT) == 30, "and keeps its load");
                    helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(spout, spout).inflate(3.0, 6.0, 3.0))
                            .isEmpty(), "it spills nothing on the ground");
                    FarmTrailerEntity trailer = FarmTrailers.ENTITY.get().create(helper.getLevel());
                    trailer.moveTo(spout.x, tractor.getY(), spout.z, 0.0F, 0.0F);
                    helper.getLevel().addFreshEntity(trailer);
                })
                .thenWaitUntil(() -> {
                    FarmTrailerEntity trailer = helper.getLevel().getEntitiesOfClass(FarmTrailerEntity.class,
                            new AABB(spout, spout).inflate(2.0, 6.0, 2.0), parked -> !(parked instanceof GrainCartEntity)).stream()
                            .findFirst().orElse(null);
                    helper.assertTrue(trailer != null && trailer.bed().countItem(Items.CARROT) == 30,
                            "the carrots pour into the trailer parked under the spout");
                })
                .thenSucceed();
    }

    // --- Helpers

    private static GrainCartEntity hitch(GameTestHelper helper, CarEntity tractor) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(FarmTrailers.hitch(tractor, player, new ItemStack(GrainCarts.ITEM.get())), "the cart should hitch");
        GrainCartEntity cart = GrainCartEntity.of(tractor);
        helper.assertTrue(cart != null, "the hitched cart should be found");
        return cart;
    }

    /** The block on the ground under where the spout pours, swung out (absolute). */
    private static BlockPos underSpout(GrainCartEntity cart, CarEntity tractor) {
        Vec3 spout = cart.spout(1.0F);
        return BlockPos.containing(spout.x, tractor.getY() + 0.5, spout.z);
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        return Math.sqrt(Mth.square(a.x - b.x) + Mth.square(a.z - b.z));
    }
}
