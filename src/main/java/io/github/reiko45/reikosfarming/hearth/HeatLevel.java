package io.github.reiko45.reikosfarming.hearth;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * How hot a Stone Hearth Oven's dome is. Its heat runs from 0 to {@link #MAX} degrees of the oven's own scale; these are the
 * bands a recipe asks for. Shown to players in degrees Celsius: 20 cold, about 115 warm, 260 hot, 400 searing, 500 at most.
 */
public enum HeatLevel implements StringRepresentable {
    /** Below warm: nothing bakes. */
    COLD(0, ChatFormatting.AQUA),
    /** Enough to dry and toast: croutons, baked potatoes. */
    WARM(200, ChatFormatting.YELLOW),
    /** A bread oven: crusty loaves. */
    HOT(500, ChatFormatting.GOLD),
    /** A pizza oven: a pizza in a few seconds. */
    SEARING(800, ChatFormatting.RED);

    /** The hottest a hearth gets. */
    public static final int MAX = 1000;
    public static final Codec<HeatLevel> CODEC = StringRepresentable.fromEnum(HeatLevel::values);
    public static final StreamCodec<ByteBuf, HeatLevel> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], HeatLevel::ordinal);

    private final int min;
    private final ChatFormatting color;

    HeatLevel(int min, ChatFormatting color) {
        this.min = min;
        this.color = color;
    }

    /** The least heat that counts as this hot. */
    public int min() {
        return min;
    }

    /** How hot an oven with {@code heat} is. */
    public static HeatLevel of(int heat) {
        HeatLevel level = COLD;
        for (HeatLevel each : values()) {
            if (heat >= each.min) {
                level = each;
            }
        }
        return level;
    }

    /** {@code heat} on the oven's scale, in degrees Celsius. */
    public static int celsius(int heat) {
        return 20 + Math.round(Math.clamp(heat, 0, MAX) * 0.48F);
    }

    /** "Searing", in its colour. */
    public Component displayName() {
        return Component.translatable("oven_heat.reikosfarming." + getSerializedName()).withStyle(color);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
