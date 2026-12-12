package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlockEntity;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlock;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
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

/**
 * Tests for the Shearing Station, the wool it gathers going into a Weaving Loom or Dye Vat, and sheep regrowing their
 * wool at a Feeding Trough.
 *
 * <p>Like the Feeding Trough's tests, these shear and feed with the test's own bounds and clean up in the same tick, so
 * a station never shears sheep in a neighbouring test.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShearingStationTests {
    private static final BlockPos STATION = new BlockPos(2, 1, 2);
    private static final BlockPos SHEEP = new BlockPos(1, 1, 1);

    private ShearingStationTests() {
    }

    @GameTest(template = "empty")
    public static void stationShearsSheepIntoItsBin(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, true);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        sheep.setColor(DyeColor.WHITE);

        LivingEntity sheared = station.shearOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(sheared == sheep && sheep.isSheared(), "the station should shear the sheep");
        List<ItemStack> wool = station.wool();
        int count = station.woolCount();
        helper.assertTrue(count >= 1 && count <= 3 && wool.stream().allMatch(stack -> stack.is(Items.WHITE_WOOL)),
                "1 to 3 white wool should land in the bin, got " + wool);
        helper.assertTrue(station.getShears().getDamageValue() == 1, "shearing should wear the shears down");
        helper.assertTrue(helper.getBlockState(STATION).getValue(ShearingStationBlock.WOOL) == 1, "the bin should show some wool");
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "a sheared sheep has no wool to give");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void stationNeedsShearsAndLeavesLambsAlone(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, false);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        Sheep lamb = helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 3));
        lamb.setAge(AgeableMob.BABY_START_AGE);

        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "with no shears it shears nothing");
        helper.assertFalse(sheep.isSheared(), "the sheep should keep its wool");

        station.putShears(new ItemStack(Items.SHEARS));
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == sheep, "with shears it shears the grown sheep");
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "a lamb isn't shorn");
        helper.assertFalse(lamb.isSheared(), "the lamb should keep its wool");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void stationShearsByItself(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, true);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        BlockPos pos = helper.absolutePos(STATION);
        // A whole interval on the station's own clock, run here so it can't reach a neighbouring test's sheep later.
        for (int tick = 0; tick < Config.SHEARING_STATION_INTERVAL.get() + 1; tick++) {
            ShearingStationBlockEntity.serverTick(helper.getLevel(), pos, helper.getBlockState(STATION), station);
        }
        helper.assertTrue(sheep.isSheared() && station.woolCount() > 0, "within one interval the station should shear the sheep");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void shearsWearOutAndBreak(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, false);
        ItemStack worn = new ItemStack(Items.SHEARS);
        worn.setDamageValue(worn.getMaxDamage() - 1);
        station.putShears(worn);
        helper.spawn(EntityType.SHEEP, SHEEP);

        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) != null, "the worn shears should shear once more");
        helper.assertFalse(station.hasShears(), "and then break");
        helper.assertFalse(helper.getBlockState(STATION).getValue(ShearingStationBlock.HAS_SHEARS), "the hook should be empty");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void rightClickHangsShearsAndTakesTheWool(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));

        helper.useBlock(STATION, player);
        helper.assertTrue(station.hasShears() && player.getMainHandItem().isEmpty(), "right-clicking with shears should hang them up");
        helper.assertTrue(helper.getBlockState(STATION).getValue(ShearingStationBlock.HAS_SHEARS), "the shears should show on the hook");

        helper.spawn(EntityType.SHEEP, SHEEP);
        station.shearOne(helper.getLevel(), helper.getBounds());
        int wool = station.woolCount();
        helper.useBlock(STATION, player);
        helper.assertTrue(station.woolCount() == 0 && player.getInventory().countItem(Items.WHITE_WOOL) == wool,
                "an empty hand should take the " + wool + " wool");

        // The wool landed in the hand; sneaking with something in hand doesn't use a block, so switch to an empty slot.
        player.getInventory().selected = 8;
        player.setShiftKeyDown(true);
        helper.useBlock(STATION, player);
        helper.assertTrue(!station.hasShears() && player.getInventory().countItem(Items.SHEARS) == 1, "sneaking should take the shears down");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void hoppersPutShearsInAndTakeTheWool(GameTestHelper helper) {
        ShearingStationBlockEntity station = placeStation(helper, STATION, false);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STATION), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the station");

        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHITE_WOOL), false).getCount() == 1, "wool can't be put in");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.SHEARS), false).isEmpty(), "a hopper should hang shears up");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.SHEARS), false).getCount() == 1, "one pair at a time");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper can't take the shears");

        helper.spawn(EntityType.SHEEP, SHEEP);
        station.shearOne(helper.getLevel(), helper.getBounds());
        ItemStack taken = handler.extractItem(1, 64, false);
        helper.assertTrue(taken.is(ItemTags.WOOL) && station.woolCount() == 0, "a hopper should take the wool, got " + taken);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void woolDropsOntoALoomUnderTheStation(GameTestHelper helper) {
        BlockPos loomPos = STATION;
        helper.setBlock(loomPos, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = helper.getBlockEntity(loomPos);
        ShearingStationBlockEntity station = placeStation(helper, loomPos.above(), true);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        sheep.setColor(DyeColor.BLUE);

        station.shearOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(loom.getFiber().is(Items.BLUE_WOOL) && station.woolCount() == 0,
                "the blue wool should drop onto the loom, got " + loom.getFiber() + " and " + station.woolCount() + " in the bin");

        // One wool weaves into two Woolen Cloth, as blue as the sheep.
        int wool = loom.getFiber().getCount();
        for (int pass = 0; pass < 4; pass++) {
            loom.pass();
        }
        ItemStack cloth = loom.getCloth();
        helper.assertTrue(cloth.is(Textiles.WOOLEN_CLOTH.get()) && cloth.getCount() == 2 && Dyeing.colorOf(cloth) == DyeColor.BLUE,
                "four passes should weave a wool into two blue Woolen Cloth, got " + cloth);
        helper.assertTrue(loom.getFiber().getCount() == wool - 1, "one wool should be used");
        helper.assertTrue(cloth.is(Textiles.CLOTH_TAG), "Woolen Cloth is cloth");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void dyeVatRecoloursWool(GameTestHelper helper) {
        helper.setBlock(STATION, Dyeing.DYE_VAT.get());
        DyeVatBlockEntity vat = helper.getBlockEntity(STATION);
        vat.fillWithWater();
        vat.addDye(new ItemStack(Items.RED_DYE), false);

        int perDye = Dyeing.clothPerDye();
        helper.assertTrue(vat.addCloth(new ItemStack(Items.WHITE_WOOL, perDye), false) == perDye, "white wool should go in to soak");
        vat.soak(DyeVatBlockEntity.soakTime());
        ItemStack red = vat.takeResults();
        helper.assertTrue(red.is(Items.RED_WOOL) && red.getCount() == perDye, perDye + " white wool should come out red, got " + red);

        // Clear water washes it white again.
        helper.assertTrue(vat.getColor() == null, "the dye should be used up");
        helper.assertTrue(vat.addCloth(new ItemStack(Items.RED_CARPET, 2), false) == 2, "a red carpet should go in to wash");
        vat.soak(DyeVatBlockEntity.soakTime());
        helper.assertTrue(vat.takeResults().is(Items.WHITE_CARPET), "clear water should wash a carpet white");
        helper.assertTrue(vat.addCloth(new ItemStack(Items.WHITE_WOOL), false) == 0, "clear water has nothing to wash out of white wool");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void woolDropsIntoADyeVatUnderTheStation(GameTestHelper helper) {
        helper.setBlock(STATION, Dyeing.DYE_VAT.get());
        DyeVatBlockEntity vat = helper.getBlockEntity(STATION);
        vat.fillWithWater();
        vat.addDye(new ItemStack(Items.YELLOW_DYE), false);
        ShearingStationBlockEntity station = placeStation(helper, STATION.above(), true);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        sheep.setColor(DyeColor.WHITE);

        station.shearOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(vat.getSoaking().is(Items.WHITE_WOOL) && station.woolCount() == 0,
                "the wool should drop into the vat to soak, got " + vat.getSoaking());
        vat.soak(DyeVatBlockEntity.soakTime());
        helper.assertTrue(vat.takeResults().is(Items.YELLOW_WOOL), "it should come out yellow");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void troughRegrowsShearedSheepsWool(GameTestHelper helper) {
        BlockPos troughPos = new BlockPos(3, 1, 3);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setFeed(10);
        Sheep sheep = helper.spawn(EntityType.SHEEP, SHEEP);
        sheep.setSheared(true);

        Animal fed = trough.feedOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(fed == sheep && !sheep.isSheared(), "the sheared sheep should graze at the trough and grow its wool back");
        helper.assertFalse(sheep.isInLove(), "grazing alone should not breed it");
        helper.assertTrue(trough.feed() == 9, "one feed should be used");
        trough.setFeed(0);
        helper.setBlock(troughPos, Blocks.AIR);
        cleanUp(helper);
    }

    // --- Helpers

    private static ShearingStationBlockEntity placeStation(GameTestHelper helper, BlockPos pos, boolean withShears) {
        helper.setBlock(pos, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(pos);
        if (withShears) {
            station.putShears(new ItemStack(Items.SHEARS));
        }
        return station;
    }

    /** Removes the station (without spilling it), the loom or vat under it, the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        for (BlockPos pos : List.of(STATION.above(), STATION)) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ShearingStationBlockEntity station) {
                station.takeShears();
                station.takeWool();
            }
            helper.setBlock(pos, Blocks.AIR);
        }
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
