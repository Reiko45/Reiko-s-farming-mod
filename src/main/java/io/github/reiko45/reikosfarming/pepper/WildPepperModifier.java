package io.github.reiko45.reikosfarming.pepper;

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
 * Grass broken in a warm biome now and then drops a hot pepper's seeds, {@code wildPepperChance} of the time: jalapeños in
 * savannas and badlands, chili peppers in savannas and jungles, habaneros in jungles (the biome tags
 * {@code reikosfarming:wild_<pepper>_biomes}). Where more than one grows, it's one of them at random. The data file says which
 * blocks, and that shears don't count.
 */
public class WildPepperModifier extends LootModifier {
    public static final MapCodec<WildPepperModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildPepperModifier::new));

    public WildPepperModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        List<PepperKind> wild = HotPeppers.wildIn(context.getLevel().getBiome(BlockPos.containing(origin)));
        if (!wild.isEmpty() && context.getRandom().nextDouble() < Config.WILD_PEPPER_CHANCE.get()) {
            loot.add(new ItemStack(HotPeppers.wildSeeds(wild.get(context.getRandom().nextInt(wild.size())))));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
