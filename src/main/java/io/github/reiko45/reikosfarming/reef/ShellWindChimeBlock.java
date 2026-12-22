package io.github.reiko45.reikosfarming.reef;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Shell Wind Chime: shells on strings under a ring of driftwood, to hang under a roof. It chimes by itself now and then, and the more
 * the nearer the rain is ({@link #restlessness}): when it won't stop, get the hay in. It chimes if you touch it, too.
 */
public class ShellWindChimeBlock extends BaseEntityBlock {
    public static final MapCodec<ShellWindChimeBlock> CODEC = simpleCodec(ShellWindChimeBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);
    /** How soon before rain it begins to get restless, in ticks. */
    public static final int NOTICE = 6000;

    public ShellWindChimeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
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
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return side == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShellWindChimeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ReefLife.CHIME_BLOCK_ENTITY.get(), ShellWindChimeBlockEntity::tick);
    }

    /** How restless the wind is, from 0 on a fine day to 1 when it's about to rain, and in the rain. */
    public static float restlessness(ServerLevel level) {
        int rain = CragAnimals.rainIn(level);
        return rain < 0 || rain > NOTICE ? 0.0F : 1.0F - (float) rain / NOTICE;
    }

    /** It chimes: {@code strong} from 0, a breath, to 1. */
    public static void ring(Level level, BlockPos pos, float strong) {
        level.playSound(null, pos, ReefLife.CHIME.get(), SoundSource.BLOCKS, 0.4F + strong * 0.6F, 0.9F + level.getRandom().nextFloat() * 0.25F);
        level.blockEvent(pos, ReefLife.SHELL_WIND_CHIME.get(), 1, Math.round(strong * 10.0F));
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (level.getBlockEntity(pos) instanceof ShellWindChimeBlockEntity chime) {
            chime.swing(param / 10.0F);
        }
        return true;
    }

    /** A touch sets it going, and says what the wind's telling it. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            ring(level, pos, 0.8F);
            float restless = restlessness(server);
            player.displayClientMessage(Component.translatable("block.reikosfarming.shell_wind_chime."
                    + (level.isRaining() ? "rain" : restless > 0.5F ? "soon" : restless > 0.0F ? "coming" : "fine")), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && entity.getDeltaMovement().lengthSqr() > 0.002 && level.getGameTime() % 15 == 0) {
            ring(level, pos, 0.6F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.shell_wind_chime.hint").withStyle(ChatFormatting.GRAY));
    }
}
