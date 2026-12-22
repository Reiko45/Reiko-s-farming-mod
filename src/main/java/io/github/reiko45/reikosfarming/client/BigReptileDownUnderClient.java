package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.bigreptile.BigReptileEntity;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.bigreptile.IguanaEntity;
import io.github.reiko45.reikosfarming.downunder.CassowaryEntity;
import io.github.reiko45.reikosfarming.downunder.DownUnder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The big reptiles (pythons, iguanas, chameleons, Komodo dragons) and the second lot of Australian animals (Tasmanian devils, echidnas,
 * cassowaries, kiwis, dingoes) on the client: their models and renderers.
 */
public final class BigReptileDownUnderClient {
    /** How much smaller than its mother a young one is. A Komodo dragon starts out smaller than most. */
    private static final float YOUNG = 0.5F;
    private static final float KOMODO_HATCHLING = 0.32F;

    private BigReptileDownUnderClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(PythonModel.LAYER, PythonModel::createBodyLayer);
            event.registerLayerDefinition(IguanaModel.LAYER, IguanaModel::createBodyLayer);
            event.registerLayerDefinition(IguanaModel.MARINE_LAYER, IguanaModel::createMarineLayer);
            event.registerLayerDefinition(ChameleonModel.LAYER, ChameleonModel::createBodyLayer);
            event.registerLayerDefinition(KomodoDragonModel.LAYER, KomodoDragonModel::createBodyLayer);
            event.registerLayerDefinition(TasmanianDevilModel.LAYER, TasmanianDevilModel::createBodyLayer);
            event.registerLayerDefinition(EchidnaModel.LAYER, EchidnaModel::createBodyLayer);
            event.registerLayerDefinition(CassowaryModel.LAYER, CassowaryModel::createBodyLayer);
            event.registerLayerDefinition(CassowaryChickModel.LAYER, CassowaryChickModel::createBodyLayer);
            event.registerLayerDefinition(KiwiModel.LAYER, KiwiModel::createBodyLayer);
            event.registerLayerDefinition(DingoModel.LAYER, DingoModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(BigReptiles.PYTHON.get(), context -> new CoatRenderer<>(context,
                    new PythonModel(context.bakeLayer(PythonModel.LAYER)), 0.45F, python -> "python/" + python.coatName(),
                    python -> size(python, PythonModel.SCALE)));
            event.registerEntityRenderer(BigReptiles.IGUANA.get(), BigReptileDownUnderClient::iguana);
            event.registerEntityRenderer(BigReptiles.CHAMELEON.get(), ChameleonRenderer::new);
            event.registerEntityRenderer(BigReptiles.KOMODO_DRAGON.get(), context -> new CoatRenderer<>(context,
                    new KomodoDragonModel(context.bakeLayer(KomodoDragonModel.LAYER)), 0.75F,
                    dragon -> "komodo_dragon/" + (dragon.isBaby() ? "young" : dragon.coatName()),
                    dragon -> dragon.isBaby() ? KomodoDragonModel.SCALE * KOMODO_HATCHLING : KomodoDragonModel.SCALE));
            event.registerEntityRenderer(DownUnder.TASMANIAN_DEVIL.get(), context -> new CoatRenderer<>(context,
                    new TasmanianDevilModel(context.bakeLayer(TasmanianDevilModel.LAYER)), 0.35F,
                    devil -> "tasmanian_devil/" + devil.coatName() + (devil.isAsleep() ? "_asleep" : ""),
                    devil -> size(devil, TasmanianDevilModel.SCALE)));
            event.registerEntityRenderer(DownUnder.ECHIDNA.get(), context -> new CoatRenderer<>(context,
                    new EchidnaModel(context.bakeLayer(EchidnaModel.LAYER)), 0.3F, echidna -> "echidna/" + echidna.coatName(),
                    echidna -> size(echidna, EchidnaModel.SCALE)));
            event.registerEntityRenderer(DownUnder.CASSOWARY.get(), BigReptileDownUnderClient::cassowary);
            event.registerEntityRenderer(DownUnder.KIWI.get(), context -> new CoatRenderer<>(context,
                    new KiwiModel(context.bakeLayer(KiwiModel.LAYER)), 0.25F,
                    kiwi -> "kiwi/" + kiwi.variantName() + (kiwi.isAsleep() ? "_asleep" : ""), kiwi -> size(kiwi, KiwiModel.SCALE)));
            event.registerEntityRenderer(DownUnder.DINGO.get(), context -> new CoatRenderer<>(context,
                    new DingoModel(context.bakeLayer(DingoModel.LAYER)), 0.45F,
                    dingo -> "dingo/" + dingo.variantName() + (dingo.isAsleep() ? "_asleep" : ""), dingo -> size(dingo, DingoModel.SCALE)));
        });
        NeoForge.EVENT_BUS.addListener(BigReptileDownUnderClient::hideWhatYoureCarrying);
    }

    /** Looking out of your own eyes, a python round your shoulders would be all you'd see. */
    private static void hideWhatYoureCarrying(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getEntity() instanceof BigReptileEntity reptile && reptile.getVehicle() != null && reptile.getVehicle() == minecraft.getCameraEntity()
                && minecraft.options.getCameraType().isFirstPerson()) {
            event.setCanceled(true);
        }
    }

    private static double size(Mob animal, float grown) {
        return animal.isBaby() ? grown * YOUNG : grown;
    }

    /** A marine iguana has a face and a tail of its own. */
    private static CoatRenderer<IguanaEntity, IguanaModel> iguana(EntityRendererProvider.Context context) {
        IguanaModel green = new IguanaModel(context.bakeLayer(IguanaModel.LAYER));
        IguanaModel marine = new IguanaModel(context.bakeLayer(IguanaModel.MARINE_LAYER));
        return new CoatRenderer<>(context, green, 0.35F, iguana -> "iguana/" + iguana.coatName(), iguana -> size(iguana, IguanaModel.SCALE)) {
            @Override
            public void render(IguanaEntity iguana, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
                model = iguana.isMarine() ? marine : green;
                super.render(iguana, yaw, partialTick, pose, buffers, light);
            }
        };
    }

    /** A chick looks nothing like its parents. */
    private static CoatRenderer<CassowaryEntity, EntityModel<CassowaryEntity>> cassowary(EntityRendererProvider.Context context) {
        CassowaryModel grown = new CassowaryModel(context.bakeLayer(CassowaryModel.LAYER));
        CassowaryChickModel chick = new CassowaryChickModel(context.bakeLayer(CassowaryChickModel.LAYER));
        return new CoatRenderer<>(context, grown, 0.55F, cassowary -> "cassowary/" + (cassowary.isBaby() ? "chick" : cassowary.kindName()),
                cassowary -> cassowary.isBaby() ? CassowaryChickModel.SCALE : CassowaryModel.SCALE) {
            @Override
            public void render(CassowaryEntity cassowary, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
                model = cassowary.isBaby() ? chick : grown;
                super.render(cassowary, yaw, partialTick, pose, buffers, light);
            }
        };
    }
}
