package io.github.reiko45.reikosfarming.teahouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What a Teapot steeps: one {@code tea} (a helping of loose tea) in hot water from the kettle becomes {@code result}, as many cups
 * as its count, after {@code time} ticks ({@code teaSteepTime} in the common config when it's 0). With a {@code stewed} result, tea
 * left sitting in the pot for {@code teaStewTime} more ticks turns into that. Data files of type {@code reikosfarming:steeping}:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:steeping",
 *   "tea": { "item": "reikosfarming:chai_blend" },
 *   "result": { "id": "reikosfarming:chai", "count": 4 }
 * }
 * }</pre>
 *
 * <p>They stay out of the recipe book.
 */
public record SteepingRecipe(Ingredient tea, ItemStack result, Optional<ItemStack> stewed, int time)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<SteepingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("tea").forGetter(SteepingRecipe::tea),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SteepingRecipe::result),
            ItemStack.STRICT_CODEC.optionalFieldOf("stewed").forGetter(SteepingRecipe::stewed),
            Codec.intRange(0, 1_000_000).optionalFieldOf("time", 0).forGetter(SteepingRecipe::time)
    ).apply(instance, SteepingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SteepingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SteepingRecipe::tea,
            ItemStack.STREAM_CODEC, SteepingRecipe::result,
            ByteBufCodecs.optional(ItemStack.STREAM_CODEC), SteepingRecipe::stewed,
            ByteBufCodecs.VAR_INT, SteepingRecipe::time,
            SteepingRecipe::new);

    /** Ticks it takes to steep. */
    public int steepTime() {
        return time > 0 ? time : Math.max(1, Config.TEA_STEEP_TIME.get());
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return tea.test(input.item());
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
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, tea);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TeaHouse.STEEPING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TeaHouse.STEEPING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<SteepingRecipe> {
        @Override
        public MapCodec<SteepingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SteepingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
