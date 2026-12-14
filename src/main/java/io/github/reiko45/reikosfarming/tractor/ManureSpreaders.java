package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.BlockTags;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Manure Spreader for the Farm Tractor (see {@link ManureSpreaderEntity}): its item, its entity, its box's menu, the
 * load it keeps on its item when it comes off, and the ground it spreads on besides farmland.
 */
public final class ManureSpreaders {
    public static final DeferredItem<ManureSpreaderItem> ITEM = ModRegistries.ITEMS.register("manure_spreader",
            () -> new ManureSpreaderItem(new Item.Properties().stacksTo(1), ManureSpreaders.ENTITY));

    // The box between its wheels, like the other attachments are no wider than their middle, so the spread it throws out
    // behind never gets in the way of clicking anything.
    public static final DeferredHolder<EntityType<?>, EntityType<ManureSpreaderEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("manure_spreader",
            () -> EntityType.Builder.<ManureSpreaderEntity>of(ManureSpreaderEntity::new, MobCategory.MISC)
                    .sized(1.6F, 1.3F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("manure_spreader"));

    /** The box: three rows of nine slots that only take what the spreader spreads. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU = ModRegistries.MENU_TYPES.register("manure_spreader",
            () -> new MenuType<ChestMenu>((id, inventory) -> new AttachmentMenu(menuType(), id, inventory,
                    new SimpleContainer(ManureSpreaderEntity.ROWS * 9), ManureSpreaderEntity.ROWS, TillerCompost::isSpreadable),
                    FeatureFlags.DEFAULT_FLAGS));

    /** What a spreader that came off its tractor had on its beaters and not yet spread. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TillerLoad>> LOAD =
            ModRegistries.DATA_COMPONENTS.registerComponentType("spreader_load",
                    builder -> builder.persistent(TillerLoad.CODEC).networkSynchronized(TillerLoad.STREAM_CODEC));

    /**
     * Ground besides farmland that the spreader's Manure and Fertilizer do good on: grass, which it thickens into a meadow for
     * the Hay Baler, and bare dirt, which greens over again (a pasture the animals have grazed bare, say).
     */
    public static final TagKey<Block> PASTURE = BlockTags.create(ReikosFarming.id("spreader_pasture"));

    private ManureSpreaders() {
    }

    private static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ManureSpreaders::registerCapabilities);
    }

    /**
     * Lets a Wheelbarrow or the Front Loader tip a load into the box (both look for this on carts in
     * {@code reikosfarming:takes_loads}), and other mods' machines fill it. The box only takes what the spreader spreads.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (spreader, context) -> new InvWrapper(spreader.storage()));
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (spreader, side) -> new InvWrapper(spreader.storage()));
    }
}
