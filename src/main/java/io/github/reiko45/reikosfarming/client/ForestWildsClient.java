package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.asianforest.GibbonEntity;
import io.github.reiko45.reikosfarming.asianforest.SnowMonkeyEntity;
import io.github.reiko45.reikosfarming.southwilds.GiantOtterEntity;
import io.github.reiko45.reikosfarming.southwilds.SouthWilds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The animals of the Asian forests and the South American wilds on the client: their models and renderers, with what they have in their
 * hands, the snow on a snow monkey's back and the mud on a peccary's.
 */
public final class ForestWildsClient {
    private ForestWildsClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(GibbonModel.LAYER, GibbonModel::createBodyLayer);
            event.registerLayerDefinition(SunBearModel.LAYER, SunBearModel::createBodyLayer);
            event.registerLayerDefinition(GharialModel.LAYER, GharialModel::createBodyLayer);
            event.registerLayerDefinition(SnowMonkeyModel.LAYER, SnowMonkeyModel::createBodyLayer);
            event.registerLayerDefinition(CoatiModel.LAYER, CoatiModel::createBodyLayer);
            event.registerLayerDefinition(PeccaryModel.LAYER, PeccaryModel::createBodyLayer);
            event.registerLayerDefinition(MaraModel.LAYER, MaraModel::createBodyLayer);
            event.registerLayerDefinition(GiantOtterModel.LAYER, GiantOtterModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(AsianForests.GIBBON.get(), context -> new WildAnimalRenderer<>(context,
                    new GibbonModel(context.bakeLayer(GibbonModel.LAYER)), 0.35F,
                    gibbon -> GibbonModel.SCALE * (gibbon.isSiamang() ? GibbonModel.SIAMANG : 1.0F), ForestWildsClient::gibbon)
                    .carrying(context, GibbonEntity::getCarried, 0.55F, GibbonModel::translateToHand));
            event.registerEntityRenderer(AsianForests.SUN_BEAR.get(), context -> new WildAnimalRenderer<>(context,
                    new SunBearModel(context.bakeLayer(SunBearModel.LAYER)), 0.6F, bear -> SunBearModel.SCALE, bear -> "sun_bear/" + bear.coat()));
            event.registerEntityRenderer(AsianForests.GHARIAL.get(), context -> new WildAnimalRenderer<>(context,
                    new GharialModel(context.bakeLayer(GharialModel.LAYER)), 0.7F, gharial -> GharialModel.SCALE * (gharial.hasGhara() ? 1.12F : 1.0F),
                    gharial -> "gharial/" + gharial.getCoat()));
            event.registerEntityRenderer(AsianForests.SNOW_MONKEY.get(), context -> new WildAnimalRenderer<>(context,
                    new SnowMonkeyModel(context.bakeLayer(SnowMonkeyModel.LAYER)), 0.35F, monkey -> SnowMonkeyModel.SCALE * (monkey.isMale() ? 1.08F : 1.0F),
                    monkey -> "snow_monkey/" + monkey.getCoat())
                    .wearing(monkey -> monkey.isSnowy() ? "snow_monkey/snow" : null)
                    .carrying(context, SnowMonkeyEntity::getCarried, 0.45F, SnowMonkeyModel::translateToHand));
            event.registerEntityRenderer(SouthWilds.COATI.get(), context -> new WildAnimalRenderer<>(context,
                    new CoatiModel(context.bakeLayer(CoatiModel.LAYER)), 0.3F, coati -> CoatiModel.SCALE, coati -> "coati/" + coati.coat()));
            event.registerEntityRenderer(SouthWilds.PECCARY.get(), context -> new WildAnimalRenderer<>(context,
                    new PeccaryModel(context.bakeLayer(PeccaryModel.LAYER)), 0.45F, peccary -> PeccaryModel.SCALE, peccary -> "peccary/" + peccary.getCoat())
                    .wearing(peccary -> peccary.isMuddy() ? "peccary/mud" : null));
            event.registerEntityRenderer(SouthWilds.MARA.get(), context -> new WildAnimalRenderer<>(context,
                    new MaraModel(context.bakeLayer(MaraModel.LAYER)), 0.35F, mara -> MaraModel.SCALE, mara -> "mara/" + mara.getCoat()));
            event.registerEntityRenderer(SouthWilds.GIANT_OTTER.get(), context -> new WildAnimalRenderer<>(context,
                    new GiantOtterModel(context.bakeLayer(GiantOtterModel.LAYER)), 0.45F, otter -> GiantOtterModel.SCALE,
                    otter -> "giant_otter/" + otter.getCoat())
                    .carrying(context, GiantOtterEntity::getCatch, 0.6F, GiantOtterModel::translateToMouth));
        });
    }

    /** The males of the yellow-cheeked gibbon are black, and the females golden. */
    private static String gibbon(GibbonEntity gibbon) {
        String coat = gibbon.getCoat();
        return "gibbon/" + (coat.equals(GibbonEntity.YELLOW_CHEEKED) ? coat + (gibbon.isMale() ? "_male" : "_female") : coat);
    }
}
