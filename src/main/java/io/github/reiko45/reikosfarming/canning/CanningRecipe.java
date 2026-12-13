package io.github.reiko45.reikosfarming.canning;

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
 * What a Canning Stove puts up: {@code count} of {@code ingredient}, with {@code sweetener_count} of {@code sweetener} if it
 * needs one, fill as many jars as {@code result} has, each jar taking an empty Glass Jar. Data files of type
 * {@code reikosfarming:canning}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:canning",
 *   "ingredient": { "tag": "reikosfarming:jam_berries" },
 *   "count": 2,
 *   "sweetener": { "tag": "reikosfarming:canning_sweeteners" },
 *   "result": { "id": "reikosfarming:berry_jam" }
 * }
 * }</pre>
 *
 * <p>{@code sweetener_count} is 1 if it's left out, and {@code time} (ticks a batch takes) 400. The stove checks what it holds
 * against these, so data packs can add more. They stay out of the recipe book.
 */
public record CanningRecipe(Ingredient ingredient, int count, Optional<Ingredient> sweetener, int sweetenerCount, ItemStack result,
        int time) implements Recipe<CanningRecipe.Input> {
    /** Ticks a batch takes when a recipe doesn't say. */
    public static final int DEFAULT_TIME = 400;

    public static final MapCodec<CanningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CanningRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(CanningRecipe::count),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("sweetener").forGetter(CanningRecipe::sweetener),
            Codec.intRange(1, 64).optionalFieldOf("sweetener_count", 1).forGetter(CanningRecipe::sweetenerCount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CanningRecipe::result),
            Codec.intRange(1, 72000).optionalFieldOf("time", DEFAULT_TIME).forGetter(CanningRecipe::time)
    ).apply(instance, CanningRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CanningRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CanningRecipe::ingredient,
            ByteBufCodecs.VAR_INT, CanningRecipe::count,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), CanningRecipe::sweetener,
            ByteBufCodecs.VAR_INT, CanningRecipe::sweetenerCount,
            ItemStack.STREAM_CODEC, CanningRecipe::result,
            ByteBufCodecs.VAR_INT, CanningRecipe::time,
            CanningRecipe::new);

    /** What's in a Canning Stove's fruit and sugar slots. */
    public record Input(ItemStack ingredient, ItemStack sweetener) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? ingredient : sweetener;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    /** Whether it needs something sweet as well. */
    public boolean needsSweetener() {
        return sweetener.isPresent();
    }

    /** Whether {@code stack} sweetens it. False for a recipe that needs no sweetener. */
    public boolean sweetenedBy(ItemStack stack) {
        return !stack.isEmpty() && sweetener.isPresent() && sweetener.get().test(stack);
    }

    /** How many jars one set of ingredients fills: the result's count. */
    public int jars() {
        return Math.max(1, result.getCount());
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.ingredient()) && (!needsSweetener() || sweetenedBy(input.sweetener()));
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
        return sweetener.map(sweet -> NonNullList.of(Ingredient.EMPTY, ingredient, sweet))
                .orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Canning.CANNING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Canning.CANNING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CanningRecipe> {
        @Override
        public MapCodec<CanningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CanningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
