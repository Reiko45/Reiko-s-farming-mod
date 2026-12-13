package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.soy.SoybeanCropBlock;
import io.github.reiko45.reikosfarming.soy.TofuMold;
import io.github.reiko45.reikosfarming.soy.TofuPressBlock;
import io.github.reiko45.reikosfarming.soy.TofuPressBlockEntity;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for soybeans, the Tofu Press and its molds, soy sauce from the crock, and the dishes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TofuPressTests {
    private static final BlockPos PRESS = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);
    private static final BlockPos CROCK = new BlockPos(0, 1, 0);

    private TofuPressTests() {
    }

    // --- The press

    @GameTest(template = "empty")
    public static void pressGrindsSoybeansAndWaterIntoSoyMilkByHand(GameTestHelper helper) {
        TofuPressBlockEntity press = placePress(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(press.turnByHand() == TofuPressBlockEntity.Press.NO_BEANS, "an empty press grinds nothing");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoyFoods.SOYBEANS.get(), 5));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getBeans().getCount() == 5 && player.getMainHandItem().isEmpty(), "the soybeans should go in");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(press.turnByHand() == TofuPressBlockEntity.Press.NO_WATER, "it needs water");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getWater() == TofuPressBlockEntity.CAPACITY && player.getMainHandItem().is(Items.BUCKET),
                "a bucket of water should fill it");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = TofuPressBlockEntity.handTurns();
        for (int i = 1; i < turns; i++) {
            helper.useBlock(PRESS, player);
            helper.assertTrue(press.getOutput().isEmpty(), "turn " + i + " of " + turns + " shouldn't finish it yet");
        }
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOutput().is(soyMilk()) && press.getOutput().getCount() == 3,
                "the last turn should pour three " + soyMilk() + ", has " + press.getOutput());
        helper.assertTrue(press.getOkara().is(SoyFoods.OKARA.get()) && press.getOkara().getCount() == 1, "with okara left over");
        helper.assertTrue(press.getBeans().getCount() == 3, "a batch uses two soybeans");
        helper.assertTrue(press.getWater() == TofuPressBlockEntity.CAPACITY - 250, "and a bottle's worth of water, has " + press.getWater());
        helper.assertBlockProperty(PRESS, TofuPressBlock.CONTENT, TofuPressBlock.Content.MILK);

        // Empty-handed clicks take the soy milk, then the okara.
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOutput().isEmpty() && player.getInventory().countItem(soyMilk()) == 3, "the soy milk should be taken");
        helper.assertBlockProperty(PRESS, TofuPressBlock.CONTENT, TofuPressBlock.Content.NONE);
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getOkara().isEmpty() && player.getInventory().countItem(SoyFoods.OKARA.get()) == 1, "then the okara");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS));
        helper.useBlock(PRESS, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "wheat seeds don't go in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void moldsAndACoagulantSetSilkenAndFirmTofu(GameTestHelper helper) {
        TofuPressBlockEntity press = placePress(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        press.add(new ItemStack(SoyFoods.SOYBEANS.get(), 8));
        press.addWater(TofuPressBlockEntity.CAPACITY);

        // Sneaking with an empty hand swaps the mold.
        player.setShiftKeyDown(true);
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getMold() == TofuMold.SILKEN, "the silken mold should be fitted, is " + press.getMold());
        helper.assertBlockProperty(PRESS, TofuPressBlock.MOLD, TofuMold.SILKEN);
        player.setShiftKeyDown(false);
        helper.assertTrue(press.ready() == TofuPressBlockEntity.Press.NO_COAGULANT, "tofu needs a coagulant, " + press.ready());
        helper.assertFalse(press.isCoagulant(new ItemStack(Items.SUGAR)), "sugar doesn't set tofu");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Fermentation.VINEGAR.get(), 3));
        helper.useBlock(PRESS, player);
        helper.assertTrue(press.getCoagulant().getCount() == 3, "vinegar should go in as the coagulant");

        helper.assertTrue(press.press(TofuPressBlockEntity.pressTime()) == TofuPressBlockEntity.Press.PRESSED, "now it should press");
        helper.assertTrue(press.getOutput().is(silkenTofu()) && press.getOutput().getCount() == 3,
                "the silken mold should set three " + silkenTofu() + ", has " + press.getOutput());
        helper.assertTrue(press.getCoagulant().getCount() == 2, "a batch uses one coagulant");
        helper.assertBlockProperty(PRESS, TofuPressBlock.CONTENT, TofuPressBlock.Content.TOFU);
        helper.assertTrue(press.press(TofuPressBlockEntity.pressTime()) == TofuPressBlockEntity.Press.PRESSED, "silken tofu stacks up");
        press.takeOutput();
        press.takeOutput();

        helper.assertTrue(press.swapMold() == TofuMold.FIRM, "next comes the firm mold");
        helper.assertTrue(press.press(TofuPressBlockEntity.pressTime()) == TofuPressBlockEntity.Press.PRESSED, "the firm mold should press");
        helper.assertTrue(press.getOutput().is(firmTofu()) && press.getOutput().getCount() == 3,
                "the firm mold should press three " + firmTofu() + ", has " + press.getOutput());
        helper.assertTrue(press.press(TofuPressBlockEntity.pressTime()) == TofuPressBlockEntity.Press.NO_COAGULANT,
                "the vinegar is used up, " + press.ready());
        helper.assertTrue(press.swapMold() == TofuMold.NONE, "then back to no mold");
        helper.assertTrue(press.ready() == TofuPressBlockEntity.Press.FULL, "soy milk won't go where tofu is waiting, " + press.ready());
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsTheTofuPress(GameTestHelper helper) {
        TofuPressBlockEntity press = placePress(helper);
        helper.setBlock(PRESS.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(PRESS.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        helper.assertTrue(TofuPressBlockEntity.pressBelow(helper.getLevel(), helper.absolutePos(WINDMILL)) == press,
                "the windmill should find the press down its shafts");
        press.add(new ItemStack(SoyFoods.SOYBEANS.get(), 2));
        press.addWater(TofuPressBlockEntity.BOTTLE);
        helper.succeedWhen(() -> {
            helper.assertTrue(press.getPower() > 0, "the windmill should be turning the press");
            helper.assertTrue(press.getOutput().is(soyMilk()) && press.getOutput().getCount() == 3, "the wind should press soy milk");
        });
    }

    @GameTest(template = "empty")
    public static void hoppersAndPipesFillThePress(GameTestHelper helper) {
        TofuPressBlockEntity press = placePress(helper);
        var level = helper.getLevel();
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(PRESS), Direction.UP);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(PRESS), Direction.UP);
        helper.assertTrue(items != null && fluids != null, "hoppers and pipes should reach the press");
        helper.assertTrue(items.insertItem(TofuPressBlockEntity.BEANS, new ItemStack(SoyFoods.SOYBEANS.get(), 4), false).isEmpty(),
                "soybeans should go in");
        helper.assertTrue(items.insertItem(TofuPressBlockEntity.BEANS, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(items.insertItem(TofuPressBlockEntity.COAGULANT, new ItemStack(Fermentation.VINEGAR.get()), false).isEmpty(),
                "vinegar should go in");
        helper.assertTrue(items.insertItem(TofuPressBlockEntity.OUTPUT, new ItemStack(SoyFoods.SOY_MILK.get()), false).getCount() == 1,
                "nothing goes in where the soy milk comes out");
        helper.assertTrue(items.extractItem(TofuPressBlockEntity.BEANS, 64, false).isEmpty(), "hoppers don't take the beans");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava shouldn't go in");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 400), IFluidHandler.FluidAction.EXECUTE) == 400, "water should");
        helper.assertTrue(fluids.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "water doesn't come back out");
        helper.assertTrue(press.press(TofuPressBlockEntity.pressTime()) == TofuPressBlockEntity.Press.PRESSED, "it should press");
        helper.assertTrue(items.extractItem(TofuPressBlockEntity.OUTPUT, 64, false).is(soyMilk()), "a hopper should take the soy milk");
        helper.assertTrue(items.extractItem(TofuPressBlockEntity.OKARA, 64, false).is(SoyFoods.OKARA.get()), "and the okara");

        // A full Rain Collector beside it tops the water up.
        helper.setBlock(PRESS.east(), ModRegistries.RAIN_COLLECTOR.get());
        if (helper.getBlockEntity(PRESS.east()) instanceof RainCollectorBlockEntity collector) {
            collector.setWater(1000);
        }
        int before = press.getWater();
        helper.succeedWhen(() -> helper.assertTrue(press.getWater() > before, "the press should draw water from the collector, has "
                + press.getWater()));
    }

    // --- Soybeans

    @GameTest(template = "empty")
    public static void soybeansGrowAndHarvestCraftsTakeOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = SoyFoods.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's soybeans should replace this mod's exactly when HarvestCraft Crops is there");
        Item wild = SoyFoods.wildSoybeans();
        helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "soybeanseeditem") : SoyFoods.SOYBEANS.get()),
                "grass should drop " + (replaced ? "HarvestCraft's soybean seeds" : "Soybeans") + ", drops " + wild);
        helper.assertTrue(new ItemStack(SoyFoods.SOYBEANS.get()).is(ModTags.Items.crop("soybean")), "Soybeans are in c:crops/soybean");

        // Grass drops soybeans now and then, but not when sheared.
        BlockPos pos = helper.absolutePos(PRESS);
        int found = 0;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null)) {
                if (stack.is(wild)) {
                    found += stack.getCount();
                }
            }
        }
        helper.assertTrue(found > 0 && found < 150, "1000 grass should give a few soybeans, gave " + found);

        // This mod's crop: Soybeans plant it, it grows like wheat and drops soybeans.
        helper.setBlock(PRESS.below(), Blocks.FARMLAND);
        helper.setBlock(PRESS, SoyFoods.SOYBEAN_CROP.get().defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        int beans = drops.stream().filter(stack -> stack.is(SoyFoods.SOYBEANS.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(beans >= 1, "a ripe soybean plant should drop soybeans, dropped " + drops);
        helper.assertTrue(SoybeanCropBlock.stage(0) == 0 && SoybeanCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == SoyFoods.SOYBEANS.get());
        helper.assertTrue(listed != replaced, "the Almanac should list this mod's soybeans " + (replaced ? "only without HarvestCraft" : ""));
        helper.succeed();
    }

    // --- Soy sauce and dishes

    @GameTest(template = "empty")
    public static void soySauceBrewsInTheCrockAndTofuCooks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(SoyFoods.SOYBEANS.get(), 2), false) == 2, "soybeans should go in the crock");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Items.WHEAT), false) == 1, "wheat should go in to season them");
        crock.ferment(10_000);
        helper.assertTrue(crock.getContents().is(soySauce()) && crock.getContents().getCount() == 2,
                "soybeans and wheat in brine should brew " + soySauce() + ", got " + crock.getContents());

        // Firm tofu fries.
        var fried = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(firmTofu())), level);
        helper.assertTrue(fried.isPresent() && fried.get().value().getResultItem(level.registryAccess()).is(SoyFoods.FRIED_TOFU.get()),
                firmTofu() + " should fry into Fried Tofu");

        // Mapo Tofu: silken tofu, soy sauce, cooked meat and pepper in a bowl.
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        grid.set(0, new ItemStack(Items.BOWL));
        grid.set(1, new ItemStack(silkenTofu()));
        grid.set(2, new ItemStack(soySauce()));
        grid.set(3, new ItemStack(Items.COOKED_PORKCHOP));
        grid.set(4, new ItemStack(firstIn(SpiceGarden.SPICES_BLACK_PEPPER)));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var mapo = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(mapo.isPresent() && mapo.get().value().assemble(input, level.registryAccess()).is(SoyFoods.MAPO_TOFU.get()),
                "silken tofu, soy sauce, meat and pepper should make Mapo Tofu");

        // Okara is feed.
        NonNullList<ItemStack> feed = NonNullList.withSize(4, ItemStack.EMPTY);
        feed.set(0, new ItemStack(SoyFoods.OKARA.get()));
        CraftingInput feedInput = CraftingInput.of(2, 2, feed);
        var animalFeed = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, feedInput, level);
        helper.assertTrue(animalFeed.isPresent()
                && animalFeed.get().value().assemble(feedInput, level.registryAccess()).is(ModRegistries.ANIMAL_FEED.get()), "okara makes Animal Feed");

        // Soy milk is milk, and the tofu and soy sauce go where HarvestCraft's dishes look for them.
        helper.assertTrue(new ItemStack(soyMilk()).is(ModTags.Items.MILK), soyMilk() + " should be in c:milk");
        helper.assertTrue(new ItemStack(firmTofu()).is(SoyFoods.FIRM_TOFU_TAG), firmTofu() + " should be in c:firmtofu");
        helper.assertTrue(new ItemStack(soySauce()).is(SoyFoods.SOY_SAUCE_TAG), soySauce() + " should be in c:soysauce");
        helper.assertTrue(new ItemStack(SoyFoods.SILKEN_TOFU.get()).is(Tags.Items.FOODS), "tofu is food");
        helper.succeed();
    }

    // --- Helpers

    private static TofuPressBlockEntity placePress(GameTestHelper helper) {
        helper.setBlock(PRESS, SoyFoods.TOFU_PRESS.get());
        if (!(helper.getBlockEntity(PRESS) instanceof TofuPressBlockEntity press)) {
            throw new IllegalStateException("no tofu press block entity");
        }
        return press;
    }

    private static boolean foodExtended() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
    }

    private static Item soyMilk() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "soymilkitem") : SoyFoods.SOY_MILK.get();
    }

    private static Item silkenTofu() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "silkentofuitem") : SoyFoods.SILKEN_TOFU.get();
    }

    private static Item firmTofu() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "firmtofuitem") : SoyFoods.FIRM_TOFU.get();
    }

    private static Item soySauce() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "soysauceitem") : SoyFoods.SOY_SAUCE.get();
    }

    private static Item firstIn(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst()).map(holder -> holder.value())
                .orElseThrow(() -> new IllegalStateException("nothing in " + tag.location()));
    }
}
