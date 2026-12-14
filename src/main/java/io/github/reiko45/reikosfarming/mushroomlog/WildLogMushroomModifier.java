package io.github.reiko45.reikosfarming.mushroomlog;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Chopping a log of a living tree now and then turns up a mushroom growing on it, {@code wildLogMushroomChance} of the time:
 * a Shiitake on oak and dark oak ({@link LogMushrooms#SHIITAKE_TREES}), an Oyster Mushroom on birch
 * ({@link LogMushrooms#OYSTER_TREES}). Only trees with their own leaves count, so logs set down and broken again give
 * nothing.
 */
public class WildLogMushroomModifier extends LootModifier {
    public static final MapCodec<WildLogMushroomModifier> CODEC = RecordCodecBuilder.mapCodec(
            instance -> codecStart(instance).apply(instance, WildLogMushroomModifier::new));
    /** How far up a trunk the leaves can start, and how far round its top they're looked for. */
    private static final int TRUNK_REACH = 16;
    private static final int CANOPY = 3;

    public WildLogMushroomModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (state == null || origin == null) {
            return loot;
        }
        for (LogMushroom kind : LogMushroom.values()) {
            if (state.is(kind.foundOn())) {
                if (context.getRandom().nextDouble() < Config.WILD_LOG_MUSHROOM_CHANCE.get()
                        && isLivingTree(context.getLevel(), BlockPos.containing(origin))) {
                    loot.add(new ItemStack(kind.mushroom()));
                }
                break;
            }
        }
        return loot;
    }

    /**
     * Whether the log that was at {@code pos} belonged to a living tree: up its trunk (the logs left above it) there are
     * natural leaves, ones no player placed.
     */
    public static boolean isLivingTree(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 0; i < TRUNK_REACH && level.getBlockState(cursor.move(Direction.UP)).is(BlockTags.LOGS); i++) {
            // climb to the top of the trunk
        }
        int top = cursor.getY();
        for (BlockPos at : BlockPos.betweenClosed(pos.getX() - CANOPY, top - CANOPY, pos.getZ() - CANOPY,
                pos.getX() + CANOPY, top + 1, pos.getZ() + CANOPY)) {
            BlockState state = level.getBlockState(at);
            if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public MapCodec<? extends LootModifier> codec() {
        return CODEC;
    }
}
