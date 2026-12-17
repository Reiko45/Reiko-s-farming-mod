package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.trailer.TrailerEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Hitching an attachment (plow, seeder or harvester) to a Farm Tractor, lowering and raising it from the seat, and making
 * room for a trailer.
 */
public final class AttachmentHitching {
    private AttachmentHitching() {
    }

    /** Right-clicking a Farm Tractor with an attachment hitches it to the tow ball. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof AttachmentItem) || !(event.getTarget() instanceof CarEntity car)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch(car, event.getEntity(), stack);
        }
    }

    /** Hitches the attachment in {@code stack} to {@code car}, if it's a Farm Tractor with its tow ball free. */
    public static boolean hitch(CarEntity car, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof AttachmentItem item)) {
            return false;
        }
        Component name = stack.getItem().getName(stack);
        AttachmentEntity already = AttachmentEntity.of(car);
        Component refusal = null;
        if (!AttachmentEntity.isTractor(car)) {
            refusal = Component.translatable("attachment.reikosfarming.not_a_tractor", name);
        } else if (!car.canBeUsedBy(player)) {
            refusal = Component.translatable("attachment.reikosfarming.locked");
        } else if (car.trailer() != null) {
            refusal = Component.translatable("attachment.reikosfarming.trailer_on", name);
        } else if (already != null) {
            refusal = Component.translatable("attachment.reikosfarming.already", already.getName());
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        Level level = car.level();
        AttachmentEntity attachment = item.create(level);
        attachment.hitchTo(car);
        attachment.loadFromItem(stack);
        level.addFreshEntity(attachment);
        stack.consume(1, player);
        level.playSound(null, attachment.getX(), attachment.getY(), attachment.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        String hitched = attachment instanceof StorageAttachmentEntity ? "attachment.reikosfarming.hitched_storage" : "attachment.reikosfarming.hitched";
        player.displayClientMessage(Component.translatable(hitched, attachment.getName(), Component.keybind(AttachmentControls.KEY_NAME)), true);
        return true;
    }

    /**
     * The driver's key: lowers or raises whatever's hitched to the tractor they're driving, or with nothing on its tow
     * ball but a Farm Trailer, unhitches that.
     */
    public static void toggleFromSeat(Player player) {
        if (io.github.reiko45.reikosfarming.plough.HorseImplements.toggleFromSaddle(player)) {
            return; // in the saddle of a horse at the plough, harrow or seeder, the key sets it to work or raises it
        }
        if (!(player.getVehicle() instanceof CarEntity car) || !AttachmentEntity.isTractor(car) || car.getControllingPassenger() != player) {
            return;
        }
        AttachmentEntity attachment = AttachmentEntity.of(car);
        if (attachment == null) {
            // Nothing to lower: the key unhitches a Farm Trailer instead, if one's on the ball.
            if (!FarmTrailers.unhitchFromSeat(car, player)) {
                player.displayClientMessage(Component.translatable("attachment.reikosfarming.none"), true);
            }
            return;
        }
        attachment.toggle(player);
    }

    /**
     * A trailer hitched to a tractor with an attachment on (both use the tow ball) takes the attachment's place: it comes
     * off, into the driver's inventory if there's room.
     */
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isMounting() || event.getLevel().isClientSide
                || !(event.getEntityMounting() instanceof TrailerEntity trailer) || !(event.getEntityBeingMounted() instanceof CarEntity car)
                || !AttachmentEntity.isTractor(car) || !car.carType().canTow(trailer.trailerType()) || car.trailer() != null) {
            return;
        }
        AttachmentEntity attachment = AttachmentEntity.of(car);
        if (attachment == null) {
            return;
        }
        Player driver = car.getControllingPassenger() instanceof Player player ? player : null;
        Component name = attachment.getName();
        attachment.comeOff(driver);
        if (driver != null) {
            driver.displayClientMessage(Component.translatable("attachment.reikosfarming.trailer_bumped", name), false);
        }
    }
}
