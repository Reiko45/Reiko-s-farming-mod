package io.github.reiko45.reikosfarming.pottery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Something a Potter's Wheel throws: {@code clay} clay balls make {@code result}. Each one is a shape to choose on the wheel,
 * smallest first. Data files of type {@code reikosfarming:pottery}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:pottery",
 *   "clay": 2,
 *   "result": { "id": "reikosfarming:unfired_jug", "count": 1 }
 * }
 * }</pre>
 *
 * <p>They stay out of the recipe book.
 */
public record PotteryRecipe(int clay, ItemStack result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<PotteryRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, PottersWheelBlockEntity.MAX_CLAY).fieldOf("clay").forGetter(PotteryRecipe::clay),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(PotteryRecipe::result)
    ).apply(instance, PotteryRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PotteryRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PotteryRecipe::clay,
            ItemStack.STREAM_CODEC, PotteryRecipe::result,
            PotteryRecipe::new);

    /** Any clay will do: the wheel takes it as it comes. */
    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return input.item().is(Items.CLAY_BALL);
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
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.CLAY_BALL));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Pottery.POTTERY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Pottery.POTTERY_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<PotteryRecipe> {
        @Override
        public MapCodec<PotteryRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PotteryRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
