package io.github.reiko45.reikosfarming.basketry;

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
 * Grass broken in swamps and by rivers (the biome tag {@link Basketry#WILD_WILLOW_BIOMES}) now and then drops a Willow Cutting,
 * {@code wildWillowChance} of the time. That's how a willow bed starts. The data file says which blocks, and that shears don't
 * count.
 */
public class WildWillowModifier extends LootModifier {
    public static final MapCodec<WildWillowModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildWillowModifier::new));

    public WildWillowModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null || !context.getLevel().getBiome(BlockPos.containing(origin)).is(Basketry.WILD_WILLOW_BIOMES)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Config.WILD_WILLOW_CHANCE.get()) {
            loot.add(new ItemStack(Basketry.WILLOW_CUTTING.get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
