package io.github.reiko45.reikosfarming.heirloom;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * A global loot modifier that saves heirloom seed from crops grown from it, however they're harvested or broken: by hand,
 * right-click, sickle, scythe, golem, the Auto-Harvester or the tractor. It runs after the crop quality modifier, which has
 * already added what Size and Flavor give.
 *
 * <ul>
 *   <li>A ripe heirloom crop saves {@code heirloomSavedSeeds} of its seeds as heirloom seed, with the next generation's
 *       traits (see {@link Heirlooms#nextGeneration}).</li>
 *   <li>One broken before it's ripe gives its seed back as it was.</li>
 *   <li>A crop replanted on the spot (by right-click harvesting, say) carries on its line with the new traits; one taken off
 *       its spot is forgotten.</li>
 * </ul>
 */
public class HeirloomModifier extends LootModifier {
    public static final MapCodec<HeirloomModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, HeirloomModifier::new));

    public HeirloomModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || origin == null || !(state.getBlock() instanceof CropBlock crop)) {
            return loot;
        }
        ServerLevel level = context.getLevel();
        BlockPos pos = BlockPos.containing(origin);
        HeirloomPlantings.Planting planting = Heirlooms.plantingOf(level, pos, state);
        if (planting == null) {
            return loot;
        }
        boolean ripe = crop.isMaxAge(state);
        HeirloomTraits traits = planting.traits();
        HeirloomTraits next = ripe ? Heirlooms.nextGeneration(level, pos, traits, loot, context.getRandom()) : traits;
        Item seed = Heirlooms.seedOf(level, pos, state);
        if (seed != null) {
            loot = Heirlooms.saveSeeds(loot, seed, next, ripe ? Config.HEIRLOOM_SAVED_SEEDS.get() : 1);
        }
        if (level.getBlockState(pos).is(state.getBlock())) {
            // Still there: harvested and replanted in one go. The new plant carries on the line.
            Heirlooms.plant(level, pos, state.getBlock(), next);
        } else {
            Heirlooms.forget(level, pos);
        }
        if (!next.equals(traits)) {
            Heirlooms.celebrate(level, pos);
        }
        return loot;
    }

    @Override
    public MapCodec<? extends HeirloomModifier> codec() {
        return CODEC;
    }
}
