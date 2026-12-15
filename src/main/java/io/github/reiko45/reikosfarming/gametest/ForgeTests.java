package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.smithy.ForgeBlock;
import io.github.reiko45.reikosfarming.smithy.ForgeBlockEntity;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Tests for the Blacksmith's Forge: its fire only burns while there's work, it forges steel and horseshoes (faster at a white
 * heat from charcoal), mends tools with their own ingots, and takes metal from above, fuel from the sides and gives its work
 * out below. The forges are ticked by hand, so the tests don't wait on the clock.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForgeTests {
    private static final BlockPos FORGE = new BlockPos(1, 1, 1);
    private static final BlockPos OTHER_FORGE = new BlockPos(3, 1, 1);

    private ForgeTests() {
    }

    @GameTest(template = "empty")
    public static void forgeStaysColdWithNothingToWork(GameTestHelper helper) {
        ForgeBlockEntity forge = forge(helper, FORGE);
        forge.getItems().setStackInSlot(ForgeBlockEntity.FUEL, new ItemStack(Items.COAL, 4));
        tick(forge, 40);
        helper.assertFalse(forge.isLit(), "with nothing to work the forge shouldn't light");
        helper.assertTrue(forge.getHeat() == 0, "and should stay cold");
        helper.assertTrue(forge.getItems().getStackInSlot(ForgeBlockEntity.FUEL).getCount() == 4, "and burn no coal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forgeMakesSteelFromIronAndCoal(GameTestHelper helper) {
        // The iron and coal can go in either way round.
        ForgeBlockEntity forge = forge(helper, FORGE);
        ForgeBlockEntity swapped = forge(helper, OTHER_FORGE);
        for (ForgeBlockEntity each : new ForgeBlockEntity[] {forge, swapped}) {
            ItemStackHandler items = each.getItems();
            items.setStackInSlot(each == forge ? ForgeBlockEntity.INPUT : ForgeBlockEntity.EXTRA, new ItemStack(Items.IRON_INGOT));
            items.setStackInSlot(each == forge ? ForgeBlockEntity.EXTRA : ForgeBlockEntity.INPUT, new ItemStack(Items.COAL));
            items.setStackInSlot(ForgeBlockEntity.FUEL, new ItemStack(Items.COAL, 2));
        }
        for (int i = 0; i < 400 && forge.getItems().getStackInSlot(ForgeBlockEntity.OUTPUT).isEmpty(); i++) {
            forge.tick();
            swapped.tick();
        }
        for (ForgeBlockEntity each : new ForgeBlockEntity[] {forge, swapped}) {
            ItemStackHandler items = each.getItems();
            ItemStack out = items.getStackInSlot(ForgeBlockEntity.OUTPUT);
            helper.assertTrue(out.is(Smithy.STEEL_INGOT.get()) && out.getCount() == 1, "an iron ingot and coal should make a Steel Ingot, not " + out);
            helper.assertTrue(items.getStackInSlot(ForgeBlockEntity.INPUT).isEmpty() && items.getStackInSlot(ForgeBlockEntity.EXTRA).isEmpty(),
                    "the iron and coal should be used up");
            helper.assertTrue(items.getStackInSlot(ForgeBlockEntity.FUEL).getCount() == 1, "the fire should burn one coal");
            helper.assertTrue(each.isLit() && each.getBlockState().getValue(ForgeBlock.LIT), "the forge should be lit while it works");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void charcoalForgesFasterThanCoal(GameTestHelper helper) {
        ForgeBlockEntity coal = forge(helper, FORGE);
        ForgeBlockEntity charcoal = forge(helper, OTHER_FORGE);
        for (ForgeBlockEntity each : new ForgeBlockEntity[] {coal, charcoal}) {
            each.getItems().setStackInSlot(ForgeBlockEntity.INPUT, new ItemStack(Items.IRON_INGOT, 2));
            each.getItems().setStackInSlot(ForgeBlockEntity.FUEL, new ItemStack(each == coal ? Items.COAL : Items.CHARCOAL, 2));
        }
        tick(coal, 200);
        tick(charcoal, 200);
        helper.assertTrue(coal.getHeat() == ForgeBlockEntity.COAL_HEAT, "coal should hold the forge at forging heat, not " + coal.getHeat());
        helper.assertTrue(charcoal.getHeat() == ForgeBlockEntity.MAX_HEAT, "charcoal should bring it to a white heat, not " + charcoal.getHeat());
        helper.assertTrue(charcoal.getItems().getStackInSlot(ForgeBlockEntity.OUTPUT).is(Smithy.IRON_HORSESHOES.get()),
                "the white-hot forge should have the horseshoes done");
        helper.assertTrue(coal.getItems().getStackInSlot(ForgeBlockEntity.OUTPUT).isEmpty() && coal.getProgress() > 0,
                "the coal forge should still be at work on them");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forgeMendsToolsWithTheirOwnIngots(GameTestHelper helper) {
        ForgeBlockEntity forge = forge(helper, FORGE);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamageValue(200); // of 250: four ingots' worth, at a quarter each
        forge.getItems().setStackInSlot(ForgeBlockEntity.INPUT, pickaxe);
        forge.getItems().setStackInSlot(ForgeBlockEntity.EXTRA, new ItemStack(Items.IRON_INGOT, 5));
        forge.getItems().setStackInSlot(ForgeBlockEntity.FUEL, new ItemStack(Items.COAL, 2));
        forge.setHeat(ForgeBlockEntity.COAL_HEAT);
        tick(forge, 4 * ForgeBlockEntity.REPAIR_TIME + 20);
        ItemStack mended = forge.getItems().getStackInSlot(ForgeBlockEntity.OUTPUT);
        helper.assertTrue(mended.is(Items.IRON_PICKAXE) && !mended.isDamaged(), "the pickaxe should come out whole, not " + mended);
        helper.assertTrue(mended.getOrDefault(DataComponents.REPAIR_COST, 0) == 0, "mending at a forge shouldn't raise its anvil cost");
        helper.assertTrue(forge.getItems().getStackInSlot(ForgeBlockEntity.EXTRA).getCount() == 1, "it should take four ingots");
        helper.assertTrue(forge.getItems().getStackInSlot(ForgeBlockEntity.INPUT).isEmpty(), "and leave the slot empty");

        ItemStack shears = new ItemStack(Items.SHEARS);
        shears.setDamageValue(100);
        ItemStack saw = new ItemStack(IceHouse.ICE_SAW.get());
        saw.setDamageValue(100);
        ItemStack diamondPick = new ItemStack(Items.DIAMOND_PICKAXE);
        diamondPick.setDamageValue(100);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        helper.assertTrue(ForgeBlockEntity.canRepair(shears, iron) && ForgeBlockEntity.canRepair(saw, iron), "shears and the Ice Saw mend with iron");
        helper.assertTrue(ForgeBlockEntity.canRepair(diamondPick, new ItemStack(Items.DIAMOND)), "a diamond pickaxe mends with a diamond");
        helper.assertFalse(ForgeBlockEntity.canRepair(diamondPick, iron), "but not with iron");
        helper.assertFalse(ForgeBlockEntity.canRepair(new ItemStack(Items.IRON_PICKAXE), iron), "a whole tool has nothing to mend");
        helper.assertFalse(ForgeBlockEntity.canRepair(shears, new ItemStack(Items.STICK)), "sticks mend nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedMetalFromAboveAndFuelFromTheSides(GameTestHelper helper) {
        ForgeBlockEntity forge = forge(helper, FORGE);
        IItemHandler above = forge.getItemHandler(Direction.UP);
        IItemHandler side = forge.getItemHandler(Direction.NORTH);
        IItemHandler below = forge.getItemHandler(Direction.DOWN);
        helper.assertTrue(above.insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty(), "iron should go in from above");
        helper.assertTrue(above.insertItem(1, new ItemStack(Items.STICK), false).getCount() == 1, "sticks aren't anything to forge");
        helper.assertTrue(side.insertItem(0, new ItemStack(Items.IRON_INGOT), false).getCount() == 1, "the side is for fuel");
        helper.assertTrue(side.insertItem(0, new ItemStack(Items.CHARCOAL, 3), false).isEmpty(), "charcoal should go in from the side");
        helper.assertTrue(below.extractItem(0, 1, false).isEmpty(), "nothing's forged yet");
        forge.getItems().setStackInSlot(ForgeBlockEntity.OUTPUT, new ItemStack(Smithy.STEEL_INGOT.get(), 2));
        helper.assertTrue(below.extractItem(0, 2, false).getCount() == 2, "what's forged should come out below");
        helper.assertTrue(side.extractItem(0, 1, false).isEmpty() && above.extractItem(0, 1, false).isEmpty(),
                "fuel and metal don't come out by hopper");
        helper.succeed();
    }

    // ---- helpers

    private static ForgeBlockEntity forge(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Smithy.FORGE.get());
        ForgeBlockEntity forge = helper.getBlockEntity(pos);
        helper.assertTrue(forge != null, "the forge should have its block entity");
        return forge;
    }

    private static void tick(ForgeBlockEntity forge, int ticks) {
        for (int i = 0; i < ticks; i++) {
            forge.tick();
        }
    }
}
