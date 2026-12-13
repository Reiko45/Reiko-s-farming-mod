package io.github.reiko45.reikosfarming.distillery;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
 * A copper pot still that sits over a fire and boils wine and mash down into young spirits for a Spirit Cask.
 *
 * <ul>
 *   <li>Set it right on top of a lit campfire (or fire, magma or lava).</li>
 *   <li>Put in up to {@value CopperStillBlockEntity#MAX_WASH} of one wash: right-click with it, or let hoppers drop it in.
 *       Three Red or White Wine run off a bottle of Brandy, four Fruit Mash a bottle of Schnapps, four Grain Mash a bottle
 *       of Moonshine, four Molasses Wash a White Rum, four Agave Wash a Tequila Blanco.</li>
 *   <li>Put a botanical in the basket in its neck (right-click with it, or let hoppers drop it in) and the same wash runs
 *       into something else: Charcoal filters Potato or Grain Mash into Vodka, Gin Botanicals flavour two Vodka into two
 *       Gin, and cinnamon or vanilla spice Molasses Wash into Spiced Rum. Each run uses up one.</li>
 *   <li>Each bottle takes {@code stillTime} ticks. Draw it off with a glass bottle, or stand a Spirit Cask beside the still
 *       (best in front of its spout) and the spirit runs into it by itself.</li>
 *   <li>Sneak and right-click with an empty hand to take the wash back out, then the botanicals.</li>
 * </ul>
 */
public class CopperStillBlock extends BaseEntityBlock {
    public static final MapCodec<CopperStillBlock> CODEC = simpleCodec(CopperStillBlock::new);
    /** Which way the spout faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether it's running, for the steam and the drips at the spout. */
    public static final BooleanProperty DISTILLING = BooleanProperty.create("distilling");

    private static final VoxelShape SHAPE = Shapes.or(box(2, 0, 2, 14, 10.5, 14), box(5, 10.5, 5, 11, 16, 11));

    public CopperStillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DISTILLING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DISTILLING);
    }

    /** Spout toward the placer. */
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
        return new CopperStillBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Distilling.COPPER_STILL_BLOCK_ENTITY.get(), CopperStillBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CopperStillBlockEntity still)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!level.isClientSide()) {
                ItemStack drawn = still.drawOff();
                if (!drawn.isEmpty()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, drawn));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.1F);
                } else {
                    player.displayClientMessage(status(level, pos, still), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (still.distils(stack)) {
            if (!level.isClientSide()) {
                int taken = still.addWash(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.3F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.copper_still.wash_full",
                            CopperStillBlockEntity.MAX_WASH, still.getWash().getHoverName()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (still.isBotanical(stack)) {
            if (!level.isClientSide()) {
                int taken = still.addBotanical(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 0.8F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.copper_still.basket_full",
                            CopperStillBlockEntity.MAX_BOTANICALS, still.getBotanicals().getHoverName()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CopperStillBlockEntity still)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && (!still.getWash().isEmpty() || !still.getBotanicals().isEmpty())) {
            player.getInventory().placeItemBackInInventory(still.getWash().isEmpty() ? still.takeBotanicals() : still.takeWash());
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(level, pos, still), true);
        return InteractionResult.CONSUME;
    }

    /** What a player is told: how the wash is coming along, and what spirit is waiting. */
    public static Component status(Level level, BlockPos pos, CopperStillBlockEntity still) {
        String key = "block.reikosfarming.copper_still.";
        Component wash = still.getWash().getHoverName();
        Component status = switch (still.missing()) {
            case EMPTY -> Component.translatable(key + "empty");
            case NEEDS_MORE -> Component.translatable(key + "needs_more", still.getWash().getCount(), wash,
                    still.currentRecipe().map(DistillingRecipe::count).orElse(1));
            case NEEDS_BOTANICAL -> Component.translatable(key + "needs_botanical", wash, still.neededBotanical()
                    .map(botanical -> botanical.getItems().length > 0 ? botanical.getItems()[0].getHoverName() : Component.empty())
                    .orElse(Component.empty()));
            case SPIRIT_WAITING -> Component.translatable(key + "spirit_waiting");
            default -> CopperStillBlockEntity.isHeated(level, pos)
                    ? Component.translatable(key + "distilling", wash, Math.round(still.progressFraction() * 100))
                    : Component.translatable(key + "cold");
        };
        if (!still.getBotanicals().isEmpty()) {
            status = status.copy().append(" ").append(Component.translatable(key + "basket", still.getBotanicals().getCount(),
                    still.getBotanicals().getHoverName()));
        }
        if (still.getSpiritBottles() > 0) {
            status = status.copy().append(" ").append(Component.translatable(key + "spirit", still.getSpiritBottles(),
                    new ItemStack(still.getSpirit()).getHoverName()));
        }
        return status;
    }

    /** Steam rises from the head while it runs, and spirit drips from the end of the spout. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(DISTILLING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.45 + random.nextDouble() * 0.1, pos.getY() + 1.0,
                    pos.getZ() + 0.45 + random.nextDouble() * 0.1, 0.0, 0.03, 0.0);
        }
        if (random.nextInt(4) == 0) {
            Direction facing = state.getValue(FACING);
            double reach = 6.75 / 16;
            level.addParticle(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5 + facing.getStepX() * reach, pos.getY() + 4.9 / 16,
                    pos.getZ() + 0.5 + facing.getStepZ() * reach, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(30) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                    SoundSource.BLOCKS, 0.3F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CopperStillBlockEntity still) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), still.getWash().copy());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), still.getBotanicals().copy());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much spirit is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CopperStillBlockEntity still) || still.getSpiritBottles() <= 0) {
            return 0;
        }
        return Math.max(1, still.getSpiritBottles() * 15 / CopperStillBlockEntity.SPIRIT_CAPACITY);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.copper_still.hint").withStyle(ChatFormatting.GRAY));
    }
}
