package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.koala.KoalaEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A koala: a round, grey, tailless ball of fur with great fluffy white-fringed ears, a flat black spoon of a nose and hooked claws.
 * On the ground it plods along on all fours; up a tree it hugs the trunk, arms and legs round it, and dozes there with its head
 * nodding. A joey rides on its mother's back. Texture 128x128.
 */
public class KoalaModel extends HierarchicalModel<KoalaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("koala"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;
    /** A sheet of fur is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart joey;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;

    public KoalaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.joey = body.getChild("joey");
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.rightForearm = rightArm.getChild("right_forearm");
        this.leftArm = root.getChild("left_arm");
        this.leftForearm = leftArm.getChild("left_forearm");
        this.rightLeg = root.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftLeg = root.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A round body, pale in front, and the joey that rides on its back.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -7.0F, -5.0F, 13.0F, 12.0F, 13.0F)
                        .texOffs(92, 25).addBox(-5.5F, -6.0F, 7.75F, 11.0F, 10.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.25F))
                        .texOffs(62, 25).addBox(-5.5F, -6.0F, -8.25F, 11.0F, 10.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, 12.0F, 1.0F, 0.06F, 0.0F, 0.0F));
        body.addOrReplaceChild("joey", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0F, -3.5F, -2.0F, 6.0F, 5.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(42, 40).addBox(-3.0F, -7.0F, -5.5F, 6.0F, 5.0F, 5.0F)
                        .texOffs(84, 20).addBox(-1.0F, -5.7F, -6.2F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(94, 15).addBox(-5.5F, -8.3F, -3.6F, 3.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(102, 15).addBox(2.5F, -8.3F, -3.6F, 3.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(120, 8).addBox(-4.25F, -1.0F, -2.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F, 0.0F, 0.0F))
                        .texOffs(120, 25).addBox(2.25F, -1.0F, -2.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F, 0.0F, 0.0F))
                        .texOffs(116, 40).addBox(-4.45F, -0.75F, 2.35F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F))
                        .texOffs(96, 52).addBox(2.45F, -0.75F, 2.35F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.25F)),
                PartPose.offsetAndRotation(0.0F, -7.4F, 3.0F, -0.12F, 0.0F, 0.0F));
        // A big round head with a big flat nose.
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-6.0F, -6.0F, -8.0F, 12.0F, 11.0F, 9.0F)
                        .texOffs(0, 52).addBox(-5.0F, -7.0F, -6.5F, 10.0F, 1.0F, 7.0F)
                        .texOffs(22, 25).addBox(-7.0F, -4.0F, -6.0F, 14.0F, 8.0F, 6.0F)
                        .texOffs(78, 52).addBox(-3.5F, 0.0F, -10.0F, 7.0F, 5.0F, 2.0F)
                        .texOffs(102, 40).addBox(-2.0F, -3.0F, -11.1F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 6.5F, -8.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Round ears, fringed with long white fur.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(84, 40).addBox(left ? -1.0F : -6.0F, -4.5F, -1.0F, 7.0F, 8.0F, 2.0F)
                            .texOffs(90, 20).addBox(left ? 0.0F : -5.0F, -5.3F, -1.0F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                            .texOffs(120, 0).addBox(left ? 5.0F : -8.0F, -4.0F, -0.6F, 3.0F, 8.0F, 0.0F, ONE_FACE)
                            .texOffs(104, 20).addBox(left ? -1.0F : -6.0F, 3.0F, -0.5F, 7.0F, 3.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(6.0F * out, -4.5F, -3.0F, 0.0F, -0.32F * out, 0.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long arms and big hands, with claws like hooks.
            PartDefinition arm = parts.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 25).addBox(-2.5F, -2.0F, -3.0F, 5.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                    PartPose.offset(5.0F * out, 10.0F, -5.0F));
            arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 40).addBox(-2.0F, -0.3F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(34, 52).addBox(-2.5F, 5.8F, -3.8F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                            .texOffs(110, 15).addBox(left ? 0.95F : -1.95F, 6.05F, -5.7F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.3F))
                            .texOffs(118, 15).addBox(-0.5F, 6.05F, -6.1F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.3F))
                            .texOffs(52, 20).addBox(left ? -1.95F : 0.95F, 6.05F, -5.7F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 6.2F, 0.2F, -0.1F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 0).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 8.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F)),
                    PartPose.offset(4.6F * out, 13.5F, 6.5F));
            leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 40).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                            .texOffs(56, 52).addBox(-2.5F, 4.5F, -4.0F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                            .texOffs(60, 20).addBox(left ? 0.95F : -1.95F, 4.65F, -6.2F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.4F))
                            .texOffs(68, 20).addBox(-0.5F, 4.65F, -6.6F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.4F))
                            .texOffs(76, 20).addBox(left ? -1.95F : 0.95F, 4.65F, -6.2F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.35F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.6F, 0.05F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(KoalaEntity koala, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        joey.visible = koala.isCarrying() && !young;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.8F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.6F);
        float stride = limbSwing * 1.1F;
        rightLeg.xRot = Mth.cos(stride) * 0.7F * amount;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 0.7F * amount;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * 0.7F * amount;
        leftArm.xRot = Mth.cos(stride) * 0.7F * amount;
        body.zRot = Mth.sin(stride) * 0.05F * amount;

        float cling = koala.getCling(ageInTicks - koala.tickCount);
        if (cling > 0.0F) {
            cling(koala, cling, ageInTicks, netHeadYaw);
        }
        if (koala.getAction() == KoalaEntity.Action.EATING) {
            // Munching: its whole head goes round and round.
            head.xRot += Mth.sin(ageInTicks * 0.9F) * 0.06F;
            head.zRot += Mth.cos(ageInTicks * 0.9F) * 0.05F;
            leftForearm.xRot -= 0.5F + Mth.sin(ageInTicks * 0.3F) * 0.15F;
        }
    }

    /** Upright against the trunk in front of it, arms and legs round it. Climbing, it goes up hand over hand. */
    private void cling(KoalaEntity koala, float cling, float ageInTicks, float netHeadYaw) {
        body.xRot = Mth.lerp(cling, body.xRot, -1.35F);
        body.y += 2.5F * cling;
        body.zRot *= 1.0F - cling;
        head.y -= 5.0F * cling;
        head.z += 8.2F * cling;
        // Holding on, it looks right round over its shoulder at whoever is watching it.
        head.yRot = Mth.lerp(cling, head.yRot, Mth.clamp(netHeadYaw * 1.6F, -120.0F, 120.0F) * Mth.DEG_TO_RAD);
        head.xRot += 0.05F * cling;
        float climb = Mth.sin(ageInTicks * 0.45F) * koala.getClimb(ageInTicks - koala.tickCount);
        hold(rightArm, -1.75F - climb * 0.35F, -0.25F, cling);
        hold(leftArm, -1.75F + climb * 0.35F, 0.25F, cling);
        hold(rightLeg, -1.55F + climb * 0.25F, 0.3F, cling);
        hold(leftLeg, -1.55F - climb * 0.25F, -0.3F, cling);
        for (ModelPart arm : new ModelPart[] {rightArm, leftArm}) {
            arm.y -= 0.5F * cling;
            arm.z += 0.5F * cling;
        }
        rightLeg.x -= 1.5F * cling;
        leftLeg.x += 1.5F * cling;
        for (ModelPart leg : new ModelPart[] {rightLeg, leftLeg}) {
            leg.y += 4.5F * cling;
            leg.z -= 4.5F * cling;
        }
        rightForearm.xRot *= 1.0F - cling;
        leftForearm.xRot *= 1.0F - cling;
        rightShin.xRot = Mth.lerp(cling, rightShin.xRot, -0.1F);
        leftShin.xRot = Mth.lerp(cling, leftShin.xRot, -0.1F);
        if (koala.isAsleep()) {
            // Head down on one arm, nodding as it breathes: some sleep on the left one, some on the right.
            float side = (koala.getId() & 1) == 0 ? 1.0F : -1.0F;
            head.yRot = side;
            head.xRot = 0.3F + Mth.sin(ageInTicks * 0.05F) * 0.05F;
            head.zRot = 0.25F * side;
            head.y += 0.6F;
            head.z += 1.2F;
        }
    }

    private static void hold(ModelPart limb, float xRot, float yRot, float cling) {
        limb.xRot = Mth.lerp(cling, limb.xRot, xRot);
        limb.yRot = Mth.lerp(cling, limb.yRot, yRot);
    }
}
