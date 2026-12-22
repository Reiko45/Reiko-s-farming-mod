package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.LeafcutterAntEntity;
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
 * A leafcutter ant: spines along its back, a heart-shaped head with saws for jaws, elbowed feelers, and legs like stilts. A soldier's head is
 * half as big again. Texture 64x64.
 */
public class LeafcutterAntModel extends HierarchicalModel<LeafcutterAntEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("leafcutter_ant"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.3F;

    /** Its legs from the front to the back, first the right ones and then the left: hip, thigh, shin and foot. */
    private final ModelPart[][] legs = new ModelPart[6][4];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart head;
    private final ModelPart rightJaw;
    private final ModelPart leftJaw;
    private final ModelPart rightFeeler;
    private final ModelPart leftFeeler;
    private final ModelPart gaster;

    public LeafcutterAntModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.head = chest.getChild("head");
        this.rightJaw = head.getChild("right_jaw");
        this.leftJaw = head.getChild("left_jaw");
        this.rightFeeler = head.getChild("right_feeler");
        this.leftFeeler = head.getChild("left_feeler");
        this.gaster = body.getChild("gaster");
        for (int i = 0; i < legs.length; i++) {
            String side = i < 3 ? "right_" : "left_";
            int leg = i % 3 + 1;
            legs[i][0] = chest.getChild(side + "leg_" + leg);
            legs[i][1] = legs[i][0].getChild(side + "thigh_" + leg);
            legs[i][2] = legs[i][1].getChild(side + "shin_" + leg);
            legs[i][3] = legs[i][2].getChild(side + "foot_" + leg);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 21.1F, 0.0F));
        // All its legs are on its chest, and its head in front of it.
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(24, 9).addBox(-1.5F, -1.7F, -2.6F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(36, 9).addBox(-1.0F, -1.55F, -0.1F, 2.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.45F, -0.1F))
                        .texOffs(58, 3).addBox(-1.4F, -3.0F, -2.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(58, 3).addBox(-1.4F, -3.0F, -0.8F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(58, 3).addBox(0.4F, -3.0F, -2.3F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(58, 3).addBox(0.4F, -3.0F, -0.8F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(28, 16).addBox(-1.3F, -2.55F, 1.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.35F, -0.2F))
                        .texOffs(28, 16).addBox(0.3F, -2.55F, 1.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.35F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.1F, -4.9F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(0, 9).addBox(-3.2F, -2.7F, -2.6F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(12, 9).addBox(0.2F, -2.7F, -2.6F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(50, 21).addBox(-2.85F, -3.1F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(50, 21).addBox(1.85F, -3.1F, -1.05F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, -2.6F, 0.32F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 21).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offset(2.4F * out, -0.7F, -3.3F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "jaw", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 16).addBox(left ? -0.9F : -1.1F, -0.5F, -2.2F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                            .texOffs(58, 7).addBox(left ? -1.45F : -0.55F, -0.5F, -2.6F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.35F, -0.05F, 0.0F)),
                    PartPose.offsetAndRotation(1.3F * out, 0.9F, -4.3F, 0.1F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition feeler = head.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 9).addBox(-0.5F, -0.5F, -3.7F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.25F, -0.1F)),
                    PartPose.offsetAndRotation(1.2F * out, -1.2F, -4.4F, -0.35F, -0.75F * out, 0.0F));
            feeler.addOrReplaceChild(side + "feeler_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 16).addBox(-0.5F, -0.5F, -3.6F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.5F, 0.95F, 0.6F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = chest.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(1.0F * out, 0.4F, -1.7F, 0.0F, 0.75F * out, 0.0F));
            PartDefinition thigh1 = leg1.addOrReplaceChild(side + "thigh_1", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 21).addBox(left ? -0.5F : -5.5F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition shin1 = thigh1.addOrReplaceChild(side + "shin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 21).addBox(left ? -0.3F : -5.7F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(5.0F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.62F * out));
            shin1.addOrReplaceChild(side + "foot_1", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 21).addBox(left ? -0.15F : -2.85F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(5.5F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.4F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = chest.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(1.0F * out, 0.4F, -0.2F, 0.0F, -0.05F * out, 0.0F));
            PartDefinition thigh2 = leg2.addOrReplaceChild(side + "thigh_2", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 21).addBox(left ? -0.375F : -5.625F, -0.5F, -0.5F, 6.0F, 1.0F, 1.0F, new CubeDeformation(-0.165F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition shin2 = thigh2.addOrReplaceChild(side + "shin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 16).addBox(left ? -0.665F : -6.335F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.455F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(5.25F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.62F * out));
            shin2.addOrReplaceChild(side + "foot_2", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 21).addBox(left ? -0.15F : -2.85F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(5.775F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.4F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg3 = chest.addOrReplaceChild(side + "leg_3", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.9F * out, 0.4F, 1.6F, 0.0F, -0.8F * out, 0.0F));
            PartDefinition thigh3 = leg3.addOrReplaceChild(side + "thigh_3", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 16).addBox(left ? -0.375F : -6.625F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.125F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition shin3 = thigh3.addOrReplaceChild(side + "shin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 7).addBox(left ? -0.625F : -7.375F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.375F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(6.25F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.62F * out));
            shin3.addOrReplaceChild(side + "foot_3", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 21).addBox(left ? -0.15F : -2.85F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(6.875F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.4F * out));
        }
        // What hangs behind its waist.
        body.addOrReplaceChild("gaster", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-1.0F, -1.1F, 0.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(56, 9).addBox(-1.0F, -1.2F, 0.65F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.45F))
                        .texOffs(20, 0).addBox(-2.5F, -2.2F, 2.1F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(40, 0).addBox(-2.5F, -1.7F, 2.6F, 5.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(20, 16).addBox(-1.5F, -1.6F, 6.55F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, -0.1F, 2.6F, -0.12F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LeafcutterAntEntity ant, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        pose(ant.getWalked(ageInTicks - ant.tickCount) * 26.0F, ageInTicks + ant.getId() * 7.0F, ant.isSoldier(), ant.getLoad() != null || ant.hasEgg(), ant.isCutting());
    }

    /**
     * Without an ant to go by, for one behind glass: {@code step} is how far through its walk it is, in radians. One that's {@code laden}
     * holds its head up.
     */
    public void pose(float step, float age, boolean soldier, boolean laden, boolean cutting) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float big = soldier ? 1.55F : 1.0F;
        head.xScale = big;
        head.yScale = big;
        head.zScale = big;
        // Three legs and three legs.
        for (int i = 0; i < legs.length; i++) {
            float out = i < 3 ? 1.0F : -1.0F;
            float phase = step + ((i % 3 + i / 3) % 2) * Mth.PI;
            legs[i][0].yRot -= Mth.sin(phase) * 0.35F * out;
            legs[i][1].zRot += Math.max(0.0F, Mth.cos(phase)) * 0.3F * out;
        }
        head.xRot += laden ? -0.55F : Mth.sin(age * 0.11F) * 0.06F;
        if (cutting) {
            head.xRot += 0.35F;
            head.zRot += Mth.sin(age * 0.25F) * 0.3F;
        }
        float bite = laden ? 0.0F : cutting ? Mth.sin(age * 0.9F) * 0.3F : soldier ? 0.25F + Mth.sin(age * 0.4F) * 0.2F : 0.0F;
        rightJaw.yRot += bite;
        leftJaw.yRot -= bite;
        rightFeeler.yRot += Mth.sin(age * 0.33F) * 0.2F;
        leftFeeler.yRot += Mth.sin(age * 0.29F + 1.0F) * 0.2F;
        rightFeeler.xRot += Mth.sin(age * 0.27F + 2.0F) * 0.15F;
        leftFeeler.xRot += Mth.sin(age * 0.31F) * 0.15F;
        gaster.xRot += Mth.sin(age * 0.08F) * 0.05F;
    }

    /** To where its jaws are, for what's in them. */
    public void toJaws(PoseStack pose) {
        body.translateAndRotate(pose);
        chest.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 0.05F, -0.36F);
    }
}
