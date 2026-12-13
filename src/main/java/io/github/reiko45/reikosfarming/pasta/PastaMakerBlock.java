package io.github.reiko45.reikosfarming.pasta;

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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pasta machine: two steel rollers in a steel frame with a crank on its side, clamped to a pastry board, with a flour bin
 * on top and an egg cup beside it.
 *
 * <ul>
 *   <li>Right-click with flour or eggs to put them in.</li>
 *   <li>Right-click with an empty hand to turn the crank. A few turns roll a sheet and cut it into pasta or noodles. Right-click
 *       again to take the pasta out.</li>
 *   <li>Sneak and right-click with an empty hand to swap the cutter: wide for pasta, thin for noodles.</li>
 *   <li>A Windmill on Mill Shafts above or a Water Wheel beside turns the crank by itself, and hoppers fill it and empty it.</li>
 * </ul>
 */
public class PastaMakerBlock extends BaseEntityBlock {
    public static final MapCodec<PastaMakerBlock> CODEC = simpleCodec(PastaMakerBlock::new);
    /** Which way the rollers feed out, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The cutter fitted to the rollers. */
    public static final EnumProperty<PastaCutter> CUTTER = EnumProperty.create("cutter", PastaCutter.class);
    /** Whether cut pasta is waiting in the tray, to show it hanging from the rollers. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 2, 15, 2, 14), box(3, 2, 4, 13, 12, 12));

    public PastaMakerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CUTTER, PastaCutter.PASTA).setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CUTTER, FILLED);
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
        return new PastaMakerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PastaMaking.PASTA_MAKER_BLOCK_ENTITY.get(), PastaMakerBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PastaMakerBlockEntity maker)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        boolean flour = maker.isFlour(stack);
        if (flour || maker.isEgg(stack)) {
            if (!level.isClientSide()) {
                int taken = maker.add(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, flour ? SoundEvents.SAND_PLACE : SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.6F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable(flour
                            ? "block.reikosfarming.pasta_maker.full_of_flour" : "block.reikosfarming.pasta_maker.full_of_eggs"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With pasta waiting, any click takes it. Otherwise the item does what it normally does.
        return maker.getOutput().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PastaMakerBlockEntity maker)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            PastaCutter cutter = maker.swapCutter();
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 1.5F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.pasta_maker.cutter." + cutter.getSerializedName()), true);
            return InteractionResult.CONSUME;
        }
        if (!maker.getOutput().isEmpty()) {
            player.getInventory().placeItemBackInInventory(maker.takeOutput());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        MillPower.Power drive = maker.getDrive();
        if (maker.getPower() > 0.0F && maker.ready() == PastaMakerBlockEntity.Roll.TURNED) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.pasta_maker." + drive.messageKey(),
                    Math.round(maker.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        Component message = message(maker, maker.turnByHand());
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the crank, or null when the batch is done (the pasta shows on the rollers). */
    @Nullable
    static Component message(PastaMakerBlockEntity maker, PastaMakerBlockEntity.Roll roll) {
        String cutter = Component.translatable("block.reikosfarming.pasta_maker.cutter_name." + maker.getCutter().getSerializedName()).getString();
        return switch (roll) {
            case NO_FLOUR -> Component.translatable("block.reikosfarming.pasta_maker.no_flour");
            case NO_EGG -> Component.translatable("block.reikosfarming.pasta_maker.no_egg");
            case NO_RECIPE -> Component.translatable("block.reikosfarming.pasta_maker.no_recipe", cutter);
            case NOT_ENOUGH -> maker.recipe().map(recipe -> Component.translatable("block.reikosfarming.pasta_maker.not_enough",
                    recipe.value().flourCount(), recipe.value().eggCount())).orElse(Component.translatable("block.reikosfarming.pasta_maker.no_flour"));
            case FULL -> Component.translatable("block.reikosfarming.pasta_maker.output_full");
            case TURNED -> Component.translatable("block.reikosfarming.pasta_maker.turned", maker.handTurnsDone(), PastaMakerBlockEntity.handTurns(), cutter);
            case MADE -> null;
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PastaMakerBlockEntity maker) {
            for (ItemStack stack : maker.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much pasta is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof PastaMakerBlockEntity maker) || maker.getOutput().isEmpty()) {
            return 0;
        }
        ItemStack pasta = maker.getOutput();
        return 1 + pasta.getCount() * 14 / pasta.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.pasta_maker.hint").withStyle(ChatFormatting.GRAY));
    }
}
