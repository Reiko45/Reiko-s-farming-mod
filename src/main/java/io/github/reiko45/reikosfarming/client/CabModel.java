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
 * The Tractor Cab: a windscreen (with a wiper), a door each side and a back window, framed in dark steel, filling the
 * space under the Farm Tractor's sunshade roof. Drawn as the other upgrades are (see {@link UpgradeModel}): facing +z, the
 * way the tractor faces, with -y up, in pixels, from the cab's place on the roof (the roof's top, 3 pixels ahead of the
 * tractor's middle). So a point h pixels up and z pixels ahead of the tractor's middle is at y = 47 - h, z = z + 3.
 *
 * <p>The glass is see-through: its texels are part-transparent, and the car mod's glass drawing draws those faces after
 * the weather, so rain shows through the windows.
 */
public class CabModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("tractor_cab"), "main");

    private final ModelPart root;

    public CabModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("glass", CubeListBuilder.create()
                // The windscreen, from the dashboard to the roof's front lip, behind the roof's own lamps.
                .texOffs(0, 51).addBox(-11.0F, 2.0F, 6.0F, 22.0F, 19.0F, 0.4F)
                // The doors' windows, inside the roof's side lips.
                .texOffs(0, 0).addBox(11.0F, 1.0F, -16.0F, 0.5F, 20.0F, 21.5F)
                .texOffs(0, 0).addBox(-11.5F, 1.0F, -16.0F, 0.5F, 20.0F, 21.5F)
                // The back window, between the roof's back posts.
                .texOffs(44, 0).addBox(-10.0F, 2.0F, -16.6F, 20.0F, 27.0F, 0.4F),
                PartPose.ZERO);
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                // Under the windscreen, either side of the dashboard.
                .texOffs(45, 51).addBox(-11.0F, 21.0F, 6.0F, 22.0F, 4.0F, 0.4F)
                // The corner posts at the front, by the roof's front corners.
                .texOffs(85, 0).addBox(11.0F, 1.0F, 5.5F, 1.0F, 24.0F, 1.0F)
                .texOffs(85, 0).addBox(-12.0F, 1.0F, 5.5F, 1.0F, 24.0F, 1.0F)
                // The doors under their windows, in front of the back wheels.
                .texOffs(99, 0).addBox(11.0F, 21.0F, 2.5F, 0.5F, 8.0F, 3.0F)
                .texOffs(99, 0).addBox(-11.5F, 21.0F, 2.5F, 0.5F, 8.0F, 3.0F)
                // The door pillars, and the corner posts at the back.
                .texOffs(89, 0).addBox(10.9F, 1.0F, -5.0F, 0.7F, 20.0F, 1.0F)
                .texOffs(89, 0).addBox(-11.6F, 1.0F, -5.0F, 0.7F, 20.0F, 1.0F)
                .texOffs(93, 0).addBox(11.0F, 1.0F, -17.0F, 1.0F, 20.0F, 1.0F)
                .texOffs(93, 0).addBox(-12.0F, 1.0F, -17.0F, 1.0F, 20.0F, 1.0F)
                // The sills under the side windows, along the tops of the fenders.
                .texOffs(44, 28).addBox(10.9F, 20.5F, -16.0F, 0.7F, 1.0F, 21.5F)
                .texOffs(44, 28).addBox(-11.6F, 20.5F, -16.0F, 0.7F, 1.0F, 21.5F),
                PartPose.ZERO);
        root.addOrReplaceChild("handles", CubeListBuilder.create()
                .texOffs(117, 0).addBox(11.5F, 16.0F, 0.0F, 0.5F, 1.0F, 2.0F)
                .texOffs(117, 0).addBox(-12.0F, 16.0F, 0.0F, 0.5F, 1.0F, 2.0F)
                // The mirrors on their arms, and the hinges of the doors.
                .texOffs(122, 0).addBox(12.0F, 6.0F, 5.75F, 2.0F, 0.5F, 0.5F)
                .texOffs(122, 0).addBox(-14.0F, 6.0F, 5.75F, 2.0F, 0.5F, 0.5F)
                .texOffs(106, 0).addBox(13.0F, 5.0F, 5.25F, 2.5F, 5.0F, 0.75F)
                .texOffs(106, 0).addBox(-15.5F, 5.0F, 5.25F, 2.5F, 5.0F, 0.75F)
                .texOffs(113, 0).addBox(11.5F, 5.0F, -4.75F, 0.5F, 2.0F, 1.5F)
                .texOffs(113, 0).addBox(-12.0F, 5.0F, -4.75F, 0.5F, 2.0F, 1.5F)
                .texOffs(113, 0).addBox(11.5F, 14.0F, -4.75F, 0.5F, 2.0F, 1.5F)
                .texOffs(113, 0).addBox(-12.0F, 14.0F, -4.75F, 0.5F, 2.0F, 1.5F),
                PartPose.ZERO);
        // The wiper, parked at an angle across the bottom of the windscreen.
        root.addOrReplaceChild("wiper", CubeListBuilder.create()
                .texOffs(97, 0).addBox(-0.3F, -11.0F, 0.0F, 0.6F, 11.0F, 0.3F),
                PartPose.offsetAndRotation(-2.0F, 20.0F, 6.45F, 0.0F, 0.0F, 1.1F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
