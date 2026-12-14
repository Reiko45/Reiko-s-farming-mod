package io.github.reiko45.reikosfarming.florist;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Giving a villager a bouquet. They're delighted (hearts), and remember it: a little good gossip about you for each flower
 * ({@value #GOSSIP_PER_FLOWER} each, so a full bouquet gives nearly all a villager keeps), and for a lovely bouquet, five or more
 * flowers of three or more kinds, a lasting good word too. Better gossip means cheaper trades, with them and with anyone they
 * gossip to. Each villager takes one bouquet a day; a second the same day they shake their head at.
 */
public final class Bouquets {
    /** Minor good gossip for each flower in a bouquet. A villager keeps up to 25. */
    public static final int GOSSIP_PER_FLOWER = 4;
    /** Flowers, and kinds of flower, a bouquet needs to be lovely, and give a lasting good word. */
    public static final int LOVELY_FLOWERS = 5;
    public static final int LOVELY_KINDS = 3;
    /**
     * Major good gossip for a lovely bouquet, which a villager never forgets (it keeps up to 20, as for curing them). Villagers
     * drop gossip under 2, so this is the least that sticks.
     */
    public static final int LOVELY_GOSSIP = 2;
    /** Where a villager remembers the day of the last bouquet they were given. */
    public static final String LAST_BOUQUET_DAY = ReikosFarming.id("last_bouquet_day").toString();

    private Bouquets() {
    }

    /** Right-clicking a villager with a bouquet gives it to them, instead of trading. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Floristry.BOUQUET.get()) || !(event.getTarget() instanceof Villager villager) || villager.isBaby()
                || villager.isSleeping() || event.getEntity().isSpectator()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel() instanceof ServerLevel level) {
            give(level, villager, event.getEntity(), stack);
        }
    }

    /** The day it is, by the clock: a new day starts every 24000 ticks of day time. */
    public static long day(Level level) {
        return level.getDayTime() / 24000L;
    }

    /** Whether {@code villager} has already had a bouquet today. */
    public static boolean hadBouquetToday(Villager villager) {
        var data = villager.getPersistentData();
        return data.contains(LAST_BOUQUET_DAY) && data.getLong(LAST_BOUQUET_DAY) == day(villager.level());
    }

    /**
     * Gives {@code villager} the bouquet {@code stack}, using it up. Returns false (and keeps the bouquet) if they've had one
     * today already.
     */
    public static boolean give(ServerLevel level, Villager villager, Player player, ItemStack stack) {
        if (hadBouquetToday(villager)) {
            villager.setUnhappyCounter(40);
            level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, villager.getVoicePitch());
            player.displayClientMessage(Component.translatable("item.reikosfarming.bouquet.already"), true);
            return false;
        }
        Arrangement arrangement = stack.getOrDefault(Floristry.ARRANGEMENT.get(), Arrangement.EMPTY);
        villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, GOSSIP_PER_FLOWER * Math.max(1, arrangement.size()));
        boolean lovely = arrangement.size() >= LOVELY_FLOWERS && arrangement.kinds() >= LOVELY_KINDS;
        if (lovely) {
            villager.getGossips().add(player.getUUID(), GossipType.MAJOR_POSITIVE, LOVELY_GOSSIP);
        }
        villager.getPersistentData().putLong(LAST_BOUQUET_DAY, day(level));
        stack.consume(1, player);
        level.broadcastEntityEvent(villager, (byte) 12); // hearts
        level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.0F, villager.getVoicePitch());
        player.displayClientMessage(Component.translatable(lovely ? "item.reikosfarming.bouquet.loved" : "item.reikosfarming.bouquet.liked"), true);
        return true;
    }
}
