package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Wild hops: breaking a fern (block tag {@code reikosfarming:wild_hops}) now and then drops a hop cone or two, with
 * chance {@code wildHopChance}, to plant on a Trellis. Its data file leaves out ferns cut with shears, which drop the
 * fern itself.
 */
public class WildHopsModifier extends LootModifier {
    public static final MapCodec<WildHopsModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildHopsModifier::new));

    public WildHopsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && state.is(Brewing.WILD_HOPS) && context.getRandom().nextDouble() < Config.WILD_HOP_CHANCE.get()) {
            loot.add(new ItemStack(Brewing.HOPS.get(), 1 + context.getRandom().nextInt(2)));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
