package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.camel.Camel;

/**
 * Draws a camel of a breed in its breed's coat, over vanilla's skin: the coat leaves the saddle, bridle and reins (which share
 * the camel's texture) to vanilla, as horse breeds' coats do. A Bactrian has two humps, drawn here in place of vanilla's one
 * (which {@code CamelModelMixin} hides): a broad base and a rounded top for each, the front one over the shoulders and the back
 * one over the loins. A saddle's seat sits where vanilla's hump is and covers them, so a saddled Bactrian's humps aren't drawn
 * (their tops would show through the seat's open frame).
 */
public class CamelBreedLayer extends RenderLayer<Camel, CamelModel<Camel>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("camel_breed"), "main");
    /** A calf's size, and how far down it's drawn, as vanilla's camel model draws one. */
    private static final float CALF_SCALE = 0.45F;
    private static final float CALF_DROP = 1.834375F;

    private final ModelPart body;
    private final ModelPart humps;

    public CamelBreedLayer(RenderLayerParent<Camel, CamelModel<Camel>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.body = root.getChild("body");
        this.humps = body.getChild("humps");
    }

    /** A Bactrian's two humps, on vanilla's body and hump pivots so they take their pose straight from the camel's. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 9.5F));
        body.addOrReplaceChild("humps", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -5.5F, 8.0F, 4.0F, 4.0F)
                        .texOffs(0, 8).addBox(-3.0F, -6.0F, -5.0F, 6.0F, 2.0F, 3.0F)
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, 1.5F, 8.0F, 4.0F, 4.0F)
                        .texOffs(0, 8).addBox(-3.0F, -6.0F, 2.0F, 6.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, -12.0F, -10.0F));
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, Camel camel, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation coat = BreedTextures.coat(camel);
        if (coat == null || camel.isInvisible()) {
            return;
        }
        renderColoredCutoutModel(getParentModel(), coat, pose, buffers, packedLight, camel, -1);
        if (!Breeds.is(camel, AnimalBreed.BACTRIAN) || camel.isSaddled()) {
            return;
        }
        ModelPart camelBody = getParentModel().root().getChild("body");
        body.copyFrom(camelBody);
        humps.copyFrom(camelBody.getChild("hump"));
        pose.pushPose();
        if (camel.isBaby()) {
            pose.scale(CALF_SCALE, CALF_SCALE, CALF_SCALE);
            pose.translate(0.0F, CALF_DROP, 0.0F);
        }
        body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BreedTextures.BACTRIAN_HUMPS)), packedLight,
                LivingEntityRenderer.getOverlayCoords(camel, 0.0F));
        pose.popPose();
    }
}
