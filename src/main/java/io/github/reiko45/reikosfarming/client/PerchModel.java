package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.PerchEntity;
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
 * A yellow perch: small and hunched, as striped as a tiger, with orange fins underneath. The spiny fin on its back lies nearly flat till there's
 * a pike about, or somebody else it doesn't like. Texture 64x64.
 */
public class PerchModel extends HierarchicalModel<PerchEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("yellow_perch"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.3F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart sail;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;

    public PerchModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.sail = body.getChild("sail");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        this.rightUnderFin = body.getChild("right_under_fin");
        this.leftUnderFin = body.getChild("left_under_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -4.7F, -6.6F, 5.0F, 9.0F, 10.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(30, 0).addBox(-3.0F, -3.0F, -5.6F, 6.0F, 6.0F, 8.0F, new CubeDeformation(-0.2F))
                        .texOffs(0, 31).addBox(-2.0F, -6.0F, -5.9F, 4.0F, 2.0F, 8.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(24, 31).addBox(-2.0F, 3.75F, -5.8F, 4.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.05F, -0.2F))
                        .texOffs(0, 19).addBox(-2.0F, -4.0F, 2.7F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(48, 31).addBox(-0.5F, -7.0F, 3.2F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                        .texOffs(24, 49).addBox(-0.5F, 2.9F, 3.3F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 19).addBox(-2.5F, -3.6F, -4.6F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(52, 41).addBox(-2.0F, -2.05F, -6.4F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.15F, 0.0F))
                        .texOffs(0, 49).addBox(-1.5F, -4.7F, -3.3F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                PartPose.offset(0.0F, 0.4F, -6.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-2.0F, -0.25F, -6.0F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.25F, -0.2F)),
                PartPose.offset(0.0F, 1.9F, -0.6F));
        // The spiny fin on its back: down flat, unless it's cross.
        body.addOrReplaceChild("sail", CubeListBuilder.create()
                        .texOffs(16, 19).addBox(-0.5F, -4.4F, 0.0F, 1.0F, 5.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, -5.6F, -4.6F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(52, 19).addBox(-1.5F, -3.0F, -0.7F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.1F))
                        .texOffs(20, 41).addBox(-1.5F, -2.0F, 1.4F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.2F, 6.6F));
        PartDefinition tailFin = tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-0.5F, -2.5F, -0.45F, 1.0F, 5.0F, 2.0F, new CubeDeformation(-0.05F, -0.1F, -0.05F)),
                PartPose.offset(0.0F, 0.0F, 3.6F));
        tailFin.addOrReplaceChild("upper_lobe", CubeListBuilder.create()
                        .texOffs(32, 41).addBox(-0.5F, -1.9F, 0.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.8F, 0.42F, 0.0F, 0.0F));
        tailFin.addOrReplaceChild("lower_lobe", CubeListBuilder.create()
                        .texOffs(42, 41).addBox(-0.5F, -1.1F, -0.1F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.14F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.8F, -0.42F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 49).addBox(-0.5F, -1.0F, -0.2F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(2.5F * out, 1.7F, -4.8F, 0.15F, -0.5F * out, -0.4F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 49).addBox(-0.5F, 0.0F, -1.2F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(1.0F * out, 4.1F, -3.4F, 0.55F, 0.0F, -0.35F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PerchEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 11.0F;
        float going = fish.isInWater() ? Mth.clamp(limbSwingAmount * 4.0F, 0.0F, 1.0F) : 1.0F;
        // It never stops altogether: a flick now and then, and its front fins going, to stay where it is.
        float quick = !fish.isInWater() ? 1.5F : fish.isFry() ? 0.8F : 0.6F;
        float much = 0.3F + 0.7F * going;
        float swing = age * quick;
        body.y += 1.5F;
        body.xRot = headPitch * Mth.DEG_TO_RAD;
        body.yRot = Mth.sin(swing) * 0.07F * much;
        head.yRot = -Mth.sin(swing) * 0.07F * much;
        tail.yRot = -Mth.sin(swing - 0.8F) * 0.32F * much;
        tailFin.yRot = -Mth.sin(swing - 1.6F) * 0.45F * much;
        jaw.xRot = 0.03F + 0.03F * Mth.sin(age * 0.17F) + 0.55F * fish.getGape(ageInTicks - fish.tickCount);
        // resetPose leaves scale alone.
        float up = fish.getSail(ageInTicks - fish.tickCount);
        sail.yScale = 0.3F + 0.7F * up;
        sail.zRot = up * Mth.sin(ageInTicks * 1.3F) * 0.05F;
        rightFin.yRot += Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        leftFin.yRot -= Mth.sin(age * 0.23F) * 0.28F * (1.3F - going);
        rightUnderFin.zRot += Mth.sin(age * 0.11F) * 0.12F;
        leftUnderFin.zRot -= Mth.sin(age * 0.11F) * 0.12F;
    }
}
