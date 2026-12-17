package io.github.reiko45.reikosfarming.softcheese;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Mold Jar: a glass jar with a wooden lid, for growing cheese molds on bread (see {@link MoldJarBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with bread to put a slice in, and with White Mold (or a wedge of Brie or Camembert) to grow white mold on it
 *       instead of blue.</li>
 *   <li>Leave it somewhere dark. Right-click with an empty hand to see how it's coming on, and once it's molded to take the
 *       mold. Sneak to take back bread that hasn't molded.</li>
 * </ul>
 */
public class MoldJarBlock extends BaseEntityBlock {
    public static final MapCodec<MoldJarBlock> CODEC = simpleCodec(MoldJarBlock::new);

    /** What the jar shows: nothing, a slice of bread, or the bread grown over with blue or white mold. */
    public enum Look implements StringRepresentable {
        EMPTY("empty"),
        BREAD("bread"),
        BLUE("blue"),
        WHITE("white");

        private final String name;

        Look(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 14, 12);

    public MoldJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, Look.EMPTY));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK);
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
        return new MoldJarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, SoftCheeses.MOLD_JAR_BLOCK_ENTITY.get(), MoldJarBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof MoldJarBlockEntity jar)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (jar.isMolded()) {
            // With mold waiting, any click takes it.
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean starter = stack.is(SoftCheeses.WHITE_MOLD_STARTERS) && !jar.getBread().isEmpty();
        boolean bread = stack.is(SoftCheeses.MOLD_BREADS);
        if (!starter && !bread) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        boolean took = starter ? jar.seedWhite(stack) : jar.addBread(stack);
        if (took) {
            stack.consume(1, player);
            level.playSound(null, pos, starter ? SoundEvents.FUNGUS_PLACE : SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 0.8F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        player.displayClientMessage(took || !starter ? jar.status()
                : Component.translatable("block.reikosfarming.mold_jar.already_white"), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MoldJarBlockEntity jar)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack taken = jar.isMolded() ? jar.takeMold() : player.isSecondaryUseActive() ? jar.takeBread() : ItemStack.EMPTY;
        if (taken.isEmpty()) {
            player.displayClientMessage(jar.status(), true);
        } else {
            player.getInventory().placeItemBackInInventory(taken);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MoldJarBlockEntity jar) {
            for (ItemStack stack : jar.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read whether the mold is ready

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return switch (state.getValue(LOOK)) {
            case EMPTY -> 0;
            case BREAD -> 1;
            case BLUE, WHITE -> 15;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mold_jar.hint").withStyle(ChatFormatting.GRAY));
    }
}
