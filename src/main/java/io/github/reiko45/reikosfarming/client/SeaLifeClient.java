package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.sealife.MantaRayEntity;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.sealife.SeahorseEntity;
import io.github.reiko45.reikosfarming.sealife.SharkEntity;
import io.github.reiko45.reikosfarming.sealife.WhaleEntity;
import io.github.reiko45.reikosfarming.shorebird.FlamingoEntity;
import io.github.reiko45.reikosfarming.shorebird.PelicanEntity;
import io.github.reiko45.reikosfarming.shorebird.PuffinEntity;
import io.github.reiko45.reikosfarming.shorebird.SeagullEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Whales, sharks, manta rays, seahorses and the birds of the shore on the client: their models and renderers, and the Hawk Kite's. */
public final class SeaLifeClient {
    /** How big young ones are next to grown ones: a whale's calf is big, a seahorse's young tiny. */
    private static final float CALF = 0.45F;
    private static final float FRY = 0.35F;
    private static final float CHICK = 0.6F;

    private SeaLifeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WhaleModel.HUMPBACK, WhaleModel::createHumpbackLayer);
            event.registerLayerDefinition(WhaleModel.SPERM, WhaleModel::createSpermLayer);
            event.registerLayerDefinition(WhaleModel.ORCA, WhaleModel::createOrcaLayer);
            event.registerLayerDefinition(SharkModel.GREAT_WHITE, SharkModel::createGreatWhiteLayer);
            event.registerLayerDefinition(SharkModel.HAMMERHEAD, SharkModel::createHammerheadLayer);
            event.registerLayerDefinition(SharkModel.REEF, SharkModel::createReefLayer);
            event.registerLayerDefinition(MantaRayModel.LAYER, MantaRayModel::createBodyLayer);
            event.registerLayerDefinition(SeahorseModel.LAYER, SeahorseModel::createBodyLayer);
            event.registerLayerDefinition(SeagullModel.LAYER, SeagullModel::createBodyLayer);
            event.registerLayerDefinition(PelicanModel.LAYER, PelicanModel::createBodyLayer);
            event.registerLayerDefinition(PuffinModel.LAYER, PuffinModel::createBodyLayer);
            event.registerLayerDefinition(FlamingoModel.LAYER, FlamingoModel::createBodyLayer);
            event.registerLayerDefinition(HawkKiteRenderer.LAYER, HawkKiteRenderer::createKiteLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(SeaLife.HUMPBACK_WHALE.get(), context -> whale(context, WhaleModel.HUMPBACK, 1.55F));
            event.registerEntityRenderer(SeaLife.SPERM_WHALE.get(), context -> whale(context, WhaleModel.SPERM, 1.6F));
            event.registerEntityRenderer(SeaLife.ORCA.get(), context -> whale(context, WhaleModel.ORCA, 1.35F));
            event.registerEntityRenderer(SeaLife.GREAT_WHITE_SHARK.get(), context -> shark(context, SharkModel.GREAT_WHITE, 1.15F));
            event.registerEntityRenderer(SeaLife.HAMMERHEAD_SHARK.get(), context -> shark(context, SharkModel.HAMMERHEAD, 1.1F));
            event.registerEntityRenderer(SeaLife.REEF_SHARK.get(), context -> shark(context, SharkModel.REEF, 0.8F));
            event.registerEntityRenderer(SeaLife.MANTA_RAY.get(), context -> new ScaledMobRenderer<MantaRayEntity, MantaRayModel>(context,
                    new MantaRayModel(context.bakeLayer(MantaRayModel.LAYER)), 0.8F, manta -> "sea_life/manta_" + (manta.isBlack() ? "black" : "reef"),
                    manta -> manta.isBaby() ? 1.2F * CALF : 1.2F));
            event.registerEntityRenderer(SeaLife.SEAHORSE.get(), context -> new ScaledMobRenderer<SeahorseEntity, SeahorseModel>(context,
                    new SeahorseModel(context.bakeLayer(SeahorseModel.LAYER)), 0.2F,
                    seahorse -> "sea_life/seahorse_" + seahorse.getColour().getSerializedName(), seahorse -> seahorse.isBaby() ? 0.5F * FRY : 0.5F));
            event.registerEntityRenderer(SeaLife.BAIT.get(), NoopRenderer::new);
            event.registerEntityRenderer(Shorebirds.SEAGULL.get(), context -> bird(context, new SeagullModel(context.bakeLayer(SeagullModel.LAYER)), 0.4F,
                    (SeagullEntity gull) -> "seagull_" + (gull.isBaby() ? "young" : gull.getKind().getSerializedName()), gull -> 0.62F * gull.getKind().scale()));
            event.registerEntityRenderer(Shorebirds.PELICAN.get(), context -> bird(context, new PelicanModel(context.bakeLayer(PelicanModel.LAYER)), 0.55F,
                    (PelicanEntity pelican) -> "pelican_" + (pelican.isBaby() ? "young" : pelican.getKind().getSerializedName()), pelican -> 0.72F));
            event.registerEntityRenderer(Shorebirds.PUFFIN.get(), context -> bird(context, new PuffinModel(context.bakeLayer(PuffinModel.LAYER)), 0.4F,
                    (PuffinEntity puffin) -> "puffin_" + (puffin.isBaby() ? "young" : puffin.getKind().getSerializedName()), puffin -> 0.55F));
            event.registerEntityRenderer(Shorebirds.FLAMINGO.get(), context -> bird(context, new FlamingoModel(context.bakeLayer(FlamingoModel.LAYER)), 0.4F,
                    (FlamingoEntity flamingo) -> "flamingo_" + (flamingo.isBaby() ? "young" : PINKS[flamingo.getPinkness()]), flamingo -> 0.8F));
            event.registerBlockEntityRenderer(Shorebirds.KITE_BLOCK_ENTITY.get(), HawkKiteRenderer::new);
        });
    }

    /** What a flamingo's called by how pink it's got. */
    private static final String[] PINKS = {"pale", "pink", "bright", "scarlet"};

    private static ScaledMobRenderer<WhaleEntity, WhaleModel> whale(EntityRendererProvider.Context context, ModelLayerLocation layer, float scale) {
        return new ScaledMobRenderer<>(context, new WhaleModel(context.bakeLayer(layer)), 1.3F, whale -> "sea_life/" + whale.getKind().getSerializedName(),
                whale -> whale.isBaby() ? scale * CALF : scale);
    }

    private static ScaledMobRenderer<SharkEntity, SharkModel> shark(EntityRendererProvider.Context context, ModelLayerLocation layer, float scale) {
        return new ScaledMobRenderer<>(context, new SharkModel(context.bakeLayer(layer)), 0.7F, shark -> "sea_life/" + shark.getKind().getSerializedName(),
                shark -> shark.isBaby() ? scale * CALF : scale);
    }

    private static <T extends ShoreBird, M extends ShoreBirdModel<T>> ScaledMobRenderer<T, M> bird(EntityRendererProvider.Context context, M model,
            float shadow, java.util.function.Function<T, String> texture, java.util.function.ToDoubleFunction<T> scale) {
        ScaledMobRenderer<T, M> renderer = new ScaledMobRenderer<>(context, model, shadow, bird -> "shorebird/" + texture.apply(bird),
                bird -> scale.applyAsDouble(bird) * (bird.isBaby() ? CHICK : 1.0));
        renderer.addLayer(new MouthItemLayer<T, M>(renderer, context.getItemInHandRenderer(), ShoreBird::getCarried, 0.8F) {
            /** Dangling from the tip of the bill and turned half to the side, so you can see from any way off what a gull has got. */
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
