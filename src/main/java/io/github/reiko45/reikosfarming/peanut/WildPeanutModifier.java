package io.github.reiko45.reikosfarming.peanut;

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
 * Grass broken in a jungle or savanna (the biome tag {@link Peanuts#WILD_PEANUT_BIOMES}) now and then drops a Peanut to plant,
 * {@code wildPeanutChance} of the time: HarvestCraft's peanut seed when its peanut takes the place of this mod's. The data
 * file says which blocks, and that shears don't count.
 */
public class WildPeanutModifier extends LootModifier {
    public static final MapCodec<WildPeanutModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildPeanutModifier::new));

    public WildPeanutModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(Peanuts.WILD_PEANUT_BIOMES)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_PEANUT_CHANCE.get()) {
            loot.add(new ItemStack(Peanuts.wildPeanut()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
