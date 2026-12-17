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
 * A Horse Plough: a walking plough two and a half blocks long. An ash beam runs from the clevis at the nose, over a little
 * iron gauge wheel, back between the two long handles; under it hang the coulter, a knife that cuts the sod ahead of the
 * share, and the standard carrying the share, the landside on the left and the polished mouldboard that sweeps and twists out
 * to the right to turn the furrow over. A whippletree hangs on the clevis for the traces.
 *
 * <p>Drawn as the Farm Wagon is (see {@link FarmWagonModel}): facing +z, with -y up and +x to its right, the origin on the
 * ground under the point of the share.
 */
public class HorsePloughModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("horse_plough"), "main");
    public static final int TEXTURE_WIDTH = 128;
    public static final int TEXTURE_HEIGHT = 64;
    /** Where the traces hook onto the ends of the whippletree: how far ahead of the share, out to either side and up, in pixels. */
    public static final float WHIPPLETREE_FORWARD = 22.5F;
    public static final float WHIPPLETREE_SIDE = 7.5F;
    public static final float WHIPPLETREE_HEIGHT = 10.5F;
    /** How far left of the share the bottom edge of the landside is, in pixels: it lies on that edge, tipped up. */
    public static final float LANDSIDE_EDGE = 1.5F;
    /** Where on the texture the traces' leather is: an 8 by 4 patch. */
    public static final int STRAP_U = 112;
    public static final int STRAP_V = 48;

    private final ModelPart root;
    private final ModelPart wheel;

    public HorsePloughModel(ModelPart root) {
        this.root = root;
        this.wheel = root.getChild("wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // The beam, from between the handles out to the clevis at the nose.
                        .texOffs(0, 0).addBox(-1.0F, -11.75F, -14.0F, 2.0F, 2.5F, 32.0F)
                        // The standard (the frog's post) down from the beam to the share.
                        .texOffs(70, 0).addBox(-1.0F, -9.25F, -5.0F, 2.0F, 7.5F, 4.0F)
                        // The landside, the flat iron bar that runs along the furrow wall on the left, and the share: a flat
                        // blade, wide at the back under the mouldboard and pointed at the front-left.
                        .texOffs(70, 12).addBox(-1.5F, -2.5F, -9.0F, 1.0F, 2.5F, 11.0F)
                        .texOffs(96, 0).addBox(-1.5F, -1.0F, -1.0F, 6.0F, 1.0F, 4.0F)
                        .texOffs(96, 6).addBox(-1.5F, -1.0F, 3.0F, 3.0F, 1.0F, 3.5F)
                        // The rung between the handles, the gauge wheel's bracket and the clevis at the nose.
                        .texOffs(48, 36).addBox(-3.75F, -13.9F, -17.9F, 7.5F, 1.0F, 1.0F)
                        .texOffs(66, 36).addBox(1.0F, -9.5F, 13.5F, 1.0F, 6.0F, 1.0F)
                        .texOffs(66, 44).addBox(-0.75F, -11.25F, 18.0F, 1.5F, 1.5F, 2.5F),
                PartPose.ZERO);
        // The mouldboard, two plates of polished steel rising from the back of the share and sweeping back and out to the right,
        // the second twisted further over, so the furrow slice rides up it and is laid over upside down.
        root.addOrReplaceChild("mouldboard", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(0.0F, -6.5F, -6.0F, 0.75F, 6.5F, 6.0F),
                PartPose.offsetAndRotation(0.5F, 0.0F, 2.5F, 0.0F, -0.45F, 0.3F));
        root.addOrReplaceChild("mouldboard_wing", CubeListBuilder.create()
                        .texOffs(110, 12).addBox(0.0F, -7.0F, -5.0F, 0.75F, 7.0F, 5.0F),
                PartPose.offsetAndRotation(3.0F, 0.0F, -2.4F, 0.0F, -0.95F, 0.55F));
        // The coulter, a knife hanging from the beam, raked back so its edge meets the ground just ahead of the share.
        root.addOrReplaceChild("coulter", CubeListBuilder.create()
                        .texOffs(116, 0).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 8.5F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -9.25F, 9.5F, -0.3F, 0.0F, 0.0F));
        // The handles, from either side of the frog back and up past the end of the beam, spreading apart to the grips.
        CubeListBuilder handle = CubeListBuilder.create().texOffs(0, 36).addBox(-0.75F, -0.75F, -22.0F, 1.5F, 1.5F, 22.0F);
        root.addOrReplaceChild("left_handle", handle, PartPose.offsetAndRotation(-1.25F, -2.0F, -4.0F, -0.7F, 0.18F, 0.0F));
        root.addOrReplaceChild("right_handle", handle, PartPose.offsetAndRotation(1.25F, -2.0F, -4.0F, -0.7F, -0.18F, 0.0F));
        // The gauge wheel, seven pixels across, on the right of the beam's front: rounded off like the wagon's wheels.
        root.addOrReplaceChild("wheel", CubeListBuilder.create()
                        .texOffs(72, 36).addBox(-0.5F, -3.5F, -1.5F, 1.0F, 7.0F, 3.0F)
                        .texOffs(80, 36).addBox(-0.5F, -1.5F, -3.5F, 1.0F, 3.0F, 7.0F)
                        .texOffs(96, 36).addBox(-0.5F, -2.75F, -2.75F, 1.0F, 5.5F, 5.5F),
                PartPose.offset(2.5F, -3.5F, 14.0F));
        // The whippletree, hung across the front on a link from the clevis; the traces hook onto its ends.
        root.addOrReplaceChild("whippletree", CubeListBuilder.create()
                        .texOffs(0, 60).addBox(-8.0F, -0.75F, -0.75F, 16.0F, 1.5F, 1.5F)
                        .texOffs(36, 60).addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 2.5F),
                PartPose.offset(0.0F, -WHIPPLETREE_HEIGHT, WHIPPLETREE_FORWARD));
        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    /** Poses it: {@code spin} is how far its gauge wheel has turned, in radians. */
    public void setupAnim(float spin) {
        wheel.xRot = -Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD; // rolling forward: the top moves towards the nose
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
