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
                .texOffs(0, 181).addBox(17.0F, -40.0F, -22.0F, 1.0F, 14.0F, 44.0F)
                .texOffs(90, 43).addBox(-17.0F, -40.0F, 21.0F, 34.0F, 14.0F, 1.0F)
                .texOffs(90, 181).addBox(-17.0F, -40.0F, -22.0F, 34.0F, 14.0F, 1.0F)
                .texOffs(90, 0).addBox(-17.0F, -27.0F, -21.0F, 34.0F, 1.0F, 42.0F)
                // The hopper narrowing under it.
                .texOffs(0, 58).addBox(-15.0F, -26.0F, -19.0F, 30.0F, 5.0F, 38.0F)
                .texOffs(136, 58).addBox(-11.0F, -21.0F, -15.0F, 22.0F, 4.0F, 30.0F)
                // The beams, the axle and its hangers, and a mudguard over each tyre.
                .texOffs(0, 101).addBox(-9.0F, -17.0F, -16.0F, 2.0F, 2.0F, 32.0F)
                .texOffs(0, 101).addBox(7.0F, -17.0F, -16.0F, 2.0F, 2.0F, 32.0F)
                .texOffs(136, 92).addBox(-19.0F, -12.0F, -3.0F, 38.0F, 2.0F, 2.0F)
                .texOffs(236, 47).addBox(-9.0F, -15.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(236, 47).addBox(7.0F, -15.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(156, 101).addBox(-26.0F, -24.0F, -13.0F, 8.0F, 1.0F, 22.0F)
                .texOffs(156, 101).addBox(18.0F, -24.0F, -13.0F, 8.0F, 1.0F, 22.0F)
                // The tongue out to the coupler, which sits on the tow ball, 10 pixels up.
                .texOffs(220, 43).addBox(-1.5F, -17.0F, 14.0F, 3.0F, 6.0F, 3.0F)
                .texOffs(0, 145).addBox(-1.0F, -12.0F, 17.0F, 2.0F, 2.0F, 29.0F)
                .texOffs(160, 43).addBox(-2.0F, -12.0F, 46.0F, 4.0F, 3.0F, 4.0F)
                // The auger's tube up the front left corner, and the gearbox on top.
                .texOffs(216, 101).addBox(-22.0F, -40.0F, 17.0F, 4.0F, 23.0F, 4.0F)
                .texOffs(176, 43).addBox(-23.0F, -43.0F, 16.0F, 6.0F, 3.0F, 6.0F),
                PartPose.ZERO);
        // The tyres turn on the axle, 2 pixels behind the middle.
        root.addOrReplaceChild("left_wheel", wheel(), PartPose.offset(-22.0F, -11.0F, -2.0F));
        root.addOrReplaceChild("right_wheel", wheel(), PartPose.offset(22.0F, -11.0F, -2.0F));
        // The auger's arm, 40 pixels long, turning on the gearbox; the spout hangs from its end.
        PartDefinition arm = root.addOrReplaceChild("auger_arm", CubeListBuilder.create()
                .texOffs(68, 101).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 40.0F),
                PartPose.offset(-20.0F, -41.0F, 19.0F));
        arm.addOrReplaceChild("spout", CubeListBuilder.create()
                .texOffs(200, 43).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 7.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 39.5F));
        // The jack it stands on when it's parked, under the tongue.
        root.addOrReplaceChild("jack", CubeListBuilder.create()
                .texOffs(232, 43).addBox(-0.5F, -11.0F, 40.0F, 1.0F, 11.0F, 1.0F)
                .texOffs(236, 43).addBox(-1.5F, -1.0F, 39.0F, 3.0F, 1.0F, 3.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 256, 256);
    }

    /**
     * A tyre 22 pixels across and 6 wide, rounded off: a tall box, a long box and a square one laid over each other. Their sides
     * show the same pixels of the same picture where they overlap, so they don't flicker.
     */
    private static CubeListBuilder wheel() {
        return CubeListBuilder.create()
                .texOffs(62, 145).addBox(-3.0F, -11.0F, -6.0F, 6.0F, 22.0F, 12.0F)
                .texOffs(98, 145).addBox(-3.0F, -6.0F, -11.0F, 6.0F, 12.0F, 22.0F)
                .texOffs(154, 145).addBox(-3.0F, -9.0F, -9.0F, 6.0F, 18.0F, 18.0F);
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
