package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.cookie.CookieShape;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * A shapeless crafting recipe whose result keeps something of what it's made from. In the recipe book it shows as any other
 * shapeless recipe.
 *
 * <ul>
 *   <li>A layer cake made from sponges and a Frosting comes out in that frosting: its flavour is in the recipe's result.</li>
 *   <li>A cake made from a layer cake (a Birthday Cake) keeps how that cake was made and decorated, with sprinkles added.</li>
 *   <li>Cookies cut from dough with a Cookie Cutter come out in the cutter's shape.</li>
 * </ul>
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:decorating",
 *   "category": "misc",
 *   "ingredients": [ { "item": "reikosfarming:chocolate_sponge" }, { "item": "reikosfarming:chocolate_sponge" },
 *                    { "item": "reikosfarming:frosting" } ],
 *   "result": { "id": "reikosfarming:layer_cake", "components": { "reikosfarming:cake": { "flavor": "chocolate" } } }
 * }
 * }</pre>
 */
public class DecoratingRecipe extends ShapelessRecipe {
    public static final MapCodec<DecoratingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(DecoratingRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(DecoratingRecipe::category),
            Ingredient.CODEC_NONEMPTY.listOf(1, 9).fieldOf("ingredients").forGetter(DecoratingRecipe::getIngredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, DecoratingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, DecoratingRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DecoratingRecipe::getGroup,
            ByteBufCodecs.idMapper(id -> CraftingBookCategory.values()[id], CraftingBookCategory::ordinal), DecoratingRecipe::category,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), DecoratingRecipe::getIngredients,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            DecoratingRecipe::new);

    private final ItemStack result;

    public DecoratingRecipe(String group, CraftingBookCategory category, List<Ingredient> ingredients, ItemStack result) {
        super(group, category, result, toList(ingredients));
        this.result = result;
    }

    private static NonNullList<Ingredient> toList(List<Ingredient> ingredients) {
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return decorate(result.copy(), input.items());
    }

    /** {@code result}, keeping what it takes from {@code inputs}: a frosting's colour, a cake's decoration, a cutter's shape. */
    public static ItemStack decorate(ItemStack result, List<ItemStack> inputs) {
        if (result.getItem() instanceof CakeItem cakeItem && cakeItem.decorated()) {
            CakeDecor fromCake = null;
            DyeColor frosting = null;
            for (ItemStack stack : inputs) {
                if (fromCake == null && stack.getItem() instanceof CakeItem from && from.decorated()) {
                    fromCake = CakeItem.decorOf(stack);
                }
                if (frosting == null && stack.is(Cakes.FROSTING.get())) {
                    frosting = FrostingItem.colorOf(stack);
                }
            }
            CakeDecor decor;
            if (fromCake != null) {
                decor = result.is(Cakes.BIRTHDAY_CAKE_ITEM.get()) ? fromCake.withSprinkles() : fromCake;
            } else {
                decor = CakeItem.decorOf(result);
                if (frosting != null) {
                    decor = decor.withFrosting(frosting);
                }
            }
            result.set(Cakes.CAKE.get(), decor);
        }
        if (Cookies.takesShape(result)) {
            for (ItemStack stack : inputs) {
                CookieShape shape = stack.get(Cookies.SHAPE.get());
                if (shape != null) {
                    Cookies.setShape(result, shape);
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Cakes.DECORATING_RECIPE_SERIALIZER.get();
    }

    public static final class Serializer implements RecipeSerializer<DecoratingRecipe> {
        @Override
        public MapCodec<DecoratingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DecoratingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
