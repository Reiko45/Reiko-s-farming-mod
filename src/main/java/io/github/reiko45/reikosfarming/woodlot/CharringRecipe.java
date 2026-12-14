package io.github.reiko45.reikosfarming.woodlot;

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
 * What a Charcoal Kiln chars wood into: every {@code count} of {@code ingredient} smoulder into {@code result}. Data files of type
 * {@code reikosfarming:charring}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:charring",
 *   "ingredient": { "item": "reikosfarming:firewood" },
 *   "count": 2,
 *   "result": { "id": "minecraft:charcoal", "count": 1 }
 * }
 * }</pre>
 *
 * <p>The kiln only takes wood one of these chars, so data packs can add more. They stay out of the recipe book.
 */
public record CharringRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<CharringRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CharringRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(CharringRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CharringRecipe::result)
    ).apply(instance, CharringRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CharringRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CharringRecipe::ingredient,
            ByteBufCodecs.VAR_INT, CharringRecipe::count,
            ItemStack.STREAM_CODEC, CharringRecipe::result,
            CharringRecipe::new);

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
        return Woodlot.CHARRING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Woodlot.CHARRING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CharringRecipe> {
        @Override
        public MapCodec<CharringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CharringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
