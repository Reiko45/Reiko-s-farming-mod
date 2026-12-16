package io.github.reiko45.reikosfarming.seedgrade;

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
 * The crops in one chunk sown from Select seed, kept as a data attachment on the chunk and saved with it: which crop each is, so a
 * different crop later planted on the spot isn't taken for it.
 */
public final class GradedPlantings {
    private record Saved(long pos, ResourceLocation crop) {
        static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
                ResourceLocation.CODEC.fieldOf("crop").forGetter(Saved::crop)
        ).apply(instance, Saved::new));
    }

    public static final Codec<GradedPlantings> CODEC = Saved.CODEC.listOf().xmap(GradedPlantings::fromSaved, GradedPlantings::toSaved);

    private final Long2ObjectMap<ResourceLocation> crops = new Long2ObjectOpenHashMap<>();

    /** The block ID of the crop sown from Select seed at {@code pos}, or null if none was. */
    @Nullable
    public ResourceLocation get(BlockPos pos) {
        return crops.get(pos.asLong());
    }

    public void set(BlockPos pos, ResourceLocation crop) {
        crops.put(pos.asLong(), crop);
    }

    public boolean remove(BlockPos pos) {
        return crops.remove(pos.asLong()) != null;
    }

    public boolean isEmpty() {
        return crops.isEmpty();
    }

    private static GradedPlantings fromSaved(List<Saved> saved) {
        GradedPlantings plantings = new GradedPlantings();
        for (Saved s : saved) {
            plantings.crops.put(s.pos(), s.crop());
        }
        return plantings;
    }

    private List<Saved> toSaved() {
        List<Saved> out = new ArrayList<>(crops.size());
        for (Long2ObjectMap.Entry<ResourceLocation> entry : crops.long2ObjectEntrySet()) {
            out.add(new Saved(entry.getLongKey(), entry.getValue()));
        }
        return out;
    }
}
