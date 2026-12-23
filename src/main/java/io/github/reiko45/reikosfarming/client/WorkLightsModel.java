package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The Work Lights: a bar of four floodlights along the back edge of the Farm Tractor's roof, facing back over whatever
 * it pulls, and a floodlight on each side of the roof, facing out. Drawn as the other upgrades are (see
 * {@link UpgradeModel}): facing +z, with -y up, in pixels, from the lights' place on the roof (its top, 20 pixels behind
 * the tractor's middle). The lenses are a part of their own, drawn glowing while the lamps are lit.
 */
public class WorkLightsModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("work_lights"), "main");

    private final ModelPart body;
    private final ModelPart lenses;

    public WorkLightsModel(ModelPart root) {
        this.body = root.getChild("body");
        this.lenses = root.getChild("lenses");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder body = CubeListBuilder.create()
                // The bar along the roof's back edge.
                .texOffs(20, 0).addBox(-10.0F, -1.5F, -1.0F, 20.0F, 1.5F, 2.0F);
        CubeListBuilder lenses = CubeListBuilder.create();
        for (float x : new float[] {-9.25F, -4.25F, 0.75F, 5.75F}) {
            // A lamp on the bar, its lens facing back.
            body.texOffs(9, 0).addBox(x, -4.5F, -1.0F, 3.5F, 3.0F, 2.0F);
            // Its fins behind, and the bracket it tips on.
            body.texOffs(35, 4).addBox(x + 0.5F, -4.0F, 1.0F, 2.5F, 2.0F, 0.5F);
            body.texOffs(25, 4).addBox(x - 0.25F, -3.25F, -0.25F, 4.0F, 2.0F, 0.75F);
            lenses.texOffs(41, 4).addBox(x + 0.5F, -4.0F, -1.25F, 2.5F, 2.0F, 0.25F);
        }
        for (int side : new int[] {-1, 1}) {
            // A lamp on each side of the roof, a little ahead of the seat, its lens facing out.
            float inner = side > 0 ? 13.0F : -14.5F;
            body.texOffs(0, 0).addBox(inner, -1.0F, 16.0F, 1.5F, 2.5F, 3.0F);
            lenses.texOffs(20, 4).addBox(side > 0 ? 14.5F : -14.75F, -0.5F, 16.5F, 0.25F, 1.5F, 2.0F);
        }
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        root.addOrReplaceChild("lenses", lenses, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 16);
    }

    public void renderBody(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        body.render(poseStack, buffer, packedLight, packedOverlay);
    }

    public void renderLenses(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        lenses.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
