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
 * A Seed Drill: an open seed box 36 pixels wide on a frame of two rails and two crossbars, hung on an axle with a wheel at
 * each end. Three seed tubes run down from the box, one over each row, to three iron furrow openers; behind them a drag
 * bar on two chains covers the seed over. Two long handles reach back from the rear crossbar to a grip: held, they rise to
 * the hands of the player pushing it; left alone, they rest on the ground.
 *
 * <p>Drawn as the wagon is (see {@link FarmWagonModel}): facing +z, with -y up, the origin on the ground under the middle
 * of the axle.
 */
public class SeedDrillModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("seed_drill"), "main");
    /** The seed box's floor, in pixels above the ground, and how deep the box is inside. */
    public static final float BOX_FLOOR = 11.0F;
    public static final float BOX_DEPTH = 6.0F;
    /** The handles' length, in pixels, from the rear crossbar to the grip. */
    private static final float HANDLE_LENGTH = 18.0F;
    /** How far the handles tip up to the hands when held, and down to the ground when not. */
    private static final float HANDLES_UP = -(float) Math.asin(4.0 / HANDLE_LENGTH);
    private static final float HANDLES_DOWN = (float) Math.asin(9.0 / HANDLE_LENGTH);
    /** Where the three rows run, in pixels across from the middle. */
    private static final float[] ROWS = {-16.0F, 0.0F, 16.0F};

    private final ModelPart root;
    private final ModelPart leftWheel;
    private final ModelPart rightWheel;
    private final ModelPart handles;

    public SeedDrillModel(ModelPart root) {
        this.root = root;
        this.leftWheel = root.getChild("left_wheel");
        this.rightWheel = root.getChild("right_wheel");
        this.handles = root.getChild("handles");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("box", CubeListBuilder.create()
                        // The seed box: its floor, front and back boards, and two ends standing on the rails.
                        .texOffs(0, 0).addBox(-17.0F, -12.0F, -3.0F, 34.0F, 1.0F, 6.0F)
                        .texOffs(0, 10).addBox(-18.0F, -18.0F, 3.0F, 36.0F, 7.0F, 1.0F)
                        .texOffs(0, 10).addBox(-18.0F, -18.0F, -4.0F, 36.0F, 7.0F, 1.0F)
                        .texOffs(74, 10).addBox(17.0F, -18.0F, -3.0F, 1.0F, 7.0F, 6.0F)
                        .texOffs(74, 10).addBox(-18.0F, -18.0F, -3.0F, 1.0F, 7.0F, 6.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("frame", CubeListBuilder.create()
                        // The two rails and the two crossbars.
                        .texOffs(72, 32).addBox(17.0F, -11.0F, -7.0F, 2.0F, 2.0F, 14.0F)
                        .texOffs(72, 32).addBox(-19.0F, -11.0F, -7.0F, 2.0F, 2.0F, 14.0F)
                        .texOffs(0, 32).addBox(-17.0F, -11.0F, 5.0F, 34.0F, 2.0F, 2.0F)
                        .texOffs(0, 32).addBox(-17.0F, -11.0F, -7.0F, 34.0F, 2.0F, 2.0F)
                        // The hangers down to the axle, and the axle.
                        .texOffs(80, 0).addBox(17.0F, -9.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(80, 0).addBox(-19.0F, -9.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(0, 24).addBox(-20.0F, -7.0F, -1.0F, 40.0F, 2.0F, 2.0F)
                        // The two chains at the back, and the drag bar hanging from them.
                        .texOffs(110, 0).addBox(11.5F, -9.0F, -6.5F, 1.0F, 7.0F, 1.0F)
                        .texOffs(110, 0).addBox(-12.5F, -9.0F, -6.5F, 1.0F, 7.0F, 1.0F)
                        .texOffs(0, 28).addBox(-18.0F, -2.0F, -7.0F, 36.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        CubeListBuilder rows = CubeListBuilder.create();
        for (float row : ROWS) {
            // A seed tube from the floor of the box, and an iron opener at its foot that cuts the furrow.
            rows.texOffs(88, 0).addBox(row - 1.0F, -11.0F, 1.0F, 2.0F, 7.0F, 2.0F);
            rows.texOffs(96, 0).addBox(row - 1.0F, -4.0F, 0.0F, 2.0F, 4.0F, 5.0F);
        }
        root.addOrReplaceChild("rows", rows, PartPose.ZERO);
        root.addOrReplaceChild("left_wheel", wheel(), PartPose.offset(21.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("right_wheel", wheel(), PartPose.offset(-21.0F, -6.0F, 0.0F));
        // The handles pivot at the rear crossbar and reach back (-z) to the grip.
        root.addOrReplaceChild("handles", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(6.0F, -1.0F, -HANDLE_LENGTH, 2.0F, 2.0F, HANDLE_LENGTH)
                        .texOffs(0, 48).addBox(-8.0F, -1.0F, -HANDLE_LENGTH, 2.0F, 2.0F, HANDLE_LENGTH)
                        .texOffs(88, 10).addBox(-8.0F, -1.0F, -HANDLE_LENGTH - 2.0F, 16.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -10.0F, -6.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /**
     * A wheel 12 pixels across, rounded off as the wagon's are: a tall box, a long box and a square one laid over each
     * other, whose sides show the same pixels of the same picture where they overlap, so they don't flicker.
     */
    private static CubeListBuilder wheel() {
        return CubeListBuilder.create()
                .texOffs(40, 48).addBox(-1.0F, -6.0F, -2.5F, 2.0F, 12.0F, 5.0F)
                .texOffs(54, 48).addBox(-1.0F, -2.5F, -6.0F, 2.0F, 5.0F, 12.0F)
                .texOffs(82, 48).addBox(-1.0F, -5.0F, -5.0F, 2.0F, 10.0F, 10.0F);
    }

    /** Poses it: {@code spin} is how far its wheels have turned, in radians; held, its handles are up at the hands. */
    public void setupAnim(float spin, boolean held) {
        float turn = Mth.wrapDegrees(spin * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        leftWheel.xRot = -turn; // rolling forward: the top of the wheel moves ahead
        rightWheel.xRot = -turn;
        handles.xRot = held ? HANDLES_UP : HANDLES_DOWN;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
