package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.HybridDishes;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the dishes cooked from hybrid crops. These run both with and without HarvestCraft 2: each dish has a
 * HarvestCraft recipe (with its cookware) and a plain one, and only the right one should load.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HybridDishTests {
    private HybridDishTests() {
    }

    @GameTest(template = "empty")
    public static void eachDishHasOneCraftingRecipeForThisGame(GameTestHelper helper) {
        boolean cookware = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        var registries = helper.getLevel().registryAccess();
        for (HybridDishes.Dish dish : HybridDishes.ALL) {
            if (dish == HybridDishes.BAKED_BUTTERSPUD) {
                continue; // cooked in a furnace instead
            }
            List<RecipeHolder<CraftingRecipe>> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)
                    .stream().filter(recipe -> recipe.value().getResultItem(registries).is(dish.item().get())).toList();
            helper.assertTrue(recipes.size() == 1, dish.name() + " should have exactly one crafting recipe, not " + recipes.size());
            String path = recipes.get(0).id().getPath();
            helper.assertTrue(path.endsWith("_harvestcraft") == cookware, dish.name() + "'s recipe should be "
                    + (cookware ? "the HarvestCraft cookware one" : "the plain one") + ", not " + path);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sunrootSoupCooksAndGivesBackTheCookware(GameTestHelper helper) {
        ItemStack sunroot = new ItemStack(HybridCrops.SUNROOT.produce().get());
        List<ItemStack> grid = new ArrayList<>(List.of(sunroot.copy(), sunroot.copy()));
        ItemStack kept;
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            kept = first(helper, ModTags.Items.TOOL_POT);
            grid.add(kept.copy());
            grid.add(first(helper, ModTags.Items.STOCK));
        } else {
            kept = new ItemStack(Items.BUCKET);
            grid.add(new ItemStack(Items.WATER_BUCKET));
        }
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);

        Optional<RecipeHolder<CraftingRecipe>> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "the ingredients should make a recipe");
        ItemStack result = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(HybridDishes.SUNROOT_SOUP.item().get()), "they should make Sunroot Soup, not " + result);
        NonNullList<ItemStack> remaining = recipe.get().value().getRemainingItems(input);
        helper.assertTrue(remaining.stream().anyMatch(stack -> stack.is(kept.getItem())), kept.getItem() + " should stay in the grid");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void butterspudBakesInAFurnaceSmokerOrCampfire(GameTestHelper helper) {
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(HybridCrops.BUTTERSPUD.produce().get()));
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            var recipe = helper.getLevel().getRecipeManager().getRecipeFor(type, input, helper.getLevel());
            helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(helper.getLevel().registryAccess())
                    .is(HybridDishes.BAKED_BUTTERSPUD.item().get()), "a butterspud should bake into Baked Butterspud in " + type);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dishesGiveTheirEffects(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(0);
        new ItemStack(HybridDishes.GLOWROOT_TEA.item().get()).finishUsingItem(helper.getLevel(), player);
        new ItemStack(HybridDishes.EMBERROOT_CHILI.item().get()).finishUsingItem(helper.getLevel(), player);

        var nightVision = player.getEffect(MobEffects.NIGHT_VISION);
        helper.assertTrue(nightVision != null && nightVision.getDuration() > 600,
                "Glowroot Tea should give longer night vision than a raw Glowroot");
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "Emberroot Chili should give fire resistance");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 12, "tea and chili should fill 2 + 10 hunger, not "
                + player.getFoodData().getFoodLevel());
        helper.succeed();
    }

    /** One of the items in {@code tag}: HarvestCraft's pot, stock and so on. */
    private static ItemStack first(GameTestHelper helper, TagKey<Item> tag) {
        Optional<Holder<Item>> item = BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst());
        helper.assertTrue(item.isPresent(), tag.location() + " should hold something when HarvestCraft's Food Core is installed");
        return new ItemStack(item.get());
    }
}
