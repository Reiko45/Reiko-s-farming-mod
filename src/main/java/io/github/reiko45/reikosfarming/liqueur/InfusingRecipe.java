package io.github.reiko45.reikosfarming.liqueur;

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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What an Infusion Jar steeps: each bottle of {@code spirit} in the jar, with one {@code flavor} and (if there is one) one
 * {@code sweetener}, turns into a bottle of {@code result} after {@code time} ticks ({@code infusionTime} in the common config
 * when it's 0). {@code color} is the colour the liquid in the jar turns. Data files of type {@code reikosfarming:infusing}:
 *
 * <pre>{@code
 * {
 *   "type": "reikosfarming:infusing",
 *   "spirit": { "tag": "reikosfarming:liqueur_spirits" },
 *   "flavor": { "item": "reikosfarming:roasted_coffee_beans" },
 *   "sweetener": { "tag": "reikosfarming:liqueur_sweeteners" },
 *   "color": "dark",
 *   "result": { "id": "reikosfarming:coffee_liqueur" }
 * }
 * }</pre>
 *
 * <p>They stay out of the recipe book.
 */
public record InfusingRecipe(Ingredient spirit, Ingredient flavor, Optional<Ingredient> sweetener, LiqueurColor color, int time,
        ItemStack result) implements Recipe<InfusingRecipe.Input> {
    public static final MapCodec<InfusingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("spirit").forGetter(InfusingRecipe::spirit),
            Ingredient.CODEC_NONEMPTY.fieldOf("flavor").forGetter(InfusingRecipe::flavor),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("sweetener").forGetter(InfusingRecipe::sweetener),
            LiqueurColor.CODEC.optionalFieldOf("color", LiqueurColor.AMBER).forGetter(InfusingRecipe::color),
            Codec.intRange(0, 1_000_000).optionalFieldOf("time", 0).forGetter(InfusingRecipe::time),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(InfusingRecipe::result)
    ).apply(instance, InfusingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, InfusingRecipe::spirit,
            Ingredient.CONTENTS_STREAM_CODEC, InfusingRecipe::flavor,
            ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), InfusingRecipe::sweetener,
            ByteBufCodecs.VAR_INT.map(i -> LiqueurColor.values()[i], LiqueurColor::ordinal), InfusingRecipe::color,
            ByteBufCodecs.VAR_INT, InfusingRecipe::time,
            ItemStack.STREAM_CODEC, InfusingRecipe::result,
            InfusingRecipe::new);

    /** What's in a jar: the spirit, the flavour and the sweetener (any may be empty). */
    public record Input(ItemStack spirit, ItemStack flavor, ItemStack sweetener) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> spirit;
                case 1 -> flavor;
                default -> sweetener;
            };
        }

        @Override
        public int size() {
            return 3;
        }
    }

    /** Ticks it takes to steep, in the light. */
    public int steepTime() {
        return time > 0 ? time : Math.max(1, Config.INFUSION_TIME.get());
    }

    @Override
    public boolean matches(Input input, Level level) {
        return spirit.test(input.spirit()) && flavor.test(input.flavor())
                && sweetener.map(needed -> needed.test(input.sweetener())).orElse(true);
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
        NonNullList<Ingredient> ingredients = NonNullList.of(Ingredient.EMPTY, spirit, flavor);
        sweetener.ifPresent(ingredients::add);
        return ingredients;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Liqueurs.INFUSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Liqueurs.INFUSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<InfusingRecipe> {
        @Override
        public MapCodec<InfusingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
