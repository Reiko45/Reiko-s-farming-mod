package io.github.reiko45.reikosfarming.grainspirits;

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
 * Grass broken in a savanna (the biome tag {@link GrainSpirits#WILD_SORGHUM_BIOMES}) now and then drops some Sorghum to plant,
 * {@code wildSorghumChance} of the time: HarvestCraft's sorghum seed when its sorghum takes the place of this mod's. The data
 * file says which blocks, and that shears don't count.
 */
public class WildSorghumModifier extends LootModifier {
    public static final MapCodec<WildSorghumModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildSorghumModifier::new));

    public WildSorghumModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(GrainSpirits.WILD_SORGHUM_BIOMES)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_SORGHUM_CHANCE.get()) {
            loot.add(new ItemStack(GrainSpirits.wildSorghum()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
