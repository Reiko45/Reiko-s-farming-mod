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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Belt Sorter: a length of belt under a frame with a gate over each side. Each gate is hung with the items it lets through (up to
 * {@value BeltSorterBlockEntity#KINDS} kinds each side): those turn off the belt there, and everything else goes straight on. So a
 * line of sorters sends each crop down its own branch.
 *
 * <ul>
 *   <li>Right-click the left or right half of it with an item to send that item off that side; right-click with it again to stop.</li>
 *   <li>Right-click with an empty hand to see how it's set (or take what's on it).</li>
 *   <li>If what a gate's items go into is full, they wait there, and the belt backs up behind them.</li>
 * </ul>
 */
public class BeltSorterBlock extends BeltDividerBlock {
    public static final MapCodec<BeltSorterBlock> CODEC = simpleCodec(BeltSorterBlock::new);
    private static final Map<Direction, VoxelShape> FRAMES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // A bar over each side, between its corner posts.
            FRAMES.put(facing, Shapes.or(turned(facing, 0, 9, 0, 2, 13, 16), turned(facing, 14, 9, 0, 16, 13, 16)));
        }
    }

    public BeltSorterBlock(Properties properties) {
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
        return new BeltSorterBlockEntity(pos, state);
    }

    @Override
    protected BlockEntityType<? extends ConveyorBeltBlockEntity> blockEntityType() {
        return Conveying.BELT_SORTER_BLOCK_ENTITY.get();
    }

    /** With an item: sends it off the side clicked from now on, or, if it already went that way, stops sending it there. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || Conveying.isConveyorPart(stack) || !(level.getBlockEntity(pos) instanceof BeltSorterBlockEntity sorter)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            boolean right = onRightHalf(state.getValue(FACING), hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
            Component side = Component.translatable("block.reikosfarming.belt_sorter." + (right ? "right" : "left"));
            switch (sorter.toggle(right, stack)) {
                case ADDED -> {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.belt_sorter.added", stack.getHoverName(), side), true);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
                }
                case REMOVED -> {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.belt_sorter.removed", stack.getHoverName(), side), true);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
                }
                case FULL -> player.displayClientMessage(Component.translatable("block.reikosfarming.belt_sorter.full", side,
                        BeltSorterBlockEntity.KINDS), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected Component describe(ConveyorBeltBlockEntity belt) {
        return belt instanceof BeltSorterBlockEntity sorter ? sorter.describe() : Component.empty();
    }
}
