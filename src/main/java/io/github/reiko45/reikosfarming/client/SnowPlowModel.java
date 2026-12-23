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
 * A Snow Plow on a Farm Tractor: a push frame of two steel arms hinged on a tube across the tractor's nose (outside a Front
 * Tank, if it has one), with a beam across their front ends, and on it an orange blade 48 pixels wide. The blade is a curved
 * moldboard (its foot and its top lip forward of its middle, so snow rolls over and away), with a steel cutting edge, ribs
 * behind it, a skid shoe at each end and a marker rod with a red tip at each corner, so the driver can see its ends over a
 * drift. It swings on a pin at its middle to throw the snow one way or the other, and the frame tips up on its hinge to lift
 * it.
 *
 * <p>Drawn in the tractor's own space, as the Front Loader is (see {@link FrontLoaderModel}): facing +z, the way the tractor
 * faces, with -y up and +x on the tractor's right, the origin on the ground under the tractor's middle.
 */
public class SnowPlowModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("snow_plow"), "main");
    /** The frame's hinge across the tractor's nose: pixels up from the ground, and ahead of the tractor's middle. */
    private static final float HINGE_HEIGHT = 4.0F;
    private static final float HINGE_AHEAD = 28.0F;
    /** How far ahead of the hinge the blade's pin is, in pixels: the blade's middle is 60 pixels ahead of the tractor's. */
    private static final float BLADE_AHEAD = 32.0F;
    /** How far the frame tips up on its hinge when the blade's raised: enough to lift the blade about 5 pixels. */
    private static final float LIFT_ANGLE = 5.0F / BLADE_AHEAD;
    /** How far the blade's turned off square, either way, to throw the snow off one end. */
    private static final float BLADE_ANGLE = 25.0F * Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart frame;
    private final ModelPart blade;

    public SnowPlowModel(ModelPart root) {
        this.root = root;
        this.frame = root.getChild("frame");
        this.blade = frame.getChild("blade");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // The two push arms, the hinge tube across the nose, the beam across their front ends, and the mount
                        // the blade's pin sits in.
                        .texOffs(0, 0).addBox(9.0F, -1.0F, 0.0F, 2.0F, 2.0F, 26.0F)
                        .texOffs(0, 0).addBox(-11.0F, -1.0F, 0.0F, 2.0F, 2.0F, 26.0F)
                        .texOffs(0, 46).addBox(-10.75F, -1.25F, -1.0F, 21.5F, 2.5F, 2.0F)
                        .texOffs(0, 46).addBox(-10.75F, -1.25F, 24.25F, 21.5F, 2.5F, 2.0F)
                        .texOffs(106, 24).addBox(-2.0F, -2.0F, 25.0F, 4.0F, 4.0F, 4.0F)
                        // The ram between the arms that lifts it, its bright rod out to the beam, and its hoses.
                        .texOffs(56, 0).addBox(-1.5F, -1.5F, 0.5F, 3.0F, 3.0F, 13.0F)
                        .texOffs(92, 0).addBox(-0.75F, -0.75F, 13.0F, 1.5F, 1.5F, 11.0F)
                        .texOffs(106, 13).addBox(-3.0F, -0.5F, 0.5F, 1.0F, 1.0F, 10.0F)
                        .texOffs(106, 13).addBox(2.0F, -0.5F, 0.5F, 1.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, -HINGE_HEIGHT, HINGE_AHEAD));
        frame.addOrReplaceChild("blade", CubeListBuilder.create()
                        // The moldboard, from the foot up: its foot, its hollow middle, its top and the lip that rolls the snow
                        // forward, then the steel cutting edge along the bottom.
                        .texOffs(0, 36).addBox(-24.0F, -4.0F, 0.0F, 48.0F, 3.0F, 2.0F)
                        .texOffs(0, 28).addBox(-24.0F, -10.0F, -2.0F, 48.0F, 6.0F, 2.0F)
                        .texOffs(0, 41).addBox(-24.0F, -13.0F, -1.0F, 48.0F, 3.0F, 2.0F)
                        .texOffs(0, 55).addBox(-24.0F, -14.0F, 0.0F, 48.0F, 1.0F, 2.0F)
                        .texOffs(0, 58).addBox(-24.0F, -1.0F, 1.0F, 48.0F, 1.0F, 2.0F)
                        // Three ribs behind it and the pin it turns on.
                        .texOffs(117, 0).addBox(-13.0F, -12.0F, -4.0F, 2.0F, 10.0F, 2.0F)
                        .texOffs(117, 0).addBox(-1.0F, -12.0F, -4.0F, 2.0F, 10.0F, 2.0F)
                        .texOffs(117, 0).addBox(11.0F, -12.0F, -4.0F, 2.0F, 10.0F, 2.0F)
                        .texOffs(100, 32).addBox(-1.75F, -6.75F, -6.0F, 3.5F, 3.5F, 4.0F)
                        // A skid shoe at each end, and a marker rod with a red tip at each top corner.
                        .texOffs(92, 13).addBox(-25.0F, -6.0F, -3.0F, 1.0F, 6.0F, 6.0F)
                        .texOffs(92, 13).addBox(24.0F, -6.0F, -3.0F, 1.0F, 6.0F, 6.0F)
                        .texOffs(88, 0).addBox(-23.5F, -28.0F, -0.5F, 1.0F, 14.0F, 1.0F)
                        .texOffs(88, 0).addBox(22.5F, -28.0F, -0.5F, 1.0F, 14.0F, 1.0F)
                        .texOffs(115, 32).addBox(-24.0F, -31.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(115, 32).addBox(22.0F, -31.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                        // The bar the ribs are tied with, the pin through the hinge, and the rubber flap over the lip.
                        .texOffs(0, 61).addBox(-23.0F, -9.0F, -3.0F, 46.0F, 1.5F, 1.0F)
                        .texOffs(56, 16).addBox(-0.75F, -8.0F, -5.25F, 1.5F, 6.5F, 2.0F)
                        .texOffs(0, 51).addBox(-22.0F, -14.5F, 1.5F, 44.0F, 1.0F, 2.5F),
                PartPose.offset(0.0F, HINGE_HEIGHT, BLADE_AHEAD));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Poses it: {@code lift} 0 with the blade down to 1 raised, {@code angle} -1 throwing to the left to 1 to the right. */
    public void setupAnim(float lift, float angle) {
        frame.xRot = lift * LIFT_ANGLE;
        // Turning it this way brings its right end back, so the snow slides off to the right.
        blade.yRot = angle * BLADE_ANGLE;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
