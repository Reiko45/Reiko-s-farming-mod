package io.github.reiko45.reikosfarming.soy;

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
 * What a Tofu Press makes: {@code count} of {@code ingredient} ground with {@code water} millibuckets of water into
 * {@code result}, with {@code byproduct} (okara) left over. It's made with the {@code mold} fitted; with a
 * {@code coagulant}, the press needs one of those too, used up by the batch. Data files of type
 * {@code reikosfarming:tofu_pressing}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:tofu_pressing",
 *   "ingredient": { "tag": "c:crops/soybean" },
 *   "count": 2,
 *   "water": 250,
 *   "coagulant": { "tag": "reikosfarming:tofu_coagulants" },
 *   "mold": "firm",
 *   "result": { "id": "reikosfarming:firm_tofu", "count": 3 },
 *   "byproduct": { "id": "reikosfarming:okara" }
 * }
 * }</pre>
 *
 * <p>The count defaults to 1, the water to 250, the mold to {@code none}; the coagulant and the byproduct can be left out.
 * The press checks what it holds against these, so data packs can add more. They stay out of the recipe book.
 */
public record TofuPressingRecipe(Ingredient ingredient, int count, int water, Optional<Ingredient> coagulant, TofuMold mold,
        ItemStack result, ItemStack byproduct) implements Recipe<TofuPressingRecipe.Input> {
    public static final int DEFAULT_WATER = 250;
    public static final MapCodec<TofuPressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(TofuPressingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(TofuPressingRecipe::count),
            Codec.intRange(0, TofuPressBlockEntity.CAPACITY).optionalFieldOf("water", DEFAULT_WATER).forGetter(TofuPressingRecipe::water),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("coagulant").forGetter(TofuPressingRecipe::coagulant),
            TofuMold.CODEC.optionalFieldOf("mold", TofuMold.NONE).forGetter(TofuPressingRecipe::mold),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(TofuPressingRecipe::result),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(TofuPressingRecipe::byproduct)
    ).apply(instance, TofuPressingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TofuPressingRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient());
                ByteBufCodecs.VAR_INT.encode(buffer, recipe.count());
                ByteBufCodecs.VAR_INT.encode(buffer, recipe.water());
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).encode(buffer, recipe.coagulant());
                TofuMold.STREAM_CODEC.encode(buffer, recipe.mold());
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.byproduct());
            },
            buffer -> new TofuPressingRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).decode(buffer),
                    TofuMold.STREAM_CODEC.decode(buffer),
                    ItemStack.STREAM_CODEC.decode(buffer),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)));

    /** What's in a Tofu Press: its beans, its coagulant and the mold fitted to it. */
    public record Input(ItemStack beans, ItemStack coagulant, TofuMold mold) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? beans : coagulant;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    /** Whether this recipe takes the beans with the mold fitted, whatever coagulant there is. */
    public boolean takes(Input input) {
        return mold == input.mold() && ingredient.test(input.beans());
    }

    /** Whether this recipe takes what's in the press, however much of it there is. */
    @Override
    public boolean matches(Input input, Level level) {
        return takes(input) && coagulant.map(c -> c.test(input.coagulant())).orElse(true);
    }

    /** Whether there are enough beans (and a coagulant, if it needs one) for a batch. */
    public boolean enoughFor(Input input) {
        return input.beans().getCount() >= count && (coagulant.isEmpty() || !input.coagulant().isEmpty());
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
        return coagulant.map(c -> NonNullList.of(Ingredient.EMPTY, ingredient, c)).orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SoyFoods.TOFU_PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return SoyFoods.TOFU_PRESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<TofuPressingRecipe> {
        @Override
        public MapCodec<TofuPressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TofuPressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
