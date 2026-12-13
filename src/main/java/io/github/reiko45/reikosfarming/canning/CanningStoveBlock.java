package io.github.reiko45.reikosfarming.canning;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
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
 * A cast-iron Canning Stove with an enamel water-bath canner on top and a stovepipe at the back. Pour a bucket of water into
 * the canner, then right-click to open it: fruit or juice and sugar, or vegetables, go in at the top, empty Glass Jars below
 * them and fuel in the firebox, and the sealed jars come out on the right. Sneak and right-click with an empty hand to take all
 * the jars out at once. Hoppers put fruit and sugar in from above and jars and fuel from the sides, and take the jars out from
 * below; irrigation pipes keep the canner topped up.
 */
public class CanningStoveBlock extends BaseEntityBlock {
    public static final MapCodec<CanningStoveBlock> CODEC = simpleCodec(CanningStoveBlock::new);
    /** Which way the firebox door faces, toward the player who placed it. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the fire is burning: it glows through the firebox door. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 11, 16), box(2, 11, 2, 12, 17, 12));

    public CanningStoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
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
        return new CanningStoveBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Canning.CANNING_STOVE_BLOCK_ENTITY.get(), CanningStoveBlockEntity::serverTick);
    }

    // --- Right-clicking

    /** A water bucket or a bottle of water fills the canner; anything else opens the stove. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CanningStoveBlockEntity stove)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean bucket = stack.is(Items.WATER_BUCKET);
        if (!bucket && !isWaterBottle(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            if (stove.addWater(bucket ? CanningStoveBlockEntity.CAPACITY : CanningStoveBlockEntity.BOTTLE)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE)));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.canning_stove.water_full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CanningStoveBlockEntity stove)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
            List<ItemStack> taken = stove.takeJars();
            if (taken.isEmpty()) {
                player.displayClientMessage(stove.describe(), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(stove, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CanningStoveBlockEntity stove) {
            for (ItemStack stack : stove.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Smoke from the stovepipe, the fire behind the door, and steam off the canner

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        Direction back = facing.getOpposite();
        Direction right = facing.getCounterClockWise();
        if (state.getValue(LIT)) {
            double pipeX = pos.getX() + 0.5 + back.getStepX() * 0.31 + right.getStepX() * 0.31;
            double pipeZ = pos.getZ() + 0.5 + back.getStepZ() * 0.31 + right.getStepZ() * 0.31;
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMOKE, pipeX, pos.getY() + 1.45, pipeZ, 0.0, 0.03, 0.0);
            }
            double doorX = pos.getX() + 0.5 + facing.getStepX() * 0.52;
            double doorZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.52;
            if (random.nextInt(4) == 0) {
                double across = (random.nextDouble() - 0.5) * 0.3;
                level.addParticle(ParticleTypes.SMALL_FLAME, doorX + right.getStepX() * across, pos.getY() + 0.3, doorZ + right.getStepZ() * across,
                        0.0, 0.0, 0.0);
            }
            if (random.nextInt(30) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS,
                        0.8F, 1.0F, false);
            }
        }
        if (level.getBlockEntity(pos) instanceof CanningStoveBlockEntity stove && stove.boilingOnClient()) {
            // The canner sits forward and to the left of the stovepipe, as you face the door.
            double potX = pos.getX() + 0.5 + facing.getStepX() * 0.06 - right.getStepX() * 0.06;
            double potZ = pos.getZ() + 0.5 + facing.getStepZ() * 0.06 - right.getStepZ() * 0.06;
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.CLOUD, potX + (random.nextDouble() - 0.5) * 0.3, pos.getY() + 1.1,
                        potZ + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.03, 0.0);
            }
            if (random.nextInt(20) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS,
                        0.6F, 0.8F + random.nextFloat() * 0.2F, false);
            }
        }
    }

    // --- Comparators read how full the jar slots are

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CanningStoveBlockEntity stove)) {
            return 0;
        }
        float fullness = 0.0F;
        boolean any = false;
        for (int slot = CanningStoveBlockEntity.FIRST_OUTPUT; slot < CanningStoveBlockEntity.LEFTOVERS; slot++) {
            ItemStack stack = stove.getItems().getStackInSlot(slot);
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / stack.getMaxStackSize();
                any = true;
            }
        }
        return any ? 1 + (int) (fullness / CanningStoveBlockEntity.OUTPUT_SLOTS * 14.0F) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.canning_stove.hint").withStyle(ChatFormatting.GRAY));
    }
}
