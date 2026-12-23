package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.camel.Camels;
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
import net.minecraft.world.entity.animal.camel.Camel;

/**
 * Draws a camel's soft winter hair, which shears off into Camel Hair: a shaggy cap over its hump (left off under a saddle), a
 * beard down the front of its neck, a mane along its top, a tuft on its crown and woolly tops to its front legs. A shorn camel
 * (see {@link Camels#looksShorn}) is vanilla's sleek camel until its hair grows back. A camel of a breed grows hair in its breed's
 * colour ({@link BreedTextures#camelHair}), and a Bactrian a cap on each of its two humps.
 */
public class CamelCoatLayer extends RenderLayer<Camel, CamelModel<Camel>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("camel_coat"), "main");
    private final ModelPart body;
    private final ModelPart hump;
    private final ModelPart humps;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public CamelCoatLayer(RenderLayerParent<Camel, CamelModel<Camel>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.body = root.getChild("body");
        this.hump = body.getChild("hump");
        this.humps = body.getChild("humps");
        this.head = body.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    /** Laid out like vanilla's camel: the same parts at the same pivots, so each can take its pose straight from the camel's. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 4.0F, 9.5F));
        // A shaggy cap all over the hump.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-5.25F, -5.6F, -6.25F, 10.5F, 7.0F, 12.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(31, 56).addBox(-3.5F, -6.6F, -4.5F, 7.0F, 1.0F, 9.0F),
                PartPose.offset(0.0F, -12.0F, -10.0F));
        // A Bactrian's: a cap on each of its two humps, with a tassel on top.
        body.addOrReplaceChild("humps", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-4.75F, -4.6F, -6.5F, 9.5F, 6.0F, 6.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F))
                        .texOffs(23, 68).addBox(-3.5F, -7.2F, -6.0F, 7.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(40, 13).addBox(-2.25F, -9.0F, -4.8F, 4.5F, 2.0F, 3.0F, new CubeDeformation(-0.05F, 0.0F, -0.2F))
                        .texOffs(0, 56).addBox(-4.75F, -4.6F, 1.0F, 9.5F, 6.0F, 6.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F))
                        .texOffs(23, 68).addBox(-3.5F, -7.2F, 1.5F, 7.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(40, 13).addBox(-2.25F, -9.0F, 2.7F, 4.5F, 2.0F, 3.0F, new CubeDeformation(-0.05F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, -12.0F, -10.0F));
        // The beard down the front of its neck, the fringe under it, the mane along its top and the tuft on its crown.
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-3.0F, -16.5F, -16.6F, 6.0F, 11.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 0).addBox(-3.0F, -0.5F, -14.5F, 6.0F, 6.0F, 14.0F)
                        .texOffs(26, 40).addBox(-2.0F, -8.4F, -8.2F, 4.0F, 2.0F, 11.5F)
                        .texOffs(0, 68).addBox(-2.75F, -22.75F, -14.4F, 5.5F, 2.5F, 6.0F, new CubeDeformation(-0.15F, -0.15F, -0.2F)),
                PartPose.offset(0.0F, -3.0F, -19.5F));
        parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.25F, 1.2F, -3.25F, 6.5F, 9.5F, 6.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offset(4.9F, 1.0F, -10.5F));
        parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.25F, 1.2F, -3.25F, 6.5F, 9.5F, 6.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offset(-4.9F, 1.0F, -10.5F));
        return LayerDefinition.create(mesh, 64, 80);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, Camel camel, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (camel.isBaby() || camel.isInvisible() || Camels.looksShorn(camel)) {
            return;
        }
        ModelPart camelRoot = getParentModel().root();
        ModelPart camelBody = camelRoot.getChild("body");
        body.copyFrom(camelBody);
        hump.copyFrom(camelBody.getChild("hump"));
        humps.copyFrom(camelBody.getChild("hump"));
        head.copyFrom(camelBody.getChild("head"));
        rightFrontLeg.copyFrom(camelRoot.getChild("right_front_leg"));
        leftFrontLeg.copyFrom(camelRoot.getChild("left_front_leg"));
        // The saddle sits where the hump's cap would (or the caps on a Bactrian's two).
        boolean bactrian = Breeds.is(camel, AnimalBreed.BACTRIAN);
        hump.visible = !camel.isSaddled() && !bactrian;
        humps.visible = !camel.isSaddled() && bactrian;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(BreedTextures.camelHair(camel)));
        int overlay = LivingEntityRenderer.getOverlayCoords(camel, 0.0F);
        body.render(pose, buffer, packedLight, overlay);
        rightFrontLeg.render(pose, buffer, packedLight, overlay);
        leftFrontLeg.render(pose, buffer, packedLight, overlay);
    }
}
