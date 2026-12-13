package io.github.reiko45.reikosfarming.bakery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What a Bakery Oven bakes: one each of {@code ingredients} (the same ingredient twice means two of it) bakes into
 * {@code result} in {@code time} ticks. The oven bakes a whole batch at once: as many sets of the ingredients as it holds, up
 * to {@code ovenBatchSize}. Data files of type {@code reikosfarming:baking}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:baking",
 *   "ingredients": [ { "tag": "c:batter" }, { "tag": "c:batter" }, { "tag": "reikosfarming:baking_sweeteners" } ],
 *   "result": { "id": "minecraft:cake" },
 *   "time": 1200
 * }
 * }</pre>
 *
 * <p>The time defaults to 600 ticks (half a minute). Each ingredient goes in its own slot of the oven, and the oven takes a
 * recipe only when everything in it is used. Besides these, the oven bakes anything crafted with HarvestCraft's bakeware
 * (see {@link OvenRecipes}). They stay out of the recipe book.
 */
public record BakingRecipe(List<Ingredient> ingredients, ItemStack result, int time) implements Recipe<BakingRecipe.Input> {
    public static final int DEFAULT_TIME = 600;
    public static final MapCodec<BakingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.listOf(1, BakeryOvenBlockEntity.INGREDIENT_SLOTS).fieldOf("ingredients").forGetter(BakingRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(BakingRecipe::result),
            Codec.intRange(1, OvenRecipes.MAX_TIME).optionalFieldOf("time", DEFAULT_TIME).forGetter(BakingRecipe::time)
    ).apply(instance, BakingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BakingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), BakingRecipe::ingredients,
            ItemStack.STREAM_CODEC, BakingRecipe::result,
            ByteBufCodecs.VAR_INT, BakingRecipe::time,
            BakingRecipe::new);

    /** What's in a Bakery Oven's ingredient slots. */
    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    /** Whether what's in the oven makes at least one of this, with nothing left over that the recipe doesn't use. */
    @Override
    public boolean matches(Input input, Level level) {
        return OvenRecipes.batches(ingredients, input.items(), Integer.MAX_VALUE, null) > 0;
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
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
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Bakery.BAKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Bakery.BAKING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<BakingRecipe> {
        @Override
        public MapCodec<BakingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BakingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
