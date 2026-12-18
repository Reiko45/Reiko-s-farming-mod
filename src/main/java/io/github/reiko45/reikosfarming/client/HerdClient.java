package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.herd.HerdBooks;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Ear tags and Name Collars on the client: drawn on the animals that wear them (on every mob's renderer, so other mods'
 * farm animals wear them too), and in the hand in their colour.
 */
public final class HerdClient {
    private HerdClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(HerdClient::addLayers);
        // The tag's or strap's colour on layer 0; the stud, buckle and bell on layer 1 stay as they are.
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> {
            event.register((stack, tintIndex) -> tintIndex == 0
                    ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, HerdBooks.DEFAULT_TAG_COLOR)) : -1, HerdBooks.EAR_TAG.get());
            event.register((stack, tintIndex) -> tintIndex == 0
                    ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, HerdBooks.DEFAULT_COLLAR_COLOR)) : -1,
                    HerdBooks.NAME_COLLAR.get());
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<?> renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer living) {
                living.addLayer(new HerdMarksLayer(living));
            }
        }
    }
}
