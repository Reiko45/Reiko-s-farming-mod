package io.github.reiko45.reikosfarming.drill;

import io.github.reiko45.reikosfarming.cart.PushCartItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The Seed Drill (see {@link SeedDrillEntity}): its item and entity. */
public final class SeedDrills {
    public static final DeferredItem<PushCartItem> ITEM = ModRegistries.ITEMS.register("seed_drill",
            () -> new PushCartItem(new Item.Properties().stacksTo(1), SeedDrills.ENTITY));

    public static final DeferredHolder<EntityType<?>, EntityType<SeedDrillEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("seed_drill", () -> EntityType.Builder.<SeedDrillEntity>of(SeedDrillEntity::new, MobCategory.MISC)
                    .sized(2.6F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("seed_drill"));

    private SeedDrills() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SeedDrills::registerCapabilities);
    }

    /** Lets a hopper pointing into a drill fill its seed box, and other mods' pipes fill or empty it. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (drill, context) -> drill.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (drill, side) -> drill.itemHandler());
    }
}
