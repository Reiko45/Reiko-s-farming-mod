package io.github.reiko45.reikosfarming.felt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What a Felting Table felts: {@code count} of {@code ingredient}, wetted and rolled, make {@code result}. Data files of type
 * {@code reikosfarming:felting}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:felting",
 *   "ingredient": { "item": "reikosfarming:llama_fiber" },
 *   "count": 2,
 *   "result": { "id": "reikosfarming:llama_felt", "count": 1 }
 * }
 * }</pre>
 *
 * <p>The table checks the fiber laid on it against these, so data packs can add more (another mod's camel hair, say). They stay
 * out of the recipe book. Coloured fiber (red wool, a black yak's fiber) felts into felt of its colour.
 */
public record FeltingRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<FeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FeltingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(FeltingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FeltingRecipe::result)
    ).apply(instance, FeltingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FeltingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FeltingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, FeltingRecipe::count,
            ItemStack.STREAM_CODEC, FeltingRecipe::result,
            FeltingRecipe::new);

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    /** The felt, coloured like the fiber if that had a colour and the felt can take one (blue wool felts blue). */
    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        ItemStack made = result.copy();
        DyeColor color = Dyeing.colorOf(input.item());
        return color != null && Dyeing.isDyeable(made) ? Dyeing.dyed(made, color) : made;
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
        return Felting.FELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Felting.FELTING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<FeltingRecipe> {
        @Override
        public MapCodec<FeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
