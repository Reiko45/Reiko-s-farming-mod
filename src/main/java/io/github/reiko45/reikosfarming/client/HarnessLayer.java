package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.leather.Harnesses;
import io.github.reiko45.reikosfarming.mixin.client.HorseModelAccessor;
import net.minecraft.client.model.HorseModel;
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
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * Draws a horse's, donkey's or mule's Harness: a padded collar round the base of its neck with brass hames up its sides, a
 * back pad and belly band, traces running back down each flank, and a breeching strap round its hindquarters held up by a
 * strap over the hips. They move with its neck and body as it walks.
 */
public class HarnessLayer<T extends AbstractHorse, M extends HorseModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("harness"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/harness.png");

    private final ModelPart neck;
    private final ModelPart body;

    public HarnessLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(LAYER);
        this.neck = root.getChild("neck");
        this.body = root.getChild("body");
    }

    /** The collar in the horse's neck's own space, the rest in its body's (see vanilla's horse model). */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-3.0F, -3.5F, -3.0F, 6.0F, 4.0F, 9.0F)  // the collar round the neck, just clear of the shoulders
                .texOffs(50, 0).addBox(-3.5F, -5.5F, -1.5F, 1.0F, 7.0F, 2.0F)  // the brass hames up its sides
                .texOffs(50, 0).addBox(2.5F, -5.5F, -1.5F, 1.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, -12.0F, (float) (Math.PI / 6), 0.0F, 0.0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(30, 44).addBox(-5.5F, -8.75F, -12.0F, 11.0F, 1.0F, 5.0F)  // the back pad
                .texOffs(44, 0).addBox(5.0F, -8.0F, -11.0F, 1.0F, 10.0F, 2.0F)  // the belly band, up each side
                .texOffs(44, 0).addBox(-6.0F, -8.0F, -11.0F, 1.0F, 10.0F, 2.0F)
                .texOffs(34, 50).addBox(-6.0F, 2.0F, -11.0F, 12.0F, 1.0F, 2.0F)  // and under the belly
                .texOffs(0, 0).addBox(5.1F, -4.0F, -17.5F, 1.0F, 1.0F, 21.0F)  // the traces down the flanks
                .texOffs(0, 22).addBox(-6.1F, -4.0F, -17.5F, 1.0F, 1.0F, 21.0F)
                .texOffs(50, 9).addBox(5.0F, -5.0F, -1.0F, 1.0F, 1.0F, 6.0F)  // the breeching, round the hindquarters
                .texOffs(44, 16).addBox(-6.0F, -5.0F, -1.0F, 1.0F, 1.0F, 6.0F)
                .texOffs(38, 53).addBox(-6.0F, -5.0F, 5.0F, 12.0F, 1.0F, 1.0F)
                .texOffs(38, 55).addBox(-5.5F, -8.6F, 0.0F, 11.0F, 1.0F, 1.0F)  // the hip strap holding it up
                .texOffs(30, 50).addBox(5.0F, -8.0F, 0.0F, 1.0F, 3.0F, 1.0F)  // and its ends down the sides
                .texOffs(30, 50).addBox(-6.0F, -8.0F, 0.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(34, 53).addBox(-2.5F, -9.75F, -10.0F, 1.0F, 1.5F, 1.0F)  // the brass rings on the pad that the reins run through
                .texOffs(34, 53).addBox(1.5F, -9.75F, -10.0F, 1.0F, 1.5F, 1.0F),
                PartPose.offset(0.0F, 11.0F, 5.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!Harnesses.isHarnessed(animal) || animal.isBaby() || animal.isInvisible()) {
            return;
        }
        HorseModelAccessor parent = (HorseModelAccessor) getParentModel();
        neck.copyFrom(parent.reikosfarming$getHeadParts());
        body.copyFrom(parent.reikosfarming$getBody());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(animal, 0.0F);
        neck.render(pose, buffer, packedLight, overlay);
        body.render(pose, buffer, packedLight, overlay);
    }
}
