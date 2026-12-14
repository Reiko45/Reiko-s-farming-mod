package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Sprayer Boom for the Farm Tractor (see {@link SprayerBoomEntity}): its item, its entity, and the tank it keeps on its
 * item when it comes off.
 */
public final class SprayerBooms {
    public static final DeferredItem<SprayerBoomItem> ITEM = ModRegistries.ITEMS.register("sprayer_boom",
            () -> new SprayerBoomItem(new Item.Properties().stacksTo(1), SprayerBooms.ENTITY));

    // Just the tank in the middle, like the other attachments are narrower than they're drawn, so the long boom never gets in
    // the way of clicking the tractor or anything else.
    public static final DeferredHolder<EntityType<?>, EntityType<SprayerBoomEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("sprayer_boom",
            () -> EntityType.Builder.<SprayerBoomEntity>of(SprayerBoomEntity::new, MobCategory.MISC)
                    .sized(1.25F, 1.3F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("sprayer_boom"));

    /** What's in the tank of a Sprayer Boom that came off its tractor. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SprayTank>> SPRAY_TANK =
            ModRegistries.DATA_COMPONENTS.registerComponentType("spray_tank",
                    builder -> builder.persistent(SprayTank.CODEC).networkSynchronized(SprayTank.STREAM_CODEC));

    private SprayerBooms() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SprayerBooms::registerCapabilities);
    }

    /** Lets other mods' pumps and pipes fill the boom's tank with water or Compost Tea, as buckets do. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.FluidHandler.ENTITY, ENTITY.get(), (boom, context) -> boom.fluidHandler());
    }
}
