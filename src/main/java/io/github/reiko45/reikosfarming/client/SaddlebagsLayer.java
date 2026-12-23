package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mixin.client.HorseModelAccessor;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.pack.Saddlebags;
import net.minecraft.client.model.ChestedHorseModel;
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
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;

/**
 * Draws a donkey's or mule's Saddlebags: a leather bag down each side, buckled shut, on a strap over its back. They ride on
 * its body as it walks and rears, and bulge as they fill.
 */
public class SaddlebagsLayer<T extends AbstractChestedHorse> extends RenderLayer<T, ChestedHorseModel<T>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("saddlebags"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/saddlebags.png");

    private final ModelPart body;
    private final ModelPart leftBag;
    private final ModelPart rightBag;

    public SaddlebagsLayer(RenderLayerParent<T, ChestedHorseModel<T>> parent, EntityModelSet models) {
        super(parent);
        this.body = models.bakeLayer(LAYER).getChild("body");
        this.leftBag = body.getChild("left_bag");
        this.rightBag = body.getChild("right_bag");
    }

    /**
     * In the horse body's own space (its middle at the top of the back, its tail end towards +z), like vanilla's chests but a
     * little bigger and lower: each bag hangs from the strap down the side of the body.
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 11.0F, 5.0F));
        // The strap over the back, from one bag to the other.
        body.addOrReplaceChild("strap", CubeListBuilder.create().texOffs(0, 12).addBox(-6.0F, -8.6F, -3.0F, 12.0F, 1.0F, 3.0F), PartPose.ZERO);
        CubeListBuilder bag = CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 9.0F, 3.0F)
                // The flap over its mouth, the pocket on its front, and the two straps buckled down over both.
                .texOffs(26, 0).addBox(-5.5F, -0.5F, -3.5F, 11.0F, 3.0F, 4.0F)
                .texOffs(26, 7).addBox(-3.5F, 3.5F, -3.75F, 7.0F, 4.0F, 1.0F)
                .texOffs(56, 0).addBox(-3.0F, -0.25F, -4.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(56, 0).addBox(2.0F, -0.25F, -4.0F, 1.0F, 5.0F, 1.0F);
        body.addOrReplaceChild("left_bag", bag, PartPose.offsetAndRotation(5.0F, -8.0F, -1.5F, 0.0F, (float) (-Math.PI / 2), 0.0F));
        body.addOrReplaceChild("right_bag", bag, PartPose.offsetAndRotation(-5.0F, -8.0F, -1.5F, 0.0F, (float) (Math.PI / 2), 0.0F));
        return LayerDefinition.create(mesh, 64, 16);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Saddlebags bags = animal.getData(PackAnimals.SADDLEBAGS);
        if (!bags.worn() || animal.isBaby() || animal.isInvisible()) {
            return;
        }
        body.copyFrom(((HorseModelAccessor) getParentModel()).reikosfarming$getBody());
        float bulge = 0.7F + 0.6F * bags.fullness();
        leftBag.zScale = bulge;
        rightBag.zScale = bulge;
        body.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                LivingEntityRenderer.getOverlayCoords(animal, 0.0F));
    }
}
