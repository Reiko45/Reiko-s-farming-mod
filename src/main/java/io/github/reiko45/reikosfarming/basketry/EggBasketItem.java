package io.github.reiko45.reikosfarming.basketry;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * An Egg Basket in hand. Right-click a Nesting Box, Duck House or Quail Cage (anything in {@code #reikosfarming:egg_nests}) with it
 * to gather the eggs there straight into the basket; sneak to put the basket down instead. The eggs keep fresh while it's
 * carried, and like a shulker box it won't go inside another basket.
 */
public class EggBasketItem extends BlockItem {
    public EggBasketItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** Gathers the eggs from a nest that's right-clicked with an Egg Basket, instead of putting the basket down or using the nest. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack basket = event.getItemStack();
        if (event.getHand() != InteractionHand.MAIN_HAND || !(basket.getItem() instanceof EggBasketItem) || player.isSecondaryUseActive()
                || !event.getLevel().getBlockState(event.getPos()).is(Basketry.EGG_NESTS)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (!event.getLevel().isClientSide()) {
            int gathered = gather(event.getLevel(), event.getPos(), basket);
            if (gathered > 0) {
                event.getLevel().playSound(null, event.getPos(), SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
            player.displayClientMessage(gathered > 0
                    ? Component.translatable("item.reikosfarming.egg_basket.gathered", gathered, count(basket))
                    : Component.translatable("item.reikosfarming.egg_basket.none", count(basket)), true);
        }
    }

    /** How many eggs the basket {@code stack} holds. */
    public static int count(ItemStack stack) {
        int count = 0;
        for (ItemStack egg : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            count += egg.getCount();
        }
        return count;
    }

    /**
     * Moves the eggs from the nest (or any block with an inventory) at {@code pos} into the basket {@code basket}, as many as fit.
     * The basket's eggs are first brought up to today, so the days it was carried don't count against them. Returns how many it
     * gathered.
     */
    public static int gather(Level level, BlockPos pos, ItemStack basket) {
        IItemHandler nest = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        if (nest == null) {
            nest = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        }
        int today = EggFreshness.today(level);
        NonNullList<ItemStack> eggs = NonNullList.withSize(EggBasketBlockEntity.SIZE, ItemStack.EMPTY);
        basket.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(eggs);
        Integer day = basket.get(Basketry.BASKET_DAY.get());
        if (day != null && today > day) {
            eggs.forEach(egg -> EggFreshness.keepFresh(egg, today - day));
        }
        int gathered = 0;
        if (nest != null) {
            for (int slot = 0; slot < nest.getSlots(); slot++) {
                ItemStack offered = nest.extractItem(slot, Integer.MAX_VALUE, true);
                if (!EggBasketBlockEntity.isEgg(offered)) {
                    continue;
                }
                ItemStack egg = offered.copy();
                if (EggFreshness.goesOff(egg) && !egg.has(Basketry.LAID_DAY.get())) {
                    egg.set(Basketry.LAID_DAY.get(), today);
                }
                List<ItemStack> trial = new ArrayList<>();
                eggs.forEach(stack -> trial.add(stack.copy()));
                int fits = fit(trial, egg);
                if (fits > 0) {
                    int taken = nest.extractItem(slot, fits, false).getCount();
                    fit(eggs, egg.copyWithCount(taken));
                    gathered += taken;
                }
            }
        }
        basket.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(eggs));
        basket.set(Basketry.BASKET_DAY.get(), today);
        return gathered;
    }

    /** Puts {@code egg} into {@code eggs}, onto a matching stack first, then an empty slot. Returns how many went in. */
    private static int fit(List<ItemStack> eggs, ItemStack egg) {
        int left = egg.getCount();
        List<Integer> order = new ArrayList<>();
        for (int slot = 0; slot < eggs.size(); slot++) {
            if (!eggs.get(slot).isEmpty()) {
                order.add(slot);
            }
        }
        for (int slot = 0; slot < eggs.size(); slot++) {
            if (eggs.get(slot).isEmpty()) {
                order.add(slot);
            }
        }
        for (int slot : order) {
            ItemStack there = eggs.get(slot);
            if (left <= 0) {
                break;
            }
            if (there.isEmpty()) {
                int moved = Math.min(left, egg.getMaxStackSize());
                eggs.set(slot, egg.copyWithCount(moved));
                left -= moved;
            } else if (ItemStack.isSameItemSameComponents(there, egg)) {
                int moved = Math.min(left, there.getMaxStackSize() - there.getCount());
                if (moved > 0) {
                    there.grow(moved);
                    left -= moved;
                }
            }
        }
        return egg.getCount() - left;
    }
}
