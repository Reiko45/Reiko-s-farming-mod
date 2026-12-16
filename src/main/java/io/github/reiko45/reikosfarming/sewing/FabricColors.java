package io.github.reiko45.reikosfarming.sewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * The two colours of something sewn at a Sewing Table, as RGB: {@code main}, the cloth it's mostly made of, and {@code trim},
 * the second cloth (a quilt's other patches, a rug's border). Things sewn from one cloth have the same colour twice.
 *
 * <p>Kept on the item as the {@code reikosfarming:fabric_colors} component and on the placed block's block entity.
 */
public record FabricColors(int main, int trim) {
    /** Undyed linen, for anything that doesn't say. */
    public static final int NATURAL = 0xDDD0AE;
    public static final FabricColors DEFAULT = new FabricColors(NATURAL, NATURAL);

    public static final Codec<FabricColors> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("main").forGetter(FabricColors::main),
            Codec.INT.fieldOf("trim").forGetter(FabricColors::trim)
    ).apply(instance, FabricColors::new));
    public static final StreamCodec<ByteBuf, FabricColors> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, FabricColors::main,
            ByteBufCodecs.INT, FabricColors::trim,
            FabricColors::new);

    public FabricColors {
        main &= 0xFFFFFF;
        trim &= 0xFFFFFF;
    }

    /** One colour for both. */
    public static FabricColors of(int color) {
        return new FabricColors(color, color);
    }

    /** The colours on {@code stack}, or undyed linen if it has none. */
    public static FabricColors of(ItemStack stack) {
        return stack.getOrDefault(Sewing.FABRIC_COLORS.get(), DEFAULT);
    }

    /**
     * The colour of a piece of cloth as it goes into something sewn: the colour it was dyed (or, for Woolen and Llama Cloth, the
     * colour of the wool or fiber it was woven from), or its own natural colour: pale flax for Linen, white for Cotton Cloth,
     * cream for wool, silk and llama.
     */
    public static int clothColor(ItemStack cloth) {
        DyeColor dyed = Dyeing.colorOf(cloth);
        if (dyed != null) {
            return dyed.getTextureDiffuseColor() & 0xFFFFFF;
        }
        if (cloth.is(Textiles.COTTON_CLOTH.get())) {
            return 0xF4F1E8;
        }
        if (cloth.is(Textiles.WOOLEN_CLOTH.get())) {
            return 0xEEEADC;
        }
        if (cloth.is(Sericulture.SILK_CLOTH.get())) {
            return 0xF6EED4;
        }
        if (cloth.is(LlamaFleece.LLAMA_CLOTH.get())) {
            return 0xE4D3B0;
        }
        if (cloth.is(io.github.reiko45.reikosfarming.denim.Denim.DENIM.get())) {
            return io.github.reiko45.reikosfarming.denim.Denim.denimColor();
        }
        return NATURAL;
    }
}
