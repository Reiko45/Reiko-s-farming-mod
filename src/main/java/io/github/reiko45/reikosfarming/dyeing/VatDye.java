package io.github.reiko45.reikosfarming.dyeing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.DyeColor;

/**
 * What an item gives a Dye Vat's bath, from the {@code reikosfarming:vat_dyes} data map: a colour, and how many dyes'
 * worth it counts for. A dye plant counts for two dyes, as it crafts into two.
 *
 * @param color the colour the bath takes
 * @param dyes  how many dyes it counts for; each dye colours {@code dyeVatClothPerDye} pieces
 */
public record VatDye(DyeColor color, int dyes) {
    public static final Codec<VatDye> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DyeColor.CODEC.fieldOf("color").forGetter(VatDye::color),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("dyes", 1).forGetter(VatDye::dyes)
    ).apply(instance, VatDye::new));
}
