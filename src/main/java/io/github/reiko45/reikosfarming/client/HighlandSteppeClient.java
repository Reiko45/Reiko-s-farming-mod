package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.highland.ChinchillaEntity;
import io.github.reiko45.reikosfarming.highland.CondorEntity;
import io.github.reiko45.reikosfarming.highland.CondorGliderItem;
import io.github.reiko45.reikosfarming.highland.Highlands;
import io.github.reiko45.reikosfarming.highland.SpectacledBearEntity;
import io.github.reiko45.reikosfarming.highland.VicunaEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.steppe.GreatBustardEntity;
import io.github.reiko45.reikosfarming.steppe.MarbledPolecatEntity;
import io.github.reiko45.reikosfarming.steppe.SaigaEntity;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.steppe.WildHorseEntity;
import java.util.function.Function;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The high mountains' and the steppe's animals on the client: their models and renderers, what the condor has in its bill and the spectacled bear
 * in its paws, and the wings of a Condor Glider over whoever's hanging from it.
 */
public final class HighlandSteppeClient {
    /** Both arms up, holding on to the glider's bar, added to vanilla's arm poses (see {@code META-INF/enumextensions.json}). */
    public static final EnumProxy<HumanoidModel.ArmPose> GLIDING = new EnumProxy<>(HumanoidModel.ArmPose.class, true,
            (IArmPoseTransformer) HighlandSteppeClient::hang);
    /** How big young ones are next to grown ones. */
    private static final double YOUNG = 0.52;
    /** What Fur Earmuffs look like on someone's head. Made again whenever the resources are loaded. */
    private static FurEarmuffsModel earmuffs;

    private HighlandSteppeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(CondorModel.LAYER, CondorModel::createBodyLayer);
            event.registerLayerDefinition(VicunaModel.LAYER, VicunaModel::createBodyLayer);
            event.registerLayerDefinition(ChinchillaModel.LAYER, ChinchillaModel::createBodyLayer);
            event.registerLayerDefinition(SpectacledBearModel.LAYER, SpectacledBearModel::createBodyLayer);
            event.registerLayerDefinition(SaigaModel.LAYER, SaigaModel::createBodyLayer);
            event.registerLayerDefinition(WildHorseModel.LAYER, WildHorseModel::createBodyLayer);
            event.registerLayerDefinition(MarbledPolecatModel.LAYER, MarbledPolecatModel::createBodyLayer);
            event.registerLayerDefinition(GreatBustardModel.LAYER, GreatBustardModel::createBodyLayer);
            event.registerLayerDefinition(CondorGliderModel.LAYER, CondorGliderModel::createBodyLayer);
            event.registerLayerDefinition(FurEarmuffsModel.LAYER, FurEarmuffsModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Highlands.CONDOR.get(),
                    context -> bird(context, new CondorModel(context.bakeLayer(CondorModel.LAYER)), 0.55F, CondorEntity::coat, CondorModel.SCALE));
            event.registerEntityRenderer(Highlands.VICUNA.get(), context -> new CoatRenderer<VicunaEntity, VicunaModel>(context,
                    new VicunaModel(context.bakeLayer(VicunaModel.LAYER)), 0.45F, vicuna -> "vicuna/" + vicuna.coatName(),
                    vicuna -> VicunaModel.SCALE * (vicuna.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Highlands.CHINCHILLA.get(), context -> new CoatRenderer<ChinchillaEntity, ChinchillaModel>(context,
                    new ChinchillaModel(context.bakeLayer(ChinchillaModel.LAYER)), 0.22F, chinchilla -> "chinchilla/" + chinchilla.variantName(),
                    chinchilla -> ChinchillaModel.SCALE * (chinchilla.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Highlands.SPECTACLED_BEAR.get(), context -> {
                var renderer = new CoatRenderer<SpectacledBearEntity, SpectacledBearModel>(context,
                        new SpectacledBearModel(context.bakeLayer(SpectacledBearModel.LAYER)), 0.7F, bear -> "spectacled_bear/" + bear.coat(),
                        bear -> SpectacledBearModel.SCALE * (bear.isBaby() ? YOUNG : 1.0));
                renderer.addLayer(new MealLayer(renderer, context.getItemRenderer()));
                return renderer;
            });
            event.registerEntityRenderer(Steppes.SAIGA.get(), context -> new CoatRenderer<SaigaEntity, SaigaModel>(context,
                    new SaigaModel(context.bakeLayer(SaigaModel.LAYER)), 0.5F, SaigaEntity::look, saiga -> SaigaModel.SCALE * (saiga.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Steppes.WILD_HORSE.get(), context -> new CoatRenderer<WildHorseEntity, WildHorseModel>(context,
                    new WildHorseModel(context.bakeLayer(WildHorseModel.LAYER)), 0.7F, horse -> "wild_horse/" + horse.coat(),
                    horse -> WildHorseModel.SCALE * (horse.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Steppes.MARBLED_POLECAT.get(), context -> new CoatRenderer<MarbledPolecatEntity, MarbledPolecatModel>(context,
                    new MarbledPolecatModel(context.bakeLayer(MarbledPolecatModel.LAYER)), 0.22F, polecat -> "marbled_polecat/" + polecat.variantName(),
                    polecat -> MarbledPolecatModel.SCALE * (polecat.isBaby() ? YOUNG : 1.0)));
            event.registerEntityRenderer(Steppes.GREAT_BUSTARD.get(), context -> bird(context,
                    new GreatBustardModel(context.bakeLayer(GreatBustardModel.LAYER)), 0.5F, GreatBustardEntity::coat, GreatBustardModel.SCALE));
        });
        modEventBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            earmuffs = new FurEarmuffsModel(event.getEntityModels().bakeLayer(FurEarmuffsModel.LAYER));
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new GliderLayer(renderer, new CondorGliderModel(event.getEntityModels().bakeLayer(CondorGliderModel.LAYER))));
                }
            }
        });
        modEventBus.addListener((RegisterClientExtensionsEvent event) -> {
            event.registerItem(new IClientItemExtensions() {
                @Override
                public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                    return entity instanceof Player player && CondorGliderItem.isGliding(player) ? GLIDING.getValue() : null;
                }
            }, Highlands.CONDOR_GLIDER.get());
            event.registerItem(new IClientItemExtensions() {
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                    return earmuffs == null ? original : earmuffs;
                }
            }, Highlands.FUR_EARMUFFS.get());
        });
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(Highlands.CONDOR_GLIDER.get(),
                ReikosFarming.id("open"), (stack, level, entity, seed) -> entity instanceof Player player && CondorGliderItem.isGliding(player)
                        && (stack == player.getMainHandItem() || stack == player.getOffhandItem()) ? 1.0F : 0.0F)));
    }

    /** Both hands up on the bar over its bearer's head. */
    private static void hang(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        model.rightArm.xRot = -2.92F;
        model.leftArm.xRot = -2.92F;
        model.rightArm.yRot = 0.0F;
        model.leftArm.yRot = 0.0F;
        model.rightArm.zRot = 0.06F;
        model.leftArm.zRot = -0.06F;
    }

    private static <T extends ShoreBird, M extends ShoreBirdModel<T>> CoatRenderer<T, M> bird(EntityRendererProvider.Context context, M model, float shadow,
            Function<T, String> coat, double size) {
        CoatRenderer<T, M> renderer = new CoatRenderer<>(context, model, shadow, coat, bird -> bird.isBaby() ? size * YOUNG : size);
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), ShoreBird::getCarried, 0.8F));
        return renderer;
    }

    /** The fruit between a spectacled bear's paws. */
    private static final class MealLayer extends RenderLayer<SpectacledBearEntity, SpectacledBearModel> {
        private final ItemRenderer items;

        MealLayer(RenderLayerParent<SpectacledBearEntity, SpectacledBearModel> parent, ItemRenderer items) {
            super(parent);
            this.items = items;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, SpectacledBearEntity bear, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack meal = bear.getMeal();
            if (meal.isEmpty() || bear.isInvisible()) {
                return;
            }
            pose.pushPose();
            getParentModel().translateToPaws(pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            pose.scale(0.62F, 0.62F, 0.62F);
            items.renderStatic(bear, meal, ItemDisplayContext.FIXED, false, pose, buffers, bear.level(), light, OverlayTexture.NO_OVERLAY, bear.getId());
            pose.popPose();
        }
    }

    /** The wings over somebody hanging from a Condor Glider. */
    private static final class GliderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/condor_glider.png");

        private final CondorGliderModel wings;

        GliderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, CondorGliderModel wings) {
            super(parent);
            this.wings = wings;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!CondorGliderItem.isGliding(player) || player.isInvisible()) {
                return;
            }
            wings.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            wings.renderToBuffer(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        }
    }
}
