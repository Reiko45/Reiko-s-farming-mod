package io.github.reiko45.reikosfarming.dyeing;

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
 * Wild dye seeds: picking a flower of a dye plant's colour now and then gives that plant's seeds as well, with chance
 * {@code wildDyeSeedChance}: blue flowers (cornflowers, blue orchids) give indigo seeds, red ones (poppies, red tulips)
 * madder seeds and dandelions weld seeds. Which flowers count is set by the block tags in {@link DyePlant#wildFlowers}.
 */
public class WildDyeSeedsModifier extends LootModifier {
    public static final MapCodec<WildDyeSeedsModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildDyeSeedsModifier::new));

    public WildDyeSeedsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null) {
            return loot;
        }
        for (DyePlant plant : DyePlant.values()) {
            if (state.is(plant.wildFlowers())) {
                if (context.getRandom().nextDouble() < Config.WILD_DYE_SEED_CHANCE.get()) {
                    loot.add(new ItemStack(plant.seeds()));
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
