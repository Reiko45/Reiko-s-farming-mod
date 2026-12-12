package io.github.reiko45.reikosfarming.mill;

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
 * What a Grain Mill grinds: {@code count} of {@code ingredient} make {@code result}. Data files of
 * type {@code reikosfarming:milling}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:milling",
 *   "ingredient": { "tag": "c:crops/wheat" },
 *   "result": { "id": "reikosfarming:flour" }
 * }
 * }</pre>
 *
 * <p>The mill checks the grain it holds against these, so data packs can add more. They stay out of
 * the recipe book.
 */
public record MillingRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<MillingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(MillingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(MillingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MillingRecipe::result)
    ).apply(instance, MillingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, MillingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, MillingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, MillingRecipe::count,
            ItemStack.STREAM_CODEC, MillingRecipe::result,
            MillingRecipe::new);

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
        return Milling.MILLING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Milling.MILLING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<MillingRecipe> {
        @Override
        public MapCodec<MillingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MillingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
