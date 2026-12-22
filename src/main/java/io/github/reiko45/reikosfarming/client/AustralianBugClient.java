package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.gardenbug.GardenBug;
import io.github.reiko45.reikosfarming.gardenbug.GardenBugs;
import io.github.reiko45.reikosfarming.kangaroo.KangarooEntity;
import io.github.reiko45.reikosfarming.kangaroo.Kangaroos;
import io.github.reiko45.reikosfarming.koala.KoalaEntity;
import io.github.reiko45.reikosfarming.koala.Koalas;
import io.github.reiko45.reikosfarming.platypus.PlatypusEntity;
import io.github.reiko45.reikosfarming.platypus.Platypuses;
import io.github.reiko45.reikosfarming.wombat.WombatEntity;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import java.util.function.Function;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Kangaroos, koalas, wombats, platypuses and the garden's bugs on the client: their models and renderers. */
public final class AustralianBugClient {
    /** How much smaller than its mother a young one is, and a doe than a buck. */
    private static final float YOUNG = 0.5F;
    private static final float DOE = 0.84F;

    private AustralianBugClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(KangarooModel.LAYER, KangarooModel::createBodyLayer);
            event.registerLayerDefinition(KoalaModel.LAYER, KoalaModel::createBodyLayer);
            event.registerLayerDefinition(WombatModel.LAYER, WombatModel::createBodyLayer);
            event.registerLayerDefinition(PlatypusModel.LAYER, PlatypusModel::createBodyLayer);
            event.registerLayerDefinition(LadybugModel.LAYER, LadybugModel::createBodyLayer);
            event.registerLayerDefinition(DragonflyModel.LAYER, DragonflyModel::createBodyLayer);
            event.registerLayerDefinition(MantisModel.LAYER, MantisModel::createBodyLayer);
            event.registerLayerDefinition(CricketModel.LAYER, CricketModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Kangaroos.ENTITY.get(), context -> new CoatRenderer<>(context,
                    new KangarooModel(context.bakeLayer(KangarooModel.LAYER)), 0.55F, AustralianBugClient::kangarooCoat, AustralianBugClient::kangarooSize));
            event.registerEntityRenderer(Koalas.ENTITY.get(), context -> new CoatRenderer<>(context,
                    new KoalaModel(context.bakeLayer(KoalaModel.LAYER)), 0.35F,
                    koala -> "koala/" + koala.coatName() + (koala.getAction() == KoalaEntity.Action.ASLEEP ? "_asleep" : ""),
                    koala -> koala.isBaby() ? KoalaModel.SCALE * YOUNG : KoalaModel.SCALE));
            event.registerEntityRenderer(Wombats.ENTITY.get(), context -> new CoatRenderer<>(context,
                    new WombatModel(context.bakeLayer(WombatModel.LAYER)), 0.5F,
                    wombat -> "wombat/" + wombat.coatName() + (wombat.getAction() == WombatEntity.Action.ASLEEP ? "_asleep" : ""),
                    wombat -> wombat.isBaby() ? WombatModel.SCALE * YOUNG : WombatModel.SCALE));
            event.registerEntityRenderer(Platypuses.ENTITY.get(), AustralianBugClient::platypus);
            event.registerEntityRenderer(GardenBugs.LADYBUG.get(), context -> bug(context, LadybugModel::new, LadybugModel.LAYER, LadybugModel.SCALE));
            event.registerEntityRenderer(GardenBugs.DRAGONFLY.get(),
                    context -> bug(context, DragonflyModel::new, DragonflyModel.LAYER, DragonflyModel.SCALE));
            event.registerEntityRenderer(GardenBugs.MANTIS.get(), context -> bug(context, MantisModel::new, MantisModel.LAYER, MantisModel.SCALE));
            event.registerEntityRenderer(GardenBugs.CRICKET.get(), context -> bug(context, CricketModel::new, CricketModel.LAYER, CricketModel.SCALE));
        });
    }

    /** Red bucks are red and their does blue-grey; grey ones are nearly alike, and a white one's white. */
    private static String kangarooCoat(KangarooEntity kangaroo) {
        String coat = kangaroo.coatName();
        return "kangaroo/" + (coat.equals("white") ? coat : coat + (kangaroo.isFemale() || kangaroo.isBaby() ? "_doe" : "_buck"));
    }

    private static double kangarooSize(KangarooEntity kangaroo) {
        return kangaroo.isBaby() ? KangarooModel.SCALE * YOUNG : kangaroo.isFemale() ? KangarooModel.SCALE * DOE : KangarooModel.SCALE;
    }

    private static CoatRenderer<PlatypusEntity, PlatypusModel> platypus(EntityRendererProvider.Context context) {
        CoatRenderer<PlatypusEntity, PlatypusModel> renderer = new CoatRenderer<>(context,
                new PlatypusModel(context.bakeLayer(PlatypusModel.LAYER)), 0.3F, platypus -> "platypus/" + platypus.coatName(),
                platypus -> platypus.isBaby() ? PlatypusModel.SCALE * YOUNG : PlatypusModel.SCALE);
        renderer.addLayer(new PlatypusGlowLayer(renderer));
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), PlatypusEntity::getCarried, 1.0F));
        return renderer;
    }

    /** A bug's wings are clear, and a sheet each: drawn from both sides, one side at a time. */
    private static <T extends GardenBug, M extends HierarchicalModel<T>> CoatRenderer<T, M> bug(EntityRendererProvider.Context context,
            Function<ModelPart, M> model, ModelLayerLocation layer, float scale) {
        return new CoatRenderer<>(context, model.apply(context.bakeLayer(layer)), 0.12F, bug -> bug.family().name() + "/" + bug.kindName(), bug -> scale) {
            @Override
            protected RenderType getRenderType(T bug, boolean visible, boolean translucent, boolean glowing) {
                return visible && !glowing ? RenderType.entityTranslucentCull(getTextureLocation(bug)) : super.getRenderType(bug, visible, translucent, glowing);
            }
        };
    }
}
