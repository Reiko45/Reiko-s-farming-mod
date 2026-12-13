package io.github.reiko45.reikosfarming.ferment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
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
 * What a Fermentation Crock turns its contents into. Each {@code ingredient} in the crock becomes
 * {@code result} (its count each) after {@code time} ticks. With {@code brine} it needs a bucket of
 * water in the crock, used up by the batch; with a {@code seasoning} it needs one of those in the
 * crock too, also used up. Data files of type {@code reikosfarming:fermenting}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:fermenting",
 *   "ingredient": { "tag": "c:crops/cabbage" },
 *   "seasoning": { "tag": "reikosfarming:kimchi_seasonings" },
 *   "brine": true,
 *   "time": 2400,
 *   "result": { "id": "reikosfarming:kimchi" }
 * }
 * }</pre>
 *
 * <p>With {@code "culture": true} the seasoning is a living culture, like a Kombucha Mother: it isn't used up, and
 * each batch grows another one beside it (up to the crock's 16).
 *
 * <p>When two recipes take the same ingredient, the one with a seasoning wins if the crock has it.
 * They stay out of the recipe book.
 */
public record FermentingRecipe(Ingredient ingredient, Optional<Ingredient> seasoning, boolean brine, int time, ItemStack result,
        boolean culture) implements Recipe<FermentingRecipe.Input> {
    public static final MapCodec<FermentingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FermentingRecipe::ingredient),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("seasoning").forGetter(FermentingRecipe::seasoning),
            Codec.BOOL.optionalFieldOf("brine", false).forGetter(FermentingRecipe::brine),
            Codec.intRange(1, 1_000_000).optionalFieldOf("time", 2400).forGetter(FermentingRecipe::time),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FermentingRecipe::result),
            Codec.BOOL.optionalFieldOf("culture", false).forGetter(FermentingRecipe::culture)
    ).apply(instance, FermentingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FermentingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FermentingRecipe::ingredient,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), FermentingRecipe::seasoning,
            ByteBufCodecs.BOOL, FermentingRecipe::brine,
            ByteBufCodecs.VAR_INT, FermentingRecipe::time,
            ItemStack.STREAM_CODEC, FermentingRecipe::result,
            ByteBufCodecs.BOOL, FermentingRecipe::culture,
            FermentingRecipe::new);

    /** A recipe whose seasoning (if it has one) is used up by the batch, as most are. */
    public FermentingRecipe(Ingredient ingredient, Optional<Ingredient> seasoning, boolean brine, int time, ItemStack result) {
        this(ingredient, seasoning, brine, time, result, false);
    }

    /** What's in a crock: the main ingredient and the seasoning (either may be empty). */
    public record Input(ItemStack ingredient, ItemStack seasoning) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? ingredient : seasoning;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.ingredient()) && seasoning.map(needed -> needed.test(input.seasoning())).orElse(true);
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copyWithCount(Math.min(result.getMaxStackSize(), result.getCount() * Math.max(1, input.ingredient().getCount())));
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
        return seasoning.map(needed -> NonNullList.of(Ingredient.EMPTY, ingredient, needed))
                .orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Fermentation.FERMENTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Fermentation.FERMENTING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<FermentingRecipe> {
        @Override
        public MapCodec<FermentingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FermentingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
