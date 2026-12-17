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
 * up on its back edge to stand a stack on the ground. See {@link AttachmentModel} for how it's placed and raised. The boxes and the
 * texture come from the script in the project files, tools/bale-wrapper-stacker-textures/draw.py.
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
                .texOffs(60, 84).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)  // coupler
                .texOffs(84, 68).addBox(-1.0F, -1.0F, -11.0F, 2.0F, 2.0F, 9.0F)  // drawbar
                .texOffs(0, 0).addBox(-10.0F, 3.0F, -42.0F, 2.0F, 2.0F, 32.0F)  // chassis
                .texOffs(0, 0).addBox(8.0F, 3.0F, -42.0F, 2.0F, 2.0F, 32.0F)  // chassis
                .texOffs(0, 93).addBox(-15.0F, 4.0F, -33.0F, 30.0F, 2.0F, 2.0F)  // axle
                .texOffs(106, 68).addBox(10.0F, 1.0F, -21.0F, 3.0F, 3.0F, 6.0F),  // arm_mount
                PartPose.offset(0.0F, -10.0F, 20.0F));
        frame.addOrReplaceChild("bed", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-12.0F, 0.0F, 0.0F, 24.0F, 2.0F, 32.0F)  // deck
                .texOffs(112, 34).addBox(-12.0F, -26.0F, -2.0F, 2.0F, 28.0F, 2.0F)  // stop_post
                .texOffs(112, 34).addBox(10.0F, -26.0F, -2.0F, 2.0F, 28.0F, 2.0F)  // stop_post
                .texOffs(64, 93).addBox(-10.0F, -26.0F, -2.0F, 20.0F, 2.0F, 2.0F)  // stop_bar
                .texOffs(76, 84).addBox(-12.0F, -3.0F, 30.0F, 24.0F, 3.0F, 2.0F),  // front_lip
                PartPose.offset(0.0F, 1.0F, -42.0F));
        frame.addOrReplaceChild("loader", CubeListBuilder.create()
                .texOffs(0, 97).addBox(0.0F, -1.0F, -5.0F, 24.0F, 2.0F, 1.0F)  // loader_rail
                .texOffs(0, 97).addBox(0.0F, -1.0F, 4.0F, 24.0F, 2.0F, 1.0F)  // loader_rail
                .texOffs(0, 84).addBox(1.0F, -0.5F, -4.0F, 22.0F, 1.0F, 8.0F)  // chain
                .texOffs(60, 68).addBox(22.0F, -2.0F, -5.0F, 2.0F, 2.0F, 10.0F)  // fork
                .texOffs(108, 93).addBox(20.0F, 0.0F, -6.0F, 3.0F, 3.0F, 1.0F),  // guide
                PartPose.offset(12.0F, 1.0F, -18.0F));
        frame.addOrReplaceChild("left_wheel", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-1.0F, -5.0F, -3.0F, 2.0F, 10.0F, 6.0F)  // tyre_a
                .texOffs(16, 68).addBox(-1.0F, -3.0F, -5.0F, 2.0F, 6.0F, 10.0F)  // tyre_b
                .texOffs(40, 68).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),  // tyre_c
                PartPose.offset(-14.0F, 5.0F, -32.0F));
        frame.addOrReplaceChild("right_wheel", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-1.0F, -5.0F, -3.0F, 2.0F, 10.0F, 6.0F)  // tyre_a
                .texOffs(16, 68).addBox(-1.0F, -3.0F, -5.0F, 2.0F, 6.0F, 10.0F)  // tyre_b
                .texOffs(40, 68).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 8.0F, 8.0F),  // tyre_c
                PartPose.offset(14.0F, 5.0F, -32.0F));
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
