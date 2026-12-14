package io.github.reiko45.reikosfarming.hearth;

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
 * What bakes on the floor of a Stone Hearth Oven: one {@code ingredient}, laid on the hearth, bakes into {@code result} after
 * {@code time} ticks with the dome at least {@code heat} hot. Below that it waits, keeping what it has baked so far. Data files
 * of type {@code reikosfarming:hearth_baking}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:hearth_baking",
 *   "ingredient": { "tag": "c:dough" },
 *   "result": { "id": "reikosfarming:country_loaf" },
 *   "heat": "hot",
 *   "time": 600
 * }
 * }</pre>
 *
 * <p>{@code heat} is {@code warm}, {@code hot} (the default) or {@code searing}; {@code time} defaults to 600 ticks. The hearth
 * takes only what one of these bakes, so data packs can add more. They stay out of the recipe book.
 */
public record HearthBakingRecipe(Ingredient ingredient, ItemStack result, HeatLevel heat, int time) implements Recipe<SingleRecipeInput> {
    public static final int DEFAULT_TIME = 600;
    public static final MapCodec<HearthBakingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(HearthBakingRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(HearthBakingRecipe::result),
            HeatLevel.CODEC.optionalFieldOf("heat", HeatLevel.HOT).forGetter(HearthBakingRecipe::heat),
            Codec.intRange(1, 72000).optionalFieldOf("time", DEFAULT_TIME).forGetter(HearthBakingRecipe::time)
    ).apply(instance, HearthBakingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, HearthBakingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, HearthBakingRecipe::ingredient,
            ItemStack.STREAM_CODEC, HearthBakingRecipe::result,
            HeatLevel.STREAM_CODEC, HearthBakingRecipe::heat,
            ByteBufCodecs.VAR_INT, HearthBakingRecipe::time,
            HearthBakingRecipe::new);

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
        return Hearth.HEARTH_BAKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Hearth.HEARTH_BAKING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<HearthBakingRecipe> {
        @Override
        public MapCodec<HearthBakingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, HearthBakingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
