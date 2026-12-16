package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The tractor's Hedge Cutter ({@link HedgeCutterEntity}): a flail on an arm that trims hedgerows and field edges beside it. */
public final class HedgeCutters {
    public static final DeferredItem<HedgeCutterItem> HEDGE_CUTTER = ModRegistries.ITEMS.register("hedge_cutter",
            () -> new HedgeCutterItem(new Item.Properties().stacksTo(1), HedgeCutters.ENTITY));

    // Narrower than it's drawn, like the other attachments, so it doesn't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<HedgeCutterEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register(
            "hedge_cutter", () -> EntityType.Builder.<HedgeCutterEntity>of(HedgeCutterEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("hedge_cutter"));

    private HedgeCutters() {
    }

    /** Called from {@link io.github.reiko45.reikosfarming.clippings.Clippings#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
