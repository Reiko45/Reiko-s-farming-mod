package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** The sponges a layer cake is made of, each baked in the Bakery Oven, and the colour of its crumb. */
public enum SpongeFlavor implements StringRepresentable {
    /** Butter sponge with vanilla. */
    VANILLA(0xF2D49A),
    /** Sponge with cocoa. */
    CHOCOLATE(0x6B4128),
    /** Spiced sponge with grated carrot. */
    CARROT(0xD29452),
    /** Sponge with lemon. */
    LEMON(0xF3DE78),
    /** Red sponge with a little cocoa, coloured with beetroot. */
    RED_VELVET(0xA9283A);

    public static final Codec<SpongeFlavor> CODEC = StringRepresentable.fromEnum(SpongeFlavor::values);
    public static final StreamCodec<ByteBuf, SpongeFlavor> STREAM_CODEC =
            ByteBufCodecs.idMapper(id -> values()[Math.floorMod(id, values().length)], SpongeFlavor::ordinal);

    private final int color;

    SpongeFlavor(int color) {
        this.color = color;
    }

    /** {@code vanilla}, {@code chocolate}, {@code carrot}, {@code lemon} or {@code red_velvet}. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    /** The colour of the crumb, as 0xRRGGBB. */
    public int color() {
        return color;
    }

    /** "Chocolate", "Red Velvet". */
    public Component displayName() {
        return Component.translatable("cake_flavor.reikosfarming." + id());
    }

    /** The baked sponge layer of this flavour. */
    public DeferredItem<Item> sponge() {
        return Cakes.SPONGES.get(this);
    }
}
