package io.github.reiko45.reikosfarming.woodlot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A coppice stool: the stump a young tree was cut back to, a hand's height above the ground, which sends up a ring of
 * straight shoots instead of one trunk. They grow (in the light, faster in a greenhouse or with bone meal) from sprouts to
 * whips to a crown of poles taller than you, and an axe cuts the poles for Firewood, a log and a few sticks. The stool is
 * left to grow them again, for as long as you keep cutting.
 *
 * <p>Make one by right-clicking a sapling with an axe. Broken, it comes away whole, so it can be moved and replanted on
 * grass, dirt or farmland.
 */
public class CoppiceStoolBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<CoppiceStoolBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CoppiceWood.CODEC.fieldOf("wood").forGetter(CoppiceStoolBlock::wood),
            propertiesCodec()
    ).apply(instance, CoppiceStoolBlock::new));
    /** 0 a bare stool, 1 sprouts, 2 whips, 3 poles ready to cut. */
    public static final IntegerProperty GROWTH = BlockStateProperties.AGE_3;
    public static final int GROWN = 3;
    /** The stool itself, which you bump into and can stand on. */
    public static final VoxelShape STUMP = box(3, 0, 3, 13, 5, 13);
    private static final VoxelShape[] SHAPES = {STUMP, box(2, 0, 2, 14, 9, 14), box(1, 0, 1, 15, 14, 15), box(0, 0, 0, 16, 16, 16)};

    private final CoppiceWood wood;

    public CoppiceStoolBlock(CoppiceWood wood, Properties properties) {
        super(properties);
        this.wood = wood;
        registerDefaultState(stateDefinition.any().setValue(GROWTH, 0));
    }

    public CoppiceWood wood() {
        return wood;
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
        return STUMP;
    }

    public static boolean isGrown(BlockState state) {
        return state.getBlock() instanceof CoppiceStoolBlock && state.getValue(GROWTH) >= GROWN;
    }

    // --- Growing

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(GROWTH) < GROWN;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos.above(), 0) >= 9
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.COPPICE_GROWTH_CHANCE.get())) {
            grow(level, pos, state);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    /** Grows the shoots a stage, up to poles ready to cut. */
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

    /** Whether {@code stack} cuts poles: an axe. */
    public static boolean isAxe(ItemStack stack) {
        return stack.canPerformAction(ItemAbilities.AXE_DIG);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!isAxe(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!isGrown(state)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.coppice_stool.growing"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level instanceof ServerLevel serverLevel) {
            cut(serverLevel, pos, state, player, stack).forEach(drop -> Block.popResource(level, pos.above(), drop));
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Cuts a grown stool's poles with {@code tool}, leaving the bare stool to grow them again. Returns what the poles give
     * (from the loot table {@code reikosfarming:gameplay/coppice/<wood>}), or nothing if they weren't grown.
     */
    public static List<ItemStack> cut(ServerLevel level, BlockPos pos, BlockState state, @Nullable Entity cutter, ItemStack tool) {
        if (!isGrown(state) || !(state.getBlock() instanceof CoppiceStoolBlock stool)) {
            return List.of();
        }
        LootParams.Builder params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .withParameter(LootContextParams.BLOCK_STATE, state)
                .withParameter(LootContextParams.TOOL, tool)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, cutter);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(stool.wood().harvestLootTable());
        List<ItemStack> drops = table.getRandomItems(params.create(LootContextParamSets.BLOCK));
        BlockState cut = state.setValue(GROWTH, 0);
        level.setBlock(pos, cut, Block.UPDATE_ALL);
        level.gameEvent(cutter, GameEvent.BLOCK_CHANGE, pos);
        // The leafy poles come down with a rustle of leaves and the chop of the axe.
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(stool.wood().leaves().defaultBlockState()));
        level.playSound(null, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 0.9F);
        return drops;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.coppice_stool.hint").withStyle(ChatFormatting.GRAY));
    }
}
