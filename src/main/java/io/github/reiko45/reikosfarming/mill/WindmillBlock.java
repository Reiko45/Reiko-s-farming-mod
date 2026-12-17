package io.github.reiko45.reikosfarming.mill;

import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlockEntity;
import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.cane.CanePressBlockEntity;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlockEntity;
import io.github.reiko45.reikosfarming.denim.CottonGinBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.paper.PaperPressBlockEntity;
import io.github.reiko45.reikosfarming.pasta.PastaMakerBlockEntity;
import io.github.reiko45.reikosfarming.seedgrade.SeedCleanerBlockEntity;
import io.github.reiko45.reikosfarming.soy.TofuPressBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The head of a windmill: a wooden cap whose four cloth sails turn on the side it faces. Put it on
 * top of a column of Mill Shafts over a Grain Mill and the wind grinds the mill's grain.
 *
 * <ul>
 *   <li>The sails sweep a 5x5 square in front of the cap, which has to be clear, under open sky.</li>
 *   <li>They turn faster the higher the windmill stands: half speed at sea level, full speed 32
 *       blocks above it, and faster still in rain and storms.</li>
 *   <li>Right-click it with an empty hand to see how the wind is.</li>
 * </ul>
 */
public class WindmillBlock extends BaseEntityBlock {
    public static final MapCodec<WindmillBlock> CODEC = simpleCodec(WindmillBlock::new);
    /** Which way the sails face. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public WindmillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The sails face the player who places it. */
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
        return new WindmillBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide()
                ? createTickerHelper(type, Milling.WINDMILL_BLOCK_ENTITY.get(), WindmillBlockEntity::clientTick)
                : createTickerHelper(type, Milling.WINDMILL_BLOCK_ENTITY.get(), WindmillBlockEntity::serverTick);
    }

    /** Tells the player how the wind is, and whether a Grain Mill (or an Oil Press, a Cane Press or a Turning Bin) is turning below. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WindmillBlockEntity windmill)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        WindmillBlockEntity.Wind wind = windmill.measureWind();
        Component message = switch (wind.status()) {
            case TURNING -> Component.translatable(GrainMillBlockEntity.millBelow(level, pos) != null
                    ? "block.reikosfarming.windmill.turning_mill"
                    : OilPressBlockEntity.pressBelow(level, pos) != null ? "block.reikosfarming.windmill.turning_press"
                    : CanePressBlockEntity.pressBelow(level, pos) != null ? "block.reikosfarming.windmill.turning_cane_press"
                    : MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof PastaMakerBlockEntity
                            ? "block.reikosfarming.windmill.turning_pasta_maker"
                    : TofuPressBlockEntity.pressBelow(level, pos) != null ? "block.reikosfarming.windmill.turning_tofu_press"
                    : ChocolateGrinderBlockEntity.grinderBelow(level, pos) != null
                            ? "block.reikosfarming.windmill.turning_chocolate_grinder"
                    : MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof PaperPressBlockEntity
                            ? "block.reikosfarming.windmill.turning_paper_press"
                    : MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof GrowLightBlockEntity
                            ? "block.reikosfarming.windmill.turning_grow_light"
                    : MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof CottonGinBlockEntity
                            ? "block.reikosfarming.windmill.turning_cotton_gin"
                    : MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof SeedCleanerBlockEntity
                            ? "block.reikosfarming.windmill.turning_seed_cleaner"
                    : MillPower.isMachine(MillPower.atEndOfShafts(level, pos, Direction.DOWN))
                            && MillPower.atEndOfShafts(level, pos, Direction.DOWN)
                                    instanceof io.github.reiko45.reikosfarming.conveying.GrainAugerBlockEntity
                            ? "block.reikosfarming.windmill.turning_grain_auger"
                    : TurningBinBlockEntity.binBelow(level, pos) != null
                            ? "block.reikosfarming.windmill.turning_bin" : "block.reikosfarming.windmill.turning", percent(wind.speed()));
            case BLOCKED -> Component.translatable("block.reikosfarming.windmill.blocked");
            case SHELTERED -> Component.translatable("block.reikosfarming.windmill.sheltered");
            case NO_WIND -> Component.translatable("block.reikosfarming.windmill.no_wind");
        };
        player.displayClientMessage(message, true);
        return InteractionResult.CONSUME;
    }

    static int percent(float speed) {
        return Math.round(speed * 100.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.windmill.hint").withStyle(ChatFormatting.GRAY));
    }
}
