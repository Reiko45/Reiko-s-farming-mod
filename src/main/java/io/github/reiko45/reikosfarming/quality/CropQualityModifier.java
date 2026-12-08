package io.github.reiko45.reikosfarming.quality;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * A global loot modifier that runs on every block's drops and gives quality to the produce of
 * ripe crops. Works for every crop in {@code reikosfarming:quality_crops} without touching their
 * loot tables, so it covers HarvestCraft's crops too.
 */
public class CropQualityModifier extends LootModifier {
    public static final MapCodec<CropQualityModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, CropQualityModifier::new));

    public CropQualityModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null || !CropQuality.isQualityCrop(state)) {
            return loot;
        }
        double silver = CropQuality.silverChance();
        double gold = CropQuality.goldChance();
        if (silver <= 0 && gold <= 0) {
            return loot;
        }
        ObjectArrayList<ItemStack> result = new ObjectArrayList<>(loot.size() + 2);
        for (ItemStack stack : loot) {
            if (CropQuality.canHaveQuality(stack)) {
                result.addAll(CropQuality.roll(stack, context.getRandom(), silver, gold));
            } else {
                result.add(stack);
            }
        }
        return result;
    }

    @Override
    public MapCodec<? extends CropQualityModifier> codec() {
        return CODEC;
    }
}
