package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.SeahorseEntity;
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
 * A seahorse: upright, long-snouted, its tail curled up in four joints. The fin on its back and the two by its ears whirr, and that's all
 * that moves it. A male has a pouch on his belly, round when he's carrying his young. Texture 64x64.
 */
public class SeahorseModel extends SeaAnimalModel<SeahorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("seahorse"), "main");

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEarFin;
    private final ModelPart leftEarFin;
    private final ModelPart backFin;
    private final ModelPart pouch;
    private final ModelPart[] tail = new ModelPart[4];

    public SeahorseModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEarFin = head.getChild("right_ear_fin");
        this.leftEarFin = head.getChild("left_ear_fin");
        this.backFin = body.getChild("back_fin");
        this.pouch = body.getChild("pouch");
        ModelPart part = body;
        for (int i = 0; i < tail.length; i++) {
            part = part.getChild("tail_" + (i + 1));
            tail[i] = part;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -0.5F, -2.5F, 4.0F, 8.0F, 5.0F)
                        .texOffs(18, 0).addBox(-2.5F, 1.0F, -3.5F, 5.0F, 5.0F, 5.0F)
                        .texOffs(28, 21).addBox(-0.5F, 0.0F, 2.0F, 1.0F, 1.0F, 2.0F)
                        .texOffs(34, 21).addBox(-0.5F, 5.5F, 2.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(14, 13).addBox(-1.5F, -4.5F, -1.5F, 3.0F, 5.0F, 3.0F)
                        .texOffs(40, 21).addBox(-0.5F, -3.0F, 1.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.5F, -0.12F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 4.0F, 5.0F)
                        .texOffs(38, 13).addBox(-1.0F, -2.0F, -7.0F, 2.0F, 2.0F, 4.0F)
                        .texOffs(0, 21).addBox(-1.5F, -2.5F, -8.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(10, 21).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 2.0F, 3.0F)
                        .texOffs(0, 26).addBox(-0.5F, -7.5F, 0.0F, 1.0F, 2.0F, 1.0F)
                        .texOffs(46, 21).addBox(-0.5F, -3.5F, 2.0F, 1.0F, 1.0F, 2.0F)
                        .texOffs(4, 26).addBox(-2.6F, -4.4F, -2.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(8, 26).addBox(1.6F, -4.4F, -2.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.4F, -0.4F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear_fin", CubeListBuilder.create()
                        .texOffs(52, 21).addBox(-3.0F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F),
                PartPose.offsetAndRotation(-1.8F, -1.0F, 1.0F, 0.0F, 0.6F, 0.0F));
        head.addOrReplaceChild("left_ear_fin", CubeListBuilder.create().mirror()
                        .texOffs(52, 21).addBox(0.0F, -1.5F, 0.0F, 3.0F, 3.0F, 0.0F),
                PartPose.offsetAndRotation(1.8F, -1.0F, 1.0F, 0.0F, -0.6F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail_1", CubeListBuilder.create()
                        .texOffs(26, 13).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.5F, 0.35F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                        .texOffs(50, 13).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                        .texOffs(20, 21).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.95F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
                        .texOffs(58, 13).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                        .texOffs(58, 21).addBox(-0.5F, 2.0F, -2.5F, 1.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, -1.15F, 0.0F, 0.0F));
        body.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(0.0F, 0.0F, 0.0F, 0.0F, 5.0F, 4.0F),
                PartPose.offset(0.0F, 1.5F, 2.4F));
        body.addOrReplaceChild("pouch", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, -2.6F, 0.15F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void swim(SeahorseEntity seahorse, float stroke, float going, float age) {
        // It goes along upright, only leaning a little: its body never points where it's going.
        body.xRot = 0.35F * going + Mth.sin(age * 0.05F) * 0.04F;
        body.zRot = Mth.sin(age * 0.037F) * 0.05F;
        body.y += Mth.sin(age * 0.08F) * 0.8F;
        backFin.yRot = Mth.sin(age * 1.9F) * 0.55F;
        rightEarFin.yRot += Mth.sin(age * 2.1F) * 0.35F;
        leftEarFin.yRot -= Mth.sin(age * 2.1F) * 0.35F;
        head.xRot += Mth.sin(age * 0.06F) * 0.06F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].xRot += Mth.sin(age * 0.05F - i * 0.7F) * 0.07F;
        }
        pouch.visible = seahorse.isMale() && !seahorse.isBaby();
        if (seahorse.isBrooding()) {
            pouch.xScale = 1.3F;
            pouch.yScale = 1.15F;
            pouch.zScale = 1.8F + Mth.sin(age * 0.09F) * 0.1F;
        }
        switch (seahorse.getAction()) {
            case HOLDING -> {
                // Tail wound tight round the stem, swaying with it.
                float grip = into(seahorse, 12.0F);
                body.zRot = Mth.sin(age * 0.045F) * 0.16F;
                tail[1].xRot -= 0.25F * grip;
                tail[2].xRot -= 0.35F * grip;
                tail[3].xRot -= 0.35F * grip;
            }
            case DANCING -> {
                // Bowing to its partner, tail held out to be taken.
                neck.xRot += Mth.sin(age * 0.12F) * 0.18F;
                tail[0].xRot -= 0.35F;
                tail[1].xRot -= 0.2F;
            }
            default -> {
            }
        }
    }
}
