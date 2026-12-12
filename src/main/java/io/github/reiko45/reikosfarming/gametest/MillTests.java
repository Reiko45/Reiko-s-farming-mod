package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.mill.GrainMillBlock;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Windmill, Mill Shafts and the Grain Mill. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MillTests {
    private static final BlockPos MILL = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);

    private MillTests() {
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void windmillNeedsClearAirAndOpenSky(GameTestHelper helper) {
        WindmillBlockEntity windmill = buildTower(helper);
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        var level = helper.getLevel();
        helper.assertTrue(GrainMillBlockEntity.windmillAbove(level, helper.absolutePos(MILL)) == windmill,
                "the mill should find the windmill up its shafts");
        helper.assertTrue(GrainMillBlockEntity.millBelow(level, helper.absolutePos(WINDMILL)) == mill,
                "the windmill should find the mill down its shafts");

        WindmillBlockEntity.Wind wind = windmill.measureWind();
        helper.assertTrue(wind.status() == WindmillBlockEntity.Status.TURNING, "the sails should turn in open air, got " + wind);
        float expected = WindmillBlockEntity.speedAt(level, helper.absolutePos(WINDMILL).getY());
        helper.assertTrue(Math.abs(wind.speed() - expected) < 1.0E-4F && wind.speed() > 0, "the sails' speed should come from the height");
        helper.assertTrue(WindmillBlockEntity.speedAt(level, level.getSeaLevel()) == 0.5F, "half speed at sea level");
        helper.assertTrue(WindmillBlockEntity.speedAt(level, level.getSeaLevel() + 32) == 1.0F, "full speed 32 blocks up");

        // A block where the sails sweep stops them.
        BlockPos hub = WINDMILL.relative(Direction.NORTH);
        BlockPos sail = hub.relative(Direction.EAST, 2).below(2);
        helper.setBlock(sail, Blocks.OAK_PLANKS);
        helper.assertTrue(windmill.measureWind().status() == WindmillBlockEntity.Status.BLOCKED, "a block in the sails' way should stop them");
        // A flower doesn't.
        helper.setBlock(sail, Blocks.AIR);
        helper.setBlock(sail.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(sail, Blocks.POPPY);
        helper.assertTrue(windmill.measureWind().status() == WindmillBlockEntity.Status.TURNING, "a flower shouldn't stop the sails");
        // A roof over them does.
        BlockPos roof = hub.above(5);
        helper.setBlock(roof, Blocks.OAK_PLANKS);
        helper.assertTrue(windmill.measureWind().status() == WindmillBlockEntity.Status.SHELTERED, "a roof over the sails should shelter them");
        helper.setBlock(roof, Blocks.AIR);

        // A gap in the shafts cuts the mill off.
        helper.setBlock(MILL.above(), Blocks.OAK_PLANKS);
        helper.assertTrue(GrainMillBlockEntity.windmillAbove(level, helper.absolutePos(MILL)) == null,
                "a mill with no shaft up to the windmill shouldn't find it");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillGrindsWheatIntoFlour(GameTestHelper helper) {
        buildTower(helper);
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        helper.assertTrue(mill.addGrain(new ItemStack(Items.WHEAT, 2)) == 2, "wheat should go in");
        Item flour = flour();
        helper.succeedWhen(() -> {
            helper.assertTrue(mill.getPower() > 0, "the windmill should be turning the mill");
            helper.assertTrue(mill.getFlour().is(flour) && mill.getFlour().getCount() == 2, "the wind should grind two flour, has " + mill.getFlour());
            helper.assertTrue(mill.getGrain().isEmpty(), "the wheat should be used up");
        });
    }

    @GameTest(template = "empty")
    public static void grainMillGrindsByHand(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 3));
        helper.useBlock(MILL, player);
        helper.assertTrue(mill.getGrain().getCount() == 3 && player.getMainHandItem().isEmpty(), "the wheat should go in the hopper");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = Math.max(1, Config.MILL_HAND_TURNS.get());
        for (int i = 1; i < turns; i++) {
            helper.useBlock(MILL, player);
            helper.assertTrue(mill.getFlour().isEmpty(), "turn " + i + " of " + turns + " shouldn't grind it yet");
        }
        helper.useBlock(MILL, player);
        helper.assertTrue(mill.getFlour().is(flour()) && mill.getFlour().getCount() == 1, "the last turn should grind a flour, has " + mill.getFlour());
        helper.assertTrue(mill.getGrain().getCount() == 2, "one wheat should be used");
        helper.assertBlockProperty(MILL, GrainMillBlock.GRINDING, false);

        // An empty-handed click now takes the flour.
        helper.useBlock(MILL, player);
        helper.assertTrue(mill.getFlour().isEmpty(), "the flour should be taken");
        helper.assertTrue(player.getInventory().countItem(flour()) == 1, "the player should get the flour");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheMillAndTakeTheFlour(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MILL), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the mill");
        helper.assertTrue(handler.insertItem(GrainMillBlockEntity.GRAIN, new ItemStack(Items.WHEAT, 4), false).isEmpty(), "wheat should go in");
        helper.assertTrue(handler.insertItem(GrainMillBlockEntity.GRAIN, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(handler.insertItem(GrainMillBlockEntity.FLOUR, new ItemStack(flour()), false).getCount() == 1,
                "nothing goes in the flour tray");
        helper.assertTrue(handler.extractItem(GrainMillBlockEntity.GRAIN, 64, false).isEmpty(), "hoppers shouldn't take the grain");

        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, "a full turn's worth should grind");
        ItemStack taken = handler.extractItem(GrainMillBlockEntity.FLOUR, 64, false);
        helper.assertTrue(taken.is(flour()) && taken.getCount() == 1, "a hopper should take the flour, took " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void millGrindsHarvestCraftFlourAndMore(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        var recipes = helper.getLevel().getRecipeManager();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        helper.assertTrue(recipes.byKey(ReikosFarming.id("milling/flour")).isPresent() != foodCore,
                "this mod's flour recipe should only be there without Food Core");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("milling/flour_harvestcraft")).isPresent() == foodCore,
                "the HarvestCraft flour recipe should only be there with Food Core");

        // Bones and sugar cane grind finer than crafting.
        assertGrinds(helper, mill, new ItemStack(Items.BONE), Items.BONE_MEAL, 4);
        assertGrinds(helper, mill, new ItemStack(Items.SUGAR_CANE), Items.SUGAR, 2);
        if (foodCore) {
            // HarvestCraft's grinder takes potatoes too.
            assertGrinds(helper, mill, new ItemStack(Items.POTATO), flour(), 1);
        } else {
            helper.assertFalse(mill.canMill(new ItemStack(Items.POTATO)), "potatoes only grind with HarvestCraft 2 Food Core");
        }
        Item corn = harvestCraftItem(HarvestCraftCompat.CROPS, "cornitem");
        if (corn != Items.AIR && foodCore) {
            Item expected = foodExtended ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornmealitem") : flour();
            assertGrinds(helper, mill, new ItemStack(corn), expected, 1);
        }

        // Flour bakes into bread.
        var baked = recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(Milling.FLOUR.get())), helper.getLevel());
        helper.assertTrue(baked.isPresent() && baked.get().value().getResultItem(helper.getLevel().registryAccess()).is(Items.BREAD),
                "Flour should bake into bread");
        helper.succeed();
    }

    // --- Helpers

    /** A Grain Mill, two Mill Shafts and a Windmill facing north on top, its sails clear. */
    private static WindmillBlockEntity buildTower(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        helper.setBlock(MILL.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(MILL.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(WINDMILL);
    }

    private static void assertGrinds(GameTestHelper helper, GrainMillBlockEntity mill, ItemStack grain, Item expected, int count) {
        mill.takeAll();
        helper.assertTrue(mill.addGrain(grain) == grain.getCount(), grain + " should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, grain + " should grind");
        helper.assertTrue(mill.getFlour().is(expected) && mill.getFlour().getCount() == count,
                grain + " should grind into " + count + " " + expected + ", got " + mill.getFlour());
        mill.takeAll();
    }

    /** HarvestCraft's Flour when Food Core is there (its recipes ask for it), otherwise this mod's. */
    static Item flour() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "flouritem")
                : Milling.FLOUR.get();
    }

    static Item harvestCraftItem(String modId, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(modId, path));
    }
}
