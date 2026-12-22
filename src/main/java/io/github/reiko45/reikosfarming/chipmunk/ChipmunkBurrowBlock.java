package io.github.reiko45.reikosfarming.chipmunk;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.DenBlock;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Chipmunk Burrow: a neat little hole in a low, mossy hump of earth. Chipmunks sleep in it, bolt down it, and fill its larder
 * with seeds and nuts; an empty hand takes those out. See {@link ChipmunkBurrowBlockEntity}.
 */
public class ChipmunkBurrowBlock extends DenBlock {
    public static final MapCodec<ChipmunkBurrowBlock> CODEC = simpleCodec(ChipmunkBurrowBlock::new);
    /** How high the hump is, in sixteenths of a block. */
    public static final int TOP = 3;
    private static final VoxelShape SHAPE = box(2.0, 0.0, 2.0, 14.0, TOP, 14.0);

    public ChipmunkBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<ChipmunkBurrowBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChipmunkBurrowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Chipmunks.BURROW_BLOCK_ENTITY.get(), ChipmunkBurrowBlockEntity::serverTick);
    }

    /** An empty hand takes the seeds and nuts out of the larder, and looks in. */
    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (!(den instanceof ChipmunkBurrowBlockEntity burrow)) {
            return Component.empty();
        }
        int seeds = burrow.seedCount();
        for (ItemStack stack : burrow.emptyLarder()) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        if (seeds > 0) {
            level.playSound(null, den.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return den.residentCount() == 0 ? Component.translatable("block.reikosfarming.chipmunk_burrow.empty")
                : Component.translatable("block.reikosfarming.chipmunk_burrow.lived_in", den.residentCount(), den.insideCount(), seeds);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ChipmunkBurrowBlockEntity burrow) {
            Containers.dropContents(level, pos, burrow.larder());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.chipmunk_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
