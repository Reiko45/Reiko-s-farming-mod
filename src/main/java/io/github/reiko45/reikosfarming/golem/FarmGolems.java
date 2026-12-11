package io.github.reiko45.reikosfarming.golem;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Golem (see {@link FarmGolemEntity}): a helper made of a hay bale and a pumpkin that walks the rows of the
 * field round its home, harvests and replants what's ripe, and carries the harvest to a chest by its home.
 */
public final class FarmGolems {
    public static final DeferredItem<FarmGolemItem> ITEM = ModRegistries.ITEMS.register("farm_golem",
            () -> new FarmGolemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<FarmGolemEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("farm_golem", () -> EntityType.Builder.of(FarmGolemEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.5F)
                    .eyeHeight(1.2F)
                    .clientTrackingRange(10)
                    .build("farm_golem"));

    private FarmGolems() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), FarmGolemEntity.createAttributes().build()));
    }
}
