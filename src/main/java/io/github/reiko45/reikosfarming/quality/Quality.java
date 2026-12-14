package io.github.reiko45.reikosfarming.quality;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * How good produce, food or drink is. Normal produce has no quality at all. Crops, milk and drinks come out silver or gold;
 * bronze, the step below silver, is for what the Bakery Oven bakes (see {@code BreadQuality}).
 */
public enum Quality implements StringRepresentable {
    /** A tenth more food (at least one more hunger point). Only baking comes out bronze. */
    BRONZE("bronze", 1.1F, 1, ChatFormatting.GOLD, 0xD98C4A),
    /** A quarter more food (at least one more hunger point). */
    SILVER("silver", 1.25F, 1, ChatFormatting.WHITE, 0xFFFFFF),
    /** Half as much food again (at least two more hunger points). */
    GOLD("gold", 1.5F, 2, ChatFormatting.GOLD, 0xFFAA00);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public static final StreamCodec<ByteBuf, Quality> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[id], Quality::ordinal);

    private final String name;
    private final float foodMultiplier;
    private final int minExtraNutrition;
    private final ChatFormatting color;
    private final int rgb;

    Quality(String name, float foodMultiplier, int minExtraNutrition, ChatFormatting color, int rgb) {
        this.name = name;
        this.foodMultiplier = foodMultiplier;
        this.minExtraNutrition = minExtraNutrition;
        this.color = color;
        this.rgb = rgb;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public float foodMultiplier() {
        return foodMultiplier;
    }

    public int minExtraNutrition() {
        return minExtraNutrition;
    }

    /** The nearest chat colour; there's none for bronze, which is gold's. Text should use {@link #rgb} instead. */
    public ChatFormatting color() {
        return color;
    }

    /** The colour its name is written in: bronze, silver or gold. */
    public int rgb() {
        return rgb;
    }

    /** The star drawn on the item in inventories: {@code reikosfarming:quality/<name>}. */
    public ResourceLocation sprite() {
        return ReikosFarming.id("quality/" + name);
    }

    public String translationKey() {
        return "quality.reikosfarming." + name;
    }
}
