package io.github.reiko45.reikosfarming.textiles;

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
 * What a Weaving Loom weaves out of fiber: {@code count} of {@code ingredient} make {@code result}, after
 * {@code passes} throws of the shuttle. Data files of type {@code reikosfarming:weaving}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:weaving",
 *   "ingredient": { "tag": "c:fiber/flax" },
 *   "count": 3,
 *   "passes": 4,
 *   "result": { "id": "reikosfarming:linen", "count": 1 }
 * }
 * }</pre>
 *
 * <p>The loom checks the fiber it holds against these, so data packs can add more. They stay out of the recipe book.
 * Coloured fiber (dyed wool) weaves into cloth of its colour, unless the recipe says {@code "dyes_result": false}: Denim is woven
 * from blue thread, and comes out Denim, not blue Denim.
 */
public record WeavingRecipe(Ingredient ingredient, int count, int passes, ItemStack result, boolean dyesResult)
        implements Recipe<SingleRecipeInput> {
    /** Throws of the shuttle a recipe takes when its file doesn't say. */
    public static final int DEFAULT_PASSES = 4;

    public static final MapCodec<WeavingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(WeavingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(WeavingRecipe::count),
            Codec.intRange(1, 64).optionalFieldOf("passes", DEFAULT_PASSES).forGetter(WeavingRecipe::passes),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WeavingRecipe::result),
            Codec.BOOL.optionalFieldOf("dyes_result", true).forGetter(WeavingRecipe::dyesResult)
    ).apply(instance, WeavingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, WeavingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, WeavingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, WeavingRecipe::count,
            ByteBufCodecs.VAR_INT, WeavingRecipe::passes,
            ItemStack.STREAM_CODEC, WeavingRecipe::result,
            ByteBufCodecs.BOOL, WeavingRecipe::dyesResult,
            WeavingRecipe::new);

    /** A recipe whose cloth takes the colour of dyed fiber. */
    public WeavingRecipe(Ingredient ingredient, int count, int passes, ItemStack result) {
        this(ingredient, count, passes, result, true);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    /**
     * The result; coloured like what was woven if that had a colour and the result can take one (blue wool weaves blue cloth), unless
     * this recipe keeps its result's own colour.
     */
    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        ItemStack made = result.copy();
        DyeColor color = dyesResult ? Dyeing.colorOf(input.item()) : null;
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
        return Textiles.WEAVING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Textiles.WEAVING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<WeavingRecipe> {
        @Override
        public MapCodec<WeavingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WeavingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
