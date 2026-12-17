package io.github.reiko45.reikosfarming.buffalo;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeses;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A copper Cheese Kettle, for mozzarella. It sits right on a fire (anything that heats a Fryer).
 *
 * <ol>
 *   <li>Pour in milk, up to four buckets: buffalo milk makes twice the cheese.</li>
 *   <li>Add something sour to set it: vinegar, or a lemon or lime.</li>
 *   <li>Over the fire the milk warms and sets into curds in {@code cheeseKettleCurdTime} ticks (faster over a Charcoal
 *       Brazier).</li>
 *   <li>Stretch the hot curds with an empty hand, {@code cheeseKettleStretches} pulls, and out come the Mozzarella.</li>
 * </ol>
 *
 * <p>A right-click with nothing else to do says how it's getting on.
 */
public class CheeseKettleBlock extends BaseEntityBlock {
    public static final MapCodec<CheeseKettleBlock> CODEC = simpleCodec(CheeseKettleBlock::new);
    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 9.0, 14.0),
            Block.box(1.0, 9.0, 1.0, 15.0, 11.0, 15.0));

    /** What shows in the kettle. */
    public enum Look implements StringRepresentable {
        EMPTY, MILK, CURDS;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public CheeseKettleBlock(Properties properties) {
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
        return new CheeseKettleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, WaterBuffaloes.CHEESE_KETTLE_BLOCK_ENTITY.get(), CheeseKettleBlockEntity::serverTick);
    }

    /** Milk pours in; vinegar or a lemon sets it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheeseKettleBlockEntity kettle)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Items.BOWL) && kettle.hasCurds()) {
            // A bowl ladles the curds out as Cheese Curds, for soft cheeses, instead of stretching them.
            if (!level.isClientSide() && kettle.ladle()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(SoftCheeses.CHEESE_CURDS.get())));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.5F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean milk = stack.is(WaterBuffaloes.KETTLE_MILK);
        boolean sour = stack.is(WaterBuffaloes.CURDLERS);
        if (!milk && !sour) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        boolean took = milk ? kettle.pour(stack) : kettle.sour(stack);
        if (!took) {
            player.displayClientMessage(kettle.buckets() >= CheeseKettleBlockEntity.CAPACITY && milk
                    ? Component.translatable("block.reikosfarming.cheese_kettle.full")
                    : kettle.status(), true);
            return ItemInteractionResult.CONSUME;
        }
        ItemStack left = stack.getCraftingRemainingItem();
        if (left.isEmpty()) {
            stack.consume(1, player);
        } else {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, left));
        }
        level.playSound(null, pos, milk ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        player.displayClientMessage(kettle.status(), true);
        return ItemInteractionResult.CONSUME;
    }

    /** An empty hand stretches the curds over the fire; otherwise it says how the kettle's getting on. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheeseKettleBlockEntity kettle)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!kettle.hasCurds() || !kettle.isOverAFire()) {
            player.displayClientMessage(kettle.status(), true);
            return InteractionResult.CONSUME;
        }
        ItemStack mozzarella = kettle.stretch();
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.8F, 1.2F);
        if (mozzarella.isEmpty()) {
            player.displayClientMessage(kettle.status(), true);
        } else {
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.4F);
            if (!player.getInventory().add(mozzarella)) {
                player.drop(mozzarella, false);
            }
        }
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        return InteractionResult.CONSUME;
    }

    /** Wisps of steam off warm milk, over a fire. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LOOK) != Look.EMPTY && CheeseKettleBlockEntity.isHeated(level, pos) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.75,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.03, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
