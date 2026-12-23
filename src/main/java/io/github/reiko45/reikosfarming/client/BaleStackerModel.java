package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A Bale Stacker: a blue slatted bed on a pair of wheels, with tall posts at its back for the stack to stand against, and a yellow
 * chain loader hinged on its right that reaches down to the ground beside the tractor and folds up when it's raised. The bed tips
 * up on its back edge to stand a stack on the ground. See {@link AttachmentModel} for how it's placed and raised.
 */
public class BaleStackerModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("bale_stacker"), "main");
    /** How far the loader slopes down to the ground when it's lowered, and how far up it folds when raised. */
    private static final float LOADER_DOWN = 22.0F * Mth.DEG_TO_RAD;
    private static final float LOADER_UP = -75.0F * Mth.DEG_TO_RAD;
    /** How far up the bed tips to set a stack down. */
    private static final float BED_TIP = 80.0F * Mth.DEG_TO_RAD;

    private final ModelPart bed;
    private final ModelPart loader;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;

    public BaleStackerModel(ModelPart root) {
        super(root);
        this.bed = frame().getChild("bed");
        this.loader = frame().getChild("loader");
        this.leftWheel = frame().getChild("left_wheel");
        this.rightWheel = frame().getChild("right_wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                .texOffs(18, 103).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // coupler
                .texOffs(93, 81).addBox(-1.0F, -1.0F, -11.0F, 2.0F, 2.0F, 9.0F)  // drawbar
                .texOffs(0, 69).addBox(-10.0F, 3.0F, -42.0F, 2.0F, 2.0F, 32.0F)  // chassis
                .texOffs(0, 69).addBox(8.0F, 3.0F, -42.0F, 2.0F, 2.0F, 32.0F)  // chassis
                .texOffs(0, 113).addBox(-12.0F, 4.0F, -33.0F, 24.0F, 2.0F, 2.0F)  // axle
                .texOffs(0, 103).addBox(10.0F, 1.5F, -21.0F, 3.0F, 3.0F, 6.0F)  // arm_mount
                .texOffs(42, 117).addBox(-8.0F, 3.0F, -12.5F, 16.0F, 2.0F, 2.0F)  // front_member
                .texOffs(34, 103).addBox(-4.5F, -1.5F, -9.5F, 3.5F, 3.0F, 4.0F)  // valve_block
                .texOffs(68, 89).addBox(2.0F, 0.0F, -10.0F, 1.0F, 1.0F, 9.0F)  // hose
                .texOffs(78, 120).addBox(-11.0F, 2.5F, -43.0F, 3.0F, 2.0F, 1.0F)  // lamp
                .texOffs(78, 120).addBox(8.0F, 2.5F, -43.0F, 3.0F, 2.0F, 1.0F),  // lamp
                PartPose.offset(0.0F, -10.0F, 20.0F));
        frame.addOrReplaceChild("bed", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12.5F, -2.0F, 0.0F, 1.0F, 3.0F, 31.5F)  // side_rail
                .texOffs(0, 0).addBox(11.5F, -2.0F, 0.0F, 1.0F, 3.0F, 31.5F)  // side_rail
                .texOffs(86, 120).addBox(-10.0F, -14.0F, -1.5F, 20.0F, 1.0F, 1.0F)  // stop_rail
                .texOffs(0, 117).addBox(-9.5F, 2.0F, 8.0F, 19.0F, 1.5F, 2.0F)  // cross_member
                .texOffs(0, 117).addBox(-9.5F, 2.0F, 22.0F, 19.0F, 1.5F, 2.0F)  // cross_member
                .texOffs(0, 35).addBox(-12.0F, 0.0F, 0.0F, 24.0F, 2.0F, 32.0F)  // deck
                .texOffs(112, 0).addBox(-12.0F, -26.0F, -2.0F, 2.0F, 28.0F, 2.0F)  // stop_post
                .texOffs(112, 0).addBox(10.0F, -26.0F, -2.0F, 2.0F, 28.0F, 2.0F)  // stop_post
                .texOffs(52, 113).addBox(-10.0F, -26.0F, -2.0F, 20.0F, 2.0F, 2.0F)  // stop_bar
                .texOffs(49, 108).addBox(-12.0F, -3.0F, 30.0F, 24.0F, 3.0F, 2.0F),  // front_lip
                PartPose.offset(0.0F, 1.0F, -42.0F));
        frame.addOrReplaceChild("loader", CubeListBuilder.create()
                .texOffs(78, 117).addBox(0.0F, -1.0F, -5.0F, 24.0F, 2.0F, 1.0F)  // loader_rail
                .texOffs(78, 117).addBox(0.0F, -1.0F, 4.0F, 24.0F, 2.0F, 1.0F)  // loader_rail
                .texOffs(68, 99).addBox(1.0F, -0.5F, -4.0F, 22.0F, 1.0F, 8.0F)  // chain
                .texOffs(93, 69).addBox(22.1F, -2.0F, -5.0F, 2.0F, 2.0F, 10.0F)  // fork
                .texOffs(101, 108).addBox(20.0F, 0.0F, -6.0F, 3.0F, 3.0F, 1.0F),  // guide
                PartPose.offset(12.0F, 1.0F, -18.0F));
        MachineWheels.at(68, 69).wheel(frame, "left_wheel", 5.0F, 3.0F, 12, 1.0F, 2.0F, PartPose.offset(-14.0F, 5.0F, -32.0F));
        MachineWheels.at(68, 69).wheel(frame, "right_wheel", 5.0F, 3.0F, 12, 1.0F, 2.0F, PartPose.offset(14.0F, 5.0F, -32.0F));
        frame.addOrReplaceChild("left_wing", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        frame.addOrReplaceChild("right_wing", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** The bed, which the bales on it are drawn on: its pivot is the middle of its back edge, on its top. */
    public ModelPart bed() {
        return bed;
    }

    /** Tips the bed up by {@code tip} (0 flat to 1 upright), and turns the wheels by {@code spin}. */
    public void pose(float lift, float spin, float tip) {
        loader.zRot = Mth.lerp(lift, LOADER_DOWN, LOADER_UP);
        bed.xRot = BED_TIP * tip;
        leftWheel.xRot = -spin;
        rightWheel.xRot = -spin;
    }
}
