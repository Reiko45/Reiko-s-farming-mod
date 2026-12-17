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
import net.minecraft.util.FastColor;

/**
 * A Bale Wrapper: a lime-green frame that runs out to the right of the tractor's line, to a turntable with two ribbed rollers on
 * its own pair of wheels, and a tower behind the table carrying a boom out over it. Under the boom's end a satellite arm swings a
 * roll of film round and round the bale on the table; the roll is drawn in its film's colour. A short beam runs back along the
 * tractor's line to a hitch for a trailer. See {@link AttachmentModel} for how it's placed and raised. The boxes and the texture
 * come from the script in the project files, tools/bale-wrapper-stacker-textures/draw.py.
 */
public class BaleWrapperModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bale_wrapper"), "main");
    /** The middle of the turntable's top, where the bale sits, in pixels from the frame's pivot. */
    public static final float TABLE_X = 32.0F;
    public static final float TABLE_Y = -1.0F;
    public static final float TABLE_Z = -22.0F;

    private final ModelPart satellite;
    private final ModelPart roll;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;

    public BaleWrapperModel(ModelPart root) {
        super(root);
        this.satellite = frame().getChild("satellite");
        this.roll = satellite.getChild("roll");
        this.leftWheel = frame().getChild("left_wheel");
        this.rightWheel = frame().getChild("right_wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(62, 44).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // coupler
                .texOffs(20, 44).addBox(-1.0F, -1.0F, -15.0F, 2.0F, 2.0F, 13.0F)  // drawbar
                .texOffs(94, 44).addBox(-1.0F, 1.0F, -15.0F, 2.0F, 3.0F, 2.0F)  // drop_post
                .texOffs(0, 60).addBox(-1.0F, 3.0F, -17.0F, 46.0F, 2.0F, 3.0F)  // cross_beam
                .texOffs(80, 0).addBox(-1.0F, 3.0F, -34.0F, 2.0F, 2.0F, 17.0F)  // tail_beam
                .texOffs(98, 60).addBox(-1.5F, 2.5F, -36.0F, 3.0F, 3.0F, 2.0F)  // tail_hitch
                .texOffs(0, 25).addBox(21.0F, 3.0F, -34.0F, 2.0F, 2.0F, 17.0F)  // rail
                .texOffs(0, 25).addBox(41.0F, 3.0F, -34.0F, 2.0F, 2.0F, 17.0F)  // rail
                .texOffs(0, 65).addBox(18.0F, 5.0F, -25.0F, 28.0F, 2.0F, 2.0F)  // axle
                .texOffs(8, 0).addBox(23.0F, 1.0F, -31.0F, 18.0F, 2.0F, 18.0F)  // table
                .texOffs(60, 65).addBox(23.5F, -1.0F, -28.0F, 17.0F, 2.0F, 2.0F)  // roller
                .texOffs(60, 65).addBox(23.5F, -1.0F, -18.0F, 17.0F, 2.0F, 2.0F)  // roller
                .texOffs(0, 0).addBox(31.0F, -20.0F, -35.0F, 2.0F, 23.0F, 2.0F)  // tower
                .texOffs(38, 25).addBox(31.0F, -22.0F, -35.0F, 2.0F, 2.0F, 14.0F)  // boom
                .texOffs(78, 44).addBox(30.0F, -23.0F, -24.0F, 4.0F, 2.0F, 4.0F),  // motor
                PartPose.offset(0.0F, -10.0F, 20.0F));
        PartDefinition satellite = frame.addOrReplaceChild("satellite", CubeListBuilder.create()
                .texOffs(108, 60).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F)  // hub
                .texOffs(98, 65).addBox(1.5F, 0.5F, -1.0F, 10.0F, 1.0F, 2.0F)  // arm
                .texOffs(70, 25).addBox(10.5F, 1.5F, -0.5F, 1.0F, 15.0F, 1.0F),  // post
                PartPose.offset(32.0F, -21.0F, -22.0F));
        satellite.addOrReplaceChild("roll", CubeListBuilder.create()
                .texOffs(50, 44).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),  // roll
                PartPose.offset(13.0F, 5.0F, 0.0F));
        frame.addOrReplaceChild("left_wheel", CubeListBuilder.create()
                .texOffs(74, 25).addBox(-1.0F, -5.0F, -3.0F, 2.0F, 10.0F, 6.0F)  // tyre_a
                .texOffs(90, 25).addBox(-1.0F, -3.0F, -5.0F, 2.0F, 6.0F, 10.0F)  // tyre_b
                .texOffs(0, 44).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),  // tyre_c
                PartPose.offset(20.0F, 5.0F, -24.0F));
        frame.addOrReplaceChild("right_wheel", CubeListBuilder.create()
                .texOffs(74, 25).addBox(-1.0F, -5.0F, -3.0F, 2.0F, 10.0F, 6.0F)  // tyre_a
                .texOffs(90, 25).addBox(-1.0F, -3.0F, -5.0F, 2.0F, 6.0F, 10.0F)  // tyre_b
                .texOffs(0, 44).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),  // tyre_c
                PartPose.offset(44.0F, 5.0F, -24.0F));
        frame.addOrReplaceChild("left_wing", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        frame.addOrReplaceChild("right_wing", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Swings the satellite arm {@code angle} radians round the table, and turns the wheels by {@code spin}. */
    public void pose(float angle, float spin) {
        satellite.yRot = angle;
        leftWheel.xRot = -spin;
        rightWheel.xRot = -spin;
    }

    /** Draws the wrapper; its roll of film only if it has one, in {@code film}'s colour (0xRRGGBB), or not at all if -1. */
    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int film) {
        roll.visible = false;
        render(poseStack, buffer, packedLight, packedOverlay);
        roll.visible = true;
        if (film < 0) {
            return;
        }
        poseStack.pushPose();
        frame().translateAndRotate(poseStack);
        satellite.translateAndRotate(poseStack);
        roll.render(poseStack, buffer, packedLight, packedOverlay, FastColor.ARGB32.opaque(film));
        poseStack.popPose();
    }
}
