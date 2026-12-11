package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.ButterChurnBlock;
import io.github.reiko45.reikosfarming.dairy.ButterChurnBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlock;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.MilkMachineBlockEntity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Butter Churn, the Cheese Press, and cheese wheels ageing and being cut. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DairyTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private DairyTests() {
    }

    // --- Butter Churn

    @GameTest(template = "empty")
    public static void churningMilkMakesTwoButter(GameTestHelper helper) {
        ButterChurnBlockEntity churn = placeChurn(helper);
        helper.assertTrue(churn.pour(new ItemStack(Items.MILK_BUCKET)).map(left -> left.is(Items.BUCKET)).orElse(false),
                "pouring a milk bucket in should leave its bucket");
        int needed = churn.plungesNeeded();
        helper.assertTrue(needed == 8, "a bucket of milk should take 8 plunges, not " + needed);
        for (int i = 1; i < needed; i++) {
            helper.assertTrue(churn.plunge() == ButterChurnBlockEntity.Result.CHURNING, "plunge " + i + " shouldn't finish it");
        }
        helper.assertTrue(churn.output().isEmpty(), "no butter before the last plunge");
        helper.assertTrue(churn.plunge() == ButterChurnBlockEntity.Result.CHURNED, "the eighth plunge should make butter");
        helper.assertTrue(churn.output().is(butter()) && churn.output().getCount() == 2,
                "a bucket of milk should make 2 " + BuiltInRegistries.ITEM.getKey(butter()) + ", got " + churn.output());
        helper.assertTrue(churn.milkCount() == 0, "the milk should be used up");
        helper.assertTrue(churn.plunge() == ButterChurnBlockEntity.Result.NO_MILK, "with no milk, plunging does nothing");
        helper.assertFalse(churn.accepts(new ItemStack(Items.WATER_BUCKET)), "water doesn't churn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickPoursAndChurns(GameTestHelper helper) {
        ButterChurnBlockEntity churn = placeChurn(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the player should get the empty bucket back");
        helper.assertTrue(churn.milkCount() == 1, "the milk should be in the churn");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        boolean plunged = helper.getBlockState(SPOT).getValue(ButterChurnBlock.PLUNGED);
        helper.useBlock(SPOT, player);
        helper.assertTrue(helper.getBlockState(SPOT).getValue(ButterChurnBlock.PLUNGED) != plunged, "a plunge should move the dasher");
        for (int i = 1; i < churn.plungesNeeded(); i++) {
            helper.useBlock(SPOT, player);
        }
        helper.assertTrue(player.getInventory().countItem(butter()) == 2, "the butter should go to whoever churned it");
        helper.assertTrue(churn.output().isEmpty(), "nothing should be left in the churn");

        // The butter landed in the churning hand; holding it still churns.
        helper.assertTrue(player.getMainHandItem().is(butter()), "the butter should be in hand for this check");
        churn.pour(new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(SPOT, player);
        helper.assertTrue(churn.plunges() == 1, "a hand holding butter should churn like an empty one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstonePulsesChurn(GameTestHelper helper) {
        ButterChurnBlockEntity churn = placeChurn(helper);
        churn.pour(new ItemStack(Items.MILK_BUCKET));
        BlockPos power = SPOT.east();
        for (int pulse = 1; pulse <= 3; pulse++) {
            helper.setBlock(power, Blocks.REDSTONE_BLOCK);
            helper.assertTrue(churn.plunges() == pulse, "pulse " + pulse + " should plunge once, plunges " + churn.plunges());
            helper.setBlock(power, Blocks.AIR);
        }
        helper.assertTrue(churn.plunges() == 3, "turning the power off shouldn't plunge");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void churnHoldsFourAndHoppersWork(GameTestHelper helper) {
        ButterChurnBlockEntity churn = placeChurn(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SPOT), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the churn");
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            ItemStack rest = handler.insertItem(0, new ItemStack(Items.MILK_BUCKET), false);
            helper.assertTrue(rest.isEmpty(), "milk bucket " + (i + 1) + " should go in");
        }
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.MILK_BUCKET), false).getCount() == 1, "a fifth bucket shouldn't fit");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't go in");
        ItemStack empties = handler.extractItem(2, 64, false);
        helper.assertTrue(empties.is(Items.BUCKET) && empties.getCount() == MilkMachineBlockEntity.CAPACITY,
                "the empty buckets should wait for a hopper, got " + empties);

        for (int i = 0; i < 8; i++) {
            churn.plunge();
        }
        helper.assertTrue(handler.extractItem(1, 64, true).getCount() == 2, "a hopper should see the butter");
        ItemStack out = handler.extractItem(1, 64, false);
        helper.assertTrue(out.is(butter()) && out.getCount() == 2, "a hopper should take the butter out, got " + out);
        helper.assertTrue(churn.milkCount() == MilkMachineBlockEntity.CAPACITY - 1, "three buckets should be left to churn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheChurnSpillsItsMilk(GameTestHelper helper) {
        ButterChurnBlockEntity churn = placeChurn(helper);
        churn.pour(new ItemStack(Items.MILK_BUCKET));
        helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true);
        helper.assertItemEntityPresent(Items.MILK_BUCKET, SPOT, 2.0);
        helper.assertItemEntityPresent(Dairy.BUTTER_CHURN_ITEM.get(), SPOT, 2.0);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    // --- Cheese Press

    @GameTest(template = "empty")
    public static void pressTurnsFourBucketsIntoAWheel(GameTestHelper helper) {
        CheesePressBlockEntity press = placePress(helper);
        for (int i = 1; i <= MilkMachineBlockEntity.CAPACITY; i++) {
            helper.assertFalse(press.isPressing(), "it shouldn't press with only " + (i - 1) + " buckets");
            helper.assertTrue(press.pour(new ItemStack(Items.MILK_BUCKET)).isPresent(), "bucket " + i + " should go in");
            helper.assertTrue(stage(helper) == (i < MilkMachineBlockEntity.CAPACITY ? CheesePressBlock.Stage.FILLING : CheesePressBlock.Stage.PRESSING),
                    "after bucket " + i + " the mould should show " + stage(helper));
        }
        helper.assertTrue(press.pour(new ItemStack(Items.MILK_BUCKET)).isEmpty(), "a fifth bucket shouldn't fit");
        helper.assertTrue(press.isPressing(), "four buckets should start the press");

        press.press(CheesePressBlockEntity.pressTime() - 1);
        helper.assertTrue(press.output().isEmpty(), "the wheel shouldn't be done a tick early");
        press.press(1);
        helper.assertTrue(press.output().is(Dairy.CHEESE_WHEEL_ITEM.get()), "the press should make a Cheese Wheel, got " + press.output());
        helper.assertTrue(press.milkCount() == 0, "the milk should be used up");
        helper.assertTrue(stage(helper) == CheesePressBlock.Stage.READY, "the mould should show the wheel");

        helper.assertTrue(press.takeOutput().is(Dairy.CHEESE_WHEEL_ITEM.get()), "the wheel should come out");
        helper.assertTrue(stage(helper) == CheesePressBlock.Stage.EMPTY, "the mould should be empty again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressWaitsForTheWheelToBeTaken(GameTestHelper helper) {
        CheesePressBlockEntity press = placePress(helper);
        fillPress(press);
        press.press(CheesePressBlockEntity.pressTime());
        fillPress(press);
        helper.assertTrue(press.isBlocked(), "a waiting wheel should hold up the next one");
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.output().getCount() == 1 && press.milkCount() == MilkMachineBlockEntity.CAPACITY,
                "the second wheel shouldn't be pressed while the first waits");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getInventory().countItem(Dairy.CHEESE_WHEEL_ITEM.get()) == 1, "an empty hand should take the wheel out");
        press.press(CheesePressBlockEntity.pressTime());
        helper.assertTrue(press.output().is(Dairy.CHEESE_WHEEL_ITEM.get()), "the second wheel should be pressed once the first is out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickPoursMilkIntoThePress(GameTestHelper helper) {
        CheesePressBlockEntity press = placePress(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the player should get the empty bucket back");
        helper.assertTrue(press.milkCount() == 1, "the milk should be in the mould");
        // An empty hand only says how it's going.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertTrue(press.milkCount() == 1 && player.getInventory().isEmpty(), "an empty hand shouldn't take the milk");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillThePressAndTakeTheWheel(GameTestHelper helper) {
        CheesePressBlockEntity press = placePress(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SPOT), Direction.DOWN);
        helper.assertTrue(handler != null, "hoppers should reach the press");
        for (int i = 0; i < MilkMachineBlockEntity.CAPACITY; i++) {
            helper.assertTrue(handler.insertItem(0, new ItemStack(Items.MILK_BUCKET), false).isEmpty(), "a hopper should pour milk in");
        }
        press.press(CheesePressBlockEntity.pressTime());
        ItemStack wheel = handler.extractItem(1, 1, false);
        helper.assertTrue(wheel.is(Dairy.CHEESE_WHEEL_ITEM.get()), "a hopper should take the wheel out, got " + wheel);
        helper.assertTrue(handler.extractItem(2, 64, false).getCount() == MilkMachineBlockEntity.CAPACITY, "and the empty buckets");
        helper.succeed();
    }

    // --- Cheese wheels

    @GameTest(template = "empty")
    public static void freshWheelAgesIntoAnAgedWheel(GameTestHelper helper) {
        BlockState fresh = Dairy.CHEESE_WHEEL.get().defaultBlockState();
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, fresh);
        for (int stage = 1; stage <= CheeseWheelBlock.MAX_AGE; stage++) {
            CheeseWheelBlock.age(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
            helper.assertBlockProperty(SPOT, CheeseWheelBlock.AGE, stage);
        }
        CheeseWheelBlock.age(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
        helper.assertBlockPresent(Dairy.AGED_CHEESE_WHEEL.get(), SPOT);
        helper.assertBlockProperty(SPOT, AgedCheeseWheelBlock.CUT, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beeswaxSealsAWheel(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Dairy.CHEESE_WHEEL.get());
        double plain = CheeseWheelBlock.agingChance(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BeeProducts.BEESWAX.get(), 2));
        helper.useBlock(SPOT, player);
        helper.assertBlockProperty(SPOT, CheeseWheelBlock.WAXED, true);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "waxing should use one Beeswax");
        double waxed = CheeseWheelBlock.agingChance(helper.getLevel(), helper.absolutePos(SPOT), helper.getBlockState(SPOT));
        helper.assertTrue(waxed == Math.min(1.0, plain * 2), "wax should double the chance to age: " + plain + " -> " + waxed);

        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a waxed wheel shouldn't take more wax");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wheelsAgeFasterInADarkCellar(GameTestHelper helper) {
        BlockPos cellar = new BlockPos(1, 1, 1);
        BlockPos lit = new BlockPos(3, 1, 3);
        for (Direction side : Direction.values()) {
            helper.setBlock(cellar.relative(side), Blocks.STONE);
        }
        helper.setBlock(lit.below(), Blocks.STONE);
        helper.setBlock(cellar, Dairy.CHEESE_WHEEL.get());
        helper.setBlock(lit, Dairy.CHEESE_WHEEL.get());
        helper.setBlock(lit.east(), Blocks.GLOWSTONE);
        double base = Config.CHEESE_AGING_CHANCE.get();
        helper.succeedWhen(() -> {
            helper.assertTrue(CheeseWheelBlock.isInCellar(helper.getLevel(), helper.absolutePos(cellar)), "waiting for the cellar to go dark");
            helper.assertFalse(CheeseWheelBlock.isInCellar(helper.getLevel(), helper.absolutePos(lit)), "a wheel by glowstone isn't in a cellar");
            double inCellar = CheeseWheelBlock.agingChance(helper.getLevel(), helper.absolutePos(cellar), helper.getBlockState(cellar));
            double inLight = CheeseWheelBlock.agingChance(helper.getLevel(), helper.absolutePos(lit), helper.getBlockState(lit));
            helper.assertTrue(inLight == base, "in the light it should age at the base chance, got " + inLight);
            helper.assertTrue(inCellar == Math.min(1.0, base * 2), "in a cellar it should age twice as fast, got " + inCellar);
        });
    }

    @GameTest(template = "empty")
    public static void agedWheelCutsIntoFourSlices(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Dairy.AGED_CHEESE_WHEEL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int slice = 1; slice <= AgedCheeseWheelBlock.SLICES; slice++) {
            // The slices land in the empty hand, and a hand holding slices goes on cutting.
            helper.useBlock(SPOT, player);
            helper.assertTrue(player.getInventory().countItem(Dairy.AGED_CHEESE.get()) == slice, "click " + slice + " should cut a slice");
            if (slice < AgedCheeseWheelBlock.SLICES) {
                helper.assertBlockProperty(SPOT, AgedCheeseWheelBlock.CUT, slice);
            }
        }
        helper.assertBlockPresent(Blocks.AIR, SPOT);
        helper.assertTrue(Dairy.AGED_CHEESE.get().components().has(DataComponents.FOOD), "Aged Cheese should be food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenWheelsKeepWhatTheyWere(GameTestHelper helper) {
        // A fresh wheel keeps its stage and wax...
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Dairy.CHEESE_WHEEL.get().defaultBlockState().setValue(CheeseWheelBlock.AGE, 2).setValue(CheeseWheelBlock.WAXED, true));
        helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(Dairy.CHEESE_WHEEL_ITEM.get()), "a fresh wheel should drop itself");
        BlockItemStateProperties kept = drops.getFirst().getItem().getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        helper.assertTrue(Integer.valueOf(2).equals(kept.get(CheeseWheelBlock.AGE)) && Boolean.TRUE.equals(kept.get(CheeseWheelBlock.WAXED)),
                "the dropped wheel should remember its stage and wax, got " + kept);
        helper.killAllEntitiesOfClass(ItemEntity.class);

        // ...and an aged wheel that's been cut drops the slices left.
        helper.setBlock(SPOT, Dairy.AGED_CHEESE_WHEEL.get().defaultBlockState().setValue(AgedCheeseWheelBlock.CUT, 1));
        helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true);
        int slices = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
                .filter(item -> item.getItem().is(Dairy.AGED_CHEESE.get())).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(slices == AgedCheeseWheelBlock.SLICES - 1, "a wheel with one slice cut should drop the other three, got " + slices);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wheelsNeedSomethingUnderThem(GameTestHelper helper) {
        BlockPos shelf = new BlockPos(2, 2, 2);
        helper.setBlock(shelf.below(), Blocks.OAK_PLANKS);
        helper.setBlock(shelf, Dairy.AGED_CHEESE_WHEEL.get());
        helper.setBlock(shelf.below(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, shelf);
        helper.assertItemEntityPresent(Dairy.AGED_CHEESE_WHEEL_ITEM.get(), shelf, 2.0);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    // --- Tags and recipes for HarvestCraft

    @GameTest(template = "empty")
    public static void butterAndCheeseWorkInHarvestCraftRecipes(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Dairy.BUTTER.get()).is(ModTags.Items.BUTTER), "our Butter should be in c:butter");
        helper.assertTrue(new ItemStack(Dairy.AGED_CHEESE.get()).is(ModTags.Items.CHEESE), "Aged Cheese should be in c:cheese");
        helper.assertTrue(new ItemStack(Items.MILK_BUCKET).is(Dairy.DAIRY_MILK), "a milk bucket should count as milk");

        var recipes = helper.getLevel().getRecipeManager();
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        helper.assertTrue(recipes.byKey(ReikosFarming.id(foodCore ? "churning/butter_harvestcraft" : "churning/butter")).isPresent(),
                "the churning recipe for this setup should load");
        helper.assertFalse(recipes.byKey(ReikosFarming.id(foodCore ? "churning/butter" : "churning/butter_harvestcraft")).isPresent(),
                "only one churning recipe should load");
        if (foodCore) {
            var grilledCheese = recipes.byKey(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "grilledcheeseitem"));
            helper.assertTrue(grilledCheese.isPresent(), "HarvestCraft's grilled cheese recipe should load");
            ItemStack agedCheese = new ItemStack(Dairy.AGED_CHEESE.get());
            helper.assertTrue(grilledCheese.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(agedCheese)),
                    "HarvestCraft's grilled cheese should take Aged Cheese");
            helper.assertTrue(grilledCheese.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(new ItemStack(butter()))),
                    "HarvestCraft's grilled cheese should take churned butter");
        } else {
            var mash = recipes.byKey(ReikosFarming.id("cooking/butterspud_mash"));
            helper.assertTrue(mash.isPresent(), "without HarvestCraft, the plain Butterspud Mash recipe should load");
            ItemStack butter = new ItemStack(Dairy.BUTTER.get());
            helper.assertTrue(mash.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(butter)
                            && ingredient.test(new ItemStack(Items.MILK_BUCKET))),
                    "without HarvestCraft, Butterspud Mash should take butter as well as a milk bucket");
        }
        helper.succeed();
    }

    // --- Helpers

    /** What the churn makes: HarvestCraft's Butter with its Food Core installed, ours without. */
    private static Item butter() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "butteritem"))
                : Dairy.BUTTER.get();
    }

    private static ButterChurnBlockEntity placeChurn(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.BUTTER_CHURN.get());
        return helper.getBlockEntity(SPOT);
    }

    private static CheesePressBlockEntity placePress(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.CHEESE_PRESS.get());
        return helper.getBlockEntity(SPOT);
    }

    private static void fillPress(CheesePressBlockEntity press) {
        while (press.pour(new ItemStack(Items.MILK_BUCKET)).isPresent()) {
            // pour until full
        }
    }

    private static CheesePressBlock.Stage stage(GameTestHelper helper) {
        return helper.getBlockState(SPOT).getValue(CheesePressBlock.STAGE);
    }
}
