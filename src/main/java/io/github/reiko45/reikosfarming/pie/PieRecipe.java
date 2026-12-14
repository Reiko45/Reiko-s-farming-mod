package io.github.reiko45.reikosfarming.pie;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * A shapeless crafting recipe that makes up a raw pie and fills it with what it was made from: {@code filling_count} of one
 * {@code filling} (three cherries, not a cherry and two apples) and each of the other {@code ingredients}. The pie comes out with
 * a {@link Pies#FILLING} of that item. In the recipe book it shows as any other shapeless recipe. For example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:filled_pie",
 *   "category": "misc",
 *   "ingredients": [ { "tag": "reikosfarming:pie_crusts" }, { "tag": "reikosfarming:pie_crusts" },
 *                    { "tag": "reikosfarming:baking_sweeteners" } ],
 *   "filling": { "tag": "reikosfarming:pie_fruits" },
 *   "filling_count": 3,
 *   "result": { "id": "reikosfarming:raw_fruit_pie" }
 * }
 * }</pre>
 */
public class PieRecipe extends ShapelessRecipe {
    public static final MapCodec<PieRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(PieRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(PieRecipe::category),
            Ingredient.CODEC_NONEMPTY.listOf(0, 8).fieldOf("ingredients").forGetter(PieRecipe::others),
            Ingredient.CODEC_NONEMPTY.fieldOf("filling").forGetter(PieRecipe::filling),
            Codec.intRange(1, 9).optionalFieldOf("filling_count", 1).forGetter(PieRecipe::fillingCount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, PieRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PieRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PieRecipe::getGroup,
            ByteBufCodecs.idMapper(id -> CraftingBookCategory.values()[id], CraftingBookCategory::ordinal), PieRecipe::category,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), PieRecipe::others,
            Ingredient.CONTENTS_STREAM_CODEC, PieRecipe::filling,
            ByteBufCodecs.VAR_INT, PieRecipe::fillingCount,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            PieRecipe::new);

    private final List<Ingredient> others;
    private final Ingredient filling;
    private final int fillingCount;
    private final ItemStack result;

    public PieRecipe(String group, CraftingBookCategory category, List<Ingredient> others, Ingredient filling, int fillingCount,
            ItemStack result) {
        super(group, category, result, allIngredients(others, filling, fillingCount));
        if (others.size() + fillingCount > 9) {
            throw new IllegalArgumentException("A pie takes at most nine things, not " + (others.size() + fillingCount));
        }
        this.others = List.copyOf(others);
        this.filling = filling;
        this.fillingCount = fillingCount;
        this.result = result;
    }

    private static NonNullList<Ingredient> allIngredients(List<Ingredient> others, Ingredient filling, int fillingCount) {
        NonNullList<Ingredient> all = NonNullList.create();
        all.addAll(others);
        for (int i = 0; i < fillingCount; i++) {
            all.add(filling);
        }
        return all;
    }

    /** What goes in besides the filling. */
    public List<Ingredient> others() {
        return others;
    }

    /** What fills the pie; it takes {@link #fillingCount} of one item of it. */
    public Ingredient filling() {
        return filling;
    }

    public int fillingCount() {
        return fillingCount;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && fillingIn(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack pie = result.copy();
        Item item = fillingIn(input);
        if (item != null) {
            pie.set(Pies.FILLING.get(), item);
        }
        return pie;
    }

    /**
     * What fills the pie made from {@code input}: the one item that the filling takes (and nothing else in the recipe does), or
     * nothing if there are two different ones.
     */
    @Nullable
    public Item fillingIn(CraftingInput input) {
        List<Item> only = new ArrayList<>();
        List<Item> any = new ArrayList<>();
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty() || !filling.test(stack)) {
                continue;
            }
            any.add(stack.getItem());
            if (others.stream().noneMatch(other -> other.test(stack))) {
                only.add(stack.getItem());
            }
        }
        List<Item> fillings = only.isEmpty() ? any : only;
        if (fillings.isEmpty() || fillings.stream().anyMatch(item -> item != fillings.get(0))) {
            return null;
        }
        return fillings.get(0);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Pies.PIE_RECIPE_SERIALIZER.get();
    }

    public static final class Serializer implements RecipeSerializer<PieRecipe> {
        @Override
        public MapCodec<PieRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PieRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
