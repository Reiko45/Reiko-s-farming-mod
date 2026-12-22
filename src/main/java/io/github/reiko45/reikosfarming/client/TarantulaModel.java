package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.TarantulaEntity;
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
 * A tarantula: eight thick legs with bright knees, a dimpled shield with eight eyes on a bump, two feelers, a pair of furry jaws with
 * fangs folded away under them, and a round, hairy abdomen with its spinnerets behind. The hairs that stand out all over it are painted on
 * boxes a size bigger that are mostly holes. It feels its way along with its front legs, rears up with its fangs out, sits in the mouth of
 * its burrow with its front legs over the edge, and lies on its back to come out of its skin. Texture 128x128.
 */
public class TarantulaModel extends HierarchicalModel<TarantulaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("tarantula"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    /** Its legs from the front to the back, first the right ones and then the left: hip, thigh, shin and foot. */
    private final ModelPart[][] legs = new ModelPart[8][4];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart front;
    private final ModelPart rightJaw;
    private final ModelPart rightFang;
    private final ModelPart leftJaw;
    private final ModelPart leftFang;
    private final ModelPart rightPalp;
    private final ModelPart leftPalp;
    private final ModelPart abdomen;
    private final ModelPart eggSac;

    public TarantulaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.front = body.getChild("front");
        this.rightJaw = front.getChild("right_jaw");
        this.rightFang = rightJaw.getChild("right_fang");
        this.leftJaw = front.getChild("left_jaw");
        this.leftFang = leftJaw.getChild("left_fang");
        this.rightPalp = front.getChild("right_palp");
        this.leftPalp = front.getChild("left_palp");
        this.abdomen = body.getChild("abdomen");
        this.eggSac = body.getChild("egg_sac");
        for (int i = 0; i < legs.length; i++) {
            String side = i < 4 ? "right_" : "left_";
            int leg = i % 4 + 1;
            legs[i][0] = front.getChild(side + "leg_" + leg);
            legs[i][1] = legs[i][0].getChild(side + "thigh_" + leg);
            legs[i][2] = legs[i][1].getChild(side + "shin_" + leg);
            legs[i][3] = legs[i][2].getChild(side + "foot_" + leg);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 19.5F, -1.0F));
        // What its legs, jaws and eyes are all on, and behind it the abdomen.
        PartDefinition front = body.addOrReplaceChild("front", CubeListBuilder.create()
                        .texOffs(36, 17).addBox(-4.0F, -2.3F, -5.0F, 8.0F, 4.0F, 9.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(38, 33).addBox(-3.0F, -3.1F, -4.3F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(36, 30).addBox(-1.0F, -3.35F, -4.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.05F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition jaw = front.addOrReplaceChild(side + "jaw", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 33).addBox(-1.5F, -1.7F, -3.1F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.35F, 0.0F, -0.1F))
                            .texOffs(100, 33).addBox(-1.5F, -1.7F, -3.1F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.28F, 0.07F, -0.03F)),
                    PartPose.offsetAndRotation(1.15F * out, 0.2F, -4.4F, 0.12F, 0.0F, 0.0F));
            jaw.addOrReplaceChild(side + "fang", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 30).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.05F))
                            .texOffs(48, 30).addBox(-0.5F, 1.1F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.22F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 1.1F, -2.3F, 1.15F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Two feelers, that anyone would take for a fifth pair of legs.
            PartDefinition palp = front.addOrReplaceChild(side + "palp", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(1.5F * out, 0.3F, -4.2F, 0.0F, 1.28F * out, 0.0F));
            PartDefinition palpThigh = palp.addOrReplaceChild(side + "palp_thigh", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 54).addBox(left ? -0.3F : -3.7F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out));
            palpThigh.addOrReplaceChild(side + "palp_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 54).addBox(left ? -0.45F : -4.55F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.3F))
                            .texOffs(30, 54).addBox(left ? -0.45F : -4.55F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.08F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = front.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(left ? -1.0F : -2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, 0.07F, 0.07F)),
                    PartPose.offsetAndRotation(2.3F * out, 0.3F, -3.0F, 0.0F, 1.02F * out, 0.0F));
            PartDefinition thigh1 = leg1.addOrReplaceChild(side + "thigh_1", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 44).addBox(left ? -0.56F : -6.44F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.14F, 0.0F, 0.0F))
                            .texOffs(100, 44).addBox(left ? -0.56F : -6.44F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.14F, 0.14F)),
                    PartPose.offsetAndRotation(1.0F * out, -0.1F, 0.0F, 0.0F, 0.0F, -0.72F * out));
            PartDefinition shin1 = thigh1.addOrReplaceChild(side + "shin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 33).addBox(left ? -1.0F : -3.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.42F, -0.42F))
                            .texOffs(72, 50).addBox(left ? 2.04F : -8.04F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.27F, -0.1F, -0.1F))
                            .texOffs(0, 50).addBox(left ? 0.805F : -7.805F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(0.035F, -0.03F, -0.03F)),
                    PartPose.offsetAndRotation(5.985F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin1.addOrReplaceChild(side + "foot_1", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 50).addBox(left ? -0.35F : -5.65F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(104, 50).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(7.455F * out, 0.1F, 0.0F, 0.0F, 0.0F, 0.62F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = front.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(left ? -1.0F : -2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.26F, 0.14F, 0.14F)),
                    PartPose.offsetAndRotation(2.9F * out, 0.3F, -1.4F, 0.0F, 0.42F * out, 0.0F));
            PartDefinition thigh2 = leg2.addOrReplaceChild(side + "thigh_2", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 50).addBox(left ? -0.84F : -6.16F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.46F, 0.0F, 0.0F))
                            .texOffs(36, 50).addBox(left ? -0.84F : -6.16F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.39F, 0.07F, 0.07F)),
                    PartPose.offsetAndRotation(1.0F * out, -0.1F, 0.0F, 0.0F, 0.0F, -0.72F * out));
            PartDefinition shin2 = thigh2.addOrReplaceChild(side + "shin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 33).addBox(left ? -1.0F : -3.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.33F, -0.35F, -0.35F))
                            .texOffs(44, 54).addBox(left ? 2.06F : -7.06F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.03F, -0.1F, -0.1F))
                            .texOffs(54, 50).addBox(left ? 0.395F : -7.395F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.295F, -0.03F, -0.03F)),
                    PartPose.offsetAndRotation(5.415F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin2.addOrReplaceChild(side + "foot_2", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 50).addBox(left ? -0.35F : -5.65F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(104, 50).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(6.745F * out, 0.1F, 0.0F, 0.0F, 0.0F, 0.62F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg3 = front.addOrReplaceChild(side + "leg_3", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(left ? -1.0F : -2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, 0.07F, 0.07F)),
                    PartPose.offsetAndRotation(2.9F * out, 0.3F, 0.4F, 0.0F, -0.22F * out, 0.0F));
            PartDefinition thigh3 = leg3.addOrReplaceChild(side + "thigh_3", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 50).addBox(left ? -0.84F : -6.16F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.46F, 0.0F, 0.0F))
                            .texOffs(36, 50).addBox(left ? -0.84F : -6.16F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.32F, 0.14F, 0.14F)),
                    PartPose.offsetAndRotation(1.0F * out, -0.1F, 0.0F, 0.0F, 0.0F, -0.72F * out));
            PartDefinition shin3 = thigh3.addOrReplaceChild(side + "shin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 33).addBox(left ? -1.0F : -3.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.42F, -0.42F))
                            .texOffs(44, 54).addBox(left ? 2.06F : -7.06F, -1.0F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.03F, -0.1F, -0.1F))
                            .texOffs(54, 50).addBox(left ? 0.395F : -7.395F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.295F, -0.03F, -0.03F)),
                    PartPose.offsetAndRotation(5.415F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin3.addOrReplaceChild(side + "foot_3", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 50).addBox(left ? -0.35F : -5.65F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(104, 50).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(6.745F * out, 0.1F, 0.0F, 0.0F, 0.0F, 0.62F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg4 = front.addOrReplaceChild(side + "leg_4", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(left ? -1.0F : -2.0F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.26F, 0.14F, 0.14F)),
                    PartPose.offsetAndRotation(2.5F * out, 0.3F, 2.0F, 0.0F, -0.86F * out, 0.0F));
            PartDefinition thigh4 = leg4.addOrReplaceChild(side + "thigh_4", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 44).addBox(left ? -0.864F : -7.136F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.416F, 0.0F, 0.0F))
                            .texOffs(42, 44).addBox(left ? -0.864F : -7.136F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.346F, 0.07F, 0.07F)),
                    PartPose.offsetAndRotation(1.0F * out, -0.1F, 0.0F, 0.0F, 0.0F, -0.72F * out));
            PartDefinition shin4 = thigh4.addOrReplaceChild(side + "shin_4", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 33).addBox(left ? -1.0F : -3.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, new CubeDeformation(-0.33F, -0.35F, -0.35F))
                            .texOffs(0, 54).addBox(left ? 2.376F : -8.376F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.088F, -0.1F, -0.1F))
                            .texOffs(62, 44).addBox(left ? 0.592F : -8.592F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.234F, -0.03F, -0.03F)),
                    PartPose.offsetAndRotation(6.384F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.12F * out));
            shin4.addOrReplaceChild(side + "foot_4", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 50).addBox(left ? -0.35F : -5.65F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(104, 50).addBox(left ? -0.4F : -5.6F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.33F, -0.23F, -0.23F)),
                    PartPose.offsetAndRotation(7.952F * out, 0.1F, 0.0F, 0.0F, 0.0F, 0.62F * out));
        }
        PartDefinition abdomen = body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(12, 44).addBox(-1.0F, -0.9F, -1.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                        .texOffs(36, 0).addBox(-3.0F, -4.9F, 1.4F, 6.0F, 9.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(70, 17).addBox(-5.0F, -2.7F, 1.9F, 10.0F, 5.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(92, 0).addBox(-4.5F, -3.85F, 0.9F, 9.0F, 7.0F, 9.0F, new CubeDeformation(-0.3F, -0.05F, -0.3F))
                        .texOffs(0, 0).addBox(-3.5F, -3.2F, 0.1F, 7.0F, 6.0F, 11.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(0, 44).addBox(-2.0F, -2.0F, 10.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(0, 17).addBox(-4.5F, -3.85F, 0.9F, 9.0F, 7.0F, 9.0F, new CubeDeformation(-0.265F, -0.015F, -0.265F))
                        .texOffs(64, 0).addBox(-3.0F, -4.9F, 1.4F, 6.0F, 9.0F, 8.0F, new CubeDeformation(0.035F, -0.265F, -0.165F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 3.6F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            abdomen.addOrReplaceChild(side + "spinneret", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 50).addBox(-0.5F, -0.5F, -0.2F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(0.9F * out, 1.1F, 10.2F, -0.35F, 0.3F * out, 0.0F));
        }
        // What a mother carries about: only drawn if she has one.
        body.addOrReplaceChild("egg_sac", CubeListBuilder.create()
                        .texOffs(104, 17).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(22, 33).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(64, 33).addBox(-3.5F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(-0.365F, -0.365F, 0.035F))
                        .texOffs(0, 33).addBox(-2.0F, -2.0F, -3.5F, 4.0F, 4.0F, 7.0F, new CubeDeformation(0.07F, -0.33F, -0.33F)),
                PartPose.offset(0.0F, 1.8F, -3.4F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(TarantulaEntity spider, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        eggSac.visible = spider.hasEggs();
        float partialTick = ageInTicks - spider.tickCount;
        float age = ageInTicks + spider.getId() * 17.0F;
        float risen = spider.getRisen(partialTick);
        float settled = spider.getSettled(partialTick);
        float down = spider.getWithdrawn(partialTick) * settled;
        float molt = spider.getMolt(partialTick);
        float strike = spider.getStrike(partialTick);
        float moving = Math.min(1.0F, limbSwingAmount * 3.0F) * (1.0F - molt);
        float step = limbSwing * 2.1F;
        walk(step, moving, 0.34F, 0.4F);
        body.y += Math.abs(Mth.sin(step)) * 0.3F * moving;

        // It feels about with its palps and its front feet, a little at a time.
        float feel = Math.max(0.0F, Mth.sin(age * 0.05F)) * (1.0F - molt);
        rightPalp.xRot += Mth.sin(age * 0.21F) * 0.12F * feel - moving * Mth.sin(step * 1.5F) * 0.15F;
        leftPalp.xRot += Mth.sin(age * 0.21F + 2.0F) * 0.12F * feel + moving * Mth.sin(step * 1.5F) * 0.15F;
        legs[0][1].zRot += Math.max(0.0F, Mth.sin(age * 0.037F) - 0.8F) * 1.2F * (1.0F - moving);
        legs[4][1].zRot -= Math.max(0.0F, Mth.sin(age * 0.037F + 3.0F) - 0.8F) * 1.2F * (1.0F - moving);
        abdomen.xRot += Mth.sin(age * 0.06F) * 0.02F;

        // Up on its hind legs, with its front ones spread and its fangs out.
        body.xRot -= 0.95F * risen;
        body.y -= 9.4F * risen;
        body.z += risen - 3.0F * strike * risen;
        abdomen.xRot += 0.75F * risen;
        both(0, -0.25F * risen, (0.8F + Mth.sin(age * 0.5F) * 0.04F) * risen, 0.65F * risen);
        both(1, -0.35F * risen, 0.65F * risen, 0.55F * risen);
        both(2, 0.5F * risen, -0.35F * risen, 0.0F);
        both(3, 0.25F * risen, 0.45F * risen, 0.0F);
        rightPalp.xRot -= 0.5F * risen;
        leftPalp.xRot -= 0.5F * risen;
        rightJaw.xRot -= 0.35F * risen;
        leftJaw.xRot -= 0.35F * risen;
        rightFang.xRot -= 0.95F * risen;
        leftFang.xRot -= 0.95F * risen;

        // Off come the hairs: its hind legs go like a brush.
        float brush = strike * (1.0F - risen * 0.5F);
        both(3, 0.5F * brush, (0.7F + Mth.sin(age * 2.6F) * 0.3F) * brush, -0.5F * brush);
        abdomen.xRot -= 0.3F * brush;

        // In the mouth of its burrow, with its front legs out over the edge; and further down than that.
        body.xRot -= 0.55F * settled;
        body.y += 4.0F * settled + 9.0F * down;
        body.z += 2.5F * settled;
        both(0, -0.1F * settled + 0.5F * down, 0.15F * settled + 0.5F * down, 0.0F);
        both(1, -0.5F * settled, 0.15F * settled + 0.5F * down, 0.0F);
        both(2, 0.9F * settled, 0.6F * settled, 0.0F);
        both(3, 0.6F * settled, 0.6F * settled, 0.0F);

        // On its back, with its legs drawn up, working itself out of its skin.
        body.zRot += Mth.PI * molt;
        body.y -= 2.1F * molt;
        float work = 0.35F + Mth.sin(age * 0.12F) * 0.12F * molt;
        for (int leg = 0; leg < 4; leg++) {
            both(leg, 0.0F, work * molt, -0.55F * molt);
        }
    }

    /**
     * Four legs down and four in the air, each across from its opposite. {@code at} is how far through a step it is, and {@code moving}
     * how much of a walk it is, from 0 to 1.
     */
    private void walk(float at, float moving, float stride, float lift) {
        for (int i = 0; i < legs.length; i++) {
            float out = i < 4 ? 1.0F : -1.0F;
            float phase = at + ((i % 4 + i / 4) % 2) * Mth.PI + i % 4 * 0.35F;
            legs[i][0].yRot -= Mth.sin(phase) * stride * moving * out;
            float up = Math.max(0.0F, Mth.cos(phase)) * moving * out;
            legs[i][1].zRot += up * lift;
            legs[i][2].zRot -= up * lift * 0.4F;
        }
    }

    /** Leg {@code leg}, on both sides alike: how much further forward, up at the hip, and out at the knee. */
    private void both(int leg, float yaw, float thigh, float shin) {
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? 1.0F : -1.0F;
            legs[leg + side * 4][0].yRot += yaw * out;
            legs[leg + side * 4][1].zRot += thigh * out;
            legs[leg + side * 4][2].zRot += shin * out;
        }
    }
}
