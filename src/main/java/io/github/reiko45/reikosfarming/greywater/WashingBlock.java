package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.item.WateringCanItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * What a Kitchen Sink and a Wash Tub have in common: clean water from pipes, tanks or a bucket, dyed things washed in it, and a
 * drain that lets the used water out as greywater (see {@link WashingBlockEntity}).
 *
 * <ul>
 *   <li>A water bucket pours in a bucketful; an empty bucket, a glass bottle or a Watering Can draws clean water back out (no
 *       greywater: nothing was washed in it).</li>
 *   <li>Dyed leather, knitwear, Dye Vat cloth and wool wash plain, and a banner loses its top pattern, for {@value #WASH_WATER}
 *       mB.</li>
 *   <li>Sneak and right-click with an empty hand to see how much water it holds and where its drain runs.</li>
 * </ul>
 */
public abstract class WashingBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Water one wash takes, in mB. */
    public static final int WASH_WATER = 250;
    /** Water a Glass Bottle takes, in mB. */
    public static final int BOTTLE_WATER = 250;
    /** Water a Watering Can's pour is worth, in mB: a full can is a bucket. */
    public static final int CAN_WATER_PER_POUR = WashingBlockEntity.CAPACITY / WateringCanItem.CAPACITY;

    protected WashingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
        return new WashingBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Greywater.WASHING_BLOCK_ENTITY.get(), WashingBlockEntity::serverTick);
    }

    /** The prefix of this block's messages, as in {@code block.reikosfarming.kitchen_sink.}. */
    protected String key() {
        return getDescriptionId() + ".";
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WashingBlockEntity washing)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide()) {
                // What doesn't fit splashes over the side, as with a cauldron.
                if (washing.pourIn(WashingBlockEntity.CAPACITY) > 0) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable(key() + "full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Items.BUCKET)) {
            return drawInto(stack, new ItemStack(Items.WATER_BUCKET), WashingBlockEntity.CAPACITY, SoundEvents.BUCKET_FILL,
                    washing, level, pos, player, hand);
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            return drawInto(stack, PotionContents.createItemStack(Items.POTION, Potions.WATER), BOTTLE_WATER, SoundEvents.BOTTLE_FILL,
                    washing, level, pos, player, hand);
        }
        if (stack.getItem() instanceof WateringCanItem) {
            int pours = WateringCanItem.CAPACITY - WateringCanItem.getWater(stack);
            int water = Math.min(washing.getWater() / CAN_WATER_PER_POUR, pours);
            if (pours <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                if (water <= 0) {
                    player.displayClientMessage(Component.translatable(key() + "dry"), true);
                } else {
                    washing.draw(water * CAN_WATER_PER_POUR);
                    WateringCanItem.setWater(stack, WateringCanItem.getWater(stack) + water);
                    level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.2F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        ItemStack washed = Washing.washed(stack);
        if (!washed.isEmpty()) {
            if (!level.isClientSide()) {
                if (washing.wash(WASH_WATER) < 0) {
                    player.displayClientMessage(Component.translatable(key() + "dry"), true);
                } else {
                    int count = Washing.washedAtOnce(stack);
                    stack.shrink(count);
                    if (stack.isEmpty()) {
                        player.setItemInHand(hand, washed);
                    } else if (!player.getInventory().add(washed)) {
                        player.drop(washed, false);
                    }
                    splash(level, pos);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Other mods' buckets and tanks of water pour in.
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Draws {@code water} mB of clean water into {@code filled}, in place of one of {@code stack}. */
    private ItemInteractionResult drawInto(ItemStack stack, ItemStack filled, int water, net.minecraft.sounds.SoundEvent sound,
            WashingBlockEntity washing, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            if (washing.draw(water)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, filled));
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable(key() + "dry"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WashingBlockEntity washing) || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive()) {
                player.displayClientMessage(status(level, pos, washing), true);
            } else {
                use(level, pos, player, washing);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What an empty hand does: wash at the sink, or take a bath in the tub. */
    protected abstract void use(Level level, BlockPos pos, Player player, WashingBlockEntity washing);

    /** How much water it holds, and where its drain runs. */
    protected Component status(Level level, BlockPos pos, WashingBlockEntity washing) {
        return Component.translatable(key() + (WashingBlockEntity.hasDrain(level, pos) ? "status_drain" : "status_no_drain"),
                washing.getWater(), WashingBlockEntity.CAPACITY);
    }

    /** A splash of water and its sound, for a wash. */
    protected static void splash(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5F, 1.2F + level.getRandom().nextFloat() * 0.3F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 12, 0.25, 0.05, 0.25, 0.1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(key() + "hint").withStyle(ChatFormatting.GRAY));
    }
}
