package io.github.reiko45.reikosfarming.pigfarm;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
 * A Pigsty: a little wooden pig ark with a curved tin roof and a straw bed inside, for the pigs around it to live at.
 *
 * <ul>
 *   <li>Right-click with wheat, or a hay or straw bale (nine straws), to bed it; hoppers and pipes can too.</li>
 *   <li>While it's bedded, the pigs within {@code pigstyRadius} blocks live there: they're happier, and their litters have a
 *       piglet more.</li>
 *   <li>They foul the straw into Manure as they go. Muck it out with a shovel, or let a hopper under it take the Manure: a sty
 *       with {@value PigstyBlockEntity#MANURE_CAPACITY} Manure in it is too filthy to live in.</li>
 *   <li>Right-click with an empty hand to see its bedding, its Manure and how many pigs live there.</li>
 * </ul>
 */
public class PigstyBlock extends BaseEntityBlock {
    public static final MapCodec<PigstyBlock> CODEC = simpleCodec(PigstyBlock::new);
    /** Which way its open front faces. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether it has straw in it. */
    public static final BooleanProperty BEDDED = BooleanProperty.create("bedded");

    /** Its floor, walls and roof: open at the front, so it doesn't box a pig in. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0), Block.box(1.0, 2.0, 1.0, 15.0, 14.0, 15.0));

    public PigstyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BEDDED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BEDDED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Its open front faces the player who placed it.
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PigstyBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PigFarming.PIGSTY_BLOCK_ENTITY.get(), PigstyBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PigstyBlockEntity sty)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(ItemTags.SHOVELS)) {
            if (sty.manure() <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                ItemStack manure = sty.muckOut();
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, manure);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level.playSound(null, pos, SoundEvents.MUD_BREAK, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!PigstyBlockEntity.isBedding(stack)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = sty.insertBedding(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
            showStatus(player, sty);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PigstyBlockEntity sty)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            showStatus(player, sty);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Shows "Pigsty: 12 / 32 straw, 3 Manure, 4 pigs live here" (or that it needs bedding, or mucking out) above the hotbar. */
    private static void showStatus(Player player, PigstyBlockEntity sty) {
        Component message;
        if (sty.bedding() <= 0) {
            message = Component.translatable("block.reikosfarming.pigsty.unbedded", Config.PIGSTY_RADIUS.get());
        } else if (sty.manure() >= PigstyBlockEntity.MANURE_CAPACITY) {
            message = Component.translatable("block.reikosfarming.pigsty.filthy");
        } else {
            message = Component.translatable("block.reikosfarming.pigsty.status", sty.bedding(), PigstyBlockEntity.BEDDING_CAPACITY,
                    sty.manure(), sty.residents());
        }
        player.displayClientMessage(message, true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PigstyBlockEntity sty && sty.manure() > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), sty.muckOut());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much bedding is left

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof PigstyBlockEntity sty) || sty.bedding() == 0) {
            return 0;
        }
        return 1 + sty.bedding() * 14 / PigstyBlockEntity.BEDDING_CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.pigsty.hint").withStyle(ChatFormatting.GRAY));
    }
}
