package io.github.reiko45.reikosfarming.greywater;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A Mulch Basin: a pit of wood chips set into the ground among trees, hedges, flowers or fibre crops, where greywater soaks in.
 * Lead a pipe from a Kitchen Sink's or a Wash Tub's drain to it (or pour a bucket in) and it waters the plants round it that
 * aren't food (see {@link MulchBasinBlockEntity}). Right-click it with an empty hand to see how much it holds.
 */
public class MulchBasinBlock extends BaseEntityBlock {
    public static final MapCodec<MulchBasinBlock> CODEC = simpleCodec(MulchBasinBlock::new);
    /** Whether greywater is soaking into it: the mulch looks dark and damp. */
    public static final BooleanProperty WET = BooleanProperty.create("wet");

    public MulchBasinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WET, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WET);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MulchBasinBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Greywater.MULCH_BASIN_BLOCK_ENTITY.get(), MulchBasinBlockEntity::serverTick);
    }

    /** Greywater buckets, and other mods' tanks of it, pour in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MulchBasinBlockEntity basin) || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable(basin.getGreywater() > 0
                    ? "block.reikosfarming.mulch_basin.status" : "block.reikosfarming.mulch_basin.dry",
                    basin.getGreywater(), MulchBasinBlockEntity.CAPACITY, Config.MULCH_BASIN_RADIUS.get()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof MulchBasinBlockEntity basin) || basin.getGreywater() <= 0) {
            return 0;
        }
        return 1 + basin.getGreywater() * 14 / MulchBasinBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mulch_basin.hint").withStyle(ChatFormatting.GRAY));
    }
}
