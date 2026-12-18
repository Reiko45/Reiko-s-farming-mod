package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A water buffalo: a broad, heavy body with a hump over the shoulders, short sturdy legs, a long head carried low with a
 * wide muzzle, drooping ears, great crescent horns sweeping out and back from the top of its head, an udder and a long
 * tufted tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. A buffalo wearing its plough has a yoke over its
 * shoulders, traces down both flanks to a crossbar behind it, and the plough itself trailing from that, its share in the
 * ground where it tills. Calves are this model drawn half size, without horns.
 *
 * <p>Each breed has horns of its own shape: a Murrah's are short and curled tight, a Mediterranean's sweep back and up, a
 * Jafarabadi's are heavy and flat, dropping down beside its neck and turning up at the tips. A Carabao, and a buffalo of no
 * breed, has the great crescents.
 */
public class WaterBuffaloModel extends HierarchicalModel<WaterBuffaloEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("water_buffalo"), "main");

    /** How far the head hangs below level, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.25F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart rightCurl;
    private final ModelPart leftCurl;
    private final ModelPart rightSweep;
    private final ModelPart leftSweep;
    private final ModelPart rightDroop;
    private final ModelPart leftDroop;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart udder;
    private final ModelPart harness;

    public WaterBuffaloModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.rightCurl = head.getChild("right_curl");
        this.leftCurl = head.getChild("left_curl");
        this.rightSweep = head.getChild("right_sweep");
        this.leftSweep = head.getChild("left_sweep");
        this.rightDroop = head.getChild("right_droop");
        this.leftDroop = head.getChild("left_droop");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.udder = root.getChild("udder");
        this.harness = root.getChild("harness");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The barrel, and the hump over the shoulders.
                        .texOffs(0, 0).addBox(-7.0F, 2.0F, -10.0F, 14.0F, 12.0F, 21.0F)
                        .texOffs(70, 0).addBox(-5.0F, -1.0F, -9.5F, 10.0F, 3.0F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-2.0F, 14.0F, 3.0F, 4.0F, 2.0F, 4.0F),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, and the broad muzzle in front of it.
                        .texOffs(0, 33).addBox(-4.0F, -3.0F, -8.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(32, 33).addBox(-3.0F, 0.0F, -11.0F, 6.0F, 5.0F, 3.0F)
                        // The ears, drooping out under the horns.
                        .texOffs(98, 11).addBox(-7.0F, -1.0F, -3.0F, 3.0F, 1.0F, 2.0F)
                        .texOffs(98, 11).mirror().addBox(4.0F, -1.0F, -3.0F, 3.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 6.0F, -10.0F));
        // Each horn sweeps out from the crown, tilted up a little, then curls back and up to its tip.
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(70, 11).addBox(-5.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, -2.5F, -4.0F, 0.0F, 0.0F, 0.3F));
        rightHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(84, 11).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-4.5F, 0.0F, 0.0F, 0.7F, 0.35F, 0.0F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .texOffs(70, 11).mirror().addBox(0.0F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, -2.5F, -4.0F, 0.0F, 0.0F, -0.3F));
        leftHorn.addOrReplaceChild("tip", CubeListBuilder.create()
                        .texOffs(84, 11).mirror().addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(4.5F, 0.0F, 0.0F, 0.7F, -0.35F, 0.0F));
        createCurls(head);
        createSweeps(head);
        createDroops(head);
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(122, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 11.0F, 0.15F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(108, 11).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(50, 33).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(50, 33).mirror()
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-4.5F, 14.0F, 7.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(4.5F, 14.0F, 7.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-4.5F, 14.0F, -6.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(4.5F, 14.0F, -6.5F));
        createHarness(root);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A Murrah's horns: short, from the crown back and up, then curling over forward and down in a tight ring, each turned a
     * little out to its side.
     */
    private static void createCurls(PartDefinition head) {
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition curl = head.addOrReplaceChild(left ? "left_curl" : "right_curl", box(70, 18, left)
                            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(3.0F * side, -2.5F, -3.0F, 0.6F, 0.4F * side, 0.0F));
            PartDefinition over = curl.addOrReplaceChild("over", box(80, 18, left)
                            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.5F, 1.3F, 0.0F, 0.0F));
            over.addOrReplaceChild("tip", box(90, 18, left)
                            .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.5F, 1.45F, 0.0F, 0.0F));
        }
    }

    /** A Mediterranean's horns: from the crown back and out, then up and in again at the tips, like a lyre's arms. */
    private static void createSweeps(PartDefinition head) {
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition sweep = head.addOrReplaceChild(left ? "left_sweep" : "right_sweep", box(96, 18, left)
                            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F),
                    PartPose.offsetAndRotation(3.0F * side, -2.5F, -4.0F, 0.25F, 0.65F * side, 0.0F));
            sweep.addOrReplaceChild("tip", box(108, 18, left)
                            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 3.5F, 0.85F, -0.6F * side, 0.0F));
        }
    }

    /**
     * A Jafarabadi's horns: broad and flat, out from the crown and down beside the neck, the tips turning up and back towards
     * the ears.
     */
    private static void createDroops(PartDefinition head) {
        for (int side = -1; side <= 1; side += 2) {
            boolean left = side > 0;
            PartDefinition droop = head.addOrReplaceChild(left ? "left_droop" : "right_droop", box(70, 24, left)
                            .addBox(left ? 0.0F : -3.0F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                    PartPose.offsetAndRotation(3.5F * side, -2.5F, -3.0F, 0.0F, 0.0F, 0.5F * side));
            PartDefinition hang = droop.addOrReplaceChild("hang", box(82, 24, left)
                            .addBox(-1.0F, 0.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                    PartPose.offsetAndRotation(2.5F * side, 0.0F, 0.0F, 0.55F, 0.0F, -0.2F * side));
            hang.addOrReplaceChild("tip", box(92, 24, left)
                            .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.5F, 1.9F, 0.0F, 0.0F));
        }
    }

    private static CubeListBuilder box(int u, int v, boolean mirror) {
        CubeListBuilder builder = CubeListBuilder.create().texOffs(u, v);
        return mirror ? builder.mirror() : builder;
    }

    /** The yoke, the traces and the plough behind, all one part that's only drawn while the buffalo wears its plough. */
    private static void createHarness(PartDefinition root) {
        PartDefinition harness = root.addOrReplaceChild("harness", CubeListBuilder.create()
                        // The yoke over the neck in front of the hump, and the bows hanging from it down both sides.
                        .texOffs(66, 33).addBox(-9.0F, 1.0F, -11.0F, 18.0F, 2.0F, 2.0F)
                        .texOffs(106, 33).addBox(-8.5F, 3.0F, -10.5F, 1.0F, 6.0F, 1.0F)
                        .texOffs(106, 33).mirror().addBox(7.5F, 3.0F, -10.5F, 1.0F, 6.0F, 1.0F)
                        // The crossbar the traces pull, behind the buffalo.
                        .texOffs(66, 37).addBox(-9.0F, 8.0F, 15.0F, 18.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        // The traces, from the bottoms of the bows back along the flanks to the ends of the crossbar.
        CubeListBuilder trace = CubeListBuilder.create().texOffs(110, 33).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 25.0F, 1.0F);
        harness.addOrReplaceChild("right_trace", trace, PartPose.offsetAndRotation(-8.5F, 8.5F, -10.0F, Mth.HALF_PI, 0.0F, 0.0F));
        harness.addOrReplaceChild("left_trace", trace, PartPose.offsetAndRotation(8.5F, 8.5F, -10.0F, Mth.HALF_PI, 0.0F, 0.0F));
        // The plough's beam slanting down and back from the crossbar to the share in the ground, and its two handles.
        harness.addOrReplaceChild("beam", CubeListBuilder.create()
                        .texOffs(114, 33).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 16.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 8.5F, 15.5F, 0.63F, 0.0F, 0.0F));
        harness.addOrReplaceChild("share", CubeListBuilder.create()
                        .texOffs(66, 39).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 21.0F, 25.0F));
        CubeListBuilder handle = CubeListBuilder.create().texOffs(122, 33).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 12.0F, 1.0F);
        harness.addOrReplaceChild("right_handle", handle, PartPose.offsetAndRotation(-1.5F, 22.0F, 27.0F, -0.55F, 0.0F, 0.0F));
        harness.addOrReplaceChild("left_handle", handle, PartPose.offsetAndRotation(1.5F, 22.0F, 27.0F, -0.55F, 0.0F, 0.0F));
        harness.addOrReplaceChild("handle_bar", CubeListBuilder.create()
                        .texOffs(84, 39).addBox(-2.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 12.6F, 33.2F));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WaterBuffaloEntity buffalo, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + HEAD_DROOP;
        float stride = limbSwing * 0.6662F;
        float swing = 1.2F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        // The tail sways lazily, and swishes as the buffalo walks.
        tail.zRot = Mth.sin(ageInTicks * 0.08F) * 0.12F + Mth.cos(stride) * 0.3F * limbSwingAmount;
        AnimalBreed breed = Breeds.breed(buffalo);
        boolean curls = breed == AnimalBreed.MURRAH;
        boolean sweeps = breed == AnimalBreed.MEDITERRANEAN;
        boolean droops = breed == AnimalBreed.JAFARABADI;
        boolean crescents = !curls && !sweeps && !droops;
        rightHorn.visible = !young && crescents;
        leftHorn.visible = !young && crescents;
        rightCurl.visible = !young && curls;
        leftCurl.visible = !young && curls;
        rightSweep.visible = !young && sweeps;
        leftSweep.visible = !young && sweeps;
        rightDroop.visible = !young && droops;
        leftDroop.visible = !young && droops;
        udder.visible = !young;
        harness.visible = !young && buffalo.hasPlough();
    }
}
