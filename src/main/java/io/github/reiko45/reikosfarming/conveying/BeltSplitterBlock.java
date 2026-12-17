package io.github.reiko45.reikosfarming.conveying;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Belt Splitter: a length of belt under a frame with a gate over each side and its front. It shares what comes onto it out
 * between every way out that has something to take it (a belt, a block with an item handler, or a cart parked there): a lot each,
 * in turn, left, straight on, then right. A way out that's full is skipped until it has room. With nothing at any of them, it
 * carries everything straight off its end, as a belt does.
 *
 * <p>Right-click it with items to put them on, as on a belt.
 */
public class BeltSplitterBlock extends BeltDividerBlock {
    public static final MapCodec<BeltSplitterBlock> CODEC = simpleCodec(BeltSplitterBlock::new);
    private static final Map<Direction, VoxelShape> FRAMES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // A bar over each side and over the front, between the corner posts.
            FRAMES.put(facing, Shapes.or(turned(facing, 0, 10, 0, 2, 12, 16), turned(facing, 14, 10, 0, 16, 12, 16),
                    turned(facing, 0, 10, 0, 16, 12, 2)));
        }
    }

    public BeltSplitterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape frame(Direction facing) {
        return FRAMES.get(facing);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BeltSplitterBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<? extends ConveyorBeltBlockEntity> blockEntityType() {
        return Conveying.BELT_SPLITTER_BLOCK_ENTITY.get();
    }

    /** With items: puts them on where it starts, as on a belt. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || Conveying.isConveyorPart(stack) || !(level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            ItemStack left = belt.accept(stack.copy(), null, false);
            int put = stack.getCount() - left.getCount();
            if (put > 0) {
                stack.consume(put, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.conveyor_belt.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected Component describe(ConveyorBeltBlockEntity belt) {
        return belt instanceof BeltSplitterBlockEntity splitter ? splitter.describe() : Component.empty();
    }
}
