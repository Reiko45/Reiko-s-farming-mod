package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sandwich.SandwichContents;
import io.github.reiko45.reikosfarming.sandwich.SandwichItem;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Toast and sandwiches on the client: what leans on a Toaster Rack and what's piled on a Sandwich Board, and sandwiches drawn
 * with their bread (toasted or not, tint 0) and three stripes of filling (tints 1 to 3) in the colours of their fillings.
 *
 * <p>A filling's colour is the average colour of its own picture, worked out once and kept until resources reload, so any mod's
 * cheese, ham or lettuce comes out the right colour without a list of them.
 */
public final class KitchenClient {
    /** The colour of a filling nobody can see the picture of: a toasty tan. */
    private static final int DEFAULT_FILLING = 0xC9A27A;
    private static final Map<Item, Integer> FILLING_COLORS = new ConcurrentHashMap<>();

    private KitchenClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Toasting.TOASTER_RACK_BLOCK_ENTITY.get(), ToasterRackRenderer::new);
            event.registerBlockEntityRenderer(Sandwiches.SANDWICH_BOARD_BLOCK_ENTITY.get(), SandwichBoardRenderer::new);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(KitchenClient::sandwichTint, Sandwiches.SANDWICH.get()));
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(Sandwiches.SANDWICH.get(),
                ReikosFarming.id("toasted"), (stack, level, entity, seed) -> {
                    SandwichContents contents = SandwichItem.contentsOf(stack);
                    return contents != null && contents.toasted() ? 1.0F : 0.0F;
                })));
        modEventBus.addListener((RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> FILLING_COLORS.clear()));
    }

    /** Tint 0 untouched; tints 1 to 3 the first three fillings, round again if there are fewer. */
    private static int sandwichTint(ItemStack stack, int tintIndex) {
        if (tintIndex < 1 || tintIndex > 3) {
            return -1;
        }
        SandwichContents contents = SandwichItem.contentsOf(stack);
        if (contents == null || contents.fillings().isEmpty()) {
            return FastColor.ARGB32.opaque(tintIndex == 2 ? 0xE8B84A : 0xF2D16B);
        }
        List<Item> fillings = contents.fillings();
        return FastColor.ARGB32.opaque(fillingColor(fillings.get((tintIndex - 1) % fillings.size())));
    }

    /** The colour {@code filling} shows as in a sandwich, as 0xRRGGBB. */
    public static int fillingColor(Item filling) {
        return FILLING_COLORS.computeIfAbsent(filling, KitchenClient::averageColor);
    }

    /**
     * The average colour of {@code item}'s picture, leaving out see-through pixels and its darkest outline, brightened a touch so
     * a thin stripe of it still reads.
     */
    private static int averageColor(Item item) {
        try {
            TextureAtlasSprite sprite = Minecraft.getInstance().getItemRenderer().getModel(new ItemStack(item), null, null, 0)
                    .getParticleIcon();
            int width = sprite.contents().width();
            int height = sprite.contents().height();
            long red = 0;
            long green = 0;
            long blue = 0;
            int counted = 0;
            for (int pass = 0; pass < 2 && counted == 0; pass++) {
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int abgr = sprite.getPixelRGBA(0, x, y);
                        int alpha = abgr >>> 24;
                        int r = abgr & 0xFF;
                        int g = abgr >> 8 & 0xFF;
                        int b = abgr >> 16 & 0xFF;
                        // The first pass skips the dark outline; if that leaves nothing, the second counts it.
                        if (alpha < 128 || (pass == 0 && r + g + b < 120)) {
                            continue;
                        }
                        red += r;
                        green += g;
                        blue += b;
                        counted++;
                    }
                }
            }
            if (counted == 0) {
                return DEFAULT_FILLING;
            }
            // An average comes out greyer than the item looks, so push it back out from grey a little, then lighten it.
            int r = (int) (red / counted);
            int g = (int) (green / counted);
            int b = (int) (blue / counted);
            int grey = (r + g + b) / 3;
            return brighten(vivid(r, grey)) << 16 | brighten(vivid(g, grey)) << 8 | brighten(vivid(b, grey));
        } catch (RuntimeException e) {
            return DEFAULT_FILLING;
        }
    }

    private static int vivid(int channel, int grey) {
        return Math.max(0, Math.min(255, grey + (channel - grey) * 3 / 2));
    }

    private static int brighten(int channel) {
        return Math.min(255, channel + (255 - channel) / 6);
    }
}
