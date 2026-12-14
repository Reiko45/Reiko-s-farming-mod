package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Snow Plow for the Farm Tractor (see {@link SnowPlowEntity}): its item and entity, and what it clears. It's worked from
 * the seat with the same key as the {@link FrontLoaders Front Loader}, the other tool on the tractor's front: a tractor
 * takes one or the other.
 */
public final class SnowPlows {
    /** What the blade pushes aside: fallen snow (layers of it) and powder snow. Not snow blocks, which players build with. */
    public static final TagKey<Block> CLEARS = TagKey.create(Registries.BLOCK, ReikosFarming.id("snow_plow_clears"));

    public static final DeferredItem<TractorUpgradeItem> ITEM = ModRegistries.ITEMS.register("snow_plow",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), SnowPlows.ENTITY));

    // The middle of the blade only, like the Front Loader's bucket, so its hitbox never meets a Front Tank's.
    public static final DeferredHolder<EntityType<?>, EntityType<SnowPlowEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("snow_plow", () -> EntityType.Builder.<SnowPlowEntity>of(SnowPlowEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("snow_plow"));

    private SnowPlows() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
