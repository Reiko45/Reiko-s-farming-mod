package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.GrainCartEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A Grain Cart: a red bin 36 pixels wide and 44 long with a hopper bottom, on two steel beams over one axle and two big tyres under
 * mudguards, and a tongue out to the coupler, 48 pixels ahead of the middle at the height of a tow ball. Up the bin's front left
 * corner runs the auger's tube, with a gearbox on top where the arm turns: folded, the arm lies across the front; swung out, it
 * reaches up and out over the left side, its spout hanging straight down. Parked, it stands on a jack under the tongue.
 *
 * <p>Drawn as the trailer is (see {@link FarmTrailerModel}): facing +z, with -y up, +x to its right, the origin on the ground under the
 * bin's middle. The texture is painted by {@code grain_cart.py} (kept with the mod's texture scripts), which wrote these boxes too.
 */
public class GrainCartModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("grain_cart"), "main");
    /** The bin's floor and the top of its walls, in pixels above the ground. */
    public static final float FLOOR = 27.0F;
    public static final float WALLS_TOP = 40.0F;

    private final ModelPart root;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart arm;
    private final ModelPart spout;
    private final ModelPart jack;

    public GrainCartModel(ModelPart root) {
        this.root = root;
        this.leftWheel = root.getChild("left_wheel");
        this.rightWheel = root.getChild("right_wheel");
        this.arm = root.getChild("auger_arm");
        this.spout = arm.getChild("spout");
        this.jack = root.getChild("jack");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                // The bin's walls, left, right, front and back, and its floor.
                .texOffs(0, 0).addBox(-18.0F, -40.0F, -22.0F, 1.0F, 14.0F, 44.0F)
                .texOffs(90, 0).addBox(17.0F, -40.0F, -22.0F, 1.0F, 14.0F, 44.0F)
                .texOffs(62, 211).addBox(-17.0F, -40.0F, 21.0F, 34.0F, 14.0F, 1.0F)
                .texOffs(132, 213).addBox(-17.0F, -40.0F, -22.0F, 34.0F, 14.0F, 1.0F)
                .texOffs(94, 102).addBox(-17.0F, -27.0F, -21.0F, 34.0F, 1.0F, 42.0F)
                // The hopper narrowing under it.
                .texOffs(0, 145).addBox(-15.0F, -26.0F, -19.0F, 30.0F, 5.0F, 38.0F)
                .texOffs(136, 145).addBox(-11.0F, -21.0F, -15.0F, 22.0F, 4.0F, 30.0F)
                // The beams, the axle and its hangers, and a mudguard over each tyre.
                .texOffs(136, 179).addBox(-9.0F, -17.0F, -16.0F, 2.0F, 2.0F, 32.0F)
                .texOffs(136, 179).addBox(7.0F, -17.0F, -16.0F, 2.0F, 2.0F, 32.0F)
                .texOffs(0, 226).addBox(-19.0F, -12.0F, -3.0F, 38.0F, 2.0F, 2.0F)
                .texOffs(248, 187).addBox(-9.0F, -15.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(248, 187).addBox(7.0F, -15.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(62, 188).addBox(-26.0F, -24.0F, -13.0F, 8.0F, 1.0F, 22.0F)
                .texOffs(62, 188).addBox(18.0F, -24.0F, -13.0F, 8.0F, 1.0F, 22.0F)
                // Ribs that stiffen the hopper, a rail round its top, a ladder at the back, and lamps.
                .texOffs(244, 172).addBox(-18.5F, -39.0F, -9.0F, 0.5F, 13.0F, 2.0F)
                .texOffs(244, 172).addBox(-18.5F, -39.0F, 6.0F, 0.5F, 13.0F, 2.0F)
                .texOffs(244, 172).addBox(18.0F, -39.0F, -9.0F, 0.5F, 13.0F, 2.0F)
                .texOffs(244, 172).addBox(18.0F, -39.0F, 6.0F, 0.5F, 13.0F, 2.0F)
                .texOffs(0, 58).addBox(-18.5F, -41.0F, -22.5F, 2.0F, 1.0F, 45.0F)
                .texOffs(0, 58).addBox(16.5F, -41.0F, -22.5F, 2.0F, 1.0F, 45.0F)
                .texOffs(80, 228).addBox(-16.5F, -41.0F, 20.5F, 33.0F, 1.0F, 2.0F)
                .texOffs(80, 228).addBox(-16.5F, -41.0F, -22.5F, 33.0F, 1.0F, 2.0F)
                .texOffs(240, 172).addBox(6.0F, -40.0F, -23.5F, 1.0F, 17.0F, 1.0F)
                .texOffs(240, 172).addBox(12.0F, -40.0F, -23.5F, 1.0F, 17.0F, 1.0F)
                .texOffs(244, 200).addBox(7.0F, -37.0F, -23.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(244, 200).addBox(7.0F, -33.0F, -23.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(244, 200).addBox(7.0F, -29.0F, -23.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(244, 200).addBox(7.0F, -25.0F, -23.5F, 5.0F, 1.0F, 1.0F)
                .texOffs(248, 192).addBox(-16.0F, -28.5F, -22.75F, 3.0F, 2.0F, 1.0F)
                .texOffs(248, 192).addBox(13.5F, -28.5F, -22.75F, 3.0F, 2.0F, 1.0F)
                // The tongue out to the coupler, which sits on the tow ball, 10 pixels up.
                .texOffs(204, 192).addBox(-1.5F, -17.0F, 14.0F, 3.0F, 6.0F, 3.0F)
                .texOffs(0, 188).addBox(-1.0F, -12.0F, 17.0F, 2.0F, 2.0F, 29.0F)
                .texOffs(216, 200).addBox(-2.0F, -12.0F, 46.0F, 4.0F, 3.0F, 4.0F)
                // The auger's tube up the front left corner, and the gearbox on top.
                .texOffs(240, 145).addBox(-22.0F, -40.0F, 17.0F, 4.0F, 23.0F, 4.0F)
                .texOffs(224, 190).addBox(-23.0F, -43.5F, 16.0F, 6.0F, 3.5F, 6.0F),
                PartPose.ZERO);
        // The tyres turn on the axle, 2 pixels behind the middle.
        MachineWheels.at(182, 0).wheel(root, "left_wheel", 11.0F, 6.0F, 16, 1.5F, 4.0F, PartPose.offset(-22.0F, -11.0F, -2.0F));
        MachineWheels.at(182, 0).wheel(root, "right_wheel", 11.0F, 6.0F, 16, 1.5F, 4.0F, PartPose.offset(22.0F, -11.0F, -2.0F));
        // The auger's arm, 40 pixels long, turning on the gearbox; the spout hangs from its end.
        PartDefinition arm = root.addOrReplaceChild("auger_arm", CubeListBuilder.create()
                .texOffs(94, 58).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 40.0F),
                PartPose.offset(-20.0F, -41.0F, 19.0F));
        arm.addOrReplaceChild("spout", CubeListBuilder.create()
                .texOffs(204, 179).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 7.5F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 39.5F));
        // The jack it stands on when it's parked, under the tongue.
        root.addOrReplaceChild("jack", CubeListBuilder.create()
                .texOffs(249, 172).addBox(-0.5F, -11.0F, 40.0F, 1.0F, 11.0F, 1.0F)
                .texOffs(232, 200).addBox(-1.5F, -1.0F, 39.0F, 3.0F, 1.0F, 3.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 256, 256);
    }

    /**
     * Poses it: {@code spin} is how far its tyres have turned, in radians; parked, it's down on its jack; {@code swing} is how far its
     * auger has swung out, 0 folded to 1 out.
     */
    public void setupAnim(float spin, boolean hitched, float swing) {
        float turn = Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        leftWheel.xRot = -turn; // rolling forward: the top of the tyre moves towards the tractor
        rightWheel.xRot = -turn;
        jack.visible = !hitched;
        float tilt = GrainCartEntity.armTilt(swing) * Mth.DEG_TO_RAD;
        arm.xRot = tilt; // the arm's far end up
        arm.yRot = -GrainCartEntity.armYaw(swing) * Mth.DEG_TO_RAD; // round toward the left
        spout.xRot = -tilt; // hanging straight down
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
