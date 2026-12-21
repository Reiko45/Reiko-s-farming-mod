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
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Mason Bee House: a little bee hotel under a stepped roof, with room in its frame for six Nesting Tubes, open ends to the
 * front. It hangs at the back of its block, so it sits flat against a wall or fence post. See {@link MasonBeeHouseBlockEntity}.
 *
 * <ul>
 *   <li>Right-click with Nesting Tubes to fill its frame, with Mason Bee Cocoons to put them in to hatch, and with a caught Mason
 *       Bee to let it in.</li>
 *   <li>Right-click with an empty hand to see how it's doing; sneak to take out a sealed tube whose cocoons are spun.</li>
 *   <li>The tubes show in its front, open or walled up with mud. Comparators read how many tubes are ready.</li>
 * </ul>
 */
public class MasonBeeHouseBlock extends BaseEntityBlock {
    public static final MapCodec<MasonBeeHouseBlock> CODEC = simpleCodec(MasonBeeHouseBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How many Nesting Tubes are in its frame. */
    public static final IntegerProperty TUBES = IntegerProperty.create("tubes", 0, MasonBeeHouseBlockEntity.MAX_TUBES);
    /** How many of them are walled up with mud (they're shown first). */
    public static final IntegerProperty SEALED = IntegerProperty.create("sealed", 0, MasonBeeHouseBlockEntity.MAX_TUBES);

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(rotated(facing, 2, 1, 7, 14, 10, 16), rotated(facing, 1, 10, 7, 15, 14, 16));
        }
    }

    public MasonBeeHouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TUBES, 0).setValue(SEALED, 0));
    }

    /** A box given as if the house faced north (its front towards z = 0), turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TUBES, SEALED);
    }

    /** It faces away from the wall it's put against, or towards whoever puts it on the ground. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MasonBeeHouseBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, WildBees.MASON_BEE_HOUSE_BLOCK_ENTITY.get(), MasonBeeHouseBlockEntity::serverTick);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MasonBeeHouseBlockEntity house
                ? house.readyTubes() * 15 / MasonBeeHouseBlockEntity.MAX_TUBES : 0;
    }

    /** Breaking it spills its tubes and cocoons. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MasonBeeHouseBlockEntity house) {
            for (ItemStack stack : house.contents()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MasonBeeHouseBlockEntity house)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean tube = stack.is(WildBees.NESTING_TUBE.get());
        boolean cocoons = stack.is(WildBees.MASON_BEE_COCOONS.get());
        boolean bee = stack.is(WildBees.MASON_BEE.get());
        if (!tube && !cocoons && !bee) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int used;
            if (tube) {
                used = house.addTube() ? 1 : 0;
            } else if (cocoons) {
                used = house.addCocoons(stack.getCount());
            } else {
                used = house.addBee() ? 1 : 0;
            }
            if (used > 0) {
                stack.consume(used, player);
                level.playSound(null, pos, tube ? SoundEvents.BAMBOO_WOOD_PLACE : SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 0.8F, 1.3F);
                showStatus(player, house);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.mason_bee_house."
                        + (tube ? "tubes_full" : cocoons ? "cocoons_full" : "bees_full")), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MasonBeeHouseBlockEntity house)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (player.isSecondaryUseActive()) {
                ItemStack taken = house.takeReadyTube();
                if (!taken.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(taken);
                    level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_BREAK, SoundSource.BLOCKS, 0.8F, 1.3F);
                    return InteractionResult.SUCCESS;
                }
            }
            house.survey(serverLevel);
            showStatus(player, house);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Shows "Mason Bee House: 3 bees, 4 / 6 tubes (2 sealed, 1 ready), 2 cocoons" and, if its bees can't nest, why: no tubes, nothing
     * in flower, or no mud.
     */
    public static void showStatus(Player player, MasonBeeHouseBlockEntity house) {
        String key = "block.reikosfarming.mason_bee_house.";
        MutableComponent message = Component.translatable(key + "status", house.bees(), house.tubes(), MasonBeeHouseBlockEntity.MAX_TUBES,
                house.sealedTubes(), house.readyTubes());
        if (house.cocoons() > 0) {
            message.append(" ").append(Component.translatable(key + "cocoons", house.cocoons()));
        }
        if (house.tubes() == 0) {
            message.append(" ").append(Component.translatable(key + "no_tubes"));
        } else if (house.bees() > 0 && !house.hasForage()) {
            message.append(" ").append(Component.translatable(key + "no_forage", Config.MASON_BEE_RADIUS.get()));
        } else if (house.bees() > 0 && !house.hasMud()) {
            message.append(" ").append(Component.translatable(key + "no_mud", MasonBeeHouseBlockEntity.MUD_REACH));
        }
        player.displayClientMessage(message, true);
    }
}
