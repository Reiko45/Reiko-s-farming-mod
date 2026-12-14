package io.github.reiko45.reikosfarming.spread;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass broken where chickpeas or garlic grow wild now and then drops one to plant, {@code wildChickpeaGarlicChance} of the time
 * (the biome tags {@code reikosfarming:wild_chickpea_biomes} and {@code wild_garlic_biomes}): HarvestCraft's seed when its crop
 * takes the place of this mod's. The data file says which blocks, and that shears don't count.
 */
public class WildSpreadCropModifier extends LootModifier {
    public static final MapCodec<WildSpreadCropModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildSpreadCropModifier::new));

    public WildSpreadCropModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        List<SpreadCrop> wild = Spreads.wildIn(context.getLevel().getBiome(BlockPos.containing(origin)));
        if (!wild.isEmpty() && context.getRandom().nextDouble() < Config.WILD_CHICKPEA_GARLIC_CHANCE.get()) {
            loot.add(new ItemStack(Spreads.wildCrop(wild.get(context.getRandom().nextInt(wild.size())))));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
