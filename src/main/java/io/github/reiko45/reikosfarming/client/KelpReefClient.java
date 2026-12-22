package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.client.RiverDeepClient.FishRenderer;
import io.github.reiko45.reikosfarming.coralreef.CleanerShrimpEntity;
import io.github.reiko45.reikosfarming.coralreef.ClownfishEntity;
import io.github.reiko45.reikosfarming.coralreef.CoralReef;
import io.github.reiko45.reikosfarming.coralreef.LionfishEntity;
import io.github.reiko45.reikosfarming.coralreef.ParrotfishEntity;
import io.github.reiko45.reikosfarming.kelpcoast.CuttlefishEntity;
import io.github.reiko45.reikosfarming.kelpcoast.KelpCoast;
import io.github.reiko45.reikosfarming.kelpcoast.SeaLionEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SeaOtterEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinEntity;
import io.github.reiko45.reikosfarming.kelpcoast.SunfishEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The animals of the kelp coast and the coral reef on the client: their models and renderers. */
public final class KelpReefClient {
    /** How much smaller than its mother a young one is, a sea lion cow than a bull, and a sunfish's fry than what it'll come to. */
    private static final float YOUNG = 0.5F;
    private static final float COW = 0.8F;
    private static final float FRY = 0.2F;

    private KelpReefClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(SeaOtterModel.LAYER, SeaOtterModel::createBodyLayer);
            event.registerLayerDefinition(SeaLionModel.LAYER, SeaLionModel::createBodyLayer);
            event.registerLayerDefinition(CuttlefishModel.LAYER, CuttlefishModel::createBodyLayer);
            event.registerLayerDefinition(SeaUrchinModel.LAYER, SeaUrchinModel::createShortLayer);
            event.registerLayerDefinition(SeaUrchinModel.LONG_LAYER, SeaUrchinModel::createLongLayer);
            event.registerLayerDefinition(SunfishModel.LAYER, SunfishModel::createBodyLayer);
            event.registerLayerDefinition(ClownfishModel.LAYER, ClownfishModel::createBodyLayer);
            event.registerLayerDefinition(LionfishModel.LAYER, LionfishModel::createBodyLayer);
            event.registerLayerDefinition(ParrotfishModel.LAYER, ParrotfishModel::createBodyLayer);
            event.registerLayerDefinition(CleanerShrimpModel.LAYER, CleanerShrimpModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(KelpCoast.SEA_OTTER.get(), KelpReefClient::seaOtter);
            event.registerEntityRenderer(KelpCoast.SEA_LION.get(), KelpReefClient::seaLion);
            event.registerEntityRenderer(KelpCoast.CUTTLEFISH.get(), KelpReefClient::cuttlefish);
            event.registerEntityRenderer(KelpCoast.SEA_URCHIN.get(), SeaUrchinRenderer::new);
            event.registerEntityRenderer(KelpCoast.SUNFISH.get(), context -> new ScaledMobRenderer<SunfishEntity, SunfishModel>(context,
                    new SunfishModel(context.bakeLayer(SunfishModel.LAYER)), 0.7F, SunfishEntity::coat, fish -> fish.isBaby() ? SunfishModel.SCALE * FRY : SunfishModel.SCALE));
            event.registerEntityRenderer(CoralReef.CLOWNFISH.get(), context -> new FishRenderer<ClownfishEntity, ClownfishModel>(context,
                    new ClownfishModel(context.bakeLayer(ClownfishModel.LAYER)), 0.4F, fish -> "clownfish/" + fish.getKind().getSerializedName(), fish -> ClownfishModel.SCALE));
            event.registerEntityRenderer(CoralReef.LIONFISH.get(), context -> new FishRenderer<LionfishEntity, LionfishModel>(context,
                    new LionfishModel(context.bakeLayer(LionfishModel.LAYER)), 0.6F, fish -> "lionfish/" + fish.getKind().getSerializedName(), fish -> LionfishModel.SCALE));
            event.registerEntityRenderer(CoralReef.PARROTFISH.get(), KelpReefClient::parrotfish);
            event.registerEntityRenderer(CoralReef.CLEANER_SHRIMP.get(), context -> new ScaledMobRenderer<CleanerShrimpEntity, CleanerShrimpModel>(context,
                    new CleanerShrimpModel(context.bakeLayer(CleanerShrimpModel.LAYER)), 0.3F, shrimp -> "cleaner_shrimp/" + shrimp.getKind().getSerializedName(),
                    shrimp -> shrimp.isBaby() ? CleanerShrimpModel.SCALE * YOUNG : CleanerShrimpModel.SCALE));
        });
    }

    private static ScaledMobRenderer<SeaOtterEntity, SeaOtterModel> seaOtter(EntityRendererProvider.Context context) {
        ScaledMobRenderer<SeaOtterEntity, SeaOtterModel> renderer = new ScaledMobRenderer<>(context, new SeaOtterModel(context.bakeLayer(SeaOtterModel.LAYER)), 0.7F,
                otter -> otter.isBaby() ? "sea_otter/pup" : "sea_otter/otter", otter -> otter.isBaby() ? SeaOtterModel.SCALE * YOUNG : SeaOtterModel.SCALE) {
            @Override
            public Vec3 getRenderOffset(SeaOtterEntity otter, float partialTick) {
                return super.getRenderOffset(otter, partialTick).add(0.0, otter.lift(partialTick), 0.0);
            }
        };
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), SeaOtterEntity::getCarried, 1.0F));
        return renderer;
    }

    private static ScaledMobRenderer<SeaLionEntity, SeaLionModel> seaLion(EntityRendererProvider.Context context) {
        ScaledMobRenderer<SeaLionEntity, SeaLionModel> renderer = new ScaledMobRenderer<>(context, new SeaLionModel(context.bakeLayer(SeaLionModel.LAYER)), 0.9F,
                SeaLionEntity::coat, lion -> SeaLionModel.SCALE * (lion.isBaby() ? YOUNG : lion.isBull() ? 1.0F : COW));
        // A ball on the end of its nose, or anything else in its mouth.
        renderer.addLayer(carried(renderer, context, false, 1.0F));
        renderer.addLayer(carried(renderer, context, true, 1.4F));
        return renderer;
    }

    /** Draws what {@code renderer}'s sea lion has in its mouth, only if it's a ball or only if it isn't, {@code scale} times the size it's dropped at. */
    private static MouthItemLayer<SeaLionEntity, SeaLionModel> carried(ScaledMobRenderer<SeaLionEntity, SeaLionModel> renderer, EntityRendererProvider.Context context,
            boolean ball, float scale) {
        return new MouthItemLayer<>(renderer, context.getItemInHandRenderer(),
                lion -> lion.getCarried().is(KelpCoast.BEACH_BALL.get()) == ball ? lion.getCarried() : ItemStack.EMPTY, scale);
    }

    private static ScaledMobRenderer<CuttlefishEntity, CuttlefishModel> cuttlefish(EntityRendererProvider.Context context) {
        ScaledMobRenderer<CuttlefishEntity, CuttlefishModel> renderer = new ScaledMobRenderer<>(context, new CuttlefishModel(context.bakeLayer(CuttlefishModel.LAYER)), 0.5F,
                KelpReefClient::cuttlefishCoat, cuttlefish -> cuttlefish.isBaby() ? CuttlefishModel.SCALE * YOUNG : CuttlefishModel.SCALE);
        renderer.addLayer(new CuttlefishEyesLayer(renderer));
        return renderer;
    }

    /** A flamboyant one shows its own colours, till it wants to look like something else. */
    private static String cuttlefishCoat(CuttlefishEntity cuttlefish) {
        String coat = "cuttlefish/" + cuttlefish.getKind().getSerializedName();
        return cuttlefish.getKind() == CuttlefishEntity.Kind.FLAMBOYANT && cuttlefish.getColour() != CuttlefishEntity.OWN ? coat + "_pale" : coat;
    }

    private static FishRenderer<ParrotfishEntity, ParrotfishModel> parrotfish(EntityRendererProvider.Context context) {
        FishRenderer<ParrotfishEntity, ParrotfishModel> renderer = new FishRenderer<>(context, new ParrotfishModel(context.bakeLayer(ParrotfishModel.LAYER)), 0.5F,
                ParrotfishEntity::coat, fish -> ParrotfishModel.SCALE);
        renderer.addLayer(new SleepingBubbleLayer(renderer));
        return renderer;
    }

    /** A sea urchin, on whatever it's holding on to, with short spines or long ones. */
    private static final class SeaUrchinRenderer extends ScaledMobRenderer<SeaUrchinEntity, SeaUrchinModel> {
        private final SeaUrchinModel shortSpined = getModel();
        private final SeaUrchinModel longSpined;

        SeaUrchinRenderer(EntityRendererProvider.Context context) {
            super(context, new SeaUrchinModel(context.bakeLayer(SeaUrchinModel.LAYER), false), 0.3F, urchin -> "sea_urchin/" + urchin.getKind().getSerializedName(),
                    urchin -> SeaUrchinModel.SCALE);
            longSpined = new SeaUrchinModel(context.bakeLayer(SeaUrchinModel.LONG_LAYER), true);
        }

        @Override
        public void render(SeaUrchinEntity urchin, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            model = urchin.getKind() == SeaUrchinEntity.Kind.LONG_SPINED ? longSpined : shortSpined;
            super.render(urchin, entityYaw, partialTick, pose, buffers, light);
        }

        @Override
        protected void setupRotations(SeaUrchinEntity urchin, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            pose.mulPose(urchin.getFace().getOpposite().getRotation());
            pose.mulPose(Axis.YP.rotationDegrees(urchin.getTurn()));
        }
    }
}
