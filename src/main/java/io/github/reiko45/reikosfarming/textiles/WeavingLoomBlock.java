package io.github.reiko45.reikosfarming.textiles;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An upright wooden loom strung with warp threads, that weaves fiber into cloth. (Vanilla's Loom puts patterns on
 * banners; this one makes the cloth.)
 *
 * <ul>
 *   <li>Right-click with flax or cotton (or any fiber with a {@link WeavingRecipe}) to load it; hoppers load it too.</li>
 *   <li>Throw the shuttle: right-click with an empty hand, or give it a redstone pulse. After four passes, three fiber
 *       become one cloth: flax weaves into Linen, cotton into Cotton Cloth.</li>
 *   <li>Right-click with an empty hand to take the cloth, or let a hopper underneath take it. Sneak to take everything
 *       off.</li>
 * </ul>
 */
public class WeavingLoomBlock extends BaseEntityBlock {
    public static final MapCodec<WeavingLoomBlock> CODEC = simpleCodec(WeavingLoomBlock::new);
    /** Which way the weaver's side faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** What's being woven, which colours the cloth on the warp. */
    public static final EnumProperty<LoomCloth> CLOTH = EnumProperty.create("cloth", LoomCloth.class);
    public static final int MAX_PROGRESS = 3;
    /** How much of this batch is woven: 0 with no fiber on, then 1 to {@value #MAX_PROGRESS}. */
    public static final IntegerProperty PROGRESS = IntegerProperty.create("progress", 0, MAX_PROGRESS);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** The frame: two feet, two uprights, the two beams and the warp between them. */
    private static final VoxelShape SHAPE_Z = Shapes.or(box(0, 0, 3, 3, 16, 13), box(13, 0, 3, 16, 16, 13), box(3, 1, 6, 13, 15, 10));
    private static final VoxelShape SHAPE_X = Shapes.or(box(3, 0, 0, 13, 16, 3), box(3, 0, 13, 13, 16, 16), box(6, 1, 3, 10, 15, 13));

    public WeavingLoomBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CLOTH, LoomCloth.NONE)
                .setValue(PROGRESS, 0).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLOTH, PROGRESS, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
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
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_Z : SHAPE_X;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WeavingLoomBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof WeavingLoomBlockEntity loom)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (loom.canWeave(stack)) {
            if (!level.isClientSide()) {
                int taken = loom.addFiber(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.weaving_loom.full_of_fiber"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With cloth waiting, any click takes it. Otherwise the item does what it normally does.
        return loom.getCloth().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WeavingLoomBlockEntity loom)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = loom.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!loom.getCloth().isEmpty()) {
            player.getInventory().placeItemBackInInventory(loom.takeCloth());
            level.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
        WeavingLoomBlockEntity.Pass pass = loom.pass();
        Component message = message(pass, loom);
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who threw the shuttle, or null to say nothing. */
    @Nullable
    private static Component message(WeavingLoomBlockEntity.Pass pass, WeavingLoomBlockEntity loom) {
        return switch (pass) {
            case EMPTY -> Component.translatable("block.reikosfarming.weaving_loom.empty");
            case NOT_ENOUGH -> Component.translatable("block.reikosfarming.weaving_loom.not_enough",
                    loom.recipeFor(loom.getFiber()).map(recipe -> recipe.value().count()).orElse(1));
            case FULL -> Component.translatable("block.reikosfarming.weaving_loom.cloth_full");
            case PASSED -> Component.translatable("block.reikosfarming.weaving_loom.passed", loom.getPasses(), loom.passesNeeded());
            case WOVEN -> null;
        };
    }

    // --- Redstone

    /** A redstone pulse throws the shuttle once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && !level.isClientSide() && level.getBlockEntity(pos) instanceof WeavingLoomBlockEntity loom) {
            loom.pass();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WeavingLoomBlockEntity loom) {
            for (ItemStack stack : loom.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much cloth is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WeavingLoomBlockEntity loom) || loom.getCloth().isEmpty()) {
            return 0;
        }
        ItemStack cloth = loom.getCloth();
        return 1 + cloth.getCount() * 14 / cloth.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.weaving_loom.hint").withStyle(ChatFormatting.GRAY));
    }
}
