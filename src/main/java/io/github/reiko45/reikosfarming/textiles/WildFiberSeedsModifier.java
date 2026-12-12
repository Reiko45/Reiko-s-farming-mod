package io.github.reiko45.reikosfarming.textiles;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Wild fiber seeds: breaking grass and ferns (its data file limits it to their loot tables, and leaves out shears) now
 * and then drops flax or cotton seeds, with chance {@code wildFiberSeedChance}, the way it drops wheat seeds. That's how a
 * flax or cotton field starts. With HarvestCraft 2 Crops the seeds are its own (see {@link FiberKind#wildSeeds}).
 */
public class WildFiberSeedsModifier extends LootModifier {
    public static final MapCodec<WildFiberSeedsModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildFiberSeedsModifier::new));

    public WildFiberSeedsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        RandomSource random = context.getRandom();
        if (random.nextDouble() < Config.WILD_FIBER_SEED_CHANCE.get()) {
            FiberKind kind = random.nextBoolean() ? FiberKind.FLAX : FiberKind.COTTON;
            loot.add(new ItemStack(kind.wildSeeds()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
