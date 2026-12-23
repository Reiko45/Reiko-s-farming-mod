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
 * A Wheelbarrow: a plank tub 14 pixels wide on two rails that run from a fork round its iron-rimmed wheel at the front back
 * past the tub to the grips, with two legs under the back of the tub. Held, it tips up on its wheel so the legs leave the
 * ground and the grips come up to the hands of the player pushing it; left alone, it stands on its wheel and legs.
 *
 * <p>Drawn as the Seed Drill is (see {@link SeedDrillModel}): facing +z, with -y up, the origin on the ground under the
 * middle of the tub.
 */
public class WheelbarrowModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wheelbarrow"), "main");
    /** The wheel's axle: in pixels up from the ground, and ahead of the tub's middle. */
    public static final float AXLE_HEIGHT = 4.5F;
    public static final float AXLE_AHEAD = 12.0F;
    /** How high the tub's floor is, in pixels above the axle, and how deep the tub is inside. */
    public static final float FLOOR_ABOVE_AXLE = 3.5F;
    public static final float TUB_DEPTH = 6.0F;
    /** How far it tips up on its wheel when it's held, lifting its legs and bringing the grips up to the hands. */
    private static final float HELD_TILT = -12.0F * Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart wheel;

    public WheelbarrowModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.wheel = root.getChild("wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Everything but the wheel tips up round the axle, so it's laid out from there: up is -y, and the tub's middle is
        // 12 pixels behind (-z).
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The tub: its floor, its two sides, and its front and back boards.
                        .texOffs(0, 32).addBox(-6.0F, -3.5F, -21.0F, 12.0F, 1.0F, 18.0F)
                        .texOffs(62, 0).addBox(6.0F, -9.5F, -22.0F, 1.0F, 6.0F, 20.0F)
                        .texOffs(62, 0).addBox(-7.0F, -9.5F, -22.0F, 1.0F, 6.0F, 20.0F)
                        .texOffs(60, 48).addBox(-6.0F, -9.5F, -3.0F, 12.0F, 6.0F, 1.0F)
                        .texOffs(60, 48).addBox(-6.0F, -9.5F, -22.0F, 12.0F, 6.0F, 1.0F)
                        // The two rails under it, the cross piece joining them at the front, and the fork round the wheel.
                        .texOffs(0, 0).addBox(4.0F, -2.5F, -32.0F, 1.0F, 2.0F, 30.0F)
                        .texOffs(0, 0).addBox(-5.0F, -2.5F, -32.0F, 1.0F, 2.0F, 30.0F)
                        .texOffs(0, 51).addBox(-4.75F, -2.25F, -2.75F, 9.5F, 1.5F, 1.0F)
                        .texOffs(107, 18).addBox(2.0F, -2.5F, -3.0F, 1.0F, 3.0F, 4.0F)
                        .texOffs(107, 18).addBox(-3.0F, -2.5F, -3.0F, 1.0F, 3.0F, 4.0F)
                        .texOffs(112, 32).addBox(-3.25F, -0.5F, -0.5F, 6.5F, 1.0F, 1.0F)
                        // The grips at the back of the rails, and the two legs.
                        .texOffs(117, 24).addBox(4.0F, -2.5F, -35.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(117, 24).addBox(-5.0F, -2.5F, -35.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(117, 18).addBox(4.0F, -0.5F, -19.0F, 1.0F, 4.75F, 1.0F)
                        .texOffs(117, 18).addBox(-5.0F, -0.5F, -19.0F, 1.0F, 4.75F, 1.0F)
                        // The iron rim round the top of the tub, the feet under the legs, and the brace between them.
                        .texOffs(62, 26).addBox(5.75F, -10.0F, -22.5F, 1.5F, 1.0F, 21.0F)
                        .texOffs(62, 26).addBox(-7.25F, -10.0F, -22.5F, 1.5F, 1.0F, 21.0F)
                        .texOffs(86, 48).addBox(-5.75F, -10.0F, -3.25F, 11.5F, 1.0F, 1.5F)
                        .texOffs(86, 48).addBox(-5.75F, -10.0F, -22.25F, 11.5F, 1.0F, 1.5F)
                        .texOffs(112, 29).addBox(3.75F, 4.0F, -19.75F, 1.5F, 0.5F, 2.5F)
                        .texOffs(112, 29).addBox(-5.25F, 4.0F, -19.75F, 1.5F, 0.5F, 2.5F)
                        .texOffs(21, 51).addBox(-4.0F, 1.0F, -18.75F, 8.0F, 1.0F, 0.5F),
                PartPose.offset(0.0F, -AXLE_HEIGHT, AXLE_AHEAD));
        // The wheel, 9 pixels across.
        MachineWheels.at(107, 0).wheel(root, "wheel", 4.5F, 2.0F, 10, 0.75F, 1.5F, PartPose.offset(0.0F, -AXLE_HEIGHT, AXLE_AHEAD));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Poses it: {@code spin} is how far its wheel has turned, in radians; held, it tips up on its wheel. */
    public void setupAnim(float spin, boolean held) {
        wheel.xRot = -Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD; // rolling forward: the top moves ahead
        body.xRot = held ? HELD_TILT : 0.0F;
    }

    /** Moves {@code poseStack} from the model's origin to its axle, tipped with the tub, as last posed. */
    public void toTub(PoseStack poseStack) {
        root.translateAndRotate(poseStack);
        body.translateAndRotate(poseStack);
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
