package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.ButcheringRecipe;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlockEntity;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Butchery Block: laying meat on it, chopping it with a Cleaver or an axe into cuts, taking it back, hoppers, and the
 * sausages, cooking and smoking of the cuts.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ButcheryTests {
    private static final BlockPos BLOCK = new BlockPos(2, 1, 2);

    private ButcheryTests() {
    }

    @GameTest(template = "empty")
    public static void aCleaverCutsAPorkchopInTwoChops(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PORKCHOP, 3));
        helper.useBlock(BLOCK, player);
        helper.assertTrue(block.meat().is(Items.PORKCHOP) && block.meat().getCount() == 3, "three porkchops should be laid on the block");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the porkchops should leave the hand");

        ItemStack cleaver = new ItemStack(Butchery.CLEAVER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, cleaver);
        helper.useBlock(BLOCK, player);
        helper.assertTrue(block.chops() == 2 && block.meat().getCount() == 3, "one swing of a cleaver is two chops, not yet a cut");
        helper.assertTrue(count(helper, Butchery.RAW_BACON.get()) == 0, "nothing should be cut yet");
        helper.useBlock(BLOCK, player);
        helper.assertTrue(block.meat().getCount() == 2 && block.chops() == 0, "the second swing should cut up one porkchop");
        helper.assertTrue(count(helper, Butchery.RAW_BACON.get()) == 2, "a porkchop should give two Raw Bacon");
        helper.assertTrue(count(helper, Butchery.RAW_RIBS.get()) == 1, "a porkchop should give Raw Ribs");
        helper.assertTrue(cleaver.getDamageValue() == 1, "cutting a piece should wear the cleaver a little");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void anAxeChopsAtHalfTheSpeed(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        block.insert(new ItemStack(Items.BEEF), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        for (int swing = 1; swing < 4; swing++) {
            helper.useBlock(BLOCK, player);
            helper.assertTrue(block.chops() == swing && !block.meat().isEmpty(), "swing " + swing + " of an axe should be one chop");
        }
        helper.useBlock(BLOCK, player);
        helper.assertTrue(block.meat().isEmpty(), "four chops should cut up the beef");
        helper.assertTrue(count(helper, Butchery.RAW_RIBEYE.get()) == 1, "beef should give a Raw Ribeye");
        helper.assertTrue(count(helper, Butchery.RAW_RIBS.get()) == 1, "beef should give Raw Ribs");
        helper.assertTrue(count(helper, groundMeat("groundbeefitem")) == 1, "beef should give Ground Meat");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        block.insert(new ItemStack(Items.BEEF), false);
        helper.assertTrue(ButcheryBlockEntity.chopsWith(player.getMainHandItem()) == 0, "a stick is no butchering tool");
        helper.assertTrue(block.chop(helper.getLevel(), player.getMainHandItem(), player, EquipmentSlot.MAINHAND).isEmpty()
                && block.chops() == 0, "a stick shouldn't chop");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void muttonCutsIntoLambChops(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        block.insert(new ItemStack(Items.MUTTON), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cleaver = new ItemStack(Butchery.CLEAVER.get());
        helper.assertTrue(block.chop(helper.getLevel(), cleaver, player, EquipmentSlot.MAINHAND).isEmpty(), "one swing shouldn't cut mutton");
        List<ItemStack> cuts = block.chop(helper.getLevel(), cleaver, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(cuts.stream().anyMatch(cut -> cut.is(Butchery.RAW_LAMB_CHOP.get()) && cut.getCount() == 2),
                "mutton should cut into two Raw Lamb Chops, got " + cuts);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void porkAndMuttonGiveCasingsAndGroundMeatSometimes(GameTestHelper helper) {
        var level = helper.getLevel();
        Map<Item, String> groundKinds = Map.of(Items.PORKCHOP, "groundporkitem", Items.MUTTON, "groundmuttonitem");
        for (var entry : groundKinds.entrySet()) {
            ButcheringRecipe recipe = level.getRecipeManager()
                    .getRecipeFor(Butchery.BUTCHERING_TYPE.get(), new SingleRecipeInput(new ItemStack(entry.getKey())), level)
                    .orElseThrow(() -> new AssertionError(entry.getKey() + " should have a butchering recipe")).value();
            helper.assertTrue(recipe.cuts().stream().anyMatch(cut -> cut.item().is(Butchery.SAUSAGE_CASING.get()) && cut.chance() < 1.0F),
                    entry.getKey() + " should sometimes give a Sausage Casing");
            Item ground = groundMeat(entry.getValue());
            helper.assertTrue(recipe.cuts().stream().anyMatch(cut -> cut.item().is(ground)), entry.getKey() + " should give " + ground);
        }
        helper.assertTrue(level.getRecipeManager().getRecipeFor(Butchery.BUTCHERING_TYPE.get(),
                new SingleRecipeInput(new ItemStack(Butchery.RAW_BACON.get())), level).isEmpty(), "bacon shouldn't cut up again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBlockHoldsOneKindOfMeat(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        helper.assertTrue(block.insert(new ItemStack(Items.PORKCHOP, 20), false).getCount() == 4, "the block should hold 16 porkchops");
        helper.assertTrue(block.insert(new ItemStack(Items.BEEF), false).getCount() == 1, "beef shouldn't go in with the pork");
        helper.assertFalse(block.canCut(new ItemStack(Items.DIRT)), "dirt isn't meat to cut");
        helper.assertFalse(block.canCut(new ItemStack(Items.CHICKEN)), "chicken has no cuts");

        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BLOCK), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the block");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "hoppers shouldn't take the meat off");
        block.takeAll();
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.MUTTON, 5), false).isEmpty(), "a hopper should lay mutton on it");
        helper.assertTrue(block.meat().is(Items.MUTTON) && block.meat().getCount() == 5, "the mutton should be on the block");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void anEmptyHandTakesTheMeatBack(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        block.insert(new ItemStack(Items.BEEF, 5), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(BLOCK, player);
        helper.assertTrue(block.meat().isEmpty(), "the block should be cleared");
        helper.assertTrue(player.getInventory().countItem(Items.BEEF) == 5, "the beef should come back to the player");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void breakingTheBlockDropsTheMeat(GameTestHelper helper) {
        ButcheryBlockEntity block = place(helper);
        block.insert(new ItemStack(Items.PORKCHOP, 6), false);
        helper.getLevel().destroyBlock(helper.absolutePos(BLOCK), true);
        helper.assertTrue(count(helper, Items.PORKCHOP) == 6, "the porkchops should drop");
        helper.assertItemEntityPresent(Butchery.BUTCHERY_BLOCK_ITEM.get(), BLOCK, 2.0);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void casingsAndGroundMeatMakeSausages(GameTestHelper helper) {
        var level = helper.getLevel();
        List<Item> meats = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? List.of(Butchery.GROUND_MEAT.get(), groundMeat("groundporkitem"))
                : List.of(Butchery.GROUND_MEAT.get());
        for (Item meat : meats) {
            CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(Butchery.SAUSAGE_CASING.get()), new ItemStack(meat),
                    new ItemStack(meat)));
            ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(made.is(Butchery.RAW_SAUSAGE.get()) && made.getCount() == 2,
                    "a casing and two " + meat + " should make two Raw Sausages, got " + made);
        }
        Item cookedSausage = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "sausageitem")
                : Butchery.COOKED_SAUSAGE.get();
        Map<Item, Item> cooks = Map.of(Butchery.RAW_BACON.get(), Butchery.COOKED_BACON.get(), Butchery.RAW_RIBS.get(),
                Butchery.ROAST_RIBS.get(), Butchery.RAW_RIBEYE.get(), Butchery.RIBEYE_STEAK.get(), Butchery.RAW_LAMB_CHOP.get(),
                Butchery.COOKED_LAMB_CHOP.get(), Butchery.RAW_SAUSAGE.get(), cookedSausage);
        for (var entry : cooks.entrySet()) {
            SingleRecipeInput input = new SingleRecipeInput(new ItemStack(entry.getKey()));
            ItemStack cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(cooked.is(entry.getValue()), entry.getKey() + " should cook into " + entry.getValue() + ", got " + cooked);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void baconRibsAndSausagesSmoke(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.CAMPFIRE);
        helper.setBlock(new BlockPos(2, 2, 2), Smokehouse.SMOKEHOUSE.get());
        SmokehouseBlockEntity smokehouse = helper.getBlockEntity(new BlockPos(2, 2, 2));
        Map<Item, List<Item>> smokes = Map.of(
                Butchery.RAW_BACON.get(), List.of(Butchery.SMOKED_BACON.get(), Butchery.COOKED_BACON.get()),
                Butchery.RAW_RIBS.get(), List.of(Butchery.SMOKED_RIBS.get(), Butchery.ROAST_RIBS.get()),
                Butchery.RAW_SAUSAGE.get(), List.of(Butchery.SMOKED_SAUSAGE.get(), Butchery.COOKED_SAUSAGE.get()));
        for (var entry : smokes.entrySet()) {
            ItemStack smoked = smokehouse.recipeFor(new ItemStack(entry.getKey()))
                    .map(recipe -> recipe.value().getResultItem(helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
            Item expected = entry.getValue().get(0);
            helper.assertTrue(smoked.is(expected), entry.getKey() + " should smoke into " + expected + ", got " + smoked);
            float smokedSaturation = expected.components().get(DataComponents.FOOD).saturation();
            float cookedSaturation = entry.getValue().get(1).components().get(DataComponents.FOOD).saturation();
            helper.assertTrue(smokedSaturation > cookedSaturation, expected + " should keep you full longer than the cooked kind");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cutsCountAsHarvestCraftMeats(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Butchery.RAW_BACON.get()).is(common("rawpork")), "Raw Bacon should be raw pork");
        helper.assertTrue(new ItemStack(Butchery.RAW_RIBEYE.get()).is(common("rawbeef")), "a Raw Ribeye should be raw beef");
        helper.assertTrue(new ItemStack(Butchery.RAW_LAMB_CHOP.get()).is(common("rawmutton")), "a Raw Lamb Chop should be raw mutton");
        helper.assertTrue(new ItemStack(Butchery.GROUND_MEAT.get()).is(common("groundmeats")), "Ground Meat should be ground meat");
        helper.assertTrue(new ItemStack(Butchery.SMOKED_SAUSAGE.get()).is(common("sausage")), "Smoked Sausage should be a sausage");
        helper.assertTrue(new ItemStack(Butchery.CLEAVER.get()).is(Butchery.BUTCHERING_TOOLS), "the Cleaver should be a butchering tool");
        helper.assertTrue(new ItemStack(Items.DIAMOND_AXE).is(Butchery.BUTCHERING_TOOLS), "axes should be butchering tools");
        helper.succeed();
    }

    // --- Helpers

    private static ButcheryBlockEntity place(GameTestHelper helper) {
        helper.setBlock(BLOCK, Butchery.BUTCHERY_BLOCK.get());
        return helper.getBlockEntity(BLOCK);
    }

    /** HarvestCraft's ground meat of a kind when Food Core is there, otherwise this mod's Ground Meat. */
    private static Item groundMeat(String harvestCraftName) {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, harvestCraftName)
                : Butchery.GROUND_MEAT.get();
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** How many of {@code item} lie about in the test as dropped items. */
    private static int count(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), entity -> entity.getItem().is(item))
                .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1.0);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
