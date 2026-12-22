package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.cleanup.CleanupCrew;
import io.github.reiko45.reikosfarming.cleanup.DungBeetleEntity;
import io.github.reiko45.reikosfarming.cleanup.VultureEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.showybird.CockatooEntity;
import io.github.reiko45.reikosfarming.showybird.HornbillEntity;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The showy birds and the cleanup crew on the client: their models and renderers. */
public final class ShowyCleanupClient {
    /** How big chicks are next to grown birds. */
    private static final double CHICK = 0.55;

    private ShowyCleanupClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HornbillModel.LAYER, HornbillModel::createBodyLayer);
            event.registerLayerDefinition(CockatooModel.LAYER, CockatooModel::createBodyLayer);
            event.registerLayerDefinition(KookaburraModel.LAYER, KookaburraModel::createBodyLayer);
            event.registerLayerDefinition(LyrebirdModel.LAYER, LyrebirdModel::createBodyLayer);
            event.registerLayerDefinition(ParadiseBirdModel.LAYER, ParadiseBirdModel::createBodyLayer);
            event.registerLayerDefinition(VultureModel.LAYER, VultureModel::createBodyLayer);
            event.registerLayerDefinition(SecretaryBirdModel.LAYER, SecretaryBirdModel::createBodyLayer);
            event.registerLayerDefinition(DungBeetleModel.LAYER, DungBeetleModel::createBodyLayer);
            event.registerLayerDefinition(DungBallModel.LAYER, DungBallModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ShowyBirds.HORNBILL.get(), context -> bird(context, new HornbillModel(context.bakeLayer(HornbillModel.LAYER)), "hornbill", 0.32F,
                    hornbill -> hornbill.getKind().equals(HornbillEntity.YELLOW_BILLED) ? 0.46 : 0.68));
            event.registerEntityRenderer(ShowyBirds.COCKATOO.get(), context -> bird(context, new CockatooModel(context.bakeLayer(CockatooModel.LAYER)), "cockatoo", 0.24F,
                    cockatoo -> cockatoo.getKind().equals(CockatooEntity.BLACK) ? 0.6 : cockatoo.getKind().equals(CockatooEntity.GALAH) ? 0.44 : 0.52));
            event.registerEntityRenderer(ShowyBirds.KOOKABURRA.get(),
                    context -> bird(context, new KookaburraModel(context.bakeLayer(KookaburraModel.LAYER)), "kookaburra", 0.24F, kookaburra -> 0.5));
            event.registerEntityRenderer(ShowyBirds.LYREBIRD.get(), context -> bird(context, new LyrebirdModel(context.bakeLayer(LyrebirdModel.LAYER)), "lyrebird", 0.3F,
                    lyrebird -> lyrebird.isFemale() ? 0.55 : 0.62));
            event.registerEntityRenderer(ShowyBirds.PARADISE_BIRD.get(),
                    context -> bird(context, new ParadiseBirdModel(context.bakeLayer(ParadiseBirdModel.LAYER)), "paradise_bird", 0.24F, bird -> bird.isFemale() ? 0.5 : 0.56));
            event.registerEntityRenderer(CleanupCrew.VULTURE.get(), context -> bird(context, new VultureModel(context.bakeLayer(VultureModel.LAYER)), "vulture", 0.42F,
                    vulture -> vulture.getKind().equals(VultureEntity.TURKEY) ? 0.68 : vulture.getKind().equals(VultureEntity.LAPPET_FACED) ? 0.86 : 0.78));
            event.registerEntityRenderer(CleanupCrew.SECRETARY_BIRD.get(),
                    context -> bird(context, new SecretaryBirdModel(context.bakeLayer(SecretaryBirdModel.LAYER)), "secretary_bird", 0.4F, bird -> 0.86));
            event.registerEntityRenderer(CleanupCrew.DUNG_BEETLE.get(), context -> {
                CoatRenderer<DungBeetleEntity, DungBeetleModel> renderer = new CoatRenderer<>(context, new DungBeetleModel(context.bakeLayer(DungBeetleModel.LAYER)), 0.16F,
                        beetle -> "dung_beetle/" + beetle.getKind(), beetle -> 0.42);
                renderer.addLayer(new DungBallLayer(renderer, context.bakeLayer(DungBallModel.LAYER)));
                return renderer;
            });
        });
    }

    private static <T extends LandBird, M extends MarshBirdModel<T>> CoatRenderer<T, M> bird(EntityRendererProvider.Context context, M model, String name,
            float shadow, ToDoubleFunction<T> size) {
        CoatRenderer<T, M> renderer = new CoatRenderer<>(context, model, shadow, bird -> name + "/" + bird.coat(),
                bird -> size.applyAsDouble(bird) * (bird.isBaby() ? CHICK : 1.0));
        renderer.addLayer(new MouthItemLayer<T, M>(renderer, context.getItemInHandRenderer(), ShoreBird::getCarried, 0.8F) {
            /** Crosswise in its bill, turned half to the side so you can see from any way off what it has got. */
            @Override
            protected void hold(PoseStack pose) {
                pose.translate(0.0F, 0.1F, 0.0F);
                pose.mulPose(Axis.YP.rotationDegrees(55.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            }
        });
        return renderer;
    }
}
