package io.github.reiko45.reikosfarming.greywater;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Compost Toilet: a wooden box seat over a chamber, for the outhouse. It takes no water at all.
 *
 * <ul>
 *   <li>Right-click with an empty hand to use it. Its lid then stands open until it gets a scoop of cover (Wood Ash, leaves or
 *       grass, {@link Greywater#TOILET_COVERS}); it can't be used again before.</li>
 *   <li>Once full ({@code compostToiletUses}), it rests and turns into Humus ({@code compostToiletTime}; twice as fast with
 *       Earthworms in it). Right-click with an empty hand to take the Humus out, or let a hopper below do it.</li>
 *   <li>Sneak and right-click with an empty hand to see how full it is. Comparators read it too.</li>
 * </ul>
 */
public class CompostToiletBlock extends BaseEntityBlock {
    public static final MapCodec<CompostToiletBlock> CODEC = simpleCodec(CompostToiletBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the lid stands open, waiting for a scoop of cover. */
    public static final BooleanProperty LID = BooleanProperty.create("lid");

    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 10, 15), box(1, 10, 11, 15, 16, 15));
    private static final String KEY = "block.reikosfarming.compost_toilet.";

    public CompostToiletBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LID, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LID);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Shapes.or(box(1, 0, 1, 15, 10, 15), box(1, 10, 1, 15, 16, 5));
            case EAST -> Shapes.or(box(1, 0, 1, 15, 10, 15), box(1, 10, 1, 5, 16, 15));
            case WEST -> Shapes.or(box(1, 0, 1, 15, 10, 15), box(11, 10, 1, 15, 16, 15));
            default -> SHAPE;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompostToiletBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Greywater.COMPOST_TOILET_BLOCK_ENTITY.get(), CompostToiletBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostToiletBlockEntity toilet)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Greywater.TOILET_COVERS)) {
            if (!level.isClientSide()) {
                if (toilet.cover()) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    int most = Config.COMPOST_TOILET_USES.get();
                    player.displayClientMessage(toilet.isComposting() ? Component.translatable(KEY + "full_now")
                            : Component.translatable(KEY + "covered", toilet.getUses(), most), true);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "no_cover_needed"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Soils.EARTHWORM.get())) {
            if (!level.isClientSide()) {
                if (toilet.addWorms()) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    player.displayClientMessage(Component.translatable(KEY + "worms"), true);
                } else {
                    player.displayClientMessage(Component.translatable(KEY + "has_worms"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostToiletBlockEntity toilet) || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(use(level, pos, player, toilet), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What an empty hand does, and what it's told. */
    private static Component use(Level level, BlockPos pos, Player player, CompostToiletBlockEntity toilet) {
        int most = Config.COMPOST_TOILET_USES.get();
        if (toilet.getHumus() > 0) {
            ItemStack humus = toilet.takeHumus();
            int count = humus.getCount();
            if (!player.getInventory().add(humus)) {
                player.drop(humus, false);
            }
            level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            return Component.translatable(KEY + "emptied", count);
        }
        if (toilet.isComposting()) {
            return Component.translatable(KEY + "composting",
                    StringUtil.formatTickDuration(toilet.ticksLeft(), level.tickRateManager().tickrate()));
        }
        if (toilet.needsCover()) {
            return Component.translatable(KEY + "needs_cover");
        }
        if (player.isSecondaryUseActive()) {
            return Component.translatable(KEY + "status", toilet.getUses(), most);
        }
        toilet.use();
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.0F);
        return Component.translatable(KEY + "used", toilet.getUses(), most);
    }

    /** Humus that's ready spills out when it's broken; what's still composting is lost. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CompostToiletBlockEntity toilet) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), toilet.takeHumus());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CompostToiletBlockEntity toilet ? toilet.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
