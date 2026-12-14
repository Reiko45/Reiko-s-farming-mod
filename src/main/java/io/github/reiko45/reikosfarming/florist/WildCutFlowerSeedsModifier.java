package io.github.reiko45.reikosfarming.florist;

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
 * Wild cut flower seeds: picking a wild flower now and then gives the seeds (or bulb, or tuber) of the cut flower of its colour as
 * well, with chance {@code wildCutFlowerSeedChance}: red poppies, tulips and rose bushes give dahlia tubers, orange tulips and
 * torchflowers marigold seeds, white flowers lily bulbs, pink ones carnation seeds, blue ones delphinium seeds, and alliums and
 * lilacs sweet pea seeds. Which flowers count is set by the block tags {@code reikosfarming:gives_<flower>_seeds}.
 */
public class WildCutFlowerSeedsModifier extends LootModifier {
    public static final MapCodec<WildCutFlowerSeedsModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildCutFlowerSeedsModifier::new));

    public WildCutFlowerSeedsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null) {
            return loot;
        }
        for (CutFlowerKind kind : CutFlowerKind.values()) {
            if (state.is(kind.wildFlowers())) {
                if (context.getRandom().nextDouble() < Config.WILD_CUT_FLOWER_SEED_CHANCE.get()) {
                    loot.add(new ItemStack(Floristry.of(kind).seeds().get()));
                }
                break;
            }
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
