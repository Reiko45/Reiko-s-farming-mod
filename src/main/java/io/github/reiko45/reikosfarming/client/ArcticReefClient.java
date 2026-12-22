package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.ArcticHareEntity;
import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.arctic.BelugaEntity;
import io.github.reiko45.reikosfarming.arctic.NarwhalEntity;
import io.github.reiko45.reikosfarming.arctic.SnowyOwlEntity;
import io.github.reiko45.reikosfarming.arctic.WalrusEntity;
import io.github.reiko45.reikosfarming.reef.HermitCrabEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishBucketItem;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import io.github.reiko45.reikosfarming.reef.JellyfishLampBlock;
import io.github.reiko45.reikosfarming.reef.OctopusEntity;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.reef.StarfishEntity;
import io.github.reiko45.reikosfarming.reef.StingrayEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The animals of the far north, the reef and the tide pools on the client: their models and renderers, and what's drawn of the blocks. */
public final class ArcticReefClient {
    /** Which jellyfish is in a bucket or a lamp, as item models ask for it: 0 is none, and then each kind a tenth more. */
    public static final ResourceLocation KIND = ReikosFarming.id("jellyfish");
    /** How much smaller than its mother a young one is, and a walrus cow than a bull. */
    private static final float YOUNG = 0.5F;
    private static final float COW = 0.84F;

    private ArcticReefClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WalrusModel.LAYER, WalrusModel::createBodyLayer);
            event.registerLayerDefinition(NarwhalModel.LAYER, NarwhalModel::createBodyLayer);
            event.registerLayerDefinition(BelugaModel.LAYER, BelugaModel::createBodyLayer);
            event.registerLayerDefinition(ArcticHareModel.LAYER, ArcticHareModel::createBodyLayer);
            event.registerLayerDefinition(SnowyOwlModel.LAYER, SnowyOwlModel::createBodyLayer);
            event.registerLayerDefinition(OctopusModel.LAYER, OctopusModel::createBodyLayer);
            event.registerLayerDefinition(JellyfishModel.LAYER, JellyfishModel::createBodyLayer);
            event.registerLayerDefinition(StingrayModel.LAYER, StingrayModel::createBodyLayer);
            event.registerLayerDefinition(StarfishModel.LAYER, StarfishModel::createBodyLayer);
            event.registerLayerDefinition(HermitCrabModel.LAYER, HermitCrabModel::createBodyLayer);
            event.registerLayerDefinition(ShellWindChimeRenderer.LAYER, ShellWindChimeRenderer::createChimeLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ArcticLife.WALRUS.get(), context -> new ScaledMobRenderer<WalrusEntity, WalrusModel>(context,
                    new WalrusModel(context.bakeLayer(WalrusModel.LAYER)), 1.1F, ArcticReefClient::walrusCoat,
                    walrus -> WalrusModel.SCALE * (walrus.isBaby() ? YOUNG : walrus.isBull() ? 1.0F : COW)));
            event.registerEntityRenderer(ArcticLife.NARWHAL.get(), context -> new ScaledMobRenderer<NarwhalEntity, NarwhalModel>(context,
                    new NarwhalModel(context.bakeLayer(NarwhalModel.LAYER)), 0.9F, NarwhalEntity::coat,
                    narwhal -> narwhal.isBaby() ? NarwhalModel.SCALE * YOUNG : NarwhalModel.SCALE));
            event.registerEntityRenderer(ArcticLife.BELUGA.get(), ArcticReefClient::beluga);
            event.registerEntityRenderer(ArcticLife.ARCTIC_HARE.get(), context -> new ScaledMobRenderer<ArcticHareEntity, ArcticHareModel>(context,
                    new ArcticHareModel(context.bakeLayer(ArcticHareModel.LAYER)), 0.7F, ArcticHareEntity::coat,
                    hare -> hare.isBaby() ? ArcticHareModel.SCALE * YOUNG : ArcticHareModel.SCALE));
            event.registerEntityRenderer(ArcticLife.SNOWY_OWL.get(), context -> new ScaledMobRenderer<SnowyOwlEntity, SnowyOwlModel>(context,
                    new SnowyOwlModel(context.bakeLayer(SnowyOwlModel.LAYER)), 0.6F, SnowyOwlEntity::coat,
                    owl -> SnowyOwlModel.SCALE * (owl.isBaby() ? 0.6F : owl.isMale() ? 0.92F : 1.0F)));
            event.registerEntityRenderer(ReefLife.OCTOPUS.get(), ArcticReefClient::octopus);
            event.registerEntityRenderer(ReefLife.JELLYFISH.get(), ArcticReefClient::jellyfish);
            event.registerEntityRenderer(ReefLife.STINGRAY.get(), ArcticReefClient::stingray);
            event.registerEntityRenderer(ReefLife.STARFISH.get(), StarfishRenderer::new);
            event.registerEntityRenderer(ReefLife.HERMIT_CRAB.get(), context -> new ScaledMobRenderer<HermitCrabEntity, HermitCrabModel>(context,
                    new HermitCrabModel(context.bakeLayer(HermitCrabModel.LAYER)), 0.5F, crab -> "hermit_crab",
                    crab -> crab.isBaby() ? HermitCrabModel.SCALE * YOUNG : HermitCrabModel.SCALE));
            event.registerBlockEntityRenderer(ReefLife.LAMP_BLOCK_ENTITY.get(), JellyfishLampRenderer::new);
            event.registerBlockEntityRenderer(ReefLife.CHIME_BLOCK_ENTITY.get(), ShellWindChimeRenderer::new);
        });
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(ReefLife.JELLYFISH_BUCKET.get(), KIND, (stack, level, entity, seed) -> kindProperty(JellyfishBucketItem.kindIn(stack)));
            ItemProperties.register(ReefLife.JELLYFISH_LAMP_ITEM.get(), KIND, (stack, level, entity, seed) -> {
                JellyfishLampBlock.Guest guest = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(JellyfishLampBlock.GUEST);
                return guest == null || guest.kind() == null ? 0.0F : kindProperty(guest.kind());
            });
        }));
    }

    /** What {@link #KIND} is for a {@code kind}. */
    public static float kindProperty(JellyfishEntity.Kind kind) {
        return (kind.ordinal() + 1) / 10.0F;
    }

    /** With its eyes shut, once it has settled down in the sun. */
    private static String walrusCoat(WalrusEntity walrus) {
        return walrus.lie(1.0F) > 0.9F ? walrus.coat() + "_asleep" : walrus.coat();
    }

    private static ScaledMobRenderer<BelugaEntity, BelugaModel> beluga(EntityRendererProvider.Context context) {
        ScaledMobRenderer<BelugaEntity, BelugaModel> renderer = new ScaledMobRenderer<>(context, new BelugaModel(context.bakeLayer(BelugaModel.LAYER)), 0.9F,
                BelugaEntity::coat, beluga -> beluga.isBaby() ? BelugaModel.SCALE * YOUNG : BelugaModel.SCALE);
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), BelugaEntity::getCarried, 1.0F));
        return renderer;
    }

    private static ScaledMobRenderer<OctopusEntity, OctopusModel> octopus(EntityRendererProvider.Context context) {
        ScaledMobRenderer<OctopusEntity, OctopusModel> renderer = new ScaledMobRenderer<>(context, new OctopusModel(context.bakeLayer(OctopusModel.LAYER)), 0.8F,
                octopus -> "octopus/skin", octopus -> octopus.isBaby() ? OctopusModel.SCALE * YOUNG : OctopusModel.SCALE);
        renderer.addLayer(new OctopusEyesLayer(renderer));
        return renderer;
    }

    private static ScaledMobRenderer<JellyfishEntity, JellyfishModel> jellyfish(EntityRendererProvider.Context context) {
        ScaledMobRenderer<JellyfishEntity, JellyfishModel> renderer = new ScaledMobRenderer<>(context, new JellyfishModel(context.bakeLayer(JellyfishModel.LAYER)), 0.0F,
                ArcticReefClient::jellyfishTexture, jellyfish -> JellyfishModel.SCALE) {
            /** You can see right through it. */
            @Override
            protected RenderType getRenderType(JellyfishEntity jellyfish, boolean visible, boolean translucent, boolean glowing) {
                return visible && !glowing ? RenderType.entityTranslucent(getTextureLocation(jellyfish)) : super.getRenderType(jellyfish, visible, translucent, glowing);
            }
        };
        renderer.addLayer(new JellyfishGlowLayer(renderer));
        return renderer;
    }

    private static String jellyfishTexture(JellyfishEntity jellyfish) {
        return "jellyfish/" + jellyfish.getKind().getSerializedName();
    }

    private static ScaledMobRenderer<StingrayEntity, StingrayModel> stingray(EntityRendererProvider.Context context) {
        ScaledMobRenderer<StingrayEntity, StingrayModel> renderer = new ScaledMobRenderer<>(context, new StingrayModel(context.bakeLayer(StingrayModel.LAYER)), 0.8F,
                ray -> "stingray/" + ray.getKind().getSerializedName(), ray -> ray.isBaby() ? StingrayModel.SCALE * YOUNG : StingrayModel.SCALE);
        renderer.addLayer(new StingraySandLayer(renderer));
        return renderer;
    }

    /** A starfish, flat against whatever it's holding on to. */
    private static final class StarfishRenderer extends ScaledMobRenderer<StarfishEntity, StarfishModel> {
        StarfishRenderer(EntityRendererProvider.Context context) {
            super(context, new StarfishModel(context.bakeLayer(StarfishModel.LAYER)), 0.0F, starfish -> "starfish/" + starfish.getColour().getSerializedName(),
                    starfish -> StarfishModel.SCALE);
        }

        @Override
        protected void setupRotations(StarfishEntity starfish, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            pose.mulPose(starfish.getFace().getOpposite().getRotation());
            pose.mulPose(Axis.YP.rotationDegrees(starfish.getTurn()));
        }
    }
}
