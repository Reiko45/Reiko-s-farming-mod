package io.github.reiko45.reikosfarming.chocolate;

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
 * What a Chocolate Grinder makes: {@code count} of {@code ingredient} ground into {@code result}, with {@code byproduct}
 * (cocoa butter) running off, with the {@code tray} fitted under its spout. With a {@code sweetener} it needs one of those in
 * the grinder too, and with {@code milk} that many millibuckets of milk; both are used up by the batch. Data files of type
 * {@code reikosfarming:chocolate_grinding}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:chocolate_grinding",
 *   "ingredient": { "tag": "reikosfarming:roasted_cocoa" },
 *   "count": 2,
 *   "sweetener": { "tag": "reikosfarming:chocolate_sweeteners" },
 *   "milk": 250,
 *   "tray": "bars",
 *   "result": { "id": "reikosfarming:milk_chocolate", "count": 3 }
 * }
 * }</pre>
 *
 * <p>The count defaults to 1, the milk to none and the tray to {@code cocoa}; the sweetener and the byproduct can be left out.
 * When several recipes take what's in the grinder with the same tray, the one that asks for the most (milk first, then a
 * sweetener) and has it wins. The grinder checks what it holds against these, so data packs can add more. They stay out of
 * the recipe book.
 */
public record ChocolateGrindingRecipe(Ingredient ingredient, int count, Optional<Ingredient> sweetener, int milk, GrinderTray tray,
        ItemStack result, ItemStack byproduct) implements Recipe<ChocolateGrindingRecipe.Input> {
    public static final MapCodec<ChocolateGrindingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ChocolateGrindingRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ChocolateGrindingRecipe::count),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("sweetener").forGetter(ChocolateGrindingRecipe::sweetener),
            Codec.intRange(0, ChocolateGrinderBlockEntity.MILK_CAPACITY).optionalFieldOf("milk", 0).forGetter(ChocolateGrindingRecipe::milk),
            GrinderTray.CODEC.optionalFieldOf("tray", GrinderTray.COCOA).forGetter(ChocolateGrindingRecipe::tray),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ChocolateGrindingRecipe::result),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(ChocolateGrindingRecipe::byproduct)
    ).apply(instance, ChocolateGrindingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChocolateGrindingRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient());
                ByteBufCodecs.VAR_INT.encode(buffer, recipe.count());
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).encode(buffer, recipe.sweetener());
                ByteBufCodecs.VAR_INT.encode(buffer, recipe.milk());
                GrinderTray.STREAM_CODEC.encode(buffer, recipe.tray());
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.byproduct());
            },
            buffer -> new ChocolateGrindingRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC).decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    GrinderTray.STREAM_CODEC.decode(buffer),
                    ItemStack.STREAM_CODEC.decode(buffer),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)));

    /** What's in a Chocolate Grinder: its beans (or cocoa butter), its sweetener, its milk and the tray fitted to it. */
    public record Input(ItemStack beans, ItemStack sweetener, int milk, GrinderTray tray) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? beans : sweetener;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    /** Whether this recipe takes what's in the grinder with the tray fitted, whatever sweetener and milk there are. */
    public boolean takes(Input input) {
        return tray == input.tray() && ingredient.test(input.beans());
    }

    /** Whether this recipe takes what's in the grinder, sweetener and milk included, however much of it there is. */
    @Override
    public boolean matches(Input input, Level level) {
        return takes(input) && sweetener.map(needed -> needed.test(input.sweetener())).orElse(true) && input.milk() >= milk;
    }

    /** Whether there are enough beans for a batch. */
    public boolean enoughFor(Input input) {
        return input.beans().getCount() >= count;
    }

    /** How much this recipe asks for beyond its beans, for picking the richest one the grinder can make. */
    int demands() {
        return (milk > 0 ? 2 : 0) + (sweetener.isPresent() ? 1 : 0);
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
        return sweetener.map(s -> NonNullList.of(Ingredient.EMPTY, ingredient, s)).orElseGet(() -> NonNullList.of(Ingredient.EMPTY, ingredient));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ChocolateMaking.CHOCOLATE_GRINDING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ChocolateMaking.CHOCOLATE_GRINDING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<ChocolateGrindingRecipe> {
        @Override
        public MapCodec<ChocolateGrindingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ChocolateGrindingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
