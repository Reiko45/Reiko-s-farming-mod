package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.BighornEntity;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.desert.RoadrunnerEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Draws the animals of the mountains and the desert, each in its coat ({@code textures/entity/<kind>/<coat>.png}), a young one at
 * half size. (The snow leopard, which shuts its eyes to sleep, has a {@link PredatorRenderer}.) {@link #register} sets them all up.
 */
public class HighAndDryRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private static final float YOUNG_SCALE = 0.5F;

    private final String kind;
    private final Function<T, String> coat;
    private final float scale;
    private final float shadow;
    private final Map<String, ResourceLocation> textures = new HashMap<>();

    public HighAndDryRenderer(EntityRendererProvider.Context context, M model, String kind, Function<T, String> coat, float scale, float shadow) {
        super(context, model, shadow);
        this.kind = kind;
        this.coat = coat;
        this.scale = scale;
        this.shadow = shadow;
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BighornModel.RAM, BighornModel::createRamLayer);
            event.registerLayerDefinition(BighornModel.EWE, BighornModel::createEweLayer);
            event.registerLayerDefinition(MountainGoatModel.LAYER, MountainGoatModel::createBodyLayer);
            event.registerLayerDefinition(MarmotModel.LAYER, MarmotModel::createBodyLayer);
            event.registerLayerDefinition(SnowLeopardModel.LAYER, SnowLeopardModel::createBodyLayer);
            event.registerLayerDefinition(MeerkatModel.LAYER, MeerkatModel::createBodyLayer);
            event.registerLayerDefinition(RoadrunnerModel.LAYER, RoadrunnerModel::createBodyLayer);
            event.registerLayerDefinition(TortoiseModel.LAYER, TortoiseModel::createBodyLayer);
            event.registerLayerDefinition(RattlesnakeModel.LAYER, RattlesnakeModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(CragAnimals.BIGHORN.get(), Bighorn::new);
            event.registerEntityRenderer(CragAnimals.MOUNTAIN_GOAT.get(), context -> new HighAndDryRenderer<>(context,
                    new MountainGoatModel(context.bakeLayer(MountainGoatModel.LAYER)), "mountain_goat", goat -> goat.coatName(),
                    MountainGoatModel.SCALE, 0.5F));
            event.registerEntityRenderer(CragAnimals.MARMOT.get(), context -> new HighAndDryRenderer<>(context,
                    new MarmotModel(context.bakeLayer(MarmotModel.LAYER)), "marmot", marmot -> marmot.coatName(), MarmotModel.SCALE, 0.25F));
            event.registerEntityRenderer(CragAnimals.SNOW_LEOPARD.get(), context -> new PredatorRenderer<>(context,
                    new SnowLeopardModel(context.bakeLayer(SnowLeopardModel.LAYER)), "snow_leopard", SnowLeopardModel.SCALE, 0.45F));
            event.registerEntityRenderer(DesertAnimals.MEERKAT.get(), context -> new HighAndDryRenderer<>(context,
                    new MeerkatModel(context.bakeLayer(MeerkatModel.LAYER)), "meerkat", meerkat -> meerkat.coatName(), MeerkatModel.SCALE, 0.18F));
            event.registerEntityRenderer(DesertAnimals.ROADRUNNER.get(), context -> {
                var renderer = new HighAndDryRenderer<>(context, new RoadrunnerModel(context.bakeLayer(RoadrunnerModel.LAYER)), "roadrunner",
                        RoadrunnerEntity::coatName, RoadrunnerModel.SCALE, 0.2F);
                renderer.addLayer(new BeakLayer(renderer, context.getItemInHandRenderer()));
                return renderer;
            });
            event.registerEntityRenderer(DesertAnimals.TORTOISE.get(), context -> new HighAndDryRenderer<>(context,
                    new TortoiseModel(context.bakeLayer(TortoiseModel.LAYER)), "tortoise", tortoise -> tortoise.coatName(), TortoiseModel.SCALE, 0.4F));
            event.registerEntityRenderer(DesertAnimals.RATTLESNAKE.get(), context -> new HighAndDryRenderer<>(context,
                    new RattlesnakeModel(context.bakeLayer(RattlesnakeModel.LAYER)), "rattlesnake", snake -> snake.coatName(),
                    RattlesnakeModel.SCALE, 0.25F));
        });
        // A Shepherd's Horn goes up to the lips while it's being blown, like a goat horn.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(CragAnimals.SHEPHERDS_HORN.get(),
                ReikosFarming.id("tooting"), (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack
                        ? 1.0F : 0.0F)));
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return textures.computeIfAbsent(coat.apply(animal), name -> ReikosFarming.id("textures/entity/" + kind + "/" + name + ".png"));
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float size = animal.isBaby() ? scale * YOUNG_SCALE : scale;
        pose.scale(size, size, size);
    }

    @Override
    public void render(T animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? shadow * YOUNG_SCALE : shadow;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }

    /** A ram, with his great horns, or an ewe; a lamb of either sort looks like its mother. */
    private static final class Bighorn extends HighAndDryRenderer<BighornEntity, BighornModel> {
        private final BighornModel ram;
        private final BighornModel ewe;

        Bighorn(EntityRendererProvider.Context context) {
            super(context, new BighornModel(context.bakeLayer(BighornModel.EWE)), "bighorn_sheep",
                    sheep -> (isRam(sheep) ? "ram_" : "ewe_") + sheep.coatName(), BighornModel.SCALE, 0.55F);
            this.ewe = model;
            this.ram = new BighornModel(context.bakeLayer(BighornModel.RAM));
        }

        private static boolean isRam(BighornEntity sheep) {
            return sheep.isRam() && !sheep.isBaby();
        }

        @Override
        public void render(BighornEntity sheep, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            model = isRam(sheep) ? ram : ewe;
            super.render(sheep, entityYaw, partialTick, pose, buffers, light);
        }
    }

    /** The present a roadrunner's bringing, held in its beak. */
    private static final class BeakLayer extends RenderLayer<RoadrunnerEntity, RoadrunnerModel> {
        private final ItemInHandRenderer itemInHandRenderer;

        BeakLayer(RenderLayerParent<RoadrunnerEntity, RoadrunnerModel> parent, ItemInHandRenderer itemInHandRenderer) {
            super(parent);
            this.itemInHandRenderer = itemInHandRenderer;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, RoadrunnerEntity bird, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack held = bird.getMainHandItem();
            if (held.isEmpty()) {
                return;
            }
            pose.pushPose();
            getParentModel().translateToBeak(pose);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.translate(0.0F, -0.2F, 0.0F);
            pose.scale(0.8F, 0.8F, 0.8F);
            itemInHandRenderer.renderItem(bird, held, ItemDisplayContext.GROUND, false, pose, buffers, light);
            pose.popPose();
        }
    }
}
