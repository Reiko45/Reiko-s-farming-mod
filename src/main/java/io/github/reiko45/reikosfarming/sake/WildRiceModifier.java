package io.github.reiko45.reikosfarming.sake;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass and ferns broken in a wet biome (a swamp, jungle or river, the biome tag {@link SakeBrewing#WILD_RICE_BIOMES}) now and
 * then drop some Rice to plant, {@code wildRiceChance} of the time: HarvestCraft's rice seed when its rice takes the place of
 * this mod's. The data file says which blocks, and that shears don't count.
 */
public class WildRiceModifier extends LootModifier {
    public static final MapCodec<WildRiceModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildRiceModifier::new));

    public WildRiceModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(SakeBrewing.WILD_RICE_BIOMES)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_RICE_CHANCE.get()) {
            loot.add(new ItemStack(SakeBrewing.wildRice()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
