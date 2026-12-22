package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.StickInsectEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A stick insect: a twig with six thin legs and two feelers. A leaf insect has a leaf for a body, veins, nibbles and all, and a spectre is
 * covered in thorns, with its tail curled over its back like a scorpion's. It sways as if there were a breeze, and drawn up it's just a
 * stick. Texture 128x64.
 */
public class StickInsectModel extends HierarchicalModel<StickInsectEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("stick_insect"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;
    /** The same for one lying flat (in a model, down is up). */
    private static final Set<Direction> TOP_ONLY = Set.of(Direction.DOWN);

    /** Its legs from the front to the back, first the right ones and then the left: hip, thigh, shin and foot. */
    private final ModelPart[][] legs = new ModelPart[6][4];
    /** The lobes along them. */
    private final ModelPart[] flaps = new ModelPart[12];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart rightFeeler;
    private final ModelPart leftFeeler;
    private final ModelPart stickTail;
    private final ModelPart leafTail;
    private final ModelPart curlTail;
    private final ModelPart thorns;

    public StickInsectModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.rightFeeler = chest.getChild("head").getChild("right_feeler");
        this.leftFeeler = chest.getChild("head").getChild("left_feeler");
        this.stickTail = body.getChild("stick_tail");
        this.leafTail = body.getChild("leaf_tail");
        this.curlTail = body.getChild("curl_tail");
        this.thorns = body.getChild("thorns");
        for (int i = 0; i < legs.length; i++) {
            String side = i < 3 ? "right_" : "left_";
            int leg = i % 3 + 1;
            legs[i][0] = chest.getChild(side + "leg_" + leg);
            legs[i][1] = legs[i][0].getChild(side + "thigh_" + leg);
            legs[i][2] = legs[i][1].getChild(side + "shin_" + leg);
            legs[i][3] = legs[i][2].getChild(side + "foot_" + leg);
            flaps[i * 2] = legs[i][1].getChild(side + "thigh_flap_" + leg);
            flaps[i * 2 + 1] = legs[i][2].getChild(side + "shin_flap_" + leg);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 17.6F, 0.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(116, 0).addBox(-1.0F, -1.0F, -7.4F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.25F, -0.25F, 0.0F))
                        .texOffs(0, 16).addBox(-1.0F, -1.0F, -3.8F, 2.0F, 2.0F, 8.0F, new CubeDeformation(-0.35F, -0.35F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(12, 26).addBox(-1.0F, -1.05F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -7.4F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 12).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F)),
                    PartPose.offset(0.9F * out, -0.3F, -1.7F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 16).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.5F * out, -0.6F, -2.5F, -0.2F, -0.28F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg1 = chest.addOrReplaceChild(side + "leg_1", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.5F * out, 0.3F, -6.2F, 0.0F, 1.15F * out, 0.0F));
            PartDefinition thigh1 = leg1.addOrReplaceChild(side + "thigh_1", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 14).addBox(left ? -0.6F : -7.4F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.45F * out));
            // Leafy lobes along the legs of the two that look like leaves.
            thigh1.addOrReplaceChild(side + "thigh_flap_1", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 26).addBox(left ? 0.2F : -5.2F, 0.0F, -2.0F, 5.0F, 0.0F, 4.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            PartDefinition shin1 = thigh1.addOrReplaceChild(side + "shin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 14).addBox(left ? -0.6F : -7.4F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(6.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F * out));
            shin1.addOrReplaceChild(side + "shin_flap_1", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 26).addBox(left ? 0.2F : -4.2F, 0.0F, -1.5F, 4.0F, 0.0F, 3.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            shin1.addOrReplaceChild(side + "foot_1", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 12).addBox(left ? -0.5F : -2.5F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(6.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg2 = chest.addOrReplaceChild(side + "leg_2", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.5F * out, 0.3F, -2.6F, 0.0F, 0.25F * out, 0.0F));
            PartDefinition thigh2 = leg2.addOrReplaceChild(side + "thigh_2", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 14).addBox(left ? -0.61F : -6.39F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.44F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6F * out));
            thigh2.addOrReplaceChild(side + "thigh_flap_2", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 26).addBox(left ? -0.205F : -4.795F, 0.0F, -2.0F, 5.0F, 0.0F, 4.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            PartDefinition shin2 = thigh2.addOrReplaceChild(side + "shin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 14).addBox(left ? -0.61F : -6.39F, -0.5F, -0.5F, 7.0F, 1.0F, 1.0F, new CubeDeformation(-0.44F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(5.78F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F * out));
            shin2.addOrReplaceChild(side + "shin_flap_2", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 26).addBox(left ? -0.13F : -3.87F, 0.0F, -1.5F, 4.0F, 0.0F, 3.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            shin2.addOrReplaceChild(side + "foot_2", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 12).addBox(left ? -0.5F : -2.5F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(5.78F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg3 = chest.addOrReplaceChild(side + "leg_3", CubeListBuilder.create().mirror(left),
                    PartPose.offsetAndRotation(0.5F * out, 0.3F, 3.2F, 0.0F, -0.75F * out, 0.0F));
            PartDefinition thigh3 = leg3.addOrReplaceChild(side + "thigh_3", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 14).addBox(left ? -0.6F : -7.4F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6F * out));
            thigh3.addOrReplaceChild(side + "thigh_flap_3", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 26).addBox(left ? 0.2F : -5.2F, 0.0F, -2.0F, 5.0F, 0.0F, 4.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            PartDefinition shin3 = thigh3.addOrReplaceChild(side + "shin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 14).addBox(left ? -0.6F : -7.4F, -0.5F, -0.5F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(6.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F * out));
            shin3.addOrReplaceChild(side + "shin_flap_3", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 26).addBox(left ? 0.2F : -4.2F, 0.0F, -1.5F, 4.0F, 0.0F, 3.0F, TOP_ONLY),
                    PartPose.offset(1.0F * out, 0.0F, 0.0F));
            shin3.addOrReplaceChild(side + "foot_3", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 12).addBox(left ? -0.5F : -2.5F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F)),
                    PartPose.offsetAndRotation(6.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F * out));
        }
        // What comes after its last pair of legs is a twig, or a leaf, or a dead leaf curled up over its back: only one of these is drawn.
        PartDefinition stickTail = body.addOrReplaceChild("stick_tail", CubeListBuilder.create()
                        .texOffs(50, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.8F, -0.05F, 0.0F, 0.0F));
        stickTail.addOrReplaceChild("stick_tip", CubeListBuilder.create()
                        .texOffs(68, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                        .texOffs(86, 26).addBox(-0.5F, -0.45F, 5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.8F, 0.1F, 0.0F, 0.0F));
        PartDefinition leafTail = body.addOrReplaceChild("leaf_tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -0.55F, -0.8F, 14.0F, 0.0F, 16.0F, TOP_ONLY)
                        .texOffs(60, 0).addBox(-1.0F, -1.1F, 0.0F, 2.0F, 2.0F, 12.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.2F, -0.03F, 0.0F, 0.0F));
        leafTail.addOrReplaceChild("shoulder", CubeListBuilder.create()
                        .texOffs(20, 16).addBox(-3.0F, -0.8F, -6.9F, 6.0F, 0.0F, 9.0F, TOP_ONLY),
                PartPose.offset(0.0F, 0.0F, -2.2F));
        PartDefinition curlTail = body.addOrReplaceChild("curl_tail", CubeListBuilder.create()
                        .texOffs(114, 16).addBox(-1.5F, -1.5F, -0.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(92, 26).addBox(-2.4F, -0.7F, 1.16F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.4F, -0.7F, 1.16F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(96, 26).addBox(-0.5F, -2.1F, 1.16F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.6F, 0.35F, 0.0F, 0.0F));
        PartDefinition curl2 = curlTail.addOrReplaceChild("curl_2", CubeListBuilder.create()
                        .texOffs(84, 16).addBox(-2.0F, -1.5F, -0.4F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F))
                        .texOffs(92, 26).addBox(-2.6F, -0.7F, 1.08F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.6F, -0.7F, 1.08F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(96, 26).addBox(-0.5F, -2.2F, 1.08F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.2F, 0.7F, 0.0F, 0.0F));
        PartDefinition curl3 = curl2.addOrReplaceChild("curl_3", CubeListBuilder.create()
                        .texOffs(116, 6).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(92, 26).addBox(-2.4F, -0.7F, 1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.4F, -0.7F, 1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(96, 26).addBox(-0.5F, -2.0F, 1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.75F, 0.0F, 0.0F));
        curl3.addOrReplaceChild("curl_4", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-1.5F, -1.0F, -0.1F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                        .texOffs(92, 26).addBox(-2.0F, -0.7F, 0.92F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.0F, -0.7F, 0.92F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(96, 26).addBox(-0.5F, -1.75F, 0.92F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.8F, 0.7F, 0.0F, 0.0F));
        // A spectre has thorns all over.
        body.addOrReplaceChild("thorns", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-1.5F, -1.5F, -7.2F, 3.0F, 3.0F, 11.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(100, 26).addBox(-1.3F, -1.95F, -6.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(-1.3F, -1.95F, -3.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(-1.3F, -1.95F, -0.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(-1.3F, -1.95F, 1.8F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(0.3F, -1.95F, -6.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(0.3F, -1.95F, -3.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(0.3F, -1.95F, -0.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(100, 26).addBox(0.3F, -1.95F, 1.8F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(92, 26).addBox(-2.15F, -0.6F, -5.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(-2.15F, -0.6F, 0.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.15F, -0.6F, -5.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F))
                        .texOffs(92, 26).addBox(1.15F, -0.6F, 0.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(StickInsectEntity insect, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        int kind = insect.getKind();
        boolean leafy = kind == StickInsectEntity.LEAF || kind == StickInsectEntity.SPECTRE;
        leafTail.visible = kind == StickInsectEntity.LEAF;
        curlTail.visible = kind == StickInsectEntity.SPECTRE;
        thorns.visible = kind == StickInsectEntity.SPECTRE;
        stickTail.visible = !leafy;
        for (ModelPart flap : flaps) {
            flap.visible = leafy;
        }
        float partialTick = ageInTicks - insect.tickCount;
        float age = ageInTicks + insect.getId() * 23.0F;
        float dead = insect.getDead(partialTick);
        float moving = Math.min(1.0F, limbSwingAmount * 10.0F) * (1.0F - dead);
        float step = limbSwing * 7.0F;
        for (int i = 0; i < legs.length; i++) {
            float out = i < 3 ? 1.0F : -1.0F;
            float phase = step + ((i % 3 + i / 3) % 2) * Mth.PI;
            legs[i][0].yRot -= Mth.sin(phase) * 0.28F * moving * out;
            legs[i][1].zRot += Math.max(0.0F, Mth.cos(phase)) * 0.25F * moving * out;
        }

        // A breeze that no one else feels.
        float breeze = (Mth.sin(age * 0.07F) + Mth.sin(age * 0.043F + 1.0F) * 0.6F) * (1.0F - dead);
        body.zRot += breeze * 0.05F;
        body.x += breeze * 0.35F;
        body.yRot += breeze * 0.02F;
        for (int i = 0; i < legs.length; i++) {
            legs[i][1].zRot -= breeze * 0.05F;
        }
        rightFeeler.yRot += Mth.sin(age * 0.05F) * 0.12F;
        leftFeeler.yRot += Mth.sin(age * 0.06F + 1.0F) * 0.12F;
        curlTail.xRot += Mth.sin(age * 0.04F) * 0.08F;

        // Drawn up, there's no telling it from a stick: its front legs out in front of its head, and the others back along its body.
        body.y += 5.2F * dead;
        body.zRot += 0.3F * dead;
        drawUp(0, -0.36F * dead, -0.45F * dead, dead);
        drawUp(1, 1.75F * dead, -0.6F * dead, 1.35F * dead);
        drawUp(2, 0.76F * dead, -0.6F * dead, 1.35F * dead);
        for (ModelPart[] leg : legs) {
            leg[3].zRot *= 1.0F - dead;
        }
    }

    private void drawUp(int leg, float yaw, float thigh, float shin) {
        for (int side = 0; side < 2; side++) {
            float out = side == 0 ? 1.0F : -1.0F;
            legs[leg + side * 3][0].yRot += yaw * out;
            legs[leg + side * 3][1].zRot += thigh * out;
            legs[leg + side * 3][2].zRot += shin * out;
        }
    }
}
