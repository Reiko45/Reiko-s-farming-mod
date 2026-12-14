package io.github.reiko45.reikosfarming.breadbox;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Bread goes stale. Every loaf ({@code #reikosfarming:goes_stale}, which takes in {@code c:foods/bread}, less
 * {@code #reikosfarming:never_stale}) remembers the day it was baked, or the day it was first seen fresh, and once it's
 * {@code breadStaleDays} Minecraft days old it turns into Stale Bread: in a player's inventory, or when a chest, barrel or
 * other container it's in is opened. In a Bread Box the days stand still, so bread keeps there as long as you like.
 *
 * <p>Days are counted on the world's clock (a night slept through counts as one), and bread nobody has seen yet, like bread
 * in a village chest, starts fresh on the day it's found.
 */
public final class Staleness {
    private static final long DAY = 24000L;
    /** How often a player's inventory is checked, in ticks. */
    private static final int CHECK_INTERVAL = 20;

    private Staleness() {
    }

    /** How many days bread keeps; 0 when bread never goes stale. */
    public static int staleDays() {
        return Config.SPEC.isLoaded() ? Config.BREAD_STALE_DAYS.get() : Config.BREAD_STALE_DAYS.getDefault();
    }

    /** The world's day: how many sunrises it's seen. */
    public static int today(Level level) {
        return (int) Math.floorDiv(level.getDayTime(), DAY);
    }

    /** Whether {@code stack} is bread that goes stale (and the config has bread go stale at all). */
    public static boolean goesStale(ItemStack stack) {
        return !stack.isEmpty() && staleDays() > 0 && stack.is(BreadBoxes.GOES_STALE) && !stack.is(BreadBoxes.NEVER_STALE)
                && !stack.is(BreadBoxes.STALE_BREAD.get());
    }

    /** Marks {@code stack}, if it's bread, as baked today. */
    public static void stampFresh(ItemStack stack, Level level) {
        if (goesStale(stack)) {
            stack.set(BreadBoxes.BAKED_DAY.get(), today(level));
        }
    }

    /** How many days old {@code stack} is on {@code today}, or -1 if it isn't marked. */
    public static int age(ItemStack stack, int today) {
        Integer baked = stack.get(BreadBoxes.BAKED_DAY.get());
        return baked == null ? -1 : Math.max(0, today - baked);
    }

    /** Whether {@code stack} is old enough on {@code today} to be stale. */
    public static boolean isStale(ItemStack stack, int today) {
        int age = age(stack, today);
        return goesStale(stack) && age >= 0 && age >= staleDays();
    }

    /**
     * What {@code stack} should become on {@code today}: Stale Bread if it has gone stale, itself marked with today if it's bread
     * that isn't marked yet (or was marked in a future the clock has been turned back from), or null if it's fine as it is.
     */
    @Nullable
    public static ItemStack checked(ItemStack stack, int today) {
        if (!goesStale(stack)) {
            return null;
        }
        Integer baked = stack.get(BreadBoxes.BAKED_DAY.get());
        if (baked == null || baked > today) {
            ItemStack marked = stack.copy();
            marked.set(BreadBoxes.BAKED_DAY.get(), today);
            return marked;
        }
        if (today - baked >= staleDays()) {
            return new ItemStack(BreadBoxes.STALE_BREAD.get(), stack.getCount());
        }
        return null;
    }

    /** Ages the bread in {@code stack} by nothing over {@code days} that have gone by: its baking day moves on with them. */
    public static void keepFresh(ItemStack stack, int days) {
        Integer baked = stack.get(BreadBoxes.BAKED_DAY.get());
        if (baked != null && days > 0) {
            stack.set(BreadBoxes.BAKED_DAY.get(), baked + days);
        }
    }

    // --- Where bread goes stale

    /** Once a second, the bread a player carries is checked. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % CHECK_INTERVAL != 0 || staleDays() <= 0) {
            return;
        }
        checkInventory(player);
    }

    /** Checks every loaf {@code player} carries, marking new ones and turning stale ones into Stale Bread. */
    public static void checkInventory(Player player) {
        checkInventory(player, today(player.level()));
    }

    /** {@link #checkInventory(Player)} on the world's day {@code today}. */
    public static void checkInventory(Player player, int today) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack replacement = checked(inventory.getItem(slot), today);
            if (replacement != null) {
                inventory.setItem(slot, replacement);
            }
        }
    }

    /** When a player opens a chest (or any container), the bread in it is checked. */
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || staleDays() <= 0) {
            return;
        }
        checkMenu(event.getContainer(), player);
    }

    /** Checks the bread in the slots of {@code menu} that aren't the player's own, where the slot would take what it becomes. */
    public static void checkMenu(AbstractContainerMenu menu, Player player) {
        checkMenu(menu, player, today(player.level()));
    }

    /** {@link #checkMenu(AbstractContainerMenu, Player)} on the world's day {@code today}. */
    public static void checkMenu(AbstractContainerMenu menu, Player player, int today) {
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) {
                continue;
            }
            ItemStack replacement = checked(slot.getItem(), today);
            if (replacement != null && slot.mayPickup(player) && slot.mayPlace(replacement)) {
                slot.set(replacement);
            }
        }
    }
}
