package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlock;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlockEntity;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.chocolate.GrinderTray;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the chocolate workshop: roasting cocoa beans, the Chocolate Grinder and its trays, and Hot Cocoa. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChocolateGrinderTests {
    private static final BlockPos GRINDER = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);

    private ChocolateGrinderTests() {
    }

    // --- The grinder

    @GameTest(template = "empty")
    public static void grinderGrindsRoastedBeansIntoCocoaAndButterByHand(GameTestHelper helper) {
        ChocolateGrinderBlockEntity grinder = placeGrinder(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(grinder.turnByHand() == ChocolateGrinderBlockEntity.Grind.NO_BEANS, "an empty grinder grinds nothing");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COCOA_BEANS, 4));
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getBeans().isEmpty() && player.getMainHandItem().getCount() == 4, "raw beans need roasting first");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ChocolateMaking.ROASTED_COCOA_BEANS.get(), 3));
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getBeans().getCount() == 3 && player.getMainHandItem().isEmpty(), "roasted beans should go in");
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.MASS, ChocolateGrinderBlock.Mass.DARK);
        int turns = ChocolateGrinderBlockEntity.handTurns();
        for (int i = 0; i < turns - 1; i++) {
            helper.useBlock(GRINDER, player);
        }
        helper.assertTrue(grinder.getOutput().isEmpty() && grinder.handTurnsDone() == turns - 1, "one turn short, nothing yet");
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getOutput().is(cocoaPowder()) && grinder.getOutput().getCount() == 2,
                "two beans should grind into two cocoa powder, got " + grinder.getOutput());
        helper.assertTrue(grinder.getButter().is(ChocolateMaking.COCOA_BUTTER.get()) && grinder.getButter().getCount() == 1,
                "with a cocoa butter running off");
        helper.assertTrue(grinder.getBeans().getCount() == 1, "one bean should be left");
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.FILL, ChocolateGrinderBlock.Fill.DARK);
        helper.assertTrue(grinder.turnByHand() == ChocolateGrinderBlockEntity.Grind.NOT_ENOUGH, "one bean isn't a batch");

        // An empty hand takes the cocoa, then the butter.
        helper.useBlock(GRINDER, player);
        helper.assertTrue(player.getInventory().countItem(cocoaPowder()) == 2 && grinder.getOutput().isEmpty(), "the cocoa comes out first");
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.FILL, ChocolateGrinderBlock.Fill.NONE);
        helper.useBlock(GRINDER, player);
        helper.assertTrue(player.getInventory().countItem(ChocolateMaking.COCOA_BUTTER.get()) == 1 && grinder.getButter().isEmpty(),
                "then the cocoa butter");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barMoldSetsDarkChocolateAndMilkChocolateWithMilk(GameTestHelper helper) {
        ChocolateGrinderBlockEntity grinder = placeGrinder(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(GRINDER, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(grinder.getTray() == GrinderTray.BARS, "sneaking with an empty hand should fit the bar mold");
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.TRAY, GrinderTray.BARS);

        grinder.add(new ItemStack(ChocolateMaking.ROASTED_COCOA_BEANS.get(), 4));
        helper.assertTrue(grinder.ready() == ChocolateGrinderBlockEntity.Grind.NO_SWEETENER, "chocolate needs sugar, " + grinder.ready());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR, 20));
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getSweetener().getCount() == 16 && player.getMainHandItem().getCount() == 4,
                "the bin takes 16 sugar, got " + grinder.getSweetener());
        helper.assertTrue(grind(grinder) == ChocolateGrinderBlockEntity.Grind.GROUND, "beans and sugar should grind");
        helper.assertTrue(grinder.getOutput().is(ChocolateMaking.DARK_CHOCOLATE.get()) && grinder.getOutput().getCount() == 2,
                "with no milk, two Dark Chocolate, got " + grinder.getOutput());
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.FILL, ChocolateGrinderBlock.Fill.DARK);
        helper.assertTrue(grinder.getSweetener().getCount() == 15 && grinder.getButter().isEmpty(), "a sugar used, and no butter in the mold");
        grinder.takeOutput();

        // A milk bucket pours in a bucket's worth and comes back empty; now the beans set into milk chocolate.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getMilk() == ChocolateGrinderBlockEntity.MILK_CAPACITY && player.getMainHandItem().is(Items.BUCKET),
                "the milk should go in and the bucket come back, milk " + grinder.getMilk());
        helper.assertTrue(grind(grinder) == ChocolateGrinderBlockEntity.Grind.GROUND, "milk chocolate should grind");
        helper.assertTrue(grinder.getOutput().is(milkChocolate()) && grinder.getOutput().getCount() == 3,
                "with milk, three milk chocolate bars, got " + grinder.getOutput());
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.FILL, ChocolateGrinderBlock.Fill.MILK);
        helper.assertTrue(grinder.getMilk() == ChocolateGrinderBlockEntity.MILK_CAPACITY - ChocolateGrinderBlockEntity.MILK_BOTTLE,
                "a bottle's worth of milk used, " + grinder.getMilk());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cocoaButterSetsIntoWhiteChocolateWithSugarAndMilk(GameTestHelper helper) {
        ChocolateGrinderBlockEntity grinder = placeGrinder(helper);
        grinder.add(new ItemStack(ChocolateMaking.COCOA_BUTTER.get(), 2));
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.MASS, ChocolateGrinderBlock.Mass.WHITE);
        helper.assertTrue(grinder.ready() == ChocolateGrinderBlockEntity.Grind.NO_RECIPE, "the sieve doesn't take cocoa butter");
        grinder.swapTray();
        grinder.add(new ItemStack(Items.SUGAR));
        helper.assertTrue(grinder.ready() == ChocolateGrinderBlockEntity.Grind.NO_MILK, "white chocolate needs milk, " + grinder.ready());
        // A bottle of soy milk will do.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoyFoods.SOY_MILK.get(), 2));
        helper.useBlock(GRINDER, player);
        helper.assertTrue(grinder.getMilk() == ChocolateGrinderBlockEntity.MILK_BOTTLE && player.getMainHandItem().getCount() == 1,
                "a bottle of milk pours in a bottle's worth, " + grinder.getMilk());
        helper.assertTrue(grind(grinder) == ChocolateGrinderBlockEntity.Grind.GROUND, "it should grind");
        helper.assertTrue(grinder.getOutput().is(ChocolateMaking.WHITE_CHOCOLATE.get()) && grinder.getOutput().getCount() == 2,
                "two White Chocolate, got " + grinder.getOutput());
        helper.assertBlockProperty(GRINDER, ChocolateGrinderBlock.FILL, ChocolateGrinderBlock.Fill.WHITE);
        helper.assertTrue(grinder.getMilk() == 0 && grinder.getSweetener().isEmpty(), "the milk and sugar used up");

        // The tray won't take another kind on top of what's waiting.
        grinder.swapTray();
        grinder.add(new ItemStack(ChocolateMaking.ROASTED_COCOA_BEANS.get(), 2));
        helper.assertTrue(grinder.ready() == ChocolateGrinderBlockEntity.Grind.FULL, "cocoa won't go where chocolate waits, " + grinder.ready());
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsTheChocolateGrinder(GameTestHelper helper) {
        ChocolateGrinderBlockEntity grinder = placeGrinder(helper);
        helper.setBlock(GRINDER.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(GRINDER.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        helper.assertTrue(ChocolateGrinderBlockEntity.grinderBelow(helper.getLevel(), helper.absolutePos(WINDMILL)) == grinder,
                "the windmill should find the grinder down its shafts");
        helper.assertTrue(MillPower.isMachine(grinder) && MillPower.machineKey(grinder).equals("chocolate_grinder"),
                "the grinder should be a machine a water wheel turns too");
        grinder.add(new ItemStack(ChocolateMaking.ROASTED_COCOA_BEANS.get(), 2));
        helper.succeedWhen(() -> {
            helper.assertTrue(grinder.getPower() > 0, "the windmill should be turning the grinder");
            helper.assertTrue(grinder.getOutput().is(cocoaPowder()) && grinder.getOutput().getCount() == 2, "the wind should grind cocoa");
        });
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheGrinderAndTakeWhatItMakes(GameTestHelper helper) {
        ChocolateGrinderBlockEntity grinder = placeGrinder(helper);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(GRINDER), Direction.UP);
        helper.assertTrue(items != null, "hoppers should reach the grinder");
        helper.assertTrue(items.insertItem(ChocolateGrinderBlockEntity.BEANS, new ItemStack(ChocolateMaking.ROASTED_COCOA_BEANS.get(), 4),
                false).isEmpty(), "roasted beans should go in");
        helper.assertTrue(items.insertItem(ChocolateGrinderBlockEntity.BEANS, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(items.insertItem(ChocolateGrinderBlockEntity.SWEETENER, new ItemStack(Items.SUGAR, 2), false).isEmpty(),
                "sugar should go in the bin");
        helper.assertTrue(items.insertItem(ChocolateGrinderBlockEntity.OUTPUT, new ItemStack(Items.SUGAR), false).getCount() == 1,
                "nothing goes in where the chocolate comes out");
        helper.assertTrue(items.extractItem(ChocolateGrinderBlockEntity.BEANS, 64, false).isEmpty(), "hoppers don't take the beans");
        helper.assertTrue(grind(grinder) == ChocolateGrinderBlockEntity.Grind.GROUND, "it should grind");
        helper.assertTrue(items.extractItem(ChocolateGrinderBlockEntity.OUTPUT, 64, false).is(cocoaPowder()), "a hopper should take the cocoa");
        helper.assertTrue(items.extractItem(ChocolateGrinderBlockEntity.BUTTER, 64, false).is(ChocolateMaking.COCOA_BUTTER.get()),
                "and the cocoa butter");
        helper.succeed();
    }

    // --- Roasting, the tags and Hot Cocoa

    @GameTest(template = "empty")
    public static void cocoaBeansRoastAndTheChocolateJoinsHarvestCraftsTags(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var type : java.util.List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            var roasted = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Items.COCOA_BEANS)), level);
            helper.assertTrue(roasted.isPresent() && roasted.get().value().getResultItem(level.registryAccess())
                    .is(ChocolateMaking.ROASTED_COCOA_BEANS.get()), "cocoa beans should roast in " + type);
        }
        helper.assertTrue(new ItemStack(ChocolateMaking.COCOA_POWDER.get()).is(ChocolateMaking.C_COCOA_POWDER), "cocoa in c:cocoapowder");
        helper.assertTrue(new ItemStack(ChocolateMaking.DARK_CHOCOLATE.get()).is(ChocolateMaking.C_CHOCOLATE_BAR)
                && new ItemStack(ChocolateMaking.MILK_CHOCOLATE.get()).is(ChocolateMaking.C_CHOCOLATE_BAR), "dark and milk in c:chocolatebar");
        helper.assertFalse(new ItemStack(ChocolateMaking.WHITE_CHOCOLATE.get()).is(ChocolateMaking.C_CHOCOLATE_BAR),
                "white chocolate has no cocoa in it");
        for (Item item : java.util.List.of(ChocolateMaking.DARK_CHOCOLATE.get(), ChocolateMaking.MILK_CHOCOLATE.get(),
                ChocolateMaking.WHITE_CHOCOLATE.get(), ChocolateMaking.HOT_COCOA.get())) {
            helper.assertTrue(new ItemStack(item).has(net.minecraft.core.component.DataComponents.FOOD), item + " should be food");
        }

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            // HarvestCraft's chocolate milk takes this mod's cocoa, and its chocolate bacon this mod's dark chocolate.
            CraftingInput milk = shapeless(firstIn(ModTags.Items.TOOL_MIXING_BOWL), new ItemStack(ChocolateMaking.COCOA_POWDER.get()),
                    firstIn(ModTags.Items.MILK));
            var chocolateMilk = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, milk, level);
            helper.assertTrue(chocolateMilk.isPresent() && chocolateMilk.get().value().assemble(milk, level.registryAccess())
                    .is(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "chocolatemilkitem")), "HarvestCraft's chocolate milk takes our cocoa");
            CraftingInput bacon = shapeless(firstIn(ModTags.Items.TOOL_SAUCEPAN), new ItemStack(ChocolateMaking.DARK_CHOCOLATE.get()),
                    firstIn(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "rawpork"))));
            var chocolateBacon = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, bacon, level);
            helper.assertTrue(chocolateBacon.isPresent() && chocolateBacon.get().value().assemble(bacon, level.registryAccess())
                    .is(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "chocolatebaconitem")), "HarvestCraft's chocolate bacon takes our bar");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotCocoaIsStirredFromCocoaSugarAndMilkAndThawsYouOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        ItemStack[] grid = foodCore
                ? new ItemStack[] {new ItemStack(Items.MILK_BUCKET), new ItemStack(ChocolateMaking.COCOA_POWDER.get()), new ItemStack(Items.SUGAR)}
                : new ItemStack[] {new ItemStack(Items.MILK_BUCKET), new ItemStack(ChocolateMaking.COCOA_POWDER.get()), new ItemStack(Items.SUGAR),
                        new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE)};
        CraftingInput input = shapeless(grid);
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(crafted.isPresent(), "cocoa, sugar and milk should make hot cocoa");
        ItemStack result = crafted.get().value().assemble(input, level.registryAccess());
        Item expected = foodCore ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "hotchocolateitem") : ChocolateMaking.HOT_COCOA.get();
        helper.assertTrue(result.is(expected) && result.getCount() == 3, "three of " + expected + ", got " + result);
        helper.assertTrue(crafted.get().value().getRemainingItems(input).get(0).is(Items.BUCKET), "the bucket comes back");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setTicksFrozen(200);
        ItemStack left = new ItemStack(ChocolateMaking.HOT_COCOA.get()).finishUsingItem(level, player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking it should leave the bottle, got " + left);
        helper.assertTrue(player.getTicksFrozen() == 0, "hot cocoa should thaw the chill");
        helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "and warm you a little");
        helper.succeed();
    }

    // --- Helpers

    private static ChocolateGrinderBlockEntity placeGrinder(GameTestHelper helper) {
        helper.setBlock(GRINDER, ChocolateMaking.CHOCOLATE_GRINDER.get().defaultBlockState().setValue(ChocolateGrinderBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(GRINDER);
    }

    /** Grinds a whole batch at once. */
    private static ChocolateGrinderBlockEntity.Grind grind(ChocolateGrinderBlockEntity grinder) {
        return grinder.grind(ChocolateGrinderBlockEntity.grindTime());
    }

    /** The cocoa powder the sieve makes: HarvestCraft's with Food Core, this mod's without. */
    private static Item cocoaPowder() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "cocoapowderitem") : ChocolateMaking.COCOA_POWDER.get();
    }

    /** The milk chocolate the bar mold makes: HarvestCraft's Chocolate Bar with Food Core, this mod's without. */
    private static Item milkChocolate() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "chocolatebaritem") : ChocolateMaking.MILK_CHOCOLATE.get();
    }

    private static CraftingInput shapeless(ItemStack... stacks) {
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < stacks.length; i++) {
            grid.set(i, stacks[i]);
        }
        return CraftingInput.of(3, 3, grid);
    }

    private static ItemStack firstIn(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst()).map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }
}
