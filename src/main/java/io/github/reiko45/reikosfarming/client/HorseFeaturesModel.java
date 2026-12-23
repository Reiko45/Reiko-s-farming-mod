package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.horse.Horse;

/**
 * What a horse of a breed has over the vanilla horse: a nose with nostrils and a lip, round cheeks, a forelock, a mane that falls down one
 * side of its neck (or a Fjord's, cut short to stand up), a fuller tail, haunches and shoulders, and a Clydesdale's feathers over its
 * hooves. It moves as the vanilla horse does. What a breed hasn't got is left clear in its texture, {@code
 * textures/entity/breed/<breed>_features.png}, two texels to a pixel. In armor a horse keeps only its hair, as the rest would poke through.
 */
public class HorseFeaturesModel extends HorseModel<Horse> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("horse_features"), "main");

    private final ModelPart[] skin;

    public HorseFeaturesModel(ModelPart root) {
        super(root);
        this.skin = new ModelPart[] {headParts.getChild("muzzle"), headParts.getChild("cheeks"), body.getChild("croup"),
                root.getChild("right_hind_leg").getChild("thigh"), root.getChild("left_hind_leg").getChild("thigh"),
                root.getChild("right_front_leg").getChild("thigh"), root.getChild("left_front_leg").getChild("thigh")};
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 11.0F, 5.0F));
        // A fuller tail.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(29, 0).addBox(-2.0F, 2.0F, -0.5F, 4.0F, 14.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.0F, 2.0F, 0.5236F, 0.0F, 0.0F));
        // Its croup, and its breast.
        body.addOrReplaceChild("croup", CubeListBuilder.create()
                        .texOffs(23, 46).addBox(-3.5F, -8.5F, 0.6F, 7.0F, 0.5F, 4.0F)
                        .texOffs(47, 0).addBox(-3.0F, -5.5F, -17.9F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.ZERO);
        PartDefinition headParts = parts.addOrReplaceChild("head_parts", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 4.0F, -12.0F, 0.5236F, 0.0F, 0.0F));
        // The end of its nose, with nostrils, and its lower lip.
        headParts.addOrReplaceChild("muzzle", CubeListBuilder.create()
                        .texOffs(47, 7).addBox(-2.25F, -11.225F, -7.65F, 4.5F, 4.5F, 2.5F, new CubeDeformation(-0.05F, -0.075F, -0.15F))
                        .texOffs(47, 14).addBox(-1.5F, -6.95F, -6.8F, 3.0F, 1.5F, 2.5F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.ZERO);
        // Its round cheeks.
        headParts.addOrReplaceChild("cheeks", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-3.25F, -9.6F, 0.1F, 6.5F, 4.0F, 5.0F, new CubeDeformation(-0.07F, 0.0F, -0.1F)),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The tips of its ears.
            headParts.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 14).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offset(1.55F * out, -12.8F, 4.5F));
        }
        // A forelock, down over its brow.
        headParts.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(42, 35).addBox(-1.5F, -11.85F, -1.2F, 3.0F, 1.5F, 6.0F, new CubeDeformation(0.0F, -0.15F, 0.0F)),
                PartPose.ZERO);
        // Its mane, falling down one side of its neck.
        headParts.addOrReplaceChild("mane_fall", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.05F, -11.2F, -5.15F, 1.5F, 15.5F, 6.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offsetAndRotation(-2.0F, 0.0F, 5.6F, 0.0F, 0.1F, 0.0F));
        // Or cut short to stand up, as a Fjord wears it.
        headParts.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(16, 0).addBox(-1.25F, -12.6F, 4.6F, 2.5F, 17.5F, 4.0F),
                PartPose.ZERO);
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create(),
                PartPose.offset(-4.0F, 14.0F, 7.0F));
        // Its haunch.
        rightHindLeg.addOrReplaceChild("thigh", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.35F, -5.0F, -1.65F, 5.0F, 7.5F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                PartPose.ZERO);
        // Long hair over its hooves, for a draught horse.
        rightHindLeg.addOrReplaceChild("feather", CubeListBuilder.create()
                        .texOffs(20, 35).addBox(-1.75F, 5.0F, -1.75F, 5.5F, 5.0F, 5.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.ZERO);
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create(),
                PartPose.offset(4.0F, 14.0F, 7.0F));
        // Its haunch.
        leftHindLeg.addOrReplaceChild("thigh", CubeListBuilder.create()
                        .texOffs(21, 22).addBox(-3.65F, -5.0F, -1.65F, 5.0F, 7.5F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                PartPose.ZERO);
        // Long hair over its hooves, for a draught horse.
        leftHindLeg.addOrReplaceChild("feather", CubeListBuilder.create()
                        .texOffs(20, 35).addBox(-3.75F, 5.0F, -1.75F, 5.5F, 5.0F, 5.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.ZERO);
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create(),
                PartPose.offset(-4.0F, 14.0F, -12.0F));
        // Its shoulder.
        rightFrontLeg.addOrReplaceChild("thigh", CubeListBuilder.create()
                        .texOffs(42, 22).addBox(-1.45F, -3.0F, -2.4F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.15F)),
                PartPose.ZERO);
        // Long hair over its hooves, for a draught horse.
        rightFrontLeg.addOrReplaceChild("feather", CubeListBuilder.create()
                        .texOffs(20, 35).addBox(-1.75F, 5.0F, -2.65F, 5.5F, 5.0F, 5.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.ZERO);
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create(),
                PartPose.offset(4.0F, 14.0F, -12.0F));
        // Its shoulder.
        leftFrontLeg.addOrReplaceChild("thigh", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-3.55F, -3.0F, -2.4F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.15F)),
                PartPose.ZERO);
        // Long hair over its hooves, for a draught horse.
        leftFrontLeg.addOrReplaceChild("feather", CubeListBuilder.create()
                        .texOffs(20, 35).addBox(-3.75F, 5.0F, -2.65F, 5.5F, 5.0F, 5.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.ZERO);
        // The vanilla model looks for its tack and a foal's legs: there's nothing on them here.
        body.addOrReplaceChild("saddle", CubeListBuilder.create(), PartPose.ZERO);
        for (String tack : new String[] {"left_saddle_mouth", "right_saddle_mouth", "left_saddle_line", "right_saddle_line", "head_saddle", "mouth_saddle_wrap"}) {
            headParts.addOrReplaceChild(tack, CubeListBuilder.create(), PartPose.ZERO);
        }
        for (String leg : new String[] {"left_hind_baby_leg", "right_hind_baby_leg", "left_front_baby_leg", "right_front_baby_leg"}) {
            parts.addOrReplaceChild(leg, CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Horse horse, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(horse, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean armored = horse.isWearingBodyArmor();
        for (ModelPart part : skin) {
            part.visible = !armored;
        }
    }
}
