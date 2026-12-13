package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.canning.CanningRecipe;
import io.github.reiko45.reikosfarming.canning.CanningStoveBlock;
import io.github.reiko45.reikosfarming.canning.CanningStoveBlockEntity;
import io.github.reiko45.reikosfarming.canning.CanningStoveBlockEntity.Status;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for the Canning Stove: jam, jelly (HarvestCraft's when it's there) and canned vegetables, what it needs, hoppers and pipes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CanningTests {
    private static final BlockPos STOVE = new BlockPos(2, 1, 2);

    private CanningTests() {
    }

    private static CanningStoveBlockEntity stove(GameTestHelper helper) {
        helper.setBlock(STOVE, Canning.CANNING_STOVE.get());
        return helper.getBlockEntity(STOVE);
    }

    private static void boil(CanningStoveBlockEntity stove, int ticks) {
        for (int i = 0; i < ticks; i++) {
            stove.tick();
        }
    }

    private static int countOut(CanningStoveBlockEntity stove, Item item) {
        int count = 0;
        for (int slot = CanningStoveBlockEntity.FIRST_OUTPUT; slot < CanningStoveBlockEntity.LEFTOVERS; slot++) {
            ItemStack stack = stove.getItems().getStackInSlot(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Fills the stove with everything but the fruit: a canner of water, jars, sugar and coal. */
    private static void ready(CanningStoveBlockEntity stove, int jars, int sugar) {
        ItemStackHandler items = stove.getItems();
        stove.addWater(CanningStoveBlockEntity.CAPACITY);
        if (jars > 0) {
            items.insertItem(CanningStoveBlockEntity.JARS, new ItemStack(Canning.GLASS_JAR.get(), jars), false);
        }
        if (sugar > 0) {
            items.insertItem(CanningStoveBlockEntity.SUGAR, new ItemStack(Items.SUGAR, sugar), false);
        }
        items.insertItem(CanningStoveBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false);
    }

    @GameTest(template = "empty")
    public static void stovePutsUpABatchOfBerryJam(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        ItemStackHandler items = stove.getItems();
        ready(stove, 10, 10);
        helper.assertTrue(items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.SWEET_BERRIES, 20), false).isEmpty(),
                "sweet berries go in the fruit slot");
        boil(stove, 1);
        int batch = Math.min(CanningStoveBlockEntity.batchSize(), 10);
        helper.assertTrue(stove.isCanning() && stove.canningResult().is(Canning.BERRY_JAM.get()) && stove.canningResult().getCount() == batch,
                "two berries and a sugar fill a jar of Berry Jam, " + batch + " at a time; canning " + stove.canningResult());
        helper.assertTrue(items.getStackInSlot(CanningStoveBlockEntity.FRUIT).getCount() == 20 - 2 * batch
                && items.getStackInSlot(CanningStoveBlockEntity.SUGAR).getCount() == 10 - batch
                && items.getStackInSlot(CanningStoveBlockEntity.JARS).getCount() == 10 - batch, "the batch takes its berries, sugar and jars at once");
        helper.assertTrue(stove.getWater() == CanningStoveBlockEntity.CAPACITY - batch * CanningStoveBlockEntity.waterPerJar(),
                "each jar boils away some water, has " + stove.getWater());
        helper.assertTrue(stove.isLit() && stove.getStatus() == Status.CANNING, "the coal should be burning");
        helper.assertBlockProperty(STOVE, CanningStoveBlock.LIT, true);
        boil(stove, stove.getTime() - 2);
        helper.assertTrue(countOut(stove, Canning.BERRY_JAM.get()) == 0, "the jam isn't done a tick early");
        boil(stove, 2);
        helper.assertTrue(countOut(stove, Canning.BERRY_JAM.get()) == batch, "the jars come out together, has " + countOut(stove, Canning.BERRY_JAM.get()));
        // Sneaking with an empty hand takes the jars out.
        boil(stove, stove.getTime());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        int made = countOut(stove, Canning.BERRY_JAM.get());
        helper.useBlock(STOVE, player);
        helper.assertTrue(player.getInventory().countItem(Canning.BERRY_JAM.get()) == made && countOut(stove, Canning.BERRY_JAM.get()) == 0,
                "the jam should be taken out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stoveSaysWhatItsMissing(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        ItemStackHandler items = stove.getItems();
        helper.assertFalse(CanningStoveBlockEntity.isIngredient(helper.getLevel(), new ItemStack(Items.DIRT)), "dirt isn't put up");
        helper.assertTrue(items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.DIRT), false).getCount() == 1,
                "so it doesn't go in");
        helper.assertTrue(items.insertItem(CanningStoveBlockEntity.JARS, new ItemStack(Items.GLASS_BOTTLE), false).getCount() == 1,
                "only Glass Jars go in the jar slot");
        items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.SWEET_BERRIES, 1), false);
        boil(stove, 1);
        helper.assertTrue(stove.getStatus() == Status.NOT_ENOUGH, "one berry isn't enough for a jar: " + stove.getStatus());
        items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.SWEET_BERRIES, 3), false);
        boil(stove, 1);
        helper.assertTrue(stove.getStatus() == Status.NO_SWEETENER, "jam needs sugar: " + stove.getStatus());
        items.insertItem(CanningStoveBlockEntity.SUGAR, new ItemStack(Items.SUGAR, 2), false);
        boil(stove, 1);
        helper.assertTrue(stove.getStatus() == Status.NO_JARS, "then jars: " + stove.getStatus());
        items.insertItem(CanningStoveBlockEntity.JARS, new ItemStack(Canning.GLASS_JAR.get(), 2), false);
        boil(stove, 1);
        if (CanningStoveBlockEntity.waterPerJar() > 0) {
            helper.assertTrue(stove.getStatus() == Status.NO_WATER, "then water: " + stove.getStatus());
            stove.addWater(CanningStoveBlockEntity.BOTTLE);
            boil(stove, 1);
        }
        helper.assertTrue(stove.getStatus() == Status.NO_FUEL && !stove.isCanning(), "then a fire: " + stove.getStatus());
        helper.assertTrue(stove.shownItem().is(Canning.BERRY_JAM.get()), "it says what it would put up, " + stove.shownItem());
        items.insertItem(CanningStoveBlockEntity.FUEL, new ItemStack(Items.OAK_PLANKS), false);
        boil(stove, 1);
        helper.assertTrue(stove.isCanning() && stove.getStatus() == Status.CANNING, "with everything, it cans: " + stove.getStatus());
        int expected = Math.min(2, Math.min(CanningStoveBlockEntity.batchSize(),
                CanningStoveBlockEntity.waterPerJar() > 0 ? CanningStoveBlockEntity.BOTTLE / CanningStoveBlockEntity.waterPerJar() : 2));
        helper.assertTrue(stove.canningResult().getCount() == expected, "as many jars as there's everything for: " + stove.canningResult());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vegetablesAndMushroomsAreCannedWithoutSugar(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        ItemStackHandler items = stove.getItems();
        ready(stove, 16, 5);
        items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.CARROT, 4), false);
        boil(stove, 1);
        int jars = Math.min(2, CanningStoveBlockEntity.batchSize());
        helper.assertTrue(stove.canningResult().is(Canning.CANNED_VEGETABLES.get()) && stove.canningResult().getCount() == jars,
                "two carrots fill a jar of Canned Vegetables, canning " + stove.canningResult());
        helper.assertTrue(items.getStackInSlot(CanningStoveBlockEntity.SUGAR).getCount() == 5, "vegetables take no sugar");
        boil(stove, stove.getTime());
        helper.assertTrue(countOut(stove, Canning.CANNED_VEGETABLES.get()) == jars, "and come out canned");
        items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.BROWN_MUSHROOM, 2), false);
        boil(stove, 1);
        helper.assertTrue(stove.canningResult().is(Canning.CANNED_MUSHROOMS.get()), "mushrooms are canned too, canning " + stove.canningResult());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void applesMakeFruitJamAndPumpkinsPumpkinButter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack sugar = new ItemStack(Items.SUGAR);
        CanningRecipe apples = CanningStoveBlockEntity.recipeFor(level, new ItemStack(Items.APPLE, 2), sugar);
        helper.assertTrue(apples != null && apples.result().is(Canning.FRUIT_JAM.get()), "apples and sugar make Fruit Jam");
        CanningRecipe melon = CanningStoveBlockEntity.recipeFor(level, new ItemStack(Items.MELON_SLICE, 2), sugar);
        helper.assertTrue(melon != null && melon.result().is(Canning.FRUIT_JAM.get()), "so does melon");
        CanningRecipe glow = CanningStoveBlockEntity.recipeFor(level, new ItemStack(Items.GLOW_BERRIES, 2), sugar);
        helper.assertTrue(glow != null && glow.result().is(Canning.BERRY_JAM.get()), "berries make Berry Jam, not Fruit Jam");
        CanningRecipe pumpkin = CanningStoveBlockEntity.recipeFor(level, new ItemStack(Items.PUMPKIN), new ItemStack(Items.HONEY_BOTTLE));
        helper.assertTrue(pumpkin != null && pumpkin.result().is(Canning.PUMPKIN_BUTTER.get()) && pumpkin.jars() == 2,
                "a pumpkin and honey make two jars of Pumpkin Butter");
        CanningRecipe unsweetened = CanningStoveBlockEntity.recipeFor(level, new ItemStack(Items.APPLE, 2), ItemStack.EMPTY);
        helper.assertTrue(unsweetened != null && unsweetened.needsSweetener(), "apples with no sugar still find the jam recipe, to ask for sugar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void honeySweetensJamAndLeavesItsBottle(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        ItemStackHandler items = stove.getItems();
        ready(stove, 4, 0);
        items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.SWEET_BERRIES, 2), false);
        helper.assertTrue(items.insertItem(CanningStoveBlockEntity.SUGAR, new ItemStack(Items.HONEY_BOTTLE, 3), false).isEmpty(),
                "honey goes in the sugar slot");
        boil(stove, 1);
        helper.assertTrue(stove.canningResult().is(Canning.BERRY_JAM.get()) && stove.canningResult().getCount() == 1, "honey sweetens jam");
        boil(stove, stove.getTime());
        ItemStack bottles = items.getStackInSlot(CanningStoveBlockEntity.LEFTOVERS);
        helper.assertTrue(bottles.is(Items.GLASS_BOTTLE) && bottles.getCount() == 1, "the honey bottle comes back empty, has " + bottles);
        helper.succeed();
    }

    /** The juice whose jelly the stove makes: HarvestCraft's when Food Extended is there, otherwise the Wine Press's. */
    @GameTest(template = "empty")
    public static void juiceAndSugarSetIntoJelly(GameTestHelper helper) {
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        Item juice = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejuiceitem") : Vineyard.GRAPE_JUICE.get();
        Item jelly = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejellyitem") : Canning.GRAPE_JELLY.get();
        CanningStoveBlockEntity stove = stove(helper);
        ItemStackHandler items = stove.getItems();
        ready(stove, 8, 4);
        helper.assertTrue(items.insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(juice, 2), false).isEmpty(), "grape juice goes in");
        boil(stove, 1);
        int jars = Math.min(4, CanningStoveBlockEntity.batchSize() / 2 * 2);
        helper.assertTrue(stove.canningResult().is(jelly) && stove.canningResult().getCount() == jars,
                "a juice and a sugar set into two jars of " + BuiltInRegistries.ITEM.getKey(jelly) + ", canning " + stove.canningResult());
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            CanningRecipe apple = CanningStoveBlockEntity.recipeFor(helper.getLevel(),
                    new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applejuiceitem")), new ItemStack(Items.SUGAR));
            helper.assertTrue(apple != null && apple.result().is(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applejellyitem")),
                    "HarvestCraft's apple juice sets into its own Apple Jelly");
        }
        helper.succeed();
    }

    /** Every jelly there is (in c:jellies) is made on the stove, HarvestCraft's fifty of them or this mod's two. */
    @GameTest(template = "empty")
    public static void everyJellyHasAStoveRecipe(GameTestHelper helper) {
        Set<Item> made = new HashSet<>();
        for (RecipeHolder<CanningRecipe> holder : helper.getLevel().getRecipeManager().getAllRecipesFor(Canning.CANNING_TYPE.get())) {
            made.add(holder.value().result().getItem());
        }
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        int jellies = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(Canning.C_JELLIES)) {
            Item jelly = holder.value();
            if (foodExtended && Canning.JELLIES.stream().anyMatch(ours -> ours.get() == jelly)) {
                continue; // Food Extended's grape jellies take over from ours.
            }
            jellies++;
            helper.assertTrue(made.contains(jelly), BuiltInRegistries.ITEM.getKey(jelly) + " should be made on the Canning Stove");
        }
        helper.assertTrue(made.contains(Canning.GRAPE_JELLY.get()) != foodExtended,
                "this mod's Grape Jelly is made only without HarvestCraft's Food Extended");
        int expected = (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE) ? 5 : 0) + (foodExtended ? 45 : 2);
        helper.assertTrue(jellies >= expected, "expected at least " + expected + " jellies, found " + jellies);
        for (Item ours : List.of(Canning.BERRY_JAM.get(), Canning.FRUIT_JAM.get(), Canning.PUMPKIN_BUTTER.get(),
                Canning.CANNED_VEGETABLES.get(), Canning.CANNED_MUSHROOMS.get())) {
            helper.assertTrue(made.contains(ours), BuiltInRegistries.ITEM.getKey(ours) + " should always be made");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eatingJamGivesTheJarBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(4);
        ItemStack jam = new ItemStack(Canning.BERRY_JAM.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, jam);
        ItemStack left = jam.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Canning.BERRY_JAM.get()) && left.getCount() == 1, "one jar is eaten, has " + left);
        helper.assertTrue(player.getInventory().countItem(Canning.GLASS_JAR.get()) == 1, "and its jar comes back");
        helper.assertTrue(player.getFoodData().getFoodLevel() > 4, "jam is filling");
        ItemStack remainder = Canning.BERRY_JAM.get().getCraftingRemainingItem(new ItemStack(Canning.BERRY_JAM.get()));
        helper.assertTrue(remainder.is(Canning.GLASS_JAR.get()), "crafting with jam gives the jar back too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bucketsFillTheCannerAndPipesTopItUp(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(STOVE, player);
        helper.assertTrue(stove.getWater() == CanningStoveBlockEntity.CAPACITY, "a bucket fills the canner, has " + stove.getWater());
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "and the bucket comes back empty");
        // Pipes and tanks pour in through the stove's fluid handler.
        BlockPos other = STOVE.east(2);
        helper.setBlock(other, Canning.CANNING_STOVE.get());
        CanningStoveBlockEntity second = helper.getBlockEntity(other);
        IFluidHandler fluids = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(other), Direction.NORTH);
        helper.assertTrue(fluids != null, "pipes should reach the canner");
        int filled = fluids.fill(new FluidStack(Fluids.WATER, 1500), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled == CanningStoveBlockEntity.CAPACITY && second.getWater() == CanningStoveBlockEntity.CAPACITY,
                "a pipe fills it to a bucket, filled " + filled);
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.LAVA, 100), IFluidHandler.FluidAction.EXECUTE) == 0, "only water goes in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheStoveAndTakeTheJars(GameTestHelper helper) {
        CanningStoveBlockEntity stove = stove(helper);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(STOVE);
        IItemHandler above = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.UP);
        IItemHandler side = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.EAST);
        IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.DOWN);
        helper.assertTrue(above != null && side != null && below != null, "hoppers should reach the stove");
        helper.assertTrue(insert(above, new ItemStack(Items.SWEET_BERRIES, 4)).isEmpty(), "berries go in from above");
        helper.assertTrue(insert(above, new ItemStack(Items.SUGAR, 2)).isEmpty(), "and sugar");
        helper.assertTrue(insert(above, new ItemStack(Canning.GLASS_JAR.get(), 2)).getCount() == 2, "but not jars");
        helper.assertTrue(insert(side, new ItemStack(Canning.GLASS_JAR.get(), 2)).isEmpty(), "jars go in from the side");
        helper.assertTrue(insert(side, new ItemStack(Items.COAL)).isEmpty(), "and fuel");
        stove.addWater(CanningStoveBlockEntity.CAPACITY);
        for (int slot = 0; slot < below.getSlots(); slot++) {
            helper.assertTrue(below.extractItem(slot, 64, true).isEmpty(), "nothing but finished jars comes out below");
        }
        boil(stove, 1);
        boil(stove, stove.getTime());
        int taken = 0;
        for (int slot = 0; slot < below.getSlots(); slot++) {
            ItemStack out = below.extractItem(slot, 64, false);
            if (out.is(Canning.BERRY_JAM.get())) {
                taken += out.getCount();
            }
        }
        helper.assertTrue(taken == Math.min(2, CanningStoveBlockEntity.batchSize()), "the jam comes out below, took " + taken);
        helper.succeed();
    }

    private static ItemStack insert(IItemHandler handler, ItemStack stack) {
        ItemStack left = stack;
        for (int slot = 0; slot < handler.getSlots() && !left.isEmpty(); slot++) {
            left = handler.insertItem(slot, left, false);
        }
        return left;
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void jarsGoInTheNearestFarmersLedger(GameTestHelper helper) {
        if (!FarmLedger.enabled() || Config.FARM_LEDGER_RANGE.get() < 4) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        FakePlayer farmer = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "canning-farmer"));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        farmer.moveTo(at.x, at.y, at.z);
        FarmLedger.of(farmer).clear();
        level.players().add(farmer);
        try {
            CanningStoveBlockEntity stove = stove(helper);
            ready(stove, 4, 4);
            stove.getItems().insertItem(CanningStoveBlockEntity.FRUIT, new ItemStack(Items.CARROT, 2), false);
            boil(stove, 1);
            boil(stove, stove.getTime());
        } finally {
            level.players().remove(farmer);
        }
        LedgerData ledger = FarmLedger.of(farmer);
        helper.assertTrue(ledger.total(LedgerData.Kind.PANTRY, BuiltInRegistries.ITEM.getKey(Canning.CANNED_VEGETABLES.get())) == 1,
                "the jar should be written down as put up");
        helper.succeed();
    }
}
