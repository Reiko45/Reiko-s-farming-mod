package io.github.reiko45.reikosfarming.vineyard;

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
 * Wild grapes: breaking vines (its data file limits it to the vine's loot table) now and then drops
 * a bunch of red or green grapes, with chance {@code wildGrapeChance}. That's how a vineyard starts
 * without HarvestCraft 2. With HarvestCraft 2 Crops the grapes are its own.
 */
public class WildGrapesModifier extends LootModifier {
    public static final MapCodec<WildGrapesModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildGrapesModifier::new));

    public WildGrapesModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        RandomSource random = context.getRandom();
        if (random.nextDouble() < Config.WILD_GRAPE_CHANCE.get()) {
            VineKind kind = random.nextBoolean() ? VineKind.RED : VineKind.GREEN;
            loot.add(new ItemStack(kind.produce(), 1 + random.nextInt(2)));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
