package io.github.reiko45.reikosfarming.candy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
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
import net.neoforged.neoforge.common.util.RecipeMatcher;

/**
 * A candy the Candy Pot makes: exactly these {@code ingredients}, in any order, boiled to {@code temperature} degrees and poured,
 * set in a tray as {@code look}, and cut into {@code result}. Data files of type {@code reikosfarming:candy_making}, for example:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:candy_making",
 *   "ingredients": [
 *     { "tag": "reikosfarming:candy_sweeteners" },
 *     { "tag": "reikosfarming:candy_sweeteners" },
 *     { "tag": "reikosfarming:candy_butters" },
 *     { "tag": "reikosfarming:candy_milk" }
 *   ],
 *   "temperature": 118,
 *   "look": "caramel",
 *   "result": { "id": "reikosfarming:caramel", "count": 8 }
 * }
 * }</pre>
 *
 * <p>They stay out of the recipe book.
 */
public record CandyRecipe(List<Ingredient> ingredients, int temperature, TrayLook look, ItemStack result)
        implements Recipe<CandyRecipe.Input> {
    /** The most a pot holds. */
    public static final int MAX_INGREDIENTS = 6;
    /** The hottest a recipe can ask for: past it, anything burns. */
    public static final int MAX_TEMPERATURE = 200;

    public static final MapCodec<CandyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(CandyRecipe::ingredients),
            Codec.intRange(CandyPotBlockEntity.AMBIENT / 10 + 10, MAX_TEMPERATURE).fieldOf("temperature").forGetter(CandyRecipe::temperature),
            TrayLook.CODEC.fieldOf("look").forGetter(CandyRecipe::look),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CandyRecipe::result)
    ).apply(instance, CandyRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CandyRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), CandyRecipe::ingredients,
            ByteBufCodecs.VAR_INT, CandyRecipe::temperature,
            TrayLook.STREAM_CODEC, CandyRecipe::look,
            ItemStack.STREAM_CODEC, CandyRecipe::result,
            CandyRecipe::new);

    /** What's in a pot: one of each thing put in. */
    public record Input(List<ItemStack> items) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    /** Exactly the ingredients, one each, in any order. */
    @Override
    public boolean matches(Input input, Level level) {
        return input.size() == ingredients.size() && RecipeMatcher.findMatches(input.items(), ingredients) != null;
    }

    /** Whether {@code stack} is one of the things this candy needs. */
    public boolean uses(ItemStack stack) {
        return ingredients.stream().anyMatch(ingredient -> ingredient.test(stack));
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
        NonNullList<Ingredient> list = NonNullList.create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Candy.CANDY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Candy.CANDY_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CandyRecipe> {
        @Override
        public MapCodec<CandyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CandyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
