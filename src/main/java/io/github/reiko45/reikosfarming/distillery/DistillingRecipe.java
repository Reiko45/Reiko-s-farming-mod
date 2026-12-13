package io.github.reiko45.reikosfarming.distillery;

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
 * What a Copper Still boils down: {@code count} of {@code ingredient} distil into {@code result}, a bottle of young spirit.
 * Data files of type {@code reikosfarming:distilling}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:distilling",
 *   "ingredient": { "tag": "reikosfarming:wines" },
 *   "count": 3,
 *   "result": { "id": "reikosfarming:brandy" }
 * }
 * }</pre>
 *
 * <p>The still checks what it holds against these, so data packs can add more. For the spirit to age in a Spirit Cask,
 * give it an entry in data map {@code reikosfarming:ages_into} too. They stay out of the recipe book.
 */
public record DistillingRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<DistillingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(DistillingRecipe::ingredient),
            Codec.intRange(1, CopperStillBlockEntity.MAX_WASH).optionalFieldOf("count", 1).forGetter(DistillingRecipe::count),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DistillingRecipe::result)
    ).apply(instance, DistillingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DistillingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, DistillingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, DistillingRecipe::count,
            ItemStack.STREAM_CODEC, DistillingRecipe::result,
            DistillingRecipe::new);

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
        return Distilling.DISTILLING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Distilling.DISTILLING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<DistillingRecipe> {
        @Override
        public MapCodec<DistillingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DistillingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
