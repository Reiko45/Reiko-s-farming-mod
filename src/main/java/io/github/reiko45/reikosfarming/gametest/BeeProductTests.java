package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what the Apiary gives: Beeswax, Beeswax Candles, and honey for HarvestCraft's recipes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeeProductTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private BeeProductTests() {
    }

    @GameTest(template = "empty")
    public static void honeycombMeltsIntoBeeswax(GameTestHelper helper) {
        assertMeltsIntoBeeswax(helper, RecipeType.SMELTING);
        assertMeltsIntoBeeswax(helper, RecipeType.SMOKING);
        assertMeltsIntoBeeswax(helper, RecipeType.CAMPFIRE_COOKING);
        helper.succeed();
    }

    private static <T extends AbstractCookingRecipe> void assertMeltsIntoBeeswax(GameTestHelper helper, RecipeType<T> type) {
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Items.HONEYCOMB)), level);
        helper.assertTrue(recipe.isPresent(), "honeycomb should melt in a " + type);
        helper.assertTrue(recipe.get().value().getResultItem(level.registryAccess()).is(BeeProducts.BEESWAX.get()),
                "honeycomb should melt into Beeswax in a " + type);
    }

    @GameTest(template = "empty")
    public static void beeswaxWaxesCopperLikeHoneycomb(GameTestHelper helper) {
        helper.setBlock(SPOT, Blocks.COPPER_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BeeProducts.BEESWAX.get(), 2));
        helper.useBlock(SPOT, player);
        helper.assertBlockPresent(Blocks.WAXED_COPPER_BLOCK, SPOT);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "waxing should use one Beeswax");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beeswaxMakesTwoCandles(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("beeswax_candle"));
        helper.assertTrue(recipe.isPresent(), "the Beeswax Candle recipe should load");
        ItemStack result = recipe.get().value().getResultItem(helper.getLevel().registryAccess());
        helper.assertTrue(result.is(BeeProducts.BEESWAX_CANDLE_ITEM.get()) && result.getCount() == 2,
                "string and Beeswax should make two Beeswax Candles, got " + result);
        List<Ingredient> ingredients = recipe.get().value().getIngredients();
        helper.assertTrue(ingredients.stream().anyMatch(ingredient -> ingredient.test(new ItemStack(BeeProducts.BEESWAX.get()))),
                "the candle should be made with Beeswax");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beeswaxCandleLightsLikeAVanillaCandle(GameTestHelper helper) {
        helper.setBlock(SPOT, BeeProducts.BEESWAX_CANDLE.get().defaultBlockState().setValue(CandleBlock.CANDLES, 3));
        helper.assertTrue(helper.getBlockState(SPOT).is(BlockTags.CANDLES), "a Beeswax Candle should be a candle");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(SPOT, player);
        BlockState lit = helper.getBlockState(SPOT);
        helper.assertTrue(lit.getValue(CandleBlock.LIT), "flint and steel should light the candles");
        helper.assertTrue(lit.getLightEmission(helper.getLevel(), helper.absolutePos(SPOT)) == 9,
                "three lit candles should give light 9, got " + lit.getLightEmission(helper.getLevel(), helper.absolutePos(SPOT)));
        // An empty hand blows them out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(SPOT, player);
        helper.assertFalse(helper.getBlockState(SPOT).getValue(CandleBlock.LIT), "an empty hand should put the candles out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beeswaxCandleGoesOnACake(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(BeeProducts.BEESWAX_CANDLE_ITEM.get()).is(ItemTags.CANDLES), "the candle item should be a candle");
        helper.setBlock(SPOT, Blocks.CAKE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BeeProducts.BEESWAX_CANDLE_ITEM.get()));
        helper.useBlock(SPOT, player);
        helper.assertBlockPresent(BeeProducts.BEESWAX_CANDLE_CAKE.get(), SPOT);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the candle should go on the cake");
        helper.assertTrue(CandleCakeBlock.canLight(helper.getBlockState(SPOT)), "the candle on the cake should light");

        // Broken, the cake gives its candle back.
        helper.getLevel().destroyBlock(helper.absolutePos(SPOT), true);
        helper.assertItemEntityPresent(BeeProducts.BEESWAX_CANDLE_ITEM.get(), SPOT, 2.0);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void apiaryHoneyGoesIntoHarvestCraftRecipes(GameTestHelper helper) {
        ItemStack honey = new ItemStack(Items.HONEY_BOTTLE);
        helper.assertTrue(honey.is(Tags.Items.DRINKS_HONEY), "the Apiary's honey bottle should be honey to other mods");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            helper.assertTrue(honey.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "honey"))),
                    "HarvestCraft's c:honey should hold the honey bottle");
            var muffin = helper.getLevel().getRecipeManager()
                    .byKey(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "honeymuffinitem"));
            helper.assertTrue(muffin.isPresent(), "HarvestCraft's honey muffin recipe should load");
            helper.assertTrue(muffin.get().value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(honey)),
                    "HarvestCraft's honey muffin should take the Apiary's honey");
        }
        helper.succeed();
    }
}
