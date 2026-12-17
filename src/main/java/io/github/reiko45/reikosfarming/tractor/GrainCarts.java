package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Grain Cart for the Farm Tractor (see {@link GrainCartEntity}): its item, entity and screen, and what goes in its bin. It
 * hitches, parks and is picked up the way a Farm Trailer is (see {@link FarmTrailers}).
 */
public final class GrainCarts {
    /** What may go in a Grain Cart's bin: loose crops, grain and seeds. */
    public static final TagKey<Item> LOADS = ItemTags.create(ReikosFarming.id("grain_cart_loads"));

    public static final DeferredItem<GrainCartItem> ITEM = ModRegistries.ITEMS.register("grain_cart",
            () -> new GrainCartItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<GrainCartEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("grain_cart", () -> EntityType.Builder.<GrainCartEntity>of(GrainCartEntity::new, MobCategory.MISC)
                    .sized(2.25F, 2.5F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("grain_cart"));

    public static final DeferredHolder<MenuType<?>, MenuType<GrainCartMenu>> MENU = ModRegistries.MENU_TYPES.register("grain_cart",
            () -> IMenuTypeExtension.create(GrainCartMenu::new));

    private GrainCarts() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(GrainCarts::registerCapabilities);
    }

    /** Hoppers under a cart empty it, hoppers into it, augers and belts fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (cart, context) -> cart.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (cart, side) -> cart.itemHandler());
    }
}
