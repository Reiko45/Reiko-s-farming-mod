package io.github.reiko45.reikosfarming.greenhouse;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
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

/**
 * A cabinet with a screen that checks the greenhouse its screen faces.
 *
 * <ul>
 *   <li>Place it inside the greenhouse, or set it into a wall with the screen facing in.</li>
 *   <li>Every few seconds it checks that the greenhouse is sealed (no gaps in the walls or roof,
 *       doors shut) and how much of the roof is Greenhouse Glass. The screen shows red when it
 *       is open, amber when it is sealed but under half the roof is glass, and green when it
 *       works.</li>
 *   <li>While it works, climate control gives every crop inside an extra chance to grow
 *       ({@code greenhouseControllerGrowthChance}), on top of the glass's own bonus.</li>
 *   <li>Right-click it with an empty hand for a report: where air gets out (shown with puffs of
 *       cloud), the roof, the crops and their water, and the growth bonus. Comparators read the
 *       screen: 15 green, 7 amber, 0 red.</li>
 * </ul>
 */
public class GreenhouseControllerBlock extends BaseEntityBlock {
    public static final MapCodec<GreenhouseControllerBlock> CODEC = simpleCodec(GreenhouseControllerBlock::new);
    /** Where the screen faces: the greenhouse it checks is in front of it. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<GreenhouseStatus> STATUS = EnumProperty.create("status", GreenhouseStatus.class);

    public GreenhouseControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STATUS, GreenhouseStatus.OPEN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATUS);
    }

    /** The screen faces the player who placed it. */
    @Nullable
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GreenhouseControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, IndoorFarming.GREENHOUSE_CONTROLLER_BLOCK_ENTITY.get(), GreenhouseControllerBlockEntity::serverTick);
    }

    // --- The report

    /** Lets other blocks be placed against it; only an empty hand asks for the report. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** Checks the greenhouse right away and tells the player what it found. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GreenhouseControllerBlockEntity controller)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            GreenhouseScan scan = controller.rescan();
            report(scan).forEach(player::sendSystemMessage);
            BlockPos leak = scan.leak();
            if (leak != null) {
                // Puffs of cloud where the air gets out, so the gap is easy to find.
                serverLevel.sendParticles(ParticleTypes.CLOUD, leak.getX() + 0.5, leak.getY() + 0.5, leak.getZ() + 0.5,
                        16, 0.25, 0.25, 0.25, 0.02);
            }
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.5F,
                    scan.working() ? 1.5F : scan.status() == GreenhouseStatus.NO_GLASS ? 1.0F : 0.6F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static final String KEY = "block.reikosfarming.greenhouse_controller.";

    /** The lines of the report for {@code scan}. */
    public static List<Component> report(GreenhouseScan scan) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block.reikosfarming.greenhouse_controller").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        BlockPos leak = scan.leak();
        lines.add(switch (scan.problem()) {
            case NONE -> scan.working()
                    ? Component.translatable(KEY + "working").withStyle(ChatFormatting.GREEN)
                    : Component.translatable(KEY + "unchecked").withStyle(ChatFormatting.RED);
            case TOO_LITTLE_GLASS -> Component.translatable(KEY + "no_glass", percent(scan.glassShare()),
                    percent(GreenhouseScan.MIN_GLASS_SHARE)).withStyle(ChatFormatting.GOLD);
            case LEAK -> Component.translatable(KEY + "leak", leak.getX(), leak.getY(), leak.getZ()).withStyle(ChatFormatting.RED);
            case TOO_BIG -> Component.translatable(KEY + "too_big", Config.GREENHOUSE_MAX_SIZE.get()).withStyle(ChatFormatting.RED);
            case FACING_WALL -> Component.translatable(KEY + "facing_wall").withStyle(ChatFormatting.RED);
        });
        if (scan.status() != GreenhouseStatus.OPEN) {
            lines.add(Component.translatable(KEY + "space", scan.volume(), scan.roof(), percent(scan.glassShare())));
            if (scan.plants() == 0) {
                lines.add(Component.translatable(KEY + "no_plants"));
            } else {
                lines.add(Component.translatable(KEY + "plants", scan.plants(), scan.underGlass()));
                lines.add(Component.translatable(KEY + "water", scan.wetSoil(), scan.inTrays(), scan.drySoil()));
                if (scan.tooDark() > 0) {
                    lines.add(Component.translatable(KEY + "too_dark", scan.tooDark()).withStyle(ChatFormatting.GOLD));
                }
            }
        }
        lines.add(Component.translatable(scan.working() ? KEY + "bonus" : KEY + "bonus_off",
                percent(Config.GREENHOUSE_GROWTH_CHANCE.get()), percent(Config.GREENHOUSE_CONTROLLER_GROWTH_CHANCE.get()))
                .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private static long percent(double share) {
        return Math.round(share * 100);
    }

    // --- Comparators read the screen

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
        tooltip.add(Component.translatable("block.reikosfarming.greenhouse_controller.hint").withStyle(ChatFormatting.GRAY));
    }
}
