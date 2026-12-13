package io.github.reiko45.reikosfarming.liqueur;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall glass jar with a cork, where spirit steeps with a flavour and a little sugar into liqueur.
 *
 * <ul>
 *   <li>Right-click with up to four bottles of spirit (one kind), then as many of a flavour (roasted coffee beans, cocoa
 *       powder, honey, dried herbs, berries, vanilla, maple syrup, or milk for Cream Liqueur) and of sugar. Each bottle needs
 *       one flavour and, for most liqueurs, one sugar.</li>
 *   <li>Once each bottle has its flavour and sugar the liquid takes the liqueur's colour and it steeps for
 *       {@code infusionTime} ticks, twice as fast in the dark. Then right-click with an empty hand to take the liqueur out (it's
 *       already bottled), or let a hopper. Right-click while it steeps to see how far along it is; sneak to empty it.</li>
 * </ul>
 */
public class InfusionJarBlock extends BaseEntityBlock {
    public static final MapCodec<InfusionJarBlock> CODEC = simpleCodec(InfusionJarBlock::new);
    /** How many bottles of spirit (or liqueur) are in it, 0 to 4. */
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, InfusionJarBlockEntity.MAX_BOTTLES);
    /** The colour of what's in it. */
    public static final EnumProperty<LiqueurColor> COLOR = EnumProperty.create("color", LiqueurColor.class);

    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 15, 12);
    private static final String KEY = "block.reikosfarming.infusion_jar.";

    public InfusionJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL, 0).setValue(COLOR, LiqueurColor.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL, COLOR);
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
        return new InfusionJarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Liqueurs.INFUSION_JAR_BLOCK_ENTITY.get(), InfusionJarBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof InfusionJarBlockEntity jar)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        InfusionJarBlockEntity.Added added = jar.add(stack, true);
        if (added == InfusionJarBlockEntity.Added.NOT_USED) {
            if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && !(stack.getItem() instanceof BlockItem)) {
                player.displayClientMessage(Component.translatable(KEY + "not_used", stack.getHoverName()), true);
            }
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            switch (added) {
                case SPIRIT, FLAVOR, SWEETENER -> {
                    jar.add(stack, false);
                    stack.consume(1, player);
                    level.playSound(null, pos, added == InfusionJarBlockEntity.Added.SPIRIT ? SoundEvents.BOTTLE_EMPTY : SoundEvents.ITEM_PICKUP,
                            SoundSource.BLOCKS, 0.8F, 1.1F);
                    if (jar.status() != InfusionJarBlockEntity.Status.STEEPING || added != InfusionJarBlockEntity.Added.SPIRIT) {
                        player.displayClientMessage(status(jar), true);
                    }
                }
                case FINISHED -> player.displayClientMessage(Component.translatable(KEY + "take_first"), true);
                default -> player.displayClientMessage(Component.translatable(KEY + "no_room", stack.getHoverName()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof InfusionJarBlockEntity jar)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = jar.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        ItemStack liqueur = jar.takeLiqueur();
        if (!liqueur.isEmpty()) {
            player.getInventory().placeItemBackInInventory(liqueur);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
        } else {
            player.displayClientMessage(status(jar), true);
        }
        return InteractionResult.CONSUME;
    }

    /** What the jar tells a player: what it needs next, how far it has steeped, or that the liqueur is ready. */
    public static Component status(InfusionJarBlockEntity jar) {
        return switch (jar.status()) {
            case EMPTY -> Component.translatable(KEY + "empty");
            case NEEDS_SPIRIT -> Component.translatable(KEY + "needs_spirit");
            case WAITING -> Component.translatable(KEY + "waiting", jar.getSpirit().getHoverName());
            case NEEDS_MORE -> Component.translatable(KEY + "needs_more", jar.getSpirit().getCount());
            case STEEPING -> Component.translatable(KEY + "steeping", jar.getSpirit().getCount(),
                    Math.round(jar.fraction() * 100))
                    .append(" ").append(Component.translatable(KEY + (jar.inCellar() ? "dark" : "bright")));
            case READY -> Component.translatable(KEY + "ready", jar.getSpirit().getCount(), jar.getSpirit().getHoverName());
        };
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof InfusionJarBlockEntity jar) {
            for (ItemStack stack : jar.takeAll()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators: 15 when the liqueur is ready, otherwise how far it has steeped

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof InfusionJarBlockEntity jar)) {
            return 0;
        }
        return jar.isFinished() ? 15 : (int) (jar.fraction() * 14);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
