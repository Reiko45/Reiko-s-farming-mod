package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;

/**
 * How a layer cake is made and decorated: the flavour of its sponges, the colour it's frosted, the colour of the piping round its
 * top and bottom edges if it has any, and whether it's covered in sprinkles. Kept on the cake's item (as {@link Cakes#CAKE}) and
 * in its block entity once it's set down.
 */
public record CakeDecor(SpongeFlavor flavor, DyeColor frosting, Optional<DyeColor> trim, boolean sprinkles) {
    public static final CakeDecor DEFAULT = new CakeDecor(SpongeFlavor.VANILLA, DyeColor.WHITE, Optional.empty(), false);

    public static final Codec<CakeDecor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpongeFlavor.CODEC.optionalFieldOf("flavor", SpongeFlavor.VANILLA).forGetter(CakeDecor::flavor),
            DyeColor.CODEC.optionalFieldOf("frosting", DyeColor.WHITE).forGetter(CakeDecor::frosting),
            DyeColor.CODEC.optionalFieldOf("trim").forGetter(CakeDecor::trim),
            Codec.BOOL.optionalFieldOf("sprinkles", false).forGetter(CakeDecor::sprinkles)
    ).apply(instance, CakeDecor::new));
    public static final StreamCodec<ByteBuf, CakeDecor> STREAM_CODEC = StreamCodec.composite(
            SpongeFlavor.STREAM_CODEC, CakeDecor::flavor,
            DyeColor.STREAM_CODEC, CakeDecor::frosting,
            ByteBufCodecs.optional(DyeColor.STREAM_CODEC), CakeDecor::trim,
            ByteBufCodecs.BOOL, CakeDecor::sprinkles,
            CakeDecor::new);

    /** A plain cake of {@code flavor} sponges in white frosting. */
    public static CakeDecor of(SpongeFlavor flavor) {
        return new CakeDecor(flavor, DyeColor.WHITE, Optional.empty(), false);
    }

    public CakeDecor withFrosting(DyeColor color) {
        return new CakeDecor(flavor, color, trim, sprinkles);
    }

    public CakeDecor withTrim(DyeColor color) {
        return new CakeDecor(flavor, frosting, Optional.of(color), sprinkles);
    }

    public CakeDecor withSprinkles() {
        return new CakeDecor(flavor, frosting, trim, true);
    }

    /** "Chocolate Layer Cake". */
    public Component cakeName() {
        return Component.translatable("block.reikosfarming.layer_cake.flavored", flavor.displayName());
    }

    /** What it looks like, a line at a time: "Pink frosting", "White piping", "Sprinkles". */
    public List<Component> description() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.reikosfarming.layer_cake.frosting", colorName(frosting)));
        trim.ifPresent(color -> lines.add(Component.translatable("block.reikosfarming.layer_cake.trim", colorName(color))));
        if (sprinkles) {
            lines.add(Component.translatable("block.reikosfarming.layer_cake.sprinkles"));
        }
        return lines;
    }

    /**
     * The colour of {@code color} frosting, as 0xRRGGBB: the dye's colour softened with a third of white, as butter frosting takes
     * a dye. White frosting is a warm cream white.
     */
    public static int frostingRgb(DyeColor color) {
        if (color == DyeColor.WHITE) {
            return 0xFFF8EC;
        }
        int dye = color.getTextureDiffuseColor();
        int r = (dye >> 16) & 0xFF;
        int g = (dye >> 8) & 0xFF;
        int b = dye & 0xFF;
        r = r + (255 - r) / 3;
        g = g + (255 - g) / 3;
        b = b + (255 - b) / 3;
        return (r << 16) | (g << 8) | b;
    }

    /** "Pink", vanilla's name for the colour. */
    public static Component colorName(DyeColor color) {
        return Component.translatable("color.minecraft." + color.getName());
    }
}
