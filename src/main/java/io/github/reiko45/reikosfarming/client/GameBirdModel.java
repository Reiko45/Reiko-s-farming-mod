package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamebird.GameBirdEntity;
import io.github.reiko45.reikosfarming.gamebird.PheasantEntity;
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
 * A pheasant or a partridge, which share their parts and how they move: a body with its breast, a neck and head with its beak,
 * a tail, wings folded along the sides and short legs. A pheasant has a long neck, a cock's long tail and his ear tufts (a hen
 * has a shorter tail); a partridge is round and short-necked, with a short tail that droops.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It walks with a jerky, head-forward stride, and when it's
 * flushed its wings whirr, spread wide, its legs trailing.
 */
public class GameBirdModel<T extends GameBirdEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation PHEASANT = new ModelLayerLocation(ReikosFarming.id("pheasant"), "main");
    public static final ModelLayerLocation PARTRIDGE = new ModelLayerLocation(ReikosFarming.id("partridge"), "main");

    /** How far a pheasant holds its tail up, in radians. */
    private static final float TAIL_LIFT = 0.1F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    // A pheasant's: the hen's shorter tail, and the cock's ear tufts.
    private final ModelPart henTail;
    private final ModelPart tufts;
    private float partialTick;

    public GameBirdModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.henTail = root.hasChild("hen_tail") ? root.getChild("hen_tail") : null;
        this.tufts = head.hasChild("tufts") ? head.getChild("tufts") : null;
    }

    /**
     * A pheasant: long-bodied, with a thick neck (a cock's white collar at its foot), a small head with ear tufts on a cock, and a
     * cock's long tail held up a little, broad at the base and tapering to a point; a hen's tail is half as long.
     */
    public static LayerDefinition createPheasantLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.5F, 6.0F, 5.0F, 9.0F)
                        .texOffs(30, 0).addBox(-2.5F, -2.0F, -5.5F, 5.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The neck, the head, and the short, pale beak.
                        .texOffs(42, 0).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(0, 14).addBox(-1.5F, -5.5F, -3.0F, 3.0F, 3.0F, 4.0F)
                        .texOffs(54, 0).addBox(-0.5F, -4.5F, -4.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 16.5F, -4.0F));
        head.addOrReplaceChild("tufts", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-1.5F, -6.5F, -1.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(58, 0).addBox(0.5F, -6.5F, -1.0F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 7.0F)
                        .texOffs(20, 34).addBox(-1.0F, -0.5F, 7.0F, 2.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 17.0F, 4.0F, TAIL_LIFT, 0.0F, 0.0F));
        root.addOrReplaceChild("hen_tail", CubeListBuilder.create()
                        .texOffs(26, 14).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 17.0F, 4.0F, TAIL_LIFT, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 8.0F),
                PartPose.offset(-3.0F, 16.5F, -3.5F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 22).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 4.0F, 8.0F),
                PartPose.offset(3.0F, 16.5F, -3.5F));
        legs(root, 14, 14, 18, 14, 1.5F, 21.0F, 1.0F);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * A partridge: round and dumpy, its head sunk on its shoulders with no neck to speak of, wings folded high so the barred
     * flanks show below them, and a short rufous tail that droops.
     */
    public static LayerDefinition createPartridgeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F)
                        .texOffs(22, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 19.5F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(44, 0).addBox(-0.5F, -2.0F, -3.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 17.5F, -3.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 18.5F, 2.8F, -0.35F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(12, 11).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 3.0F, 5.0F),
                PartPose.offset(-2.5F, 17.3F, -1.5F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(12, 11).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 3.0F, 5.0F),
                PartPose.offset(2.5F, 17.3F, -1.5F));
        legs(root, 26, 11, 26, 15, 1.2F, 22.0F, 0.5F);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void legs(PartDefinition root, int legU, int legV, int footU, int footV, float legX, float legY, float legZ) {
        float height = 24.0F - legY - 1.0F;
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(legU, legV).addBox(-0.5F, 0.0F, -0.5F, 1.0F, height, 1.0F)
                .texOffs(footU, footV).addBox(-1.0F, height, -1.5F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(legU, legV).addBox(-0.5F, 0.0F, -0.5F, 1.0F, height, 1.0F)
                .texOffs(footU, footV).addBox(-1.0F, height, -1.5F, 2.0F, 1.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-legX, legY, legZ));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(legX, legY, legZ));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(T bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /**
     * Poses it standing still, for drawing without a bird (a poult in a Release Pen): {@code cock} shows a pheasant cock's tail
     * and tufts; {@code peck} (0 to 1) dips the head to the ground, and {@code look} turns it, in radians.
     */
    public void poseStill(boolean cock, float peck, float look) {
        root.getAllParts().forEach(ModelPart::resetPose);
        rightLeg.visible = true;
        leftLeg.visible = true;
        if (henTail != null) {
            tail.visible = cock;
            henTail.visible = !cock;
        }
        if (tufts != null) {
            tufts.visible = cock;
        }
        head.yRot = look;
        head.xRot = Mth.lerp(peck, 0.0F, 1.3F);
        head.z -= peck;
        head.y += peck;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean cock = bird.isMale() && !bird.isBaby();
        if (henTail != null) {
            boolean pheasant = bird instanceof PheasantEntity;
            tail.visible = !pheasant || cock;
            henTail.visible = pheasant && !cock;
        }
        if (tufts != null) {
            tufts.visible = cock;
        }
        float air = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        float beat = Mth.sin(Mth.lerp(partialTick, bird.oFlap, bird.flap));

        // A quick, jerky stride, the head pushed forward with each step.
        float step = limbSwing * 1.0F;
        float walking = limbSwingAmount * (1.0F - air);
        rightLeg.xRot = Mth.cos(step) * 1.2F * walking;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * walking;
        head.z += Mth.sin(step) * 0.8F * Math.min(1.0F, walking * 2.0F);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // Flushed: wings spread and whirring, legs trailing, the tail spread out behind.
        float spread = air * (1.3F + 0.8F * beat);
        rightWing.zRot = spread;
        leftWing.zRot = -spread;
        rightWing.yScale = 1.0F + air * 0.6F;
        leftWing.yScale = 1.0F + air * 0.6F;
        rightLeg.xRot += air * 1.4F;
        leftLeg.xRot += air * 1.4F;
        rightLeg.visible = air < 0.6F;
        leftLeg.visible = air < 0.6F;
        tail.xRot += air * 0.15F;
        if (henTail != null) {
            henTail.xRot += air * 0.15F;
        }
        if (bird.isFlushing()) {
            head.xRot -= 0.25F;
        }
    }
}
