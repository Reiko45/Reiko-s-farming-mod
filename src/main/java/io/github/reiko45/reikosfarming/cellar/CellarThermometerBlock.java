package io.github.reiko45.reikosfarming.cellar;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mice.Mice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thermometer on a little board, hung on the wall of a root cellar.
 *
 * <ul>
 *   <li>Every few seconds it checks the room it hangs in (see {@link CellarScan}): sealed, with walls, floor and ceiling
 *       mostly earth or stone, and nothing burning in it. Then the room is a root cellar and the column sits low and
 *       blue; too warm, it's orange; not sealed, high and red.</li>
 *   <li>In a root cellar, Cheese Wheels age and Fermentation Crocks ferment {@code rootCellarAgingSpeed} times as fast,
 *       and root crops on Cellar Shelves slowly cure to silver quality.</li>
 *   <li>Right-click it with an empty hand for a report: where air gets in (puffs of cloud), what warms it (smoke), how
 *       much of it is earth and stone, and what's stored in it. Comparators read it: 15 cool, 7 warm, 0 open.</li>
 * </ul>
 */
public class CellarThermometerBlock extends BaseEntityBlock {
    public static final MapCodec<CellarThermometerBlock> CODEC = simpleCodec(CellarThermometerBlock::new);
    /** Which way the thermometer faces: its board hangs on the wall behind it. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<CellarStatus> STATUS = EnumProperty.create("status", CellarStatus.class);
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, box(5, 2, 14, 11, 14, 16),
            Direction.SOUTH, box(5, 2, 0, 11, 14, 2),
            Direction.WEST, box(14, 2, 5, 16, 14, 11),
            Direction.EAST, box(0, 2, 5, 2, 14, 11));
    private static final String KEY = "block.reikosfarming.cellar_thermometer.";

    public CellarThermometerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STATUS, CellarStatus.OPEN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATUS);
    }

    /** Hung on the side of the block clicked; set on a floor or ceiling, it faces the player. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CellarThermometerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, RootCellars.THERMOMETER_BLOCK_ENTITY.get(), CellarThermometerBlockEntity::serverTick);
    }

    // --- The report

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Checks the room right away and tells the player what it found. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CellarThermometerBlockEntity thermometer)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            CellarScan scan = thermometer.rescan();
            report(scan).forEach(player::sendSystemMessage);
            Component mice = Mice.statusNote(level, pos);
            if (mice != null) {
                player.sendSystemMessage(mice);
            }
            BlockPos at = scan.at();
            if (at != null && scan.problem() == CellarScan.Problem.LEAK) {
                serverLevel.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 16, 0.25, 0.25, 0.25, 0.02);
            } else if (at != null && scan.problem() == CellarScan.Problem.HEAT) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.01);
            }
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.5F,
                    scan.working() ? 0.8F : scan.status() == CellarStatus.WARM ? 1.2F : 1.6F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The lines of the report for {@code scan}. */
    public static List<Component> report(CellarScan scan) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.reikosfarming.cellar_thermometer").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD));
        BlockPos at = scan.at();
        lines.add(switch (scan.problem()) {
            case NONE -> scan.working()
                    ? Component.translatable(KEY + "working").withStyle(ChatFormatting.AQUA)
                    : Component.translatable(KEY + "unchecked").withStyle(ChatFormatting.RED);
            case LEAK -> at == null ? Component.translatable(KEY + "unchecked").withStyle(ChatFormatting.RED)
                    : Component.translatable(KEY + "leak", at.getX(), at.getY(), at.getZ()).withStyle(ChatFormatting.RED);
            case TOO_BIG -> Component.translatable(KEY + "too_big", Config.ROOT_CELLAR_MAX_SIZE.get()).withStyle(ChatFormatting.RED);
            case TOO_HOT -> Component.translatable(KEY + "too_hot").withStyle(ChatFormatting.GOLD);
            case HEAT -> Component.translatable(KEY + "heat", at.getX(), at.getY(), at.getZ()).withStyle(ChatFormatting.GOLD);
            case TOO_LITTLE_EARTH -> Component.translatable(KEY + "too_little_earth", percent(scan.earthShare()),
                    percent(Config.ROOT_CELLAR_MIN_EARTH.get())).withStyle(ChatFormatting.GOLD);
        });
        if (scan.status() != CellarStatus.OPEN) {
            lines.add(Component.translatable(KEY + "space", scan.volume(), percent(scan.earthShare())));
            lines.add(Component.translatable(KEY + "stored", scan.cheese(), scan.crocks(), scan.casks(), scan.shelves()));
        }
        lines.add(Component.translatable(scan.working() ? KEY + "bonus" : KEY + "bonus_off", speed()).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static long percent(double share) {
        return Math.round(share * 100);
    }

    /** The ageing speed as people write it: "2" rather than "2.0". */
    private static String speed() {
        double speed = Config.ROOT_CELLAR_AGING_SPEED.get();
        return speed == Math.rint(speed) ? String.valueOf((long) speed) : String.valueOf(speed);
    }

    // --- Comparators read the thermometer

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(STATUS).signal();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
