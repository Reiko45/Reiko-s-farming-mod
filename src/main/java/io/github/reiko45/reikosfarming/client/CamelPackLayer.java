package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.pack.Saddlebags;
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
 * Draws a camel's Saddlebags: the donkey's leather bags, one down each flank behind the hump, on a long strap over its back.
 * They ride on its body as it walks, sits and dashes, and bulge as they fill.
 */
public class CamelPackLayer extends RenderLayer<Camel, CamelModel<Camel>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("camel_saddlebags"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/camel_saddlebags.png");

    private final ModelPart body;
    private final ModelPart leftBag;
    private final ModelPart rightBag;

    public CamelPackLayer(RenderLayerParent<Camel, CamelModel<Camel>> parent, EntityModelSet models) {
        super(parent);
        this.body = models.bakeLayer(LAYER).getChild("body");
        this.leftBag = body.getChild("left_bag");
        this.rightBag = body.getChild("right_bag");
    }

    /**
     * In the camel body's own space (its pivot where vanilla's is, the top of the back at y -12, the hump from z -15.5 to -4.5
     * and the rump at z 3.5): the bags hang down the flanks behind the hump, clear of the saddle and the riders' legs.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 9.5F));
        // The strap over the back, from one bag to the other.
        body.addOrReplaceChild("strap", CubeListBuilder.create().texOffs(0, 12).addBox(-8.0F, -12.6F, -3.0F, 16.0F, 1.0F, 3.0F), PartPose.ZERO);
        CubeListBuilder bag = CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 9.0F, 3.0F)
                // The flap over its mouth, the pocket on its front, and the two straps buckled down over both.
                .texOffs(26, 0).addBox(-5.5F, -0.5F, -3.5F, 11.0F, 3.0F, 4.0F)
                .texOffs(26, 7).addBox(-3.5F, 3.5F, -3.75F, 7.0F, 4.0F, 1.0F)
                .texOffs(56, 0).addBox(-3.0F, -0.25F, -4.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(56, 0).addBox(2.0F, -0.25F, -4.0F, 1.0F, 5.0F, 1.0F);
        body.addOrReplaceChild("left_bag", bag, PartPose.offsetAndRotation(7.5F, -11.5F, -1.5F, 0.0F, (float) (-Math.PI / 2), 0.0F));
        body.addOrReplaceChild("right_bag", bag, PartPose.offsetAndRotation(-7.5F, -11.5F, -1.5F, 0.0F, (float) (Math.PI / 2), 0.0F));
        return LayerDefinition.create(mesh, 64, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, Camel camel, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Saddlebags bags = camel.getData(PackAnimals.SADDLEBAGS);
        if (!bags.worn() || camel.isBaby() || camel.isInvisible()) {
            return;
        }
        body.copyFrom(getParentModel().root().getChild("body"));
        float bulge = 0.7F + 0.6F * bags.fullness();
        leftBag.zScale = bulge;
        rightBag.zScale = bulge;
        body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                LivingEntityRenderer.getOverlayCoords(camel, 0.0F));
    }
}
