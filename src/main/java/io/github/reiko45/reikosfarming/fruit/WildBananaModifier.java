package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass and ferns broken in a jungle now and then drop a Banana Sucker to pot up, {@code wildBananaChance} of the time. The data
 * file says which blocks, and that shears don't count.
 */
public class WildBananaModifier extends LootModifier {
    public static final MapCodec<WildBananaModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildBananaModifier::new));

    public WildBananaModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(BiomeTags.IS_JUNGLE)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_BANANA_CHANCE.get()) {
            loot.add(new ItemStack(GreenhouseFruits.BANANA_SUCKER.get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
