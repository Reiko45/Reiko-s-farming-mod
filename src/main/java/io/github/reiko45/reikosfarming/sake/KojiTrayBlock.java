package io.github.reiko45.reikosfarming.sake;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A shallow cedar tray where koji mold grows through steamed rice, as in a koji room.
 *
 * <ul>
 *   <li>Spread up to {@value KojiTrayBlockEntity#CAPACITY} Steamed Rice on it and add a Koji Starter (or a Koji Rice kept from
 *       the last tray). A cloth goes over the rice while the mold grows.</li>
 *   <li>In the dark, like mushrooms ({@code mushroomMaxLight}), the mold grows through the rice in {@code kojiTrayTime} ticks
 *       and every Steamed Rice turns into a Koji Rice.</li>
 *   <li>Right-click with an empty hand to take the Koji Rice; sneak to take everything back off the tray. Hoppers put rice and
 *       starters in and take the Koji Rice out. Trays stack, like in a koji room.</li>
 * </ul>
 */
public class KojiTrayBlock extends BaseEntityBlock {
    public static final MapCodec<KojiTrayBlock> CODEC = simpleCodec(KojiTrayBlock::new);
    /** Which way the cloth's folded edge faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);

    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 4, 15);

    /** What shows on the tray. */
    public enum Look implements StringRepresentable {
        EMPTY,
        /** Steamed rice, with no starter yet. */
        RICE,
        /** A cloth over the rice while the mold grows. */
        COVERED,
        /** Fluffy white koji, ready to take. */
        KOJI;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public KojiTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOOK, Look.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOOK);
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
        return new KojiTrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, SakeBrewing.KOJI_TRAY_BLOCK_ENTITY.get(), KojiTrayBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof KojiTrayBlockEntity tray)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        String key = "block.reikosfarming.koji_tray.";
        if (stack.is(SakeBrewing.STEAMED_RICE.get())) {
            if (!level.isClientSide()) {
                int taken = tray.addRice(stack, false);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
                } else {
                    player.displayClientMessage(tray.isReady() ? Component.translatable(key + "take_koji_first")
                            : Component.translatable(key + "full", KojiTrayBlockEntity.CAPACITY), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (KojiTrayBlockEntity.isStarter(stack) && !tray.isReady()) {
            if (!level.isClientSide()) {
                if (tray.addStarter(stack, false)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
                } else {
                    player.displayClientMessage(Component.translatable(key + "has_starter"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Koji Rice in hand takes the koji that's ready, like an empty hand; anything else (another tray to stack) is used as usual.
        return KojiTrayBlockEntity.isStarter(stack) ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KojiTrayBlockEntity tray)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = tray.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        ItemStack koji = tray.takeKoji();
        if (!koji.isEmpty()) {
            player.getInventory().placeItemBackInInventory(koji);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(tray), true);
        return InteractionResult.CONSUME;
    }

    /** What a player is told when there's nothing to take off the tray. */
    public static Component status(KojiTrayBlockEntity tray) {
        String key = "block.reikosfarming.koji_tray.";
        return switch (tray.missing()) {
            case EMPTY -> Component.translatable(key + "empty", KojiTrayBlockEntity.CAPACITY);
            case NEEDS_STARTER -> Component.translatable(key + "needs_starter", tray.getRice().getCount());
            case READY -> Component.translatable(key + "ready", tray.getRice().getCount());
            default -> tray.isDark()
                    ? Component.translatable(key + "growing", tray.getRice().getCount(), Math.round(tray.progressFraction() * 100))
                    : Component.translatable(key + "too_bright");
        };
    }

    /** A wisp of steam now and then off warm rice under the cloth. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LOOK) == Look.COVERED && random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.3,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof KojiTrayBlockEntity tray) {
            for (ItemStack stack : tray.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read whether the koji is ready

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LOOK) == Look.KOJI ? 15 : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.koji_tray.hint").withStyle(ChatFormatting.GRAY));
    }
}
