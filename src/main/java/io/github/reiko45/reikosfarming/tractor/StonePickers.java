package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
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

/** The tractor's Stone Picker ({@link StonePickerEntity}): it picks the field stones off new ground into its bin. */
public final class StonePickers {
    public static final DeferredItem<WideAttachmentItem> STONE_PICKER = ModRegistries.ITEMS.register("stone_picker",
            () -> new WideAttachmentItem(new Item.Properties().stacksTo(1), StonePickers.ENTITY,
                    (int) Math.round(AttachmentEntity.WINGED_HALF_WIDTH * 2.0) + 1));

    // Narrower than it's drawn, like the other attachments, so it doesn't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<StonePickerEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register(
            "stone_picker", () -> EntityType.Builder.<StonePickerEntity>of(StonePickerEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.0F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("stone_picker"));

    /** The picker's stone bin: two rows of slots that stones only come out of. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU =
            ModRegistries.MENU_TYPES.register("stone_picker", () -> new MenuType<ChestMenu>((id, inventory) ->
                    new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(StonePickerEntity.ROWS * 9), StonePickerEntity.ROWS,
                            stack -> false),
                    FeatureFlags.DEFAULT_FLAGS));

    private StonePickers() {
    }

    private static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link io.github.reiko45.reikosfarming.fieldstone.FieldStones#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
