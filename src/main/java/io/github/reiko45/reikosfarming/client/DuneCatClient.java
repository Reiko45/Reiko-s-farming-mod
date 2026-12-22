package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.client.particle.SnakeTrackParticle;
import io.github.reiko45.reikosfarming.critter.Lounger;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
import io.github.reiko45.reikosfarming.dune.Dunes;
import io.github.reiko45.reikosfarming.dune.JerboaEntity;
import io.github.reiko45.reikosfarming.dune.OryxEntity;
import io.github.reiko45.reikosfarming.wildcat.WildCats;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** The small wild cats and the animals of the dunes on the client: their models and renderers, and the marks a sidewinder leaves in the sand. */
public final class DuneCatClient {
    /** How big young ones are next to grown ones. */
    private static final double YOUNG = 0.55;

    private DuneCatClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(PadfootLayers.SERVAL.layer(), PadfootLayers::serval);
            event.registerLayerDefinition(PadfootLayers.CARACAL.layer(), PadfootLayers::caracal);
            event.registerLayerDefinition(PadfootLayers.LYNX.layer(), PadfootLayers::lynx);
            event.registerLayerDefinition(PadfootLayers.PALLAS_CAT.layer(), PadfootLayers::pallasCat);
            event.registerLayerDefinition(PadfootLayers.SAND_CAT.layer(), PadfootLayers::sandCat);
            event.registerLayerDefinition(PadfootLayers.FENNEC_FOX.layer(), PadfootLayers::fennecFox);
            event.registerLayerDefinition(JerboaModel.LAYER, JerboaModel::createBodyLayer);
            event.registerLayerDefinition(OryxModel.LAYER, OryxModel::createBodyLayer);
            event.registerLayerDefinition(SidewinderModel.LAYER, SidewinderModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            padfoot(event, WildCats.SERVAL.get(), "serval", PadfootLayers.SERVAL, 0.4F);
            padfoot(event, WildCats.CARACAL.get(), "caracal", PadfootLayers.CARACAL, 0.4F);
            padfoot(event, WildCats.LYNX.get(), "lynx", PadfootLayers.LYNX, 0.45F);
            padfoot(event, WildCats.PALLAS_CAT.get(), "pallas_cat", PadfootLayers.PALLAS_CAT, 0.35F);
            padfoot(event, WildCats.SAND_CAT.get(), "sand_cat", PadfootLayers.SAND_CAT, 0.3F);
            padfoot(event, Dunes.FENNEC_FOX.get(), "fennec_fox", PadfootLayers.FENNEC_FOX, 0.25F);
            event.registerEntityRenderer(Dunes.JERBOA.get(), context -> new CoatRenderer<JerboaEntity, JerboaModel>(context,
                    new JerboaModel(context.bakeLayer(JerboaModel.LAYER)), 0.15F, jerboa -> "jerboa/" + jerboa.variantName(),
                    jerboa -> JerboaModel.SCALE * (jerboa.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Dunes.ORYX.get(), context -> new CoatRenderer<OryxEntity, OryxModel>(context,
                    new OryxModel(context.bakeLayer(OryxModel.LAYER)), 0.6F, oryx -> "oryx/" + oryx.getCoat(),
                    oryx -> OryxModel.SCALE * (oryx.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Dunes.SIDEWINDER.get(), context -> new CoatRenderer<RattlesnakeEntity, SidewinderModel>(context,
                    new SidewinderModel(context.bakeLayer(SidewinderModel.LAYER)), 0.2F, snake -> "sidewinder/" + snake.coatName(),
                    snake -> SidewinderModel.SCALE * (snake.isBaby() ? YOUNG : 1.0)));
        });
        modEventBus.addListener((RegisterParticleProvidersEvent event) -> event.registerSpriteSet(Dunes.SNAKE_TRACK.get(), SnakeTrackParticle.Provider::new));
    }

    private static <T extends NightCritter & Lounger> void padfoot(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type, String name,
            PadfootModel.Build build, float shadow) {
        event.registerEntityRenderer(type, context -> new CoatRenderer<T, PadfootModel<T>>(context, new PadfootModel<>(context.bakeLayer(build.layer()), build), shadow,
                animal -> name + "/" + animal.variantName(), animal -> build.scale() * (animal.isBaby() ? YOUNG : 1.0)));
    }
}
