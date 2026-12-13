package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cane.CanePressBlock;
import io.github.reiko45.reikosfarming.cane.CanePressBlockEntity;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Cane Press: by hand, by windmill, by hopper, and the molasses HarvestCraft's baking takes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CanePressTests {
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);

    private CanePressTests() {
    }

    @GameTest(template = "empty")
    public static void pressSqueezesCaneIntoSugarAndMolassesByHand(GameTestHelper helper) {
        helper.setBlock(PRESS, CanePressing.CANE_PRESS.get());
        CanePressBlockEntity press = helper.getBlockEntity(PRESS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR_CANE, 4));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getCane().getCount() == 4 && player.getMainHandItem().isEmpty(), "the cane should go in");
        helper.assertBlockProperty(PRESS, CanePressBlock.CANE, true);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = Math.max(1, Config.CANE_PRESS_HAND_TURNS.get());
        for (int i = 1; i < turns; i++) {
            helper.useBlock(PRESS, player);
            helper.assertTrue(press.getSugar().isEmpty(), "turn " + i + " of " + turns + " shouldn't press it yet");
        }
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getSugar().is(Items.SUGAR) && press.getSugar().getCount() == 3,
                "the last turn should press three sugar out of two canes, has " + press.getSugar());
        helper.assertTrue(press.getMolasses().is(CanePressing.MOLASSES.get()) && press.getMolasses().getCount() == 1,
                "and a molasses, has " + press.getMolasses());
        helper.assertTrue(press.getCane().getCount() == 2, "two canes should be used");
        helper.assertBlockProperty(PRESS, CanePressBlock.PRESSING, false);

        // Empty-handed clicks take the sugar, then the molasses.
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getSugar().isEmpty() && player.getInventory().countItem(Items.SUGAR) == 3, "the sugar should be taken");
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getMolasses().isEmpty() && player.getInventory().countItem(CanePressing.MOLASSES.get()) == 1,
                "then the molasses");
        // Sneaking with an empty hand takes the cane left in it back.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getCane().isEmpty() && player.getInventory().countItem(Items.SUGAR_CANE) == 2,
                "sneaking should take the cane back");
        helper.assertBlockProperty(PRESS, CanePressBlock.CANE, false);

        // Things that don't press stay out.
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BAMBOO));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getCane().isEmpty() && player.getMainHandItem().getCount() == 1, "bamboo shouldn't go in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oneCaneIsNotEnoughAndAFullTrayStopsIt(GameTestHelper helper) {
        helper.setBlock(PRESS, CanePressing.CANE_PRESS.get());
        CanePressBlockEntity press = helper.getBlockEntity(PRESS);
        helper.assertTrue(press.press(CanePressBlockEntity.pressTime()) == CanePressBlockEntity.Press.EMPTY, "an empty press presses nothing");
        helper.assertTrue(press.addCane(new ItemStack(Items.SUGAR_CANE)) == 1, "a cane should go in");
        helper.assertTrue(press.press(CanePressBlockEntity.pressTime()) == CanePressBlockEntity.Press.NOT_ENOUGH, "one cane isn't a batch");
        helper.assertTrue(press.addCane(new ItemStack(Items.SUGAR_CANE, 63)) == 63, "a stack fits");
        helper.assertTrue(press.press(CanePressBlockEntity.pressTime() / 2.0F) == CanePressBlockEntity.Press.TURNED, "half a turn presses nothing yet");
        helper.assertTrue(press.getSugar().isEmpty(), "no sugar after half a batch");
        // Press until the sugar tray is full: 21 batches make 63 sugar, and the 22nd won't fit.
        int batches = 0;
        while (press.press(CanePressBlockEntity.pressTime()) == CanePressBlockEntity.Press.PRESSED) {
            batches++;
        }
        helper.assertTrue(batches == 21 && press.getSugar().getCount() == 63 && press.getMolasses().getCount() == 21,
                "it should press until the sugar tray is full, pressed " + batches + " batches: " + press.getSugar() + ", " + press.getMolasses());
        helper.assertTrue(press.press(CanePressBlockEntity.pressTime()) == CanePressBlockEntity.Press.FULL, "then wait to be emptied");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsTheCanePress(GameTestHelper helper) {
        helper.setBlock(PRESS, CanePressing.CANE_PRESS.get());
        helper.setBlock(PRESS.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(PRESS.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        CanePressBlockEntity press = helper.getBlockEntity(PRESS);
        helper.assertTrue(CanePressBlockEntity.pressBelow(helper.getLevel(), helper.absolutePos(WINDMILL)) == press,
                "the windmill should find the press down its shafts");
        helper.assertTrue(press.addCane(new ItemStack(Items.SUGAR_CANE, 2)) == 2, "cane should go in");
        helper.succeedWhen(() -> {
            helper.assertTrue(press.getPower() > 0, "the windmill should be turning the press");
            helper.assertTrue(press.getSugar().getCount() == 3 && press.getMolasses().getCount() == 1,
                    "the wind should press the cane, has " + press.getSugar() + " and " + press.getMolasses());
        });
    }

    @GameTest(template = "empty")
    public static void hoppersFeedThePressAndTakeSugarAndMolasses(GameTestHelper helper) {
        helper.setBlock(PRESS, CanePressing.CANE_PRESS.get());
        CanePressBlockEntity press = helper.getBlockEntity(PRESS);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(PRESS), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the press");
        helper.assertTrue(handler.insertItem(CanePressBlockEntity.CANE, new ItemStack(Items.SUGAR_CANE, 4), false).isEmpty(), "cane should go in");
        helper.assertTrue(handler.insertItem(CanePressBlockEntity.CANE, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(handler.insertItem(CanePressBlockEntity.SUGAR, new ItemStack(Items.SUGAR), false).getCount() == 1,
                "nothing goes in the sugar tray");
        helper.assertTrue(handler.extractItem(CanePressBlockEntity.CANE, 64, false).isEmpty(), "hoppers shouldn't take the cane");

        helper.assertTrue(press.press(CanePressBlockEntity.pressTime()) == CanePressBlockEntity.Press.PRESSED, "a full turn's worth should press");
        ItemStack sugar = handler.extractItem(CanePressBlockEntity.SUGAR, 64, false);
        helper.assertTrue(sugar.is(Items.SUGAR) && sugar.getCount() == 3, "a hopper should take the sugar, took " + sugar);
        ItemStack molasses = handler.extractItem(CanePressBlockEntity.MOLASSES, 64, false);
        helper.assertTrue(molasses.is(CanePressing.MOLASSES.get()) && molasses.getCount() == 1, "and the molasses, took " + molasses);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void molassesSweetensBakingAndMakesCookies(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemStack molasses = new ItemStack(CanePressing.MOLASSES.get());
        helper.assertTrue(molasses.is(ModTags.Items.SUGAR), "Molasses should be in c:sugar, which HarvestCraft's baking asks for");

        // Wheat, molasses, wheat: eight cookies.
        NonNullList<ItemStack> row = NonNullList.withSize(9, ItemStack.EMPTY);
        row.set(0, new ItemStack(Items.WHEAT));
        row.set(1, molasses.copy());
        row.set(2, new ItemStack(Items.WHEAT));
        CraftingInput cookies = CraftingInput.of(3, 3, row);
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, cookies, level);
        helper.assertTrue(crafted.isPresent(), "wheat and molasses should make cookies");
        ItemStack result = crafted.get().value().assemble(cookies, level.registryAccess());
        helper.assertTrue(result.is(CanePressing.MOLASSES_COOKIE.get()) && result.getCount() == 8, "eight Molasses Cookies, got " + result);

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            // HarvestCraft's caramel: a saucepan, sugar and milk. Molasses stands in for the sugar.
            NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
            grid.set(0, firstIn(ModTags.Items.TOOL_SAUCEPAN));
            grid.set(1, molasses.copy());
            grid.set(2, firstIn(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "milk"))));
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var caramel = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            Item expected = MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "caramelitem");
            helper.assertTrue(caramel.isPresent() && caramel.get().value().assemble(input, level.registryAccess()).is(expected),
                    "HarvestCraft's caramel should take molasses for its sugar");
        }
        helper.succeed();
    }

    private static ItemStack firstIn(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst()).map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }
}
