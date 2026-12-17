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
 * The four yarns a Spinning Wheel spins, and what each brings to the clothes knitted from it.
 *
 * <ul>
 *   <li>Wool yarn, from wool in any of its sixteen colours (and rabbit fur): the everyday yarn.</li>
 *   <li>Llama yarn, from Llama Fiber in the llama's own colour: warm, one more warmth for every piece.</li>
 *   <li>Silk yarn, from Silk Cocoons or Silk Thread: smooth and strong, so silk clothes last twice as long.</li>
 *   <li>Yak yarn, from Yak Fiber in the yak's own colour: the warmest of all, two more warmth for every piece.</li>
 * </ul>
 */
public enum YarnKind implements StringRepresentable {
    WOOL(0, "wool", 0xF9FFFE, 0, 1),
    LLAMA(1, "llama", 0xE9DDC4, 1, 1),
    SILK(2, "silk", 0xF6F0DE, 0, 2),
    YAK(3, "yak", 0xE6DCC8, 2, 1);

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

    /** The yarn's colour before it's dyed: white wool, creamy llama, ivory silk, oatmeal yak. */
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

    /** "Wool", "Llama", "Silk" or "Yak", to put in front of a knitted piece's name. */
    public Component displayName() {
        return Component.translatable("yarn.reikosfarming." + name);
    }

    /** The kind of yarn {@code stack} is, or null if it isn't one of the four yarns. */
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
        }
        return null;
    }
}
