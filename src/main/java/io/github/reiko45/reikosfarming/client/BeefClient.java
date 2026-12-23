package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beef.BeefGrade;
import io.github.reiko45.reikosfarming.beef.BeefGrades;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Beef cattle on the client: graded beef's grade stamp (a small shield in the grade's colour) on the item and a line in its
 * tooltip, raw beef and ribeye looking more marbled the better they grade, a Highland cow's shaggy coat and long horns, and the
 * humps, dewlaps, ears and horns of the zebu and the Ankole-Watusi ({@link ZebuFeaturesModel}). The ears, nose, udder and tail of the
 * farm breeds ({@link CattleFeaturesLayer}) go on with them.
 */
public final class BeefClient {
    private static final int STAMP_SIZE = 8;
    private static final IItemDecorator STAMP = BeefClient::drawStamp;

    private BeefClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BeefClient::registerDecorations);
        NeoForge.EVENT_BUS.addListener(BeefClient::onTooltip);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            for (Item beef : new Item[] {Items.BEEF, Butchery.RAW_RIBEYE.get()}) {
                ItemProperties.register(beef, BeefGrades.MODEL_PROPERTY, (stack, level, entity, seed) -> {
                    BeefGrade grade = BeefGrades.get(stack);
                    return grade == null ? 0.0F : grade.modelValue();
                });
            }
        }));
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HighlandCoatModel.LAYER, HighlandCoatModel::createLayer);
            event.registerLayerDefinition(ZebuFeaturesModel.LAYER, ZebuFeaturesModel::createLayer);
            event.registerLayerDefinition(CattleFeaturesModel.LAYER, CattleFeaturesModel::createLayer);
        });
        modEventBus.addListener(BeefClient::addCowLayers);
    }

    /**
     * Every item gets the stamp decorator, which draws only on graded beef: any food made of graded beef keeps its grade, and
     * which foods those are (other mods' too) isn't known when decorators are registered.
     */
    private static void registerDecorations(RegisterItemDecorationsEvent event) {
        for (Item item : BuiltInRegistries.ITEM) {
            event.register(item, STAMP);
        }
    }

    private static boolean drawStamp(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        BeefGrade grade = BeefGrades.get(stack);
        if (grade == null) {
            return false;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F); // above the item, like the stack count
        graphics.blitSprite(grade.sprite(), x, y, STAMP_SIZE, STAMP_SIZE);
        graphics.pose().popPose();
        return false;
    }

    private static void onTooltip(ItemTooltipEvent event) {
        BeefGrade grade = BeefGrades.get(event.getItemStack());
        if (grade != null && !event.getToolTip().isEmpty()) {
            event.getToolTip().add(1, Component.translatable("beef_grade.reikosfarming.tooltip", Component.translatable(grade.translationKey()))
                    .withColor(grade.rgb()));
        }
    }

    private static void addCowLayers(EntityRenderersEvent.AddLayers event) {
        LivingEntityRenderer<Cow, CowModel<Cow>> renderer = event.getRenderer(EntityType.COW);
        if (renderer != null) {
            renderer.addLayer(new HighlandCoatLayer(renderer, event.getEntityModels()));
            renderer.addLayer(new ZebuFeaturesLayer(renderer, event.getEntityModels()));
            renderer.addLayer(new CattleFeaturesLayer(renderer, event.getEntityModels()));
        }
    }

    /** The humps, dewlaps, ears and horns of a zebu (Brahman, Gir, Nelore) or an Ankole-Watusi, over its skin. */
    public static final class ZebuFeaturesLayer extends RenderLayer<Cow, CowModel<Cow>> {
        private static final java.util.Map<AnimalBreed, ResourceLocation> TEXTURES = new java.util.EnumMap<>(AnimalBreed.class);
        private final ZebuFeaturesModel model;

        static {
            for (AnimalBreed breed : AnimalBreed.values()) {
                if (ZebuFeaturesModel.hasFeatures(breed)) {
                    TEXTURES.put(breed, ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_features.png"));
                }
            }
        }

        public ZebuFeaturesLayer(RenderLayerParent<Cow, CowModel<Cow>> parent, EntityModelSet models) {
            super(parent);
            this.model = new ZebuFeaturesModel(models.bakeLayer(ZebuFeaturesModel.LAYER));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Cow cow, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            AnimalBreed breed = Breeds.breed(cow);
            ResourceLocation texture = TEXTURES.get(breed);
            if (texture == null || cow.getType() != EntityType.COW) {
                return;
            }
            model.showBreed(breed);
            coloredCutoutModelCopyLayerRender(getParentModel(), model, texture, pose, buffers, light, cow, limbSwing, limbSwingAmount,
                    ageInTicks, netHeadYaw, headPitch, partialTick, -1);
        }
    }

    /** A Highland's shaggy coat, forelock and long horns, over its skin. */
    public static final class HighlandCoatLayer extends RenderLayer<Cow, CowModel<Cow>> {
        public static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/breed/highland_coat.png");
        private final HighlandCoatModel model;

        public HighlandCoatLayer(RenderLayerParent<Cow, CowModel<Cow>> parent, EntityModelSet models) {
            super(parent);
            this.model = new HighlandCoatModel(models.bakeLayer(HighlandCoatModel.LAYER));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Cow cow, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!Breeds.is(cow, AnimalBreed.HIGHLAND)) {
                return;
            }
            coloredCutoutModelCopyLayerRender(getParentModel(), model, TEXTURE, pose, buffers, light, cow, limbSwing, limbSwingAmount,
                    ageInTicks, netHeadYaw, headPitch, partialTick, -1);
        }
    }
}
