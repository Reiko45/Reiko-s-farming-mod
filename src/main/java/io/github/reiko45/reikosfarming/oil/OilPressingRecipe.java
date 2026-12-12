package io.github.reiko45.reikosfarming.oil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What an Oil Press squeezes out of seeds and fruit: {@code count} of {@code ingredient} press into
 * {@code result}, leaving {@code byproduct} (the pressed cake) behind. Data files of type
 * {@code reikosfarming:oil_pressing}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:oil_pressing",
 *   "ingredient": { "item": "minecraft:sunflower" },
 *   "count": 1,
 *   "result": { "id": "reikosfarming:cooking_oil", "count": 2 },
 *   "byproduct": { "id": "reikosfarming:oil_cake", "count": 1 }
 * }
 * }</pre>
 *
 * <p>The byproduct can be left out. The press checks what it holds against these, so data packs can
 * add more. They stay out of the recipe book.
 */
public record OilPressingRecipe(Ingredient ingredient, int count, ItemStack result, ItemStack byproduct)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<OilPressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(OilPressingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(OilPressingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(OilPressingRecipe::result),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(OilPressingRecipe::byproduct)
    ).apply(instance, OilPressingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, OilPressingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, OilPressingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, OilPressingRecipe::count,
            ItemStack.STREAM_CODEC, OilPressingRecipe::result,
            ItemStack.OPTIONAL_STREAM_CODEC, OilPressingRecipe::byproduct,
            OilPressingRecipe::new);

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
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
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return OilPressing.OIL_PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return OilPressing.OIL_PRESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<OilPressingRecipe> {
        @Override
        public MapCodec<OilPressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, OilPressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
