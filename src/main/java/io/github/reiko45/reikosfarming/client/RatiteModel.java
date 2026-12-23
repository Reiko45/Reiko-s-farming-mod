package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ratite.RatiteEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * An ostrich, an emu or a rhea: a round feathered body on long bare legs (a thigh, and a shin that folds back at the ankle, on a
 * two-toed foot), a long neck with a small head and a flat beak, wings at its sides, and for the ostrich a tuft of tail plumes.
 * The birds share the parts and their movements but not their shapes: {@link #createOstrichLayer} is taller and longer-necked,
 * {@link #createEmuLayer} shaggier, with a skirt of loose feathers over its hips and wings too small to see, and
 * {@link #createRheaLayer} smaller, with big soft wings drooping over its sides like a cloak.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It strides with its neck bobbing; running, it holds its
 * wings out; in the air, over a fence, it tucks its legs up; and an ostrich kicks forward with its right foot. A rhea cock
 * brooding a clutch sits down on it, its legs folded away under it. Chicks are the same model drawn small, with a shorter neck
 * and a bigger head.
 */
public class RatiteModel<T extends RatiteEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation OSTRICH_LAYER = new ModelLayerLocation(ReikosFarming.id("ostrich"), "main");
    public static final ModelLayerLocation EMU_LAYER = new ModelLayerLocation(ReikosFarming.id("emu"), "main");
    public static final ModelLayerLocation RHEA_LAYER = new ModelLayerLocation(ReikosFarming.id("rhea"), "main");

    /** How far the neck leans forward as it stands. */
    private static final float NECK_LEAN = 0.12F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightShin;
    private final ModelPart leftShin;

    public RatiteModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.leftShin = leftLeg.getChild("left_shin");
    }

    /** The ostrich: two and a half blocks to the top of its head. */
    public static LayerDefinition createOstrichLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -3.625F, -5.25F, 9.0F, 7.5F, 11.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 19).addBox(-3.75F, -4.5F, -4.5F, 7.5F, 1.0F, 9.5F)
                        .texOffs(99, 19).addBox(-2.5F, -5.375F, -3.0F, 5.0F, 1.0F, 6.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 30).addBox(-3.5F, -3.0F, -6.375F, 7.0F, 6.0F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(52, 13).addBox(-2.5F, -2.0F, -6.875F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(34, 19).addBox(-3.5F, 3.375F, -4.25F, 7.0F, 1.5F, 8.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(61, 30).addBox(-3.5F, -3.25F, 5.5F, 7.0F, 5.5F, 1.0F),
                PartPose.offset(0.0F, 1.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Loose feathers hanging over its flanks, their ends ragged.
            body.addOrReplaceChild(side + "skirt", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 3.25F, 9.5F),
                    PartPose.offsetAndRotation(4.55F * out, 2.0F, -4.0F, 0.0F, 0.0F, -0.12F * out));
        }
        body.addOrReplaceChild("apron", CubeListBuilder.create()
                        .texOffs(101, 34).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 2.75F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -6.3F, -0.15F, 0.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(113, 0).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 8.5F, 2.0F)
                        .texOffs(91, 30).addBox(-1.25F, -5.5F, -1.25F, 2.5F, 4.0F, 2.5F)
                        .texOffs(29, 30).addBox(-1.75F, -2.25F, -1.75F, 3.5F, 3.5F, 3.5F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -5.0F, 0.12F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(77, 30).addBox(-1.5F, -2.75F, -2.0F, 3.0F, 2.5F, 4.0F)
                        .texOffs(117, 13).addBox(-1.0F, -3.25F, -1.5F, 2.0F, 0.5F, 3.0F)
                        .texOffs(99, 13).addBox(-1.0F, -0.625F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(119, 30).addBox(-1.25F, -1.75F, -3.625F, 2.5F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(113, 34).addBox(-1.0F, -1.625F, -5.125F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(101, 30).addBox(-1.0F, -0.75F, -4.75F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.04F)),
                PartPose.offset(0.0F, -11.0F, 0.0F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(43, 30).addBox(-3.0F, -1.75F, -0.125F, 6.0F, 3.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(86, 13).addBox(-2.5F, -1.25F, 2.375F, 5.0F, 2.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 5.0F, -0.5F, 0.0F, 0.0F));
        tail.addOrReplaceChild("plume_back", CubeListBuilder.create()
                        .texOffs(40, 13).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 5.5F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.0F, 0.45F, 0.0F, 0.0F));
        tail.addOrReplaceChild("plume_over", CubeListBuilder.create()
                        .texOffs(64, 13).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 5.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -1.75F, 1.75F, 0.75F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "plume_side", CubeListBuilder.create().mirror(left)
                            .texOffs(91, 19).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 5.0F, 3.75F),
                    PartPose.offsetAndRotation(3.05F * out, -1.0F, 0.25F, 0.0F, 0.0F, -0.1F * out));
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            PartDefinition wing = root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(97, 0).addBox(left ? 0.0F : -1.0F, 0.0F, -5.25F, 1.0F, 5.0F, 7.0F)
                            .texOffs(81, 19).addBox(left ? -0.075F : -0.925F, 0.5F, 1.5F, 1.0F, 5.0F, 4.0F, new CubeDeformation(-0.035F, 0.04F, 0.04F))
                            .texOffs(59, 0).addBox(left ? 1.05F : -1.05F, 3.5F, -2.5F, 0.0F, 4.0F, 8.5F)
                            .texOffs(76, 0).addBox(left ? 0.65F : -0.65F, 3.0F, 0.0F, 0.0F, 5.0F, 7.5F),
                    PartPose.offset(4.5F * out, -2.25F, 1.0F));
            wing.addOrReplaceChild(side + "wing_plume", CubeListBuilder.create().mirror(left)
                            .texOffs(121, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 5.5F, 3.5F),
                    PartPose.offsetAndRotation(0.6F * out, 0.75F, 5.25F, 0.0F, -0.22F * out, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(65, 19).addBox(-1.75F, -1.75F, -2.25F, 3.5F, 5.0F, 4.5F)
                            .texOffs(17, 30).addBox(-1.25F, 2.625F, -1.875F, 2.5F, 4.0F, 3.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                    PartPose.offset(2.5F * out, 6.0F, 1.5F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(109, 13).addBox(-1.0F, -0.875F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(91, 0).addBox(-0.75F, 0.625F, -0.75F, 1.5F, 11.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(111, 30).addBox(-1.0F, 10.625F, -1.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.125F, -0.125F, 0.0F)),
                    PartPose.offset(0.0F, 6.0F, 0.0F));
            shin.addOrReplaceChild(side + "toe_big", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 13).addBox(-0.75F, 0.0F, -3.125F, 1.5F, 1.0F, 3.5F, new CubeDeformation(-0.085F, 0.04F, -0.085F))
                            .texOffs(121, 9).addBox(-0.5F, 0.125F, -3.725F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                    PartPose.offsetAndRotation(-0.25F * out, 11.0F, 0.0F, 0.0F, 0.06F * out, 0.0F));
            shin.addOrReplaceChild(side + "toe_small", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 19).addBox(-0.5F, -0.125F, -1.75F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.045F, -0.045F, 0.08F))
                            .texOffs(125, 9).addBox(-0.25F, -0.0312F, -2.475F, 0.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2188F, -0.125F)),
                    PartPose.offsetAndRotation(0.5F * out, 11.25F, 0.0F, 0.0F, -0.42F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** The emu: shorter and shaggier, two blocks to the top of its head. */
    public static LayerDefinition createEmuLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -5.25F, 8.0F, 7.0F, 11.0F)
                        .texOffs(20, 18).addBox(-3.25F, -4.375F, -4.625F, 6.5F, 1.0F, 10.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(13, 42).addBox(-2.0F, -4.75F, -2.75F, 4.0F, 0.5F, 6.5F)
                        .texOffs(0, 50).addBox(-3.0F, -3.0F, -6.375F, 6.0F, 5.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 33).addBox(-3.0F, 3.25F, -4.0F, 6.0F, 1.0F, 8.0F)
                        .texOffs(15, 50).addBox(-3.25F, -3.25F, 5.5F, 6.5F, 6.0F, 1.0F),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Loose feathers hanging over its flanks, their ends ragged.
            body.addOrReplaceChild(side + "skirt", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 6.5F, 11.0F),
                    PartPose.offsetAndRotation(4.05F * out, -1.0F, -5.0F, 0.0F, 0.0F, -0.14F * out));
            body.addOrReplaceChild(side + "skirt_top", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 18).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 5.0F, 10.0F),
                    PartPose.offsetAndRotation(3.4F * out, -4.0F, -4.0F, 0.0F, 0.0F, -0.32F * out));
        }
        body.addOrReplaceChild("drape", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-3.25F, 0.0F, 0.0F, 6.5F, 7.5F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, 6.55F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("drape_top", CubeListBuilder.create()
                        .texOffs(30, 50).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 6.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 5.0F, 0.42F, 0.0F, 0.0F));
        body.addOrReplaceChild("apron", CubeListBuilder.create()
                        .texOffs(20, 29).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 3.75F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -6.3F, -0.12F, 0.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(28, 33).addBox(-0.75F, -6.5F, -0.875F, 1.5F, 7.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 57).addBox(-1.25F, -3.5F, -1.375F, 2.5F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(34, 42).addBox(-2.0F, -1.5F, -1.75F, 4.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -5.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(42, 50).addBox(-1.25F, -2.75F, -2.0F, 2.5F, 2.5F, 3.5F)
                        .texOffs(48, 29).addBox(-1.0F, -3.25F, -1.625F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(11, 57).addBox(-0.75F, -0.625F, -1.5F, 1.5F, 1.0F, 2.5F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(58, 29).addBox(-0.75F, -1.875F, -3.25F, 1.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(59, 21).addBox(-0.5F, -1.5F, -4.375F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.04F, 0.04F, -0.085F))
                        .texOffs(40, 57).addBox(-0.75F, -1.0F, -3.75F, 1.5F, 0.5F, 2.0F),
                PartPose.offset(0.0F, -6.0F, 0.0F));
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(60, 6).addBox(-1.0F, -1.25F, 0.0F, 2.0F, 1.25F, 0.0F)
                        .texOffs(60, 8).addBox(-1.0F, -1.0F, 1.0F, 2.0F, 1.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -2.75F, -0.75F, -0.2F, 0.0F, 0.0F));
        neck.addOrReplaceChild("neck_skirt", CubeListBuilder.create()
                        .texOffs(59, 18).addBox(-1.25F, 0.0F, 0.0F, 2.5F, 3.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -2.25F, -1.3F, -0.15F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create(),
                PartPose.offset(0.0F, 2.0F, 6.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 33).addBox(left ? 0.1F : -0.1F, 0.0F, -2.0F, 0.0F, 3.5F, 4.5F)
                            .texOffs(54, 50).addBox(left ? 0.35F : -0.35F, 0.5F, -1.25F, 0.0F, 2.25F, 3.0F),
                    PartPose.offsetAndRotation(4.5F * out, 2.0F, -1.0F, 0.0F, 0.0F, -0.12F * out));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(35, 33).addBox(-1.75F, -2.0F, -2.0F, 3.5F, 4.5F, 4.0F)
                            .texOffs(50, 42).addBox(-1.25F, 1.875F, -1.5F, 2.5F, 3.5F, 3.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                    PartPose.offset(2.0F * out, 10.0F, 1.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 29).addBox(-1.0F, -0.875F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.125F))
                            .texOffs(53, 18).addBox(-0.75F, 0.625F, -0.75F, 1.5F, 8.0F, 1.5F, new CubeDeformation(-0.125F))
                            .texOffs(19, 57).addBox(-0.75F, 7.625F, -1.0F, 1.5F, 1.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                    PartPose.offset(0.0F, 5.0F, 0.0F));
            shin.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 29).addBox(-0.5F, -0.125F, -2.75F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                            .texOffs(60, 0).addBox(-0.5F, -0.0312F, -3.475F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.125F, -0.2188F, -0.125F)),
                    PartPose.offset(0.0F, 8.25F, 0.0F));
            shin.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 57).addBox(-0.5F, -0.125F, -2.125F, 1.0F, 1.0F, 2.5F, new CubeDeformation(-0.045F))
                            .texOffs(60, 2).addBox(-0.25F, -0.0312F, -2.725F, 0.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2188F, -0.125F)),
                    PartPose.offsetAndRotation(0.3F * out, 8.25F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            shin.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(33, 57).addBox(-0.5F, -0.125F, -2.125F, 1.0F, 1.0F, 2.5F, new CubeDeformation(-0.005F))
                            .texOffs(60, 4).addBox(-0.25F, -0.0312F, -2.725F, 0.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2188F, -0.125F)),
                    PartPose.offsetAndRotation(-0.3F * out, 8.25F, 0.0F, 0.0F, 0.42F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** The rhea: smaller than an emu, a long thin neck and big drooping wings, under two blocks to the top of its head. */
    public static LayerDefinition createRheaLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -2.75F, -4.5F, 7.0F, 5.5F, 9.5F)
                        .texOffs(34, 15).addBox(-2.75F, -3.625F, -3.875F, 5.5F, 1.0F, 8.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(0, 38).addBox(-1.75F, -4.0F, -2.25F, 3.5F, 0.5F, 5.5F)
                        .texOffs(18, 38).addBox(-2.75F, -2.25F, -5.625F, 5.5F, 4.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(4, 29).addBox(-2.75F, 2.5F, -3.625F, 5.5F, 1.0F, 7.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 44).addBox(-2.75F, -2.625F, 4.75F, 5.5F, 4.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        body.addOrReplaceChild("drape", CubeListBuilder.create()
                        .texOffs(52, 38).addBox(-2.75F, 0.0F, 0.0F, 5.5F, 5.5F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, 5.8F, 0.25F, 0.0F, 0.0F));
        body.addOrReplaceChild("drape_top", CubeListBuilder.create()
                        .texOffs(13, 44).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 4.5F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -3.25F, 4.5F, 0.6F, 0.0F, 0.0F));
        body.addOrReplaceChild("apron", CubeListBuilder.create()
                        .texOffs(18, 26).addBox(-2.75F, 0.0F, 0.0F, 5.5F, 3.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -5.55F, -0.12F, 0.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(51, 0).addBox(-0.75F, -8.0F, -0.75F, 1.5F, 8.0F, 1.5F)
                        .texOffs(44, 38).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.04F))
                        .texOffs(43, 29).addBox(-1.5F, -1.625F, -1.5F, 3.0F, 3.0F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 6.0F, -4.5F, 0.12F, 0.0F, 0.0F));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 38).addBox(-1.25F, -2.75F, -2.0F, 2.5F, 2.5F, 3.5F)
                        .texOffs(31, 44).addBox(-1.0F, -3.25F, -1.625F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(41, 44).addBox(-0.75F, -0.625F, -1.5F, 1.5F, 1.0F, 2.5F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(43, 26).addBox(-0.75F, -1.875F, -3.25F, 1.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(59, 26).addBox(-0.5F, -1.5F, -4.5F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.04F))
                        .texOffs(29, 26).addBox(-0.75F, -1.0F, -4.125F, 1.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, -8.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create(),
                PartPose.offset(0.0F, 6.0F, 5.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            PartDefinition wing = root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 15).addBox(left ? 0.0F : -1.0F, 0.0F, -4.25F, 1.0F, 4.0F, 7.0F)
                            .texOffs(0, 15).addBox(left ? 1.05F : -1.05F, 2.0F, -4.0F, 0.0F, 5.0F, 9.0F)
                            .texOffs(33, 0).addBox(left ? 0.6F : -0.6F, 1.5F, -2.5F, 0.0F, 6.0F, 9.0F)
                            .texOffs(56, 29).addBox(left ? -0.125F : -0.875F, 0.25F, 2.375F, 1.0F, 3.5F, 3.0F, new CubeDeformation(-0.085F, 0.04F, -0.085F)),
                    PartPose.offsetAndRotation(3.5F * out, 5.75F, 0.0F, 0.0F, 0.0F, -0.05F * out));
            wing.addOrReplaceChild(side + "wing_plume", CubeListBuilder.create().mirror(left)
                            .texOffs(57, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 6.0F, 3.0F),
                    PartPose.offsetAndRotation(0.5F * out, 0.5F, 5.0F, 0.0F, -0.25F * out, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 29).addBox(-1.5F, -1.75F, -1.75F, 3.0F, 4.0F, 3.5F)
                            .texOffs(51, 10).addBox(-1.0F, 1.75F, -1.25F, 2.0F, 2.5F, 2.5F),
                    PartPose.offset(1.8F * out, 11.0F, 1.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(49, 44).addBox(-0.75F, -0.875F, -0.75F, 1.5F, 2.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(0, 29).addBox(-0.5F, 0.625F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(37, 26).addBox(-0.75F, 7.625F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
            shin.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 44).addBox(-0.5F, -0.125F, -2.625F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.085F))
                            .texOffs(60, 10).addBox(-0.25F, -0.0312F, -3.225F, 0.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2188F, -0.125F)),
                    PartPose.offset(0.0F, 8.25F, 0.0F));
            shin.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(49, 26).addBox(-0.25F, 0.0F, -1.75F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F))
                            .texOffs(60, 12).addBox(left ? -0.375F : -0.125F, 0.0625F, -2.475F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, -0.0625F, -0.125F)),
                    PartPose.offsetAndRotation(0.25F * out, 8.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            shin.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 26).addBox(-0.25F, 0.0F, -1.75F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.12F))
                            .texOffs(55, 44).addBox(left ? -0.375F : -0.125F, 0.0625F, -2.475F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, -0.0625F, -0.125F)),
                    PartPose.offsetAndRotation(-0.25F * out, 8.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Long, slow strides, the shins folding back as each foot comes up, and the neck bobbing with them.
        float step = limbSwing * 0.5F;
        float swing = Math.min(1.0F, limbSwingAmount);
        rightLeg.xRot = Mth.cos(step) * 0.9F * swing;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 0.9F * swing;
        rightShin.xRot = (Mth.sin(step) + 1.0F) * 0.35F * swing;
        leftShin.xRot = (Mth.sin(step + Mth.PI) + 1.0F) * 0.35F * swing;
        neck.xRot = NECK_LEAN + Mth.sin(step * 2.0F) * 0.08F * swing + swing * 0.25F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = headPitch * Mth.DEG_TO_RAD - neck.xRot;

        // Wings held out a little as it runs.
        float spread = 0.05F + Math.max(0.0F, swing - 0.4F) * 0.7F;
        rightWing.zRot += spread;
        leftWing.zRot -= spread;

        // In the air, over a fence: legs tucked up under it and wings out for balance.
        if (bird.isLeaping()) {
            rightLeg.xRot = -0.9F;
            leftLeg.xRot = -0.7F;
            rightShin.xRot = 1.5F;
            leftShin.xRot = 1.4F;
            rightWing.zRot = 0.7F;
            leftWing.zRot = -0.7F;
        }

        // A kick: the right foot lashing forward.
        if (attackTime > 0.0F) {
            float kick = Mth.sin(attackTime * Mth.PI);
            rightLeg.xRot = -kick * 1.5F;
            rightShin.xRot = (1.0F - kick) * 0.8F;
            neck.xRot -= kick * 0.3F;
        }

        // A rhea cock on his nest: sat down on the clutch, his legs folded away under him and his belly on the ground.
        boolean sitting = bird.isSittingDown();
        rightLeg.visible = !sitting;
        leftLeg.visible = !sitting;
        if (sitting) {
            root.y += 23.0F - rightLeg.getInitialPose().y;
            neck.xRot = NECK_LEAN + 0.1F;
            rightWing.zRot = 0.25F;
            leftWing.zRot = -0.25F;
        }

        // A chick: a short neck and a big head.
        if (young) {
            neck.yScale = 0.55F;
            head.yScale = 1.0F / 0.55F * 1.4F;
            head.xScale = 1.4F;
            head.zScale = 1.4F;
        }
    }
}
