package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.StingrayEntity;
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
 * A stingray: flat and round, with its eyes on top, a smile underneath and a whip of a tail with a spine on it. Its wings ripple rather than
 * flap. Lying on the sand it shuffles itself down until there's not much more of it than an outline. Texture 128x64.
 */
public class StingrayModel extends SeaAnimalModel<StingrayEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("stingray"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.55F;

    private final ModelPart rightWing;
    private final ModelPart rightWingTip;
    private final ModelPart leftWing;
    private final ModelPart leftWingTip;
    private final ModelPart tail;
    private final ModelPart tailMid;
    private final ModelPart tailEnd;

    public StingrayModel(ModelPart root) {
        super(root);
        this.rightWing = body.getChild("right_wing");
        this.rightWingTip = rightWing.getChild("right_wing_tip");
        this.leftWing = body.getChild("left_wing");
        this.leftWingTip = leftWing.getChild("left_wing_tip");
        this.tail = body.getChild("tail");
        this.tailMid = tail.getChild("tail_mid");
        this.tailEnd = tailMid.getChild("tail_end");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -1.5F, -9.3F, 12.0F, 3.0F, 19.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(0, 22).addBox(-4.0F, -2.8F, -7.4F, 8.0F, 2.0F, 14.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(20, 38).addBox(-4.5F, -1.5F, -11.0F, 9.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(62, 18).addBox(-2.0F, -0.95F, -12.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.25F, -0.2F))
                        .texOffs(62, 38).addBox(-3.5F, -1.05F, 8.6F, 7.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.05F, -0.4F)),
                PartPose.offset(0.0F, 22.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its wings go right round it, from its nose to its tail.
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 0).addBox(left ? -0.6F : -5.4F, -1.0F, -7.5F, 6.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(74, 18).addBox(left ? -0.8F : -3.2F, -1.0F, -9.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.13F, -0.23F, 0.07F)),
                    PartPose.offset(5.4F * out, 0.2F, -0.5F));
            wing.addOrReplaceChild(side + "wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 22).addBox(left ? -0.2F : -3.8F, -1.0F, -6.2F, 4.0F, 2.0F, 12.0F, new CubeDeformation(0.0F, -0.35F, -0.2F))
                            .texOffs(0, 38).addBox(left ? 3.2F : -6.2F, -0.5F, -3.4F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F)),
                    PartPose.offset(5.2F * out, 0.0F, 0.6F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(98, 22).addBox(-1.5F, -1.0F, -1.0F, 3.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.6F, 0.02F, 0.0F, 0.0F));
        // The spine it stings with.
        tail.addOrReplaceChild("barb", CubeListBuilder.create()
                        .texOffs(106, 11).addBox(-1.0F, -0.6F, -0.3F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, 3.0F, 0.16F, 0.0F, 0.0F));
        PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, -0.35F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 6.8F));
        tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(76, 22).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 10.0F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 8.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its eyes and its breathing holes are on top, so it can lie buried.
            body.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 38).addBox(-1.5F, -1.5F, -1.6F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(2.9F * out, -2.4F, -5.2F, 0.0F, -0.15F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "pelvic", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 38).addBox(left ? -1.1F : -2.9F, -0.5F, -0.3F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(3.0F * out, 0.3F, 8.6F, 0.0F, 0.35F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void swim(StingrayEntity ray, float stroke, float going, float age) {
        float buried = ray.getBuried(partialTick);
        float free = 1.0F - buried;
        boolean digging = ray.getAction() == StingrayEntity.Action.DIGGING;
        float beat = age * (digging ? 0.7F : 0.1F) + stroke * 0.8F;
        // On its way down into the sand it shuffles.
        float shuffle = buried * free * 4.0F;
        float flap = (digging ? 0.2F : 0.08F + 0.3F * going) * free;
        float lift = Mth.sin(beat) * flap + Mth.sin(age * 1.3F) * 0.12F * shuffle - 0.05F * buried;
        float tip = Mth.sin(beat - 0.9F) * flap * 1.4F + Mth.sin(age * 1.3F - 0.8F) * 0.12F * shuffle - 0.06F * buried;
        rightWing.zRot += lift;
        leftWing.zRot -= lift;
        rightWingTip.zRot += tip;
        leftWingTip.zRot -= tip;
        rightWing.xRot += Mth.cos(beat) * flap * 0.35F;
        leftWing.xRot += Mth.cos(beat) * flap * 0.35F;
        body.xRot *= free;
        body.xRot += digging ? 0.1F : 0.0F;
        body.y += 0.9F * buried - 2.2F * free * Math.min(1.0F, going * 3.0F);
        float sway = 0.12F * free;
        tail.yRot += Mth.sin(beat * 0.6F) * sway;
        tailMid.yRot += Mth.sin(beat * 0.6F - 0.7F) * sway * 1.4F;
        tailEnd.yRot += Mth.sin(beat * 0.6F - 1.4F) * sway * 1.8F;
        tail.xRot += 0.04F * buried;
    }
}
