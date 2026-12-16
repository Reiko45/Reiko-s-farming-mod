package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.denim.Denim;
import io.github.reiko45.reikosfarming.denim.DenimClothingItem;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Cotton Thread and Denim in their dye, and Jeans and the Work Jacket in theirs, faded as far as they're worn, in the inventory and
 * on whoever wears them. (The Cotton Gin and the Seed Cleaner are plain block models.)
 */
public final class DenimSeedClient {
    private DenimSeedClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(DenimSeedClient::registerItemColors);
        modEventBus.addListener(DenimSeedClient::registerClientExtensions);
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Thread on its spool (layer 0) in its dye; the spool (layer 1) keeps its colour.
        event.register((stack, tintIndex) -> {
            DyeColor color = Dyeing.colorOf(stack);
            return tintIndex == 0 && color != null ? FastColor.ARGB32.opaque(color.getTextureDiffuseColor()) : -1;
        }, Denim.COTTON_THREAD.get());
        // Denim is indigo until it's dyed another colour.
        event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return -1;
            }
            DyeColor color = Dyeing.colorOf(stack);
            return FastColor.ARGB32.opaque(color != null ? color.getTextureDiffuseColor() : Denim.denimColor());
        }, Denim.DENIM.get());
        // The clothes in their faded colour (layer 0); rivets, buttons and stitching (layer 1) keep theirs.
        event.register((stack, tintIndex) -> tintIndex == 0 ? DenimClothingItem.shownColor(stack) : -1,
                (Item) Denim.JEANS.get(), Denim.WORK_JACKET.get());
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public int getDefaultDyeColor(ItemStack stack) {
                return DenimClothingItem.shownColor(stack);
            }
        }, Denim.JEANS.get(), Denim.WORK_JACKET.get());
    }
}
