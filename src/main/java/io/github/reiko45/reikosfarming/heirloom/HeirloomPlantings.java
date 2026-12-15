package io.github.reiko45.reikosfarming.heirloom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * The crops in one chunk grown from heirloom seed, kept as a data attachment on the chunk and saved with it: which crop each
 * is (so a different crop later planted on the spot isn't taken for it) and the traits its seed carried.
 */
public final class HeirloomPlantings {
    /** One crop grown from heirloom seed: the crop's block ID and its line's traits. */
    public record Planting(ResourceLocation crop, HeirloomTraits traits) {
    }

    private record Saved(long pos, ResourceLocation crop, HeirloomTraits traits) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
                ResourceLocation.CODEC.fieldOf("crop").forGetter(Saved::crop),
                HeirloomTraits.CODEC.optionalFieldOf("traits", HeirloomTraits.NONE).forGetter(Saved::traits)
        ).apply(instance, Saved::new));
    }

    public static final Codec<HeirloomPlantings> CODEC = Saved.CODEC.listOf().xmap(HeirloomPlantings::fromSaved, HeirloomPlantings::toSaved);

    private final Long2ObjectMap<Planting> plantings = new Long2ObjectOpenHashMap<>();

    @Nullable
    public Planting get(BlockPos pos) {
        return plantings.get(pos.asLong());
    }

    public void set(BlockPos pos, Planting planting) {
        plantings.put(pos.asLong(), planting);
    }

    public boolean remove(BlockPos pos) {
        return plantings.remove(pos.asLong()) != null;
    }

    public boolean isEmpty() {
        return plantings.isEmpty();
    }

    private static HeirloomPlantings fromSaved(List<Saved> saved) {
        HeirloomPlantings plantings = new HeirloomPlantings();
        for (Saved s : saved) {
            plantings.plantings.put(s.pos(), new Planting(s.crop(), s.traits()));
        }
        return plantings;
    }

    private List<Saved> toSaved() {
        List<Saved> out = new ArrayList<>(plantings.size());
        for (Long2ObjectMap.Entry<Planting> entry : plantings.long2ObjectEntrySet()) {
            out.add(new Saved(entry.getLongKey(), entry.getValue().crop(), entry.getValue().traits()));
        }
        return out;
    }
}
