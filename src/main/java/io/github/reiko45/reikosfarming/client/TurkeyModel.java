package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.turkey.TurkeyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A turkey: a plump body on long legs, a thin bare neck, a small head with a red wattle under its chin and a snood hanging
 * over its beak, a tuft of beard on its breast, wings at its sides that open when it flaps ({@link BirdWings}) and a broad tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The tail is a row of flat feathers with a shorter row laid over
 * them: folded one on another and tipped back as it walks, and spread out in an upright fan behind it when it struts, when its body
 * puffs up, its head draws back and its wingtips drop. The feathers have different colours on each face and lie a hair apart, so it's
 * drawn with a culled render type. Poults are the same model drawn half size, with bigger heads.
 */
public class TurkeyModel extends HierarchicalModel<TurkeyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("turkey"), "main");

    /** The tail's long feathers each side of the middle one, and the shorter ones over them. */
    private static final int FEATHERS = 4;
    private static final int COVERTS = 3;
    /** How far each is turned from the next: folded, and fanned out, in radians. */
    private static final float FOLDED_SPREAD = 0.05F;
    private static final float FEATHER_SPREAD = 0.33F;
    private static final float COVERT_SPREAD = 0.42F;
    /** How far the tail tips back when it's folded (back and drooping over the rump), and when it's fanned. */
    private static final float TAIL_FOLDED = -1.95F;
    private static final float TAIL_FANNED = -0.2F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart[] feathers = new ModelPart[2 * FEATHERS + 1];
    private final ModelPart[] coverts = new ModelPart[2 * COVERTS + 1];
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public TurkeyModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        for (int i = 0; i < feathers.length; i++) {
            feathers[i] = tail.getChild("feather_" + i);
        }
        for (int i = 0; i < coverts.length; i++) {
            coverts[i] = tail.getChild("covert_" + i);
        }
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -4.5F, 8.0F, 7.0F, 9.5F)
                        .texOffs(0, 17).addBox(-3.5F, -4.0F, -3.875F, 7.0F, 0.5F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(39, 27).addBox(-2.5F, -4.5F, -2.0F, 5.0F, 0.5F, 6.0F)
                        .texOffs(8, 27).addBox(-3.5F, -3.375F, -5.75F, 7.0F, 6.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(41, 36).addBox(-2.75F, -2.25F, -6.5F, 5.5F, 4.5F, 1.0F)
                        .texOffs(32, 17).addBox(-3.5F, 3.0F, -4.25F, 7.0F, 1.0F, 8.0F)
                        .texOffs(11, 36).addBox(-3.5F, -3.25F, 4.75F, 7.0F, 5.0F, 1.0F)
                        .texOffs(42, 43).addBox(-2.5F, -2.75F, 5.5F, 5.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, 15.5F, 0.0F));
        // The beard of bristles on its breast.
        body.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(61, 27).addBox(-0.5F, 0.0F, -0.25F, 1.0F, 3.5F, 0.5F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -6.25F, -0.12F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(25, 27).addBox(-1.5F, -9.0F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(17, 49).addBox(-1.0F, -9.5F, -1.875F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(27, 49).addBox(-1.0F, -6.25F, -1.875F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 27).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.5F, 2.0F, new CubeDeformation(0.04F))
                        .texOffs(0, 36).addBox(-1.25F, -3.375F, -1.625F, 2.5F, 3.5F, 3.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(27, 36).addBox(-1.75F, -1.0F, -1.625F, 3.5F, 2.0F, 3.5F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.offset(0.0F, 13.0F, -4.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(58, 49).addBox(-0.5F, -0.625F, -1.625F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(14, 53).addBox(-0.5F, -0.125F, -1.25F, 1.0F, 1.0F, 1.5F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -7.5F, -2.25F, 0.12F, 0.0F, 0.0F));
        // The snood over its beak, and the wattle under its chin.
        head.addOrReplaceChild("snood", CubeListBuilder.create()
                        .texOffs(29, 53).addBox(-0.5F, -0.25F, -0.75F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.04F))
                        .texOffs(59, 43).addBox(-0.375F, 0.125F, -1.625F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.045F)),
                PartPose.offset(0.0F, -8.25F, -2.5F));
        head.addOrReplaceChild("wattle", CubeListBuilder.create()
                        .texOffs(54, 43).addBox(-0.5F, 0.0F, -1.125F, 1.0F, 2.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(58, 36).addBox(-0.75F, 1.5F, -0.75F, 1.5F, 2.5F, 1.5F),
                PartPose.offsetAndRotation(0.0F, -6.25F, -1.5F, 0.06F, 0.0F, 0.0F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create(),
                PartPose.offset(0.0F, 12.5F, 4.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(35, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 5.5F, 5.0F)
                            .texOffs(53, 0).addBox(left ? -0.1F : -0.9F, 0.25F, 4.5F, 1.0F, 4.5F, 4.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(35, 43).addBox(left ? -0.225F : -0.775F, 0.5F, 7.5F, 1.0F, 2.0F, 2.5F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(4.0F * out, 12.25F, -4.25F, -0.05F, -0.03F * out, -0.05F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 53).addBox(left ? 0.0F : -5.5F, -0.75F, -0.5F, 5.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(0, 49).addBox(left ? 0.0F : -5.5F, -0.25F, 1.0F, 5.5F, 0.5F, 3.0F)
                            .texOffs(35, 11).addBox(left ? 0.0F : -5.5F, 0.0F, 0.0F, 5.5F, 0.0F, 6.0F),
                    PartPose.offset(3.75F * out, 12.75F, -3.0F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(19, 53).addBox(left ? -0.2125F : -3.7875F, -0.5F, -0.25F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.2125F, -0.125F, 0.0F))
                            .texOffs(12, 43).addBox(left ? 0.0F : -6.5F, 0.0F, 0.0F, 6.5F, 0.0F, 5.0F),
                    PartPose.offset(5.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 43).addBox(-1.5F, -1.25F, -1.5F, 3.0F, 2.5F, 3.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(54, 36).addBox(-0.5F, 0.775F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.125F, -0.225F, -0.125F))
                            .texOffs(61, 31).addBox(-0.25F, 2.75F, 0.125F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offset(2.0F * out, 19.0F, 1.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(37, 49).addBox(-0.25F, 0.0F, -2.6375F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.1625F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 49).addBox(-0.25F, 0.0F, -2.775F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(51, 49).addBox(-0.25F, 0.0F, -2.5687F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.08F, 0.08F, -0.1512F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(33, 53).addBox(-0.25F, 0.0F, -1.3687F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.0512F)),
                    PartPose.offsetAndRotation(0.0F, 4.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        // The tail: long feathers each side of the middle one, and shorter ones in front of them, turned about its root to fan it.
        CubeListBuilder feather = CubeListBuilder.create().texOffs(47, 0).addBox(-1.5F, -10.0F, 0.0F, 3.0F, 10.0F, 0.0F);
        CubeListBuilder covert = CubeListBuilder.create().texOffs(58, 11).addBox(-1.5F, -5.5F, 0.0F, 3.0F, 5.5F, 0.0F);
        for (int i = -FEATHERS; i <= FEATHERS; i++) {
            tail.addOrReplaceChild("feather_" + (i + FEATHERS), feather, PartPose.offset(0.0F, 0.0F, 0.1F * Math.abs(i) + (i < 0 ? 0.05F : 0.0F)));
        }
        for (int i = -COVERTS; i <= COVERTS; i++) {
            tail.addOrReplaceChild("covert_" + (i + COVERTS), covert, PartPose.offset(0.0F, 0.0F, -0.3F + 0.06F * Math.abs(i) + (i < 0 ? 0.03F : 0.0F)));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(TurkeyEntity turkey, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(TurkeyEntity turkey, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float fan = turkey.fanAmount(partialTick);

        // A stately walk: long steps, the head bobbing back and forth with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.z += Mth.sin(step * 2.0F) * 0.8F * limbSwingAmount;

        // Wings: folded, or flapping in the air; drooping with their tips down while it struts.
        wings.flap(Mth.lerp(partialTick, turkey.oFlapSpeed, turkey.flapSpeed), Mth.lerp(partialTick, turkey.oFlap, turkey.flap));
        wings.move(fan * 0.5F, fan * 1.0F, 0.0F);
        wings.droop(fan * 0.12F);

        // The tail: folded and drooping as it walks, fanned out upright (and broader than its body) when it struts.
        tail.xRot = Mth.lerp(fan, TAIL_FOLDED, TAIL_FANNED);
        for (int i = 0; i < feathers.length; i++) {
            feathers[i].zRot = (i - FEATHERS) * Mth.lerp(fan, FOLDED_SPREAD, FEATHER_SPREAD);
        }
        for (int i = 0; i < coverts.length; i++) {
            coverts[i].zRot = (i - COVERTS) * Mth.lerp(fan, FOLDED_SPREAD, COVERT_SPREAD);
        }

        // Puffed up, with the head drawn back into its shoulders.
        float puff = 1.0F + fan * 0.12F;
        body.xScale = puff;
        body.yScale = puff;
        body.zScale = puff;
        head.z += fan * 1.5F;
        head.y += fan * 1.0F;
        head.xRot -= fan * 0.25F;
        if (turkey.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.25F;
        }
    }
}
