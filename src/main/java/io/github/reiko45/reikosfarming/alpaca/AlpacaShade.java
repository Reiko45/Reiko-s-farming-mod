package io.github.reiko45.reikosfarming.alpaca;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * The natural shades an alpaca's fleece comes in, from white through fawn and browns to black, and the two greys. Its fiber,
 * yarn and the clothes knitted from them keep the shade without any dye.
 *
 * <p>A cria takes after one parent, but now and then two parents of different shades have one in a shade between them
 * ({@link #blend}): white and black make silver grey, white and fawn beige, white and brown (or dark brown) fawn, brown and
 * black dark brown, and silver grey with fawn or brown rose grey.
 */
public enum AlpacaShade implements StringRepresentable {
    WHITE(0, "white", 0xF2EEE4, 20),
    BEIGE(1, "beige", 0xE1D0B0, 16),
    FAWN(2, "fawn", 0xC89E6E, 20),
    BROWN(3, "brown", 0x8B5D3D, 14),
    DARK_BROWN(4, "dark_brown", 0x553A29, 9),
    BLACK(5, "black", 0x34302D, 9),
    SILVER_GREY(6, "silver_grey", 0xAEABA7, 7),
    ROSE_GREY(7, "rose_grey", 0xA68D88, 5);

    public static final Codec<AlpacaShade> CODEC = StringRepresentable.fromEnum(AlpacaShade::values);
    public static final StreamCodec<ByteBuf, AlpacaShade> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(AlpacaShade::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO), AlpacaShade::id);

    private final int id;
    private final String name;
    private final int color;
    /** How often a wild alpaca has this shade, against the others. */
    private final int weight;

    AlpacaShade(int id, String name, int color, int weight) {
        this.id = id;
        this.name = name;
        this.color = color;
        this.weight = weight;
    }

    public int id() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The shade's colour, as {@code 0xRRGGBB}: what its fiber, yarn and undyed knitwear are tinted. */
    public int color() {
        return color;
    }

    /** "White", "Fawn", "Rose Grey", ... */
    public Component displayName() {
        return Component.translatable("alpaca_shade.reikosfarming." + name);
    }

    public static AlpacaShade byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : WHITE;
    }

    public static AlpacaShade byName(String name) {
        for (AlpacaShade shade : values()) {
            if (shade.name.equals(name)) {
                return shade;
            }
        }
        return WHITE;
    }

    /** A wild alpaca's shade: white and fawn most often, rose grey least. */
    public static AlpacaShade random(RandomSource random) {
        int total = 0;
        for (AlpacaShade shade : values()) {
            total += shade.weight;
        }
        int roll = random.nextInt(total);
        for (AlpacaShade shade : values()) {
            roll -= shade.weight;
            if (roll < 0) {
                return shade;
            }
        }
        return WHITE;
    }

    /** The shade between {@code a} and {@code b} a cria may have (see the class notes), or null if they have none between them. */
    @Nullable
    public static AlpacaShade blend(AlpacaShade a, AlpacaShade b) {
        if (a == b) {
            return null;
        }
        if (is(a, b, WHITE, BLACK)) {
            return SILVER_GREY;
        }
        if (is(a, b, WHITE, FAWN)) {
            return BEIGE;
        }
        if (is(a, b, WHITE, BROWN) || is(a, b, WHITE, DARK_BROWN)) {
            return FAWN;
        }
        if (is(a, b, BROWN, BLACK)) {
            return DARK_BROWN;
        }
        if (is(a, b, SILVER_GREY, FAWN) || is(a, b, SILVER_GREY, BROWN)) {
            return ROSE_GREY;
        }
        return null;
    }

    private static boolean is(AlpacaShade a, AlpacaShade b, AlpacaShade one, AlpacaShade other) {
        return a == one && b == other || a == other && b == one;
    }
}
