package io.github.reiko45.reikosfarming.cookie;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The shapes a Cookie Cutter cuts: plain rounds, hearts, stars, and little people (a Gingerbread Man). */
public enum CookieShape implements StringRepresentable {
    ROUND,
    HEART,
    STAR,
    PERSON;

    public static final Codec<CookieShape> CODEC = StringRepresentable.fromEnum(CookieShape::values);
    public static final StreamCodec<ByteBuf, CookieShape> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[Math.floorMod(id, values().length)], CookieShape::ordinal);

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** The next shape round, as a cutter is turned to it. */
    public CookieShape next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** "Heart", for the cutter's tooltip. */
    public Component displayName() {
        return Component.translatable("cookie_shape.reikosfarming." + id());
    }

    /** {@code cookie}'s name in this shape: "Heart Shortbread", "Gingerbread Man", or just "Oat Cookie" for a round one. */
    public Component name(Component cookie) {
        return this == ROUND ? cookie : Component.translatable("cookie_shape.reikosfarming." + id() + ".named", cookie);
    }

    /** The value of the {@code reikosfarming:shape} item property for this shape, for its model. */
    public float modelValue() {
        return ordinal() / 10.0F;
    }
}
