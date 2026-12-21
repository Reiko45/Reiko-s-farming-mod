package io.github.reiko45.reikosfarming.wildbee;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
 * A Bumblebee Box: a snug wooden nest box with a round door and a little landing board on its front, lined with wool, for a
 * bumblebee colony. Set it in a greenhouse, or by cold frames, where honeybees won't work. See {@link BumblebeeBoxBlockEntity}.
 *
 * <ul>
 *   <li>Right-click with a Bumblebee Queen to start a colony, with a caught Bumblebee to add a worker to one, and with Sugar or a
 *       honey bottle to fill its sugar water.</li>
 *   <li>Right-click with an empty hand to see how the colony's doing; sneak to take out the young queens it raised.</li>
 *   <li>It keeps its colony when broken. Comparators read how strong the colony is (15 with young queens waiting).</li>
 * </ul>
 */
public class BumblebeeBoxBlock extends BaseEntityBlock {
    public static final MapCodec<BumblebeeBoxBlock> CODEC = simpleCodec(BumblebeeBoxBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether a colony (or its young queens) is in it: a bee looks out of the door. */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 10, 14), Block.box(1, 10, 1, 15, 12, 15));

    public BumblebeeBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OCCUPIED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OCCUPIED);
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BumblebeeBoxBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, WildBees.BUMBLEBEE_BOX_BLOCK_ENTITY.get(), BumblebeeBoxBlockEntity::serverTick);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BumblebeeBoxBlockEntity box ? box.signal() : 0;
    }

    /** A queen starts a colony, a worker joins one, and Sugar or honey fills its sugar water. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BumblebeeBoxBlockEntity box)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(WildBees.BUMBLEBEE_QUEEN.get()) || stack.is(WildBees.BUMBLEBEE.get())) {
            if (!level.isClientSide()) {
                boolean queen = stack.is(WildBees.BUMBLEBEE_QUEEN.get());
                boolean added = queen ? box.addQueen() : box.addWorker();
                if (added) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1.0F, 0.7F);
                    showStatus(player, box);
                } else {
                    String why = queen ? "has_queen" : box.hasQueen() ? "full" : "no_queen";
                    player.displayClientMessage(Component.translatable("block.reikosfarming.bumblebee_box." + why), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (BumblebeeBoxBlockEntity.isFood(stack)) {
            if (!level.isClientSide()) {
                boolean honey = !stack.is(WildBees.BUMBLEBEE_FOOD);
                // One honey bottle at a time, so the bottle comes back; Sugar a stack at a time.
                int taken = box.feed(honey ? stack.copyWithCount(1) : stack, false);
                if (taken > 0) {
                    if (honey) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                                new ItemStack(Items.GLASS_BOTTLE)));
                    } else {
                        stack.consume(taken, player);
                    }
                    level.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.BLOCKS, 0.6F, 1.2F);
                }
                showStatus(player, box);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows how it's doing; sneaking, it takes out the young queens. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BumblebeeBoxBlockEntity box)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            if (player.isSecondaryUseActive() && box.youngQueens() > 0) {
                player.getInventory().placeItemBackInInventory(box.takeQueens());
                level.playSound(null, pos, SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1.0F, 0.7F);
            }
            showStatus(player, box);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Shows "Bumblebee Box: a queen and 5 workers, half way through its life; 4 feeds of sugar water" (or that it's empty, that
     * there's nothing in flower, or how many young queens are waiting) above the hotbar.
     */
    public static void showStatus(Player player, BumblebeeBoxBlockEntity box) {
        String key = "block.reikosfarming.bumblebee_box.";
        MutableComponent message;
        if (box.youngQueens() > 0) {
            message = Component.translatable(key + "young_queens", box.youngQueens());
        } else if (!box.hasQueen()) {
            message = Component.translatable(key + "empty");
        } else {
            int life = Config.BUMBLEBEE_COLONY_LIFE.get();
            int percent = Math.min(100, box.age() * 100 / Math.max(1, life));
            message = Component.translatable(key + "status", box.workers(), percent);
            if (!box.hasForage()) {
                message.append(" ").append(Component.translatable(key + "no_forage", Config.BUMBLEBEE_RADIUS.get()));
            }
        }
        if (box.food() > 0) {
            message.append(" ").append(Component.translatable(key + "food", box.food()));
        }
        player.displayClientMessage(message, true);
    }
}
