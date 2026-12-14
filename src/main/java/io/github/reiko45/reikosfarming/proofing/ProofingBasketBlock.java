package io.github.reiko45.reikosfarming.proofing;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Proofing Basket: a round coiled-cane basket, dusted with flour, where shaped dough rises before it goes in the oven.
 *
 * <ul>
 *   <li>Right-click with Dough or Levain (anything in {@code reikosfarming:proofable}) to put up to eight in. It rises over
 *       {@code proofingTime}: twice as fast, and better, with something lit and warm (a Bakery Oven, a furnace, a campfire) right
 *       beside or under it, or in a hot biome; four times as slowly in a root cellar or a snowy biome.</li>
 *   <li>Once it has domed up over the rim, an empty hand takes it out: Proofed, or Proofed in Warmth if most of its rise was in
 *       the warm. Left too long after that it sags and comes out Over-proofed. Sneak with an empty hand to take it out early, as
 *       it went in. Click it while it rises to see how far along it is.</li>
 *   <li>Proofed dough bakes better bread in the Bakery Oven (see {@link BreadQuality}).</li>
 * </ul>
 */
public class ProofingBasketBlock extends BaseEntityBlock {
    public static final MapCodec<ProofingBasketBlock> CODEC = simpleCodec(ProofingBasketBlock::new);
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);

    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 5, 14);
    private static final String KEY = "block.reikosfarming.proofing_basket.";

    /** How the dough in a basket looks, which is also how far it has risen. */
    public enum Look implements StringRepresentable {
        /** No dough. */
        EMPTY,
        /** Just shaped and set in: a low round of dough. */
        SHAPED,
        /** Half risen: up to the rim. */
        RISING,
        /** Risen: domed over the rim, with the basket's flour rings on top. Ready to bake. */
        RISEN,
        /** Left too long: sagged back down, pale and wrinkled. */
        OVER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public ProofingBasketBlock(Properties properties) {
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
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProofingBasketBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Proofing.PROOFING_BASKET_BLOCK_ENTITY.get(), ProofingBasketBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !stack.is(Proofing.PROOFABLE) || !(level.getBlockEntity(pos) instanceof ProofingBasketBlockEntity basket)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            if (stack.has(Proofing.PROOF.get())) {
                player.displayClientMessage(Component.translatable(KEY + "already_proofed", stack.getHoverName()), true);
            } else if (basket.isRisen()) {
                player.displayClientMessage(Component.translatable(KEY + "take_risen_first", basket.dough().getHoverName()), true);
            } else {
                int added = basket.add(stack, false);
                if (added <= 0) {
                    player.displayClientMessage(basket.dough().getCount() >= ProofingBasketBlockEntity.CAPACITY
                            ? Component.translatable(KEY + "full", ProofingBasketBlockEntity.CAPACITY)
                            : Component.translatable(KEY + "one_kind", basket.dough().getHoverName()), true);
                } else {
                    stack.consume(added, player);
                    level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
                    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                    player.displayClientMessage(status(basket), true);
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ProofingBasketBlockEntity basket)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (basket.isEmpty()) {
                player.displayClientMessage(Component.translatable(KEY + "empty"), true);
            } else if (basket.isRisen() || player.isSecondaryUseActive()) {
                Proof proof = basket.proof();
                ItemStack taken = basket.take();
                player.getInventory().placeItemBackInInventory(taken);
                level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.7F, 1.1F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.displayClientMessage(proof == null ? Component.translatable(KEY + "taken_early", taken.getCount(), taken.getHoverName())
                        : Component.translatable(KEY + "taken", taken.getCount(), taken.getHoverName(),
                                Component.translatable(proof.translationKey()).withColor(proof.rgb())), true);
            } else {
                player.displayClientMessage(status(basket), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the dough in {@code basket} is coming along, for a player who clicks it. */
    public static Component status(ProofingBasketBlockEntity basket) {
        if (basket.isEmpty()) {
            return Component.translatable(KEY + "empty");
        }
        Proof proof = basket.proof();
        if (proof != null) {
            return Component.translatable(KEY + "status.risen", basket.dough().getCount(), basket.dough().getHoverName(),
                    Component.translatable(proof.translationKey()).withColor(proof.rgb()));
        }
        MutableComponent status = Component.translatable(KEY + "status.rising", basket.dough().getCount(), basket.dough().getHoverName(),
                Math.round(basket.risen() * 100.0F));
        if (basket.isWarm()) {
            status.append(Component.translatable(KEY + "status.warm"));
        } else if (basket.isCold()) {
            status.append(Component.translatable(KEY + "status.cold"));
        }
        return status;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ProofingBasketBlockEntity basket && !basket.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), basket.take());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how far it has risen: 0 empty, 1 to 13 rising, 15 risen and ready, 4 over-proofed

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ProofingBasketBlockEntity basket) || basket.isEmpty()) {
            return 0;
        }
        Proof proof = basket.proof();
        if (proof == Proof.OVER) {
            return 4;
        }
        return proof != null ? 15 : 1 + (int) (basket.risen() * 12.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
