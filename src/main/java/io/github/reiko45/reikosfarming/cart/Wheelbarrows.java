package io.github.reiko45.reikosfarming.cart;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Wheelbarrow (see {@link WheelbarrowEntity}): its item and entity, and tipping its load into a store or a cart while
 * holding its handles.
 */
public final class Wheelbarrows {
    public static final DeferredItem<PushCartItem> ITEM = ModRegistries.ITEMS.register("wheelbarrow",
            () -> new PushCartItem(new Item.Properties().stacksTo(1), Wheelbarrows.ENTITY));

    public static final DeferredHolder<EntityType<?>, EntityType<WheelbarrowEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("wheelbarrow", () -> EntityType.Builder.<WheelbarrowEntity>of(WheelbarrowEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("wheelbarrow"));

    private Wheelbarrows() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Wheelbarrows::registerCapabilities);
    }

    /** Lets a hopper under a wheelbarrow empty it, one over it fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (barrow, context) -> barrow.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (barrow, side) -> barrow.itemHandler());
    }

    /** The wheelbarrow {@code player} is pushing, if they're pushing one and their main hand is free to tip it. */
    @Nullable
    private static WheelbarrowEntity tipping(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) {
            return null;
        }
        return PushCartEntity.pushedBy(player) instanceof WheelbarrowEntity barrow ? barrow : null;
    }

    /**
     * Right-clicking a block that holds items (a chest, barrel, crate, trough...) with an empty hand while holding a
     * wheelbarrow's handles tips its load in, instead of opening the block.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        WheelbarrowEntity barrow = tipping(player, event.getHand());
        if (barrow == null) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        IItemHandler store = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, event.getFace());
        if (store == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!level.isClientSide) {
            if (!level.mayInteract(player, pos)) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.wheelbarrow.not_yours"), true);
                return;
            }
            barrow.tipInto(store, level.getBlockState(pos).getBlock().getName(), player);
        }
    }

    /**
     * Right-clicking a Farm Trailer, Farm Wagon or other cart that takes loads with an empty hand while holding a
     * wheelbarrow's handles tips its load into it.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        Entity target = event.getTarget();
        if (target instanceof PushCartEntity) {
            return; // its own handles, or another hand cart's: those work as usual
        }
        WheelbarrowEntity barrow = tipping(player, event.getHand());
        if (barrow == null) {
            return;
        }
        IItemHandler store = Tipping.receiver(target);
        if (store == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            barrow.tipInto(store, target.getName(), player);
        }
    }
}
