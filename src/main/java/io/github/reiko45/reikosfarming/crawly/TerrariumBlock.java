package io.github.reiko45.reikosfarming.crawly;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Terrarium: a glass tank with room for one creepy-crawly, done up to suit it. Put a tarantula, a scorpion or a stick insect in it, and
 * feed it by hand or down a hopper, and it earns its keep ({@link TerrariumBlockEntity}):
 *
 * <ul>
 *   <li>A tarantula spins String and sheds its Molts, and feels footsteps: a comparator tells you someone's coming, and how near.</li>
 *   <li>A scorpion's good for a bottle of venom after every meal, and under a lit Grow Light it's a lamp.</li>
 *   <li>A stick insect drops Frass, and eggs.</li>
 * </ul>
 */
public class TerrariumBlock extends BaseEntityBlock {
    public static final MapCodec<TerrariumBlock> CODEC = simpleCodec(TerrariumBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Guest> GUEST = EnumProperty.create("guest", Guest.class);
    /** Whether there's a scorpion glowing in it. */
    public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");
    public static final int GLOW_LIGHT = 9;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    /** Who it's done up for. */
    public enum Guest implements StringRepresentable {
        EMPTY, TARANTULA, SCORPION, STICK_INSECT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Guest of(ItemStack stack) {
            if (!(stack.getItem() instanceof CrawlyItem item)) {
                return EMPTY;
            }
            EntityType<?> type = item.type();
            return type == Crawlies.TARANTULA.get() ? TARANTULA : type == Crawlies.SCORPION.get() ? SCORPION : STICK_INSECT;
        }
    }

    public TerrariumBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GUEST, Guest.EMPTY).setValue(GLOWING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GUEST, GLOWING);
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

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TerrariumBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Crawlies.TERRARIUM_BLOCK_ENTITY.get(), TerrariumBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TerrariumBlockEntity tank)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof CrawlyItem && tank.guest().isEmpty()) {
            if (!level.isClientSide()) {
                tank.moveIn(stack.copyWithCount(1));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SPIDER_STEP, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.GLASS_BOTTLE) && state.getValue(GUEST) == Guest.SCORPION) {
            if (!level.isClientSide()) {
                if (tank.milk()) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Crawlies.SCORPION_VENOM.get())));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.3F);
                } else {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.scorpion.no_venom"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (tank.eats(stack)) {
            if (!level.isClientSide()) {
                ItemStack left = tank.handler().insertItem(TerrariumBlockEntity.FOOD, stack.copyWithCount(1), false);
                if (left.isEmpty()) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.SPIDER_STEP, SoundSource.BLOCKS, 0.4F, 1.9F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** What it has made, if there's any; and crouching, whoever lives in it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TerrariumBlockEntity tank) {
            boolean movesOut = player.isShiftKeyDown() && !tank.guest().isEmpty();
            List<ItemStack> out = movesOut ? tank.packUp() : tank.empty();
            if (movesOut) {
                tank.moveOut();
            }
            for (ItemStack stack : out) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
            if (out.isEmpty()) {
                player.displayClientMessage(tank.report(), true);
            } else {
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.3F, 1.2F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this) && !level.isClientSide() && level.getBlockEntity(pos) instanceof TerrariumBlockEntity tank) {
            tank.everything().forEach(stack -> Block.popResource(level, pos, stack));
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TerrariumBlockEntity tank ? tank.signal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
