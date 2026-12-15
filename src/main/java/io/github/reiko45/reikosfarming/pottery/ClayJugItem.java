package io.github.reiko45.reikosfarming.pottery;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A Clay Jug, empty or full of water: a bucket's worth, without the iron.
 *
 * <ul>
 *   <li>Right-click water with an empty jug to fill it, as a bucket would, or a full cauldron, a Rain Collector, a Water Tower
 *       or anything else that fills a bucket with water.</li>
 *   <li>Right-click anything that takes a water bucket with a full jug to pour it in: a Fermentation Crock, a Canning Stove, a
 *       Tea Kettle, a Brew Kettle, a Dye Vat, a cauldron and the rest. The jug stands in for a bucket, so whatever takes one
 *       takes the jug.</li>
 *   <li>It can't pour water out on the ground, and it holds nothing but water.</li>
 * </ul>
 */
public class ClayJugItem extends Item {
    private final boolean full;

    public ClayJugItem(boolean full, Properties properties) {
        super(properties);
        this.full = full;
    }

    public boolean isFull() {
        return full;
    }

    // --- Filling the jug at water

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (full) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(face), face, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        FluidState fluid = level.getFluidState(pos);
        BlockState state = level.getBlockState(pos);
        if (!fluid.is(FluidTags.WATER) || !fluid.isSource() || !(state.getBlock() instanceof BucketPickup pickup)) {
            return InteractionResultHolder.pass(stack);
        }
        ItemStack picked = pickup.pickupBlock(player, level, pos, state);
        if (picked.isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        level.playSound(player, pos, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.1F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, new ItemStack(Pottery.WATER_JUG.get())),
                level.isClientSide());
    }

    // --- Standing in for a bucket

    /**
     * When a jug is used on a block, the block is shown a bucket instead: a water bucket for a full jug, an empty one for an
     * empty jug (only where there's a bucket of water to draw). Whatever the block does with the bucket, the jug follows: a
     * full jug poured in comes back empty, and an empty jug that a block filled comes back full of water.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof ClayJugItem jug)) {
            return;
        }
        Player player = event.getEntity();
        if (player.isSecondaryUseActive() || player.isSpectator()) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!jug.full && !hasWaterToDraw(level, pos, state, event.getFace())) {
            return;
        }
        InteractionHand hand = event.getHand();
        ItemStack bucket = new ItemStack(jug.full ? Items.WATER_BUCKET : Items.BUCKET);
        int bucketsBefore = player.getInventory().countItem(Items.BUCKET);
        ItemInteractionResult result;
        ItemStack after;
        player.setItemInHand(hand, bucket);
        try {
            result = state.useItemOn(bucket, level, player, hand, event.getHitVec());
        } finally {
            after = player.getItemInHand(hand);
            player.setItemInHand(hand, held);
        }
        if (!result.consumesAction()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(result.result());
        if (level.isClientSide()) {
            return;
        }
        if (jug.full) {
            if (after.is(Items.WATER_BUCKET)) {
                return; // the water didn't go in (or a creative player keeps it)
            }
            if (after.isEmpty() && player.getInventory().countItem(Items.BUCKET) > bucketsBefore) {
                // The block put the empty bucket in the inventory rather than the hand: that bucket was never there.
                removeOne(player, Items.BUCKET);
            } else if (!after.isEmpty() && !after.is(Items.BUCKET)) {
                player.getInventory().placeItemBackInInventory(after);
            }
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Pottery.CLAY_JUG.get())));
        } else if (after.is(Items.WATER_BUCKET)) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Pottery.WATER_JUG.get())));
        }
    }

    /** Whether the block at {@code pos} has a bucket of water for an empty jug: a full cauldron, or a tank with water in it. */
    private static boolean hasWaterToDraw(Level level, BlockPos pos, BlockState state, Direction face) {
        if (state.is(Blocks.WATER_CAULDRON)) {
            return state.getValue(LayeredCauldronBlock.LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL;
        }
        return FluidUtil.getFluidHandler(level, pos, face)
                .map(handler -> handler.drain(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), IFluidHandler.FluidAction.SIMULATE)
                        .getAmount() >= FluidType.BUCKET_VOLUME)
                .orElse(false);
    }

    private static void removeOne(Player player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                stack.shrink(1);
                return;
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(full ? "item.reikosfarming.water_jug.hint" : "item.reikosfarming.clay_jug.hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
