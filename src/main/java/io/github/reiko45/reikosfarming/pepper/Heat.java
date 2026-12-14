package io.github.reiko45.reikosfarming.pepper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import io.netty.buffer.ByteBuf;

/**
 * How hot a pepper or a hot sauce is, from Mild to Extra Hot. Food seasoned with a hot sauce (see {@link SpicingRecipe}) warms
 * whoever eats it through, and the hotter the sauce the more: a mild sauce only warms, a hot one gets you moving, and an extra
 * hot one makes you fireproof for a while, at the price of a few seconds of watering eyes.
 */
public enum Heat implements StringRepresentable {
    MILD(1, "mild", ChatFormatting.GREEN, 1.0F),
    MEDIUM(2, "medium", ChatFormatting.YELLOW, 1.5F),
    HOT(3, "hot", ChatFormatting.GOLD, 2.0F),
    EXTRA_HOT(4, "extra_hot", ChatFormatting.RED, 3.0F);

    public static final Codec<Heat> CODEC = StringRepresentable.fromEnum(Heat::values);
    private static final IntFunction<Heat> BY_ID = ByIdMap.continuous(Heat::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);
    public static final StreamCodec<ByteBuf, Heat> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Heat::ordinal);
    /** The value of data map {@code reikosfarming:heat}: {@code {"heat": "hot"}}. */
    public static final Codec<Heat> MAP_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CODEC.fieldOf("heat").forGetter(heat -> heat)
    ).apply(instance, heat -> heat));

    private final int level;
    private final String name;
    private final ChatFormatting color;
    private final float extraSaturation;

    Heat(int level, String name, ChatFormatting color, float extraSaturation) {
        this.level = level;
        this.name = name;
        this.color = color;
        this.extraSaturation = extraSaturation;
    }

    /** 1 (Mild) to 4 (Extra Hot). */
    public int level() {
        return level;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** "Mild", "Medium", "Hot" or "Extra Hot", in a colour from green to red. */
    public Component label() {
        return Component.translatable("heat.reikosfarming." + name).withStyle(color);
    }

    /** How much more saturation a dash of sauce this hot gives a food. */
    public float extraSaturation() {
        return extraSaturation;
    }

    /** Whether eating something this hot makes you breathe fire (Extra Hot) or smoke (Hot). */
    public boolean smokes() {
        return this.compareTo(HOT) >= 0;
    }

    /**
     * What eating a food seasoned with a sauce this hot does, on top of the food's own effects: Warmth against the cold always,
     * Speed from Medium, Haste from Hot, and from Extra Hot a minute of Fire Resistance and five seconds of Nausea.
     */
    public List<MobEffectInstance> spicedEffects() {
        return switch (this) {
            case MILD -> List.of(new MobEffectInstance(Knitting.WARMTH, 1200, 0));
            case MEDIUM -> List.of(new MobEffectInstance(Knitting.WARMTH, 2400, 0),
                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
            case HOT -> List.of(new MobEffectInstance(Knitting.WARMTH, 3600, 0),
                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200, 0),
                    new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 0));
            case EXTRA_HOT -> List.of(new MobEffectInstance(Knitting.WARMTH, 4800, 1),
                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 900, 1),
                    new MobEffectInstance(MobEffects.DIG_SPEED, 1800, 0),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0),
                    new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        };
    }

    /**
     * What biting into a raw pepper this hot does: a little Warmth, more the hotter it is, and from Hot on, Nausea. A raw ghost
     * pepper makes you fireproof for half a minute, too.
     */
    public List<MobEffectInstance> rawEffects() {
        return switch (this) {
            case MILD -> List.of(new MobEffectInstance(Knitting.WARMTH, 600, 0));
            case MEDIUM -> List.of(new MobEffectInstance(Knitting.WARMTH, 1200, 0));
            case HOT -> List.of(new MobEffectInstance(Knitting.WARMTH, 2400, 0),
                    new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            case EXTRA_HOT -> List.of(new MobEffectInstance(Knitting.WARMTH, 3600, 1),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0),
                    new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        };
    }
}
