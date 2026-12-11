package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.drying.DryingRecipe;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Drying Rack, its recipes and the dried goods. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DryingRackTests {
    private static final BlockPos RACK = new BlockPos(2, 1, 2);

    private DryingRackTests() {
    }

    @GameTest(template = "empty")
    public static void fruitDriesIntoDriedFruit(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        helper.assertTrue(rack.place(new ItemStack(Items.APPLE)), "an apple should go on the rack");
        int time = dryingTime(helper, rack, new ItemStack(Items.APPLE));
        int speed = DryingRackBlockEntity.speed(helper.getLevel(), helper.absolutePos(RACK));
        helper.assertTrue(speed >= 1, "a rack under a roof should dry, speed " + speed);

        rack.dry(time / speed - DryingRackBlockEntity.STEP);
        helper.assertTrue(rack.items().get(0).is(Items.APPLE) && rack.isDrying(0), "the apple should still be drying");
        helper.assertTrue(rack.takeDried().isEmpty(), "nothing has dried yet, so nothing comes off");

        rack.dry(DryingRackBlockEntity.STEP);
        helper.assertTrue(rack.items().get(0).is(Drying.DRIED_FRUIT.get()) && rack.isDried(0), "the apple should be Dried Fruit now");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void grainHerbsAndKelpDry(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        assertDriesInto(helper, rack, Items.WHEAT, Drying.DRIED_GRAIN.get());
        assertDriesInto(helper, rack, Items.DANDELION, Drying.DRIED_HERBS.get());
        assertDriesInto(helper, rack, Items.KELP, Items.DRIED_KELP);
        assertDriesInto(helper, rack, Items.SWEET_BERRIES, Drying.DRIED_FRUIT.get());
        helper.assertFalse(rack.canDry(new ItemStack(Items.DIRT)), "dirt doesn't dry");
        helper.assertFalse(rack.canDry(new ItemStack(Drying.DRIED_FRUIT.get())), "Dried Fruit doesn't dry again");
        helper.assertFalse(rack.place(new ItemStack(Items.STONE)), "stone shouldn't go on the rack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rackHoldsFourAndTakesDriedGoodsOff(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        for (int i = 0; i < DryingRackBlockEntity.SLOTS; i++) {
            helper.assertTrue(rack.place(new ItemStack(i == 0 ? Items.DANDELION : Items.APPLE)), "spot " + i + " should take one");
        }
        helper.assertFalse(rack.place(new ItemStack(Items.APPLE)), "a fifth item shouldn't fit");

        // Herbs dry faster than fruit: after the dandelion's time, only it is done.
        int herbTime = dryingTime(helper, rack, new ItemStack(Items.DANDELION));
        helper.assertTrue(herbTime < dryingTime(helper, rack, new ItemStack(Items.APPLE)), "herbs should dry faster than fruit");
        rack.dry(herbTime / DryingRackBlockEntity.speed(helper.getLevel(), helper.absolutePos(RACK)));
        List<ItemStack> dried = rack.takeDried();
        helper.assertTrue(dried.size() == 1 && dried.getFirst().is(Drying.DRIED_HERBS.get()),
                "only the Dried Herbs should come off, got " + dried);

        List<ItemStack> all = rack.takeAll();
        helper.assertTrue(rack.freeSlot() == 0 && rack.dryingCount() == 0, "taking everything should empty the rack");
        helper.assertTrue(dried.size() + all.size() == DryingRackBlockEntity.SLOTS, "all four should come back, dried or not");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickLaysOnAndTakesOff(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 3));
        helper.useBlock(RACK, player);
        helper.useBlock(RACK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "two clicks should lay two apples on the rack");
        helper.assertTrue(rack.dryingCount() == 2, "two should be drying, " + rack.dryingCount());

        rack.dry(dryingTime(helper, rack, new ItemStack(Items.APPLE)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(RACK, player);
        helper.assertTrue(player.getInventory().countItem(Drying.DRIED_FRUIT.get()) == 2, "an empty hand should take the Dried Fruit");
        helper.assertTrue(rack.freeSlot() == 0, "the rack should be empty again");

        // Sneaking with an empty hand takes off what is still drying too. (The Dried Fruit went into the
        // empty main hand, and sneaking with something in hand skips the block, as in vanilla.)
        player.getInventory().clearContent();
        helper.assertTrue(rack.place(new ItemStack(Items.WHEAT)), "wheat should go on the rack");
        player.setShiftKeyDown(true);
        helper.useBlock(RACK, player);
        helper.assertTrue(rack.dryingCount() == 0, "sneaking should take the wheat off, " + rack.dryingCount() + " still drying");
        helper.assertTrue(player.getInventory().countItem(Items.WHEAT) == 1, "sneaking should give the wheat back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersLayThingsOnAndTakeDriedGoodsOff(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(RACK), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the rack");
        ItemStack rest = handler.insertItem(0, new ItemStack(Items.APPLE, 5), false);
        helper.assertTrue(rest.getCount() == 4 && rack.items().get(0).is(Items.APPLE), "one apple per spot should go in");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't go in");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper shouldn't take the apple before it dries");

        rack.dry(dryingTime(helper, rack, new ItemStack(Items.APPLE)));
        ItemStack out = handler.extractItem(0, 1, false);
        helper.assertTrue(out.is(Drying.DRIED_FRUIT.get()), "a hopper should take the Dried Fruit off, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heatBelowSpeedsDrying(GameTestHelper helper) {
        placeRack(helper);
        ServerLevel level = helper.getLevel();
        BlockPos rack = helper.absolutePos(RACK);
        int plain = DryingRackBlockEntity.speed(level, rack);

        helper.setBlock(RACK.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.assertTrue(DryingRackBlockEntity.speed(level, rack) == plain + 1, "a lit campfire below should add one to the speed");
        helper.setBlock(RACK.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertTrue(DryingRackBlockEntity.speed(level, rack) == plain, "a campfire that's out shouldn't help");
        helper.setBlock(RACK.below(), Blocks.AIR);
        helper.setBlock(RACK.below(2), Blocks.MAGMA_BLOCK);
        helper.assertTrue(DryingRackBlockEntity.speed(level, rack) == plain + 1, "magma two blocks down should help too");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void rainStopsDryingUnderOpenSky(GameTestHelper helper) {
        placeRack(helper);
        BlockPos coveredPos = new BlockPos(0, 1, 0);
        helper.setBlock(coveredPos, Drying.DRYING_RACK.get());
        helper.setBlock(coveredPos.above(), Blocks.STONE);
        ServerLevel level = helper.getLevel();
        BlockPos open = helper.absolutePos(RACK);
        BlockPos covered = helper.absolutePos(coveredPos);
        helper.assertTrue(DryingRackBlockEntity.speed(level, open) > 0, "a rack should dry in clear weather");

        // Rain only for the length of this check, so other tests running now never see it.
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        int clearTime = weather.getClearWeatherTime();
        int rainTime = weather.getRainTime();
        boolean raining = weather.isRaining();
        boolean thundering = weather.isThundering();
        float rainLevel = level.getRainLevel(1.0F);
        int openSpeed;
        int coveredSpeed;
        try {
            level.setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(1.0F);
            openSpeed = DryingRackBlockEntity.speed(level, open);
            coveredSpeed = DryingRackBlockEntity.speed(level, covered);
        } finally {
            level.setWeatherParameters(clearTime, rainTime, raining, thundering);
            level.setRainLevel(rainLevel);
        }
        helper.assertTrue(openSpeed == 0, "rain falling on a rack should stop it drying");
        helper.assertTrue(coveredSpeed > 0, "a rack with a roof over it should go on drying in the rain");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void qualityProduceDriesLikePlain(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        ItemStack gold = CropQuality.withQuality(new ItemStack(Items.APPLE), Quality.GOLD);
        helper.assertTrue(rack.place(gold), "a gold apple should go on the rack");
        rack.dry(dryingTime(helper, rack, gold));
        helper.assertTrue(rack.items().get(0).is(Drying.DRIED_FRUIT.get()), "a gold apple should dry into Dried Fruit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheRackDropsWhatIsOnIt(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        rack.place(new ItemStack(Items.APPLE));
        rack.place(new ItemStack(Items.WHEAT));
        helper.getLevel().destroyBlock(helper.absolutePos(RACK), true);
        helper.assertItemEntityPresent(Items.APPLE, RACK, 2.0);
        helper.assertItemEntityPresent(Items.WHEAT, RACK, 2.0);
        helper.assertItemEntityPresent(Drying.DRYING_RACK_ITEM.get(), RACK, 2.0);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void driedGoodsMakeGranolaAndTea(GameTestHelper helper) {
        // The recipes are only data, so check they load: Granola Bars always, and one of the two Herbal Tea recipes.
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertTrue(recipes.byKey(ReikosFarming.id("granola_bar")).isPresent(), "the Granola Bar recipe should load");
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        helper.assertTrue(recipes.byKey(ReikosFarming.id(foodCore ? "cooking/herbal_tea_harvestcraft" : "cooking/herbal_tea")).isPresent(),
                "the Herbal Tea recipe for this setup should load");
        helper.assertFalse(recipes.byKey(ReikosFarming.id(foodCore ? "cooking/herbal_tea" : "cooking/herbal_tea_harvestcraft")).isPresent(),
                "only one Herbal Tea recipe should load");
        helper.assertTrue(recipes.getAllRecipesFor(Drying.DRYING_TYPE.get()).stream().allMatch(holder -> holder.value().isSpecial()),
                "drying recipes should stay out of the recipe book");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestCraftGrapesMeatAndFruitDry(GameTestHelper helper) {
        DryingRackBlockEntity rack = placeRack(helper);
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Item grape = item(HarvestCraftCompat.CROPS, "grapeitem");
            Item expected = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                    ? item(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem") : Drying.DRIED_FRUIT.get();
            assertDriesInto(helper, rack, grape, expected);
            assertDriesInto(helper, rack, item(HarvestCraftCompat.CROPS, "strawberryitem"), Drying.DRIED_FRUIT.get());
            assertDriesInto(helper, rack, item(HarvestCraftCompat.CROPS, "riceitem"), Drying.DRIED_GRAIN.get());
            assertDriesInto(helper, rack, item(HarvestCraftCompat.CROPS, "spiceleafitem"), Drying.DRIED_HERBS.get());
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            assertDriesInto(helper, rack, item(HarvestCraftCompat.TREES, "cherryitem"), Drying.DRIED_FRUIT.get());
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            assertDriesInto(helper, rack, Items.BEEF, item(HarvestCraftCompat.FOOD_CORE, "beefjerkyitem"));
            assertDriesInto(helper, rack, Items.COD, item(HarvestCraftCompat.FOOD_CORE, "fishjerkyitem"));
        } else {
            helper.assertFalse(rack.canDry(new ItemStack(Items.BEEF)), "without HarvestCraft there's no jerky to dry beef into");
        }
        helper.succeed();
    }

    // --- Helpers

    private static DryingRackBlockEntity placeRack(GameTestHelper helper) {
        helper.setBlock(RACK, Drying.DRYING_RACK.get());
        return helper.getBlockEntity(RACK);
    }

    private static int dryingTime(GameTestHelper helper, DryingRackBlockEntity rack, ItemStack stack) {
        var recipe = rack.recipeFor(stack);
        helper.assertTrue(recipe.isPresent(), stack + " should have a drying recipe");
        DryingRecipe drying = recipe.get().value();
        return drying.getCookingTime();
    }

    /** Lays {@code input} on an empty rack, dries it all the way and checks what it became, then clears the rack. */
    private static void assertDriesInto(GameTestHelper helper, DryingRackBlockEntity rack, Item input, Item expected) {
        rack.takeAll();
        ItemStack stack = new ItemStack(input);
        helper.assertTrue(rack.place(stack), BuiltInRegistries.ITEM.getKey(input) + " should go on the rack");
        rack.dry(dryingTime(helper, rack, stack));
        ItemStack dried = rack.items().get(0);
        helper.assertTrue(dried.is(expected), BuiltInRegistries.ITEM.getKey(input) + " should dry into "
                + BuiltInRegistries.ITEM.getKey(expected) + ", got " + dried);
        rack.takeAll();
    }

    private static Item item(String modId, String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(modId, name));
    }
}
