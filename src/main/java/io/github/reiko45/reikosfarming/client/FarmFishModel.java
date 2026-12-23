package io.github.reiko45.reikosfarming.client;





import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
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
 * A farmed fish: a body in two halves with the tail fin on the back half, a head, a fin along the back, one under the tail,
 * a pair under the belly and one on each side, all cut to shape with their rays showing. The carp is short, deep and broad;
 * the trout long and slim; the catfish long, with a broad flat head and whiskers; the tilapia deep and narrow, with a spiny
 * fin the length of its back; the koi long, with flowing fins.
 *
 * <p>The usual mob model space: -y up, the bottom at y 24, facing -z. The back half and the tail sweep from side to side as
 * it swims, faster when it's flopping on land, and the side fins paddle.
 */
public class FarmFishModel extends HierarchicalModel<FarmFishEntity> {
    public static final ModelLayerLocation CARP_LAYER = new ModelLayerLocation(ReikosFarming.id("carp"), "main");
    public static final ModelLayerLocation TROUT_LAYER = new ModelLayerLocation(ReikosFarming.id("trout"), "main");
    public static final ModelLayerLocation CATFISH_LAYER = new ModelLayerLocation(ReikosFarming.id("catfish"), "main");
    public static final ModelLayerLocation TILAPIA_LAYER = new ModelLayerLocation(ReikosFarming.id("tilapia"), "main");
    public static final ModelLayerLocation KOI_LAYER = new ModelLayerLocation(ReikosFarming.id("koi"), "main");

    private final ModelPart root;
    private final ModelPart bodyBack;
    private final ModelPart tailFin;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public FarmFishModel(ModelPart root) {
        this.root = root;
        this.bodyBack = root.getChild("body_back");
        this.tailFin = bodyBack.getChild("tail_fin");
        this.rightFin = root.getChild("right_fin");
        this.leftFin = root.getChild("left_fin");
    }

    /** The carp: a deep bronze body 3 wide and 6 tall, a blunt head with thick lips, a long fin along its back. Texture 192x72, three to a unit. */
    public static LayerDefinition createCarpLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bodyFront = parts.addOrReplaceChild("body_front", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -2.6167F, -0.1667F, 3.0F, 5.3333F, 5.3333F, new CubeDeformation(-0.05F, -0.1167F, -0.0667F))
                        .texOffs(27, 0).addBox(-1.8333F, -1.6333F, 0.5F, 3.6667F, 3.6667F, 4.0F, new CubeDeformation(-0.0833F, -0.1333F, 0.0F))
                        .texOffs(10, 11).addBox(-1.0F, -3.15F, 0.2667F, 2.0F, 1.0F, 4.6667F, new CubeDeformation(-0.1F, -0.05F, -0.0333F))
                        .texOffs(33, 11).addBox(-1.0F, 2.2667F, 0.0667F, 2.0F, 0.6667F, 4.6667F, new CubeDeformation(0.0F, -0.0333F, -0.0333F)),
                PartPose.offset(0.0F, 21.0F, -3.0F));
        bodyFront.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(0.0F, -1.7F, -0.2F, 0.0F, 1.9F, 4.6F, SIDE_FACE),
                PartPose.offset(0.0F, -3.0F, 1.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bodyFront.addOrReplaceChild(side + "low_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 11).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 1.4F, 1.5F, SIDE_FACE),
                    PartPose.offsetAndRotation(0.8F * out, 2.5F, 2.4F, 0.35F, 0.0F, -0.45F * out));
        }
        PartDefinition bodyBack = parts.addOrReplaceChild("body_back", CubeListBuilder.create()
                        .texOffs(43, 0).addBox(-1.3333F, -2.2833F, -0.4333F, 2.6667F, 4.6667F, 2.6667F, new CubeDeformation(-0.0833F, -0.0833F, -0.1333F))
                        .texOffs(24, 11).addBox(-1.0F, -1.6167F, 1.7833F, 2.0F, 3.3333F, 2.3333F, new CubeDeformation(-0.1F, -0.1167F, -0.0167F))
                        .texOffs(0, 18).addBox(-1.5F, -1.2333F, -0.2833F, 3.0F, 2.6667F, 1.6667F, new CubeDeformation(-0.0F, 0.0167F, -0.0333F))
                        .texOffs(37, 8).addBox(-0.8333F, -2.6333F, -0.2333F, 1.6667F, 0.6667F, 1.6667F, new CubeDeformation(-0.1333F, -0.0333F, -0.0333F)),
                PartPose.offset(0.0F, 21.0F, 2.0F));
        bodyBack.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(17, 0).addBox(0.0F, -3.0F, -0.5F, 0.0F, 6.0F, 4.4F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 4.0F));
        bodyBack.addOrReplaceChild("belly_fin", CubeListBuilder.create()
                        .texOffs(55, 11).addBox(0.0F, 0.0F, 0.1F, 0.0F, 1.5F, 2.0F, SIDE_FACE),
                PartPose.offset(0.0F, 2.0F, 0.0F));
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-1.3333F, -2.2333F, -1.7F, 2.6667F, 4.6667F, 2.0F, new CubeDeformation(-0.0333F, -0.0333F, 0.0F))
                        .texOffs(10, 18).addBox(-1.5F, 0.15F, -1.0667F, 3.0F, 2.0F, 1.3333F, new CubeDeformation(-0.0F, -0.0F, -0.0167F))
                        .texOffs(47, 11).addBox(-1.1667F, -1.5333F, -2.9333F, 2.3333F, 3.6667F, 1.6667F, new CubeDeformation(-0.1167F, -0.1333F, -0.1333F))
                        .texOffs(19, 18).addBox(-0.8333F, -0.5167F, -3.45F, 1.6667F, 2.3333F, 1.0F, new CubeDeformation(-0.0333F, -0.1167F, -0.05F))
                        .texOffs(44, 8).addBox(-0.6667F, 0.65F, -4.0F, 1.3333F, 1.0F, 1.0F, new CubeDeformation(-0.0667F, -0.05F, -0.1F))
                        .texOffs(49, 8).addBox(-0.75F, 1.2F, -3.6F, 0.0F, 1.0F, 0.7F, SIDE_FACE)
                        .texOffs(51, 8).addBox(0.75F, 1.2F, -3.6F, 0.0F, 1.0F, 0.7F, SIDE_FACE),
                PartPose.offset(0.0F, 21.0F, -3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(27, 8).addBox(left ? 0.0F : -2.2F, 0.0F, 0.0F, 2.2F, 0.0F, 2.2F, FLAT_FACE),
                    PartPose.offsetAndRotation(1.45F * out, 22.8F, -2.0F, 0.0F, 0.0F, 0.7854F * out));
        }
        return LayerDefinition.create(mesh, 64, 24);
    }

    /** The trout: a slim olive body 2 wide and 4 tall, longer than the carp, with a smaller head and a little fatty fin before its tail. Texture 192x72. */
    public static LayerDefinition createTroutLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bodyFront = parts.addOrReplaceChild("body_front", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -1.8333F, -0.1667F, 2.0F, 3.6667F, 6.3333F, new CubeDeformation(0.0F, -0.0333F, -0.0667F))
                        .texOffs(25, 0).addBox(-1.3333F, -1.0167F, 0.3333F, 2.6667F, 2.3333F, 5.3333F, new CubeDeformation(-0.1333F, -0.1167F, -0.0667F))
                        .texOffs(0, 10).addBox(-0.6667F, -2.2333F, 0.2667F, 1.3333F, 0.6667F, 5.6667F, new CubeDeformation(-0.0667F, -0.0333F, -0.0333F))
                        .texOffs(41, 0).addBox(-0.8333F, 1.4667F, 0.0667F, 1.6667F, 0.6667F, 5.6667F, new CubeDeformation(-0.1333F)),
                PartPose.offset(0.0F, 22.0F, -3.0F));
        bodyFront.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(33, 10).addBox(0.0F, -1.7F, 0.0F, 0.0F, 1.8F, 2.6F, SIDE_FACE),
                PartPose.offset(0.0F, -2.0F, 2.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bodyFront.addOrReplaceChild(side + "low_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 17).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.2F, SIDE_FACE),
                    PartPose.offsetAndRotation(0.5F * out, 1.7F, 3.2F, 0.35F, 0.0F, -0.45F * out));
        }
        PartDefinition bodyBack = parts.addOrReplaceChild("body_back", CubeListBuilder.create()
                        .texOffs(14, 10).addBox(-1.0F, -1.6667F, -0.3F, 2.0F, 3.3333F, 3.0F, new CubeDeformation(-0.15F, -0.0667F, 0.0F))
                        .texOffs(24, 10).addBox(-0.6667F, -1.1667F, 2.35F, 1.3333F, 2.3333F, 3.0F, new CubeDeformation(-0.0667F, -0.0667F, -0.05F))
                        .texOffs(48, 10).addBox(-1.0F, -0.95F, -0.2F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.05F, -0.1F, 0.05F)),
                PartPose.offset(0.0F, 22.0F, 3.0F));
        bodyBack.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(17, 0).addBox(0.0F, -2.4F, -0.5F, 0.0F, 4.8F, 3.6F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 5.0F));
        bodyBack.addOrReplaceChild("belly_fin", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(0.0F, -0.1F, 0.6F, 0.0F, 1.3F, 1.9F, SIDE_FACE),
                PartPose.offset(0.0F, 1.5F, 0.0F));
        bodyBack.addOrReplaceChild("small_fin", CubeListBuilder.create()
                        .texOffs(20, 17).addBox(0.0F, -0.8F, 0.0F, 0.0F, 1.0F, 1.1F, SIDE_FACE),
                PartPose.offset(0.0F, -1.3F, 2.6F));
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-1.0F, -1.5F, -1.6F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.05F, 0.0F, -0.1F))
                        .texOffs(4, 17).addBox(-1.1667F, -0.0167F, -1.1167F, 2.3333F, 1.3333F, 1.3333F, new CubeDeformation(-0.0667F, -0.0167F, -0.0167F))
                        .texOffs(56, 10).addBox(-0.8333F, -1.15F, -2.7333F, 1.6667F, 2.0F, 1.6667F, new CubeDeformation(-0.0833F, -0.15F, -0.1333F))
                        .texOffs(12, 17).addBox(-0.6667F, -0.6667F, -3.35F, 1.3333F, 1.3333F, 1.0F, new CubeDeformation(-0.1167F, -0.1167F, -0.05F))
                        .texOffs(39, 10).addBox(-0.6667F, 0.35F, -3.2F, 1.3333F, 1.0F, 3.0F, new CubeDeformation(-0.0667F, -0.15F, -0.1F)),
                PartPose.offset(0.0F, 22.0F, -3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 5).addBox(left ? 0.0F : -1.8F, 0.0F, 0.0F, 1.8F, 0.0F, 1.8F, FLAT_FACE),
                    PartPose.offsetAndRotation(0.95F * out, 23.2F, -2.0F, 0.0F, 0.0F, 0.7854F * out));
        }
        return LayerDefinition.create(mesh, 64, 24);
    }

    /**
     * The catfish: a slate body 3 wide and 4 tall, long and tapering, a broad flat head 4 wide with whiskers out to each side, a
     * small fin on its back and a forked tail. Texture 192x72.
     */
    public static LayerDefinition createCatfishLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bodyFront = parts.addOrReplaceChild("body_front", CubeListBuilder.create()
                        .texOffs(8, 0).addBox(-1.5F, -1.7333F, -0.1667F, 3.0F, 3.6667F, 4.3333F, new CubeDeformation(0.0F, -0.0333F, -0.0667F))
                        .texOffs(0, 9).addBox(-1.3333F, -1.6667F, 3.7833F, 2.6667F, 3.3333F, 2.3333F, new CubeDeformation(-0.0833F, -0.0667F, -0.0167F))
                        .texOffs(46, 0).addBox(-1.0F, -2.1333F, 0.1F, 2.0F, 0.6667F, 5.0F, new CubeDeformation(-0.1F, -0.0333F, -0.1F))
                        .texOffs(18, 9).addBox(-1.8333F, -0.1333F, 0.2333F, 3.6667F, 1.6667F, 3.3333F, new CubeDeformation(-0.1333F, -0.1333F, -0.0667F)),
                PartPose.offset(0.0F, 22.0F, -3.0F));
        bodyFront.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(0.0F, -2.0F, 0.1F, 0.0F, 2.2F, 2.0F, SIDE_FACE),
                PartPose.offset(0.0F, -2.0F, 0.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bodyFront.addOrReplaceChild(side + "low_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 9).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 1.1F, 1.3F, SIDE_FACE),
                    PartPose.offsetAndRotation(0.7F * out, 1.7F, 3.6F, 0.35F, 0.0F, -0.45F * out));
        }
        PartDefinition bodyBack = parts.addOrReplaceChild("body_back", CubeListBuilder.create()
                        .texOffs(23, 0).addBox(-1.1667F, -1.5F, -0.3667F, 2.3333F, 3.0F, 3.3333F, new CubeDeformation(-0.1167F, 0.0F, -0.0667F))
                        .texOffs(35, 0).addBox(-0.8333F, -1.2667F, 2.5667F, 1.6667F, 2.3333F, 3.6667F, new CubeDeformation(-0.1333F, -0.0667F, -0.0333F)),
                PartPose.offset(0.0F, 22.0F, 3.0F));
        bodyBack.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(0.0F, -2.5F, -0.5F, 0.0F, 5.0F, 4.0F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        bodyBack.addOrReplaceChild("belly_fin", CubeListBuilder.create()
                        .texOffs(10, 9).addBox(0.0F, -0.1F, -1.0F, 0.0F, 1.4F, 4.0F, SIDE_FACE),
                PartPose.offset(0.0F, 1.0F, 1.0F));
        bodyBack.addOrReplaceChild("small_fin", CubeListBuilder.create()
                        .texOffs(58, 9).addBox(0.0F, -0.8F, 0.0F, 0.0F, 1.0F, 1.3F, SIDE_FACE),
                PartPose.offset(0.0F, -1.3F, 3.2F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 9).addBox(-2.0F, -1.3333F, -2.0667F, 4.0F, 2.6667F, 2.3333F, new CubeDeformation(-0.1F, -0.0333F, -0.0667F))
                        .texOffs(27, 15).addBox(-1.6667F, -1.6833F, -1.55F, 3.3333F, 0.6667F, 2.0F, new CubeDeformation(-0.0667F, -0.0833F, -0.15F))
                        .texOffs(45, 9).addBox(-1.8333F, -0.95F, -2.9667F, 3.6667F, 2.0F, 1.3333F, new CubeDeformation(-0.1333F, -0.15F, -0.0667F))
                        .texOffs(38, 15).addBox(-1.6667F, 0.15F, -3.3333F, 3.3333F, 1.0F, 1.6667F, new CubeDeformation(-0.1167F, -0.05F, -0.1333F)),
                PartPose.offset(0.0F, 22.5F, -3.0F));
        head.addOrReplaceChild("whiskers", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-4.7F, 0.0F, -0.1F, 9.4F, 0.0F, 3.6F, FLAT_FACE),
                PartPose.offsetAndRotation(0.0F, 0.4F, -3.0F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("chin", CubeListBuilder.create()
                        .texOffs(56, 15).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 1.1F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(0.0F, 1.0F, -2.6F, 0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 15).addBox(left ? 0.0F : -2.0F, 0.0F, 0.0F, 2.0F, 0.0F, 2.0F, FLAT_FACE),
                    PartPose.offsetAndRotation(1.45F * out, 23.3F, -2.0F, 0.0F, 0.0F, 0.7854F * out));
        }
        return LayerDefinition.create(mesh, 64, 24);
    }

    /**
     * The tilapia: a deep, narrow grey-olive body 2 wide and 6 tall, a short head, a spiny fin the length of its back, a fin
     * under the tail and a broad square tail. Texture 192x72.
     */
    public static LayerDefinition createTilapiaLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bodyFront = parts.addOrReplaceChild("body_front", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -2.8333F, -0.1667F, 2.0F, 5.6667F, 5.3333F, new CubeDeformation(0.0F, -0.0333F, -0.0667F))
                        .texOffs(29, 0).addBox(-1.3333F, -1.85F, 0.3333F, 2.6667F, 4.0F, 4.3333F, new CubeDeformation(-0.0833F, -0.15F, -0.0667F))
                        .texOffs(8, 11).addBox(-0.6667F, -3.45F, 0.3667F, 1.3333F, 1.0F, 4.6667F, new CubeDeformation(-0.0167F, -0.15F, -0.1333F))
                        .texOffs(20, 11).addBox(-0.8333F, 2.4667F, 0.2333F, 1.6667F, 0.6667F, 4.3333F, new CubeDeformation(-0.1333F, -0.1333F, -0.0667F)),
                PartPose.offset(0.0F, 21.0F, -2.5F));
        bodyFront.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(15, 0).addBox(0.0F, -1.8F, 0.1F, 0.0F, 2.0F, 6.8F, SIDE_FACE),
                PartPose.offset(0.0F, -3.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bodyFront.addOrReplaceChild(side + "low_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 11).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 1.4F, 1.4F, SIDE_FACE),
                    PartPose.offsetAndRotation(0.5F * out, 2.7F, 1.2F, 0.35F, 0.0F, -0.45F * out));
        }
        PartDefinition bodyBack = parts.addOrReplaceChild("body_back", CubeListBuilder.create()
                        .texOffs(49, 0).addBox(-1.0F, -2.5F, -0.4F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.1F))
                        .texOffs(57, 0).addBox(-0.6667F, -1.5F, 1.2F, 1.3333F, 3.0F, 2.0F, new CubeDeformation(-0.0667F, 0.0F, 0.0F))
                        .texOffs(44, 11).addBox(-1.0F, -1.45F, -0.2F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.05F, -0.0F, 0.05F)),
                PartPose.offset(0.0F, 21.0F, 2.5F));
        bodyBack.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(43, 0).addBox(0.0F, -2.5F, -0.4F, 0.0F, 5.0F, 3.0F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 3.0F));
        bodyBack.addOrReplaceChild("belly_fin", CubeListBuilder.create()
                        .texOffs(32, 11).addBox(0.0F, 0.0F, -0.3F, 0.0F, 1.9F, 3.0F, SIDE_FACE),
                PartPose.offset(0.0F, 2.0F, 0.0F));
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-1.0F, -2.2167F, -1.2333F, 2.0F, 4.3333F, 1.6667F, new CubeDeformation(-0.05F, -0.0167F, -0.1333F))
                        .texOffs(0, 17).addBox(-1.1667F, 0.2167F, -0.8F, 2.3333F, 1.6667F, 1.0F, new CubeDeformation(-0.0667F, -0.0833F, 0.0F))
                        .texOffs(38, 11).addBox(-0.8333F, -1.4667F, -1.9F, 1.6667F, 3.3333F, 1.0F, new CubeDeformation(-0.0333F, -0.0667F, 0.0F))
                        .texOffs(54, 11).addBox(-0.6667F, -0.55F, -2.5F, 1.3333F, 2.0F, 1.0F, new CubeDeformation(-0.0667F, -0.05F, -0.1F))
                        .texOffs(57, 5).addBox(-0.5F, -0.05F, -2.8333F, 1.0F, 1.0F, 0.6667F, new CubeDeformation(0.0F, -0.05F, -0.0333F)),
                PartPose.offset(0.0F, 21.5F, -2.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(15, 9).addBox(left ? 0.0F : -2.0F, 0.0F, 0.0F, 2.0F, 0.0F, 2.0F, FLAT_FACE),
                    PartPose.offsetAndRotation(1.0F * out, 22.3F, -2.0F, 0.0F, 0.0F, 0.7854F * out));
        }
        return LayerDefinition.create(mesh, 64, 24);
    }

    /**
     * The koi: a long body 3 wide and 4 tall in the colours of its variety, a rounded head, a long fin along its back, broad
     * side fins and a long, flowing tail. Texture 192x96.
     */
    public static LayerDefinition createKoiLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition bodyFront = parts.addOrReplaceChild("body_front", CubeListBuilder.create()
                        .texOffs(12, 0).addBox(-1.5F, -1.9F, -0.1667F, 3.0F, 4.0F, 6.3333F, new CubeDeformation(-0.1F, -0.1F, -0.0667F))
                        .texOffs(31, 0).addBox(-1.8333F, -1.1333F, 0.3F, 3.6667F, 2.6667F, 5.0F, new CubeDeformation(-0.1333F, -0.1333F, -0.1F))
                        .texOffs(0, 13).addBox(-1.0F, -2.45F, 0.1667F, 2.0F, 1.0F, 5.6667F, new CubeDeformation(-0.05F, -0.15F, -0.0333F))
                        .texOffs(27, 13).addBox(-1.0F, 1.7167F, 0.1333F, 2.0F, 0.6667F, 5.3333F, new CubeDeformation(0.0F, -0.0833F, -0.0667F)),
                PartPose.offset(0.0F, 21.5F, -3.0F));
        bodyFront.addOrReplaceChild("back_fin", CubeListBuilder.create()
                        .texOffs(49, 0).addBox(0.0F, -2.0F, 0.0F, 0.0F, 2.1F, 5.0F, SIDE_FACE),
                PartPose.offset(0.0F, -2.0F, 1.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            bodyFront.addOrReplaceChild(side + "low_fin", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 0).addBox(left ? 0.0F : 0.0F, 0.0F, 0.0F, 0.0F, 1.5F, 1.8F, SIDE_FACE),
                    PartPose.offsetAndRotation(0.8F * out, 1.9F, 3.0F, 0.35F, 0.0F, -0.45F * out));
        }
        PartDefinition bodyBack = parts.addOrReplaceChild("body_back", CubeListBuilder.create()
                        .texOffs(16, 13).addBox(-1.1667F, -1.6167F, -0.35F, 2.3333F, 3.3333F, 3.0F, new CubeDeformation(-0.0167F, -0.0167F, -0.05F))
                        .texOffs(42, 13).addBox(-0.8333F, -1.3333F, 2.3F, 1.6667F, 2.6667F, 3.0F, new CubeDeformation(-0.0333F, -0.1333F, 0.0F))
                        .texOffs(6, 20).addBox(-1.5F, -0.9F, -0.35F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offset(0.0F, 21.5F, 3.0F));
        bodyBack.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(0.0F, -3.4F, -0.6F, 0.0F, 6.8F, 5.6F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 5.0F));
        bodyBack.addOrReplaceChild("belly_fin", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(0.0F, -0.1F, 0.3F, 0.0F, 1.6F, 2.6F, SIDE_FACE),
                PartPose.offset(0.0F, 1.5F, 0.0F));
        parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(52, 13).addBox(-1.5F, -1.7667F, -1.8F, 3.0F, 3.3333F, 2.0F, new CubeDeformation(-0.05F, 0.0333F, 0.1F))
                        .texOffs(24, 20).addBox(-1.1667F, -2.0833F, -1.3333F, 2.3333F, 0.6667F, 1.6667F, new CubeDeformation(0.0833F, 0.0667F, 0.0167F))
                        .texOffs(43, 8).addBox(-1.5F, 0.0833F, -1.3333F, 3.0F, 1.3333F, 1.6667F, new CubeDeformation(0.15F, 0.1333F, 0.0167F))
                        .texOffs(16, 20).addBox(-1.1667F, -1.3333F, -2.8167F, 2.3333F, 2.6667F, 1.3333F, new CubeDeformation(-0.0667F, -0.1333F, -0.0167F))
                        .texOffs(53, 8).addBox(-0.8333F, -0.6333F, -3.4F, 1.6667F, 1.6667F, 1.0F, new CubeDeformation(-0.0333F, -0.0333F, -0.1F))
                        .texOffs(59, 4).addBox(-0.6667F, 0.0F, -3.85F, 1.3333F, 1.0F, 1.0F, new CubeDeformation(-0.1167F, -0.1F, -0.15F))
                        .texOffs(59, 6).addBox(-0.75F, 0.6F, -3.5F, 0.0F, 0.9F, 0.7F, SIDE_FACE)
                        .texOffs(61, 6).addBox(0.75F, 0.6F, -3.5F, 0.0F, 0.9F, 0.7F, SIDE_FACE),
                PartPose.offset(0.0F, 22.0F, -3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(31, 8).addBox(left ? 0.0F : -2.8F, 0.0F, 0.0F, 2.8F, 0.0F, 2.8F, FLAT_FACE),
                    PartPose.offsetAndRotation(1.45F * out, 23.0F, -2.0F, 0.0F, 0.0F, 0.7854F * out));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FarmFishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float sweep = 1.0F;
        float speed = 1.0F;
        if (!fish.isInWater()) {
            sweep = 1.3F;
            speed = 1.7F;
        }
        bodyBack.yRot = -sweep * 0.3F * Mth.sin(speed * 0.6F * ageInTicks);
        // The fin at the end of its tail trails a little behind the rest.
        tailFin.yRot = -sweep * 0.35F * Mth.sin(speed * 0.6F * ageInTicks - 0.9F);
        float paddle = 0.25F * Mth.sin(0.4F * ageInTicks);
        rightFin.zRot = -Mth.PI / 4.0F - paddle;
        leftFin.zRot = Mth.PI / 4.0F + paddle;
    }
}
