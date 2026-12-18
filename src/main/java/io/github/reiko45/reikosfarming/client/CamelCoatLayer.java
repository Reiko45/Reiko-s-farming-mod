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
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 9.5F));
        // A shaggy cap all over the hump.
        body.addOrReplaceChild("hump", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.5F, -5.0F, -5.5F, 9.0F, 5.0F, 11.0F, new CubeDeformation(0.6F)), PartPose.offset(0.0F, -12.0F, -10.0F));
        // A Bactrian's: a cap on each of its two humps (as CamelBreedLayer draws them).
        CubeDeformation shag = new CubeDeformation(0.6F);
        body.addOrReplaceChild("humps", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-4.0F, -4.0F, -5.5F, 8.0F, 4.0F, 4.0F, shag)
                        .texOffs(0, 44).addBox(-3.0F, -6.0F, -5.0F, 6.0F, 2.0F, 3.0F, shag)
                        .texOffs(0, 36).addBox(-4.0F, -4.0F, 1.5F, 8.0F, 4.0F, 4.0F, shag)
                        .texOffs(0, 44).addBox(-3.0F, -6.0F, 2.0F, 6.0F, 2.0F, 3.0F, shag),
                PartPose.offset(0.0F, -12.0F, -10.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        // The beard down the front of the upright neck, the mane along the top of its base, and the crown tuft.
                        .texOffs(40, 0).addBox(-3.0F, -16.0F, -16.5F, 6.0F, 9.0F, 2.0F)
                        .texOffs(0, 23).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 1.0F, 11.0F)
                        .texOffs(0, 16).addBox(-2.5F, -22.5F, -14.0F, 5.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, -3.0F, -19.5F));
        // Woolly tops to the front legs.
        root.addOrReplaceChild("right_front_leg", CubeListBuilder.create().texOffs(32, 16)
                .addBox(-2.5F, 2.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.6F)), PartPose.offset(-4.9F, 1.0F, -10.5F));
        root.addOrReplaceChild("left_front_leg", CubeListBuilder.create().texOffs(32, 16).mirror()
                .addBox(-2.5F, 2.0F, -2.5F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.6F)), PartPose.offset(4.9F, 1.0F, -10.5F));
        return LayerDefinition.create(mesh, 64, 64);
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
