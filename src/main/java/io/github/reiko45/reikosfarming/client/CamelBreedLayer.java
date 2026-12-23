package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
 * the camel's texture) to vanilla, as horse breeds' coats do. Over it go the parts vanilla's camel hasn't got: heavy eyelids, a lower
 * lip and thighs. A Bactrian has two humps, drawn here in place of vanilla's one (which {@code CamelModelMixin} hides): each a broad
 * base and a rounded top, the front one over the shoulders and the back one over the loins. A saddle's seat sits where vanilla's hump is
 * and covers them, so a saddled Bactrian's humps aren't drawn (their tops would show through the seat's open frame).
 */
public class CamelBreedLayer extends RenderLayer<Camel, CamelModel<Camel>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("camel_breed"), "main");
    /** A calf's size, and how far down it's drawn, as vanilla's camel model draws one. */
    private static final float CALF_SCALE = 0.45F;
    private static final float CALF_DROP = 1.834375F;

    private final ModelPart body;
    private final ModelPart humps;
    private final ModelPart head;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public CamelBreedLayer(RenderLayerParent<Camel, CamelModel<Camel>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.body = root.getChild("body");
        this.humps = body.getChild("humps");
        this.head = body.getChild("head");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    /** On vanilla's own pivots, so each part takes its pose straight from the camel's. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 4.0F, 9.5F));
        // A Bactrian's: the front one over the shoulders, the back one over the loins.
        body.addOrReplaceChild("humps", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 4.0F, 5.0F)
                        .texOffs(0, 28).addBox(-3.0F, -6.5F, -5.5F, 6.0F, 2.5F, 4.0F)
                        .texOffs(18, 35).addBox(-2.0F, -7.5F, -5.0F, 4.0F, 1.0F, 3.0F)
                        .texOffs(0, 19).addBox(-4.0F, -4.0F, 1.5F, 8.0F, 4.0F, 5.0F)
                        .texOffs(0, 28).addBox(-3.0F, -6.5F, 2.0F, 6.0F, 2.5F, 4.0F)
                        .texOffs(18, 35).addBox(-2.0F, -7.5F, 2.5F, 4.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -12.0F, -10.0F));
        // Heavy eyelids, and its lower lip.
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-4.0F, -20.2F, -14.85F, 8.0F, 1.0F, 3.5F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                        .texOffs(0, 35).addBox(-2.0F, -16.1F, -20.6F, 4.0F, 1.0F, 5.0F),
                PartPose.offset(0.0F, -3.0F, -19.5F));
        parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.25F, -4.5F, -3.25F, 6.5F, 12.0F, 6.5F, new CubeDeformation(-0.15F, 0.0F, -0.05F)),
                PartPose.offset(4.9F, 1.0F, 9.5F));
        parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.25F, -4.5F, -3.25F, 6.5F, 12.0F, 6.5F, new CubeDeformation(-0.15F, 0.0F, -0.05F)),
                PartPose.offset(-4.9F, 1.0F, 9.5F));
        return LayerDefinition.create(mesh, 32, 48);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, Camel camel, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation coat = BreedTextures.coat(camel);
        if (coat == null || camel.isInvisible()) {
            return;
        }
        renderColoredCutoutModel(getParentModel(), coat, pose, buffers, packedLight, camel, -1);
        ModelPart camelRoot = getParentModel().root();
        ModelPart camelBody = camelRoot.getChild("body");
        body.copyFrom(camelBody);
        humps.copyFrom(camelBody.getChild("hump"));
        head.copyFrom(camelBody.getChild("head"));
        rightHindLeg.copyFrom(camelRoot.getChild("right_hind_leg"));
        leftHindLeg.copyFrom(camelRoot.getChild("left_hind_leg"));
        humps.visible = Breeds.is(camel, AnimalBreed.BACTRIAN) && !camel.isSaddled();
        pose.pushPose();
        if (camel.isBaby()) {
            pose.scale(CALF_SCALE, CALF_SCALE, CALF_SCALE);
            pose.translate(0.0F, CALF_DROP, 0.0F);
        }
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(BreedTextures.camelFeatures(camel)));
        int overlay = LivingEntityRenderer.getOverlayCoords(camel, 0.0F);
        body.render(pose, buffer, packedLight, overlay);
        rightHindLeg.render(pose, buffer, packedLight, overlay);
        leftHindLeg.render(pose, buffer, packedLight, overlay);
        pose.popPose();
    }
}
