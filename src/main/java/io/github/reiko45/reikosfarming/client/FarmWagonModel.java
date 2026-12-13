package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A Farm Wagon: a plank box bed 24 pixels wide and 36 long on two sills, with a taller front board, a tailgate and two
 * big iron-tyred wheels on the rear axle. The front axle, with two smaller wheels under the bed, turns on a turntable
 * under the front of the bed, and carries the shafts the animal stands between, which reach out past its hindquarters.
 * Parked, the shafts rest on the ground.
 *
 * <p>Drawn as the trailer is (see {@link FarmTrailerModel}): facing +z, with -y up, the origin on the ground under the
 * bed's middle.
 */
public class FarmWagonModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("farm_wagon"), "main");
    /** The bed's floor, in pixels above the ground. */
    public static final float FLOOR = 18.0F;
    /** How far the shafts tip up from the front axle when they're on an animal, and down to the ground when parked. */
    private static final float SHAFTS_UP = (float) Math.atan2(6.0, 34.0);
    private static final float SHAFTS_DOWN = -(float) Math.asin(10.0 / 34.0);

    private final ModelPart root;
    private final ModelPart leftRearWheel;
    private final ModelPart rightRearWheel;
    private final ModelPart front;
    private final ModelPart leftFrontWheel;
    private final ModelPart rightFrontWheel;
    private final ModelPart leftShaft;
    private final ModelPart rightShaft;

    public FarmWagonModel(ModelPart root) {
        this.root = root;
        this.leftRearWheel = root.getChild("left_rear_wheel");
        this.rightRearWheel = root.getChild("right_rear_wheel");
        this.front = root.getChild("front");
        this.leftFrontWheel = front.getChild("left_front_wheel");
        this.rightFrontWheel = front.getChild("right_front_wheel");
        this.leftShaft = front.getChild("left_shaft");
        this.rightShaft = front.getChild("right_shaft");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bed", CubeListBuilder.create()
                        // The floor, the sides, the front board and the tailgate.
                        .texOffs(0, 0).addBox(-12.0F, -18.0F, -18.0F, 24.0F, 2.0F, 36.0F)
                        .texOffs(0, 38).addBox(11.0F, -26.0F, -18.0F, 1.0F, 8.0F, 36.0F)
                        .texOffs(0, 38).addBox(-12.0F, -26.0F, -18.0F, 1.0F, 8.0F, 36.0F)
                        .texOffs(128, 0).addBox(-11.0F, -28.0F, 17.0F, 22.0F, 10.0F, 1.0F)
                        .texOffs(128, 10).addBox(-11.0F, -26.0F, -18.0F, 22.0F, 8.0F, 1.0F)
                        // The two sills under the floor, the rear axle, and the bolster over the turntable.
                        .texOffs(0, 82).addBox(-8.0F, -16.0F, -18.0F, 2.0F, 2.0F, 36.0F)
                        .texOffs(0, 82).addBox(6.0F, -16.0F, -18.0F, 2.0F, 2.0F, 36.0F)
                        .texOffs(128, 20).addBox(-15.0F, -10.0F, -12.0F, 30.0F, 2.0F, 2.0F)
                        .texOffs(128, 28).addBox(-6.0F, -16.0F, 8.0F, 12.0F, 2.0F, 6.0F),
                PartPose.ZERO);
        // The rear wheels turn on the rear axle, 11 pixels behind the middle, outside the bed.
        root.addOrReplaceChild("left_rear_wheel", rearWheel(), PartPose.offset(14.0F, -9.0F, -11.0F));
        root.addOrReplaceChild("right_rear_wheel", rearWheel(), PartPose.offset(-14.0F, -9.0F, -11.0F));
        // The front axle turns about the turntable, 11 pixels ahead of the middle, with its wheels and the shafts.
        PartDefinition front = root.addOrReplaceChild("front", CubeListBuilder.create()
                        .texOffs(128, 24).addBox(-12.0F, -8.0F, -1.0F, 24.0F, 2.0F, 2.0F)
                        .texOffs(168, 28).addBox(-4.0F, -14.0F, -2.0F, 8.0F, 6.0F, 4.0F)
                        // The crossbar that holds the shafts apart.
                        .texOffs(128, 20).addBox(-7.5F, -10.75F, 5.0F, 15.0F, 1.5F, 1.5F),
                PartPose.offset(0.0F, 0.0F, (float) (FarmWagonEntity.KINGPIN_FORWARD * 16.0)));
        front.addOrReplaceChild("left_front_wheel", frontWheel(), PartPose.offset(11.0F, -7.0F, 0.0F));
        front.addOrReplaceChild("right_front_wheel", frontWheel(), PartPose.offset(-11.0F, -7.0F, 0.0F));
        front.addOrReplaceChild("left_shaft", shaft(), PartPose.offset(7.5F, -10.0F, 0.0F));
        front.addOrReplaceChild("right_shaft", shaft(), PartPose.offset(-7.5F, -10.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A shaft, from the front axle out past the animal's hindquarters. */
    private static CubeListBuilder shaft() {
        return CubeListBuilder.create().texOffs(0, 82).addBox(-0.75F, -0.75F, 0.0F, 1.5F, 1.5F, 34.0F);
    }

    /**
     * A rear wheel 18 pixels across, rounded off: a tall box, a long box and a square one laid over each other, whose
     * sides show the same pixels of the same picture where they overlap, so they don't flicker.
     */
    private static CubeListBuilder rearWheel() {
        return CubeListBuilder.create()
                .texOffs(176, 0).addBox(-1.0F, -9.0F, -4.0F, 2.0F, 18.0F, 8.0F)
                .texOffs(196, 0).addBox(-1.0F, -4.0F, -9.0F, 2.0F, 8.0F, 18.0F)
                .texOffs(128, 40).addBox(-1.0F, -7.0F, -7.0F, 2.0F, 14.0F, 14.0F);
    }

    /** A front wheel 14 pixels across, made the same way. */
    private static CubeListBuilder frontWheel() {
        return CubeListBuilder.create()
                .texOffs(160, 40).addBox(-1.0F, -7.0F, -3.0F, 2.0F, 14.0F, 6.0F)
                .texOffs(176, 40).addBox(-1.0F, -3.0F, -7.0F, 2.0F, 6.0F, 14.0F)
                .texOffs(208, 40).addBox(-1.0F, -6.0F, -6.0F, 2.0F, 12.0F, 12.0F);
    }

    /**
     * Poses it: {@code spin} is how far its rear wheels have turned, in radians; {@code turn} how far the front axle is
     * turned from the bed, in degrees; parked, its shafts rest on the ground.
     */
    public void setupAnim(float spin, float turn, boolean hitched) {
        float rear = Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        float frontSpin = spin * (float) (FarmWagonEntity.REAR_WHEEL_RADIUS / FarmWagonEntity.FRONT_WHEEL_RADIUS);
        float fore = Mth.wrapDegrees(frontSpin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        leftRearWheel.xRot = -rear; // rolling forward: the top of the wheel moves towards the animal
        rightRearWheel.xRot = -rear;
        leftFrontWheel.xRot = -fore;
        rightFrontWheel.xRot = -fore;
        front.yRot = turn * Mth.DEG_TO_RAD;
        float shafts = hitched ? SHAFTS_UP : SHAFTS_DOWN;
        leftShaft.xRot = shafts;
        rightShaft.xRot = shafts;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
