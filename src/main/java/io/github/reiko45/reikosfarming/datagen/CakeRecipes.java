package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.cake.CakeDecor;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.DecoratingRecipe;
import io.github.reiko45.reikosfarming.cake.FrostingItem;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.grain.GrainKind;
import io.github.reiko45.reikosfarming.hearth.HearthBakingRecipe;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Recipes for the sponges, frosting, cakes and Cake Stand, and for the cookie doughs, Cookie Cutter, cookies and Gingerbread House.
 * Kept apart from {@link ModRecipeProvider} so it stays readable; that calls {@link #generate}. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class CakeRecipes extends RecipeProvider {
    /** Ticks a batch of sponges takes in the Bakery Oven, and a batch of cookies. */
    private static final int SPONGE_TIME = 1000;
    private static final int COOKIE_TIME = 400;

    private CakeRecipes() {
        super(null, null);
    }

    static void generate(RecipeOutput output) {
        sponges(output);
        frostingAndSprinkles(output);
        cakes(output);
        cookies(output);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** A Bakery Oven recipe, {@code baking/<name>}. */
    private static void bake(RecipeOutput output, String name, List<Ingredient> ingredients, ItemStack result, int time) {
        output.accept(ReikosFarming.id("baking/" + name), new BakingRecipe(ingredients, result, time), null);
    }

    /**
     * A recipe output that saves shapeless recipes as {@link DecoratingRecipe}s, so what they make keeps something of what it's
     * made from.
     */
    private static RecipeOutput decorating(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
                if (recipe instanceof ShapelessRecipe shapeless) {
                    recipe = new DecoratingRecipe(shapeless.getGroup(), shapeless.category(), shapeless.getIngredients(),
                            shapeless.getResultItem(null));
                }
                output.accept(id, recipe, advancement, conditions);
            }

            @Override
            public net.minecraft.advancements.Advancement.Builder advancement() {
                return output.advancement();
            }
        };
    }

    /**
     * Two sponges from batter, a sweetener, an egg and butter, flavoured with vanilla, cocoa, carrots or a lemon; red velvet takes
     * cocoa and beetroot.
     */
    private static void sponges(RecipeOutput output) {
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            List<Ingredient> ingredients = new ArrayList<>(List.of(Ingredient.of(common("batter")), Ingredient.of(Bakery.SWEETENERS),
                    Ingredient.of(Tags.Items.EGGS), Ingredient.of(ModTags.Items.BUTTER)));
            switch (flavor) {
                case VANILLA -> ingredients.add(Ingredient.of(SpiceGarden.SPICES_VANILLA));
                case CHOCOLATE -> ingredients.add(Ingredient.of(ChocolateMaking.C_COCOA_POWDER));
                case CARROT -> ingredients.add(Ingredient.of(Tags.Items.CROPS_CARROT));
                case LEMON -> ingredients.add(Ingredient.of(CitrusKind.LEMON.fruitTag()));
                case RED_VELVET -> {
                    ingredients.add(Ingredient.of(ChocolateMaking.C_COCOA_POWDER));
                    ingredients.add(Ingredient.of(Tags.Items.CROPS_BEETROOT));
                }
            }
            bake(output, flavor.id() + "_sponges", ingredients, new ItemStack(flavor.sponge().get(), 2), SPONGE_TIME);
        }
    }

    /** Butter beaten with two sugar into two Frosting, a dye to colour it, and sugar with two dyes into Sprinkles. */
    private static void frostingAndSprinkles(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, FrostingItem.of(DyeColor.WHITE, 2))
                .requires(ModTags.Items.BUTTER)
                .requires(Bakery.SWEETENERS)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_butter", has(ModTags.Items.BUTTER))
                .save(output, ReikosFarming.id("frosting"));
        for (DyeColor color : DyeColor.values()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, FrostingItem.of(color, 1))
                    .requires(Cakes.FROSTING.get())
                    .requires(common("dyes/" + color.getName()))
                    .group("reikosfarming:dyed_frosting")
                    .unlockedBy("has_frosting", has(Cakes.FROSTING.get()))
                    .save(output, ReikosFarming.id("frosting_" + color.getName()));
        }
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Cakes.SPRINKLES.get(), 4)
                .requires(Items.SUGAR)
                .requires(Tags.Items.DYES)
                .requires(Tags.Items.DYES)
                .unlockedBy("has_frosting", has(Cakes.FROSTING.get()))
                .save(output);
    }

    /**
     * Two sponges of one flavour and a frosting make a layer cake of that flavour in that frosting; a layer cake, three candles and
     * sprinkles a Birthday Cake; three layer cakes, a frosting and two flowers a Wedding Cake. A dome of glass panes over a quartz
     * slab makes a Cake Stand.
     */
    private static void cakes(RecipeOutput output) {
        RecipeOutput decorating = decorating(output);
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            ItemStack cake = new ItemStack(Cakes.LAYER_CAKE_ITEM.get());
            cake.set(Cakes.CAKE.get(), CakeDecor.of(flavor));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, cake)
                    .requires(flavor.sponge().get(), 2)
                    .requires(Cakes.FROSTING.get())
                    .group("reikosfarming:layer_cake")
                    .unlockedBy("has_sponge", has(flavor.sponge().get()))
                    .save(decorating, ReikosFarming.id(flavor.id() + "_layer_cake"));
        }
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Cakes.BIRTHDAY_CAKE_ITEM.get())
                .requires(Cakes.LAYER_CAKE_ITEM.get())
                .requires(Items.CANDLE, 3)
                .requires(Cakes.SPRINKLES.get())
                .unlockedBy("has_layer_cake", has(Cakes.LAYER_CAKE_ITEM.get()))
                .save(decorating);
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Cakes.WEDDING_CAKE_ITEM.get())
                .pattern("PFP")
                .pattern("LLL")
                .define('P', ItemTags.SMALL_FLOWERS)
                .define('F', Cakes.FROSTING.get())
                .define('L', Cakes.LAYER_CAKE_ITEM.get())
                .unlockedBy("has_layer_cake", has(Cakes.LAYER_CAKE_ITEM.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Cakes.CAKE_STAND_ITEM.get())
                .pattern("GGG")
                .pattern("G G")
                .pattern(" Q ")
                .define('G', Tags.Items.GLASS_PANES_COLORLESS)
                .define('Q', Items.QUARTZ_SLAB)
                .unlockedBy("has_cake", has(Items.CAKE))
                .unlockedBy("has_layer_cake", has(Cakes.LAYER_CAKE_ITEM.get()))
                .save(output);
    }

    /**
     * The doughs; a Cookie Cutter of iron nuggets that cuts four cookies of its shape from a dough; the cut cookies baking in the
     * Bakery Oven or on a warm Stone Hearth Oven; and a Gingerbread House of gingerbread, frosting and sprinkles.
     */
    private static void cookies(RecipeOutput output) {
        TagKey<Item> flour = common("flour");
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CookieKind.SHORTBREAD.dough().get())
                .requires(flour)
                .requires(ModTags.Items.BUTTER)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_butter", has(ModTags.Items.BUTTER))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CookieKind.GINGERBREAD.dough().get())
                .requires(flour)
                .requires(ModTags.Items.BUTTER)
                .requires(Cookies.GINGERBREAD_SYRUPS)
                .requires(Cookies.GINGERBREAD_SPICES)
                .unlockedBy("has_spice", has(Cookies.GINGERBREAD_SPICES))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, CookieKind.OAT.dough().get())
                .requires(GrainKind.OATS.cropTag())
                .requires(flour)
                .requires(ModTags.Items.BUTTER)
                .requires(Bakery.SWEETENERS)
                .unlockedBy("has_oats", has(GrainKind.OATS.cropTag()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Cookies.COOKIE_CUTTER.get())
                .pattern(" N ")
                .pattern("N N")
                .pattern(" N ")
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_dough", has(Cookies.COOKIE_DOUGHS))
                .save(output);
        RecipeOutput decorating = decorating(output);
        for (CookieKind kind : CookieKind.values()) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, kind.unbaked().get(), 4)
                    .requires(kind.dough().get())
                    .requires(Cookies.COOKIE_CUTTER.get())
                    .unlockedBy("has_dough", has(kind.dough().get()))
                    .save(decorating, ReikosFarming.id("cut_" + kind.id()));
            Ingredient unbaked = Ingredient.of(kind.unbaked().get());
            bake(output, kind.id(), List.of(unbaked), new ItemStack(kind.baked().get()), COOKIE_TIME);
            output.accept(ReikosFarming.id("hearth_baking/" + kind.id()),
                    new HearthBakingRecipe(unbaked, new ItemStack(kind.baked().get()), HeatLevel.WARM, 300), null);
        }
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Cookies.GINGERBREAD_HOUSE_ITEM.get())
                .pattern(" F ")
                .pattern("GSG")
                .pattern("GGG")
                .define('F', Cakes.FROSTING.get())
                .define('S', Cakes.SPRINKLES.get())
                .define('G', CookieKind.GINGERBREAD.baked().get())
                .unlockedBy("has_gingerbread", has(CookieKind.GINGERBREAD.baked().get()))
                .save(output);
    }
}
