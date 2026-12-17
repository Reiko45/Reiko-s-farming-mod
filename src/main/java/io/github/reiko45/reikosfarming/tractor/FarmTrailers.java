package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.trailer.TrailerEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Trailer for the Farm Tractor from Reiko's Car Mod (see {@link FarmTrailerEntity}): its item and entity, and
 * hitching it to a tractor.
 */
public final class FarmTrailers {
    public static final DeferredItem<FarmTrailerItem> ITEM = ModRegistries.ITEMS.register("farm_trailer",
            () -> new FarmTrailerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<FarmTrailerEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("farm_trailer", () -> EntityType.Builder.<FarmTrailerEntity>of(FarmTrailerEntity::new, MobCategory.MISC)
                    .sized(1.75F, 1.4F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("farm_trailer"));

    private FarmTrailers() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FarmTrailers::registerCapabilities);
    }

    /** Lets hoppers under a trailer empty it, hoppers into it fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (trailer, context) -> trailer.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (trailer, side) -> trailer.itemHandler());
    }

    /** Right-clicking a Farm Tractor with a Farm Trailer hitches it on. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof FarmTrailerItem) || !(event.getTarget() instanceof CarEntity car)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch(car, event.getEntity(), stack);
        }
    }

    /**
     * Hitches the trailer (or Grain Cart) in {@code stack} to {@code car}, if it's a Farm Tractor without a trailer: behind
     * whatever's on its tow ball, or on the ball itself.
     */
    public static boolean hitch(CarEntity car, Player player, ItemStack stack) {
        Component name = stack.getHoverName();
        Component refusal = null;
        FarmTrailerEntity already = TractorPartEntity.isTractor(car) ? FarmTrailerEntity.of(car) : null;
        if (!TractorPartEntity.isTractor(car)) {
            refusal = Component.translatable("attachment.reikosfarming.not_a_tractor", name);
        } else if (!car.canBeUsedBy(player)) {
            refusal = Component.translatable("attachment.reikosfarming.locked");
        } else if (car.trailer() != null) {
            refusal = Component.translatable("attachment.reikosfarming.trailer_on", name);
        } else if (already != null) {
            refusal = Component.translatable("trailer.reikosfarming.already", already.getName());
        }
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        Level level = car.level();
        EntityType<? extends FarmTrailerEntity> type = stack.getItem() instanceof FarmTrailerItem item ? item.entityType() : ENTITY.get();
        FarmTrailerEntity trailer = type.create(level);
        if (trailer == null) {
            return false;
        }
        trailer.hitchTo(car);
        trailer.loadFromItem(stack);
        level.addFreshEntity(trailer);
        stack.consume(1, player);
        level.playSound(null, trailer.getX(), trailer.getY(), trailer.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("trailer.reikosfarming.hitched", trailer.getName()), true);
        return true;
    }

    /**
     * The driver's key, with nothing on the tow ball to lower: unhitches the Farm Trailer, if there is one, and leaves it
     * parked. Returns false if there isn't one.
     */
    public static boolean unhitchFromSeat(CarEntity tractor, Player driver) {
        FarmTrailerEntity trailer = FarmTrailerEntity.of(tractor);
        if (trailer == null) {
            return false;
        }
        trailer.unhitch();
        driver.displayClientMessage(Component.translatable("trailer.reikosfarming.unhitched", trailer.getName()), true);
        return true;
    }

    /**
     * One of the car mod's own trailers hitched to a tractor towing a Farm Trailer takes the tow ball: the Farm Trailer
     * is unhitched and left parked.
     */
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isMounting() || event.getLevel().isClientSide
                || !(event.getEntityMounting() instanceof TrailerEntity carTrailer) || !(event.getEntityBeingMounted() instanceof CarEntity car)
                || !TractorPartEntity.isTractor(car) || !car.carType().canTow(carTrailer.trailerType()) || car.trailer() != null) {
            return;
        }
        FarmTrailerEntity trailer = FarmTrailerEntity.of(car);
        if (trailer == null) {
            return;
        }
        trailer.unhitch();
        if (car.getControllingPassenger() instanceof Player driver) {
            driver.displayClientMessage(Component.translatable("trailer.reikosfarming.bumped", trailer.getName()), false);
        }
    }
}
