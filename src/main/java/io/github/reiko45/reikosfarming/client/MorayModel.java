package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.MorayEntity;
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
 * A moray eel: a flat-sided ribbon of muscle, eight lengths of it, with one fin all along its back, a hump behind its head and a mouthful of
 * needles that it never quite shuts. It winds along the bottom in big curves; and in its den there's only its head and neck to see, swaying
 * in and out, gaping. Texture 128x64.
 */
public class MorayModel extends SeaAnimalModel<MorayEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("moray"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.6F;
    private static final int COILS = 7;

    /** The rest of its body, each length on from the one before. */
    private final ModelPart[] coils = new ModelPart[COILS];
    /** From here on it's out of sight when it's in its den. */
    private static final int HIDDEN = 3;
    private final ModelPart head;
    private final ModelPart jaw;

    public MorayModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        ModelPart at = body;
        for (int coil = 0; coil < COILS; coil++) {
            at = at.getChild("coil" + (coil + 1));
            coils[coil] = at;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.5F, -0.5F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.3F, -0.1F, -0.1F))
                        .texOffs(22, 13).addBox(-3.5F, -2.5F, -0.4F, 7.0F, 5.0F, 6.0F, new CubeDeformation(-0.35F, -0.2F, -0.4F))
                        .texOffs(0, 53).addBox(-0.5F, -4.9F, 0.6F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 14.0F, -16.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-3.0F, -2.6F, -6.9F, 6.0F, 4.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(102, 45).addBox(-2.5F, -2.35F, -8.8F, 5.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.45F, -0.4F))
                        .texOffs(84, 45).addBox(-2.0F, -4.1F, -3.6F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.035F, -0.165F, -0.165F))
                        .texOffs(122, 0).addBox(-2.2F, 0.6F, -8.25F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(1.2F, 0.6F, -8.25F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(-2.4F, 0.6F, -5.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(1.4F, 0.6F, -5.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(-0.5F, 0.6F, -8.45F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(-0.5F, 0.6F, -5.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F)),
                PartPose.offset(0.0F, -0.6F, -0.2F));
        // Always a little open: it has to pump water over its gills.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(48, 13).addBox(-2.5F, -0.4F, -7.3F, 5.0F, 3.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F))
                        .texOffs(122, 0).addBox(-2.3F, -1.4F, -6.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(1.3F, -1.4F, -6.85F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(-2.3F, -1.4F, -4.65F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(1.3F, -1.4F, -4.65F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(122, 0).addBox(-0.5F, -1.4F, -7.25F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F))
                        .texOffs(20, 36).addBox(-1.5F, 1.4F, -5.3F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -1.4F, 0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its nostrils are two little tubes.
            head.addOrReplaceChild(side + "nostril", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 3).addBox(-0.5F, -1.5F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.15F)),
                    PartPose.offsetAndRotation(1.1F * out, -1.6F, -7.8F, 0.3F, 0.0F, 0.2F * out));
        }
        PartDefinition coil1 = body.addOrReplaceChild("coil1", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-3.0F, -3.5F, -0.5F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.3474F, -0.1497F, -0.1F))
                        .texOffs(74, 13).addBox(-3.5F, -2.5F, -0.4F, 7.0F, 5.0F, 6.0F, new CubeDeformation(-0.3974F, -0.2497F, -0.4F))
                        .texOffs(38, 36).addBox(-0.5F, -4.8503F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.03F, 0.07F, -0.13F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition coil2 = coil1.addOrReplaceChild("coil2", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-3.0F, -3.5F, -0.5F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.4649F, -0.2732F, -0.1F))
                        .texOffs(100, 13).addBox(-3.0F, -2.5F, -0.4F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.0149F, -0.3732F, -0.4F))
                        .texOffs(52, 36).addBox(-0.5F, -4.7268F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition coil3 = coil2.addOrReplaceChild("coil3", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-2.5F, -3.5F, -0.5F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.1422F, -0.4593F, -0.1F))
                        .texOffs(40, 25).addBox(-3.0F, -2.0F, -0.4F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.1922F, -0.0593F, -0.4F))
                        .texOffs(66, 36).addBox(-0.5F, -4.5407F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, 0.035F, -0.165F))
                        .texOffs(80, 36).addBox(-0.5F, 2.3407F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition coil4 = coil3.addOrReplaceChild("coil4", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-2.5F, -3.0F, -0.5F, 5.0F, 6.0F, 6.0F, new CubeDeformation(-0.3743F, -0.2031F, -0.1F))
                        .texOffs(64, 25).addBox(-3.0F, -2.0F, -0.4F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.4243F, -0.3031F, -0.4F))
                        .texOffs(94, 36).addBox(-0.5F, -4.2969F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(108, 36).addBox(-0.5F, 2.0969F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, -0.165F, -0.165F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition coil5 = coil4.addOrReplaceChild("coil5", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-2.0F, -2.5F, -0.5F, 4.0F, 5.0F, 6.0F, new CubeDeformation(-0.1583F, -0.0012F, -0.1F))
                        .texOffs(106, 25).addBox(-2.5F, -1.5F, -0.4F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.2083F, -0.1012F, -0.4F))
                        .texOffs(0, 45).addBox(-0.5F, -3.9988F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, 0.035F, -0.165F))
                        .texOffs(14, 45).addBox(-0.5F, 1.7988F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        PartDefinition coil6 = coil5.addOrReplaceChild("coil6", CubeListBuilder.create()
                        .texOffs(20, 25).addBox(-2.0F, -2.5F, -0.5F, 4.0F, 5.0F, 6.0F, new CubeDeformation(-0.4916F, -0.3512F, -0.1F))
                        .texOffs(0, 36).addBox(-2.0F, -1.5F, -0.4F, 4.0F, 3.0F, 6.0F, new CubeDeformation(-0.0416F, -0.4512F, -0.4F))
                        .texOffs(28, 45).addBox(-0.5F, -3.6488F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(42, 45).addBox(-0.5F, 1.4488F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, -0.165F, -0.165F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        coil6.addOrReplaceChild("coil7", CubeListBuilder.create()
                        .texOffs(88, 25).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 6.0F, new CubeDeformation(-0.3727F, -0.2513F, -0.1F))
                        .texOffs(56, 45).addBox(-0.5F, -3.2487F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.065F, 0.035F, -0.165F))
                        .texOffs(70, 45).addBox(-0.5F, 1.0487F, -0.2F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(118, 45).addBox(-0.5F, -2.0F, 4.6F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.03F, -0.13F, -0.33F)),
                PartPose.offset(0.0F, 0.0F, 5.2F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void swim(MorayEntity moray, float stroke, float going, float age) {
        MorayEntity.Action action = moray.getAction();
        boolean denned = moray.isDenned();
        // What's in the rock behind it isn't there to be seen. resetPose leaves that alone.
        coils[HIDDEN].visible = !denned;
        float gape = 0.5F + 0.5F * Mth.sin(age * 0.11F);
        jaw.xRot += gape * 0.2F - 0.16F;
        head.xRot -= gape * 0.05F;
        body.y += 2.0F;
        if (denned) {
            body.xRot = 0.0F;
            body.yRot = 0.0F;
            float sway = Mth.sin(age * 0.045F);
            body.z += 1.5F + Mth.sin(age * 0.028F) * 1.5F;
            head.yRot += sway * 0.3F + Mth.sin(age * 0.017F) * 0.2F;
            head.xRot += Mth.sin(age * 0.033F) * 0.12F;
            // Its neck gives with its head, but stays in the door.
            body.yRot = sway * 0.1F;
            coils[0].yRot = -sway * 0.1F;
        } else {
            float swing = 0.13F + 0.17F * going;
            float beat = age * (0.08F + 0.14F * going) + stroke * 0.3F;
            body.yRot += Mth.sin(beat) * swing * 0.6F;
            head.yRot -= Mth.sin(beat) * swing * 0.7F;
            for (int coil = 0; coil < COILS; coil++) {
                coils[coil].yRot += Mth.sin(beat - (coil + 1) * 0.85F) * swing * (0.8F + coil * 0.12F);
            }
        }
        if (action == MorayEntity.Action.BITING || action == MorayEntity.Action.BITING_FROM_DEN) {
            float time = Mth.clamp(moray.actionTicks(partialTick) / MorayEntity.BITE_TIME, 0.0F, 1.0F);
            float lunge = Mth.sin(time * Mth.PI);
            body.z -= 5.0F * lunge;
            jaw.xRot += Mth.sin(Mth.clamp(time * 1.8F, 0.0F, 1.0F) * Mth.PI) * 0.7F;
            head.xRot -= 0.3F * lunge;
        }
    }
}
