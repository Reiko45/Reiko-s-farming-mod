package io.github.reiko45.reikosfarming.knitting;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * The ten yarns a Spinning Wheel spins, and what each brings to the clothes knitted from it.
 *
 * <ul>
 *   <li>Wool yarn, from wool in any of its sixteen colours (and rabbit fur): the everyday yarn.</li>
 *   <li>Llama yarn, from Llama Fiber in the llama's own colour: warm, one more warmth for every piece.</li>
 *   <li>Silk yarn, from Silk Cocoons or Silk Thread: smooth and strong, so silk clothes last twice as long.</li>
 *   <li>Yak yarn, from Yak Fiber in the yak's own colour: very warm, two more warmth for every piece.</li>
 *   <li>Bison yarn, from Bison Wool, dark brown: as warm as yak yarn and hard-wearing, so bison clothes last twice as long.</li>
 *   <li>Camel yarn, from Camel Hair, tawny: soft and light, one more warmth for every piece, and camel clothes last twice as
 *       long.</li>
 *   <li>Mohair yarn, from an Angora goat's Mohair, a lustrous white: warm and strong, one more warmth for every piece, and
 *       mohair clothes last twice as long.</li>
 *   <li>Alpaca yarn, from Alpaca Fiber in the alpaca's natural shade (eight of them, from white through fawn and browns to
 *       black, and two greys): fine and soft, one more warmth for every piece, and alpaca clothes last twice as long.</li>
 *   <li>Qiviut yarn, from a musk ox's Qiviut, a soft greyish brown: the finest and warmest yarn there is, three more warmth
 *       for every piece.</li>
 *   <li>Mountain Goat yarn, from the wool a mountain goat rubs off, snowy white: as warm as yak yarn, and clothes for the
 *       mountains, which last three times as long.</li>
 *   <li>Vicuña yarn, from Vicuña Fiber, a warm golden cinnamon: finer than any other. As warm as qiviut, and vicuña clothes last
 *       twice as long.</li>
 * </ul>
 */
public enum YarnKind implements StringRepresentable {
    WOOL(0, "wool", 0xF9FFFE, 0, 1),
    LLAMA(1, "llama", 0xE9DDC4, 1, 1),
    SILK(2, "silk", 0xF6F0DE, 0, 2),
    YAK(3, "yak", 0xE6DCC8, 2, 1),
    BISON(4, "bison", io.github.reiko45.reikosfarming.bison.Bison.NATURAL_WOOL_COLOR, 2, 2),
    CAMEL(5, "camel", 0xC9A578, 1, 2),
    MOHAIR(6, "mohair", 0xF4F0E6, 1, 2),
    ALPACA(7, "alpaca", 0xF2EEE4, 1, 2),
    QIVIUT(8, "qiviut", io.github.reiko45.reikosfarming.muskox.MuskOxen.NATURAL_QIVIUT_COLOR, 3, 1),
    MOUNTAIN_GOAT(9, "mountain_goat", 0xF7F4EC, 2, 3),
    VICUNA(10, "vicuna", 0xD29A5C, 3, 2);

    public static final Codec<YarnKind> CODEC = StringRepresentable.fromEnum(YarnKind::values);
    public static final StreamCodec<ByteBuf, YarnKind> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(YarnKind::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO), YarnKind::id);

    private final int id;
    private final String name;
    private final int naturalColor;
    private final int extraWarmth;
    private final int durabilityMultiplier;

    YarnKind(int id, String name, int naturalColor, int extraWarmth, int durabilityMultiplier) {
        this.id = id;
        this.name = name;
        this.naturalColor = naturalColor;
        this.extraWarmth = extraWarmth;
        this.durabilityMultiplier = durabilityMultiplier;
    }

    private int id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /**
     * The yarn's colour before it's dyed: white wool, creamy llama, ivory silk, oatmeal yak, dark brown bison, tawny camel, white
     * mohair, greyish brown qiviut, snowy mountain goat, golden vicuña, white alpaca (alpaca yarn in another natural shade carries it: see {@link SpinningWheelBlockEntity#colorOf}).
     */
    public int naturalColor() {
        return naturalColor;
    }

    /** Warmth each piece knitted from this yarn adds on top of its own (see {@link ColdWeather#warmthOf}). */
    public int extraWarmth() {
        return extraWarmth;
    }

    /** How many times as long clothes knitted from this yarn last. */
    public int durabilityMultiplier() {
        return durabilityMultiplier;
    }

    /** "Wool", "Llama", "Silk", "Yak", "Bison", "Camel", "Mohair", "Alpaca", "Qiviut", "Mountain Goat" or "Vicuña", to put in front of a knitted piece's name. */
    public Component displayName() {
        return Component.translatable("yarn.reikosfarming." + name);
    }

    /** The kind of yarn {@code stack} is, or null if it isn't one of the yarns. */
    @Nullable
    public static YarnKind of(ItemStack stack) {
        if (stack.is(Knitting.WOOL_YARN.get())) {
            return WOOL;
        } else if (stack.is(Knitting.LLAMA_YARN.get())) {
            return LLAMA;
        } else if (stack.is(Knitting.SILK_YARN.get())) {
            return SILK;
        } else if (stack.is(Knitting.YAK_YARN.get())) {
            return YAK;
        } else if (stack.is(Knitting.BISON_YARN.get())) {
            return BISON;
        } else if (stack.is(Knitting.CAMEL_YARN.get())) {
            return CAMEL;
        } else if (stack.is(Knitting.MOHAIR_YARN.get())) {
            return MOHAIR;
        } else if (stack.is(Knitting.ALPACA_YARN.get())) {
            return ALPACA;
        } else if (stack.is(Knitting.QIVIUT_YARN.get())) {
            return QIVIUT;
        } else if (stack.is(Knitting.MOUNTAIN_GOAT_YARN.get())) {
            return MOUNTAIN_GOAT;
        } else if (stack.is(Knitting.VICUNA_YARN.get())) {
            return VICUNA;
        }
        return null;
    }
}
