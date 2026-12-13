package io.github.reiko45.reikosfarming.distillery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.caskwood.CaskWood;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What's in a Spirit Cask: which spirit, how many bottles of it, how long it has aged so far, their quality added up (1 for
 * each silver bottle, 2 for each gold), and the wood it took its finish from, if it has one. Kept on the cask's item when it's
 * broken, so a full cask can be carried down into a root cellar.
 */
public record SpiritContents(Item spirit, int bottles, float progress, int quality, Optional<CaskWood> finish) {
    public static final SpiritContents EMPTY = new SpiritContents(Items.AIR, 0, 0.0F, 0, Optional.empty());

    public SpiritContents(Item spirit, int bottles, float progress) {
        this(spirit, bottles, progress, 0, Optional.empty());
    }

    public SpiritContents(Item spirit, int bottles, float progress, int quality) {
        this(spirit, bottles, progress, quality, Optional.empty());
    }

    public static final Codec<SpiritContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("spirit").forGetter(SpiritContents::spirit),
            Codec.intRange(0, 1024).fieldOf("bottles").forGetter(SpiritContents::bottles),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(SpiritContents::progress),
            Codec.intRange(0, 2048).optionalFieldOf("quality", 0).forGetter(SpiritContents::quality),
            CaskWood.CODEC.optionalFieldOf("finish").forGetter(SpiritContents::finish)
    ).apply(instance, SpiritContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), SpiritContents::spirit,
            ByteBufCodecs.VAR_INT, SpiritContents::bottles,
            ByteBufCodecs.FLOAT, SpiritContents::progress,
            ByteBufCodecs.VAR_INT, SpiritContents::quality,
            ByteBufCodecs.optional(CaskWood.STREAM_CODEC), SpiritContents::finish,
            SpiritContents::new);

    public boolean isEmpty() {
        return spirit == Items.AIR || bottles <= 0;
    }
}
