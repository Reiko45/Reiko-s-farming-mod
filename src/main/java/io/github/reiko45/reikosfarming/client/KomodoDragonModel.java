package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.KomodoDragonEntity;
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
 * A Komodo dragon: the biggest lizard there is, heavy and grey, with loose skin round its neck, a long flat head, a yellow forked
 * tongue always tasting the air, bowed legs with hooked claws and a great thick tail. It swings along with its head low, lies flat in
 * the sun, and blows its throat up and gapes at anything that comes too near. Texture 256x128.
 */
public class KomodoDragonModel extends HierarchicalModel<KomodoDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("komodo_dragon"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart throat;
    private final ModelPart tongue;
    private final ModelPart tail;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart tail4;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontUpper;
    private final ModelPart rightFrontLower;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontUpper;
    private final ModelPart leftFrontLower;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindUpper;
    private final ModelPart rightHindLower;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindUpper;
    private final ModelPart leftHindLower;

    public KomodoDragonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.throat = jaw.getChild("throat");
        this.tongue = head.getChild("tongue");
        this.tail = body.getChild("tail");
        this.tail1 = tail.getChild("tail1");
        this.tail2 = tail1.getChild("tail2");
        this.tail3 = tail2.getChild("tail3");
        this.tail4 = tail3.getChild("tail4");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.rightFrontUpper = rightFrontLeg.getChild("right_front_upper");
        this.rightFrontLower = rightFrontUpper.getChild("right_front_lower");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.leftFrontUpper = leftFrontLeg.getChild("left_front_upper");
        this.leftFrontLower = leftFrontUpper.getChild("left_front_lower");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.rightHindUpper = rightHindLeg.getChild("right_hind_upper");
        this.rightHindLower = rightHindUpper.getChild("right_hind_lower");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.leftHindUpper = leftHindLeg.getChild("left_hind_upper");
        this.leftHindLower = leftHindUpper.getChild("left_hind_lower");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A great barrel of a lizard, loose skin hanging in folds.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(182, 0).addBox(-6.0F, -5.0F, -12.3F, 12.0F, 10.0F, 13.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(66, 0).addBox(-6.5F, -5.4F, -0.6F, 13.0F, 11.0F, 14.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(0, 0).addBox(-4.5F, -6.2F, -11.4F, 9.0F, 2.0F, 24.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(120, 0).addBox(-5.0F, 4.5F, -10.0F, 10.0F, 2.0F, 21.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(176, 46).addBox(-6.0F, -4.0F, -7.6F, 12.0F, 9.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 63).addBox(-7.0F, -3.4F, 3.4F, 14.0F, 8.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 14.2F, 0.0F));
        // Folds of skin round its neck, and a long, flat head.
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(136, 26).addBox(-4.0F, -3.9F, -8.4F, 8.0F, 8.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(72, 26).addBox(-3.0F, -4.35F, -8.2F, 6.0F, 9.0F, 10.0F, new CubeDeformation(-0.05F, 0.0F, -0.15F))
                        .texOffs(34, 63).addBox(-4.0F, -3.3F, -3.2F, 8.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(212, 63).addBox(-4.0F, -3.3F, -7.0F, 8.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -11.0F, -0.34F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(144, 46).addBox(-4.0F, -3.2F, -7.0F, 8.0F, 5.0F, 8.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(160, 63).addBox(-3.5F, -3.95F, -6.3F, 7.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.35F, -0.3F))
                        .texOffs(206, 46).addBox(-3.5F, -2.4F, -14.4F, 7.0F, 4.0F, 8.0F, new CubeDeformation(-0.35F, 0.05F, -0.35F))
                        .texOffs(188, 63).addBox(-2.5F, -3.35F, -13.4F, 5.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(18, 74).addBox(-3.0F, -2.1F, -15.3F, 6.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(252, 16).addBox(-3.05F, 1.25F, -14.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(252, 18).addBox(2.05F, 1.25F, -14.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(252, 20).addBox(-3.03F, 1.25F, -13.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(120, 23).addBox(2.03F, 1.25F, -13.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(124, 23).addBox(-3.01F, 1.25F, -11.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(128, 23).addBox(2.01F, 1.25F, -11.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(132, 23).addBox(-2.99F, 1.25F, -10.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(136, 23).addBox(1.99F, 1.25F, -10.65F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(140, 23).addBox(-2.97F, 1.25F, -9.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(144, 23).addBox(1.97F, 1.25F, -9.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(148, 23).addBox(-2.95F, 1.25F, -8.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(152, 23).addBox(1.95F, 1.25F, -8.15F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -8.6F, 0.32F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(250, 63).addBox(-0.5F, -1.0F, -1.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F))
                            .texOffs(50, 74).addBox(left ? -1.1F : -0.9F, -1.725F, -2.3F, 2.0F, 1.0F, 5.0F, new CubeDeformation(-0.0F, 0.025F, -0.35F)),
                    PartPose.offset(3.4F * out, -1.9F, -4.6F));
        }
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(74, 63).addBox(-3.5F, -0.0F, -7.3F, 7.0F, 2.0F, 8.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F))
                        .texOffs(104, 63).addBox(-3.0F, -0.15F, -14.6F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.1F, -0.15F, -0.1F)),
                PartPose.offset(0.0F, 1.5F, 0.2F));
        // It blows its throat up and hisses before it does anything worse.
        jaw.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(132, 63).addBox(-3.0F, -0.15F, -2.0F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.15F, 0.0F)),
                PartPose.offset(0.0F, 1.4F, -4.4F));
        // A yellow forked tongue as long as its head: it smells with it.
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(164, 74).addBox(-0.75F, 0.0F, -5.0F, 1.5F, 0.0F, 5.0F, FLAT_FACE)
                        .texOffs(178, 74).addBox(-1.5F, 0.0F, -9.0F, 3.0F, 0.0F, 4.0F, FLAT_FACE),
                PartPose.offset(0.0F, 1.4F, -14.4F));
        // A tail as long as the rest of it, and as strong.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(34, 26).addBox(-4.0F, -4.0F, -0.8F, 8.0F, 8.0F, 11.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(0, 26).addBox(-3.0F, -4.5F, -0.85F, 6.0F, 9.0F, 11.0F, new CubeDeformation(-0.1F, -0.25F, -0.35F))
                        .texOffs(236, 40).addBox(-2.02F, -4.9F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(242, 40).addBox(1.02F, -4.9F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(248, 40).addBox(-2.02F, -4.9F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(232, 69).addBox(1.02F, -4.9F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(238, 69).addBox(-2.02F, -4.9F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(244, 69).addBox(1.02F, -4.9F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(250, 69).addBox(-2.02F, -4.9F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(192, 74).addBox(1.02F, -4.9F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, 12.6F, -0.2F, 0.0F, 0.0F));
        PartDefinition tail1 = tail.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(202, 26).addBox(-3.0F, -3.0F, -0.8F, 6.0F, 6.0F, 11.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(104, 26).addBox(-2.5F, -4.0F, -0.85F, 5.0F, 8.0F, 11.0F, new CubeDeformation(-0.4F, -0.45F, -0.35F))
                        .texOffs(198, 74).addBox(-1.7F, -4.2F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(204, 74).addBox(0.7F, -4.2F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(210, 74).addBox(-1.7F, -4.2F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(216, 74).addBox(0.7F, -4.2F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(222, 74).addBox(-1.7F, -4.2F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(228, 74).addBox(0.7F, -4.2F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(234, 74).addBox(-1.7F, -4.2F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(240, 74).addBox(0.7F, -4.2F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 9.6F, -0.06F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-2.5F, -2.5F, -0.8F, 5.0F, 5.0F, 12.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(172, 26).addBox(-1.5F, -3.0F, -0.85F, 3.0F, 6.0F, 12.0F, new CubeDeformation(-0.2F, -0.15F, -0.35F))
                        .texOffs(246, 74).addBox(-1.38F, -3.5F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(0, 80).addBox(0.38F, -3.5F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(6, 80).addBox(-1.38F, -3.5F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(12, 80).addBox(0.38F, -3.5F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(18, 80).addBox(-1.38F, -3.5F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(24, 80).addBox(0.38F, -3.5F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(30, 80).addBox(-1.38F, -3.5F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(36, 80).addBox(0.38F, -3.5F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 9.6F, 0.06F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(62, 46).addBox(-1.5F, -2.0F, -0.8F, 3.0F, 4.0F, 12.0F, new CubeDeformation(0.0F, -0.35F, -0.2F))
                        .texOffs(34, 46).addBox(-1.0F, -2.5F, -0.85F, 2.0F, 5.0F, 12.0F, new CubeDeformation(-0.4F, -0.3F, -0.35F))
                        .texOffs(42, 80).addBox(-1.1F, -2.85F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(48, 80).addBox(0.1F, -2.85F, 0.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(54, 80).addBox(-1.1F, -2.85F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(60, 80).addBox(0.1F, -2.85F, 2.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(66, 80).addBox(-1.1F, -2.85F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(72, 80).addBox(0.1F, -2.85F, 5.25F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(78, 80).addBox(-1.1F, -2.85F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F))
                        .texOffs(84, 80).addBox(0.1F, -2.85F, 7.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 10.6F, 0.1F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(92, 46).addBox(-1.0F, -1.5F, -0.8F, 2.0F, 3.0F, 12.0F, new CubeDeformation(-0.1F, -0.45F, -0.2F))
                        .texOffs(232, 0).addBox(0.0F, -2.0F, -0.85F, 0.0F, 4.0F, 12.0F, new CubeDeformation(0.0F, -0.4F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 10.6F, 0.08F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Bowed legs with long, hooked claws.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(5.0F * out, 0.4F, -8.2F));
            PartDefinition frontUpper = frontLeg.addOrReplaceChild(side + "front_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(236, 26).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3F, -0.2F * out, -0.85F * out));
            PartDefinition frontLower = frontUpper.addOrReplaceChild(side + "front_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(236, 46).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                            .texOffs(34, 74).addBox(-2.0F, 2.4F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 5.6F, 0.0F, -0.55F, 0.0F, 0.75F * out));
            frontLower.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(232, 63).addBox(-2.5F, -0.65F, -1.2F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.15F, -0.2F))
                            .texOffs(64, 74).addBox(left ? 1.59F : -2.59F, -0.355F, -2.91F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.04F, -0.475F, -0.3F))
                            .texOffs(74, 74).addBox(left ? 0.54F : -1.54F, -0.34F, -3.46F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.25F))
                            .texOffs(84, 74).addBox(left ? -0.51F : -0.49F, -0.325F, -3.79F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.25F))
                            .texOffs(94, 74).addBox(left ? -1.56F : 0.56F, -0.31F, -3.24F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.25F))
                            .texOffs(104, 74).addBox(left ? -2.61F : 1.61F, -0.295F, -2.69F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.04F, -0.475F, -0.3F))
                            .texOffs(90, 80).addBox(left ? 1.575F : -2.575F, 0.225F, -4.31F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(96, 80).addBox(left ? 0.525F : -1.525F, 0.225F, -4.86F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(102, 80).addBox(left ? -0.525F : -0.475F, 0.225F, -5.19F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(108, 80).addBox(left ? -1.575F : 0.575F, 0.225F, -4.64F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(114, 80).addBox(left ? -2.625F : 1.625F, 0.225F, -4.09F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 5.2F, -0.2F, 0.5F, -0.125F * out, 0.022F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left),
                    PartPose.offset(5.0F * out, 0.4F, 9.0F));
            PartDefinition hindUpper = hindLeg.addOrReplaceChild(side + "hind_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 46).addBox(-3.0F, -2.4F, -3.0F, 6.0F, 9.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.55F, 0.0F, -0.92F * out));
            PartDefinition hindLower = hindUpper.addOrReplaceChild(side + "hind_lower", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 63).addBox(-2.0F, -0.9F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                            .texOffs(232, 16).addBox(-2.5F, 2.6F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.8F, 0.0F, 0.8F * out));
            hindLower.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 74).addBox(-2.5F, -0.65F, -1.2F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.15F, -0.2F))
                            .texOffs(114, 74).addBox(left ? 1.59F : -2.59F, -0.355F, -3.138F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.04F, -0.475F, -0.096F))
                            .texOffs(124, 74).addBox(left ? 0.54F : -1.54F, -0.34F, -3.688F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.046F))
                            .texOffs(134, 74).addBox(left ? -0.51F : -0.49F, -0.325F, -4.018F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.046F))
                            .texOffs(144, 74).addBox(left ? -1.56F : 0.56F, -0.31F, -3.468F, 1.0F, 2.0F, 4.0F, new CubeDeformation(0.01F, -0.425F, -0.046F))
                            .texOffs(154, 74).addBox(left ? -2.61F : 1.61F, -0.295F, -2.918F, 1.0F, 2.0F, 4.0F, new CubeDeformation(-0.04F, -0.475F, -0.096F))
                            .texOffs(120, 80).addBox(left ? 1.575F : -2.575F, 0.225F, -4.934F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(126, 80).addBox(left ? 0.525F : -1.525F, 0.225F, -5.484F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(132, 80).addBox(left ? -0.525F : -0.475F, 0.225F, -5.814F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(138, 80).addBox(left ? -1.575F : 0.575F, 0.225F, -5.264F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F))
                            .texOffs(144, 80).addBox(left ? -2.625F : 1.625F, 0.225F, -4.714F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.075F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 5.3F, -0.2F, -0.621F, -0.695F * out, 0.637F * out));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(KomodoDragonEntity dragon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.2F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - dragon.tickCount;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float amount = Math.min(1.0F, limbSwingAmount * 1.8F);
        if (dragon.isInWater()) {
            LizardPoses.tuckBack(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg);
            LizardPoses.wave(ageInTicks * 0.3F, 0.26F, tail, tail1, tail2, tail3, tail4);
        } else {
            LizardPoses.crawl(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, body, limbSwing * 0.9F, amount);
            LizardPoses.wave(limbSwing * 0.9F, 0.14F * amount, tail, tail1, tail2, tail3, tail4);
            tail.yRot += Mth.sin(ageInTicks * 0.025F) * 0.05F;
            neck.yRot -= Mth.sin(limbSwing * 0.9F) * 0.18F * amount;
        }
        float rest = dragon.getRest(partialTick);
        if (rest > 0.0F) {
            body.y += 4.3F * rest;
            neck.xRot += 0.32F * rest;
            head.xRot -= 0.25F * rest;
            tail.xRot += 0.13F * rest;
            LizardPoses.flatten(rest, rightFrontUpper, leftFrontUpper, rightFrontLower, leftFrontLower, 0.55F, 0.25F);
            LizardPoses.flatten(rest, rightHindUpper, leftHindUpper, rightHindLower, leftHindLower, 0.42F, 0.0F);
            LizardPoses.curve(0.2F * rest, tail, tail1, tail2, tail3);
        }
        // In and out, every couple of seconds.
        float flick = (ageInTicks + dragon.getId() * 7) % 46.0F;
        tongue.visible = flick < 12.0F;
        tongue.zScale = tongue.visible ? 0.3F + 0.7F * Mth.sin(flick / 12.0F * Mth.PI) : 1.0F;
        tongue.xRot = Mth.sin(ageInTicks * 1.4F) * 0.16F;

        float swell = dragon.getThroat(partialTick);
        throat.xScale = 1.0F + 0.35F * swell;
        throat.yScale = 1.0F + 1.2F * swell;
        float bite = Math.max(dragon.getBite(partialTick), swell * (0.55F + Mth.sin(ageInTicks * 0.3F) * 0.1F));
        jaw.xRot += 0.55F * bite;
        head.xRot -= 0.42F * bite;
        neck.xRot += 0.05F * bite;
        neck.z -= 2.0F * dragon.getBite(partialTick);
    }
}
