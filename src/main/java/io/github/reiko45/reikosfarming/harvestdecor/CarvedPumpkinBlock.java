package io.github.reiko45.reikosfarming.harvestdecor;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A pumpkin with a face carved in it by hand with a Carving Knife: any face at all, cut a square at a time (see
 * {@link Carving}). Its face looks the way it was facing when it was carved, or towards whoever placed it.
 *
 * <ul>
 *   <li>Right-click it with a torch to light a flame inside (a jack o'lantern), or with a soul torch for a cold blue glow.
 *       Sneak and right-click with an empty hand to take the torch back out.</li>
 *   <li>Carve it some more with the knife: cuts can be added, but flesh can't be put back.</li>
 *   <li>It can be worn on the head like any carved pumpkin, and endermen don't mind being looked at through it.</li>
 * </ul>
 */
public class CarvedPumpkinBlock extends BaseEntityBlock implements Equipable {
    public static final MapCodec<CarvedPumpkinBlock> CODEC = simpleCodec(CarvedPumpkinBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<PumpkinLight> LIGHT = EnumProperty.create("light", PumpkinLight.class);

    public CarvedPumpkinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIGHT, PumpkinLight.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIGHT);
    }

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
        return new CarvedPumpkinBlockEntity(pos, state);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    /** What lights it: a torch, a flame; a soul torch, a soul flame. */
    public static PumpkinLight lightFrom(ItemStack stack) {
        if (stack.is(Items.TORCH)) {
            return PumpkinLight.FLAME;
        }
        return stack.is(Items.SOUL_TORCH) ? PumpkinLight.SOUL : PumpkinLight.NONE;
    }

    /** The torch that makes {@code light}. */
    public static ItemStack torchFor(PumpkinLight light) {
        return switch (light) {
            case FLAME -> new ItemStack(Items.TORCH);
            case SOUL -> new ItemStack(Items.SOUL_TORCH);
            case NONE -> ItemStack.EMPTY;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        PumpkinLight light = lightFrom(stack);
        if (light == PumpkinLight.NONE) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (state.getValue(LIGHT).isLit()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            BlockState lit = state.setValue(LIGHT, light);
            level.setBlock(pos, lit, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, lit));
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 1.4F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Sneaking with an empty hand takes the torch back out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty() || !state.getValue(LIGHT).isLit()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack torch = torchFor(state.getValue(LIGHT));
            BlockState out = state.setValue(LIGHT, PumpkinLight.NONE);
            level.setBlock(pos, out, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, out));
            level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.getInventory().placeItemBackInInventory(torch);
            player.displayClientMessage(Component.translatable(getDescriptionId() + ".unlit"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
