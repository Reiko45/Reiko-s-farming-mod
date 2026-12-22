package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.ClownfishEntity;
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
 * A clownfish: short, round and stripy. It waggles all over as it swims, wobbles from side to side with its front fins going, and wriggles down
 * among the tentacles to sleep. Texture 64x64.
 */
public class ClownfishModel extends HierarchicalModel<ClownfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("clownfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.34F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart rightUnderFin;
    private final ModelPart leftUnderFin;

    public ClownfishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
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
                        .texOffs(0, 0).addBox(-2.5F, -3.5F, -4.8F, 5.0F, 7.0F, 8.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(26, 0).addBox(-2.0F, -4.0F, -3.7F, 4.0F, 8.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(46, 0).addBox(-2.0F, -3.0F, 2.3F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F))
                        .texOffs(28, 15).addBox(-0.5F, -6.0F, -3.4F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(0, 26).addBox(-0.5F, -5.9F, 1.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.1F, -0.4F))
                        .texOffs(22, 26).addBox(-0.5F, 2.8F, 1.6F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 15.5F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-2.5F, -3.0F, -4.0F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F))
                        .texOffs(10, 26).addBox(-2.0F, -1.9F, -5.1F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                        .texOffs(46, 10).addBox(-1.5F, -0.3F, -5.6F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -4.2F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(50, 15).addBox(-1.5F, -2.0F, -0.8F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 5.4F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(20, 15).addBox(-0.5F, -3.0F, -0.2F, 1.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(38, 26).addBox(-0.5F, -2.0F, 2.4F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 1.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 15).addBox(-0.5F, -1.9F, -0.4F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                    PartPose.offsetAndRotation(2.4F * out, 0.6F, -1.8F, 0.0F, -0.65F * out, -0.1F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 26).addBox(-0.5F, -0.3F, -1.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(1.0F * out, 3.0F, -1.6F, 0.35F, -0.1F * out, -0.25F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ClownfishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + fish.getId() * 11.0F;
        boolean asleep = fish.isNestled();
        float quick = !fish.isInWater() ? 1.8F : asleep ? 0.22F : 0.75F;
        float wag = Mth.sin(age * quick);
        float much = asleep ? 0.5F : 1.0F;
        body.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
        body.yRot = wag * 0.14F * much;
        body.zRot = Mth.sin(age * 0.19F) * (asleep ? 0.22F : 0.1F);
        head.yRot = -wag * 0.12F * much;
        tail.yRot = -Mth.sin(age * quick - 0.7F) * 0.35F * much;
        tailFin.yRot = -Mth.sin(age * quick - 1.4F) * 0.45F * much;
        // It rows with these, first one and then the other.
        rightFin.yRot += Mth.sin(age * 0.8F) * 0.45F * much;
        leftFin.yRot += Mth.sin(age * 0.8F) * 0.45F * much;
        rightUnderFin.zRot += Mth.sin(age * 0.3F) * 0.15F;
        leftUnderFin.zRot -= Mth.sin(age * 0.3F) * 0.15F;
    }
}
