package io.github.reiko45.reikosfarming.planter;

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
 * Grass broken where a kitchen herb grows wild now and then drops its seeds, {@code wildHerbChance} of the time (the biome tags
 * {@code reikosfarming:wild_<herb>_biomes}). Where more than one grows, it's one of them at random. The data file says which
 * blocks, and that shears don't count.
 */
public class WildHerbModifier extends LootModifier {
    public static final MapCodec<WildHerbModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildHerbModifier::new));

    public WildHerbModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        List<HerbKind> wild = KitchenHerbs.wildIn(context.getLevel().getBiome(BlockPos.containing(origin)));
        if (!wild.isEmpty() && context.getRandom().nextDouble() < Config.WILD_HERB_CHANCE.get()) {
            loot.add(new ItemStack(KitchenHerbs.of(wild.get(context.getRandom().nextInt(wild.size()))).seeds().get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
