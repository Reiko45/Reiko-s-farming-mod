package io.github.reiko45.reikosfarming.leather;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Tanning Vat: a squat oak tub bound with iron hoops, sunk in the ground of many an old tannery. Fill it with a bucket of
 * water, then make the water into a liquor (see {@link VatLiquor}): Garden Lime or Wood Ash for lime water, which takes the
 * hair off a Scraped Hide, or Tanbark for tan liquor, which tans a Dehaired Hide (or a Scraped Hide, hair and all). Each
 * lime makes it strong enough for {@value VatLiquor#LIME_STRENGTH} hides, each piece of bark for
 * {@value VatLiquor#BARK_STRENGTH}.
 *
 * <p>Up to {@value TanningVatBlockEntity#HIDES} hides soak at once, for {@code vatSoakMinutes} each. An empty hand takes out
 * the ones that are done (sneak to take them all out), or says how they're getting on; an empty bucket empties the vat once
 * there are no hides in it. Hoppers put hides and lime or bark in, and take the finished hides out from below.
 */
public class TanningVatBlock extends BaseEntityBlock {
    public static final MapCodec<TanningVatBlock> CODEC = simpleCodec(TanningVatBlock::new);
    public static final EnumProperty<VatLiquor> LIQUOR = EnumProperty.create("liquor", VatLiquor.class);
    public static final BooleanProperty SOAKING = BooleanProperty.create("soaking");
    private static final VoxelShape INSIDE = box(2, 2, 2, 14, 13, 14);
    private static final VoxelShape SHAPE = Shapes.join(box(1, 0, 1, 15, 13, 15), INSIDE, BooleanOp.ONLY_FIRST);

    public TanningVatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIQUOR, VatLiquor.EMPTY).setValue(SOAKING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIQUOR, SOAKING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return box(1, 0, 1, 15, 13, 15);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TanningVatBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Tanning.TANNING_VAT_BLOCK_ENTITY.get(), TanningVatBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TanningVatBlockEntity vat) || stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        VatLiquor liquor = vat.liquor();
        // Water in: a bucket, or anything else that holds a bucket's worth.
        if (liquor == VatLiquor.EMPTY && holdsBucketOfWater(stack)) {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, emptyOut(stack, player));
                vat.fill(VatLiquor.WATER, 0);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // An empty bucket empties it, once the hides are out.
        if (stack.is(Items.BUCKET) && liquor != VatLiquor.EMPTY) {
            if (!level.isClientSide()) {
                if (!vat.soaking().isEmpty()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.tanning_vat.hides_in"), true);
                } else {
                    if (liquor == VatLiquor.WATER && vat.strength() == 0) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.WATER_BUCKET)));
                    }
                    vat.fill(VatLiquor.EMPTY, 0);
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        VatLiquor makes = VatLiquor.madeBy(stack);
        if (makes != null) {
            if (!level.isClientSide()) {
                Component refused = vat.whyNot(stack);
                if (refused != null) {
                    player.displayClientMessage(refused, true);
                } else {
                    vat.addAgent(stack);
                    stack.consume(1, player);
                    level.playSound(null, pos, makes == VatLiquor.LIME ? SoundEvents.SAND_PLACE : SoundEvents.AZALEA_LEAVES_PLACE,
                            SoundSource.BLOCKS, 0.8F, 1.0F);
                    ((ServerLevel) level).sendParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                            6, 0.25, 0.0, 0.25, 0.0);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.tanning_vat.strength",
                            vat.liquor().displayName(), vat.strength()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (TanningVatBlockEntity.isHide(stack)) {
            if (!level.isClientSide()) {
                Component refused = vat.whyNot(stack);
                if (refused != null) {
                    player.displayClientMessage(refused, true);
                } else {
                    vat.soak(stack.copyWithCount(1));
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.4F, 1.2F);
                    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Whether {@code stack} holds a bucket of water it can pour out. */
    private static boolean holdsBucketOfWater(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET)) {
            return true;
        }
        return FluidUtil.getFluidHandler(stack.copyWithCount(1))
                .map(handler -> handler.drain(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE).getAmount() >= 1000)
                .orElse(false);
    }

    /** {@code stack} with a bucket of water poured out of it. */
    private static ItemStack emptyOut(ItemStack stack, Player player) {
        if (stack.is(Items.WATER_BUCKET)) {
            return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET));
        }
        ItemStack one = stack.copyWithCount(1);
        ItemStack emptied = FluidUtil.getFluidHandler(one).map(handler -> {
            handler.drain(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
            return handler.getContainer();
        }).orElse(one);
        return ItemUtils.createFilledResult(stack, player, emptied);
    }

    /** An empty hand takes out the hides that are done (sneaking, all of them), or says how they're getting on. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TanningVatBlockEntity vat)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = vat.takeOut(player.isSecondaryUseActive());
            if (taken.isEmpty()) {
                player.displayClientMessage(vat.describe(), true);
            } else {
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 0.6F, 1.1F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TanningVatBlockEntity vat) {
            for (ItemStack stack : vat.soaking()) {
                popResource(level, pos, stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** How many of the hides in it are done, by quarters. */
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TanningVatBlockEntity vat
                ? Math.min(15, vat.finishedCount() * 15 / TanningVatBlockEntity.HIDES) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tanning_vat.hint").withStyle(ChatFormatting.GRAY));
    }
}
