package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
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
 * A mole above ground: a plump, velvety cylinder of a body with no neck to speak of, a long pink snout that never stops
 * twitching, great pink spade-like forepaws turned out to the sides, tiny hind feet and a short stubby tail. It swims along
 * the ground, paddling with its forepaws as if the air were soil. Texture 96x72, drawn three times as fine as usual.
 */
public class MoleModel extends HierarchicalModel<MoleEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mole"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart snout;
    private final ModelPart rightPaw;
    private final ModelPart leftPaw;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;
    private final ModelPart tail;

    public MoleModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.snout = body.getChild("snout");
        this.rightPaw = body.getChild("right_paw");
        this.leftPaw = body.getChild("left_paw");
        this.rightFoot = body.getChild("right_foot");
        this.leftFoot = body.getChild("left_foot");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.5F, -2.2333F, 4.0F, 3.0F, 4.6667F, new CubeDeformation(-0.1F, 0.0F, -0.0333F))
                        .texOffs(16, 8).addBox(-1.5F, -1.2833F, -3.1667F, 3.0F, 2.6667F, 1.3333F, new CubeDeformation(0.0F, -0.0833F, -0.0667F))
                        .texOffs(0, 14).addBox(-1.5F, -1.1833F, 2.15F, 3.0F, 2.6667F, 1.0F, new CubeDeformation(0.0F, -0.0833F, -0.05F))
                        .texOffs(18, 0).addBox(-1.5F, -1.9333F, -1.6333F, 3.0F, 0.6667F, 3.6667F, new CubeDeformation(-0.1F, -0.0833F, -0.0333F))
                        .texOffs(0, 8).addBox(-2.1667F, -0.75F, -1.4667F, 4.3333F, 2.0F, 3.3333F, new CubeDeformation(-0.0167F, -0.05F, -0.0667F)),
                PartPose.offset(0.0F, 22.5F, 0.0F));
        body.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(8, 14).addBox(-1.0F, -0.8333F, -0.8333F, 2.0F, 1.6667F, 1.6667F, new CubeDeformation(-0.05F, -0.0333F, -0.1333F))
                        .texOffs(26, 5).addBox(-0.6667F, -0.6167F, -1.3F, 1.3333F, 1.3333F, 1.0F, new CubeDeformation(-0.0667F, -0.1167F, 0.0F))
                        .texOffs(16, 12).addBox(-0.5F, -0.475F, -2.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.125F, 0.0F))
                        .texOffs(21, 14).addBox(-0.5F, -0.55F, -2.3333F, 1.0F, 1.0F, 0.6667F, new CubeDeformation(0.0F, -0.1F, -0.1333F))
                        .texOffs(30, 8).addBox(-1.35F, -0.5F, -1.6F, 1.0F, 1.0F, 0.0F, ONE_FACE)
                        .texOffs(30, 9).addBox(0.35F, -0.5F, -1.6F, 1.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, 0.3F, -3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "paw", CubeListBuilder.create().mirror(left)
                            .texOffs(25, 8).addBox(left ? -0.4F : -0.6F, -0.55F, -0.6667F, 1.0F, 1.0F, 1.3333F, new CubeDeformation(0.0F, 0.0F, -0.0667F))
                            .texOffs(18, 5).addBox(left ? 0.1167F : -1.7833F, -0.3333F, -1.0F, 1.6667F, 0.6667F, 2.0F,
                                    new CubeDeformation(-0.0833F, -0.0333F, -0.05F))
                            .texOffs(30, 10).addBox(left ? 1.5917F : -2.2583F, -0.3583F, -0.9567F, 0.6667F, 0.6667F, 0.3333F,
                                    new CubeDeformation(-0.0083F, -0.1583F, -0.0067F))
                            .texOffs(25, 11).addBox(left ? 1.525F : -2.525F, -0.3583F, -0.5567F, 1.0F, 0.6667F, 0.3333F,
                                    new CubeDeformation(-0.075F, -0.1583F, -0.0067F))
                            .texOffs(28, 11).addBox(left ? 1.575F : -2.575F, -0.3583F, -0.1567F, 1.0F, 0.6667F, 0.3333F,
                                    new CubeDeformation(-0.025F, -0.1583F, -0.0067F))
                            .texOffs(21, 16).addBox(left ? 1.525F : -2.525F, -0.3583F, 0.2433F, 1.0F, 0.6667F, 0.3333F,
                                    new CubeDeformation(-0.075F, -0.1583F, -0.0067F))
                            .texOffs(30, 14).addBox(left ? 1.5667F : -2.2333F, -0.3583F, 0.6433F, 0.6667F, 0.6667F, 0.3333F,
                                    new CubeDeformation(-0.0333F, -0.1583F, -0.0067F)),
                    PartPose.offsetAndRotation(1.8F * out, 1.0F, -2.0F, 0.0F, -0.3F * out, 0.6F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 12).addBox(left ? -0.45F : -0.55F, -0.4F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, 0.1F))
                            .texOffs(24, 12).addBox(left ? -0.475F : -0.525F, 0.1833F, -0.9167F, 1.0F, 0.3333F, 1.3333F,
                                    new CubeDeformation(0.075F, 0.1333F, 0.1333F))
                            .texOffs(30, 15).addBox(left ? 0.1733F : -0.5067F, 0.1933F, -1.3083F, 0.3333F, 0.3333F, 0.6667F,
                                    new CubeDeformation(-0.0567F, -0.0567F, -0.1583F))
                            .texOffs(24, 16).addBox(left ? -0.1267F : -0.2067F, 0.1933F, -1.3083F, 0.3333F, 0.3333F, 0.6667F,
                                    new CubeDeformation(-0.0567F, -0.0567F, -0.1583F))
                            .texOffs(26, 16).addBox(left ? -0.4267F : 0.0933F, 0.1933F, -1.3083F, 0.3333F, 0.3333F, 0.6667F,
                                    new CubeDeformation(-0.0567F, -0.0567F, -0.1583F)),
                    PartPose.offset(1.4F * out, 1.0F, 2.2F));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 14).addBox(-0.5F, -0.5F, -0.3167F, 1.0F, 1.0F, 1.3333F, new CubeDeformation(-0.15F, -0.15F, -0.1167F))
                        .texOffs(25, 14).addBox(-0.5F, 0.0F, 0.4F, 1.0F, 0.0F, 1.3F, FLAT_FACE)
                        .texOffs(29, 12).addBox(-0.3333F, -0.3333F, 0.7167F, 0.6667F, 0.6667F, 0.6667F, new CubeDeformation(-0.1533F, -0.1533F, -0.0833F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, 3.0F, 0.4F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 24);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MoleEntity mole, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // The snout feels about all the time, up and down and side to side: it can hardly see.
        snout.xRot = Mth.sin(ageInTicks * 0.9F) * 0.15F + headPitch * Mth.DEG_TO_RAD * 0.3F;
        snout.yRot = Mth.sin(ageInTicks * 0.6F) * 0.2F + netHeadYaw * Mth.DEG_TO_RAD * 0.3F;

        // Swimming along the ground: the great forepaws sweep back in turn, the body wriggling after them.
        float stride = limbSwing * 2.2F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.5F);
        rightPaw.yRot += Mth.cos(stride) * 0.7F * amount;
        leftPaw.yRot -= Mth.cos(stride + Mth.PI) * 0.7F * amount;
        rightFoot.xRot = Mth.cos(stride + Mth.PI) * 0.8F * amount;
        leftFoot.xRot = Mth.cos(stride) * 0.8F * amount;
        body.yRot = Mth.sin(stride) * 0.08F * amount;
        tail.yRot = Mth.sin(stride) * 0.3F * amount;
        // Breathing, a little, when it stops.
        float breath = 1.0F + Mth.sin(ageInTicks * 0.2F) * 0.025F * (1.0F - amount);
        body.xScale = breath;
        body.yScale = breath;
    }
}
