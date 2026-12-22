package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coralreef.ParrotfishEntity;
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
 * A parrotfish: a big-scaled, bright, solid fish with a beak. It rows itself along with its front fins, rams the coral with its mouth open and
 * wrenches a bit off, and sleeps on the bottom, leaning over. Texture 64x64.
 */
public class ParrotfishModel extends HierarchicalModel<ParrotfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("parrotfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.6F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart bump;
    private final ModelPart tail;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public ParrotfishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.bump = head.getChild("bump");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.5F, -5.6F, 6.0F, 9.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(0, 18).addBox(-3.5F, -2.9F, -5.1F, 7.0F, 6.0F, 8.0F, new CubeDeformation(-0.3F))
                        .texOffs(22, 32).addBox(-2.5F, -3.0F, 2.9F, 5.0F, 6.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(30, 0).addBox(-2.0F, -5.0F, -4.3F, 4.0F, 10.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(30, 18).addBox(-0.5F, -7.1F, -4.2F, 1.0F, 3.0F, 10.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(0, 45).addBox(-0.5F, 3.8F, -0.0F, 1.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-3.0F, -4.1F, -4.1F, 6.0F, 8.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(28, 45).addBox(-2.5F, -2.5F, -6.1F, 5.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F))
                        .texOffs(52, 26).addBox(-1.5F, -0.45F, -7.2F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -5.2F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(44, 45).addBox(-2.0F, -0.4F, -2.7F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.165F, -0.365F, -0.265F))
                        .texOffs(18, 54).addBox(-1.5F, -0.75F, -3.5F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F)),
                PartPose.offset(0.0F, 1.0F, -4.4F));
        // What a bumphead has on its forehead; the others don't.
        head.addOrReplaceChild("bump", CubeListBuilder.create()
                        .texOffs(40, 32).addBox(-2.0F, -2.6F, -2.1F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -3.8F, 0.25F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(14, 45).addBox(-1.5F, -2.5F, -0.9F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 6.2F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-0.5F, -3.5F, -0.2F, 1.0F, 7.0F, 3.0F, new CubeDeformation(-0.05F, -0.3F, -0.2F))
                        .texOffs(52, 10).addBox(-0.5F, -4.7F, 1.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                        .texOffs(0, 54).addBox(-0.5F, 1.7F, 1.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 2.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 18).addBox(-0.5F, -1.4F, -0.2F, 1.0F, 3.0F, 5.0F, new CubeDeformation(-0.15F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(2.7F * out, 0.2F, -3.6F, 0.0F, -0.7F * out, 0.1F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "under_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 54).addBox(-0.5F, -0.2F, -0.9F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(1.2F * out, 3.8F, -2.4F, 0.35F, -0.1F * out, -0.3F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ParrotfishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility alone.
        bump.visible = fish.getKind() == ParrotfishEntity.Kind.BUMPHEAD;
        float age = ageInTicks + fish.getId() * 7.0F;
        ParrotfishEntity.Action action = fish.getAction();
        boolean asleep = action == ParrotfishEntity.Action.SLEEPING;
        float quick = !fish.isInWater() ? 1.7F : asleep ? 0.08F : 0.42F;
        float much = asleep ? 0.25F : 1.0F;
        float wag = Mth.sin(age * quick);
        body.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
        body.yRot = wag * 0.05F * much;
        head.yRot = -wag * 0.05F * much;
        tail.yRot = -Mth.sin(age * quick - 0.7F) * 0.24F * much;
        tailFin.yRot = -Mth.sin(age * quick - 1.4F) * 0.32F * much;
        // Up and down, like wings.
        float row = Mth.sin(age * (asleep ? 0.1F : 0.55F)) * (asleep ? 0.12F : 0.55F);
        rightFin.yRot += 0.2F + row * 0.4F;
        leftFin.yRot -= 0.2F + row * 0.4F;
        rightFin.zRot += row;
        leftFin.zRot -= row;
        jaw.xRot = 0.03F + Math.max(0.0F, Mth.sin(age * 0.13F)) * 0.08F;
        if (action == ParrotfishEntity.Action.BITING) {
            float time = fish.actionTicks(ageInTicks - fish.tickCount) / ParrotfishEntity.BITE_TIME;
            float open = Mth.sin(Mth.clamp(time * 2.0F, 0.0F, 1.0F) * Mth.PI);
            float wrench = Mth.clamp((time - 0.5F) * 2.0F, 0.0F, 1.0F);
            jaw.xRot += open * 0.55F;
            body.z += 2.0F * open - 3.0F * Mth.sin(wrench * Mth.PI);
            body.zRot += Mth.sin(wrench * Mth.PI * 4.0F) * 0.22F * (1.0F - wrench);
            head.yRot += Mth.sin(wrench * Mth.PI * 4.0F) * 0.2F * (1.0F - wrench);
        } else if (asleep) {
            body.zRot += 0.22F + Mth.sin(age * 0.05F) * 0.03F;
        }
    }
}
