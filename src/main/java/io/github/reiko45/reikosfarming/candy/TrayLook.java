package io.github.reiko45.reikosfarming.candy;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * How a batch of candy looks set in a Candy Tray: the slab drawn in the tray (texture {@code block/candy_tray_<name>}). Each
 * {@link CandyRecipe} names the look of what it pours.
 */
public enum TrayLook implements StringRepresentable {
    /** An empty tray. */
    NONE("none"),
    CARAMEL("caramel"),
    FUDGE("fudge"),
    MAPLE_FUDGE("maple_fudge"),
    PEANUT_FUDGE("peanut_fudge"),
    TOFFEE("toffee"),
    MARSHMALLOW("marshmallow"),
    CANDY_CORN("candy_corn"),
    MAPLE_CANDY("maple_candy");

    public static final Codec<TrayLook> CODEC = StringRepresentable.fromEnum(TrayLook::values);
    public static final StreamCodec<ByteBuf, TrayLook> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], TrayLook::ordinal);

    private final String name;

    TrayLook(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
