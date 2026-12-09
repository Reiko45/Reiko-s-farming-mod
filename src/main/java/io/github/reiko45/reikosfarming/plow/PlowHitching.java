package io.github.reiko45.reikosfarming.plow;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.trailer.TrailerEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Hitching a plow to a Farm Tractor, raising and lowering it from the seat, and making room for a trailer. */
public final class PlowHitching {
    private PlowHitching() {
    }

    /** Right-clicking a Farm Tractor with a plow hitches it to the tow ball. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModRegistries.PLOW.get()) || !(event.getTarget() instanceof CarEntity car)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch(car, event.getEntity(), stack);
        }
    }

    /** Hitches a plow from {@code stack} to {@code car}, if it's a Farm Tractor with its tow ball free. */
    public static boolean hitch(CarEntity car, Player player, ItemStack stack) {
        Component refusal = null;
        if (!PlowEntity.isTractor(car)) {
            refusal = Component.translatable("plow.reikosfarming.not_a_tractor");
        } else if (!car.canBeUsedBy(player)) {
            refusal = Component.translatable("plow.reikosfarming.locked");
        } else if (car.trailer() != null) {
            refusal = Component.translatable("plow.reikosfarming.trailer_on");
        } else if (PlowEntity.of(car) != null) {
            refusal = Component.translatable("plow.reikosfarming.already");
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        Level level = car.level();
        PlowEntity plow = PlowEntity.on(level, car);
        level.addFreshEntity(plow);
        stack.consume(1, player);
        level.playSound(null, plow.getX(), plow.getY(), plow.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("plow.reikosfarming.hitched", Component.keybind(PlowControls.KEY_NAME)), true);
        return true;
    }

    /** The driver's key: lowers or raises the plow on the tractor they're driving. */
    public static void toggleFromSeat(Player player) {
        if (!(player.getVehicle() instanceof CarEntity car) || !PlowEntity.isTractor(car) || car.getControllingPassenger() != player) {
            return;
        }
        PlowEntity plow = PlowEntity.of(car);
        if (plow == null) {
            player.displayClientMessage(Component.translatable("plow.reikosfarming.no_plow"), true);
            return;
        }
        plow.toggle(player);
    }

    /**
     * A trailer hitched to a tractor with a plow on (both use the tow ball) takes the plow's place: the plow comes off,
     * into the driver's inventory if there's room.
     */
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isMounting() || event.getLevel().isClientSide
                || !(event.getEntityMounting() instanceof TrailerEntity trailer) || !(event.getEntityBeingMounted() instanceof CarEntity car)
                || !PlowEntity.isTractor(car) || !car.carType().canTow(trailer.trailerType()) || car.trailer() != null) {
            return;
        }
        PlowEntity plow = PlowEntity.of(car);
        if (plow == null) {
            return;
        }
        Player driver = car.getControllingPassenger() instanceof Player player ? player : null;
        plow.comeOff(driver);
        if (driver != null) {
            driver.displayClientMessage(Component.translatable("plow.reikosfarming.trailer_bumped"), false);
        }
    }
}
