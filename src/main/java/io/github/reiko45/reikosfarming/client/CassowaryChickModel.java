package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.CassowaryEntity;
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
 * A cassowary chick, which is nothing like a cassowary: a ball of golden down with dark stripes from its bill to its tail, a ginger head,
 * no helmet and no blue anywhere. Texture 64x64.
 */
public class CassowaryChickModel extends HierarchicalModel<CassowaryEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cassowary_chick"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;

    public CassowaryChickModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightLeg = body.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftLeg = body.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A striped ball of down on two legs.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.4F, -4.9F, 8.0F, 7.0F, 10.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(36, 0).addBox(-3.0F, -4.5F, -3.8F, 6.0F, 9.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(0, 27).addBox(-2.5F, -2.5F, 4.4F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-1.5F, -5.8F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -1.6F, -4.0F, 0.12F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(12, 17).addBox(-2.0F, -3.4F, -2.8F, 4.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(52, 17).addBox(-1.0F, -1.75F, -5.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.25F, -0.2F))
                        .texOffs(24, 27).addBox(-1.0F, -1.75F, -6.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.45F, -0.4F)),
                PartPose.offset(0.0F, -5.6F, -0.6F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 17).addBox(-1.5F, -1.2F, -2.0F, 3.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(2.1F * out, 3.0F, 0.4F, -0.15F, 0.0F, 0.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 17).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 2.2F, 0.0F, 0.15F, 0.0F, 0.0F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 27).addBox(-0.5F, -0.1F, -3.5F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                            .texOffs(32, 27).addBox(left ? 0.55F : -1.55F, -0.105F, -2.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.125F, -0.2F))
                            .texOffs(40, 27).addBox(left ? -1.55F : 0.55F, -0.105F, -2.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.125F, -0.2F)),
                    PartPose.offset(0.0F, 4.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CassowaryEntity chick, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float step = limbSwing * 1.4F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.4F);
        rightLeg.xRot += Mth.cos(step) * 0.8F * amount;
        leftLeg.xRot += Mth.cos(step + Mth.PI) * 0.8F * amount;
        rightShin.xRot += Math.max(0.0F, Mth.sin(step)) * 0.7F * amount;
        leftShin.xRot += Math.max(0.0F, Mth.sin(step + Mth.PI)) * 0.7F * amount;
        body.zRot = Mth.sin(step) * 0.07F * amount;
        neck.xRot += Mth.sin(step * 2.0F) * 0.12F * amount;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.8F;
    }
}
