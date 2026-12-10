package io.github.reiko45.reikosfarming.mushroom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;

/**
 * The spores in a {@link SporeJarItem Spore Jar}: which mushroom crop they grow into, and how
 * many beds they can still sow. An empty jar has none.
 */
public record Spores(Block crop, int count) {
    public static final Codec<Spores> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("crop").forGetter(Spores::crop),
            ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Spores::count)
    ).apply(instance, Spores::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Spores> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.BLOCK), Spores::crop,
            ByteBufCodecs.VAR_INT, Spores::count,
            Spores::new);

    /** The crop these spores grow into, or null if it isn't a mushroom crop (say, after a data pack change). */
    public MushroomCropBlock mushroom() {
        return crop instanceof MushroomCropBlock mushroom ? mushroom : null;
    }
}
