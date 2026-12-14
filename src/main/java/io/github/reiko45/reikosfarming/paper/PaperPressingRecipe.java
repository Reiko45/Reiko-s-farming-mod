package io.github.reiko45.reikosfarming.paper;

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
 * What a Paper Press makes: {@code count} of {@code pulp}, beaten with {@code water} millibuckets of water and pressed in the
 * {@code frame} fitted to the press, make {@code result}. Data files of type {@code reikosfarming:paper_pressing}, for
 * example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:paper_pressing",
 *   "frame": "sheet",
 *   "pulp": { "item": "minecraft:sugar_cane" },
 *   "count": 3,
 *   "water": 250,
 *   "result": { "id": "minecraft:paper", "count": 4 }
 * }
 * }</pre>
 *
 * <p>The count defaults to one and the water to 250. A recipe for the {@code packet} frame makes Seed Packets: each one the
 * press makes holds {@code seedPacketSeeds} of the seeds in it. The press checks what it holds against these, so data packs
 * can add more. They stay out of the recipe book.
 */
public record PaperPressingRecipe(PaperFrame frame, Ingredient pulp, int count, int water, ItemStack result)
        implements Recipe<PaperPressingRecipe.Input> {
    public static final int DEFAULT_WATER = 250;

    public static final MapCodec<PaperPressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            PaperFrame.CODEC.fieldOf("frame").forGetter(PaperPressingRecipe::frame),
            Ingredient.CODEC_NONEMPTY.fieldOf("pulp").forGetter(PaperPressingRecipe::pulp),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(PaperPressingRecipe::count),
            Codec.intRange(0, PaperPressBlockEntity.CAPACITY).optionalFieldOf("water", DEFAULT_WATER).forGetter(PaperPressingRecipe::water),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(PaperPressingRecipe::result)
    ).apply(instance, PaperPressingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaperPressingRecipe> STREAM_CODEC = StreamCodec.composite(
            PaperFrame.STREAM_CODEC.cast(), PaperPressingRecipe::frame,
            Ingredient.CONTENTS_STREAM_CODEC, PaperPressingRecipe::pulp,
            ByteBufCodecs.VAR_INT, PaperPressingRecipe::count,
            ByteBufCodecs.VAR_INT, PaperPressingRecipe::water,
            ItemStack.STREAM_CODEC, PaperPressingRecipe::result,
            PaperPressingRecipe::new);

    /** What's in a Paper Press: the pulp in its vat and the frame fitted to it. */
    public record Input(ItemStack pulp, PaperFrame frame) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return pulp;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    /** Whether this recipe takes what's in the press, however much of it there is. */
    @Override
    public boolean matches(Input input, Level level) {
        return frame == input.frame() && pulp.test(input.pulp());
    }

    /** Whether there's enough pulp for a batch. */
    public boolean enoughFor(Input input) {
        return input.pulp().getCount() >= count;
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
        return NonNullList.of(Ingredient.EMPTY, pulp);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Papermaking.PAPER_PRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Papermaking.PAPER_PRESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<PaperPressingRecipe> {
        @Override
        public MapCodec<PaperPressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PaperPressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
