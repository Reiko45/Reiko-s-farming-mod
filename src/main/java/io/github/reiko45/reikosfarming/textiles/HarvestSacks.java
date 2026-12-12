package io.github.reiko45.reikosfarming.textiles;

import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/** Produce a player picks up goes into an open Harvest Sack they carry, before their inventory. */
public final class HarvestSacks {
    private HarvestSacks() {
    }

    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        Player player = event.getPlayer();
        ItemEntity entity = event.getItemEntity();
        if (player.level().isClientSide() || player.isSpectator() || entity.hasPickUpDelay()
                || entity.getTarget() != null && !entity.getTarget().equals(player.getUUID())) {
            return;
        }
        int picked = intoSacks(player, entity.getItem());
        if (picked <= 0) {
            return;
        }
        // Like vanilla: the item entity's own stack shrinks, and the pickup is shown and counted.
        Item item = entity.getItem().getItem();
        player.take(entity, picked);
        player.awardStat(Stats.ITEM_PICKED_UP.get(item), picked);
        if (entity.getItem().isEmpty()) {
            entity.discard();
            player.onItemPickup(entity);
            event.setCanPickup(TriState.FALSE);
        }
        // Whatever didn't fit is picked up into the inventory as usual.
    }

    /** Puts as much of {@code produce} as fits into the open sacks {@code player} carries, shrinking it. Returns how many. */
    public static int intoSacks(Player player, ItemStack produce) {
        if (!HarvestSackItem.canHold(produce)) {
            return 0;
        }
        int picked = 0;
        ItemStack sack;
        while (!produce.isEmpty() && (sack = HarvestSackItem.openSackFor(player, produce)) != null) {
            int moved = HarvestSackItem.add(sack, produce);
            if (moved <= 0) {
                break;
            }
            produce.shrink(moved);
            picked += moved;
        }
        return picked;
    }
}
