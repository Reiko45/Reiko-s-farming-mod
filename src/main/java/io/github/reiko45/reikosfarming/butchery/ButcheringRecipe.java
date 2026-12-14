package io.github.reiko45.reikosfarming.butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * What a piece of meat cuts into on a Butchery Block: after {@code chops} chops of a cleaver (each a cleaver's chop counts
 * twice an axe's), one {@code ingredient} becomes all of {@code cuts}, each with its {@code chance}. Data files of type
 * {@code reikosfarming:butchering}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:butchering",
 *   "ingredient": { "item": "minecraft:porkchop" },
 *   "chops": 4,
 *   "cuts": [
 *     { "item": { "id": "reikosfarming:raw_bacon", "count": 2 } },
 *     { "item": { "id": "reikosfarming:raw_ribs" } },
 *     { "item": { "id": "reikosfarming:sausage_casing" }, "chance": 0.5 }
 *   ]
 * }
 * }</pre>
 *
 * <p>The chops default to 4 and each chance to 1. The block checks what's put on it against these, so data packs can add
 * more. They stay out of the recipe book.
 */
public record ButcheringRecipe(Ingredient ingredient, int chops, List<Cut> cuts) implements Recipe<SingleRecipeInput> {
    public static final int DEFAULT_CHOPS = 4;

    /** One of the cuts a piece gives: {@code item}, with this {@code chance} (1 is always). */
    public record Cut(ItemStack item, float chance) {
        public static final Codec<Cut> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.STRICT_CODEC.fieldOf("item").forGetter(Cut::item),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 1.0F).forGetter(Cut::chance)
        ).apply(instance, Cut::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cut> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Cut::item,
                ByteBufCodecs.FLOAT, Cut::chance,
                Cut::new);
    }

    public static final MapCodec<ButcheringRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ButcheringRecipe::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("chops", DEFAULT_CHOPS).forGetter(ButcheringRecipe::chops),
            Cut.CODEC.listOf(1, 16).fieldOf("cuts").forGetter(ButcheringRecipe::cuts)
    ).apply(instance, ButcheringRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ButcheringRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ButcheringRecipe::ingredient,
            ByteBufCodecs.VAR_INT, ButcheringRecipe::chops,
            Cut.STREAM_CODEC.apply(ByteBufCodecs.list()), ButcheringRecipe::cuts,
            ButcheringRecipe::new);

    /** The cuts one piece gives this time, each rolled against its chance. */
    public List<ItemStack> roll(RandomSource random) {
        List<ItemStack> result = new ArrayList<>();
        for (Cut cut : cuts) {
            if (cut.chance() >= 1.0F || random.nextFloat() < cut.chance()) {
                result.add(cut.item().copy());
            }
        }
        return result;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return cuts.getFirst().item().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** The first cut, which is the one a piece is known for (bacon from pork and so on). */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return cuts.getFirst().item();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Butchery.BUTCHERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Butchery.BUTCHERING_TYPE.get();
    }

    /** Reads and writes butchering recipes. */
    public static final class Serializer implements RecipeSerializer<ButcheringRecipe> {
        @Override
        public MapCodec<ButcheringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ButcheringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
