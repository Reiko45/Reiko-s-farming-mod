package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.grain.GrainSackItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The grain combine for the Farm Tractor ({@link CombineEntity}): it cuts ripe grain, threshes it, and bags the grain in Grain
 * Sacks ({@link GrainSackItem}), keeping each quality in a sack of its own.
 */
public final class Combines {
    /** Grain crops the combine harvests (and replants) when they're ripe: what the Hay Baler takes, and rice and sorghum. */
    public static final TagKey<Block> COMBINE_CROPS = TagKey.create(Registries.BLOCK, ReikosFarming.id("combine_crops"));
    /** The threshed grain that goes into Grain Sacks: wheat, rye, barley, oats, spelt, rice and sorghum. */
    public static final TagKey<Item> SACK_GRAINS = ItemTags.create(ReikosFarming.id("sack_grains"));

    public static final DeferredItem<CombineItem> COMBINE = ModRegistries.ITEMS.register("combine",
            () -> new CombineItem(new Item.Properties().stacksTo(1), Combines.ENTITY));
    /** A burlap sack for threshed grain: {@value GrainSackItem#STACKS} stacks of one grain, of one quality. */
    public static final DeferredItem<GrainSackItem> GRAIN_SACK = ModRegistries.ITEMS.register("grain_sack",
            () -> new GrainSackItem(new Item.Properties().stacksTo(16)));

    /** The combine and its sacks, in the creative tab right after the Hay Baler. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(COMBINE, GRAIN_SACK);

    // Narrower than it's drawn, like the other attachments, so it doesn't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<CombineEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("combine",
            () -> EntityType.Builder.<CombineEntity>of(CombineEntity::new, MobCategory.MISC)
                    .sized(2.4F, 1.6F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("combine"));

    /** The combine's bagging platform: two rows of slots for its Grain Sacks, full and empty. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU =
            ModRegistries.MENU_TYPES.register("combine", () -> new MenuType<ChestMenu>((id, inventory) ->
                    new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(CombineEntity.ROWS * 9), CombineEntity.ROWS,
                            CombineEntity::takes),
                    FeatureFlags.DEFAULT_FLAGS));

    private Combines() {
    }

    private static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
