package io.github.reiko45.reikosfarming.greenhouse;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A metal tray of water and clay pebbles that grows crops without soil.
 *
 * <ul>
 *   <li>Plant seeds on it like on farmland. Crops on a tray with water in it grow as on wet
 *       farmland, plus an extra chance ({@code hydroponicGrowthChance}) each time they would try
 *       to grow and don't. On a dry tray they stop growing.</li>
 *   <li>It holds {@value HydroponicTrayBlockEntity#CAPACITY} mB of water and uses a little each
 *       time its crop tries to grow ({@code hydroponicWaterUse}).</li>
 *   <li>Fill it with a water bucket, or set it next to an Irrigation Pipe, a Rain Collector or
 *       another mod's tank: it tops itself up from them. Trays side by side share their water.</li>
 *   <li>Right-click it with an empty hand to see how much water it holds. Comparators read it too.</li>
 * </ul>
 */
public class HydroponicTrayBlock extends BaseEntityBlock {
    public static final MapCodec<HydroponicTrayBlock> CODEC = simpleCodec(HydroponicTrayBlock::new);
    public static final int MAX_LEVEL = 3;
    /** How full it looks, in thirds, for the model: 0 is dry. */
    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, MAX_LEVEL);
    /** Top of the clay pebbles at the bottom of the basin, in pixels. */
    public static final int FLOOR = 3;

    /** A basin: a 1-pixel rim around a hollow inside. */
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), box(1, FLOOR, 1, 15, 16, 15), BooleanOp.ONLY_FIRST);

    public HydroponicTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATER, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Walked on like a floor, though it is hollow inside. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // --- Growing

    /** Crops (anything in {@code reikosfarming:hydroponic_plants}) can be planted on top of it. */
    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        return facing == Direction.UP && plant.is(IndoorFarming.HYDROPONIC_PLANTS) ? TriState.TRUE : TriState.DEFAULT;
    }

    /**
     * Wet like hydrated farmland while it has water, so crops on it and next to it grow at that
     * speed. (The game asks this with the position of the crop, not the tray, so it goes by the
     * block state.)
     */
    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(WATER) > 0;
    }

    // --- Block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HydroponicTrayBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, IndoorFarming.HYDROPONIC_TRAY_BLOCK_ENTITY.get(), HydroponicTrayBlockEntity::serverTick);
    }

    // --- Using it

    /**
     * A water bucket (or another mod's container of water) pours into the tray. Anything else, like
     * seeds, does what it normally does, so seeds get planted on top.
     */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (FluidUtil.getFluidHandler(stack).isPresent()
                && FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand shows how much water the tray holds. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HydroponicTrayBlockEntity tray)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(tray.getWater() > 0
                    ? Component.translatable("block.reikosfarming.hydroponic_tray.water", tray.getWater(), HydroponicTrayBlockEntity.CAPACITY)
                    : Component.translatable("block.reikosfarming.hydroponic_tray.dry"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof HydroponicTrayBlockEntity tray) || tray.getWater() <= 0) {
            return 0;
        }
        return 1 + tray.getWater() * 14 / HydroponicTrayBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.hydroponic_tray.hint").withStyle(ChatFormatting.GRAY));
    }
}
