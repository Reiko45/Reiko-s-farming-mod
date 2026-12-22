package io.github.reiko45.reikosfarming.checklist;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.Tags;

/** The sections of the {@link AnimalChecklist Animal Checklist}: kinds of country, in the order the almanac lists them. */
public enum Habitat implements StringRepresentable {
    /** Animals that live in {@link AnimalChecklist#WIDESPREAD_FROM} kinds of country or more. */
    WIDESPREAD("widespread"),
    PLAINS("plains"),
    FOREST("forest"),
    JUNGLE("jungle"),
    SAVANNA("savanna"),
    DESERT("desert"),
    MOUNTAINS("mountains"),
    SNOW("snow"),
    WETLANDS("wetlands"),
    SHORE("shore"),
    OCEAN("ocean"),
    CAVES("caves"),
    /** The Nether and the End. */
    ELSEWHERE("elsewhere"),
    /** Animals no biome spawns by itself: they're bred, attracted or bought. */
    FARM("farm");

    private static final IntFunction<Habitat> BY_ID = ByIdMap.continuous(Habitat::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, Habitat> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Habitat::ordinal);

    private final String name;

    Habitat(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component title() {
        return Component.translatable("animal_checklist.reikosfarming.habitat." + name);
    }

    /** The kind of country a biome is. Goes by the biome tags, so biomes from other mods find their place too. */
    public static Habitat of(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END)) {
            return ELSEWHERE;
        }
        if (biome.is(Tags.Biomes.IS_CAVE)) {
            return CAVES;
        }
        if (biome.is(BiomeTags.IS_OCEAN)) {
            return OCEAN;
        }
        if (biome.is(BiomeTags.IS_BEACH) || biome.is(Tags.Biomes.IS_STONY_SHORES)) {
            return SHORE;
        }
        if (biome.is(BiomeTags.IS_RIVER) || biome.is(Tags.Biomes.IS_SWAMP)) {
            return WETLANDS;
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return JUNGLE;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return SAVANNA;
        }
        if (biome.is(BiomeTags.IS_BADLANDS) || biome.is(Tags.Biomes.IS_DESERT)) {
            return DESERT;
        }
        // Meadows and cherry groves count as mountains to the game, but they're grassland to look at.
        if (biome.is(Biomes.MEADOW) || biome.is(Biomes.CHERRY_GROVE)) {
            return PLAINS;
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)) {
            return MOUNTAINS;
        }
        if (biome.is(Tags.Biomes.IS_SNOWY)) {
            return SNOW;
        }
        if (biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA)) {
            return FOREST;
        }
        return PLAINS;
    }
}
