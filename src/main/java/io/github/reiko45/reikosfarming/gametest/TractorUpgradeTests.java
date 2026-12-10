package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.LINE_X;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.STEP;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.drive;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.field;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.move;
import static io.github.reiko45.reikosfarming.gametest.PlowTests.tractor;

import com.mojang.authlib.GameProfile;
import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.registry.ModEntities;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.FrontTankEntity;
import io.github.reiko45.reikosfarming.tractor.HarvesterEntity;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import io.github.reiko45.reikosfarming.tractor.ToolboxEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import java.util.OptionalInt;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * Tests for the Farm Tractor's upgrades: the Front Tank, the Tractor Toolbox and the Wing Kit. The tractor is driven down
 * the plow's test field as in {@link PlowTests}: it starts on the middle line, x 4.5, and a winged attachment's strip
 * covers x 2 to 6.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TractorUpgradeTests {
    /** MJ in a bucket of BuildCraft's dense fuel, which diesels run on. */
    private static final double DENSE_BUCKET = 360_000.0;

    private TractorUpgradeTests() {
    }

    // ---- front tank

    @GameTest(template = FIELD)
    public static void frontTankFitsOnTheTractorsNose(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.FRONT_TANK.get()));

        player.interactOn(tractor, InteractionHand.MAIN_HAND);

        FrontTankEntity tank = TractorPartEntity.find(tractor, FrontTankEntity.class);
        helper.assertTrue(tank != null, "the front tank should be fitted");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the front tank should leave the player's hand");
        helper.assertTrue(tank.getZ() > tractor.getZ() + 2.0 && Math.abs(tank.getX() - tractor.getX()) < 1.0E-6,
                "facing +z, the tank should sit just ahead of the tractor's nose, at " + tank.position());
        helper.assertFalse(tank.getBoundingBox().intersects(tractor.getBoundingBox()), "the tank should be clickable outside the tractor's hitbox");
        helper.assertTrue(player.getVehicle() == null, "fitting it shouldn't put the player in the seat");

        // A second one doesn't fit.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.FRONT_TANK.get()));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a second front tank should be refused");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void upgradesOnlyFitAFarmTractor(GameTestHelper helper) {
        CarEntity pickup = ModEntities.car(CarType.PICKUP_TRUCK).create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, 10.5));
        pickup.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(pickup);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        for (Item upgrade : new Item[] {TractorUpgrades.FRONT_TANK.get(), TractorUpgrades.TOOLBOX.get()}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(upgrade));
            player.interactOn(pickup, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().is(upgrade), "a pickup truck takes no " + upgrade);
        }
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(TractorPartEntity.class, field(helper)).isEmpty(), "nothing should be fitted");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void frontTankTakesDieselByTheBucket(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, bucketOf(helper, "fuel_dense"));
        player.interactOn(tank, InteractionHand.MAIN_HAND);
        helper.assertTrue(Math.abs(tank.fuel() - DENSE_BUCKET) < 1.0, "a bucket of dense fuel should go in, but it holds " + tank.fuel());
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the player should get the empty bucket back");

        // Light fuel is for gasoline cars: refused.
        ItemStack light = bucketOf(helper, "fuel_light");
        player.setItemInHand(InteractionHand.MAIN_HAND, light);
        player.interactOn(tank, InteractionHand.MAIN_HAND);
        helper.assertTrue(Math.abs(tank.fuel() - DENSE_BUCKET) < 1.0, "light fuel shouldn't go in");
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), light), "the player should keep the bucket of light fuel");

        // Fill it to the brim: the ninth bucket doesn't fit.
        for (int i = 1; i < FrontTankEntity.CAPACITY_BUCKETS; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, bucketOf(helper, "fuel_dense"));
            player.interactOn(tank, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(tank.room() < 1.0, "eight buckets should fill it");
        ItemStack ninth = bucketOf(helper, "fuel_dense");
        player.setItemInHand(InteractionHand.MAIN_HAND, ninth);
        player.interactOn(tank, InteractionHand.MAIN_HAND);
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), ninth), "a full tank should take no more");
        helper.assertTrue(tank.fillLevel() > 0.99F, "the gauge should read full");
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void frontTankTopsUpTheTractor(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        tank.setFuel(FrontTankEntity.capacity());
        double capacity = tractor.tankCapacity();
        tractor.setFuel(0.0);

        helper.startSequence()
                .thenExecuteAfter(FrontTankEntity.TOP_UP_EVERY + 1, () -> {
                    helper.assertTrue(tractor.fuelRoom() < 1.0, "an empty tractor should be filled up from the front tank");
                    helper.assertTrue(Math.abs(tank.fuel() - (FrontTankEntity.capacity() - capacity)) < 1.0,
                            "the front tank should have given what the tractor took");
                    // Nearly full: left alone until a tenth of the tank has gone.
                    tractor.setFuel(capacity * 0.95);
                })
                .thenExecuteAfter(FrontTankEntity.TOP_UP_EVERY * 2, () -> {
                    helper.assertTrue(Math.abs(tractor.fuel() - capacity * 0.95) < 1.0, "a tractor 95% full isn't topped up yet");
                    tractor.setFuel(capacity * 0.85);
                })
                .thenExecuteAfter(FrontTankEntity.TOP_UP_EVERY * 2, () ->
                        helper.assertTrue(tractor.fuelRoom() < 1.0, "a tractor 85% full should be topped up"))
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void fuelPouredIntoAFullTractorGoesInTheFrontTank(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // With room in the tractor's own tank, the car mod pours it in there, as ever.
        tractor.setFuel(0.0);
        player.setItemInHand(InteractionHand.MAIN_HAND, bucketOf(helper, "fuel_dense"));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(Math.abs(tractor.fuel() - DENSE_BUCKET) < 1.0, "the bucket should go in the tractor's own tank first");
        helper.assertTrue(tank.fuel() == 0.0, "the front tank should be left empty");

        // Once that's full, the next bucket goes in the front tank.
        tractor.setFuel(tractor.tankCapacity());
        player.setItemInHand(InteractionHand.MAIN_HAND, bucketOf(helper, "fuel_dense"));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(Math.abs(tank.fuel() - DENSE_BUCKET) < 1.0, "a full tractor's fuel should go in the front tank");
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the player should get the empty bucket back");
        helper.assertTrue(player.getVehicle() == null, "pouring fuel shouldn't put the player in the seat");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void frontTankKeepsItsFuelWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        tank.setFuel(DENSE_BUCKET * 3);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setShiftKeyDown(true);
        player.interactOn(tank, InteractionHand.MAIN_HAND);
        helper.assertTrue(tank.isRemoved(), "sneak-right-clicking should take the front tank off");
        ItemStack item = takeFromInventory(player, TractorUpgrades.FRONT_TANK.get());
        helper.assertTrue(item != null && item.has(TractorUpgrades.TANK_FUEL.get()), "the front tank item should keep its fuel");

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        FrontTankEntity again = TractorPartEntity.find(tractor, FrontTankEntity.class);
        helper.assertTrue(again != null && Math.abs(again.fuel() - DENSE_BUCKET * 3) < 1.0, "the fuel should come back when it's fitted again");
        helper.succeed();
    }

    // ---- toolbox

    @GameTest(template = FIELD)
    public static void toolboxOpensFromItselfOrBySneakingAtTheTractor(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        helper.assertTrue(toolbox.getZ() < tractor.getZ() - 1.0 && toolbox.getY() > tractor.getY() + 0.9,
                "facing +z, the toolbox should sit up behind the seat, at " + toolbox.position());
        helper.assertTrue(PlowEntity.poseFor(tractor.position(), 0.0F, tractor.carType()).z < toolbox.getBoundingBox().minZ - 0.4,
                "the toolbox should clear the attachments on the tow ball");

        MenuRecorder player = new MenuRecorder(helper);
        player.interactOn(toolbox, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.opened instanceof ChestMenu chest && chest.getContainer() == toolbox.storage(),
                "right-clicking the toolbox should open it");

        player.opened = null;
        player.setShiftKeyDown(true);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.opened instanceof ChestMenu chest && chest.getContainer() == toolbox.storage(),
                "sneak-right-clicking the tractor with an empty hand should open its toolbox");
        helper.assertFalse(toolbox.isRemoved(), "and leave the toolbox on");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void toolboxKeepsWhatItHoldsWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        toolbox.storage().setItem(5, new ItemStack(Items.BONE_MEAL, 20));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setShiftKeyDown(true);
        player.interactOn(toolbox, InteractionHand.MAIN_HAND);
        ItemStack item = takeFromInventory(player, TractorUpgrades.TOOLBOX.get());
        helper.assertTrue(item != null && item.has(DataComponents.CONTAINER), "the toolbox item should keep what it holds");
        helper.assertFalse(ToolboxEntity.mayPlace(item), "a full toolbox doesn't go inside another");

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        ToolboxEntity again = TractorPartEntity.find(tractor, ToolboxEntity.class);
        helper.assertTrue(again != null && again.storage().countItem(Items.BONE_MEAL) == 20, "what it held should come back when it's fitted again");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void fullHarvesterCarriesOnIntoTheToolbox(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int z = 6; z <= 10; z++) {
            helper.setBlock(new BlockPos(4, 1, z), wheat.getStateForAge(wheat.getMaxAge()));
        }
        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        for (int slot = 0; slot < harvester.storage().getContainerSize(); slot++) {
            harvester.storage().setItem(slot, new ItemStack(Items.WHEAT_SEEDS, 64));
        }
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        harvester.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 6; z <= 10; z++) {
                        BlockState state = helper.getBlockState(new BlockPos(4, 1, z));
                        helper.assertTrue(state.is(Blocks.WHEAT) && wheat.getAge(state) == 0, "the wheat should be harvested and replanted");
                    }
                    helper.assertTrue(toolbox.storage().countItem(Items.WHEAT) >= 5, "with the bin full, the wheat should go in the toolbox");
                    helper.assertItemEntityNotPresent(Items.WHEAT);
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void emptySeederSowsSeedsFromTheToolbox(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.storage().setItem(0, new ItemStack(Items.BEETROOT_SEEDS, 3));
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        toolbox.storage().setItem(0, new ItemStack(Items.DIRT, 64)); // not seeds: passed over
        toolbox.storage().setItem(1, new ItemStack(Items.WHEAT_SEEDS, 64));
        seeder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    helper.assertTrue(countBlocks(helper, Blocks.BEETROOTS) == 3, "the seeder's own seeds go first");
                    int wheat = countBlocks(helper, Blocks.WHEAT);
                    helper.assertTrue(wheat >= 24, "then it sows the toolbox's seeds, but only " + wheat + " wheat came up");
                    helper.assertTrue(toolbox.storage().countItem(Items.WHEAT_SEEDS) == 64 - wheat, "one of the toolbox's seeds per crop");
                    helper.assertTrue(toolbox.storage().countItem(Items.DIRT) == 64, "the dirt should be left alone");
                })
                .thenSucceed();
    }

    // ---- wings

    @GameTest(template = FIELD)
    public static void wingedPlowTillsAFiveWideStrip(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        PlowEntity plow = hitch(helper, tractor, ModRegistries.PLOW.get(), PlowEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.WING_KIT.get()));
        player.interactOn(plow, InteractionHand.MAIN_HAND);
        helper.assertTrue(plow.hasWings(), "right-clicking the plow with a Wing Kit should fit the wings");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the Wing Kit should be used up");
        helper.assertFalse(plow.isLowered(), "fitting the wings shouldn't lower the plow");
        plow.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 2; x <= 6; x++) {
                            helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                        }
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(1, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(7, 0, z));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingedSeederSowsFiveRows(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 6.5);
        farmland(helper);
        SeederEntity seeder = hitch(helper, tractor, ModRegistries.SEEDER.get(), SeederEntity.class);
        seeder.setWings(true);
        seeder.storage().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        seeder.setLowered(true);
        drive(helper, tractor);

        helper.startSequence()
                .thenExecuteFor(40, () -> move(tractor, STEP))
                .thenExecute(() -> {
                    for (int z = 4; z <= 12; z++) {
                        for (int x = 2; x <= 6; x++) {
                            helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(x, 1, z));
                        }
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(1, 1, z));
                        helper.assertBlockNotPresent(Blocks.WHEAT, new BlockPos(7, 1, z));
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void wingKitOnTheTractorGoesOnItsAttachment(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TractorUpgrades.WING_KIT.get(), 2));

        // Nothing hitched yet: the kit stays in hand.
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "with nothing hitched, the Wing Kit shouldn't be used");
        helper.assertTrue(player.getVehicle() == null, "the Wing Kit shouldn't put the player in the seat");

        HarvesterEntity harvester = hitch(helper, tractor, ModRegistries.HARVESTER.get(), HarvesterEntity.class);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(harvester.hasWings(), "the Wing Kit should go on the hitched harvester");
        helper.assertTrue(harvester.rows() == 5, "a winged harvester works five rows");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one Wing Kit should be used");

        // A second pair doesn't go on.
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a harvester with wings takes no more");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void wingsStayOnTheAttachmentWhenItComesOff(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        PlowEntity plow = hitch(helper, tractor, ModRegistries.PLOW.get(), PlowEntity.class);
        plow.setWings(true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setShiftKeyDown(true);
        player.interactOn(plow, InteractionHand.MAIN_HAND);
        ItemStack item = takeFromInventory(player, ModRegistries.PLOW.get());
        helper.assertTrue(item != null && item.has(TractorUpgrades.WINGS.get()), "the plow item should keep its wings");

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(AttachmentEntity.of(tractor) instanceof PlowEntity again && again.hasWings(),
                "hitched again, the plow should still have its wings");
        helper.succeed();
    }

    // ---- following the tractor

    @GameTest(template = FIELD)
    public static void upgradesFollowTheTractorRoundCorners(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        tractor.setYRot(90.0F); // facing west (-x)

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(tank.position().distanceTo(tank.placeOn(tractor.position(), 90.0F, tractor.carType())) < 1.0E-6,
                    "the front tank should swing round with the tractor");
            helper.assertTrue(tank.getX() < tractor.getX() - 2.0, "facing west, the front tank should be west of the tractor");
            helper.assertTrue(toolbox.getX() > tractor.getX() + 1.0, "facing west, the toolbox should be east of the tractor");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void upgradesComeOffWhenTheTractorIsGone(GameTestHelper helper) {
        CarEntity tractor = tractor(helper, 10.5);
        FrontTankEntity tank = fit(helper, tractor, TractorUpgrades.FRONT_TANK.get(), FrontTankEntity.class);
        tank.setFuel(DENSE_BUCKET);
        ToolboxEntity toolbox = fit(helper, tractor, TractorUpgrades.TOOLBOX.get(), ToolboxEntity.class);
        toolbox.storage().setItem(0, new ItemStack(Items.CARROT, 9));
        tractor.discard(); // picked up as an item, say

        helper.succeedWhen(() -> {
            helper.assertTrue(tank.isRemoved() && toolbox.isRemoved(), "both upgrades should come off");
            ItemStack droppedTank = dropped(helper, TractorUpgrades.FRONT_TANK.get());
            ItemStack droppedToolbox = dropped(helper, TractorUpgrades.TOOLBOX.get());
            helper.assertTrue(droppedTank != null && droppedTank.has(TractorUpgrades.TANK_FUEL.get()), "the front tank should drop with its fuel");
            helper.assertTrue(droppedToolbox != null && droppedToolbox.has(DataComponents.CONTAINER), "the toolbox should drop with its carrots");
        });
    }

    // ---- helpers

    /** A player who records the menu they're shown, as a real player's screen would open. */
    private static final class MenuRecorder extends Player {
        @Nullable
        AbstractContainerMenu opened;

        MenuRecorder(GameTestHelper helper) {
            super(helper.getLevel(), BlockPos.ZERO, 0.0F, new GameProfile(UUID.randomUUID(), "test-menu-player"));
        }

        @Override
        public OptionalInt openMenu(@Nullable MenuProvider provider) {
            if (provider == null) {
                return OptionalInt.empty();
            }
            opened = provider.createMenu(1, getInventory(), this);
            return OptionalInt.of(1);
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }

    /** Fits the upgrade {@code item} to {@code tractor}, as a creative player would, and finds it. */
    private static <T extends TractorPartEntity> T fit(GameTestHelper helper, CarEntity tractor, Item item, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(TractorUpgrades.fit(tractor, player, new ItemStack(item)), "the " + type.getSimpleName() + " should fit");
        T part = TractorPartEntity.find(tractor, type);
        helper.assertTrue(part != null, "the fitted " + type.getSimpleName() + " should be found");
        return part;
    }

    private static <T extends AttachmentEntity> T hitch(GameTestHelper helper, CarEntity tractor, Item item, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(AttachmentHitching.hitch(tractor, player, new ItemStack(item)), "the attachment should hitch to the tractor");
        AttachmentEntity attachment = AttachmentEntity.of(tractor);
        helper.assertTrue(type.isInstance(attachment), "the hitched " + type.getSimpleName() + " should be found");
        return type.cast(attachment);
    }

    /** A bucket of BuildCraft Reborn's {@code name} fluid. */
    private static ItemStack bucketOf(GameTestHelper helper, String name) {
        Fluid fluid = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("buildcraftreborn", name));
        helper.assertTrue(fluid != Fluids.EMPTY, "BuildCraft Reborn should have " + name);
        ItemStack bucket = FluidUtil.getFilledBucket(new FluidStack(fluid, 1000));
        helper.assertFalse(bucket.isEmpty(), "BuildCraft Reborn's " + name + " should come in buckets");
        return bucket;
    }

    /** Takes the first {@code item} out of {@code player}'s inventory, or null if there's none. */
    @Nullable
    private static ItemStack takeFromInventory(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                return stack;
            }
        }
        return null;
    }

    @Nullable
    private static ItemStack dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, field(helper), entity -> entity.getItem().is(item)).stream()
                .map(ItemEntity::getItem).findFirst().orElse(null);
    }

    /** Turns the whole field into farmland. */
    private static void farmland(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
    }

    private static int countBlocks(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        int count = 0;
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(block)) {
                    count++;
                }
            }
        }
        return count;
    }
}
