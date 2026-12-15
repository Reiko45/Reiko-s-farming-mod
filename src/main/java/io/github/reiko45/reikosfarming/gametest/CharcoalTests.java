package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlockEntity;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlockEntity;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.woodlot.BrazierBlock;
import io.github.reiko45.reikosfarming.woodlot.BrazierBlockEntity;
import io.github.reiko45.reikosfarming.woodlot.CharcoalKilnBlock;
import io.github.reiko45.reikosfarming.woodlot.CharcoalKilnBlockEntity;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for the Charcoal Kiln, the Charcoal Brazier and what burns hotter on charcoal, and Wood Ash. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CharcoalTests {
    private static final BlockPos KILN = new BlockPos(2, 1, 2);
    private static final BlockPos BRAZIER = new BlockPos(2, 1, 2);
    /** A Smokehouse or Sap Boiler stands on the brazier. */
    private static final BlockPos ABOVE = BRAZIER.above();

    private CharcoalTests() {
    }

    // --- The kiln

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aKilnFullOfLogsCharsIntoCharcoalAndAsh(GameTestHelper helper) {
        CharcoalKilnBlockEntity kiln = kiln(helper);
        helper.assertTrue(kiln.readiness() == CharcoalKilnBlockEntity.Ready.EMPTY, "an empty kiln won't light");
        int capacity = CharcoalKilnBlockEntity.capacity();
        helper.assertTrue(capacity == 32, "it holds 32 pieces by default");
        helper.assertTrue(kiln.addWood(new ItemStack(Items.OAK_LOG, 20)) == 20, "logs go in");
        helper.assertTrue(kiln.addWood(new ItemStack(Items.BIRCH_LOG, 20)) == capacity - 20, "only up to its capacity");
        helper.assertTrue(kiln.addWood(new ItemStack(Items.SPRUCE_LOG)) == 0, "a full kiln takes no more");
        helper.assertTrue(kiln.addWood(new ItemStack(Items.COBBLESTONE)) == 0, "stone isn't wood");
        helper.assertTrue(kiln.readiness() == CharcoalKilnBlockEntity.Ready.READY, "a loaded kiln is ready to light");

        // Flint and steel lights it, and then the lid is shut.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        helper.useBlock(KILN, player);
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, true);
        helper.assertTrue(flint.getDamageValue() == 1, "lighting it wears the flint and steel");
        helper.assertTrue(helper.getBlockState(KILN.north()).isAir(), "no fire is set beside it");
        helper.assertTrue(kiln.readiness() == CharcoalKilnBlockEntity.Ready.BURNING, "it's burning");
        helper.assertTrue(kiln.takeWood().isEmpty() && kiln.woodCount() == capacity, "a burning kiln keeps its wood");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_LOG));
        helper.useBlock(KILN, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "no wood goes into a burning kiln");

        // It smoulders for its burn time without any fuel, then chars through and goes out.
        for (int i = 0; i < CharcoalKilnBlockEntity.burnTime() - 1; i++) {
            kiln.tick();
        }
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, true);
        helper.assertTrue(kiln.getCharcoal().isEmpty(), "no charcoal a tick early");
        kiln.tick();
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, false);
        helper.assertTrue(kiln.woodCount() == 0, "all the logs are charred");
        helper.assertTrue(kiln.getCharcoal().is(Items.CHARCOAL) && kiln.getCharcoal().getCount() == capacity, "a charcoal a log, got " + kiln.getCharcoal());
        helper.assertTrue(kiln.getAsh().is(Woodlot.WOOD_ASH.get()) && kiln.getAsh().getCount() == capacity / CharcoalKilnBlockEntity.woodPerAsh(),
                "an ash for every eight, got " + kiln.getAsh());

        // An empty hand takes the charcoal and ash out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(KILN, player);
        helper.assertTrue(player.getInventory().countItem(Items.CHARCOAL) == capacity && player.getInventory().countItem(Woodlot.WOOD_ASH.get()) == 4,
                "the charcoal and ash should be taken");
        helper.assertTrue(kiln.getCharcoal().isEmpty() && kiln.getAsh().isEmpty(), "the kiln is empty again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void firewoodCharsTwoToACharcoal(GameTestHelper helper) {
        CharcoalKilnBlockEntity kiln = kiln(helper);
        helper.assertTrue(kiln.addWood(new ItemStack(Woodlot.FIREWOOD.get(), 1)) == 1, "firewood goes in");
        helper.assertTrue(kiln.readiness() == CharcoalKilnBlockEntity.Ready.TOO_LITTLE, "one piece of firewood is too little to char");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(KILN, player);
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, false);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 0, "it isn't lit, so the flint and steel isn't worn");
        helper.assertTrue(helper.getBlockState(KILN.north()).isAir(), "and no fire is set beside it");

        helper.assertTrue(kiln.addWood(new ItemStack(Woodlot.FIREWOOD.get(), 6)) == 6, "more firewood");
        helper.assertTrue(kiln.addWood(new ItemStack(Items.BAMBOO_BLOCK, 2)) == 2, "and bamboo blocks");
        List<ItemStack> load = kiln.charredLoad();
        helper.assertTrue(count(load, Items.CHARCOAL) == 3 + 2, "seven firewood char into three and two bamboo blocks into two, got " + load);
        helper.assertTrue(count(load, Woodlot.WOOD_ASH.get()) == 1, "8 pieces charred make an ash, got " + load);
        kiln.charThrough();
        helper.assertTrue(kiln.getCharcoal().getCount() == 5, "five charcoal");
        helper.assertTrue(kiln.woodCount() == 1, "the odd piece of firewood is left for next time");
        helper.assertTrue(kiln.takeWood().getFirst().is(Woodlot.FIREWOOD.get()), "and can be taken back out when it's cold");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aKilnWontLightWithNoRoomForItsCharcoal(GameTestHelper helper) {
        CharcoalKilnBlockEntity kiln = kiln(helper);
        for (int load = 0; load < 2; load++) {
            kiln.addWood(new ItemStack(Items.OAK_LOG, 32));
            kiln.charThrough();
        }
        helper.assertTrue(kiln.getCharcoal().getCount() == 64, "two loads fill the charcoal stack");
        kiln.addWood(new ItemStack(Items.OAK_LOG, 32));
        helper.assertTrue(kiln.readiness() == CharcoalKilnBlockEntity.Ready.FULL, "with no room for the charcoal it won't light");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(KILN, player);
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, false);
        // Lit anyway (by a dispenser, say), with nothing that would char it goes out by itself.
        kiln.takeWood();
        helper.setBlock(KILN, helper.getBlockState(KILN).setValue(CharcoalKilnBlock.LIT, true));
        kiln.tick();
        helper.assertBlockProperty(KILN, CharcoalKilnBlock.LIT, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersLoadTheKilnAndTakeTheCharcoal(GameTestHelper helper) {
        CharcoalKilnBlockEntity kiln = kiln(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(KILN), Direction.UP);
        helper.assertTrue(handler != null, "the kiln should take hoppers");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.CHARCOAL), false).getCount() == 1, "charcoal isn't put in to char");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.OAK_LOG, 40), false).getCount() == 8, "logs go in, up to its capacity");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "the wood isn't taken out by hoppers");
        kiln.charThrough();
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.OAK_LOG), true).isEmpty(), "a cold kiln takes wood again");
        helper.setBlock(KILN, helper.getBlockState(KILN).setValue(CharcoalKilnBlock.LIT, true));
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.OAK_LOG), true).getCount() == 1, "a burning one doesn't");
        ItemStack charcoal = handler.extractItem(CharcoalKilnBlockEntity.CHARCOAL, 64, false);
        helper.assertTrue(charcoal.is(Items.CHARCOAL) && charcoal.getCount() == 32, "hoppers take the charcoal, got " + charcoal);
        helper.assertTrue(handler.extractItem(CharcoalKilnBlockEntity.ASH, 64, false).is(Woodlot.WOOD_ASH.get()), "and the ash");
        helper.succeed();
    }

    // --- The brazier

    @GameTest(template = "empty")
    public static void aBrazierBurnsItsCharcoalDownAndGoesOut(GameTestHelper helper) {
        BrazierBlockEntity brazier = brazier(helper);
        helper.assertTrue(brazier.addFuel(new ItemStack(Items.COAL, 4)) == 0, "a brazier burns charcoal, not coal");
        helper.assertTrue(brazier.addFuel(new ItemStack(Items.CHARCOAL, 20)) == BrazierBlockEntity.capacity(), "it holds a stack of 16");
        helper.assertBlockProperty(BRAZIER, BrazierBlock.FILLED, true);
        brazier.takeFuel();
        helper.assertBlockProperty(BRAZIER, BrazierBlock.FILLED, false);

        // Flint and steel won't light it empty.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(BRAZIER, player);
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, false);
        helper.assertTrue(helper.getBlockState(BRAZIER.north()).isAir(), "no fire is set beside it");

        // Charcoal goes in by hand, and then it lights.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHARCOAL, 2));
        helper.useBlock(BRAZIER, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && brazier.getFuel().getCount() == 2, "two charcoal go in");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(BRAZIER, player);
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, true);
        int each = BrazierBlockEntity.burnTimeOf(new ItemStack(Items.CHARCOAL));
        helper.assertTrue(each == Config.BRAZIER_BURN_TIME.get(), "a charcoal burns for brazierBurnTime");
        helper.assertTrue(brazier.timeLeft() == 2 * each, "two charcoal's worth");

        brazier.tick();
        helper.assertTrue(brazier.getFuel().getCount() == 1 && brazier.getBurnLeft() == each, "the first piece starts burning");
        for (int i = 0; i < 2 * each - 1; i++) {
            brazier.tick();
        }
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, true);
        helper.assertTrue(brazier.getFuel().isEmpty() && brazier.getBurnLeft() == 1, "the last piece has a tick left");
        brazier.tick();
        brazier.tick();
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, false);
        helper.assertBlockProperty(BRAZIER, BrazierBlock.FILLED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aShovelPutsTheBrazierOut(GameTestHelper helper) {
        BrazierBlockEntity brazier = brazier(helper);
        brazier.addFuel(new ItemStack(Items.CHARCOAL, 4));
        BlockPos pos = helper.absolutePos(BRAZIER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        flint.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, true);
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, shovel);
        helper.useBlock(BRAZIER, player);
        helper.assertBlockProperty(BRAZIER, BrazierBlock.LIT, false);
        helper.assertTrue(brazier.getFuel().getCount() == 4, "putting it out keeps the charcoal for later");
        // Sneaking with an empty hand takes the charcoal back.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(BRAZIER, player);
        helper.assertTrue(player.getInventory().countItem(Items.CHARCOAL) == 4 && !brazier.hasFuel(), "the charcoal should come back out");
        helper.succeed();
    }

    // --- Hotter fires

    @GameTest(template = "empty")
    public static void aBrazierSmokesMeatFasterThanACampfire(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = smokehouseOn(helper, true);
        helper.assertTrue(SmokehouseBlockEntity.hasSmoke(helper.getLevel(), helper.absolutePos(ABOVE)), "a lit brazier smokes the smokehouse");
        smokehouse.hang(new ItemStack(Items.PORKCHOP));
        int time = smokehouse.recipeFor(new ItemStack(Items.PORKCHOP)).orElseThrow().value().getCookingTime();
        double bonus = HotFires.brazierBonus();
        helper.assertTrue(bonus == 0.5, "half as fast again by default");
        // A campfire would take time / STEP steps; the brazier takes two thirds of that.
        int steps = (int) Math.ceil(time / (SmokehouseBlockEntity.STEP * (1 + bonus)));
        for (int i = 0; i < steps - 1; i++) {
            smokehouse.smoke(SmokehouseBlockEntity.STEP);
        }
        helper.assertTrue(smokehouse.isSmoking(0), "not done a step early");
        smokehouse.smoke(SmokehouseBlockEntity.STEP);
        helper.assertTrue(smokehouse.isSmoked(0), "the ham should be done in " + steps * SmokehouseBlockEntity.STEP + " ticks over charcoal, not " + time);

        // An unlit brazier gives no smoke.
        helper.setBlock(BRAZIER, helper.getBlockState(BRAZIER).setValue(BrazierBlock.LIT, false));
        helper.assertFalse(SmokehouseBlockEntity.hasSmoke(helper.getLevel(), helper.absolutePos(ABOVE)), "a cold brazier gives no smoke");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrazierBoilsSapFasterThanACampfire(GameTestHelper helper) {
        brazier(helper).addFuel(new ItemStack(Items.CHARCOAL, 4));
        helper.setBlock(BRAZIER, helper.getBlockState(BRAZIER).setValue(BrazierBlock.LIT, true));
        helper.setBlock(ABOVE, MapleTapping.SAP_BOILER.get());
        SapBoilerBlockEntity boiler = helper.getBlockEntity(ABOVE);
        helper.assertTrue(SapBoilerBlockEntity.isHeated(helper.getLevel(), helper.absolutePos(ABOVE)), "a lit brazier heats the boiler");
        helper.assertTrue(boiler.addSap(), "sap goes in");
        int time = Config.SAP_BOIL_TIME.get();
        // An even number of ticks, so the half-again comes out whole.
        int ticks = ((int) Math.ceil(time / 1.5) + 1) & ~1;
        helper.assertTrue(ticks < time, "the brazier should save time");
        helper.assertTrue(boiler.boil(ticks) == SapBoilerBlockEntity.Boil.SYRUP, "the sap should boil down in " + ticks + " ticks, not " + time);

        // It heats a Brew Kettle, a Copper Still and a Drying Rack too, but only while it's lit.
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(ABOVE);
        helper.assertTrue(BrewKettleBlockEntity.isHeated(level, above) && CopperStillBlockEntity.isHeated(level, above)
                && DryingRackBlockEntity.hasHeatBelow(level, above), "a lit brazier heats kettles, stills and drying racks");
        helper.assertTrue(HotFires.brazierBelow(level, above, 1), "and works them faster");
        helper.setBlock(BRAZIER, helper.getBlockState(BRAZIER).setValue(BrazierBlock.LIT, false));
        helper.assertFalse(SapBoilerBlockEntity.isHeated(level, above) || BrewKettleBlockEntity.isHeated(level, above)
                || CopperStillBlockEntity.isHeated(level, above) || DryingRackBlockEntity.hasHeatBelow(level, above), "a cold brazier heats nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void charcoalBakesFasterThanCoalInTheOven(GameTestHelper helper) {
        helper.assertTrue(HotFires.isHotFuel(new ItemStack(Items.CHARCOAL)) && !HotFires.isHotFuel(new ItemStack(Items.COAL)), "charcoal burns hot");
        int charcoal = ticksToBake(helper, new ItemStack(Items.CHARCOAL));
        int coal = ticksToBake(helper, new ItemStack(Items.COAL));
        double bonus = HotFires.stoveBonus();
        helper.assertTrue(bonus == 0.25, "a quarter faster by default");
        int expected = (int) Math.ceil(coal / (1 + bonus));
        helper.assertTrue(Math.abs(charcoal - expected) <= 2, "bread should bake in about " + expected + " ticks on charcoal, took " + charcoal + " (coal " + coal + ")");
        helper.succeed();
    }

    /** How many ticks a batch of bread takes in a Bakery Oven burning {@code fuel}. */
    private static int ticksToBake(GameTestHelper helper, ItemStack fuel) {
        helper.setBlock(KILN, Blocks.AIR);
        helper.setBlock(KILN, Bakery.BAKERY_OVEN.get());
        BakeryOvenBlockEntity oven = helper.getBlockEntity(KILN);
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(BakeryOvenTests.dough(), 4), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, fuel.copyWithCount(4), false);
        for (int tick = 1; tick <= 10000; tick++) {
            oven.tick();
            for (int slot = BakeryOvenBlockEntity.FIRST_OUTPUT; slot < BakeryOvenBlockEntity.SLOTS; slot++) {
                if (items.getStackInSlot(slot).is(Items.BREAD)) {
                    return tick;
                }
            }
        }
        throw new AssertionError("the bread never baked on " + fuel);
    }

    // --- Wood ash

    @GameTest(template = "empty")
    public static void woodAshDustsBugsOffCropsButNotBlight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), wheat.getStateForAge(3));
            }
        }
        BlockPos middle = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos corner = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos blighted = helper.absolutePos(new BlockPos(3, 1, 3));
        try {
            helper.assertTrue(CropDiseases.infect(level, middle, Affliction.PESTS), "bugs get on the wheat");
            helper.assertTrue(CropDiseases.infect(level, blighted, Affliction.BLIGHT), "blight gets on the corner");

            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack ash = new ItemStack(Woodlot.WOOD_ASH.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, ash);
            // Clicking the farmland under the crop dusts it too.
            BlockPos farmland = middle.below();
            ash.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
            helper.assertTrue(ash.getCount() == 1, "a dusting uses an ash");
            helper.assertTrue(CropDiseases.getAffliction(level, middle) == null, "the bugs are dusted off");
            helper.assertTrue(CropDiseases.isProtected(level, middle) && CropDiseases.isProtected(level, corner), "the crops round it are kept clear");
            helper.assertTrue(CropDiseases.getAffliction(level, blighted) == Affliction.BLIGHT, "ash doesn't cure blight");
            helper.assertFalse(CropDiseases.infect(level, corner, Affliction.PESTS), "dusted crops don't catch bugs");

            // Dusting a blighted crop with nothing healthy round it does nothing and keeps the ash.
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    if (x + z < 6) {
                        helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                    }
                }
            }
            ash.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(blighted), Direction.UP, blighted, false)));
            helper.assertTrue(ash.getCount() == 1, "no ash is used on blight");
            helper.assertTrue(CropDiseases.getAffliction(level, blighted) == Affliction.BLIGHT, "the blight stays");
        } finally {
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    CropDiseases.forget(level, helper.absolutePos(new BlockPos(x, 1, z)));
                    SoilAcidity.forget(level, helper.absolutePos(new BlockPos(x, 0, z)));
                }
            }
        }
        helper.succeed();
    }

    // --- Helpers

    private static CharcoalKilnBlockEntity kiln(GameTestHelper helper) {
        helper.setBlock(KILN, Woodlot.CHARCOAL_KILN.get());
        return helper.getBlockEntity(KILN);
    }

    private static BrazierBlockEntity brazier(GameTestHelper helper) {
        helper.setBlock(BRAZIER, Woodlot.CHARCOAL_BRAZIER.get());
        return helper.getBlockEntity(BRAZIER);
    }

    private static SmokehouseBlockEntity smokehouseOn(GameTestHelper helper, boolean lit) {
        brazier(helper).addFuel(new ItemStack(Items.CHARCOAL, 4));
        helper.setBlock(BRAZIER, helper.getBlockState(BRAZIER).setValue(BrazierBlock.LIT, lit));
        helper.setBlock(ABOVE, Smokehouse.SMOKEHOUSE.get());
        return helper.getBlockEntity(ABOVE);
    }

    private static int count(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }
}
