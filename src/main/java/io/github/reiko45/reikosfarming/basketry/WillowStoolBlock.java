package io.github.reiko45.reikosfarming.basketry;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A willow stool: a stump of willow cut low, which sends up a crown of long, straight withies year after year. It grows from a
 * Willow Cutting planted on dirt, grass, mud or farmland with water within {@value #WATER_REACH} blocks (willow loves wet
 * feet), in the light, faster with bone meal: from a few leafy shoots to whips to a full crown of withies taller than you.
 * Shears or an axe cut the withies, and leave the stool to grow them again.
 */
public class WillowStoolBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<WillowStoolBlock> CODEC = simpleCodec(WillowStoolBlock::new);
    /** 0 a bare stool (or a fresh cutting), 1 shoots, 2 whips, 3 withies ready to cut. */
    public static final IntegerProperty GROWTH = BlockStateProperties.AGE_3;
    public static final int GROWN = 3;
    /** How near water must be, sideways: on the stool's level or the ground's. */
    public static final int WATER_REACH = 4;
    /** Fewest and most withies a grown stool gives. */
    public static final int MIN_WITHIES = 5;
    public static final int MAX_WITHIES = 8;
    /** Chance a cut also gives a cutting to plant. */
    public static final float CUTTING_CHANCE = 0.25F;
    private static final VoxelShape[] SHAPES = {box(4, 0, 4, 12, 4, 12), box(3, 0, 3, 13, 8, 13), box(2, 0, 2, 14, 13, 14),
            box(1, 0, 1, 15, 16, 15)};

    public WillowStoolBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GROWTH, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GROWTH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(GROWTH)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[0];
    }

    /** Dirt, grass, mud and the like, and farmland. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.getBlock() instanceof FarmBlock || state.is(Blocks.MUD);
    }

    public static boolean isGrown(BlockState state) {
        return state.getBlock() instanceof WillowStoolBlock && state.getValue(GROWTH) >= GROWN;
    }

    // --- Growing

    /**
     * Whether a stool at {@code pos} has wet feet: water within {@value #WATER_REACH} blocks sideways, on its level or the
     * ground's, or mud under it.
     */
    public static boolean isWet(LevelReader level, BlockPos pos) {
        if (level.getBlockState(pos.below()).is(Blocks.MUD)) {
            return true;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-WATER_REACH, -1, -WATER_REACH), pos.offset(WATER_REACH, 0, WATER_REACH))) {
            if (level.getFluidState(near).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(GROWTH) < GROWN;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos.above(), 0) >= 9 && isWet(level, pos)
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.WILLOW_GROWTH_CHANCE.get())) {
            grow(level, pos, state);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    /** Grows the withies a stage, up to ready to cut. */
    public static void grow(Level level, BlockPos pos, BlockState state) {
        int growth = state.getValue(GROWTH);
        if (growth >= GROWN) {
            return;
        }
        BlockState grown = state.setValue(GROWTH, growth + 1);
        level.setBlock(pos, grown, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(GROWTH) < GROWN;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos, state);
    }

    // --- Cutting

    /** Whether {@code stack} cuts withies: shears or an axe. */
    public static boolean cutsWithies(ItemStack stack) {
        return stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) || stack.canPerformAction(ItemAbilities.AXE_DIG);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!cutsWithies(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!isGrown(state)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable(isWet(level, pos)
                        ? "block.reikosfarming.willow_stool.growing" : "block.reikosfarming.willow_stool.dry"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level instanceof ServerLevel serverLevel) {
            cut(serverLevel, pos, state, stack.canPerformAction(ItemAbilities.SHEARS_HARVEST))
                    .forEach(drop -> Block.popResource(level, pos.above(), drop));
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            level.gameEvent(player, GameEvent.SHEAR, pos);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Cuts a grown stool's withies, leaving the bare stool to grow them again. Returns what the cut gives: {@value #MIN_WITHIES}
     * to {@value #MAX_WITHIES} withies, and now and then a cutting. Nothing if they weren't grown.
     */
    public static List<ItemStack> cut(ServerLevel level, BlockPos pos, BlockState state, boolean shears) {
        List<ItemStack> drops = new ArrayList<>();
        if (!isGrown(state)) {
            return drops;
        }
        RandomSource random = level.getRandom();
        drops.add(new ItemStack(Basketry.WILLOW_WITHY.get(), MIN_WITHIES + random.nextInt(MAX_WITHIES - MIN_WITHIES + 1)));
        if (random.nextFloat() < CUTTING_CHANCE) {
            drops.add(new ItemStack(Basketry.WILLOW_CUTTING.get()));
        }
        level.setBlock(pos, state.setValue(GROWTH, 0), Block.UPDATE_ALL);
        level.playSound(null, pos, shears ? SoundEvents.SHEEP_SHEAR : SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.1F);
        level.levelEvent(2001, pos, Block.getId(Blocks.AZALEA_LEAVES.defaultBlockState()));
        return drops;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.willow_stool.hint").withStyle(ChatFormatting.GRAY));
    }
}
