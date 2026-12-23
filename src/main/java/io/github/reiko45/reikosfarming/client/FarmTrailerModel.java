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
import net.minecraft.util.Mth;

/**
 * A Farm Trailer: a red-sided wooden bed 28 pixels wide and 40 long on two steel beams, with a taller headboard at the
 * front and a tailgate at the back, one axle with a wheel and a mudguard each side, and an A-frame tongue out to the
 * coupler, 34 pixels ahead of the middle at the height of a tow ball. Parked, it stands on a jack under the tongue.
 *
 * <p>Drawn as the attachments are (see {@link AttachmentModel}): facing +z, with -y up, the origin on the ground under
 * the bed's middle.
 */
public class FarmTrailerModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("farm_trailer"), "main");
    /** The bed's floor and the top of its sides, in pixels above the ground. */
    public static final float FLOOR = 14.0F;
    public static final float SIDES_TOP = 24.0F;

    private final ModelPart root;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart jack;

    public FarmTrailerModel(ModelPart root) {
        this.root = root;
        this.leftWheel = root.getChild("left_wheel");
        this.rightWheel = root.getChild("right_wheel");
        this.jack = root.getChild("jack");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bed", CubeListBuilder.create()
                // The floor, the sides, the headboard and the tailgate.
                .texOffs(0, 50).addBox(-14.0F, -14.0F, -20.0F, 28.0F, 2.0F, 40.0F)
                .texOffs(0, 0).addBox(13.0F, -24.0F, -20.0F, 1.0F, 10.0F, 40.0F)
                .texOffs(82, 0).addBox(-14.0F, -24.0F, -20.0F, 1.0F, 10.0F, 40.0F)
                .texOffs(136, 66).addBox(-13.0F, -26.0F, 19.0F, 26.0F, 12.0F, 1.0F)
                .texOffs(190, 73).addBox(-13.0F, -24.0F, -20.0F, 26.0F, 10.0F, 1.0F)
                // The two beams under the floor, the axle, and a mudguard over each wheel.
                .texOffs(164, 0).addBox(-9.0F, -12.0F, -20.0F, 2.0F, 2.0F, 40.0F)
                .texOffs(164, 0).addBox(7.0F, -12.0F, -20.0F, 2.0F, 2.0F, 40.0F)
                .texOffs(152, 84).addBox(-14.0F, -7.0F, -3.0F, 28.0F, 2.0F, 2.0F)
                .texOffs(193, 58).addBox(14.0F, -15.0F, -9.0F, 4.0F, 1.0F, 14.0F)
                .texOffs(193, 58).addBox(-18.0F, -15.0F, -9.0F, 4.0F, 1.0F, 14.0F)
                // Steel stakes that hold the sides up, the tailgate's latches, and a lamp at each back corner.
                .texOffs(248, 15).addBox(14.0F, -24.5F, 6.0F, 0.5F, 12.5F, 2.0F)
                .texOffs(248, 15).addBox(14.0F, -24.5F, -14.0F, 0.5F, 12.5F, 2.0F)
                .texOffs(248, 15).addBox(-14.5F, -24.5F, 6.0F, 0.5F, 12.5F, 2.0F)
                .texOffs(248, 15).addBox(-14.5F, -24.5F, -14.0F, 0.5F, 12.5F, 2.0F)
                .texOffs(248, 0).addBox(14.0F, -24.5F, 18.0F, 0.5F, 12.5F, 2.5F)
                .texOffs(248, 0).addBox(-14.5F, -24.5F, 18.0F, 0.5F, 12.5F, 2.5F)
                .texOffs(244, 42).addBox(-11.0F, -23.0F, -20.5F, 2.0F, 9.0F, 0.5F)
                .texOffs(244, 42).addBox(9.0F, -23.0F, -20.5F, 2.0F, 9.0F, 0.5F)
                .texOffs(244, 61).addBox(-13.5F, -12.0F, -20.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(244, 61).addBox(10.5F, -12.0F, -20.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(212, 84).addBox(-7.0F, -12.0F, 18.5F, 14.0F, 2.0F, 1.5F)
                .texOffs(212, 84).addBox(-7.0F, -12.0F, -19.5F, 14.0F, 2.0F, 1.5F)
                .texOffs(244, 52).addBox(-9.5F, -10.0F, -3.0F, 3.0F, 3.0F, 2.0F)
                .texOffs(244, 52).addBox(6.5F, -10.0F, -3.0F, 3.0F, 3.0F, 2.0F)
                // The tongue out to the coupler, which sits on the tow ball, 10 pixels up.
                .texOffs(136, 50).addBox(-1.0F, -12.0F, 20.0F, 2.0F, 2.0F, 12.0F)
                .texOffs(136, 79).addBox(-2.0F, -12.0F, 32.0F, 4.0F, 3.0F, 4.0F),
                PartPose.ZERO);
        // The A-frame's two braces, from the coupler back to the beams under the headboard.
        float brace = (float) Math.atan2(8.0, 12.0);
        float length = (float) Math.sqrt(8.0 * 8.0 + 12.0 * 12.0);
        root.addOrReplaceChild("left_brace", CubeListBuilder.create()
                .texOffs(193, 42).addBox(-0.75F, -0.75F, -length, 1.5F, 1.5F, length),
                PartPose.offsetAndRotation(0.0F, -11.0F, 32.0F, 0.0F, -brace, 0.0F));
        root.addOrReplaceChild("right_brace", CubeListBuilder.create()
                .texOffs(193, 42).addBox(-0.75F, -0.75F, -length, 1.5F, 1.5F, length),
                PartPose.offsetAndRotation(0.0F, -11.0F, 32.0F, 0.0F, brace, 0.0F));
        // The wheels turn on the axle, 2 pixels behind the middle.
        MachineWheels.at(164, 42).wheel(root, "left_wheel", 6.0F, 3.0F, 12, 1.0F, 2.5F, PartPose.offset(15.75F, -6.0F, -2.0F));
        MachineWheels.at(164, 42).wheel(root, "right_wheel", 6.0F, 3.0F, 12, 1.0F, 2.5F, PartPose.offset(-15.75F, -6.0F, -2.0F));
        // The jack it stands on when it's parked, under the tongue.
        root.addOrReplaceChild("jack", CubeListBuilder.create()
                .texOffs(248, 30).addBox(-0.5F, -11.0F, 28.0F, 1.0F, 11.0F, 1.0F)
                .texOffs(244, 57).addBox(-1.5F, -1.0F, 27.0F, 3.0F, 1.0F, 3.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** Poses it: {@code spin} is how far its wheels have turned, in radians; parked, it's down on its jack. */
    public void setupAnim(float spin, boolean hitched) {
        float turn = Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        leftWheel.xRot = -turn; // rolling forward: the top of the wheel moves towards the tractor
        rightWheel.xRot = -turn;
        jack.visible = !hitched;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
