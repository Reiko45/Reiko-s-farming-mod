package io.github.reiko45.reikosfarming.harvestdecor;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Corn Stalks: a ripe corn plant ({@link HarvestDecor#CORN_STALK_CROPS}, this mod's and HarvestCraft's) gives a bundle of its
 * stalks as well as its ears, with chance {@code cornStalkChance}, however it's harvested. Six tie into a Corn Shock.
 */
public class CornStalksModifier extends LootModifier {
    public static final MapCodec<CornStalksModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, CornStalksModifier::new));

    public CornStalksModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && state.is(HarvestDecor.CORN_STALK_CROPS) && CropQuality.isRipeCrop(state)
                && context.getRandom().nextDouble() < Config.CORN_STALK_CHANCE.get()) {
            loot.add(new ItemStack(HarvestDecor.CORN_STALKS.get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
