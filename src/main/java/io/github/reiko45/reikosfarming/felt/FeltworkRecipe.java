package io.github.reiko45.reikosfarming.felt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/**
 * Cutting and shaping felt into a Felt Hat, Felt Slippers, Felt Boots or a Saddle Pad in the crafting grid. It's an ordinary
 * shaped recipe, except that
 *
 * <ul>
 *   <li>the felt must all be one kind (all wool felt, all llama felt...), and the piece remembers which
 *       ({@link Felting#FELT_FIBER});</li>
 *   <li>the piece comes out in the colour of its felt, or the colours mixed if the felt was of several;</li>
 *   <li>bison felt pieces last twice as long.</li>
 * </ul>
 *
 * Data files of type {@code reikosfarming:feltwork}, with the fields of {@code minecraft:crafting_shaped}.
 */
public class FeltworkRecipe extends ShapedRecipe {
    public static final MapCodec<FeltworkRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(FeltworkRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.EQUIPMENT).forGetter(FeltworkRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(FeltworkRecipe::pattern),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FeltworkRecipe::piece)
    ).apply(instance, FeltworkRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FeltworkRecipe> STREAM_CODEC = StreamCodec.of(
            FeltworkRecipe::toNetwork, FeltworkRecipe::fromNetwork);

    private final ShapedRecipePattern pattern;
    private final ItemStack piece;

    public FeltworkRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result) {
        super(group, category, pattern, result);
        this.pattern = pattern;
        this.piece = result;
    }

    public ShapedRecipePattern pattern() {
        return pattern;
    }

    /** The piece, before its felt colours it. */
    public ItemStack piece() {
        return piece;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && feltOf(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return shape(piece, input);
    }

    /** The kind of felt in {@code input}, if it's all one kind; null if kinds are mixed or there's no felt. */
    @Nullable
    public static YarnKind feltOf(CraftingInput input) {
        YarnKind found = null;
        for (int slot = 0; slot < input.size(); slot++) {
            YarnKind kind = Felting.kindOf(input.getItem(slot));
            if (kind == null) {
                continue;
            }
            if (found != null && found != kind) {
                return null;
            }
            found = kind;
        }
        return found;
    }

    /** A copy of {@code piece} made from the felt in {@code input}: its kind, its colour (mixed), its durability. */
    public static ItemStack shape(ItemStack piece, CraftingInput input) {
        YarnKind kind = feltOf(input);
        if (kind == null) {
            return ItemStack.EMPTY;
        }
        ItemStack made = piece.copy();
        int red = 0;
        int green = 0;
        int blue = 0;
        int felts = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (Felting.kindOf(stack) != null) {
                int color = Felting.colorOf(stack);
                red += color >> 16 & 0xFF;
                green += color >> 8 & 0xFF;
                blue += color & 0xFF;
                felts++;
            }
        }
        made.set(Felting.FELT_FIBER.get(), kind);
        made.set(DataComponents.DYED_COLOR, new DyedItemColor(red / felts << 16 | green / felts << 8 | blue / felts, false));
        if (kind.durabilityMultiplier() != 1 && made.isDamageableItem()) {
            made.set(DataComponents.MAX_DAMAGE, made.getMaxDamage() * kind.durabilityMultiplier());
        }
        return made;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Felting.FELTWORK_SERIALIZER.get();
    }

    private static FeltworkRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
        String group = buffer.readUtf();
        CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
        ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
        ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
        return new FeltworkRecipe(group, category, pattern, result);
    }

    private static void toNetwork(RegistryFriendlyByteBuf buffer, FeltworkRecipe recipe) {
        buffer.writeUtf(recipe.getGroup());
        buffer.writeEnum(recipe.category());
        ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
        ItemStack.STREAM_CODEC.encode(buffer, recipe.piece);
    }

    public static final class Serializer implements RecipeSerializer<FeltworkRecipe> {
        @Override
        public MapCodec<FeltworkRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FeltworkRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
