package io.github.reiko45.reikosfarming.crawly;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Leafcutter Nest: a heap of crumbs of earth with a hole in the middle, and a city under it ({@link AntColonyBlockEntity}). Its ants
 * march out by day and bring in leaves, and grow a fungus on them that's good to eat.
 *
 * <p>Take the fungus out crouching, gently, and they don't mind. Do it in a hurry, or hit the heap, and out come the soldiers. Break it
 * up, and there's the queen at the bottom of it, to start a colony somewhere else.
 */
public class LeafcutterNestBlock extends BaseEntityBlock {
    public static final MapCodec<LeafcutterNestBlock> CODEC = simpleCodec(LeafcutterNestBlock::new);
    /** How much fungus there is to be had, from none to as much as it holds. */
    public static final IntegerProperty FUNGUS = IntegerProperty.create("fungus", 0, 3);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(2, 3, 2, 14, 6, 14), Block.box(4, 6, 4, 12, 9, 12));

    public LeafcutterNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FUNGUS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FUNGUS);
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
        return new AntColonyBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Crawlies.COLONY_BLOCK_ENTITY.get(), AntColonyBlockEntity::serverTick);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(Crawlies.LEAFCUTTERS_DIG);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, beside, level, pos, besidePos);
    }

    /** Leaves for the ants and stick insects' eggs to mind, for both kinds of colony. */
    static ItemInteractionResult give(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof AntColonyBlockEntity colony)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof StickInsectEggItem) {
            if (!level.isClientSide() && colony.takeEgg(StickInsectEggItem.kindIn(stack))) {
                stack.consume(1, player);
                level.playSound(null, pos, Crawlies.ANT_SNIP.get(), SoundSource.BLOCKS, 0.5F, 1.2F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Crawlies.LEAFCUTTER_LEAVES)) {
            if (!level.isClientSide()) {
                if (colony.addLeaves(Crawlies.PIECES_PER_LEAF)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 0.7F, 1.3F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.ant_colony." + (colony.isLivedIn() ? "full" : "empty")), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** The fungus, or the Humus, by hand; or how they're getting on, if there's neither. Returns whether anything was taken. */
    static boolean take(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof AntColonyBlockEntity colony)) {
            return false;
        }
        ItemStack out = colony.harvest();
        if (out.isEmpty()) {
            player.displayClientMessage(colony.isLivedIn() ? Component.translatable("block.reikosfarming.ant_colony.state", colony.workers(), colony.leaves(),
                    AntColonyBlockEntity.MOST_LEAVES) : Component.translatable("block.reikosfarming.ant_colony.empty"), true);
            return false;
        }
        if (!player.getInventory().add(out)) {
            player.drop(out, false);
        }
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.7F, 1.1F);
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return give(stack, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && take(level, pos, player) && !player.isShiftKeyDown()) {
            rouse(level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        rouse(level, pos, player);
    }

    private static void rouse(Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof AntColonyBlockEntity colony) {
            colony.rouse(player);
        }
    }

    /** Whatever fungus there is comes up with it. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        spill(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, moved);
    }

    static void spill(BlockState state, Level level, BlockPos pos, BlockState newState) {
        if (!newState.is(state.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof AntColonyBlockEntity colony) {
            Block.popResource(level, pos, new ItemStack(Crawlies.ANT_FUNGUS.get(), colony.fungus()));
            Block.popResource(level, pos, new ItemStack(io.github.reiko45.reikosfarming.greywater.Greywater.HUMUS.get(), colony.refuse()));
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** As full of fungus as it is. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return signal(level, pos);
    }

    static int signal(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AntColonyBlockEntity colony ? colony.fungus() * 15 / AntColonyBlockEntity.MOST_FUNGUS : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
