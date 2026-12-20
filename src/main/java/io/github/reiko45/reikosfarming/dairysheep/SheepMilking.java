package io.github.reiko45.reikosfarming.dairysheep;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Milking dairy sheep. A bucket on a grown East Friesian, Lacaune or Awassi gives a Sheep Milk Bucket; no other sheep gives milk
 * (a bucket on one just says so). Once milked, a ewe needs a graze before she has milk again: grass she eats, or one Animal Feed
 * from a Feeding Trough nearby or by hand, fills her up at once. Left alone she fills up by herself after {@code
 * sheepMilkRefillTime} ticks (five minutes by default, half that for an East Friesian; 0 lets her be milked any time). A sick ewe
 * gives none, and a happy one silver or gold quality milk (a Lacaune's a step richer again, see {@link AnimalCare}).
 */
public final class SheepMilking {
    private SheepMilking() {
    }

    /** Whether {@code entity} is a dairy sheep, which gives milk. */
    public static boolean isDairy(Entity entity) {
        return entity instanceof Sheep && Breeds.isDairySheep(Breeds.breed(entity));
    }

    private static int refillTime() {
        return Config.SPEC.isLoaded() ? Config.SHEEP_MILK_REFILL_TIME.get() : Config.SHEEP_MILK_REFILL_TIME.getDefault();
    }

    /** Runs before the sheep's own interaction: a bucket milks a dairy sheep, and tells you another kind gives no milk. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BUCKET) || !(event.getTarget() instanceof Sheep sheep) || sheep.isBaby()) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getEntity();
        if (!isDairy(sheep)) {
            if (!event.getLevel().isClientSide()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.sheep.not_dairy", Breeds.displayName(sheep)), true);
            }
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (event.getLevel().isClientSide()) {
            // The client doesn't know whether she has milk; it swings the arm and the server decides.
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (AnimalCare.refusesMilk(sheep)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", sheep.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasMilk(sheep)) {
            String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilMilk(sheep)),
                    sheep.level().tickRateManager().tickrate());
            player.displayClientMessage(Component.translatable("entity.reikosfarming.sheep.no_milk", wait), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        // Played for everyone, the player too: the client left the interaction to the server.
        sheep.level().playSound(null, sheep, SoundEvents.COW_MILK, SoundSource.PLAYERS, 1.0F, 1.3F);
        ItemStack milk = AnimalCare.milkFrom(sheep, new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get()));
        FarmLedger.recordGoods(sheep, player, milk);
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, milk));
        sheep.gameEvent(GameEvent.ENTITY_INTERACT, player);
        milk(sheep);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Whether {@code sheep} has milk to give: a dairy sheep whose milk is back. */
    public static boolean hasMilk(Sheep sheep) {
        return isDairy(sheep) && (refillTime() <= 0 || ticksUntilMilk(sheep) <= 0);
    }

    /** Ticks until a milked ewe has milk again by herself, or 0 if she has some now. */
    public static long ticksUntilMilk(Sheep sheep) {
        long back = sheep.getData(DairySheep.MILK_BACK);
        return back == 0L ? 0L : Math.max(0L, back - sheep.level().getGameTime());
    }

    /** Whether a graze would give {@code sheep} her milk back. */
    public static boolean needsGrazing(Sheep sheep) {
        return isDairy(sheep) && !hasMilk(sheep);
    }

    /**
     * Marks {@code sheep} as milked: she has no milk until she grazes, or for {@code sheepMilkRefillTime} ticks (half as long for
     * an East Friesian).
     */
    public static void milk(Sheep sheep) {
        int refill = Breeds.milkRestTime(sheep, refillTime());
        if (refill > 0) {
            sheep.setData(DairySheep.MILK_BACK, sheep.level().getGameTime() + refill);
        }
    }

    /** Gives a milked ewe her milk back, as grazing does. */
    public static void refill(Sheep sheep) {
        sheep.removeData(DairySheep.MILK_BACK);
    }
}
