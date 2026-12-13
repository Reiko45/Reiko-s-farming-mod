package io.github.reiko45.reikosfarming.mushroomlog;

import java.util.Locale;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The two mushrooms grown on logs: shiitake, found on oak, and oyster mushrooms, found on birch. */
public enum LogMushroom implements StringRepresentable {
    SHIITAKE,
    OYSTER;

    /** The mushroom itself: what's picked, and what inoculates a log. */
    public Item mushroom() {
        return this == SHIITAKE ? LogMushrooms.SHIITAKE.get() : LogMushrooms.OYSTER_MUSHROOM.get();
    }

    /** The log it grows on. */
    public MushroomLogBlock log() {
        return this == SHIITAKE ? LogMushrooms.SHIITAKE_LOG.get() : LogMushrooms.OYSTER_LOG.get();
    }

    /** The logs of living trees it turns up on now and then when they're chopped. */
    public TagKey<Block> foundOn() {
        return this == SHIITAKE ? LogMushrooms.SHIITAKE_TREES : LogMushrooms.OYSTER_TREES;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
