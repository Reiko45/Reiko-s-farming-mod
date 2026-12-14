package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Something a Sewing Table sews: {@code cloth_count} of {@code cloth} (and, if {@code trim_count} is more than 0, that many of a
 * second cloth for the trim) with {@code thread_count} {@code thread}, into {@code result}. What comes out takes the colours of
 * the cloth (see {@link FabricColors}); with nothing in the trim slot, the trim comes from the main cloth too, all one colour.
 * Data files of type {@code reikosfarming:sewing}:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:sewing",
 *   "cloth": { "tag": "reikosfarming:cloth" },
 *   "cloth_count": 2,
 *   "trim_count": 2,
 *   "thread": { "tag": "reikosfarming:sewing_thread" },
 *   "thread_count": 2,
 *   "result": { "id": "reikosfarming:star_quilt" }
 * }
 * }</pre>
 *
 * <p>The table lists every sewing recipe as a pattern to pick, in the order of their ids. They stay out of the recipe book.
 */
public record SewingRecipe(Ingredient cloth, int clothCount, int trimCount, Ingredient thread, int threadCount, ItemStack result)
        implements Recipe<SewingRecipe.Input> {
    public static final MapCodec<SewingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("cloth").forGetter(SewingRecipe::cloth),
            Codec.intRange(1, 64).optionalFieldOf("cloth_count", 1).forGetter(SewingRecipe::clothCount),
            Codec.intRange(0, 64).optionalFieldOf("trim_count", 0).forGetter(SewingRecipe::trimCount),
            Ingredient.CODEC_NONEMPTY.fieldOf("thread").forGetter(SewingRecipe::thread),
            Codec.intRange(0, 64).optionalFieldOf("thread_count", 1).forGetter(SewingRecipe::threadCount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SewingRecipe::result)
    ).apply(instance, SewingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SewingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SewingRecipe::cloth,
            ByteBufCodecs.VAR_INT, SewingRecipe::clothCount,
            ByteBufCodecs.VAR_INT, SewingRecipe::trimCount,
            Ingredient.CONTENTS_STREAM_CODEC, SewingRecipe::thread,
            ByteBufCodecs.VAR_INT, SewingRecipe::threadCount,
            ItemStack.STREAM_CODEC, SewingRecipe::result,
            SewingRecipe::new);

    /** What's on the table: the main cloth, the trim cloth and the thread (any may be empty). */
    public record Input(ItemStack cloth, ItemStack trim, ItemStack thread) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> cloth;
                case 1 -> trim;
                default -> thread;
            };
        }

        @Override
        public int size() {
            return 3;
        }
    }

    /** Whether the trim comes from the trim slot: it holds enough of a cloth this takes. */
    public boolean trimFromTrimSlot(Input input) {
        return trimCount > 0 && !input.trim().isEmpty() && cloth.test(input.trim()) && input.trim().getCount() >= trimCount;
    }

    /** How much of the main cloth this uses up: its own count, and the trim's too if the trim slot can't give it. */
    public int clothNeeded(Input input) {
        return clothCount + (trimCount > 0 && !trimFromTrimSlot(input) ? trimCount : 0);
    }

    @Override
    public boolean matches(Input input, Level level) {
        return !input.cloth().isEmpty() && cloth.test(input.cloth()) && input.cloth().getCount() >= clothNeeded(input)
                && (threadCount == 0 || !input.thread().isEmpty() && thread.test(input.thread()) && input.thread().getCount() >= threadCount);
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return colored(input);
    }

    /**
     * {@link #result} in the colours of what's on the table, whether or not there's enough of it: the main cloth's, and the trim
     * slot's for the trim if it holds a cloth this takes. With no cloth on the table, it's undyed linen.
     */
    public ItemStack colored(Input input) {
        ItemStack stack = result.copy();
        if (input.cloth().isEmpty() || !cloth.test(input.cloth())) {
            return stack;
        }
        int main = FabricColors.clothColor(input.cloth());
        boolean ownTrim = trimCount > 0 && !input.trim().isEmpty() && cloth.test(input.trim());
        int trim = ownTrim ? FabricColors.clothColor(input.trim()) : main;
        if (stack.has(Sewing.FABRIC_COLORS.get())) {
            stack.set(Sewing.FABRIC_COLORS.get(), new FabricColors(main, trim));
        }
        // Dyeable clothes (the overalls) take the colour of dyed cloth, and keep their own (denim) when it's plain.
        if (stack.is(ItemTags.DYEABLE) && io.github.reiko45.reikosfarming.dyeing.Dyeing.colorOf(input.cloth()) != null) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(main, false));
        }
        return stack;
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
        return NonNullList.of(Ingredient.EMPTY, cloth, thread);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Sewing.SEWING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Sewing.SEWING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<SewingRecipe> {
        @Override
        public MapCodec<SewingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SewingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
