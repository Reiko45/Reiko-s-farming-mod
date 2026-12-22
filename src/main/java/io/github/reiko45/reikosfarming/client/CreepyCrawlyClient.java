package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.CrawlyEntity;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import io.github.reiko45.reikosfarming.crawly.StickInsectEntity;
import io.github.reiko45.reikosfarming.crawly.TarantulaEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The creepy-crawlies on the client: their models and renderers, and who's to be seen in a Terrarium and an Ant Farm. */
public final class CreepyCrawlyClient {
    /** How much smaller than a grown one a young one is. */
    private static final float YOUNG = 0.45F;

    private CreepyCrawlyClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(TarantulaModel.LAYER, TarantulaModel::createBodyLayer);
            event.registerLayerDefinition(ScorpionModel.LAYER, ScorpionModel::createBodyLayer);
            event.registerLayerDefinition(StickInsectModel.LAYER, StickInsectModel::createBodyLayer);
            event.registerLayerDefinition(LeafcutterAntModel.LAYER, LeafcutterAntModel::createBodyLayer);
            event.registerLayerDefinition(LeafcutterAntRenderer.LEAF_LAYER, LeafcutterAntRenderer::createLeafLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Crawlies.TARANTULA.get(), context -> new ScaledMobRenderer<TarantulaEntity, TarantulaModel>(context,
                    new TarantulaModel(context.bakeLayer(TarantulaModel.LAYER)), 0.7F,
                    spider -> "tarantula/" + spider.kindName() + (spider.isBald() ? "_bald" : ""), spider -> size(spider, TarantulaModel.SCALE)));
            event.registerEntityRenderer(Crawlies.SCORPION.get(), ScorpionRenderer::new);
            event.registerEntityRenderer(Crawlies.STICK_INSECT.get(), StickInsectRenderer::new);
            event.registerEntityRenderer(Crawlies.LEAFCUTTER_ANT.get(), LeafcutterAntRenderer::new);
            event.registerBlockEntityRenderer(Crawlies.TERRARIUM_BLOCK_ENTITY.get(), TerrariumRenderer::new);
            event.registerBlockEntityRenderer(Crawlies.COLONY_BLOCK_ENTITY.get(), AntFarmRenderer::new);
        });
    }

    private static float size(CrawlyEntity crawly, float scale) {
        return crawly.isBaby() ? scale * YOUNG : scale;
    }

    /** A scorpion. Under its Flat Stone there's nothing to be seen of it, and under the moon it shines. */
    private static final class ScorpionRenderer extends ScaledMobRenderer<ScorpionEntity, ScorpionModel> {
        ScorpionRenderer(EntityRendererProvider.Context context) {
            super(context, new ScorpionModel(context.bakeLayer(ScorpionModel.LAYER)), 0.7F, scorpion -> "scorpion/" + scorpion.kindName(),
                    scorpion -> size(scorpion, ScorpionModel.SCALE));
            addLayer(new ScorpionGlowLayer(this));
        }

        @Override
        public boolean shouldRender(ScorpionEntity scorpion, Frustum camera, double camX, double camY, double camZ) {
            return !scorpion.isHidden() && super.shouldRender(scorpion, camera, camX, camY, camZ);
        }
    }

    /** A stick insect, whichever way up it's holding on. */
    private static final class StickInsectRenderer extends ScaledMobRenderer<StickInsectEntity, StickInsectModel> {
        private static final float SHADOW = 0.35F;

        StickInsectRenderer(EntityRendererProvider.Context context) {
            super(context, new StickInsectModel(context.bakeLayer(StickInsectModel.LAYER)), SHADOW, insect -> "stick_insect/" + insect.kindName(),
                    insect -> size(insect, StickInsectModel.SCALE));
        }

        @Override
        protected void setupRotations(StickInsectEntity insect, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            if (insect.isClinging()) {
                LeafcutterAntRenderer.stand(pose, insect.getFace().getOpposite(), Mth.rotLerp(partialTick, insect.yRotO, insect.getYRot()));
            } else {
                super.setupRotations(insect, pose, bob, yBodyRot, partialTick, scale);
            }
        }
    }
}
