package io.github.reiko45.reikosfarming.soil;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Earthworms: digging up a block in {@code reikosfarming:worm_soil} (dirt, grass and mud) now
 * and then turns up an Earthworm, at the chance in {@link Earthworms#chance}.
 */
public class EarthwormsModifier extends LootModifier {
    public static final MapCodec<EarthwormsModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, EarthwormsModifier::new));

    public EarthwormsModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || origin == null || !state.is(Soils.WORM_SOIL)) {
            return loot;
        }
        if (Earthworms.rollWorm(context.getLevel(), BlockPos.containing(origin), context.getRandom())) {
            loot.add(new ItemStack(Soils.EARTHWORM.get()));
        }
        return loot;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
