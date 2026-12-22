package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.KnitwearItem;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Spinning and knitting on the client: the Spinning Wheel turning, with its yarn and fiber; yarn in its colour; and knitted
 * clothes in their colour, looking like the yarn they were knitted from.
 */
public final class KnittingClient {
    private KnittingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(SpinningWheelRenderer.WHEEL);
            SpinningWheelRenderer.YARN.forEach(event::register);
            event.register(SpinningWheelRenderer.FIBER);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Knitting.SPINNING_WHEEL_BLOCK_ENTITY.get(), SpinningWheelRenderer::new));
        modEventBus.addListener(KnittingClient::registerItemColors);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(KnittingClient::registerItemProperties));
    }

    /** Yarn and knitted clothes take their colour on layer 0. */
    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(SpinningWheelBlockEntity.colorOf(stack)) : -1,
                Knitting.YARNS.stream().map(yarn -> (Item) yarn.get()).toArray(Item[]::new));
        event.register((stack, tintIndex) -> tintIndex == 0
                        ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, KnitwearItem.yarnOf(stack).naturalColor()))
                        : -1,
                Knitting.CLOTHES.stream().map(piece -> (Item) piece.get()).toArray(Item[]::new));
    }

    /** {@code reikosfarming:yarn}: 0 for a piece knitted from wool, 0.125 from vicuña yarn, 0.25 from qiviut yarn, 0.375 from alpaca yarn, 0.5 from llama yarn, 0.625 from bison
     * yarn, 0.75 from yak yarn, 0.875 from camel yarn, 0.9375 from mohair yarn, 0.96875 from mountain goat yarn, 1 from silk. */
    private static void registerItemProperties() {
        for (var piece : Knitting.CLOTHES) {
            ItemProperties.register(piece.get(), ReikosFarming.id("yarn"), (stack, level, entity, seed) -> switch (KnitwearItem.yarnOf(stack)) {
                case WOOL -> 0.0F;
                case LLAMA -> 0.5F;
                case BISON -> 0.625F;
                case YAK -> 0.75F;
                case CAMEL -> 0.875F;
                case ALPACA -> 0.375F;
                case MOHAIR -> 0.9375F;
                case VICUNA -> 0.125F;
                case QIVIUT -> 0.25F;
                case MOUNTAIN_GOAT -> 0.96875F;
                case SILK -> 1.0F;
            });
        }
    }
}
