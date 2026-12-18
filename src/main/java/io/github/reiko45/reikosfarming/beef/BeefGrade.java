package io.github.reiko45.reikosfarming.beef;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * How well marbled beef is, from the fine streaks of fat through the meat that make it tender and rich. Ordinary beef has no
 * grade; graded beef is Select, Choice or Prime, and the very best Wagyu beef grades A5. The better the grade, the more filling
 * it is and the more it sells for, and its grade stays with it through the Butchery Block and the stove.
 */
public enum BeefGrade implements StringRepresentable {
    /** Lean, lightly marbled beef: a tenth more food (at least one more hunger point). */
    SELECT("select", 1.1F, 1, 1.25, 0xC9A27A),
    /** Well marbled: a quarter more food (at least one more hunger point). */
    CHOICE("choice", 1.25F, 1, 1.5, 0xD9584F),
    /** Richly marbled: half as much food again (at least two more hunger points). */
    PRIME("prime", 1.5F, 2, 2.0, 0xB07BE0),
    /** Wagyu marbled through like lace: three quarters more food (at least three more hunger points). */
    A5("a5", 1.75F, 3, 3.0, 0xFFC94A);

    public static final Codec<BeefGrade> CODEC = StringRepresentable.fromEnum(BeefGrade::values);
    public static final StreamCodec<ByteBuf, BeefGrade> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], BeefGrade::ordinal);

    private final String name;
    private final float foodMultiplier;
    private final int minExtraNutrition;
    private final double priceFactor;
    private final int rgb;

    BeefGrade(String name, float foodMultiplier, int minExtraNutrition, double priceFactor, int rgb) {
        this.name = name;
        this.foodMultiplier = foodMultiplier;
        this.minExtraNutrition = minExtraNutrition;
        this.priceFactor = priceFactor;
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

    /** How many times as much as ordinary beef villagers pay for it at a Market Stall. */
    public double priceFactor() {
        return priceFactor;
    }

    /** The colour its name is written in. */
    public int rgb() {
        return rgb;
    }

    /** The grade stamp drawn on the item in inventories: {@code reikosfarming:beef_grade/<name>}. */
    public ResourceLocation sprite() {
        return ReikosFarming.id("beef_grade/" + name);
    }

    /** "Prime", from {@code beef_grade.reikosfarming.prime}. */
    public String translationKey() {
        return "beef_grade.reikosfarming." + name;
    }

    /** The value of the {@code reikosfarming:beef_grade} item model predicate: 0.25 for Select up to 1 for A5. */
    public float modelValue() {
        return (ordinal() + 1) / (float) values().length;
    }
}
