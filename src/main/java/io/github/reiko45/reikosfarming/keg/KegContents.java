package io.github.reiko45.reikosfarming.keg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What's in a Keg: one drink, how many servings of it, and the quality they share. Kept on the keg's item when it's broken, so a
 * full keg can be carried to wherever the party is.
 *
 * @param drink         the drink, or air when it's empty
 * @param servings      how many bottles' (or mugs') worth
 * @param qualityPoints the quality levels of every serving added up (plain 0, silver 1, gold 2); they all pour at the average,
 *                      rounded down, so a keg can't make a drink better than what went in
 */
public record KegContents(Item drink, int servings, float qualityPoints) {
    public static final KegContents EMPTY = new KegContents(Items.AIR, 0, 0.0F);

    public static final Codec<KegContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("drink").forGetter(KegContents::drink),
            Codec.intRange(0, 4096).fieldOf("servings").forGetter(KegContents::servings),
            Codec.FLOAT.optionalFieldOf("quality_points", 0.0F).forGetter(KegContents::qualityPoints)
    ).apply(instance, KegContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, KegContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), KegContents::drink,
            ByteBufCodecs.VAR_INT, KegContents::servings,
            ByteBufCodecs.FLOAT, KegContents::qualityPoints,
            KegContents::new);

    /** Whether there's nothing in it. */
    public boolean isEmpty() {
        return servings <= 0 || drink == Items.AIR;
    }

    /** The quality every serving pours at: the average of what went in, rounded down. Null for plain. */
    @Nullable
    public Quality quality() {
        return quality(servings, qualityPoints);
    }

    /** The quality of {@code servings} sharing {@code qualityPoints}: their average level, rounded down. */
    @Nullable
    public static Quality quality(int servings, float qualityPoints) {
        if (servings <= 0) {
            return null;
        }
        return DrinkQuality.ofLevel(Mth.floor(qualityPoints / servings + 1.0E-4F));
    }
}
