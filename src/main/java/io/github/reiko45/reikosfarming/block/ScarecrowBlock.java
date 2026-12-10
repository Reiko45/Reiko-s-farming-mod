package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfitItem;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A scarecrow on a post. Within {@code scarecrowRadius} blocks (8 by default) nothing tramples
 * farmland, and rabbits and foxes leave the carrots and berries alone. See
 * {@link io.github.reiko45.reikosfarming.feature.Scarecrows} for how that is done.
 *
 * <p>It can be dressed in a hat and a coat from {@link ScarecrowOutfits}, which add effects of
 * their own. Right-click it with an empty hand to see how far it guards and what it wears.
 */
public class ScarecrowBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ScarecrowBlock> CODEC = simpleCodec(ScarecrowBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(7.0, 0.0, 7.0, 9.0, 4.0, 9.0),     // post
            Block.box(5.0, 4.0, 6.0, 11.0, 10.0, 10.0),  // body
            Block.box(0.0, 8.0, 7.0, 16.0, 9.5, 9.0),    // arms
            Block.box(5.0, 10.0, 5.0, 11.0, 16.0, 11.0)); // head and hat

    public ScarecrowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ScarecrowOutfits.HAT, ScarecrowOutfits.Hat.FELT_HAT)
                .setValue(ScarecrowOutfits.COAT, ScarecrowOutfits.Coat.NONE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ScarecrowOutfits.HAT, ScarecrowOutfits.COAT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Face the player who places it.
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Right-clicked with an outfit: puts it on, giving back the one it wore in its place. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof ScarecrowOutfitItem outfit)) {
            // An empty hand shows what it wears; anything else is used as usual.
            return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (outfit.isWornBy(state)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.scarecrow.already_wearing", stack.getHoverName()), true);
            }
            return ItemInteractionResult.FAIL;
        }
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            ItemStack old = outfit.replaces(state);
            BlockState dressed = outfit.putOn(state);
            level.setBlock(pos, dressed, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, dressed));
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
            giveBack(player, old);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Right-clicked with an empty hand: says how far it guards and what it wears. Sneaking, it takes
     * off its coat, or its hat if it has no coat.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            BlockState undressed;
            ItemStack outfit;
            if (ScarecrowOutfits.coat(state) != ScarecrowOutfits.Coat.NONE) {
                outfit = ScarecrowOutfits.itemFor(ScarecrowOutfits.coat(state));
                undressed = state.setValue(ScarecrowOutfits.COAT, ScarecrowOutfits.Coat.NONE);
            } else if (ScarecrowOutfits.hat(state) != ScarecrowOutfits.Hat.FELT_HAT) {
                outfit = ScarecrowOutfits.itemFor(ScarecrowOutfits.hat(state));
                undressed = state.setValue(ScarecrowOutfits.HAT, ScarecrowOutfits.Hat.FELT_HAT);
            } else {
                return InteractionResult.PASS;
            }
            if (!player.mayBuild() || !level.mayInteract(player, pos)) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                level.setBlock(pos, undressed, Block.UPDATE_ALL);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, undressed));
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0F, 0.8F);
                giveBack(player, outfit);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(describe(state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** "Guards 16 blocks around. Wearing: Straw Hat, Pest Poncho." */
    public static Component describe(BlockState state) {
        List<Component> worn = new ArrayList<>();
        ItemStack hat = ScarecrowOutfits.itemFor(ScarecrowOutfits.hat(state));
        ItemStack coat = ScarecrowOutfits.itemFor(ScarecrowOutfits.coat(state));
        if (!hat.isEmpty()) {
            worn.add(hat.getHoverName());
        }
        if (!coat.isEmpty()) {
            worn.add(coat.getHoverName());
        }
        int reach = Scarecrows.reach(state);
        return worn.isEmpty()
                ? Component.translatable("block.reikosfarming.scarecrow.status", reach)
                : Component.translatable("block.reikosfarming.scarecrow.status_wearing", reach, ComponentUtils.formatList(worn, Component.literal(", ")));
    }

    private static void giveBack(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Lets the scarecrows nearby be looked up again: what they guard may have changed. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        Scarecrows.changed();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        Scarecrows.changed();
    }

    /** Shown on the item. */
    public static void appendHint(List<Component> tooltip) {
        tooltip.add(Component.translatable("block.reikosfarming.scarecrow.hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("block.reikosfarming.scarecrow.outfit_hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendHint(tooltip);
    }
}
