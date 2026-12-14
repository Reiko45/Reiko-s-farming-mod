package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.ButterChurnBlockEntity;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinks.Hangovers;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for buttermilk from the churn, and yogurt, kefir and sour cream cultured in the crock. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CulturedDairyTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 1_000_000;

    private CulturedDairyTests() {
    }

    /** HarvestCraft's Yogurt when Food Core is there, otherwise this mod's. */
    static Item yogurt() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "yogurtitem")
                : CulturedDairy.YOGURT.get();
    }

    private static ItemStack milkBottles(int count) {
        return new ItemStack(MilkingParlor.MILK_BOTTLE.get(), count);
    }

    private static FermentationCrockBlockEntity crock(GameTestHelper helper) {
        helper.setBlock(SPOT, Fermentation.CROCK.get());
        return helper.getBlockEntity(SPOT);
    }

    /** A lit campfire right beside the crock, to keep it warm. */
    private static void warm(GameTestHelper helper) {
        helper.setBlock(SPOT.east(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
    }

    // --- Buttermilk

    @GameTest(template = "empty")
    public static void churningLeavesButtermilkToDrawOff(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.BUTTER_CHURN.get());
        ButterChurnBlockEntity churn = helper.getBlockEntity(SPOT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 3));
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 3, "with no buttermilk yet, a glass bottle draws nothing");

        churn.pour(new ItemStack(Items.MILK_BUCKET));
        for (int i = 0; i < 8; i++) {
            churn.plunge();
        }
        helper.assertTrue(churn.buttermilk() == 2, "a bucket of milk should leave two bottles of buttermilk, left " + churn.buttermilk());
        helper.useBlock(SPOT, player);
        helper.assertTrue(player.getInventory().countItem(CulturedDairy.BUTTERMILK.get()) == 1 && player.getMainHandItem().getCount() == 2,
                "a glass bottle should draw off a Buttermilk");
        helper.assertTrue(churn.buttermilk() == 1, "leaving one, has " + churn.buttermilk());

        // The churn holds so much; the rest runs off.
        for (int bucket = 0; bucket < 8; bucket++) {
            churn.takeOutput();
            churn.pour(new ItemStack(Items.MILK_BUCKET));
            for (int i = 0; i < 8; i++) {
                churn.plunge();
            }
        }
        helper.assertTrue(churn.buttermilk() == ButterChurnBlockEntity.buttermilkCapacity(),
                "the churn should hold " + ButterChurnBlockEntity.buttermilkCapacity() + " bottles at most, has " + churn.buttermilk());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersBottleTheButtermilk(GameTestHelper helper) {
        helper.setBlock(SPOT, Dairy.BUTTER_CHURN.get());
        ButterChurnBlockEntity churn = helper.getBlockEntity(SPOT);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SPOT), Direction.UP);
        helper.assertTrue(handler != null && handler.getSlots() == 5, "the churn should show hoppers five slots");
        helper.assertTrue(handler.insertItem(3, new ItemStack(Items.GLASS_BOTTLE), false).getCount() == 1,
                "a glass bottle doesn't go in while there's no buttermilk");
        churn.pour(new ItemStack(Items.MILK_BUCKET));
        for (int i = 0; i < 8; i++) {
            churn.plunge();
        }
        ItemStack left = handler.insertItem(3, new ItemStack(Items.GLASS_BOTTLE, 5), false);
        helper.assertTrue(left.getCount() == 3, "two bottles should be filled, the rest left, left " + left);
        ItemStack out = handler.extractItem(4, 64, false);
        helper.assertTrue(out.is(CulturedDairy.BUTTERMILK.get()) && out.getCount() == 2, "a hopper should take two Buttermilk, got " + out);
        helper.assertTrue(churn.buttermilk() == 0, "the buttermilk is all bottled");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.GLASS_BOTTLE), true).getCount() == 1, "bottles don't go in with the milk");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buttermilkIsADrinkThatGivesItsBottleBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack left = new ItemStack(CulturedDairy.BUTTERMILK.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking Buttermilk should leave its bottle, left " + left);
        helper.assertTrue(new ItemStack(CulturedDairy.BUTTERMILK.get()).is(IceHouse.CHILLABLE_DRINKS), "buttermilk chills in an Ice Box");
        helper.succeed();
    }

    // --- Yogurt

    @GameTest(template = "empty")
    public static void yogurtCulturesOnlySomewhereWarm(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = crock(helper);
        helper.assertTrue(crock.addIngredient(milkBottles(4), false) == 4, "bottles of milk go in the crock");
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.MILK_BUCKET), true) == 0, "but not milk buckets");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_WARMTH,
                "milk in a cool crock waits for warmth, got " + crock.status());
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(MilkingParlor.MILK_BOTTLE.get()), "and doesn't turn while it's cool");

        warm(helper);
        helper.assertTrue(crock.isWarm() && crock.status() == FermentationCrockBlockEntity.Status.FERMENTING,
                "with a lit campfire beside it, it cultures, got " + crock.status());
        crock.ferment(2400);
        helper.assertTrue(crock.fraction() > 0.4F && crock.fraction() < 0.6F, "plain milk takes its time, at " + crock.fraction());
        // The fire going out doesn't spoil it: it carries on where it was.
        helper.setBlock(SPOT.east(), Blocks.AIR);
        crock.ferment(200);
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_WARMTH && crock.fraction() > 0.4F,
                "gone cool, it waits where it got to, at " + crock.fraction());
        warm(helper);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(yogurt()) && crock.getContents().getCount() == 4, "four bottles make four Yogurt, got "
                + crock.getContents());
        helper.assertBlockProperty(SPOT, FermentationCrockBlock.LOOK, FermentationCrockBlock.Look.CREAMY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aYogurtKeptBackCulturesTheNextBatchFaster(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = crock(helper);
        warm(helper);
        crock.addIngredient(milkBottles(8), false);
        helper.assertTrue(crock.addSeasoning(new ItemStack(yogurt()), false) == 1, "a yogurt goes in beside the milk");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "and it cultures");
        crock.ferment(1200);
        helper.assertTrue(crock.isFinished() && crock.getContents().is(yogurt()) && crock.getContents().getCount() == 8,
                "with a yogurt kept back, a minute is enough, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().is(yogurt()) && crock.getSeasoning().getCount() == 1,
                "the yogurt kept back stays, just the one, got " + crock.getSeasoning());
        helper.assertTrue(new ItemStack(CulturedDairy.YOGURT.get()).is(CulturedDairy.C_YOGURT), "our yogurt is in c:yogurt");
        helper.succeed();
    }

    // --- Kefir

    @GameTest(template = "empty")
    public static void kefirGrainsCultureMilkAnywhereAndGrow(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = crock(helper);
        crock.addIngredient(new ItemStack(MilkingParlor.GOAT_MILK_BOTTLE.get(), 6), false);
        helper.assertTrue(crock.addSeasoning(new ItemStack(CulturedDairy.KEFIR_GRAINS.get()), false) == 1, "kefir grains go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "kefir needs no warmth, got " + crock.status());
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(CulturedDairy.KEFIR.get()) && crock.getContents().getCount() == 6,
                "six bottles of goat milk make six Kefir, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().is(CulturedDairy.KEFIR_GRAINS.get()) && crock.getSeasoning().getCount() == 2,
                "the grains aren't used up, and grow, got " + crock.getSeasoning());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kefirSettlesTheStomachAndCuresAHangover(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600));
        ItemStack left = new ItemStack(CulturedDairy.KEFIR.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "kefir gives its bottle back, left " + left);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER) || player.hasEffect(MobEffects.CONFUSION), "kefir settles Hunger and Nausea");
        helper.assertTrue(Hangovers.cures(new ItemStack(CulturedDairy.KEFIR.get())), "kefir cures a hangover");

        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        new ItemStack(CulturedDairy.YOGURT.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER), "yogurt settles Hunger");
        helper.succeed();
    }

    // --- Sour cream and what's made of it all

    @GameTest(template = "empty")
    public static void buttermilkSoursMilkIntoSourCream(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = crock(helper);
        crock.addIngredient(milkBottles(8), false);
        helper.assertTrue(crock.addSeasoning(new ItemStack(CulturedDairy.BUTTERMILK.get(), 2), false) == 2, "buttermilk goes in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "sour cream needs no warmth");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(CulturedDairy.SOUR_CREAM.get()) && crock.getContents().getCount() == 8,
                "eight bottles make eight Sour Cream, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "using one buttermilk");
        helper.assertTrue(new ItemStack(CulturedDairy.SOUR_CREAM.get()).is(CulturedDairy.C_CREAM), "sour cream is in c:cream for HarvestCraft");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dishesAndBiscuits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(craft(level, new ItemStack(yogurt()), new ItemStack(Items.HONEY_BOTTLE)).is(CulturedDairy.HONEY_YOGURT.get()),
                "yogurt and honey make Honey Yogurt");
        helper.assertTrue(craft(level, new ItemStack(Items.BAKED_POTATO), new ItemStack(CulturedDairy.SOUR_CREAM.get()),
                new ItemStack(Dairy.AGED_CHEESE.get())).is(CulturedDairy.LOADED_BAKED_POTATO.get()),
                "a baked potato, sour cream and cheese make a Loaded Baked Potato");

        List<ItemStack> slots = ovenSlots(new ItemStack(MillTests.flour()), new ItemStack(butterItem()),
                new ItemStack(CulturedDairy.BUTTERMILK.get()));
        ItemStack biscuits = OvenRecipes.find(level, slots, 1).map(match -> match.bake().result()).orElse(ItemStack.EMPTY);
        helper.assertTrue(biscuits.is(CulturedDairy.BUTTERMILK_BISCUIT.get()) && biscuits.getCount() == 4,
                "flour, butter and buttermilk bake four Buttermilk Biscuits, got " + biscuits);
        helper.succeed();
    }

    static ItemStack craft(ServerLevel level, ItemStack... items) {
        CraftingInput grid = CraftingInput.of(items.length, 1, List.of(items));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** A Bakery Oven's ingredient slots with {@code items} in the first ones. */
    static List<ItemStack> ovenSlots(ItemStack... items) {
        List<ItemStack> slots = new ArrayList<>();
        for (int slot = 0; slot < BakeryOvenBlockEntity.INGREDIENT_SLOTS; slot++) {
            slots.add(slot < items.length ? items[slot] : ItemStack.EMPTY);
        }
        return slots;
    }

    /** HarvestCraft's Butter when Food Core is there, otherwise this mod's. */
    static Item butterItem() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "butteritem")
                : Dairy.BUTTER.get();
    }
}
