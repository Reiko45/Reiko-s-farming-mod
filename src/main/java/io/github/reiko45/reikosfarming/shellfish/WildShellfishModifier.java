package io.github.reiko45.reikosfarming.shellfish;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Sand, gravel and clay dug from the sea floor (with salt water over it, in {@link Shellfish#SALT_WATER}) now and then turn up
 * a live shellfish, {@code wildShellfishChance} of the time: an oyster in warm seas and mangroves, a mussel elsewhere. The data
 * file says which blocks.
 */
public class WildShellfishModifier extends LootModifier {
    public static final MapCodec<WildShellfishModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildShellfishModifier::new));

    public WildShellfishModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return loot;
        }
        ServerLevel level = context.getLevel();
        BlockPos pos = BlockPos.containing(origin);
        Holder<Biome> biome = level.getBiome(pos);
        if (!isSeaFloor(level, pos, biome)) {
            return loot;
        }
        if (context.getRandom().nextDouble() < Shellfish.wildChance()) {
            loot.add(new ItemStack(Shellfish.wildShellfish(biome)));
        }
        return loot;
    }

    /** Whether {@code pos}, just dug out, was sea floor: salt water over it in a sea, a beach or a mangrove. */
    public static boolean isSeaFloor(ServerLevel level, BlockPos pos, Holder<Biome> biome) {
        return Shellfish.isSaltWater(biome) && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
