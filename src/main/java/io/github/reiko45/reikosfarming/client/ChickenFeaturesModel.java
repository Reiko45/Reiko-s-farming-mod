package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import com.google.common.collect.ImmutableList;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.AgeableListModel;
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
import net.minecraft.world.entity.animal.Chicken;

/**
 * What makes a chicken of a breed more than a box on legs, drawn over the vanilla chicken: a comb, wattles and a hooked beak, a hackle of
 * neck feathers, a rounded body, a cocked tail, legs with toes, and wings folded along its sides that open when it flaps ({@link
 * BirdWings}). It poses itself as vanilla's does, its head and body at the same pivots and a chick drawn the same way; the vanilla one's
 * own beak, wings and legs are left clear in the breeds' skins. Every breed has all the parts: what a breed hasn't got (only an Orpington
 * is so deep in fluff, only a Marans has feathered feet) is left clear in its texture, {@code
 * textures/entity/breed/<breed>_features.png}. A chick has no comb, hackle or tail yet, and its down in {@code
 * <breed>_chick_features.png}.
 *
 * <p>The texture is 128x128, two texels to a pixel, as the breeds' skins are.
 */
public class ChickenFeaturesModel extends AgeableListModel<Chicken> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("chicken_features"), "main");
    /** What a chick hasn't grown yet, on its head. */
    private static final String[] GROWN_UP = {"comb", "pea_comb", "right_wattle", "left_wattle", "right_lobe", "left_lobe", "right_ear_tuft",
            "left_ear_tuft", "hackle"};

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart fluff;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public ChickenFeaturesModel(ModelPart root) {
        // As vanilla's chicken model: a chick's head drawn full size and lower, its body half size.
        super(RenderType::entityCutout, false, 5.0F, 2.0F, 2.0F, 2.0F, 24.0F);
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.fluff = root.getChild("body").getChild("fluff");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(34, 33).addBox(-1.5F, -6.35F, -1.725F, 3.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 15.0F, -4.0F));
        // A single comb.
        head.addOrReplaceChild("comb", CubeListBuilder.create()
                        .texOffs(35, 27).addBox(-0.5F, -1.125F, -1.5F, 1.0F, 1.5F, 3.5F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(42, 38).addBox(-0.25F, -2.125F, -1.625F, 0.5F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(21, 38).addBox(-0.25F, -2.625F, -0.625F, 0.5F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(45, 38).addBox(-0.25F, -2.25F, 0.375F, 0.5F, 1.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(16, 33).addBox(-0.25F, -1.875F, 1.375F, 0.5F, 2.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, -6.0F, -1.0F));
        // An Araucana's small pea comb, and the tufts at its ears.
        head.addOrReplaceChild("pea_comb", CubeListBuilder.create()
                        .texOffs(45, 33).addBox(-0.75F, -0.625F, -1.25F, 1.5F, 1.0F, 2.0F, new CubeDeformation(0.08F, -0.045F, 0.08F))
                        .texOffs(60, 17).addBox(-0.25F, -0.75F, -1.0F, 0.5F, 0.5F, 1.5F),
                PartPose.offset(0.0F, -6.0F, -1.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "wattle", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 38).addBox(left ? -0.375F : -0.625F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(12, 38).addBox(left ? -0.3F : -0.7F, 0.375F, -0.875F, 1.0F, 1.5F, 1.5F, new CubeDeformation(-0.16F, -0.085F, -0.085F)),
                    PartPose.offsetAndRotation(0.75F * out, -2.75F, -2.25F, 0.05F, 0.0F, -0.08F * out));
            head.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 41).addBox(left ? -0.15F : -0.35F, 0.0F, -0.5F, 0.5F, 1.0F, 1.0F),
                    PartPose.offset(2.0F * out, -3.5F, -0.25F));
            head.addOrReplaceChild(side + "ear_tuft", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 38).addBox(left ? -0.125F : -1.375F, -0.375F, -0.25F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(60, 38).addBox(left ? 1.0F : -2.0F, -0.875F, -0.125F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                    PartPose.offsetAndRotation(2.0F * out, -4.0F, 0.0F, 0.0F, -0.35F * out, -0.25F * out));
        }
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(36, 38).addBox(-0.75F, -0.5F, -1.125F, 1.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(5, 41).addBox(-0.5F, -0.475F, -1.85F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 41).addBox(-0.5F, 0.3F, -1.35F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, -2.0F, 0.14F, 0.0F, 0.0F));
        head.addOrReplaceChild("hackle", CubeListBuilder.create()
                        .texOffs(23, 12).addBox(-2.25F, -2.625F, -2.375F, 4.5F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(40, 12).addBox(-2.75F, -0.75F, -2.5F, 5.5F, 2.0F, 4.5F, new CubeDeformation(-0.15F, 0.0F, 0.0F))
                        .texOffs(46, 8).addBox(-1.75F, -5.25F, 0.625F, 3.5F, 3.0F, 1.0F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(29, 0).addBox(-2.5F, -3.625F, -2.875F, 5.0F, 1.0F, 7.0F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(51, 20).addBox(-2.5F, -2.75F, -4.75F, 5.0F, 5.0F, 1.0F)
                        .texOffs(0, 33).addBox(-2.0F, -1.875F, -5.375F, 4.0F, 3.5F, 1.0F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(0, 12).addBox(-2.5F, 2.625F, -3.375F, 5.0F, 1.0F, 6.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        // An Orpington's deep fluff.
        body.addOrReplaceChild("fluff", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -1.0F, -3.25F, 7.0F, 4.5F, 7.5F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                        .texOffs(0, 20).addBox(-2.75F, -2.5F, 3.5F, 5.5F, 5.0F, 1.5F),
                PartPose.ZERO);
        root.addOrReplaceChild("saddle", CubeListBuilder.create()
                        .texOffs(14, 20).addBox(-2.5F, -3.375F, 3.125F, 5.0F, 5.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(44, 27).addBox(-1.75F, -0.875F, -0.25F, 3.5F, 2.5F, 2.0F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offset(0.0F, 13.5F, 3.25F));
        tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                        .texOffs(37, 20).addBox(-1.0F, -0.75F, 0.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(9, 41).addBox(-0.5F, -0.625F, 4.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, 0.75F, 0.75F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(27, 20).addBox(left ? 0.25F : -0.75F, -1.5F, 0.0F, 0.5F, 2.0F, 4.5F),
                    PartPose.offsetAndRotation(0.75F * out, 0.75F, 0.5F, 0.55F, 0.12F * out, -0.35F * out));
            tail.addOrReplaceChild(side + "tail_out", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 27).addBox(left ? 0.0F : -0.5F, -1.125F, 0.0F, 0.5F, 2.0F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                    PartPose.offsetAndRotation(1.25F * out, 1.0F, 0.25F, 0.35F, 0.2F * out, -0.45F * out));
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(53, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 3.5F)
                            .texOffs(0, 27).addBox(left ? -0.1F : -0.9F, 0.25F, 3.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(55, 8).addBox(left ? -0.225F : -0.775F, 0.5F, 4.875F, 1.0F, 1.5F, 2.5F, new CubeDeformation(-0.225F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(3.0F * out, 13.0F, -3.25F, -0.1F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 38).addBox(left ? -0.125F : -4.375F, -0.5F, -0.5F, 4.5F, 1.0F, 1.5F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(20, 33).addBox(left ? -0.125F : -4.375F, -0.25F, 1.0F, 4.5F, 0.5F, 2.5F, new CubeDeformation(-0.085F, 0.04F, 0.04F))
                            .texOffs(16, 27).addBox(left ? -0.125F : -4.375F, 0.0F, -0.125F, 4.5F, 0.0F, 5.0F, new CubeDeformation(-0.125F, 0.0F, -0.125F)),
                    PartPose.offset(2.75F * out, 13.25F, -2.5F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 38).addBox(left ? -0.0125F : -2.4875F, -0.5F, -0.25F, 2.5F, 1.0F, 1.0F, new CubeDeformation(-0.0125F, -0.2F, 0.0F))
                            .texOffs(29, 8).addBox(left ? 0.0F : -4.5F, 0.0F, 0.0F, 4.5F, 0.0F, 4.0F),
                    PartPose.offset(4.25F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 27).addBox(-1.0F, -1.0F, -1.25F, 2.0F, 2.0F, 2.5F, new CubeDeformation(0.04F))
                            .texOffs(60, 12).addBox(-0.5F, 0.65F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.125F, -0.1F, -0.125F)),
                    PartPose.offset(1.5F * out, 19.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 33).addBox(-0.25F, 0.0F, -2.1625F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.1375F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 33).addBox(-0.25F, 0.0F, -2.275F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 4.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 38).addBox(-0.25F, 0.0F, -2.1063F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.08F, 0.08F, -0.1138F)),
                    PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(13, 41).addBox(-0.25F, 0.0F, -1.2563F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.1638F)),
                    PartPose.offsetAndRotation(0.0F, 4.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
            // Feathers down its shanks, for a breed that has them.
            leg.addOrReplaceChild(side + "booted", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 33).addBox(-0.75F, 1.0F, -0.75F, 1.5F, 3.0F, 1.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                            .texOffs(6, 38).addBox(left ? -0.1F : -0.9F, 3.8F, -1.5F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected Iterable<ModelPart> headParts() {
        return ImmutableList.of(head);
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(root.getChild("body"), root.getChild("saddle"), tail, root.getChild("right_wing"), root.getChild("left_wing"),
                root.getChild("right_open_wing"), root.getChild("left_open_wing"), rightLeg, leftLeg);
    }

    @Override
    public void prepareMobModel(Chicken chicken, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(Chicken chicken, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        for (String part : GROWN_UP) {
            head.getChild(part).visible = !young;
        }
        tail.visible = !young;
        fluff.visible = !young;
        // As vanilla's chicken turns its head and walks.
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + Mth.PI) * 1.4F * limbSwingAmount;
        wings.flap(Mth.lerp(partialTick, chicken.oFlapSpeed, chicken.flapSpeed), Mth.lerp(partialTick, chicken.oFlap, chicken.flap));
    }
}
