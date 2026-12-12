package io.github.reiko45.reikosfarming.cane;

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
 * What a Cane Press squeezes out of sugar cane: {@code count} of {@code ingredient} press into {@code result} (sugar),
 * with {@code byproduct} (molasses) running off with it. Data files of type {@code reikosfarming:cane_pressing}, for
 * example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:cane_pressing",
 *   "ingredient": { "tag": "reikosfarming:pressable_cane" },
 *   "count": 2,
 *   "result": { "id": "minecraft:sugar", "count": 3 },
 *   "byproduct": { "id": "reikosfarming:molasses", "count": 1 }
 * }
 * }</pre>
 *
 * <p>The byproduct can be left out. The press checks what it holds against these, so data packs can
 * add more. They stay out of the recipe book.
 */
public record CanePressingRecipe(Ingredient ingredient, int count, ItemStack result, ItemStack byproduct)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<CanePressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CanePressingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(CanePressingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CanePressingRecipe::result),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(CanePressingRecipe::byproduct)
    ).apply(instance, CanePressingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CanePressingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CanePressingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, CanePressingRecipe::count,
            ItemStack.STREAM_CODEC, CanePressingRecipe::result,
            ItemStack.OPTIONAL_STREAM_CODEC, CanePressingRecipe::byproduct,
            CanePressingRecipe::new);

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
        return CanePressing.CANE_PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return CanePressing.CANE_PRESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CanePressingRecipe> {
        @Override
        public MapCodec<CanePressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CanePressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
