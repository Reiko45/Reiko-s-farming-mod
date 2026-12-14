package io.github.reiko45.reikosfarming.paper;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.mill.MillPower;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A paper press: a shallow spruce vat between two posts, with a beam across the top and an iron screw that brings a plate
 * down onto the frame in the vat. The frame fitted hangs on its post.
 *
 * <ul>
 *   <li>Right-click with a water bucket to fill the vat (pipes, a Water Tower or a Rain Collector beside it fill it too), and
 *       with hemp, sugar cane, bamboo or another paper plant to put it in to beat into pulp.</li>
 *   <li>Right-click with an empty hand to turn the screw. A few turns press a batch: three sheets of Paper from one hemp.
 *       Right-click again to take it out.</li>
 *   <li>Sneak and right-click with an empty hand to change the frame: sheets of paper, a Seed Packet (put the seeds in too:
 *       the packet is folded round them), or a sheet of Labels.</li>
 *   <li>A Windmill on Mill Shafts above or a Water Wheel beside turns the screw by itself, and hoppers fill it and empty it.</li>
 * </ul>
 */
public class PaperPressBlock extends BaseEntityBlock {
    public static final MapCodec<PaperPressBlock> CODEC = simpleCodec(PaperPressBlock::new);
    /** Which way the ledge the pressed paper waits on faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The frame fitted under the plate. */
    public static final EnumProperty<PaperFrame> FRAME = EnumProperty.create("frame", PaperFrame.class);
    /** How far down the plate has come on this batch. */
    public static final IntegerProperty PRESS = IntegerProperty.create("press", 0, 3);
    /** What's in the vat. */
    public static final EnumProperty<PressContents> CONTENTS = EnumProperty.create("contents", PressContents.class);
    /** Whether something pressed is waiting on the ledge. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 6, 15), box(0, 0, 6, 16, 16, 10));

    public PaperPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FRAME, PaperFrame.SHEET).setValue(PRESS, 0)
                .setValue(CONTENTS, PressContents.EMPTY).setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FRAME, PRESS, CONTENTS, FILLED);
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
        return new PaperPressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Papermaking.PAPER_PRESS_BLOCK_ENTITY.get(), PaperPressBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PaperPressBlockEntity press)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        // A water bucket (or any other container of water) fills the vat.
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        boolean pulp = press.isPulp(stack);
        if (pulp || press.isSeed(stack)) {
            if (!level.isClientSide()) {
                int taken = press.add(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, pulp ? SoundEvents.GRASS_PLACE : SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.7F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable(pulp
                            ? "block.reikosfarming.paper_press.full_of_pulp" : "block.reikosfarming.paper_press.full_of_seeds"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With something pressed waiting, any click takes it. Otherwise the item does what it normally does.
        return press.getOutput().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PaperPressBlockEntity press)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            PaperFrame frame = press.swapFrame();
            level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7F, 1.2F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.paper_press.frame." + frame.getSerializedName()), true);
            return InteractionResult.CONSUME;
        }
        if (!press.getOutput().isEmpty()) {
            player.getInventory().placeItemBackInInventory(press.takeOutput());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        MillPower.Power drive = press.getDrive();
        if (press.getPower() > 0.0F && press.ready() == PaperPressBlockEntity.Press.TURNED) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.paper_press." + drive.messageKey(),
                    Math.round(press.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        Component message = message(press, press.turnByHand());
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the screw, or null when the batch is done (it shows on the ledge). */
    @Nullable
    static Component message(PaperPressBlockEntity press, PaperPressBlockEntity.Press result) {
        String frame = Component.translatable("block.reikosfarming.paper_press.frame_name." + press.getFrame().getSerializedName()).getString();
        return switch (result) {
            case NO_PULP -> Component.translatable("block.reikosfarming.paper_press.no_pulp");
            case NO_RECIPE -> Component.translatable("block.reikosfarming.paper_press.no_recipe", frame);
            case NOT_ENOUGH -> press.recipe().map(recipe -> Component.translatable("block.reikosfarming.paper_press.not_enough",
                    recipe.value().count(), frame)).orElse(Component.translatable("block.reikosfarming.paper_press.no_pulp"));
            case NO_WATER -> Component.translatable("block.reikosfarming.paper_press.no_water");
            case NO_SEEDS -> Component.translatable("block.reikosfarming.paper_press.no_seeds", PaperPressBlockEntity.seedsPerPacket());
            case FULL -> Component.translatable("block.reikosfarming.paper_press.output_full");
            case TURNED -> Component.translatable("block.reikosfarming.paper_press.turned", press.handTurnsDone(), PaperPressBlockEntity.handTurns(),
                    frame);
            case MADE -> null;
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PaperPressBlockEntity press) {
            for (ItemStack stack : press.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much is waiting to be taken out

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof PaperPressBlockEntity press) || press.getOutput().isEmpty()) {
            return 0;
        }
        ItemStack made = press.getOutput();
        return 1 + made.getCount() * 14 / made.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.paper_press.hint").withStyle(ChatFormatting.GRAY));
    }
}
