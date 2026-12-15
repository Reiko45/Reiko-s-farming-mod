package io.github.reiko45.reikosfarming.leather;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Tanning Rack: an upright frame of poles on two feet, with a hide laced into it with cord. Right-click it with a hide to
 * lace it in.
 *
 * <ul>
 *   <li>A Raw Hide is scraped clean with a Fleshing Knife, {@value #STROKES} strokes of it: a Scraped Hide, ready for the
 *       {@link TanningVatBlock vat}.</li>
 *   <li>A wet Tanned Hide or Tanned Pelt dries on it, in {@code hideDryingMinutes} of weather that isn't raining on it, into
 *       Leather or a Hide Rug.</li>
 * </ul>
 *
 * <p>An empty hand takes a scraped hide or finished leather or rug down, and otherwise says how it's getting on; sneak to take
 * down anything. A hopper can put tanned hides in from above and take the leather out below.
 */
public class TanningRackBlock extends BaseEntityBlock {
    public static final MapCodec<TanningRackBlock> CODEC = simpleCodec(TanningRackBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<RackHide> HIDE = EnumProperty.create("hide", RackHide.class);
    /** Strokes of the Fleshing Knife it takes to scrape a raw hide clean. */
    public static final int STROKES = 4;

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(rotated(facing, 1, 0, 7, 15, 16, 9), rotated(facing, 0, 0, 3, 4, 2, 13),
                    rotated(facing, 12, 0, 3, 16, 2, 13));
        }
    }

    public TanningRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HIDE, RackHide.NONE));
    }

    /** A box given for a rack facing north, turned to face {@code facing}. */
    static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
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
        builder.add(FACING, HIDE);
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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TanningRackBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Tanning.TANNING_RACK_BLOCK_ENTITY.get(), TanningRackBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        RackHide on = state.getValue(HIDE);
        RackHide laced = RackHide.of(stack);
        if (on == RackHide.NONE && laced != null) {
            if (!level.isClientSide()) {
                rack.lace(laced);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0F, 0.9F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (on == RackHide.RAW && stack.getItem() instanceof FleshingKnifeItem) {
            if (!level.isClientSide()) {
                scrape(rack, (ServerLevel) level, pos, player, stack, hand);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** One stroke of the Fleshing Knife in {@code knife} over the raw hide on {@code rack}. */
    private static void scrape(TanningRackBlockEntity rack, ServerLevel level, BlockPos pos, Player player, ItemStack knife,
            InteractionHand hand) {
        boolean clean = rack.scrape();
        knife.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.2F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Tanning.RAW_HIDE.get())),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.05);
        player.displayClientMessage(clean ? Component.translatable("block.reikosfarming.tanning_rack.scraped")
                : Component.translatable("block.reikosfarming.tanning_rack.stroke", rack.strokes(), STROKES), true);
    }

    /**
     * An empty hand takes down a scraped hide or the finished leather or rug, and otherwise says how the hide's getting on;
     * sneaking, it takes down whatever's on the rack.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack)) {
            return InteractionResult.PASS;
        }
        RackHide on = state.getValue(HIDE);
        if (on == RackHide.NONE) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (on == RackHide.SCRAPED || on.isFinished() || player.isSecondaryUseActive()) {
                for (ItemStack taken : rack.takeDown()) {
                    player.getInventory().placeItemBackInInventory(taken);
                }
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            } else {
                player.displayClientMessage(rack.describe(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TanningRackBlockEntity rack) {
            for (ItemStack stack : rack.contents(state.getValue(HIDE))) {
                popResource(level, pos, stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Full once the leather or rug is ready, halfway while a hide is on it. */
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        RackHide on = state.getValue(HIDE);
        return on.isFinished() ? 15 : on == RackHide.NONE ? 0 : 7;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tanning_rack.hint").withStyle(ChatFormatting.GRAY));
    }
}
