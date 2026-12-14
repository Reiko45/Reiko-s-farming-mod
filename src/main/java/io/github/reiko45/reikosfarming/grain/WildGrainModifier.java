package io.github.reiko45.reikosfarming.grain;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass broken where rye, barley, oats or spelt grows wild now and then drops a grain of it to plant, {@code wildGrainChance} of
 * the time (the biome tags {@code reikosfarming:wild_<grain>_biomes}): HarvestCraft's seed when its grain takes the place of this
 * mod's. Where more than one grows, it's one of them at random. The data file says which blocks, and that shears don't count.
 */
public class WildGrainModifier extends LootModifier {
    public static final MapCodec<WildGrainModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildGrainModifier::new));

    public WildGrainModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        List<GrainKind> wild = Grains.wildIn(context.getLevel().getBiome(BlockPos.containing(origin)));
        if (!wild.isEmpty() && context.getRandom().nextDouble() < Config.WILD_GRAIN_CHANCE.get()) {
            loot.add(new ItemStack(Grains.wildGrain(wild.get(context.getRandom().nextInt(wild.size())))));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
