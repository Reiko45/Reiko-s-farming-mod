package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamebird.GameBirdEntity;
import io.github.reiko45.reikosfarming.gamebird.PheasantEntity;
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
 * A pheasant or a partridge, which share their parts and how they move: a body with its breast, a neck and head with its beak,
 * a tail, wings folded along the sides that open in the air ({@link BirdWings}) and short legs. A pheasant has a long neck, a cock's
 * long tail and his ear tufts (a hen has a shorter tail); a partridge is round and short-necked, with a short tail that droops.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It walks with a jerky, head-forward stride, and when it's
 * flushed its wings whirr, spread wide, its legs trailing.
 */
public class GameBirdModel<T extends GameBirdEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation PHEASANT = new ModelLayerLocation(ReikosFarming.id("pheasant"), "main");
    public static final ModelLayerLocation PARTRIDGE = new ModelLayerLocation(ReikosFarming.id("partridge"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    // A pheasant's: the hen's shorter tail, and the cock's ear tufts.
    private final ModelPart henTail;
    private final ModelPart tufts;
    private float partialTick;

    public GameBirdModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.henTail = root.hasChild("hen_tail") ? root.getChild("hen_tail") : null;
        this.tufts = head.hasChild("tufts") ? head.getChild("tufts") : null;
    }

    /**
     * A pheasant: long-bodied, with a thick neck (a cock's white collar at its foot), a small head with ear tufts on a cock, and a
     * cock's long tail held up a little, broad at the base and tapering to a point; a hen's tail is half as long.
     */
    public static LayerDefinition createPheasantLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.0F, 6.0F, 5.0F, 8.5F)
                        .texOffs(29, 0).addBox(-2.5F, -3.0F, -3.375F, 5.0F, 0.5F, 7.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(15, 22).addBox(-2.5F, -2.375F, -4.75F, 5.0F, 4.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(53, 33).addBox(-2.0F, -1.5F, -5.5F, 4.0F, 3.0F, 1.0F)
                        .texOffs(18, 14).addBox(-2.5F, 2.125F, -3.25F, 5.0F, 1.0F, 6.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(13, 28).addBox(-2.5F, -2.375F, 4.125F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(41, 14).addBox(-1.5F, -5.625F, -2.75F, 3.0F, 3.0F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(12, 38).addBox(-1.0F, -6.0F, -2.375F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(54, 14).addBox(-1.25F, -3.0F, -1.25F, 2.5F, 3.5F, 2.5F)
                        .texOffs(43, 28).addBox(-1.75F, -0.75F, -1.25F, 3.5F, 1.5F, 3.0F, new CubeDeformation(0.04F)),
                PartPose.offset(0.0F, 16.5F, -4.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(27, 42).addBox(-0.5F, -0.625F, -1.25F, 1.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(42, 42).addBox(-0.5F, 0.05F, -1.025F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.04F, -0.01F, -0.085F)),
                PartPose.offsetAndRotation(0.0F, -4.25F, -2.75F, 0.15F, 0.0F, 0.0F));
        // A cock's ear tufts.
        PartDefinition tufts = head.addOrReplaceChild("tufts", CubeListBuilder.create(),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tufts.addOrReplaceChild(side + "tuft", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 42).addBox(left ? 0.0F : -0.5F, -1.125F, -0.25F, 0.5F, 1.5F, 1.0F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                    PartPose.offsetAndRotation(1.0F * out, -5.25F, 0.0F, 0.45F, 0.0F, 0.0F));
            head.addOrReplaceChild(side + "wattle", CubeListBuilder.create().mirror(left)
                            .texOffs(7, 38).addBox(-0.25F, 0.5F, -0.375F, 0.5F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                            .texOffs(6, 42).addBox(left ? -0.2F : -0.3F, -0.375F, 0.125F, 0.5F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.125F, -0.125F)),
                    PartPose.offset(1.5F * out, -4.75F, -2.25F));
        }
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(0, 33).addBox(-1.25F, -0.5F, -0.5F, 2.5F, 1.0F, 3.5F)
                        .texOffs(36, 38).addBox(-1.0F, -0.375F, 2.625F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, -0.085F)),
                PartPose.offsetAndRotation(0.0F, -5.5F, -1.5F, -0.3F, 0.0F, 0.0F));
        // A vulturine's long striped feathers, over its breast and shoulders.
        head.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(27, 22).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 4.5F, 1.0F)
                        .texOffs(56, 22).addBox(-2.025F, 0.5F, -2.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                        .texOffs(37, 28).addBox(1.025F, 0.5F, -2.0F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.75F, 0.75F, 0.32F, 0.0F, 0.0F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(12, 33).addBox(-1.75F, -1.125F, -0.5F, 3.5F, 2.0F, 2.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 22).addBox(-1.5F, -0.75F, 1.75F, 3.0F, 1.0F, 4.5F)
                        .texOffs(29, 8).addBox(-1.0F, -0.625F, 6.0F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(43, 8).addBox(-0.5F, -0.35F, 10.5F, 1.0F, 0.5F, 5.5F),
                PartPose.offsetAndRotation(0.0F, 17.0F, 4.0F, 0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 14).addBox(left ? -0.25F : -1.25F, -0.125F, 0.0F, 1.5F, 0.5F, 7.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                    PartPose.offsetAndRotation(0.75F * out, 0.1F, 1.5F, 0.05F, 0.16F * out, -0.12F * out));
        }
        // A hen's shorter tail.
        PartDefinition henTail = root.addOrReplaceChild("hen_tail", CubeListBuilder.create()
                        .texOffs(24, 33).addBox(-1.75F, -1.125F, -0.625F, 3.5F, 2.0F, 2.5F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(0, 28).addBox(-1.25F, -0.725F, 1.5F, 2.5F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(44, 38).addBox(-0.75F, -0.4F, 5.25F, 1.5F, 0.5F, 2.5F),
                PartPose.offsetAndRotation(0.0F, 17.0F, 4.0F, 0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            henTail.addOrReplaceChild(side + "hen_tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(25, 28).addBox(left ? -0.375F : -1.125F, -0.125F, 0.0F, 1.5F, 0.5F, 4.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F)),
                    PartPose.offsetAndRotation(0.75F * out, 0.1F, 1.25F, 0.0F, 0.18F * out, -0.12F * out));
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 4.0F)
                            .texOffs(56, 8).addBox(left ? -0.1F : -0.9F, 0.25F, 3.5F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(0, 38).addBox(left ? -0.225F : -0.775F, 0.5F, 5.5F, 1.0F, 1.5F, 2.5F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, 16.25F, -3.5F, -0.08F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(15, 42).addBox(left ? 0.0F : -4.5F, -0.5F, -0.5F, 4.5F, 1.0F, 1.5F, new CubeDeformation(0.04F))
                            .texOffs(22, 38).addBox(left ? 0.0F : -4.5F, -0.25F, 1.0F, 4.5F, 0.5F, 2.5F)
                            .texOffs(37, 22).addBox(left ? 0.0F : -4.5F, 0.0F, 0.0F, 4.5F, 0.0F, 5.0F),
                    PartPose.offset(2.75F * out, 16.5F, -2.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(35, 42).addBox(left ? -0.0125F : -2.4875F, -0.5F, -0.25F, 2.5F, 1.0F, 1.0F, new CubeDeformation(-0.0125F, -0.2F, 0.0F))
                            .texOffs(36, 33).addBox(left ? 0.0F : -4.5F, 0.0F, 0.0F, 4.5F, 0.0F, 4.0F),
                    PartPose.offset(4.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 28).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(11, 42).addBox(-0.5F, 0.5875F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.125F, -0.0375F, -0.125F)),
                    PartPose.offset(1.5F * out, 21.0F, 1.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 38).addBox(-0.25F, 0.0F, -2.1625F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.1375F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 38).addBox(-0.25F, 0.0F, -2.275F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 2.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 42).addBox(-0.25F, 0.0F, -2.1063F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.08F, 0.08F, -0.1138F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(47, 42).addBox(-0.25F, 0.0F, -1.2563F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.1638F)),
                    PartPose.offsetAndRotation(0.0F, 2.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /**
     * A partridge: round and dumpy, its head sunk on its shoulders with no neck to speak of, wings folded high so the barred
     * flanks show below them, and a short rufous tail that droops.
     */
    public static LayerDefinition createPartridgeLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F)
                        .texOffs(22, 0).addBox(-2.0F, -3.0F, -2.625F, 4.0F, 0.5F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(19, 11).addBox(-2.0F, -2.375F, -3.75F, 4.0F, 4.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(40, 11).addBox(-1.5F, -1.625F, -4.375F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(41, 0).addBox(-2.0F, 2.125F, -2.625F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(22, 6).addBox(-2.0F, -2.25F, 2.625F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 19.5F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-1.5F, -3.25F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(15, 17).addBox(-1.0F, -3.75F, -1.625F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(39, 6).addBox(-1.25F, -0.625F, -1.375F, 2.5F, 2.0F, 2.5F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(48, 11).addBox(-1.0F, -3.125F, 0.625F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.04F, -0.085F, -0.085F)),
                PartPose.offset(0.0F, 17.5F, -3.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(59, 0).addBox(-0.5F, -0.6F, -1.125F, 1.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.2F, -0.125F))
                        .texOffs(36, 15).addBox(-0.5F, -0.025F, -0.75F, 1.0F, 0.5F, 1.0F, new CubeDeformation(0.04F, -0.035F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -1.75F, -1.9F, 0.2F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(29, 11).addBox(-1.75F, -0.75F, -0.875F, 3.5F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(24, 17).addBox(-1.25F, -0.625F, 0.75F, 2.5F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 18.5F, 2.8F, -0.35F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 11).addBox(left ? -0.125F : -0.875F, -0.125F, 0.0F, 1.0F, 3.5F, 2.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(32, 6).addBox(left ? -0.225F : -0.775F, 0.25F, 2.0F, 1.0F, 2.5F, 2.5F, new CubeDeformation(-0.185F, 0.04F, 0.04F))
                            .texOffs(54, 11).addBox(left ? -0.1F : -0.4F, 0.5F, 3.375F, 0.5F, 1.5F, 2.5F, new CubeDeformation(-0.1F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(2.5F * out, 17.25F, -2.0F, -0.1F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 17).addBox(left ? -0.125F : -3.375F, -0.5F, -0.5F, 3.5F, 1.0F, 1.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(39, 17).addBox(left ? -0.125F : -3.375F, -0.25F, 1.0F, 3.5F, 0.5F, 2.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(49, 6).addBox(left ? -0.125F : -3.375F, 0.0F, -0.125F, 3.5F, 0.0F, 4.0F, new CubeDeformation(-0.125F, 0.0F, -0.125F)),
                    PartPose.offset(2.25F * out, 17.5F, -1.5F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(29, 15).addBox(left ? -0.2188F : -2.2812F, -0.25F, -0.25F, 2.5F, 0.5F, 1.0F, new CubeDeformation(-0.2188F, -0.025F, 0.0F))
                            .texOffs(0, 17).addBox(left ? -0.125F : -3.875F, 0.0F, -0.125F, 4.0F, 0.0F, 3.5F, new CubeDeformation(-0.125F, 0.0F, -0.125F)),
                    PartPose.offset(3.25F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(33, 17).addBox(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(60, 11).addBox(-0.5F, 0.2125F, -0.5F, 1.0F, 1.5F, 1.0F, new CubeDeformation(-0.125F, -0.1625F, -0.125F)),
                    PartPose.offset(1.2F * out, 22.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 3).addBox(-0.25F, 0.0F, -1.6875F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1125F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 21).addBox(-0.25F, 0.0F, -1.775F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 1.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(5, 21).addBox(-0.25F, 0.0F, -1.6438F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F, 0.08F, -0.0762F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 15).addBox(-0.25F, 0.0F, -0.8938F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.08F, 0.08F, -0.0263F)),
                    PartPose.offsetAndRotation(0.0F, 1.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(T bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /**
     * Poses it standing still, for drawing without a bird (a poult in a Release Pen): {@code cock} shows a pheasant cock's tail
     * and tufts; {@code peck} (0 to 1) dips the head to the ground, and {@code look} turns it, in radians.
     */
    public void poseStill(boolean cock, float peck, float look) {
        root.getAllParts().forEach(ModelPart::resetPose);
        rightLeg.visible = true;
        leftLeg.visible = true;
        wings.fold();
        if (henTail != null) {
            tail.visible = cock;
            henTail.visible = !cock;
        }
        if (tufts != null) {
            tufts.visible = cock;
        }
        head.yRot = look;
        head.xRot = Mth.lerp(peck, 0.0F, 1.3F);
        head.z -= peck;
        head.y += peck;
    }

    @Override
    public void setupAnim(T bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean cock = bird.isMale() && !bird.isBaby();
        if (henTail != null) {
            boolean pheasant = bird instanceof PheasantEntity;
            tail.visible = !pheasant || cock;
            henTail.visible = pheasant && !cock;
        }
        if (tufts != null) {
            tufts.visible = cock;
        }
        float air = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);

        // A quick, jerky stride, the head pushed forward with each step.
        float step = limbSwing * 1.0F;
        float walking = limbSwingAmount * (1.0F - air);
        rightLeg.xRot = Mth.cos(step) * 1.2F * walking;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * walking;
        head.z += Mth.sin(step) * 0.8F * Math.min(1.0F, walking * 2.0F);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // Flushed: wings spread and whirring, legs trailing, the tail spread out behind.
        wings.flap(air, Mth.lerp(partialTick, bird.oFlap, bird.flap));
        rightLeg.xRot += air * 1.4F;
        leftLeg.xRot += air * 1.4F;
        rightLeg.visible = air < 0.6F;
        leftLeg.visible = air < 0.6F;
        tail.xRot += air * 0.15F;
        if (henTail != null) {
            henTail.xRot += air * 0.15F;
        }
        if (bird.isFlushing()) {
            head.xRot -= 0.25F;
        }
        if (bird.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.2F;
        }
    }
}
