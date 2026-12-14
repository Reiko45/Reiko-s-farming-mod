package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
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
 * What a Butter Churn makes from what is poured into it, and how many plunges of the dasher it
 * takes. Churning recipes are data, so data packs can add more:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:churning",
 *   "ingredient": { "tag": "reikosfarming:dairy_milk" },
 *   "result": { "id": "reikosfarming:butter", "count": 2 },
 *   "churns": 8,
 *   "buttermilk": 2
 * }
 * }</pre>
 *
 * <p>{@code buttermilk} is how many bottles of buttermilk each one churned leaves behind in the churn (none if it doesn't say),
 * drawn off with glass bottles.
 *
 * The mod's own butter recipe carries a {@code neoforge:mod_loaded} condition: with HarvestCraft 2
 * Food Core installed the churn makes HarvestCraft's Butter instead of ours. Each poured item is
 * used up and gives back what crafting would (a milk bucket gives back its bucket).
 */
public record ChurningRecipe(Ingredient ingredient, ItemStack result, int churns, int buttermilk) implements Recipe<SingleRecipeInput> {
    /** Plunges a recipe takes when it doesn't say. */
    public static final int DEFAULT_CHURNS = 8;

    public static final MapCodec<ChurningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ChurningRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ChurningRecipe::result),
            Codec.intRange(1, 1000).optionalFieldOf("churns", DEFAULT_CHURNS).forGetter(ChurningRecipe::churns),
            Codec.intRange(0, 64).optionalFieldOf("buttermilk", 0).forGetter(ChurningRecipe::buttermilk)
    ).apply(instance, ChurningRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChurningRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ChurningRecipe::ingredient,
            ItemStack.STREAM_CODEC, ChurningRecipe::result,
            ByteBufCodecs.VAR_INT, ChurningRecipe::churns,
            ByteBufCodecs.VAR_INT, ChurningRecipe::buttermilk,
            ChurningRecipe::new);

    /** A recipe that leaves no buttermilk. */
    public ChurningRecipe(Ingredient ingredient, ItemStack result, int churns) {
        this(ingredient, result, churns, 0);
    }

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
    public ItemStack getToastSymbol() {
        return new ItemStack(Dairy.BUTTER_CHURN_ITEM.get());
    }

    /** Not a crafting recipe: kept out of the recipe book, which has no page for churning. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Dairy.CHURNING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Dairy.CHURNING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<ChurningRecipe> {
        @Override
        public MapCodec<ChurningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ChurningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
