package io.github.reiko45.reikosfarming.pottery;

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
 * What a Pottery Kiln fires: each piece of {@code ingredient} on a shelf becomes {@code result} after {@code time} ticks of heat
 * (at {@code potteryKilnSpeed} 1). Data files of type {@code reikosfarming:firing}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:firing",
 *   "ingredient": { "item": "reikosfarming:unfired_jug" },
 *   "result": { "id": "reikosfarming:clay_jug", "count": 1 },
 *   "time": 600
 * }
 * }</pre>
 *
 * <p>The kiln only takes what one of these fires, so data packs can add more. They stay out of the recipe book.
 */
public record FiringRecipe(Ingredient ingredient, ItemStack result, int time) implements Recipe<SingleRecipeInput> {
    /** Greenware fires in half a minute. */
    public static final int GREENWARE_TIME = 600;
    /** Clay into bricks or terracotta, and terracotta into glazed terracotta, in twenty seconds. */
    public static final int CLAY_TIME = 400;

    public static final MapCodec<FiringRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FiringRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FiringRecipe::result),
            Codec.intRange(1, 72000).optionalFieldOf("time", GREENWARE_TIME).forGetter(FiringRecipe::time)
    ).apply(instance, FiringRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FiringRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FiringRecipe::ingredient,
            ItemStack.STREAM_CODEC, FiringRecipe::result,
            ByteBufCodecs.VAR_INT, FiringRecipe::time,
            FiringRecipe::new);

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
        return Pottery.FIRING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Pottery.FIRING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<FiringRecipe> {
        @Override
        public MapCodec<FiringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FiringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
