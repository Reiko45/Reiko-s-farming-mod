package io.github.reiko45.reikosfarming.smithy;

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
 * What a Blacksmith's Forge forges: {@code count} of {@code ingredient}, with {@code extra_count} of {@code extra} if it needs
 * something else as well, worked at forging heat for {@code time} ticks into {@code result}. The two go in the forge's two
 * metal slots, either way round. Data files of type {@code reikosfarming:forging}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:forging",
 *   "ingredient": { "tag": "c:ingots/iron" },
 *   "extra": { "tag": "minecraft:coals" },
 *   "result": { "id": "reikosfarming:steel_ingot" },
 *   "time": 200
 * }
 * }</pre>
 *
 * <p>{@code count} and {@code extra_count} are 1 if they're left out, and {@code time} {@value #DEFAULT_TIME}. A recipe without
 * an {@code extra} only works while the forge's other metal slot is empty. They stay out of the recipe book.
 */
public record ForgingRecipe(Ingredient ingredient, int count, Optional<Ingredient> extra, int extraCount, ItemStack result, int time)
        implements Recipe<ForgingRecipe.Input> {
    /** Ticks at forging heat a recipe takes when it doesn't say: ten seconds. */
    public static final int DEFAULT_TIME = 200;

    public static final MapCodec<ForgingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ForgingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ForgingRecipe::count),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("extra").forGetter(ForgingRecipe::extra),
            Codec.intRange(1, 64).optionalFieldOf("extra_count", 1).forGetter(ForgingRecipe::extraCount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ForgingRecipe::result),
            Codec.intRange(1, 72000).optionalFieldOf("time", DEFAULT_TIME).forGetter(ForgingRecipe::time)
    ).apply(instance, ForgingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ForgingRecipe::ingredient,
            ByteBufCodecs.VAR_INT, ForgingRecipe::count,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), ForgingRecipe::extra,
            ByteBufCodecs.VAR_INT, ForgingRecipe::extraCount,
            ItemStack.STREAM_CODEC, ForgingRecipe::result,
            ByteBufCodecs.VAR_INT, ForgingRecipe::time,
            ForgingRecipe::new);

    /** What's in the forge's two metal slots. */
    public record Input(ItemStack first, ItemStack second) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? first : second;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    /**
     * Which way round {@code first} and {@code second} make this, enough of each: {@code false} with the ingredient first,
     * {@code true} with it second, or empty if they don't make it at all.
     */
    public Optional<Boolean> order(ItemStack first, ItemStack second) {
        if (fits(first, second)) {
            return Optional.of(false);
        }
        if (fits(second, first)) {
            return Optional.of(true);
        }
        return Optional.empty();
    }

    private boolean fits(ItemStack main, ItemStack other) {
        if (main.isEmpty() || !ingredient.test(main) || main.getCount() < count) {
            return false;
        }
        return extra.map(needed -> !other.isEmpty() && needed.test(other) && other.getCount() >= extraCount).orElse(other.isEmpty());
    }

    /** Whether {@code stack} goes into it at all, as the ingredient or the extra. */
    public boolean uses(ItemStack stack) {
        return !stack.isEmpty() && (ingredient.test(stack) || extra.isPresent() && extra.get().test(stack));
    }

    @Override
    public boolean matches(Input input, Level level) {
        return order(input.first(), input.second()).isPresent();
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
        return extra.map(more -> NonNullList.of(Ingredient.EMPTY, ingredient, more))
                .orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Smithy.FORGING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Smithy.FORGING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<ForgingRecipe> {
        @Override
        public MapCodec<ForgingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
