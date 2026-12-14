package io.github.reiko45.reikosfarming.teahouse;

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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A copper Tea Kettle, to boil water for tea.
 *
 * <ul>
 *   <li>Right-click with a bucket of water to fill it (four teapots' worth), or with a water bottle for one.</li>
 *   <li>Set over something hot and lit (a campfire, fire, magma, a Charcoal Brazier, a furnace, a stove or an oven) it comes to
 *       the boil, whistles, and steams.</li>
 *   <li>Sneak and right-click it with an empty hand to lift it off, water and all; boiled water stays hot a while. Right-click a
 *       Teapot with tea in it to pour the water in. Right-click it empty-handed to see how it's doing.</li>
 * </ul>
 */
public class TeaKettleBlock extends BaseEntityBlock {
    public static final MapCodec<TeaKettleBlock> CODEC = simpleCodec(TeaKettleBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether it's at the boil, steaming. */
    public static final BooleanProperty BOILING = BooleanProperty.create("boiling");

    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 9, 12);
    private static final String KEY = "block.reikosfarming.tea_kettle.";

    public TeaKettleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BOILING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BOILING);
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
        return new TeaKettleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, TeaHouse.TEA_KETTLE_BLOCK_ENTITY.get(), TeaKettleBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TeaKettleBlockEntity kettle)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean bucket = stack.is(Items.WATER_BUCKET);
        boolean bottle = stack.is(Items.POTION) && stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                PotionContents.EMPTY).is(Potions.WATER);
        if (!bucket && !bottle) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (kettle.pours() >= TeaKettleBlockEntity.MAX_POURS) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            kettle.fill(bucket ? TeaKettleBlockEntity.MAX_POURS : 1);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE)));
            level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TeaKettleBlockEntity kettle)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, lift(level, pos, kettle));
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(kettle), true);
        return InteractionResult.CONSUME;
    }

    /** Lifts the kettle at {@code pos} off: takes the block away and gives back its item, with the water in it. */
    public static ItemStack lift(Level level, BlockPos pos, TeaKettleBlockEntity kettle) {
        ItemStack stack = new ItemStack(TeaHouse.TEA_KETTLE_ITEM.get());
        if (kettle.pours() > 0) {
            stack.set(TeaHouse.KETTLE_WATER.get(), kettle.water());
        }
        level.removeBlock(pos, false);
        return stack;
    }

    /** What the kettle tells a player: it needs water, it needs a fire, how hot it's getting, or that it's boiling. */
    public static Component status(TeaKettleBlockEntity kettle) {
        if (kettle.pours() <= 0) {
            return Component.translatable(KEY + "empty");
        }
        if (kettle.isBoiling()) {
            return Component.translatable(KEY + "boiling", kettle.pours());
        }
        if (kettle.getLevel() != null && TeaKettleBlockEntity.isHeated(kettle.getLevel(), kettle.getBlockPos())) {
            return Component.translatable(KEY + "heating", Math.round(kettle.fraction() * 100));
        }
        return Component.translatable(KEY + (kettle.isHot() ? "hot" : "cold"), kettle.pours());
    }

    // --- Steam

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BOILING)) {
            return;
        }
        // Steam out of the spout, on the kettle's front.
        Direction front = state.getValue(FACING);
        double x = pos.getX() + 0.5 + front.getStepX() * 0.36;
        double z = pos.getZ() + 0.5 + front.getStepZ() * 0.36;
        level.addParticle(ParticleTypes.CLOUD, x, pos.getY() + 0.5, z, front.getStepX() * 0.02, 0.04, front.getStepZ() * 0.02);
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
