package io.github.reiko45.reikosfarming.maple;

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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wide, shallow iron pan that sits over a fire and boils sap down into syrup.
 *
 * <ul>
 *   <li>Set it right on top of a lit campfire (or fire, magma or lava).</li>
 *   <li>Right-click with a Bucket of Sap to pour it in (it holds {@code sapBoilerCapacity} buckets);
 *       you get the bucket back. Hoppers pour sap in too.</li>
 *   <li>Each bucket boils down into a Maple Syrup in {@code sapBoilTime} ticks: HarvestCraft 2's own
 *       Maple Syrup when Trees is installed.</li>
 *   <li>Right-click with Maple Syrup (when nothing waits in the pan) to boil it on into two Maple Sugar
 *       each, once the sap is done.</li>
 *   <li>Right-click with an empty hand to take what it made; sneak to take everything out.</li>
 * </ul>
 */
public class SapBoilerBlock extends BaseEntityBlock {
    public static final MapCodec<SapBoilerBlock> CODEC = simpleCodec(SapBoilerBlock::new);
    /** Which way the draw-off tap faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    public static final int MAX_LEVEL = 4;
    /** How deep the sap is, from 1 (a little) to {@value #MAX_LEVEL} (a full pan); 0 when there's no sap. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** Whether it's boiling, for the steam. */
    public static final BooleanProperty BOILING = BooleanProperty.create("boiling");

    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 6, 15);

    /** What shows in the pan. */
    public enum Look implements StringRepresentable {
        EMPTY,
        SAP,
        SYRUP,
        SUGAR;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public SapBoilerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOOK, Look.EMPTY).setValue(LEVEL, 0)
                .setValue(BOILING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOOK, LEVEL, BOILING);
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
        return new SapBoilerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, MapleTapping.SAP_BOILER_BLOCK_ENTITY.get(), SapBoilerBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SapBoilerBlockEntity boiler)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(MapleTapping.SAP_BUCKET.get())) {
            if (!level.isClientSide()) {
                if (boiler.addSap()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.sap_boiler.pan_full",
                            SapBoilerBlockEntity.capacity()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With syrup or sugar waiting, any click takes it. Otherwise syrup goes in to turn to sugar.
        if (!boiler.getOutput().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (SapBoilerBlockEntity.isSyrup(stack)) {
            if (!level.isClientSide()) {
                int taken = boiler.addSyrup(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.sap_boiler.syrup_in"), true);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.sap_boiler.syrup_full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SapBoilerBlockEntity boiler)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = boiler.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!boiler.getOutput().isEmpty() || !boiler.getBuckets().isEmpty()) {
            player.getInventory().placeItemBackInInventory(boiler.takeOutput());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(level, pos, boiler), true);
        return InteractionResult.CONSUME;
    }

    /** What a player is told when there's nothing to take out. */
    private static Component status(Level level, BlockPos pos, SapBoilerBlockEntity boiler) {
        boolean sap = boiler.getSap() > 0;
        if (!sap && boiler.getSyrupIn().isEmpty()) {
            return Component.translatable("block.reikosfarming.sap_boiler.empty");
        }
        if (!SapBoilerBlockEntity.isHeated(level, pos)) {
            return Component.translatable("block.reikosfarming.sap_boiler.cold");
        }
        int percent = Math.round(boiler.progressFraction() * 100);
        return sap
                ? Component.translatable("block.reikosfarming.sap_boiler.boiling_sap", boiler.getSap(), percent)
                : Component.translatable("block.reikosfarming.sap_boiler.boiling_syrup", boiler.getSyrupIn().getCount(), percent);
    }

    /** Steam rises from the pan while it boils, and it bubbles now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BOILING)) {
            return;
        }
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.4,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.04, 0.0);
        }
        if (random.nextInt(30) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                    SoundSource.BLOCKS, 0.4F, 0.8F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SapBoilerBlockEntity boiler) {
            for (ItemStack stack : boiler.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much it made

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SapBoilerBlockEntity boiler) || boiler.getOutput().isEmpty()) {
            return 0;
        }
        ItemStack output = boiler.getOutput();
        return 1 + output.getCount() * 14 / output.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.sap_boiler.hint").withStyle(ChatFormatting.GRAY));
    }
}
