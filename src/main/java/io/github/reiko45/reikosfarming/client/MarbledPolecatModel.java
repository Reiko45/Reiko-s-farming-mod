package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.steppe.MarbledPolecatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A marbled polecat: long and low, black underneath and splashed with yellow and rust all over its back, with a white band across its face, big
 * white-edged ears and a bushy tail. It lopes along with its back humping up at every bound; bristles, arches itself and throws its tail
 * right over its back when it's cornered; and sleeps curled up. Texture 128x64.
 */
public class MarbledPolecatModel extends HierarchicalModel<MarbledPolecatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("marbled_polecat"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rump;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;

    public MarbledPolecatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightFrontLeg = chest.getChild("right_front_leg");
        this.leftFrontLeg = chest.getChild("left_front_leg");
        this.rump = body.getChild("rump");
        this.rightHindLeg = rump.getChild("right_hind_leg");
        this.leftHindLeg = rump.getChild("left_hind_leg");
        this.tail = rump.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 17.8F, 0.0F));
        // Its front half and its hind half bend where they meet.
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-3.5F, -3.6F, -7.8F, 7.0F, 7.0F, 9.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(38, 16).addBox(-3.0F, -4.2F, -6.9F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-3.0F, -2.9F, -4.8F, 6.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -7.0F, -0.1F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-3.5F, -3.2F, -4.7F, 7.0F, 6.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(20, 27).addBox(-3.0F, -3.9F, -3.6F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(42, 27).addBox(-2.0F, -0.85F, -7.4F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -5.6F, 0.05F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Great ears for so small a head, edged with white.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 0).addBox(left ? -2.1F : -1.9F, -4.0F, -0.5F, 4.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(2.6F * out, -2.2F, 0.4F, 0.0F, -0.35F * out, 0.38F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(58, 27).addBox(-1.5F, -0.65F, -3.2F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.2F, -0.45F, 0.0F)),
                PartPose.offset(0.0F, 1.8F, -3.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            chest.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 16).addBox(left ? -1.4F : -1.6F, -1.5F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.33F, -0.23F, -0.03F))
                            .texOffs(72, 27).addBox(left ? -1.4F : -1.6F, 2.5F, -2.5F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F)),
                    PartPose.offset(2.2F * out, 2.0F, -5.4F));
        }
        PartDefinition rump = body.addOrReplaceChild("rump", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.7F, -0.6F, 8.0F, 7.0F, 9.0F, new CubeDeformation(-0.365F, -0.265F, 0.035F))
                        .texOffs(66, 16).addBox(-3.0F, -4.4F, -0.1F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            rump.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 16).addBox(left ? -1.35F : -1.65F, -2.4F, -2.6F, 3.0F, 6.0F, 5.0F, new CubeDeformation(-0.15F, -0.4F, -0.4F))
                            .texOffs(86, 27).addBox(left ? -1.4F : -1.6F, 2.9F, -1.8F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offset(2.4F * out, 1.6F, 6.0F));
        }
        PartDefinition tail = rump.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(94, 16).addBox(-2.0F, -2.0F, -0.8F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 7.8F, 0.35F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-2.5F, -2.5F, -0.6F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.8F, -0.1F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-2.0F, -2.0F, -0.9F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(118, 6).addBox(-1.5F, -1.5F, 4.3F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.2F, -0.1F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MarbledPolecatEntity polecat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float bristle = polecat.getBristle(ageInTicks - polecat.tickCount);
        float fluff = 1.0F + 0.28F * bristle;
        tailMiddle.xScale = fluff;
        tailMiddle.yScale = fluff;
        for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
            leg.visible = !polecat.isAsleep();
        }
        float age = ageInTicks + polecat.getId() * 11.0F;
        if (polecat.isAsleep()) {
            sleep(age);
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        // It lopes: its hind feet come up to its fore feet, and its back humps up in between.
        float moving = Math.min(1.0F, limbSwingAmount * 1.3F);
        float stride = limbSwing * 1.15F;
        float hump = Mth.sin(stride) * moving;
        chest.xRot = 0.24F * hump;
        rump.xRot = -0.3F * hump;
        body.y -= Math.max(0.0F, hump) * 1.6F;
        rightFrontLeg.xRot = Mth.cos(stride) * 1.0F * moving;
        leftFrontLeg.xRot = Mth.cos(stride + 0.5F) * 1.0F * moving;
        rightHindLeg.xRot = -Mth.cos(stride + 0.2F) * 1.0F * moving;
        leftHindLeg.xRot = -Mth.cos(stride - 0.3F) * 1.0F * moving;
        tail.xRot -= 0.2F * moving;
        tail.yRot = Mth.sin(age * 0.06F) * 0.12F;
        tailMiddle.yRot = tail.yRot;
        if (bristle > 0.0F) {
            // Hunched up on stiff legs, spitting, with its tail over its back for all to see.
            float quiver = Mth.sin(ageInTicks * 1.7F) * 0.03F * bristle;
            chest.xRot += 0.1F * bristle;
            rump.xRot += 0.3F * bristle;
            rump.y -= 1.5F * bristle;
            rightHindLeg.xRot -= 0.35F * bristle;
            leftHindLeg.xRot -= 0.35F * bristle;
            tail.xRot = Mth.lerp(bristle, tail.xRot, 1.7F) + quiver;
            tailMiddle.xRot = Mth.lerp(bristle, tailMiddle.xRot, 0.65F) + quiver;
            tailTip.xRot = Mth.lerp(bristle, tailTip.xRot, 0.65F) + quiver;
            jaw.xRot = (0.45F + Mth.sin(ageInTicks * 0.8F) * 0.12F) * bristle;
            head.xRot -= 0.25F * bristle;
        }
    }

    /** Curled round, nose to tail. */
    private void sleep(float age) {
        float breath = Mth.sin(age * 0.07F) * 0.02F;
        body.y += 2.6F;
        chest.yRot = 0.75F;
        rump.yRot = -0.75F;
        chest.yScale = 1.0F + breath;
        rump.yScale = 1.0F + breath;
        neck.yRot = 0.7F;
        neck.xRot = 0.1F;
        head.yRot = 0.5F;
        tail.xRot = 0.0F;
        tail.yRot = -0.8F;
        tailMiddle.yRot = -0.8F;
        tailTip.yRot = -0.6F;
    }
}
