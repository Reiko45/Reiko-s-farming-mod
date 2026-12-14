package io.github.reiko45.reikosfarming.teahouse;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
 * A porcelain Teapot, to steep tea in and pour it from.
 *
 * <ul>
 *   <li>Right-click with a helping of loose tea: Dried Tea Leaves, fresh Tea Leaves for green tea, Dried Chamomile, mint, Dried
 *       Herbs, or a herbal blend.</li>
 *   <li>Then right-click with a Tea Kettle of hot water to pour it on. The tea steeps for half a minute into four cups.</li>
 *   <li>Right-click with a Teacup to pour a cup into it, or with an empty hand for a cup to drink straight away. Black tea left
 *       sitting in the pot stews.</li>
 *   <li>Sneak and right-click with an empty hand to pick it up, tea and all.</li>
 * </ul>
 */
public class TeapotBlock extends BaseEntityBlock {
    public static final MapCodec<TeapotBlock> CODEC = simpleCodec(TeapotBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's hot tea in it, steaming. */
    public static final BooleanProperty STEAMING = BooleanProperty.create("steaming");

    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 8, 12);
    private static final String KEY = "block.reikosfarming.teapot.";

    public TeapotBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STEAMING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STEAMING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        TeapotContents contents = context.getItemInHand().getOrDefault(TeaHouse.TEAPOT_CONTENTS.get(), TeapotContents.EMPTY);
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(STEAMING, contents.water() || !contents.tea().isEmpty());
    }

    /** A teapot set down with tea in it is the host's who set it down: their guests come for it. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof TeapotBlockEntity pot) {
            pot.setHost(player.getUUID());
        }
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
        return new TeapotBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, TeaHouse.TEAPOT_BLOCK_ENTITY.get(), TeapotBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof TeapotBlockEntity pot)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        TeapotBlockEntity.Status status = pot.status();
        if (stack.is(TeaHouse.TEA_KETTLE_ITEM.get())) {
            if (!level.isClientSide()) {
                pourWater(level, pos, player, hand, stack, pot);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (Drinkware.isEmptyGlass(stack) && Drinkware.kindOf(stack) == DrinkwareKind.TEACUP) {
            if (status != TeapotBlockEntity.Status.READY) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(status(pot), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (!level.isClientSide()) {
                ItemStack cup = pot.pourIntoTeacup();
                if (!cup.isEmpty()) {
                    stack.consume(1, player);
                    giveOrDrop(player, hand, stack, cup);
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.2F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (pot.isLooseTea(stack)) {
            if (!level.isClientSide()) {
                if (pot.addLeaves(stack)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.4F);
                }
                player.displayClientMessage(status(pot), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Anything else: no tea for it, and the empty-hand pour mustn't run. It can still be placed against the pot.
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Pours a kettle of hot water onto the loose tea in the pot, using a teapot's worth of the kettle's water. */
    private static void pourWater(Level level, BlockPos pos, Player player, InteractionHand hand, ItemStack kettle,
            TeapotBlockEntity pot) {
        KettleWater water = TeaKettleItem.water(kettle);
        TeapotBlockEntity.Status status = pot.status();
        if (status != TeapotBlockEntity.Status.LEAVES) {
            player.displayClientMessage(status == TeapotBlockEntity.Status.EMPTY ? Component.translatable(KEY + "leaves_first")
                    : status(pot), true);
            return;
        }
        if (water.pours() <= 0) {
            player.displayClientMessage(Component.translatable(KEY + "kettle_empty"), true);
            return;
        }
        if (!water.isHot(level)) {
            player.displayClientMessage(Component.translatable(KEY + "kettle_cold"), true);
            return;
        }
        pot.addHotWater(player.getUUID());
        KettleWater left = water.poured();
        if (left.pours() > 0) {
            kettle.set(TeaHouse.KETTLE_WATER.get(), left);
        } else {
            kettle.remove(TeaHouse.KETTLE_WATER.get());
        }
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.5F);
        player.displayClientMessage(status(pot), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TeapotBlockEntity pot)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, pickUp(level, pos, pot));
            level.playSound(null, pos, SoundEvents.DECORATED_POT_HIT, SoundSource.BLOCKS, 0.6F, 1.2F);
            return InteractionResult.CONSUME;
        }
        if (pot.status() == TeapotBlockEntity.Status.READY) {
            player.getInventory().placeItemBackInInventory(pot.pour());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(pot), true);
        return InteractionResult.CONSUME;
    }

    /** Picks the teapot at {@code pos} up: takes the block away and gives back its item, with the tea in it. */
    public static ItemStack pickUp(Level level, BlockPos pos, TeapotBlockEntity pot) {
        ItemStack stack = new ItemStack(TeaHouse.TEAPOT_ITEM.get());
        TeapotContents contents = pot.contents();
        if (!contents.isEmpty()) {
            stack.set(TeaHouse.TEAPOT_CONTENTS.get(), contents);
        }
        level.removeBlock(pos, false);
        return stack;
    }

    private static void giveOrDrop(Player player, InteractionHand hand, ItemStack held, ItemStack given) {
        if (held.isEmpty()) {
            player.setItemInHand(hand, given);
        } else {
            player.getInventory().placeItemBackInInventory(given);
        }
    }

    /** What the pot tells a player: what it needs next, how far it has steeped, or how many cups are left. */
    public static Component status(TeapotBlockEntity pot) {
        return switch (pot.status()) {
            case EMPTY -> Component.translatable(KEY + "empty");
            case LEAVES -> Component.translatable(KEY + "leaves", pot.getLeaves().getHoverName());
            case STEEPING -> Component.translatable(KEY + "steeping", pot.getLeaves().getHoverName(), Math.round(pot.fraction() * 100));
            case READY -> Component.translatable(KEY + "ready", pot.cups(), pot.getTea().getHoverName());
        };
    }

    // --- Steam, and comparators

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STEAMING) && random.nextInt(3) == 0) {
            Direction front = state.getValue(FACING);
            double x = pos.getX() + 0.5 + front.getStepX() * 0.38;
            double z = pos.getZ() + 0.5 + front.getStepZ() * 0.38;
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.42, z, 0.0, 0.015, 0.0);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** How many cups are left, four of fifteen for each; nothing while it steeps. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TeapotBlockEntity pot ? Math.min(15, pot.cups() * 4) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
