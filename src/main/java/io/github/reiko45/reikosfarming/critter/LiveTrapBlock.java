package io.github.reiko45.reikosfarming.critter;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Live Trap: a long wire-mesh cage with a spring door at one end and a treadle plate inside. See {@link LiveTrapBlockEntity}.
 *
 * <ul>
 *   <li>Right-click with food to bait it. At night a raccoon, skunk or opossum that likes the bait comes for it, and the door
 *       drops shut behind it.</li>
 *   <li>Right-click with wool, a carpet or canvas to throw a cover over it: a skunk in a covered trap keeps calm.</li>
 *   <li>Sneak and right-click with an empty hand: let out what's inside (a skunk in a trap that isn't covered sprays you);
 *       set the door again; or take the cover off.</li>
 *   <li>Break it with an animal inside and the trap keeps it, to carry off and let go somewhere far from the farm.</li>
 * </ul>
 */
public class LiveTrapBlock extends BaseEntityBlock {
    public static final MapCodec<LiveTrapBlock> CODEC = simpleCodec(LiveTrapBlock::new);
    /** The end with the door: toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the door is propped up, set to catch. */
    public static final BooleanProperty SET = BooleanProperty.create("set");
    /** Whether there's a cloth thrown over it. */
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES.put(facing, facing.getAxis() == Direction.Axis.Z ? Block.box(3, 0, 1, 13, 10, 15) : Block.box(1, 0, 3, 15, 10, 13));
        }
    }

    public LiveTrapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SET, true).setValue(COVERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SET, COVERED);
    }

    /** Placed door toward the player, set to catch; shut, if there's an animal in it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean full = context.getItemInHand().has(NightCritters.TRAPPED_ANIMAL.get());
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(SET, !full);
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
        return SHAPES.getOrDefault(state.getValue(FACING), Shapes.block());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        // The cage is a model; the bait and the animal inside are drawn by LiveTrapRenderer.
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LiveTrapBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof LiveTrapBlockEntity trap)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(NightCritters.TRAP_COVERS) && !state.getValue(COVERED)) {
            if (!level.isClientSide()) {
                trap.cover(stack.split(1));
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (LiveTrapBlockEntity.isBait(stack)) {
            if (trap.hasAnimal() || !trap.bait().isEmpty() || !state.getValue(SET)) {
                tell(level, player, trap.status());
                return ItemInteractionResult.CONSUME;
            }
            if (!level.isClientSide()) {
                trap.setBait(stack.split(1));
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
                tell(level, player, Component.translatable("block.reikosfarming.live_trap.baited", trap.bait().getHoverName()));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof LiveTrapBlockEntity trap)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive()) {
            tell(level, player, trap.status());
        } else if (trap.hasAnimal()) {
            trap.release(player);
        } else if (!state.getValue(SET)) {
            trap.setDoor(true);
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1.3F);
            tell(level, player, Component.translatable("block.reikosfarming.live_trap.set"));
        } else if (state.getValue(COVERED)) {
            ItemStack cover = trap.uncover();
            if (!player.addItem(cover)) {
                player.drop(cover, false);
            }
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
        } else if (!trap.bait().isEmpty()) {
            ItemStack bait = trap.takeBait();
            if (!player.addItem(bait)) {
                player.drop(bait, false);
            }
        } else {
            tell(level, player, trap.status());
        }
        return InteractionResult.CONSUME;
    }

    private static void tell(Level level, Player player, Component message) {
        if (!level.isClientSide()) {
            player.displayClientMessage(message, true);
        }
    }

    // --- Breaking

    /**
     * Breaking it drops the bait and the cover. The trap keeps any animal in it (see the loot table); a skunk in a trap with no
     * cover over it sprays whoever picks it up.
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof LiveTrapBlockEntity trap) {
            if (trap.holdsSkunk() && !state.getValue(COVERED) && !player.isCreative()) {
                trap.sprayAt(serverLevel, player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LiveTrapBlockEntity trap) {
            trap.dropExtras();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.live_trap.hint").withStyle(ChatFormatting.GRAY));
    }
}
