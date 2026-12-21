package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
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
 * A mole above ground: a plump, velvety cylinder of a body with no neck to speak of, a long pink snout that never stops
 * twitching, great pink spade-like forepaws turned out to the sides, tiny hind feet and a short stubby tail. It swims along
 * the ground, paddling with its forepaws as if the air were soil. Texture 32x32.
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
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.5F, -3.0F, 4.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 22.5F, 0.0F));
        body.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 0.3F, -3.0F));
        body.addOrReplaceChild("right_paw", CubeListBuilder.create().texOffs(0, 9).addBox(-2.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-1.8F, 1.0F, -2.0F, 0.0F, 0.3F, -0.6F));
        body.addOrReplaceChild("left_paw", CubeListBuilder.create().texOffs(0, 9).mirror().addBox(0.0F, -0.5F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(1.8F, 1.0F, -2.0F, 0.0F, -0.3F, 0.6F));
        body.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(8, 9).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(-1.4F, 1.0F, 2.2F));
        body.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(8, 9).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(1.4F, 1.0F, 2.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 9).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, 3.0F, 0.4F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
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
