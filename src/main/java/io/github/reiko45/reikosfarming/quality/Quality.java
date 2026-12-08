package io.github.reiko45.reikosfarming.quality;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** How good a harvested crop is. Normal produce has no quality at all. */
public enum Quality implements StringRepresentable {
    /** A quarter more food (at least one more hunger point). */
    SILVER("silver", 1.25F, 1, ChatFormatting.WHITE),
    /** Half as much food again (at least two more hunger points). */
    GOLD("gold", 1.5F, 2, ChatFormatting.GOLD);

    public static final Codec<Quality> CODEC = StringRepresentable.fromEnum(Quality::values);
    public static final StreamCodec<ByteBuf, Quality> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[id], Quality::ordinal);

    private final String name;
    private final float foodMultiplier;
    private final int minExtraNutrition;
    private final ChatFormatting color;

    Quality(String name, float foodMultiplier, int minExtraNutrition, ChatFormatting color) {
        this.name = name;
        this.foodMultiplier = foodMultiplier;
        this.minExtraNutrition = minExtraNutrition;
        this.color = color;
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

    public ChatFormatting color() {
        return color;
    }

    /** The star drawn on the item in inventories: {@code reikosfarming:quality/<name>}. */
    public ResourceLocation sprite() {
        return ReikosFarming.id("quality/" + name);
    }

    public String translationKey() {
        return "quality.reikosfarming." + name;
    }
}
