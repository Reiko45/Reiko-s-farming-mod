package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.predator.BobcatEntity;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Bears, coyotes and bobcats on the client: their models and renderers. */
public final class BearPredatorClient {
    private BearPredatorClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BearModel.BLACK_LAYER, BearModel::createBlackBearLayer);
            event.registerLayerDefinition(BearModel.GRIZZLY_LAYER, BearModel::createGrizzlyLayer);
            event.registerLayerDefinition(CoyoteModel.LAYER, CoyoteModel::createBodyLayer);
            event.registerLayerDefinition(BobcatModel.LAYER, BobcatModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Bears.BLACK_BEAR.get(), BearRenderer::blackBear);
            event.registerEntityRenderer(Bears.GRIZZLY_BEAR.get(), BearRenderer::grizzly);
            event.registerEntityRenderer(Predators.COYOTE.get(), context -> new PredatorRenderer<CoyoteEntity, CoyoteModel>(context,
                    new CoyoteModel(context.bakeLayer(CoyoteModel.LAYER)), "coyote", 1.0F, 0.4F));
            event.registerEntityRenderer(Predators.BOBCAT.get(), context -> new PredatorRenderer<BobcatEntity, BobcatModel>(context,
                    new BobcatModel(context.bakeLayer(BobcatModel.LAYER)), "bobcat", BobcatModel.SCALE, 0.35F));
        });
    }
}
