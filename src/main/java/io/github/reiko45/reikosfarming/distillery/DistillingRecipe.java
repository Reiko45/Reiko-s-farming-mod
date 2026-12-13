package io.github.reiko45.reikosfarming.distillery;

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
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What a Copper Still boils down: {@code count} of {@code ingredient} distil into {@code result}, a bottle (or a few) of
 * young spirit. With a {@code botanical} it needs one of those in the still's basket too, used up by each run: Charcoal
 * filters a wash into Vodka, Gin Botanicals flavour Vodka into Gin, spices make Spiced Rum. Data files of type
 * {@code reikosfarming:distilling}, for example:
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
 * <p>The still checks what it holds against these, so data packs can add more. When two recipes take the same wash, the one
 * with a botanical wins if the basket holds it. For the spirit to age in a Spirit Cask, give it an entry in data map
 * {@code reikosfarming:ages_into} too. They stay out of the recipe book.
 */
public record DistillingRecipe(Ingredient ingredient, int count, Optional<Ingredient> botanical, ItemStack result)
        implements Recipe<DistillingRecipe.Input> {
    public static final MapCodec<DistillingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(DistillingRecipe::ingredient),
            Codec.intRange(1, CopperStillBlockEntity.MAX_WASH).optionalFieldOf("count", 1).forGetter(DistillingRecipe::count),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("botanical").forGetter(DistillingRecipe::botanical),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DistillingRecipe::result)
    ).apply(instance, DistillingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DistillingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, DistillingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, DistillingRecipe::count,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), DistillingRecipe::botanical,
            ItemStack.STREAM_CODEC, DistillingRecipe::result,
            DistillingRecipe::new);

    /** A recipe with no botanical. */
    public DistillingRecipe(Ingredient ingredient, int count, ItemStack result) {
        this(ingredient, count, Optional.empty(), result);
    }

    /** What's in a still: the wash in the pot and the botanical in the basket (either may be empty). */
    public record Input(ItemStack wash, ItemStack botanical) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> wash;
                case 1 -> botanical;
                default -> throw new IllegalArgumentException("No item at " + index);
            };
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.wash()) && botanical.map(needed -> needed.test(input.botanical())).orElse(true);
    }

    /** Whether {@code stack} is the wash this recipe boils, whatever is in the basket. */
    public boolean takesWash(ItemStack stack) {
        return ingredient.test(stack);
    }

    /** Whether {@code stack} goes in the basket for this recipe. */
    public boolean takesBotanical(ItemStack stack) {
        return botanical.isPresent() && !stack.isEmpty() && botanical.get().test(stack);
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
        return botanical.map(needed -> NonNullList.of(Ingredient.EMPTY, ingredient, needed))
                .orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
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
