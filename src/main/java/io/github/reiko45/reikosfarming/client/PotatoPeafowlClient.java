package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.peafowl.HatPlumes;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.potato.PotatoVariety;
import io.github.reiko45.reikosfarming.potato.Potatoes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Potato varieties and peafowl on the client: the peafowl's model and renderer, the potatoes in a Chitting Tray, the plume in a
 * worn hat, and tooltip lines for a plumed hat and a baked potato baked from a russet, red or purple one.
 */
public final class PotatoPeafowlClient {
    private PotatoPeafowlClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(PeafowlModel.LAYER, PeafowlModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Peafowl.ENTITY.get(), PeafowlRenderer::new);
            event.registerBlockEntityRenderer(Potatoes.CHITTING_TRAY_BLOCK_ENTITY.get(), ChittingTrayRenderer::new);
        });
        modEventBus.addListener(PotatoPeafowlClient::addPlumeLayers);
        NeoForge.EVENT_BUS.addListener(PotatoPeafowlClient::onTooltip);
    }

    @SuppressWarnings("unchecked")
    private static void addPlumeLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof LivingEntityRenderer<?, ?> renderer && renderer.getModel() instanceof PlayerModel<?>) {
                var player = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) renderer;
                player.addLayer(new PlumeLayer<>(player, event.getContext().getItemRenderer()));
            }
        }
        if (event.getRenderer(EntityType.ARMOR_STAND) instanceof LivingEntityRenderer<?, ?> renderer
                && renderer.getModel() instanceof ArmorStandArmorModel) {
            var stand = (LivingEntityRenderer<ArmorStand, ArmorStandArmorModel>) renderer;
            stand.addLayer(new PlumeLayer<>(stand, event.getContext().getItemRenderer()));
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Item plume = HatPlumes.plume(stack);
        if (plume != null) {
            event.getToolTip().add(1, Component.translatable("item.reikosfarming.hat_plume", plume.getDescription())
                    .withStyle(ChatFormatting.GRAY));
        }
        PotatoVariety baked = stack.get(Potatoes.VARIETY.get());
        if (baked != null) {
            event.getToolTip().add(1, Component.translatable(baked.translationKey() + ".baked").withStyle(ChatFormatting.GRAY));
        }
    }
}
