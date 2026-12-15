package io.github.reiko45.reikosfarming.basketry;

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
 * Eggs go off. Every egg ({@code #reikosfarming:eggs_go_off}, which takes in {@code c:eggs}, less
 * {@code #reikosfarming:eggs_never_go_off}) remembers the day it was laid, or the day it was first seen, and once it's
 * {@code eggFreshDays} Minecraft days old it turns into a Rotten Egg: in a player's inventory, or when a chest, barrel or other
 * container it's in is opened. In an Egg Basket the days stand still, so eggs keep there as long as you like.
 *
 * <p>Days are counted on the world's clock (a night slept through counts as one). Eggs nobody has seen yet, like eggs waiting in
 * a Nesting Box, start fresh on the day they're found. Rotten eggs don't hatch.
 */
public final class EggFreshness {
    private static final long DAY = 24000L;
    /** How often a player's inventory is checked, in ticks. */
    private static final int CHECK_INTERVAL = 20;

    private EggFreshness() {
    }

    /** How many days an egg keeps; 0 when eggs never go off. */
    public static int freshDays() {
        return Config.SPEC.isLoaded() ? Config.EGG_FRESH_DAYS.get() : Config.EGG_FRESH_DAYS.getDefault();
    }

    /** The world's day: how many sunrises it's seen. */
    public static int today(Level level) {
        return (int) Math.floorDiv(level.getDayTime(), DAY);
    }

    /** Whether {@code stack} is an egg that goes off (and the config has eggs go off at all). */
    public static boolean goesOff(ItemStack stack) {
        return !stack.isEmpty() && freshDays() > 0 && stack.is(Basketry.EGGS_GO_OFF) && !stack.is(Basketry.EGGS_NEVER_GO_OFF)
                && !stack.is(Basketry.ROTTEN_EGG.get());
    }

    /** How many days old {@code stack} is on {@code today}, or -1 if it isn't marked. */
    public static int age(ItemStack stack, int today) {
        Integer laid = stack.get(Basketry.LAID_DAY.get());
        return laid == null ? -1 : Math.max(0, today - laid);
    }

    /** Whether {@code stack} is old enough on {@code today} to have gone off. */
    public static boolean isOff(ItemStack stack, int today) {
        int age = age(stack, today);
        return goesOff(stack) && age >= 0 && age >= freshDays();
    }

    /**
     * What {@code stack} should become on {@code today}: Rotten Eggs if it has gone off, itself marked with today if it's an egg
     * that isn't marked yet (or was marked in a future the clock has been turned back from), or null if it's fine as it is.
     */
    @Nullable
    public static ItemStack checked(ItemStack stack, int today) {
        if (!goesOff(stack)) {
            return null;
        }
        Integer laid = stack.get(Basketry.LAID_DAY.get());
        if (laid == null || laid > today) {
            ItemStack marked = stack.copy();
            marked.set(Basketry.LAID_DAY.get(), today);
            return marked;
        }
        if (today - laid >= freshDays()) {
            return new ItemStack(Basketry.ROTTEN_EGG.get(), stack.getCount());
        }
        return null;
    }

    /** Ages the eggs in {@code stack} by nothing over {@code days} that have gone by: their laying day moves on with them. */
    public static void keepFresh(ItemStack stack, int days) {
        Integer laid = stack.get(Basketry.LAID_DAY.get());
        if (laid != null && days > 0) {
            stack.set(Basketry.LAID_DAY.get(), laid + days);
        }
    }

    // --- Where eggs go off

    /** Once a second, the eggs a player carries are checked. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % CHECK_INTERVAL != 0 || freshDays() <= 0) {
            return;
        }
        checkInventory(player, today(player.level()));
    }

    /** Checks every egg {@code player} carries, marking new ones and turning old ones into Rotten Eggs. */
    public static void checkInventory(Player player, int today) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack replacement = checked(inventory.getItem(slot), today);
            if (replacement != null) {
                inventory.setItem(slot, replacement);
            }
        }
    }

    /** When a player opens a chest (or any container), the eggs in it are checked. */
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || freshDays() <= 0) {
            return;
        }
        checkMenu(event.getContainer(), player, today(player.level()));
    }

    /** Checks the eggs in the slots of {@code menu} that aren't the player's own, where the slot would take what it becomes. */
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
