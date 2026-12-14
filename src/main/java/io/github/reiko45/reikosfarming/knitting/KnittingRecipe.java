package io.github.reiko45.reikosfarming.knitting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
 * Knitting a piece of clothing in the crafting grid: Knitting Needles and yarn laid out in the piece's shape. It's an ordinary
 * shaped recipe, except that
 *
 * <ul>
 *   <li>the yarn must all be one kind (all wool, all llama or all silk), and the piece remembers which
 *       ({@link Knitting#KNIT_YARN});</li>
 *   <li>the piece comes out in the colour of its yarn, or the colours mixed if the yarn was of several;</li>
 *   <li>silk pieces last twice as long;</li>
 *   <li>the needles stay in the grid, a use more worn ({@link KnittingNeedlesItem}).</li>
 * </ul>
 *
 * Data files of type {@code reikosfarming:knitting}, with the fields of {@code minecraft:crafting_shaped}.
 */
public class KnittingRecipe extends ShapedRecipe {
    public static final MapCodec<KnittingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(KnittingRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.EQUIPMENT).forGetter(KnittingRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(KnittingRecipe::pattern),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(KnittingRecipe::knitted)
    ).apply(instance, KnittingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, KnittingRecipe> STREAM_CODEC = StreamCodec.of(
            KnittingRecipe::toNetwork, KnittingRecipe::fromNetwork);

    private final ShapedRecipePattern pattern;
    private final ItemStack knitted;

    public KnittingRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result) {
        super(group, category, pattern, result);
        this.pattern = pattern;
        this.knitted = result;
    }

    public ShapedRecipePattern pattern() {
        return pattern;
    }

    /** The piece, before its yarn colours it. */
    public ItemStack knitted() {
        return knitted;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && yarnOf(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return knit(knitted, input);
    }

    /**
     * The yarn in {@code input}, if it's all one kind (yarn a data pack adds counts as wool); null if kinds are mixed or there's
     * no yarn.
     */
    @Nullable
    public static YarnKind yarnOf(CraftingInput input) {
        YarnKind found = null;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (!stack.is(Knitting.YARN)) {
                continue;
            }
            YarnKind kind = YarnKind.of(stack);
            kind = kind == null ? YarnKind.WOOL : kind;
            if (found != null && found != kind) {
                return null;
            }
            found = kind;
        }
        return found;
    }

    /** A copy of {@code piece} knitted from the yarn in {@code input}: its kind, its colour (mixed), its durability. */
    public static ItemStack knit(ItemStack piece, CraftingInput input) {
        ItemStack made = piece.copy();
        YarnKind kind = yarnOf(input);
        if (kind == null) {
            return ItemStack.EMPTY;
        }
        int red = 0;
        int green = 0;
        int blue = 0;
        int yarns = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.is(Knitting.YARN)) {
                int color = SpinningWheelBlockEntity.colorOf(stack);
                red += color >> 16 & 0xFF;
                green += color >> 8 & 0xFF;
                blue += color & 0xFF;
                yarns++;
            }
        }
        made.set(Knitting.KNIT_YARN.get(), kind);
        made.set(DataComponents.DYED_COLOR, new DyedItemColor(red / yarns << 16 | green / yarns << 8 | blue / yarns, false));
        if (kind.durabilityMultiplier() != 1 && made.isDamageableItem()) {
            made.set(DataComponents.MAX_DAMAGE, made.getMaxDamage() * kind.durabilityMultiplier());
        }
        return made;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Knitting.KNITTING_SERIALIZER.get();
    }

    private static KnittingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
        String group = buffer.readUtf();
        CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
        ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
        ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
        return new KnittingRecipe(group, category, pattern, result);
    }

    private static void toNetwork(RegistryFriendlyByteBuf buffer, KnittingRecipe recipe) {
        buffer.writeUtf(recipe.getGroup());
        buffer.writeEnum(recipe.category());
        ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
        ItemStack.STREAM_CODEC.encode(buffer, recipe.knitted);
    }

    public static final class Serializer implements RecipeSerializer<KnittingRecipe> {
        @Override
        public MapCodec<KnittingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, KnittingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
