package io.github.reiko45.reikosfarming.vineyard;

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
 * What a Wine Press squeezes out of fruit: {@code count} of {@code ingredient} make {@code result}.
 * Data files of type {@code reikosfarming:pressing}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:pressing",
 *   "ingredient": { "tag": "c:crops/grape" },
 *   "count": 3,
 *   "result": { "id": "reikosfarming:grape_juice", "count": 2 }
 * }
 * }</pre>
 *
 * <p>The press checks the fruit it holds against these, so data packs can add more. They stay out
 * of the recipe book.
 */
public record PressingRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<PressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(PressingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(PressingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(PressingRecipe::result)
    ).apply(instance, PressingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PressingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, PressingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, PressingRecipe::count,
            ItemStack.STREAM_CODEC, PressingRecipe::result,
            PressingRecipe::new);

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
        return Vineyard.PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Vineyard.PRESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<PressingRecipe> {
        @Override
        public MapCodec<PressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
