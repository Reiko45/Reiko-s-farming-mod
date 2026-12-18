package io.github.reiko45.reikosfarming.dairy;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Milking goats. A bucket on a grown goat gives a Goat Milk Bucket instead of vanilla's milk. Once
 * milked, a goat needs to graze before it has milk again: one Animal Feed, from a Feeding Trough
 * nearby or by hand, fills it up at once. Left alone it fills up again by itself after
 * {@code goatMilkRefillTime} ticks (five minutes by default; 0 lets goats be milked any time, like
 * cows). A sick goat gives none, and a happy one silver or gold quality milk (see {@link AnimalCare}).
 */
public final class GoatMilking {
    private GoatMilking() {
    }

    /** Runs before the goat's own interaction, so the bucket fills with goat milk instead of milk. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BUCKET) || !(event.getTarget() instanceof Goat goat) || goat.isBaby()) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            // The client doesn't know whether the goat has milk; it swings the arm and the server decides.
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (AnimalCare.refusesMilk(goat)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", goat.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasMilk(goat)) {
            String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilMilk(goat)),
                    goat.level().tickRateManager().tickrate());
            player.displayClientMessage(Component.translatable("entity.reikosfarming.goat.no_milk", wait), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        // Played for everyone, the player too: the client left the interaction to the server.
        goat.level().playSound(null, goat, goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_MILK : SoundEvents.GOAT_MILK,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        ItemStack milk = AnimalCare.milkFrom(goat, new ItemStack(Dairy.GOAT_MILK_BUCKET.get()));
        FarmLedger.recordGoods(goat, player, milk);
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, milk));
        goat.gameEvent(GameEvent.ENTITY_INTERACT, player);
        milk(goat);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Whether {@code goat} has milk to give. */
    public static boolean hasMilk(Goat goat) {
        return Config.GOAT_MILK_REFILL_TIME.get() <= 0 || ticksUntilMilk(goat) <= 0;
    }

    /** Ticks until a milked goat has milk again by itself, or 0 if it has some now. */
    public static long ticksUntilMilk(Goat goat) {
        long back = goat.getData(Dairy.GOAT_MILK_BACK);
        return back == 0L ? 0L : Math.max(0L, back - goat.level().getGameTime());
    }

    /**
     * Marks {@code goat} as milked: it has no milk until it grazes, or for {@code goatMilkRefillTime} ticks (half as long for
     * a Saanen).
     */
    public static void milk(Goat goat) {
        int refill = io.github.reiko45.reikosfarming.breed.Breeds.milkRestTime(goat, Config.GOAT_MILK_REFILL_TIME.get());
        if (refill > 0) {
            goat.setData(Dairy.GOAT_MILK_BACK, goat.level().getGameTime() + refill);
        }
    }

    /** Gives a milked goat its milk back, as grazing does. */
    public static void refill(Goat goat) {
        goat.removeData(Dairy.GOAT_MILK_BACK);
    }
}
