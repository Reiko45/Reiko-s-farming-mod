package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.cave.BlindCaveFishEntity;
import io.github.reiko45.reikosfarming.cave.CaveAnimals;
import io.github.reiko45.reikosfarming.cave.OlmEntity;
import io.github.reiko45.reikosfarming.cave.SalamanderEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.wetland.MarshBird;
import io.github.reiko45.reikosfarming.wetland.WetlandBirds;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Cranes, storks, shoebills, cormorants and loons, and salamanders, olms and blind cave fish, on the client: their models and renderers. */
public final class WetlandCaveClient {
    /** How big chicks are next to grown birds. */
    private static final double CHICK = 0.5;

    private WetlandCaveClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(CraneModel.LAYER, CraneModel::createBodyLayer);
            event.registerLayerDefinition(StorkModel.LAYER, StorkModel::createBodyLayer);
            event.registerLayerDefinition(ShoebillModel.LAYER, ShoebillModel::createBodyLayer);
            event.registerLayerDefinition(CormorantModel.LAYER, CormorantModel::createBodyLayer);
            event.registerLayerDefinition(LoonModel.LAYER, LoonModel::createBodyLayer);
            event.registerLayerDefinition(SalamanderModel.LAYER, SalamanderModel::createBodyLayer);
            event.registerLayerDefinition(OlmModel.LAYER, OlmModel::createBodyLayer);
            event.registerLayerDefinition(BlindCaveFishModel.LAYER, BlindCaveFishModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(WetlandBirds.CRANE.get(), context -> bird(context, new CraneModel(context.bakeLayer(CraneModel.LAYER)), "crane", 0.45F, 0.68));
            event.registerEntityRenderer(WetlandBirds.STORK.get(), context -> bird(context, new StorkModel(context.bakeLayer(StorkModel.LAYER)), "stork", 0.42F, 0.56));
            event.registerEntityRenderer(WetlandBirds.SHOEBILL.get(),
                    context -> bird(context, new ShoebillModel(context.bakeLayer(ShoebillModel.LAYER)), "shoebill", 0.5F, 0.68));
            event.registerEntityRenderer(WetlandBirds.CORMORANT.get(),
                    context -> bird(context, new CormorantModel(context.bakeLayer(CormorantModel.LAYER)), "cormorant", 0.32F, 0.58));
            event.registerEntityRenderer(WetlandBirds.LOON.get(), context -> bird(context, new LoonModel(context.bakeLayer(LoonModel.LAYER)), "loon", 0.36F, 0.62));
            event.registerEntityRenderer(CaveAnimals.SALAMANDER.get(), context -> new CoatRenderer<SalamanderEntity, SalamanderModel>(context,
                    new SalamanderModel(context.bakeLayer(SalamanderModel.LAYER)), 0.22F, salamander -> "salamander/" + salamander.getKind(),
                    salamander -> salamander.isBaby() ? 0.24 : 0.46));
            event.registerEntityRenderer(CaveAnimals.OLM.get(), context -> {
                CoatRenderer<OlmEntity, OlmModel> renderer = new CoatRenderer<>(context, new OlmModel(context.bakeLayer(OlmModel.LAYER)), 0.18F,
                        olm -> "olm/" + olm.getKind(), olm -> olm.isBaby() ? 0.24 : 0.46);
                renderer.addLayer(new OlmGillLayer(renderer));
                return renderer;
            });
            event.registerEntityRenderer(CaveAnimals.BLIND_CAVE_FISH.get(), context -> new CoatRenderer<BlindCaveFishEntity, BlindCaveFishModel>(context,
                    new BlindCaveFishModel(context.bakeLayer(BlindCaveFishModel.LAYER)), 0.15F, fish -> "blind_cave_fish/pink", fish -> fish.isFry() ? 0.3 : 0.62));
        });
    }

    private static <T extends MarshBird, M extends MarshBirdModel<T>> CoatRenderer<T, M> bird(EntityRendererProvider.Context context, M model, String name,
            float shadow, double size) {
        CoatRenderer<T, M> renderer = new CoatRenderer<>(context, model, shadow, bird -> name + "/" + (bird.isBaby() ? "young" : bird.getKind()),
                bird -> bird.isBaby() ? size * CHICK : size);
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
