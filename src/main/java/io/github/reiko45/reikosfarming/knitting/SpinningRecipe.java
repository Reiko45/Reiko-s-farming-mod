package io.github.reiko45.reikosfarming.knitting;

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
 * What a Spinning Wheel spins: {@code count} of {@code ingredient} make {@code result}, after {@code spins} turns of the
 * wheel. Data files of type {@code reikosfarming:spinning}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:spinning",
 *   "ingredient": { "tag": "minecraft:wool" },
 *   "count": 1,
 *   "spins": 4,
 *   "result": { "id": "reikosfarming:wool_yarn", "count": 4 }
 * }
 * }</pre>
 *
 * <p>The wheel checks the fiber it holds against these, so data packs can add more. They stay out of the recipe book.
 * Coloured fiber (blue wool, a brown llama's fiber) spins into yarn of its colour.
 */
public record SpinningRecipe(Ingredient ingredient, int count, int spins, ItemStack result) implements Recipe<SingleRecipeInput> {
    /** Turns of the wheel a recipe takes when its file doesn't say. */
    public static final int DEFAULT_SPINS = 4;

    public static final MapCodec<SpinningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(SpinningRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(SpinningRecipe::count),
            Codec.intRange(1, 64).optionalFieldOf("spins", DEFAULT_SPINS).forGetter(SpinningRecipe::spins),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SpinningRecipe::result)
    ).apply(instance, SpinningRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpinningRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SpinningRecipe::ingredient,
            ByteBufCodecs.VAR_INT, SpinningRecipe::count,
            ByteBufCodecs.VAR_INT, SpinningRecipe::spins,
            ItemStack.STREAM_CODEC, SpinningRecipe::result,
            SpinningRecipe::new);

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    /**
     * The result, coloured like what was spun if that had a colour and the result can take one (blue wool spins blue yarn), and in
     * the natural shade of alpaca fiber (fawn fiber spins fawn yarn).
     */
    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        ItemStack made = result.copy();
        DyeColor color = Dyeing.colorOf(input.item());
        if (color != null && Dyeing.isDyeable(made)) {
            return Dyeing.dyed(made, color);
        }
        io.github.reiko45.reikosfarming.alpaca.AlpacaShade shade = io.github.reiko45.reikosfarming.alpaca.Alpacas.shadeOf(input.item());
        if (shade != null) {
            made.set(io.github.reiko45.reikosfarming.alpaca.Alpacas.SHADE.get(), shade);
        }
        return made;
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
        return Knitting.SPINNING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Knitting.SPINNING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<SpinningRecipe> {
        @Override
        public MapCodec<SpinningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SpinningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
