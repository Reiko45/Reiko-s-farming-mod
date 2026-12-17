package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.felt.SaddlePads;
import io.github.reiko45.reikosfarming.mixin.client.HorseModelAccessor;
import net.minecraft.client.model.HorseModel;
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
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/**
 * Draws the Saddle Pad a horse, donkey or mule wears: a felt blanket over its back, in the pad's colour, a little longer and
 * lower than the saddle, so its edges show in front of and behind the saddle (and the whole of it with no saddle on). It moves
 * with the animal's body.
 */
public class SaddlePadLayer<T extends AbstractHorse, M extends HorseModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("saddle_pad"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/saddle_pad.png");

    private final ModelPart body;

    public SaddlePadLayer(RenderLayerParent<T, M> parent, EntityModelSet models) {
        super(parent);
        this.body = models.bakeLayer(LAYER).getChild("body");
    }

    /** In the horse's body's own space (see vanilla's horse model): the saddle sits over z -9 to 0 there. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -8.0F, -10.5F, 10.0F, 6.0F, 12.0F, new CubeDeformation(0.3F)),
                PartPose.offset(0.0F, 11.0F, 5.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int packedLight, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SaddlePads.Pad pad = SaddlePads.padOf(animal);
        if (!pad.worn() || animal.isBaby() || animal.isInvisible()) {
            return;
        }
        body.copyFrom(((HorseModelAccessor) getParentModel()).reikosfarming$getBody());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        body.render(pose, buffer, packedLight, LivingEntityRenderer.getOverlayCoords(animal, 0.0F), FastColor.ARGB32.opaque(pad.color()));
    }
}
