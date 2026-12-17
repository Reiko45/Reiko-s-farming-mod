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
 * A Horse Seeder: a grain drill nearly three blocks across. A long seed box with its lid propped open stands on a frame of two
 * rails and two crossbars, over an axle with a tall iron-tyred wheel at each end. Three seed tubes run down from the floor of the
 * box, one over each row, to three hoe openers on long drag bars hinged at the front crossbar; a lever lifts them all clear of
 * the ground. Behind, a drag bar on two chains covers the seed over. A short tongue reaches forward to the whippletree.
 *
 * <p>Drawn as the Horse Plough is (see {@link HorsePloughModel}): facing +z, with -y up and +x to its right, the origin on the
 * ground under the middle of the axle.
 */
public class HorseSeederModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("horse_seeder"), "main");
    public static final int TEXTURE_WIDTH = 128;
    public static final int TEXTURE_HEIGHT = 128;
    /** The seed box's floor, in pixels above the ground, and how deep the box is inside. */
    public static final float BOX_FLOOR = 14.0F;
    public static final float BOX_DEPTH = 7.0F;
    /** Where the traces hook onto the ends of the whippletree: how far ahead of the axle, out to either side and up, in pixels. */
    public static final float WHIPPLETREE_FORWARD = 24.5F;
    public static final float WHIPPLETREE_SIDE = 7.5F;
    public static final float WHIPPLETREE_HEIGHT = 11.5F;
    /** Where on the texture the traces' leather is: an 8 by 4 patch. */
    public static final int STRAP_U = 112;
    public static final int STRAP_V = 120;
    /** Where the three rows run, in pixels across from the middle. */
    private static final float[] ROWS = {-16.0F, 0.0F, 16.0F};
    /** The openers' drag bars, from their hinge on the front crossbar down to the shoes: how long, and how steep set to work. */
    private static final float OPENER_LENGTH = 13.4F;
    private static final float OPENERS_DOWN = 1.107F;
    private static final float OPENERS_UP = OPENERS_DOWN - 0.45F;

    private final ModelPart root;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart openers;

    public HorseSeederModel(ModelPart root) {
        this.root = root;
        this.leftWheel = root.getChild("left_wheel");
        this.rightWheel = root.getChild("right_wheel");
        this.openers = root.getChild("openers");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("box", CubeListBuilder.create()
                        // The seed box: its floor, front and back boards, and its two ends.
                        .texOffs(0, 0).addBox(-21.0F, -BOX_FLOOR, -3.0F, 42.0F, 1.0F, 6.0F)
                        .texOffs(0, 8).addBox(-22.0F, -BOX_FLOOR - BOX_DEPTH, 3.0F, 44.0F, BOX_DEPTH + 1.0F, 1.0F)
                        .texOffs(0, 8).addBox(-22.0F, -BOX_FLOOR - BOX_DEPTH, -4.0F, 44.0F, BOX_DEPTH + 1.0F, 1.0F)
                        .texOffs(96, 0).addBox(21.0F, -BOX_FLOOR - BOX_DEPTH, -3.0F, 1.0F, BOX_DEPTH + 1.0F, 6.0F)
                        .texOffs(96, 0).addBox(-22.0F, -BOX_FLOOR - BOX_DEPTH, -3.0F, 1.0F, BOX_DEPTH + 1.0F, 6.0F),
                PartPose.ZERO);
        // The lid, hinged along the back of the box and propped open, leaning back a little.
        root.addOrReplaceChild("lid", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-22.0F, -1.0F, 0.0F, 44.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -BOX_FLOOR - BOX_DEPTH, -4.0F, 1.83F, 0.0F, 0.0F));
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // The two rails under the ends of the box, and the two crossbars.
                        .texOffs(0, 26).addBox(19.0F, -13.0F, -9.0F, 2.0F, 2.0F, 18.0F)
                        .texOffs(0, 26).addBox(-21.0F, -13.0F, -9.0F, 2.0F, 2.0F, 18.0F)
                        .texOffs(40, 26).addBox(-19.0F, -13.0F, 7.0F, 38.0F, 2.0F, 2.0F)
                        .texOffs(40, 26).addBox(-19.0F, -13.0F, -9.0F, 38.0F, 2.0F, 2.0F)
                        // The axle.
                        .texOffs(0, 46).addBox(-27.0F, -11.0F, -1.0F, 54.0F, 2.0F, 2.0F)
                        // The tongue forward from the front crossbar, and the clevis at its end.
                        .texOffs(40, 30).addBox(-1.0F, -12.5F, 9.0F, 2.0F, 2.0F, 13.0F)
                        .texOffs(72, 30).addBox(-0.75F, -12.25F, 22.0F, 1.5F, 1.5F, 2.0F)
                        // The two chains at the back, and the covering bar hanging from them.
                        .texOffs(44, 52).addBox(11.6F, -11.0F, -8.4F, 0.8F, 9.5F, 0.8F)
                        .texOffs(44, 52).addBox(-12.4F, -11.0F, -8.4F, 0.8F, 9.5F, 0.8F)
                        .texOffs(0, 70).addBox(-20.0F, -1.5F, -9.0F, 40.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        CubeListBuilder tubes = CubeListBuilder.create();
        CubeListBuilder openers = CubeListBuilder.create();
        for (float row : ROWS) {
            // A seed tube down from the floor of the box, and its opener: a drag bar hinged at the front crossbar, with an iron
            // shoe at its foot that cuts the drill the seed drops into.
            tubes.texOffs(110, 30).addBox(row - 1.0F, -13.0F, 1.0F, 2.0F, 8.0F, 2.0F);
            openers.texOffs(0, 52).addBox(row - 0.75F, -0.75F, -OPENER_LENGTH, 1.5F, 1.5F, OPENER_LENGTH);
            openers.texOffs(32, 52).addBox(row - 1.0F, -1.5F, -OPENER_LENGTH - 1.5F, 2.0F, 3.0F, 2.5F);
        }
        root.addOrReplaceChild("tubes", tubes, PartPose.ZERO);
        root.addOrReplaceChild("openers", openers, PartPose.offsetAndRotation(0.0F, -12.0F, 8.0F, OPENERS_DOWN, 0.0F, 0.0F));
        root.addOrReplaceChild("left_wheel", wheel(), PartPose.offset(25.0F, -10.0F, 0.0F));
        root.addOrReplaceChild("right_wheel", wheel(), PartPose.offset(-25.0F, -10.0F, 0.0F));
        root.addOrReplaceChild("whippletree", CubeListBuilder.create()
                        .texOffs(72, 36).addBox(-8.0F, -0.75F, -0.75F, 16.0F, 1.5F, 1.5F),
                PartPose.offset(0.0F, -WHIPPLETREE_HEIGHT, WHIPPLETREE_FORWARD));
        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    /**
     * A wheel 20 pixels across, rounded off as the wagon's are: a tall box, a long box and a square one laid over each other,
     * whose sides show the same pixels of the same picture where they overlap, so they don't flicker.
     */
    private static CubeListBuilder wheel() {
        return CubeListBuilder.create()
                .texOffs(0, 74).addBox(-1.0F, -10.0F, -4.5F, 2.0F, 20.0F, 9.0F)
                .texOffs(24, 74).addBox(-1.0F, -4.5F, -10.0F, 2.0F, 9.0F, 20.0F)
                .texOffs(70, 74).addBox(-1.0F, -7.5F, -7.5F, 2.0F, 15.0F, 15.0F);
    }

    /** Poses it: {@code spin} is how far its wheels have turned, in radians; {@code raised} how far its openers are lifted. */
    public void setupAnim(float spin, float raised) {
        float turn = Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        leftWheel.xRot = -turn; // rolling forward: the top of the wheel moves ahead
        rightWheel.xRot = -turn;
        openers.xRot = Mth.lerp(raised, OPENERS_DOWN, OPENERS_UP);
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
