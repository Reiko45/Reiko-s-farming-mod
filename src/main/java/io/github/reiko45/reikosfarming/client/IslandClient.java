package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.island.BoobyEntity;
import io.github.reiko45.reikosfarming.island.CoconutCrabEntity;
import io.github.reiko45.reikosfarming.island.FrigatebirdEntity;
import io.github.reiko45.reikosfarming.island.Islands;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the animals of the tropical islands ({@link Islands}). */
public final class IslandClient {
    /** How big a chick is next to a grown bird. */
    private static final double YOUNG = 0.55;
    /** A booby's feet when it hasn't had a fish for days, and when it has had all it wants. */
    private static final int PALE_FEET = 0xFFC6CEC6;
    private static final int BLUE_FEET = 0xFF2AA6F2;

    private IslandClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(GiantTortoiseModel.LAYER, GiantTortoiseModel::createBodyLayer);
            event.registerLayerDefinition(CoconutCrabModel.LAYER, CoconutCrabModel::createBodyLayer);
            event.registerLayerDefinition(BoobyModel.LAYER, BoobyModel::createBodyLayer);
            event.registerLayerDefinition(FrigatebirdModel.LAYER, FrigatebirdModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Islands.GIANT_TORTOISE.get(), context -> new WildAnimalRenderer<>(context,
                    new GiantTortoiseModel(context.bakeLayer(GiantTortoiseModel.LAYER)), 0.75F, tortoise -> GiantTortoiseModel.SCALE,
                    tortoise -> "giant_tortoise/" + (tortoise.isBaby() ? "young" : tortoise.getCoat()))
                    .wearing(tortoise -> tortoise.isMuddy() ? "giant_tortoise/mud" : null));
            event.registerEntityRenderer(Islands.COCONUT_CRAB.get(), context -> new WildAnimalRenderer<>(context,
                    new CoconutCrabModel(context.bakeLayer(CoconutCrabModel.LAYER)), 0.4F, crab -> CoconutCrabModel.SCALE, crab -> "coconut_crab/" + crab.getCoat())
                    .carrying(context, CoconutCrabEntity::getCarried, 0.5F, CoconutCrabModel::translateToClaws));
            event.registerEntityRenderer(Islands.BOOBY.get(), context -> {
                var renderer = bird(context, new BoobyModel(context.bakeLayer(BoobyModel.LAYER)), 0.3F, (BoobyEntity booby) -> "booby/" + (booby.isBaby() ? "chick" : booby.getKind()),
                        BoobyModel.SCALE);
                renderer.addLayer(new FeetLayer(renderer));
                return renderer;
            });
            event.registerEntityRenderer(Islands.FRIGATEBIRD.get(), context -> bird(context, new FrigatebirdModel(context.bakeLayer(FrigatebirdModel.LAYER)), 0.35F,
                    (FrigatebirdEntity frigatebird) -> "frigatebird/" + (frigatebird.isBaby() ? "chick" : frigatebird.getKind()), FrigatebirdModel.SCALE));
        });
    }

    private static <T extends ShoreBird, M extends ShoreBirdModel<T>> CoatRenderer<T, M> bird(EntityRendererProvider.Context context, M model, float shadow,
            Function<T, String> coat, double size) {
        CoatRenderer<T, M> renderer = new CoatRenderer<>(context, model, shadow, coat, bird -> bird.isBaby() ? size * YOUNG : size);
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), ShoreBird::getCarried, 0.7F));
        return renderer;
    }

    /** How blue {@code booby}'s feet are. */
    static int feetColor(BoobyEntity booby) {
        return booby.isBaby() ? PALE_FEET : FastColor.ARGB32.lerp(booby.getBlue(), PALE_FEET, BLUE_FEET);
    }

    /** A booby's feet, as blue as it's well fed. */
    private static final class FeetLayer extends RenderLayer<BoobyEntity, BoobyModel> {
        private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/booby/feet.png");

        FeetLayer(RenderLayerParent<BoobyEntity, BoobyModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, BoobyEntity booby, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!booby.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, LivingEntityRenderer.getOverlayCoords(booby, 0.0F),
                        feetColor(booby));
            }
        }
    }
}
