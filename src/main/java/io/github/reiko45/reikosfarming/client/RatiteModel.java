package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ratite.RatiteEntity;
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
 * An ostrich, an emu or a rhea: a round feathered body on long bare legs (a thigh, and a shin that folds back at the ankle, on a
 * two-toed foot), a long neck with a small head and a flat beak, wings at its sides, and for the ostrich a tuft of tail plumes.
 * The birds share the parts and their movements but not their shapes: {@link #createOstrichLayer} is taller and longer-necked,
 * {@link #createEmuLayer} shaggier, with a skirt of loose feathers over its hips and wings too small to see, and
 * {@link #createRheaLayer} smaller, with big soft wings drooping over its sides like a cloak.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It strides with its neck bobbing; running, it holds its
 * wings out; in the air, over a fence, it tucks its legs up; and an ostrich kicks forward with its right foot. A rhea cock
 * brooding a clutch sits down on it, its legs folded away under it. Chicks are the same model drawn small, with a shorter neck
 * and a bigger head.
 */
public class RatiteModel<T extends RatiteEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation OSTRICH_LAYER = new ModelLayerLocation(ReikosFarming.id("ostrich"), "main");
    public static final ModelLayerLocation EMU_LAYER = new ModelLayerLocation(ReikosFarming.id("emu"), "main");
    public static final ModelLayerLocation RHEA_LAYER = new ModelLayerLocation(ReikosFarming.id("rhea"), "main");

    /** How far the neck leans forward as it stands. */
    private static final float NECK_LEAN = 0.12F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightShin;
    private final ModelPart leftShin;

    public RatiteModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.rightShin = rightLeg.getChild("shin");
        this.leftShin = leftLeg.getChild("shin");
    }

    /** The ostrich: two and a half blocks to the top of its head. Texture 128x64. */
    public static LayerDefinition createOstrichLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.0F, -6.0F, 9.0F, 8.0F, 12.0F)
                        // A rounder back and belly, so it isn't a box.
                        .texOffs(0, 40).addBox(-3.5F, -5.0F, -5.0F, 7.0F, 1.0F, 10.0F)
                        .texOffs(36, 40).addBox(-3.5F, 4.0F, -4.0F, 7.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 1.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -5.0F, NECK_LEAN, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 4.0F)
                        .texOffs(60, 8).addBox(-1.0F, -1.5F, -5.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -11.0F, 0.0F));
        // The plumes of the tail drooping over its rump.
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(100, 0).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 5.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 5.0F, -0.5F, 0.0F, 0.0F));
        // Wings folded flat along its sides, their white plumes trailing at the back.
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(76, 0).addBox(-1.0F, 0.0F, -5.0F, 1.0F, 6.0F, 10.0F),
                PartPose.offset(-4.5F, -2.0F, 1.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(76, 0).mirror().addBox(0.0F, 0.0F, -5.0F, 1.0F, 6.0F, 10.0F),
                PartPose.offset(4.5F, -2.0F, 1.0F));
        addLeg(root, "right_leg", -2.5F, 6.0F, 1.5F, false, 0, 26, 14, 26, 24, 26, 7.0F, 11.0F);
        addLeg(root, "left_leg", 2.5F, 6.0F, 1.5F, true, 0, 26, 14, 26, 24, 26, 7.0F, 11.0F);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The emu: shorter and shaggier, two blocks to the top of its head. Texture 128x64. */
    public static LayerDefinition createEmuLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.0F, -6.0F, 9.0F, 8.0F, 12.0F)
                        // The skirt of loose feathers hanging over its hips and rump.
                        .texOffs(0, 22).addBox(-5.0F, 1.0F, -4.0F, 10.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -5.0F, NECK_LEAN, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(54, 7).addBox(-1.0F, -1.5F, -4.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 2.0F, 6.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(68, 0).addBox(-1.0F, 0.0F, -2.0F, 1.0F, 3.0F, 4.0F),
                PartPose.offset(-4.5F, 2.0F, -1.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(68, 0).mirror().addBox(0.0F, 0.0F, -2.0F, 1.0F, 3.0F, 4.0F),
                PartPose.offset(4.5F, 2.0F, -1.0F));
        addLeg(root, "right_leg", -2.0F, 10.0F, 1.0F, false, 44, 12, 58, 12, 68, 12, 6.0F, 8.0F);
        addLeg(root, "left_leg", 2.0F, 10.0F, 1.0F, true, 44, 12, 58, 12, 68, 12, 6.0F, 8.0F);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The rhea: smaller than an emu, a long thin neck and big drooping wings, under two blocks to the top of its head. 128x64. */
    public static LayerDefinition createRheaLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 10.0F)
                        // A rounder back, so it isn't a box.
                        .texOffs(0, 40).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 6.0F, -4.5F, NECK_LEAN, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(46, 7).addBox(-1.0F, -1.5F, -4.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 6.0F, 5.0F));
        // The wings: long and loose, drooping over its sides down past its belly.
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(-1.0F, 0.0F, -4.0F, 1.0F, 5.0F, 9.0F),
                PartPose.offset(-3.5F, 6.0F, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(60, 0).mirror().addBox(0.0F, 0.0F, -4.0F, 1.0F, 5.0F, 9.0F),
                PartPose.offset(3.5F, 6.0F, 0.0F));
        addLeg(root, "right_leg", -1.8F, 11.0F, 1.0F, false, 0, 20, 14, 20, 24, 20, 5.0F, 8.0F);
        addLeg(root, "left_leg", 1.8F, 11.0F, 1.0F, true, 0, 20, 14, 20, 24, 20, 5.0F, 8.0F);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A leg hung from the hip at {@code x, y, z}: a feathered thigh {@code thigh} long (the top pixel tucked up into the body), and
     * at the knee a bare shin {@code shin} long ending in a foot of two toes, pointing forward.
     */
    private static void addLeg(PartDefinition root, String name, float x, float y, float z, boolean mirror, int thighU, int thighV,
            int shinU, int shinV, int footU, int footV, float thigh, float shin) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                        .texOffs(thighU, thighV).addBox(-1.5F, -1.0F, -1.5F, 3.0F, thigh, 3.0F),
                PartPose.offset(x, y, z));
        leg.addOrReplaceChild("shin", CubeListBuilder.create().mirror(mirror)
                        .texOffs(shinU, shinV).addBox(-1.0F, 0.0F, -1.0F, 2.0F, shin, 2.0F)
                        .texOffs(footU, footV).addBox(-1.5F, shin, -3.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, thigh - 1.0F, 0.0F));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Long, slow strides, the shins folding back as each foot comes up, and the neck bobbing with them.
        float step = limbSwing * 0.5F;
        float swing = Math.min(1.0F, limbSwingAmount);
        rightLeg.xRot = Mth.cos(step) * 0.9F * swing;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 0.9F * swing;
        rightShin.xRot = (Mth.sin(step) + 1.0F) * 0.35F * swing;
        leftShin.xRot = (Mth.sin(step + Mth.PI) + 1.0F) * 0.35F * swing;
        neck.xRot = NECK_LEAN + Mth.sin(step * 2.0F) * 0.08F * swing + swing * 0.25F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = headPitch * Mth.DEG_TO_RAD - neck.xRot;

        // Wings held out a little as it runs.
        float spread = 0.05F + Math.max(0.0F, swing - 0.4F) * 0.7F;
        rightWing.zRot = spread;
        leftWing.zRot = -spread;

        // In the air, over a fence: legs tucked up under it and wings out for balance.
        if (bird.isLeaping()) {
            rightLeg.xRot = -0.9F;
            leftLeg.xRot = -0.7F;
            rightShin.xRot = 1.5F;
            leftShin.xRot = 1.4F;
            rightWing.zRot = 0.7F;
            leftWing.zRot = -0.7F;
        }

        // A kick: the right foot lashing forward.
        if (attackTime > 0.0F) {
            float kick = Mth.sin(attackTime * Mth.PI);
            rightLeg.xRot = -kick * 1.5F;
            rightShin.xRot = (1.0F - kick) * 0.8F;
            neck.xRot -= kick * 0.3F;
        }

        // A rhea cock on his nest: sat down on the clutch, his legs folded away under him and his belly on the ground.
        boolean sitting = bird.isSittingDown();
        rightLeg.visible = !sitting;
        leftLeg.visible = !sitting;
        if (sitting) {
            root.y += 23.0F - rightLeg.getInitialPose().y;
            neck.xRot = NECK_LEAN + 0.1F;
            rightWing.zRot = 0.25F;
            leftWing.zRot = -0.25F;
        }

        // A chick: a short neck and a big head.
        if (young) {
            neck.yScale = 0.55F;
            head.yScale = 1.0F / 0.55F * 1.4F;
            head.xScale = 1.4F;
            head.zScale = 1.4F;
        }
    }
}
