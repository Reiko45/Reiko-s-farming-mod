package io.github.reiko45.reikosfarming.hedge;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A hedge whip: a young bare-root hedge plant, planted on grass, dirt or farmland in a row where the hedge should be. It grows
 * (in the light, faster with water, bees or a greenhouse) through three stages and then fills out into a grown
 * {@link HedgeBlock}, joining the hedge, fence or wall beside it.
 */
public class HedgeWhipBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<HedgeWhipBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            HedgeKind.CODEC.fieldOf("kind").forGetter(HedgeWhipBlock::kind),
            propertiesCodec()
    ).apply(instance, HedgeWhipBlock::new));
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final int MAX_AGE = 2;
    private static final VoxelShape[] SHAPES = {box(5, 0, 5, 11, 8, 11), box(4, 0, 4, 12, 11, 12), box(3, 0, 3, 13, 14, 13)};

    private final HedgeKind kind;

    public HedgeWhipBlock(HedgeKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    public HedgeKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos.above(), 0) >= 9
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.HEDGE_GROWTH_CHANCE.get())) {
            grow(level, pos, state);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    /** Grows a stage; from the last, it fills out into a grown hedge. */
    public void grow(ServerLevel level, BlockPos pos, BlockState state) {
        int age = state.getValue(AGE);
        BlockState grown = age < MAX_AGE ? state.setValue(AGE, age + 1) : kind.hedge().grownAt(level, pos);
        level.setBlock(pos, grown, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(kind.thorny() ? "block.reikosfarming.hedge_whip.hint_thorny" : "block.reikosfarming.hedge_whip.hint").withStyle(ChatFormatting.GRAY));
    }
}
