package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Rotary Tiller for the Farm Tractor (see {@link RotaryTillerEntity}): its item, its entity, its compost hopper's menu,
 * and the compost it keeps on its item when it comes off.
 */
public final class RotaryTillers {
    public static final DeferredItem<RotaryTillerItem> ITEM = ModRegistries.ITEMS.register("rotary_tiller",
            () -> new RotaryTillerItem(new Item.Properties().stacksTo(1), RotaryTillers.ENTITY));

    // Narrower than it's drawn, like the other attachments, so its wide hood never gets in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<RotaryTillerEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("rotary_tiller",
            () -> EntityType.Builder.<RotaryTillerEntity>of(RotaryTillerEntity::new, MobCategory.MISC)
                    .sized(2.2F, 1.2F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("rotary_tiller"));

    /** The compost hopper: one row of nine slots that only take what the tiller mixes in. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU = ModRegistries.MENU_TYPES.register("rotary_tiller",
            () -> new MenuType<ChestMenu>((id, inventory) -> new AttachmentMenu(menuType(), id, inventory,
                    new SimpleContainer(RotaryTillerEntity.ROWS * 9), RotaryTillerEntity.ROWS, TillerCompost::isCompost),
                    FeatureFlags.DEFAULT_FLAGS));

    /** The compost a tiller that came off its tractor had taken out of its hopper and not yet mixed in. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TillerLoad>> LOAD =
            ModRegistries.DATA_COMPONENTS.registerComponentType("tiller_load",
                    builder -> builder.persistent(TillerLoad.CODEC).networkSynchronized(TillerLoad.STREAM_CODEC));

    private RotaryTillers() {
    }

    private static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
