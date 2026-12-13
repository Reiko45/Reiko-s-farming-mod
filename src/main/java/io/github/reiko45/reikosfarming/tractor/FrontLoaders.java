package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Front Loader for the Farm Tractor (see {@link FrontLoaderEntity}): its item, entity and bucket screen, what it scoops,
 * and the driver's key that works it ({@code B} unless they change it), sent from the client as a {@link UseLoader} message.
 */
public final class FrontLoaders {
    /** The key's name in the Controls screen, and in messages that show which key it's bound to. */
    public static final String KEY_NAME = "key.reikosfarming.front_loader";

    /** What the bucket scoops up: loose ground (dirt, gravel, sand, clay, mud, snow) and hay bales. */
    public static final TagKey<Block> SCOOPS = TagKey.create(Registries.BLOCK, ReikosFarming.id("loader_scoops"));
    /** What goes in the bucket as plain dirt, as a shovel would dig it: grass, podzol, mycelium, paths and farmland. */
    public static final TagKey<Block> SCOOPS_AS_DIRT = TagKey.create(Registries.BLOCK, ReikosFarming.id("loader_scoops_as_dirt"));

    public static final DeferredItem<TractorUpgradeItem> ITEM = ModRegistries.ITEMS.register("front_loader",
            () -> new TractorUpgradeItem(new Item.Properties().stacksTo(1), FrontLoaders.ENTITY));

    // The bucket's middle only, so its hitbox never meets a Front Tank's, whichever way the tractor faces.
    public static final DeferredHolder<EntityType<?>, EntityType<FrontLoaderEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("front_loader", () -> EntityType.Builder.<FrontLoaderEntity>of(FrontLoaderEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.9F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("front_loader"));

    /** The bucket, opened by hand: one row of nine slots that things only come out of. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> MENU = ModRegistries.MENU_TYPES.register("front_loader",
            () -> new MenuType<ChestMenu>((id, inventory) -> new AttachmentMenu(menuType(), id, inventory, new SimpleContainer(9), 1, stack -> false),
                    FeatureFlags.DEFAULT_FLAGS));

    private FrontLoaders() {
    }

    private static MenuType<ChestMenu> menuType() {
        return MENU.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FrontLoaders::registerPayloads);
    }

    /** "Work the Front Loader on the tractor I'm driving." */
    public record UseLoader() implements CustomPacketPayload {
        public static final Type<UseLoader> TYPE = new Type<>(ReikosFarming.id("use_front_loader"));
        public static final StreamCodec<FriendlyByteBuf, UseLoader> STREAM_CODEC = StreamCodec.unit(new UseLoader());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(UseLoader.TYPE, UseLoader.STREAM_CODEC,
                (payload, context) -> FrontLoaderEntity.useFromSeat(context.player()));
    }
}
