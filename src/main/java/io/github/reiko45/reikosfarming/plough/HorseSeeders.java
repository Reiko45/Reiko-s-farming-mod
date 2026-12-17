package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Horse Seeder (see {@link HorseSeederEntity}): a grain drill a horse pulls, sowing rows from its seed box. Its item, entity
 * and seed box screen, and the config.
 */
public final class HorseSeeders {
    public static final DeferredItem<HorseImplementItem> ITEM = ModRegistries.ITEMS.register("horse_seeder",
            () -> new HorseImplementItem(new Item.Properties().stacksTo(1), HorseSeeders.ENTITY));

    public static final DeferredHolder<EntityType<?>, EntityType<HorseSeederEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("horse_seeder", () -> EntityType.Builder.<HorseSeederEntity>of(HorseSeederEntity::new, MobCategory.MISC)
                    .sized(2.8F, 1.4F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("horse_seeder"));

    /** Its seed box, in the vanilla chest screen: two rows of slots that only take seeds. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU =
            ModRegistries.MENU_TYPES.register("horse_seeder", () -> new MenuType<ChestMenu>((id, inventory) ->
                    new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(HorseSeederEntity.ROWS * 9), HorseSeederEntity.ROWS,
                            HorseSeederEntity::canSow),
                    FeatureFlags.DEFAULT_FLAGS));

    private HorseSeeders() {
    }

    static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link HorsePloughs#register}, so the entries above are added in time. */
    static void register(IEventBus modEventBus) {
        modEventBus.addListener(HorseSeeders::registerCapabilities);
    }

    /** Lets a hopper pointing into a seeder fill its seed box, and other mods' pipes fill or empty it. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (seeder, context) -> seeder.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (seeder, side) -> seeder.itemHandler());
    }

    // ---- config

    /** How many rows it sows at once. */
    public static int width() {
        return Config.SPEC.isLoaded() ? Config.HORSE_SEEDER_WIDTH.get() : Config.HORSE_SEEDER_WIDTH.getDefault();
    }

    /** How much slower an animal walks with the seeder's coulters down. */
    public static double drag() {
        return Config.SPEC.isLoaded() ? Config.HORSE_SEEDER_DRAG.get() : Config.HORSE_SEEDER_DRAG.getDefault();
    }
}
