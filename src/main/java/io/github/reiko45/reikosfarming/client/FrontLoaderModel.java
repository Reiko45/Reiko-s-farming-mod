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
 * A Front Loader on a Farm Tractor: a post bolted to each side of the tractor's frame, between the big back wheels and the
 * steered front ones, a loader arm from the top of each post with a hydraulic ram under it, a cross tube between them, and
 * a steel bucket 44 pixels wide hung from their ends. The arms swing up on the posts to lift the bucket; a linkage keeps the
 * bucket level (curled back a little to hold its load when it's up), and it tips forward to empty.
 *
 * <p>Drawn in the tractor's own space, as the upgrades are (see {@link UpgradeModel}): facing +z, the way the tractor faces,
 * with -y up, but with the origin on the ground under the tractor's middle, so the arms reach the posts beside it. The arms
 * clear the front wheels and a Front Tank on the tractor's nose.
 */
public class FrontLoaderModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("front_loader"), "main");
    /** The arms' length, in pixels, from the pivot on top of the posts to the bucket's hinge. */
    public static final float ARM_LENGTH = 46.0F;
    /** The arms' pivot on top of the posts: in pixels up from the ground, and ahead of the tractor's middle. */
    public static final float PIVOT_HEIGHT = 25.0F;
    public static final float PIVOT_AHEAD = 8.0F;
    /** How the arms point when the bucket's down on the ground (its hinge 8 pixels up), and when it's raised. */
    private static final float ARMS_DOWN = -(float) Math.atan2(PIVOT_HEIGHT - 8.0F, 43.0F);
    private static final float ARMS_UP = 30.0F * Mth.DEG_TO_RAD;
    /** How far the bucket curls back to hold its load when it's raised, and how far it tips forward to empty. */
    private static final float CURL = 0.3F;
    private static final float TIP = 1.3F;
    /** How far below its hinge the bucket's floor is, in pixels: for drawing its load. */
    public static final float BUCKET_FLOOR = 7.0F;

    private final ModelPart root;
    private final ModelPart arms;
    private final ModelPart bucket;

    public FrontLoaderModel(ModelPart root) {
        this.root = root;
        this.arms = root.getChild("arms");
        this.bucket = arms.getChild("bucket");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // A post each side, standing on a bracket bolted to the side of the tractor's frame.
                        .texOffs(171, 0).addBox(10.0F, -27.0F, 5.0F, 3.0F, 20.0F, 6.0F)
                        .texOffs(171, 0).addBox(-13.0F, -27.0F, 5.0F, 3.0F, 20.0F, 6.0F)
                        .texOffs(223, 24).addBox(5.0F, -10.0F, 4.0F, 5.0F, 4.0F, 8.0F)
                        .texOffs(223, 24).addBox(-10.0F, -10.0F, 4.0F, 5.0F, 4.0F, 8.0F),
                PartPose.ZERO);
        PartDefinition arms = root.addOrReplaceChild("arms", CubeListBuilder.create()
                        // The two arms, a hydraulic ram under each, and the cross tube that ties them together.
                        .texOffs(0, 0).addBox(10.5F, -1.5F, -2.0F, 2.0F, 3.0F, 48.0F)
                        .texOffs(0, 0).addBox(-12.5F, -1.5F, -2.0F, 2.0F, 3.0F, 48.0F)
                        .texOffs(189, 0).addBox(11.0F, 1.5F, 3.0F, 1.0F, 2.0F, 22.0F)
                        .texOffs(189, 0).addBox(-12.0F, 1.5F, 3.0F, 1.0F, 2.0F, 22.0F)
                        .texOffs(188, 65).addBox(-10.5F, -1.0F, 40.0F, 21.0F, 2.0F, 2.0F)
                        // The rams' bright rods, and the hoses along the arms.
                        .texOffs(220, 48).addBox(11.25F, 2.0F, 25.0F, 0.5F, 1.0F, 8.0F)
                        .texOffs(220, 48).addBox(-11.75F, 2.0F, 25.0F, 0.5F, 1.0F, 8.0F)
                        .texOffs(100, 0).addBox(10.0F, -0.5F, 5.0F, 0.5F, 1.0F, 35.0F)
                        .texOffs(100, 0).addBox(-10.5F, -0.5F, 5.0F, 0.5F, 1.0F, 35.0F),
                PartPose.offset(0.0F, -PIVOT_HEIGHT, PIVOT_AHEAD));
        arms.addOrReplaceChild("bucket", CubeListBuilder.create()
                        // Its floor, back, sides (full height at the back, low at the front), the spill guard along the top
                        // of the back, the steel cutting edge, and the two ears the arms hinge on.
                        .texOffs(100, 48).addBox(-22.0F, 7.0F, -1.0F, 44.0F, 1.0F, 16.0F)
                        .texOffs(0, 51).addBox(-22.0F, -5.0F, -2.0F, 44.0F, 12.0F, 1.0F)
                        .texOffs(189, 24).addBox(21.0F, -1.0F, -1.0F, 1.0F, 8.0F, 16.0F)
                        .texOffs(189, 24).addBox(-22.0F, -1.0F, -1.0F, 1.0F, 8.0F, 16.0F)
                        .texOffs(223, 36).addBox(21.0F, -5.0F, -1.0F, 1.0F, 4.0F, 8.0F)
                        .texOffs(223, 36).addBox(-22.0F, -5.0F, -1.0F, 1.0F, 4.0F, 8.0F)
                        .texOffs(0, 64).addBox(-22.0F, -6.0F, -3.0F, 44.0F, 1.0F, 4.0F)
                        .texOffs(96, 65).addBox(-22.0F, 6.0F, 15.0F, 44.0F, 2.0F, 2.0F)
                        .texOffs(241, 36).addBox(10.0F, -3.0F, -4.0F, 3.0F, 6.0F, 2.0F)
                        .texOffs(241, 36).addBox(-13.0F, -3.0F, -4.0F, 3.0F, 6.0F, 2.0F)
                        // Teeth bolted along the cutting edge, and ribs down the outside of the back.
                        .texOffs(241, 44).addBox(-20.0F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(241, 44).addBox(-12.5F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(241, 44).addBox(-5.0F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(241, 44).addBox(3.0F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(241, 44).addBox(10.5F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(241, 44).addBox(18.0F, 6.5F, 16.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(235, 0).addBox(-5.0F, -5.0F, -3.0F, 2.0F, 12.5F, 1.0F)
                        .texOffs(235, 0).addBox(3.0F, -5.0F, -3.0F, 2.0F, 12.5F, 1.0F),
                PartPose.offset(0.0F, 0.0F, ARM_LENGTH));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** Poses it: {@code lift} 0 with the bucket down to 1 raised, {@code tip} 0 level to 1 tipped right over. */
    public void setupAnim(float lift, float tip) {
        arms.xRot = Mth.lerp(lift, ARMS_DOWN, ARMS_UP);
        bucket.xRot = -arms.xRot + lift * CURL - tip * TIP;
    }

    /** Moves {@code poseStack} from the model's origin to the bucket's hinge, turned with the bucket, as last posed. */
    public void toBucket(PoseStack poseStack) {
        root.translateAndRotate(poseStack);
        arms.translateAndRotate(poseStack);
        bucket.translateAndRotate(poseStack);
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
