package io.github.reiko45.reikosfarming.pasta;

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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What a Pasta Maker rolls out of flour and eggs: {@code flour_count} of {@code flour} and {@code egg_count} of {@code egg},
 * cut by the {@code cutter} fitted to it, make {@code result}. Data files of type {@code reikosfarming:pasta_making}, for
 * example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:pasta_making",
 *   "flour": { "tag": "c:flour" },
 *   "egg": { "tag": "c:eggs" },
 *   "cutter": "noodles",
 *   "result": { "id": "reikosfarming:noodles", "count": 2 }
 * }
 * }</pre>
 *
 * <p>The counts default to one. The maker checks what it holds against these, so data packs can add more. They stay out of
 * the recipe book.
 */
public record PastaMakingRecipe(Ingredient flour, int flourCount, Ingredient egg, int eggCount, PastaCutter cutter, ItemStack result)
        implements Recipe<PastaMakingRecipe.Input> {
    public static final MapCodec<PastaMakingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("flour").forGetter(PastaMakingRecipe::flour),
            Codec.intRange(1, 64).optionalFieldOf("flour_count", 1).forGetter(PastaMakingRecipe::flourCount),
            Ingredient.CODEC_NONEMPTY.fieldOf("egg").forGetter(PastaMakingRecipe::egg),
            Codec.intRange(1, 64).optionalFieldOf("egg_count", 1).forGetter(PastaMakingRecipe::eggCount),
            PastaCutter.CODEC.fieldOf("cutter").forGetter(PastaMakingRecipe::cutter),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(PastaMakingRecipe::result)
    ).apply(instance, PastaMakingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PastaMakingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, PastaMakingRecipe::flour,
            ByteBufCodecs.VAR_INT, PastaMakingRecipe::flourCount,
            Ingredient.CONTENTS_STREAM_CODEC, PastaMakingRecipe::egg,
            ByteBufCodecs.VAR_INT, PastaMakingRecipe::eggCount,
            PastaCutter.STREAM_CODEC.cast(), PastaMakingRecipe::cutter,
            ItemStack.STREAM_CODEC, PastaMakingRecipe::result,
            PastaMakingRecipe::new);

    /** What's in a Pasta Maker: its flour, its eggs and the cutter fitted to it. */
    public record Input(ItemStack flour, ItemStack egg, PastaCutter cutter) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? flour : egg;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    /** Whether this recipe takes what's in the maker, however much of it there is. */
    @Override
    public boolean matches(Input input, Level level) {
        return cutter == input.cutter() && flour.test(input.flour()) && egg.test(input.egg());
    }

    /** Whether there's enough of each for a batch. */
    public boolean enoughFor(Input input) {
        return input.flour().getCount() >= flourCount && input.egg().getCount() >= eggCount;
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
        return NonNullList.of(Ingredient.EMPTY, flour, egg);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return PastaMaking.PASTA_MAKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return PastaMaking.PASTA_MAKING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<PastaMakingRecipe> {
        @Override
        public MapCodec<PastaMakingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PastaMakingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
