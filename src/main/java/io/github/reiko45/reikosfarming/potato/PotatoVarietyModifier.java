package io.github.reiko45.reikosfarming.potato;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Lifting a ripe plant of plain potatoes now and then turns up a russet, red or purple potato among them, {@code potatoVarietyChance}
 * of the time: how the varieties are first found. The data file says which loot table.
 */
public class PotatoVarietyModifier extends LootModifier {
    public static final MapCodec<PotatoVarietyModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, PotatoVarietyModifier::new));

    public PotatoVarietyModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null || !state.is(Blocks.POTATOES) || !(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Potatoes.varietyChance()) {
            PotatoVariety[] varieties = PotatoVariety.values();
            loot.add(new ItemStack(varieties[context.getRandom().nextInt(varieties.length)].potato()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
