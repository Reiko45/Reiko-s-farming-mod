package io.github.reiko45.reikosfarming.paper;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Grass broken in plains, meadows and taigas (the biome tag {@link Papermaking#WILD_HEMP_BIOMES}) now and then drops Hemp
 * Seeds, {@code wildHempChance} of the time. That's how a hemp field starts. The data file says which blocks, and that shears
 * don't count.
 */
public class WildHempModifier extends LootModifier {
    public static final MapCodec<WildHempModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildHempModifier::new));

    public WildHempModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(Papermaking.WILD_HEMP_BIOMES)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_HEMP_CHANCE.get()) {
            loot.add(new ItemStack(Papermaking.HEMP_SEEDS.get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
