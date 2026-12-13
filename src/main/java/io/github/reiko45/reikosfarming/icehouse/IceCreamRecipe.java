package io.github.reiko45.reikosfarming.icehouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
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
 * What an Ice Cream Maker churns from a bucket of milk and a sweetener, with one block of ice, and how many turns of the
 * crank it takes. Ice cream recipes are data, so data packs can add more:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:ice_cream",
 *   "base": { "tag": "reikosfarming:dairy_milk" },
 *   "sweetener": { "tag": "reikosfarming:ice_cream_sweeteners" },
 *   "result": { "id": "reikosfarming:ice_cream", "count": 3 },
 *   "turns": 8
 * }
 * }</pre>
 *
 * The mod's own recipe carries a {@code neoforge:mod_loaded} condition: with HarvestCraft 2 Food Core installed the maker
 * churns HarvestCraft's Ice Cream instead of ours, so all of its flavoured ice creams are made from it.
 */
public record IceCreamRecipe(Ingredient base, Ingredient sweetener, ItemStack result, int turns) implements Recipe<IceCreamRecipe.Input> {
    /** Turns a recipe takes when it doesn't say. */
    public static final int DEFAULT_TURNS = 8;

    public static final MapCodec<IceCreamRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(IceCreamRecipe::base),
            Ingredient.CODEC_NONEMPTY.fieldOf("sweetener").forGetter(IceCreamRecipe::sweetener),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(IceCreamRecipe::result),
            Codec.intRange(1, 1000).optionalFieldOf("turns", DEFAULT_TURNS).forGetter(IceCreamRecipe::turns)
    ).apply(instance, IceCreamRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, IceCreamRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, IceCreamRecipe::base,
            Ingredient.CONTENTS_STREAM_CODEC, IceCreamRecipe::sweetener,
            ItemStack.STREAM_CODEC, IceCreamRecipe::result,
            ByteBufCodecs.VAR_INT, IceCreamRecipe::turns,
            IceCreamRecipe::new);

    /** The milk poured in first, and the sweetener in the maker. */
    public record Input(ItemStack base, ItemStack sweetener) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? base : sweetener;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return base.test(input.base()) && sweetener.test(input.sweetener());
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
    public ItemStack getToastSymbol() {
        return new ItemStack(IceHouse.ICE_CREAM_MAKER_ITEM.get());
    }

    /** Not a crafting recipe: kept out of the recipe book, which has no page for it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return IceHouse.ICE_CREAM_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return IceHouse.ICE_CREAM_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<IceCreamRecipe> {
        @Override
        public MapCodec<IceCreamRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, IceCreamRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
