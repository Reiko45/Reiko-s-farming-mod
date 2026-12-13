package io.github.reiko45.reikosfarming.cocktail;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;

/**
 * A cocktail mixed on a Bar Counter: exactly {@code ingredients}, in any order (one item each), shaken or stirred into
 * {@code result}, whose count is how many glasses it pours. With {@code ice} it needs ice from the counter or an Ice Box beside
 * it, and comes out chilled. Data files of type {@code reikosfarming:cocktail}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:cocktail",
 *   "ingredients": [
 *     { "tag": "c:drinks/whiskey" },
 *     { "tag": "reikosfarming:cocktail_sweeteners" },
 *     { "tag": "reikosfarming:cocktail_bitters" }
 *   ],
 *   "ice": true,
 *   "result": { "id": "reikosfarming:old_fashioned", "count": 2 }
 * }
 * }</pre>
 *
 * <p>A garnish isn't part of the recipe: any fruit in {@code reikosfarming:cocktail_garnishes} goes on top of any cocktail
 * and lifts its quality a step. They stay out of the recipe book.
 */
public record CocktailRecipe(List<Ingredient> ingredients, boolean ice, ItemStack result) implements Recipe<CocktailRecipe.Input> {
    /** Most ingredients a cocktail has, and a counter holds. */
    public static final int MAX_INGREDIENTS = 4;

    public static final MapCodec<CocktailRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(CocktailRecipe::ingredients),
            Codec.BOOL.optionalFieldOf("ice", false).forGetter(CocktailRecipe::ice),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CocktailRecipe::result)
    ).apply(instance, CocktailRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CocktailRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), CocktailRecipe::ingredients,
            ByteBufCodecs.BOOL, CocktailRecipe::ice,
            ItemStack.STREAM_CODEC, CocktailRecipe::result,
            CocktailRecipe::new);

    /** What's on a counter's mixing board, one item each. */
    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return input.size() == ingredients.size() && RecipeMatcher.findMatches(input.items(), ingredients) != null;
    }

    /** Whether {@code stack} is one of this cocktail's ingredients. */
    public boolean uses(ItemStack stack) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.test(stack));
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Cocktails.COCKTAIL_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Cocktails.COCKTAIL_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CocktailRecipe> {
        @Override
        public MapCodec<CocktailRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CocktailRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
