package io.github.reiko45.reikosfarming.meadow;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * What honey tastes of: the flowers its bees fed on. A hive whose meadow is at least half one kind of flower makes that
 * flower's honey; a meadow of many kinds makes Wildflower Honey (see {@link MeadowSurvey}).
 *
 * <p>The flowers behind each flavour are in the block tag {@code reikosfarming:honey_flavors/<flavour>}: each wildflower
 * for its own honey, sunflowers (vanilla's and this mod's crop) for Sunflower Honey, and Citrus Pots in blossom for Citrus
 * Blossom Honey. Wildflower Honey has no tag: it's any mix of flowers.
 */
public enum HoneyFlavor implements StringRepresentable {
    WILDFLOWER("wildflower"),
    CLOVER("clover"),
    LAVENDER("lavender"),
    HEATHER("heather"),
    BUCKWHEAT("buckwheat"),
    FIREWEED("fireweed"),
    SUNFLOWER("sunflower"),
    CITRUS("citrus");

    public static final Codec<HoneyFlavor> CODEC = StringRepresentable.fromEnum(HoneyFlavor::values);
    public static final StreamCodec<ByteBuf, HoneyFlavor> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], HoneyFlavor::ordinal);

    private final String name;
    @Nullable
    private final TagKey<Block> flowers;

    HoneyFlavor(String name) {
        this.name = name;
        this.flowers = name.equals("wildflower") ? null : BlockTags.create(ReikosFarming.id("honey_flavors/" + name));
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The flowers that give this flavour, or null for Wildflower Honey, which any mix of flowers gives. */
    @Nullable
    public TagKey<Block> flowers() {
        return flowers;
    }

    /** The bottle of this honey. */
    public Item honey() {
        return Meadows.HONEYS.get(this).get();
    }
}
