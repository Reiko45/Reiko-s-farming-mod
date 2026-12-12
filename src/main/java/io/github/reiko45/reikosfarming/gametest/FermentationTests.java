package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.MillTests.harvestCraftItem;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Fermentation Crock: pickles, sauerkraut and kimchi in brine, vinegar, and wine from grape juice. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FermentationTests {
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    /** Long enough for any batch, even out of a cellar. */
    private static final int LONG_ENOUGH = 10_000;

    private FermentationTests() {
    }

    @GameTest(template = "empty")
    public static void beetrootPicklesInBrine(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEETROOT, 3));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getContents().is(Items.BEETROOT) && crock.getContents().getCount() == 3, "the beetroot should go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_BRINE, "beetroot needs brine, got " + crock.status());
        crock.ferment(LONG_ENOUGH);
        helper.assertFalse(crock.isFinished(), "nothing should pickle without brine");
        helper.assertBlockProperty(CROCK, FermentationCrockBlock.LOOK, FermentationCrockBlock.Look.EMPTY);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CROCK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should be emptied into the crock");
        helper.assertTrue(crock.getWater() == FermentationCrockBlockEntity.BRINE, "the crock should hold a bucket of brine");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with brine it should ferment");
        helper.assertBlockProperty(CROCK, FermentationCrockBlock.LOOK, FermentationCrockBlock.Look.LIDDED);

        crock.ferment(20);
        helper.assertFalse(crock.isFinished(), "a second isn't long enough");
        helper.assertTrue(crock.getProgress() > 0, "it should be on its way");
        crock.ferment(LONG_ENOUGH);
        Item beets = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "pickledbeetsitem")
                : Fermentation.PICKLED_BEETS.get();
        helper.assertTrue(crock.isFinished() && crock.getContents().is(beets) && crock.getContents().getCount() == 3,
                "three beetroot should pickle into three " + beets + ", got " + crock.getContents());
        helper.assertTrue(crock.getWater() == 0, "the batch should use up the brine");
        helper.assertBlockProperty(CROCK, FermentationCrockBlock.LOOK, FermentationCrockBlock.Look.READY);

        // Nothing more goes in till the batch is out; an empty hand takes it out.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEETROOT));
        helper.useBlock(CROCK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a finished crock shouldn't take more beetroot");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CROCK, player);
        helper.assertTrue(player.getInventory().countItem(beets) == 3, "the player should get the pickled beets");
        helper.assertFalse(crock.isFinished(), "the crock should be empty again");
        helper.assertBlockProperty(CROCK, FermentationCrockBlock.LOOK, FermentationCrockBlock.Look.EMPTY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grapeJuiceFermentsIntoWineAndWineIntoVinegar(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        Item juice = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejuiceitem")
                : Vineyard.GRAPE_JUICE.get();
        helper.assertTrue(crock.addIngredient(new ItemStack(juice, 4), false) == 4, "grape juice should go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "juice needs no brine");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Fermentation.RED_WINE.get()) && crock.getContents().getCount() == 4,
                "four grape juices should make four Red Wine, got " + crock.getContents());
        ItemStack wine = crock.takeResults();

        Item greenJuice = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejuiceitem")
                : Vineyard.GREEN_GRAPE_JUICE.get();
        crock.addIngredient(new ItemStack(greenJuice), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Fermentation.WHITE_WINE.get()), "green grape juice should make White Wine");
        crock.takeResults();

        // Wine left to ferment again sours.
        crock.addIngredient(wine.copyWithCount(2), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(vinegar()) && crock.getContents().getCount() == 2, "wine should sour into vinegar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fruitSoursIntoVinegarThatMakesCropSpray(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.APPLE, 2), false) == 2, "apples should go in");
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.SWEET_BERRIES), false) == 0, "a second kind of fruit shouldn't");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(vinegar()) && crock.getContents().getCount() == 2, "apples should sour into vinegar");

        // Two vinegar in a water bottle make Crop Spray.
        ItemStack bottle = new ItemStack(Items.POTION);
        bottle.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER));
        CraftingInput grid = CraftingInput.of(3, 1, List.of(bottle, new ItemStack(vinegar()), new ItemStack(vinegar())));
        var level = helper.getLevel();
        var spray = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        helper.assertTrue(spray.isPresent() && spray.get().value().getResultItem(level.registryAccess()).is(ModRegistries.CROP_SPRAY.get()),
                "vinegar in a water bottle should make Crop Spray");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cabbageMakesSauerkrautOrKimchi(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        Item cabbage = harvestCraftItem(HarvestCraftCompat.CROPS, "cabbageitem");
        Item chili = harvestCraftItem(HarvestCraftCompat.CROPS, "chilipepperitem");
        if (cabbage == Items.AIR || chili == Items.AIR) {
            // Without HarvestCraft 2 Crops there's no cabbage; the recipes are still there for other mods' cabbage.
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("fermenting/sauerkraut")).isPresent(),
                    "the sauerkraut recipe should always be there");
            helper.succeed();
            return;
        }
        crock.fillWithWater();
        crock.addIngredient(new ItemStack(cabbage, 2), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Fermentation.SAUERKRAUT.get()) && crock.getContents().getCount() == 2,
                "plain cabbage should make sauerkraut, got " + crock.getContents());
        crock.takeResults();

        // With a chili pepper in, kimchi; the pepper's used up with the brine.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(CROCK, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cabbage, 2));
        helper.useBlock(CROCK, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(chili, 2));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getSeasoning().is(chili) && crock.getSeasoning().getCount() == 2, "the chili should go in as seasoning");
        crock.ferment(LONG_ENOUGH);
        Item kimchi = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "kimchiitem")
                : Fermentation.KIMCHI.get();
        helper.assertTrue(crock.getContents().is(kimchi) && crock.getContents().getCount() == 2, "cabbage and chili should make kimchi");
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "the batch should use one chili");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersAndPipesFillTheCrock(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        var level = helper.getLevel();
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CROCK), Direction.UP);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(CROCK), Direction.UP);
        helper.assertTrue(items != null && fluids != null, "hoppers and pipes should reach the crock");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "lava shouldn't go in");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1500), IFluidHandler.FluidAction.EXECUTE) == FermentationCrockBlockEntity.BRINE,
                "a bucket of water should go in");
        helper.assertTrue(fluids.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "brine doesn't come out");

        int capacity = FermentationCrockBlockEntity.capacity();
        ItemStack left = items.insertItem(FermentationCrockBlockEntity.CONTENTS, new ItemStack(Items.BEETROOT, capacity + 3), false);
        helper.assertTrue(left.getCount() == 3 && crock.getContents().getCount() == capacity, "only " + capacity + " should go in a batch");
        helper.assertTrue(items.insertItem(FermentationCrockBlockEntity.CONTENTS, new ItemStack(Items.DIRT), false).getCount() == 1,
                "dirt shouldn't go in");
        helper.assertTrue(items.extractItem(FermentationCrockBlockEntity.CONTENTS, 64, false).isEmpty(), "hoppers can't take an unfinished batch");
        crock.ferment(LONG_ENOUGH);
        ItemStack taken = items.extractItem(FermentationCrockBlockEntity.CONTENTS, 64, false);
        helper.assertTrue(taken.getCount() == capacity && !taken.is(Items.BEETROOT), "a hopper should take the finished batch, took " + taken);
        helper.assertFalse(crock.isFinished(), "taking the batch out empties the crock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crockFermentsTwiceAsFastInACellar(GameTestHelper helper) {
        BlockPos cellar = new BlockPos(1, 1, 1);
        BlockPos lit = new BlockPos(3, 1, 3);
        for (Direction side : Direction.values()) {
            helper.setBlock(cellar.relative(side), Blocks.STONE);
        }
        helper.setBlock(lit.above(), Blocks.GLOWSTONE);
        helper.setBlock(cellar, Fermentation.CROCK.get());
        helper.setBlock(lit, Fermentation.CROCK.get());
        FermentationCrockBlockEntity dark = helper.getBlockEntity(cellar);
        FermentationCrockBlockEntity bright = helper.getBlockEntity(lit);
        helper.succeedWhen(() -> {
            helper.assertTrue(dark.inCellar(), "waiting for the cellar to go dark");
            helper.assertFalse(bright.inCellar(), "a crock by glowstone isn't in a cellar");
            for (FermentationCrockBlockEntity crock : new FermentationCrockBlockEntity[] {dark, bright}) {
                crock.takeAll();
                crock.addIngredient(new ItemStack(Fermentation.RED_WINE.get()), false);
                crock.ferment(100);
            }
            helper.assertTrue(dark.getProgress() == 2 * bright.getProgress() && bright.getProgress() > 0,
                    "the cellar crock should be twice as far: " + dark.getProgress() + " vs " + bright.getProgress());
        });
    }

    // --- Helpers

    private static FermentationCrockBlockEntity placeCrock(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        return helper.getBlockEntity(CROCK);
    }

    /** HarvestCraft's Vinegar when Food Core is there (its recipes ask for it), otherwise this mod's. */
    private static Item vinegar() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem")
                : Fermentation.VINEGAR.get();
    }
}
