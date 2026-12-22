package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.AnglerfishEntity;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.GiantSquidEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterItem;
import io.github.reiko45.reikosfarming.deepsea.MorayEntity;
import io.github.reiko45.reikosfarming.river.ElectricEelEntity;
import io.github.reiko45.reikosfarming.river.ManateeEntity;
import io.github.reiko45.reikosfarming.river.PiranhaEntity;
import io.github.reiko45.reikosfarming.river.RiverDolphinEntity;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.river.SturgeonEntity;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The animals of the rivers and the deep on the client: their models and renderers, and what's drawn of the blocks and of the Angler Cap. */
public final class RiverDeepClient {
    /** What colour a lobster is, as item models ask for it: a tenth for each. */
    public static final ResourceLocation LOBSTER = ReikosFarming.id("lobster");
    /** How much smaller than its mother a young one is. */
    private static final float YOUNG = 0.5F;
    /** A sturgeon's fry are tiny, and the males never get as big as the females. */
    private static final float FRY = 0.3F;
    private static final float MALE_STURGEON = 0.86F;

    private RiverDeepClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(ManateeModel.LAYER, ManateeModel::createBodyLayer);
            event.registerLayerDefinition(RiverDolphinModel.LAYER, RiverDolphinModel::createBodyLayer);
            event.registerLayerDefinition(PiranhaModel.LAYER, PiranhaModel::createBodyLayer);
            event.registerLayerDefinition(ElectricEelModel.LAYER, ElectricEelModel::createBodyLayer);
            event.registerLayerDefinition(SturgeonModel.LAYER, SturgeonModel::createBodyLayer);
            event.registerLayerDefinition(AnglerfishModel.LAYER, AnglerfishModel::createBodyLayer);
            event.registerLayerDefinition(GiantSquidModel.LAYER, GiantSquidModel::createBodyLayer);
            event.registerLayerDefinition(MorayModel.LAYER, MorayModel::createBodyLayer);
            event.registerLayerDefinition(LobsterModel.LAYER, LobsterModel::createBodyLayer);
            event.registerLayerDefinition(LobsterBuoyRenderer.LAYER, LobsterBuoyRenderer::createBuoyLayer);
            event.registerLayerDefinition(AnglerCapModel.LAYER, AnglerCapModel::createLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(RiverLife.MANATEE.get(), context -> new ScaledMobRenderer<ManateeEntity, ManateeModel>(context,
                    new ManateeModel(context.bakeLayer(ManateeModel.LAYER)), 1.0F, ManateeEntity::coat, manatee -> manatee.isBaby() ? ManateeModel.SCALE * YOUNG : ManateeModel.SCALE));
            event.registerEntityRenderer(RiverLife.RIVER_DOLPHIN.get(), RiverDeepClient::riverDolphin);
            event.registerEntityRenderer(RiverLife.PIRANHA.get(), context -> new FishRenderer<PiranhaEntity, PiranhaModel>(context,
                    new PiranhaModel(context.bakeLayer(PiranhaModel.LAYER)), 0.5F, piranha -> "piranha/" + piranha.getVariant().getSerializedName(), piranha -> PiranhaModel.SCALE));
            event.registerEntityRenderer(RiverLife.ELECTRIC_EEL.get(), context -> new ScaledMobRenderer<ElectricEelEntity, ElectricEelModel>(context,
                    new ElectricEelModel(context.bakeLayer(ElectricEelModel.LAYER)), 0.6F, eel -> "electric_eel/eel", eel -> ElectricEelModel.SCALE));
            event.registerEntityRenderer(RiverLife.STURGEON.get(), context -> new FishRenderer<SturgeonEntity, SturgeonModel>(context,
                    new SturgeonModel(context.bakeLayer(SturgeonModel.LAYER)), 0.7F, sturgeon -> "sturgeon/" + sturgeon.getCoat().getSerializedName(),
                    sturgeon -> SturgeonModel.SCALE * (sturgeon.isFry() ? FRY : sturgeon.isFemale() ? 1.0F : MALE_STURGEON)));
            event.registerEntityRenderer(DeepSea.ANGLERFISH.get(), RiverDeepClient::anglerfish);
            event.registerEntityRenderer(DeepSea.GIANT_SQUID.get(), context -> new ScaledMobRenderer<GiantSquidEntity, GiantSquidModel>(context,
                    new GiantSquidModel(context.bakeLayer(GiantSquidModel.LAYER)), 0.7F, squid -> "giant_squid/giant", squid -> GiantSquidModel.SCALE));
            event.registerEntityRenderer(DeepSea.MORAY.get(), context -> new ScaledMobRenderer<MorayEntity, MorayModel>(context,
                    new MorayModel(context.bakeLayer(MorayModel.LAYER)), 0.6F, moray -> "moray/" + moray.getKind().getSerializedName(),
                    moray -> moray.isBaby() ? MorayModel.SCALE * YOUNG : MorayModel.SCALE));
            event.registerEntityRenderer(DeepSea.LOBSTER.get(), context -> new ScaledMobRenderer<LobsterEntity, LobsterModel>(context,
                    new LobsterModel(context.bakeLayer(LobsterModel.LAYER)), 0.7F, lobster -> "lobster/" + lobster.getVariant().getSerializedName(),
                    lobster -> lobster.isBaby() ? LobsterModel.SCALE * YOUNG : LobsterModel.SCALE));
            event.registerBlockEntityRenderer(RiverLife.EEL_TANK_BLOCK_ENTITY.get(), EelTankRenderer::new);
            event.registerBlockEntityRenderer(DeepSea.LOBSTER_POT_BLOCK_ENTITY.get(), LobsterPotRenderer::new);
            event.registerBlockEntityRenderer(DeepSea.LOBSTER_BUOY_BLOCK_ENTITY.get(), LobsterBuoyRenderer::new);
        });
        modEventBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private AnglerCapModel cap;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (cap == null) {
                    cap = new AnglerCapModel(Minecraft.getInstance().getEntityModels().bakeLayer(AnglerCapModel.LAYER));
                }
                return cap;
            }
        }, DeepSea.ANGLER_CAP.get()));
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                ItemProperties.register(DeepSea.LOBSTER_ITEM.get(), LOBSTER, (stack, level, entity, seed) -> lobsterProperty(LobsterItem.variant(stack)))));
    }

    /** What {@link #LOBSTER} is for a {@code variant}. */
    public static float lobsterProperty(LobsterEntity.Variant variant) {
        return variant.ordinal() / 10.0F;
    }

    private static ScaledMobRenderer<RiverDolphinEntity, RiverDolphinModel> riverDolphin(EntityRendererProvider.Context context) {
        ScaledMobRenderer<RiverDolphinEntity, RiverDolphinModel> renderer = new ScaledMobRenderer<>(context,
                new RiverDolphinModel(context.bakeLayer(RiverDolphinModel.LAYER)), 0.8F, RiverDolphinEntity::coat,
                dolphin -> dolphin.isBaby() ? RiverDolphinModel.SCALE * YOUNG : RiverDolphinModel.SCALE);
        renderer.addLayer(new MouthItemLayer<>(renderer, context.getItemInHandRenderer(), RiverDolphinEntity::getCarried, 1.0F));
        return renderer;
    }

    /** With her light shining, whatever the dark's like. */
    private static ScaledMobRenderer<AnglerfishEntity, AnglerfishModel> anglerfish(EntityRendererProvider.Context context) {
        ScaledMobRenderer<AnglerfishEntity, AnglerfishModel> renderer = new ScaledMobRenderer<>(context,
                new AnglerfishModel(context.bakeLayer(AnglerfishModel.LAYER)), 0.7F, angler -> "anglerfish/angler",
                angler -> angler.isBaby() ? AnglerfishModel.SCALE * YOUNG : AnglerfishModel.SCALE);
        RenderType glow = RenderType.eyes(ReikosFarming.id("textures/entity/anglerfish/glow.png"));
        renderer.addLayer(new EyesLayer<>(renderer) {
            @Override
            public RenderType renderType() {
                return glow;
            }

            /** With her light gone there's nothing to light up her face. */
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, AnglerfishEntity angler, float limbSwing, float limbSwingAmount, float partialTick,
                    float ageInTicks, float netHeadYaw, float headPitch) {
                if (angler.hasLure()) {
                    super.render(pose, buffers, light, angler, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
        return renderer;
    }

    /** A fish: out of the water it lies on its side and flops, like a cod. */
    private static final class FishRenderer<T extends Mob, M extends EntityModel<T>> extends ScaledMobRenderer<T, M> {
        FishRenderer(EntityRendererProvider.Context context, M model, float shadow, Function<T, String> texture, ToDoubleFunction<T> scale) {
            super(context, model, shadow, texture, scale);
        }

        @Override
        protected void setupRotations(T fish, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            super.setupRotations(fish, pose, bob, yBodyRot, partialTick, scale);
            if (!fish.isInWater()) {
                pose.translate(0.1F, 0.1F, -0.1F);
                pose.mulPose(Axis.ZP.rotationDegrees(90.0F + Mth.sin(bob * 0.6F) * 6.0F));
            }
        }
    }
}
