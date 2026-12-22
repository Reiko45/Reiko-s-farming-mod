package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The shapes of the savanna's herds, built about as fine as the world's blocks are drawn. Each is a tree of parts, named for what
 * they are, which its model ({@link ElephantModel} and the like) moves. Laid out by the drawing tools the textures come from, so
 * each box and its patch of the texture always match.
 */
final class SavannaLayers {
    private SavannaLayers() {
    }

    /** An African elephant: a high domed head, great fanned ears, tusks and a trunk in six joints. Texture 256x128. */
    static LayerDefinition elephant() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-13.0F, -29.0F, -17.0F, 26.0F, 27.0F, 16.0F)
                        .texOffs(0, 0).addBox(-14.0F, -27.0F, -2.0F, 28.0F, 28.0F, 16.0F)
                        .texOffs(172, 0).addBox(-12.5F, -29.0F, 12.0F, 25.0F, 26.0F, 13.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(248, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 17.0F, 2.0F)
                        .texOffs(239, 39).addBox(-1.5F, 16.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -23.0F, 24.4F, 0.14F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-9.0F, -9.0F, -9.0F, 18.0F, 18.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, -18.0F, -14.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(156, 39).addBox(-9.0F, -11.0F, -14.0F, 18.0F, 17.0F, 16.0F)
                        .texOffs(77, 80).addBox(-7.0F, -13.0F, -12.0F, 14.0F, 3.0F, 11.0F)
                        .texOffs(36, 74).addBox(-7.0F, 5.0F, -13.0F, 14.0F, 5.0F, 12.0F)
                        .texOffs(156, 0).addBox(-5.0F, -4.0F, -17.0F, 10.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, -19.0F, -20.0F));
        PartDefinition trunk1 = head.addOrReplaceChild("trunk1", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-4.0F, -0.6F, -4.0F, 8.0F, 7.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -14.5F, -0.25F, 0.0F, 0.0F));
        PartDefinition trunk2 = trunk1.addOrReplaceChild("trunk2", CubeListBuilder.create()
                        .texOffs(120, 43).addBox(-3.5F, -0.6F, -3.5F, 7.0F, 7.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 0.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition trunk3 = trunk2.addOrReplaceChild("trunk3", CubeListBuilder.create()
                        .texOffs(198, 86).addBox(-3.0F, -0.6F, -3.0F, 6.0F, 7.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 0.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition trunk4 = trunk3.addOrReplaceChild("trunk4", CubeListBuilder.create()
                        .texOffs(222, 86).addBox(-3.0F, -0.6F, -3.0F, 6.0F, 7.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 0.0F, 0.02F, 0.0F, 0.0F));
        PartDefinition trunk5 = trunk4.addOrReplaceChild("trunk5", CubeListBuilder.create()
                        .texOffs(148, 43).addBox(-2.5F, -0.6F, -2.5F, 5.0F, 7.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 0.0F, -0.12F, 0.0F, 0.0F));
        trunk5.addOrReplaceChild("trunk6", CubeListBuilder.create()
                        .texOffs(48, 44).addBox(-2.5F, -0.6F, -2.5F, 5.0F, 6.0F, 5.0F)
                        .texOffs(9, 0).addBox(-1.0F, 5.0F, -3.3F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 5.8F, 0.0F, -0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(224, 54).addBox(-3.0F, 0.0F, -4.0F, 6.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 9.0F, -8.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(160, 72).addBox(-18.0F, -5.0F, -0.5F, 18.0F, 26.0F, 1.0F),
                PartPose.offsetAndRotation(-8.4F, -8.0F, -3.0F, 0.0F, 0.75F, -0.05F));
        PartDefinition rightTusk = head.addOrReplaceChild("right_tusk", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(-5.2F, 6.5F, -12.5F, -0.7F, 0.1F, 0.14F));
        rightTusk.addOrReplaceChild("right_tusk_tip", CubeListBuilder.create()
                        .texOffs(235, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 7.4F, 0.0F, -0.65F, 0.0F, -0.1F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(160, 72).addBox(0.0F, -5.0F, -0.5F, 18.0F, 26.0F, 1.0F),
                PartPose.offsetAndRotation(8.4F, -8.0F, -3.0F, 0.0F, -0.75F, 0.05F));
        PartDefinition leftTusk = head.addOrReplaceChild("left_tusk", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(5.2F, 6.5F, -12.5F, -0.7F, -0.1F, -0.14F));
        leftTusk.addOrReplaceChild("left_tusk_tip", CubeListBuilder.create()
                        .mirror().texOffs(235, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 7.4F, 0.0F, -0.65F, 0.0F, 0.1F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(120, 62).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 19.0F, 10.0F),
                PartPose.offset(-8.0F, -7.0F, -11.0F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(215, 63).addBox(-4.5F, 0.0F, -4.5F, 9.0F, 14.0F, 9.0F)
                        .texOffs(208, 39).addBox(-5.0F, 13.0F, -5.5F, 10.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(76, 43).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 21.0F, 12.0F),
                PartPose.offset(-7.5F, -7.0F, 18.0F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(0, 74).addBox(-4.5F, 0.0F, -4.5F, 9.0F, 14.0F, 9.0F)
                        .texOffs(208, 39).addBox(-5.0F, 13.0F, -5.5F, 10.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 14.0F, 0.5F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(120, 62).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 19.0F, 10.0F),
                PartPose.offset(8.0F, -7.0F, -11.0F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(215, 63).addBox(-4.5F, 0.0F, -4.5F, 9.0F, 14.0F, 9.0F)
                        .texOffs(208, 39).addBox(-5.0F, 13.0F, -5.5F, 10.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(76, 43).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 21.0F, 12.0F),
                PartPose.offset(7.5F, -7.0F, 18.0F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 74).addBox(-4.5F, 0.0F, -4.5F, 9.0F, 14.0F, 9.0F)
                        .texOffs(208, 39).addBox(-5.0F, 13.0F, -5.5F, 10.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 14.0F, 0.5F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A giraffe: a sloping back on stilts, and a neck in three joints. Texture 128x128. */
    static LayerDefinition giraffe() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -42.0F, -17.0F, 16.0F, 22.0F, 16.0F)
                        .texOffs(51, 35).addBox(-8.5F, -38.0F, -3.0F, 17.0F, 19.0F, 13.0F)
                        .texOffs(65, 67).addBox(-7.5F, -34.0F, 9.0F, 15.0F, 17.0F, 11.0F)
                        .texOffs(53, 95).addBox(-6.0F, -40.0F, -3.0F, 12.0F, 6.0F, 12.0F)
                        .texOffs(26, 113).addBox(-5.5F, -36.0F, 8.0F, 11.0F, 4.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-4.5F, -15.5F, -6.0F, 9.0F, 20.0F, 12.0F)
                        .texOffs(16, 70).addBox(-0.5F, -15.5F, 5.5F, 1.0F, 14.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -33.0F, -13.0F, 0.36F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(33, 67).addBox(-3.5F, -18.5F, -4.0F, 7.0F, 20.0F, 9.0F)
                        .texOffs(42, 38).addBox(-0.5F, -18.5F, 4.5F, 1.0F, 20.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -14.5F, -1.5F, 0.06F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck3", CubeListBuilder.create()
                        .texOffs(9, 91).addBox(-3.0F, -18.5F, -3.5F, 6.0F, 20.0F, 7.0F)
                        .texOffs(117, 64).addBox(-0.5F, -18.5F, 3.0F, 1.0F, 20.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -17.5F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(92, 104).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 8.0F, 9.0F)
                        .texOffs(66, 113).addBox(-3.0F, -4.0F, -13.0F, 6.0F, 6.0F, 7.0F)
                        .texOffs(35, 96).addBox(-3.5F, -3.0F, -16.0F, 7.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -17.5F, 0.5F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(48, 9).addBox(-7.0F, -1.5F, -0.5F, 7.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-3.6F, -4.5F, 1.5F, 0.0F, 0.45F, 0.25F));
        head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                        .texOffs(85, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(114, 0).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(-2.2F, -6.6F, 0.0F, -0.25F, 0.0F, -0.1F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(48, 9).addBox(0.0F, -1.5F, -0.5F, 7.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(3.6F, -4.5F, 1.5F, 0.0F, -0.45F, -0.25F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                        .mirror().texOffs(85, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(114, 0).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(2.2F, -6.6F, 0.0F, -0.25F, 0.0F, 0.1F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(24, 70).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 15.0F, 2.0F)
                        .texOffs(0, 0).addBox(-1.5F, 14.0F, -1.5F, 3.0F, 11.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -31.0F, 19.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-3.0F, -8.0F, -4.0F, 6.0F, 27.0F, 8.0F),
                PartPose.offset(-5.0F, -22.0F, -10.5F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(111, 35).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 25.0F, 4.0F)
                        .texOffs(48, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(0, 118).addBox(-2.5F, 23.0F, -3.5F, 5.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-3.0F, -8.0F, -4.5F, 6.0F, 26.0F, 9.0F),
                PartPose.offset(-4.8F, -20.0F, 15.0F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(0, 70).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 24.0F, 4.0F)
                        .texOffs(48, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(0, 118).addBox(-2.5F, 22.0F, -3.5F, 5.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 18.0F, 1.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(94, 0).addBox(-3.0F, -8.0F, -4.0F, 6.0F, 27.0F, 8.0F),
                PartPose.offset(5.0F, -22.0F, -10.5F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(111, 35).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 25.0F, 4.0F)
                        .texOffs(48, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(0, 118).addBox(-2.5F, 23.0F, -3.5F, 5.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(64, 0).addBox(-3.0F, -8.0F, -4.5F, 6.0F, 26.0F, 9.0F),
                PartPose.offset(4.8F, -20.0F, 15.0F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 70).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 24.0F, 4.0F)
                        .texOffs(48, 0).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(0, 118).addBox(-2.5F, 22.0F, -3.5F, 5.0F, 4.0F, 6.0F),
                PartPose.offset(0.0F, 18.0F, 1.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A zebra: a stocky little horse with an upright, bristling mane. Texture 128x128. */
    static LayerDefinition zebra() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-6.5F, -11.0F, -15.0F, 13.0F, 15.0F, 13.0F)
                        .texOffs(0, 0).addBox(-7.0F, -10.5F, -4.0F, 14.0F, 15.0F, 13.0F)
                        .texOffs(0, 28).addBox(-6.5F, -11.5F, 7.0F, 13.0F, 14.0F, 11.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(48, 28).addBox(-4.0F, -8.0F, -6.0F, 8.0F, 13.0F, 12.0F)
                        .texOffs(38, 53).addBox(-3.5F, -16.0F, -5.0F, 7.0F, 10.0F, 10.0F)
                        .texOffs(88, 40).addBox(-1.0F, -17.0F, 3.4F, 2.0F, 19.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, -12.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 53).addBox(-4.0F, -4.5F, -8.0F, 8.0F, 10.0F, 11.0F)
                        .texOffs(72, 64).addBox(-3.0F, -2.5F, -15.0F, 6.0F, 7.0F, 8.0F)
                        .texOffs(41, 0).addBox(-3.5F, -2.0F, -18.0F, 7.0F, 7.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -13.5F, -2.0F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(93, 0).addBox(-1.0F, -3.0F, 0.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offset(0.0F, -4.0F, -3.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(100, 67).addBox(-2.5F, 0.0F, -9.0F, 5.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 4.2F, -7.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-1.5F, -5.0F, -0.5F, 3.0F, 5.0F, 1.0F)
                        .texOffs(9, 0).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-2.8F, -3.8F, 1.0F, -0.1F, 0.25F, -0.2F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(118, 0).addBox(-1.5F, -5.0F, -0.5F, 3.0F, 5.0F, 1.0F)
                        .texOffs(9, 0).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(2.8F, -3.8F, 1.0F, -0.1F, -0.25F, 0.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(72, 53).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F)
                        .texOffs(0, 0).addBox(-1.5F, 11.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -9.0F, 17.4F, 0.22F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(102, 45).addBox(-2.5F, -5.0F, -3.0F, 5.0F, 16.0F, 6.0F),
                PartPose.offset(-4.0F, 1.0F, -10.5F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(116, 12).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                        .texOffs(37, 28).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(98, 20).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 17.0F, 8.0F),
                PartPose.offset(-4.0F, 0.0F, 13.0F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(106, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(37, 28).addBox(-2.0F, 10.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 11.0F, 1.6F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(102, 45).addBox(-2.5F, -5.0F, -3.0F, 5.0F, 16.0F, 6.0F),
                PartPose.offset(4.0F, 1.0F, -10.5F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(116, 12).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                        .texOffs(37, 28).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(98, 20).addBox(-2.5F, -6.0F, -4.0F, 5.0F, 17.0F, 8.0F),
                PartPose.offset(4.0F, 0.0F, 13.0F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(106, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(37, 28).addBox(-2.0F, 10.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 11.0F, 1.6F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A rhino: low-slung, two-horned and armoured, with an oxpecker on its back. Texture 128x128. */
    static LayerDefinition rhino() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(63, 25).addBox(-9.5F, -13.0F, -16.0F, 19.0F, 20.0F, 13.0F)
                        .texOffs(0, 0).addBox(-10.5F, -12.0F, -4.0F, 21.0F, 21.0F, 17.0F)
                        .texOffs(0, 38).addBox(-9.5F, -13.0F, 12.0F, 19.0F, 19.0F, 10.0F)
                        .texOffs(0, 93).addBox(-6.0F, -16.0F, -15.0F, 12.0F, 4.0F, 11.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(48, 58).addBox(-7.0F, -9.0F, -8.0F, 14.0F, 17.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -3.5F, -14.0F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 11.0F, 2.0F)
                        .texOffs(59, 0).addBox(-1.0F, 10.5F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -9.0F, 21.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition bird = body.addOrReplaceChild("bird", CubeListBuilder.create()
                        .texOffs(4, 9).addBox(-1.0F, -3.0F, -2.0F, 2.0F, 3.0F, 4.0F)
                        .texOffs(111, 9).addBox(-1.0F, -1.6F, 2.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offset(3.5F, -12.0F, 5.0F));
        bird.addOrReplaceChild("bird_head", CubeListBuilder.create()
                        .texOffs(81, 0).addBox(-1.0F, -2.0F, -1.5F, 2.0F, 2.0F, 2.0F)
                        .texOffs(6, 0).addBox(-0.5F, -1.2F, -2.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -3.0F, -1.5F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(76, 0).addBox(-5.5F, -5.0F, -11.0F, 11.0F, 12.0F, 13.0F)
                        .texOffs(86, 80).addBox(-4.5F, -2.0F, -20.0F, 9.0F, 10.0F, 10.0F)
                        .texOffs(78, 100).addBox(-5.0F, 3.0F, -22.0F, 10.0F, 5.0F, 6.0F)
                        .texOffs(26, 67).addBox(-2.5F, -5.0F, -19.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(111, 0).addBox(-2.0F, -10.0F, -19.8F, 4.0F, 5.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, -20.0F, 0.42F, 0.0F, 0.0F));
        head.addOrReplaceChild("horn_tip", CubeListBuilder.create()
                        .texOffs(114, 25).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                        .texOffs(8, 0).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -10.0F, -17.8F, 0.28F, 0.0F, 0.0F));
        head.addOrReplaceChild("back_horn", CubeListBuilder.create()
                        .texOffs(48, 38).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                        .texOffs(81, 4).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.5F, -10.5F, -0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-1.5F, -6.0F, -1.0F, 3.0F, 6.0F, 2.0F)
                        .texOffs(111, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.0F, -4.6F, 0.0F, 0.1F, 0.2F, -0.3F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(0, 38).addBox(-1.5F, -6.0F, -1.0F, 3.0F, 6.0F, 2.0F)
                        .texOffs(111, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(4.0F, -4.6F, 0.0F, 0.1F, -0.2F, 0.3F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(96, 58).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 14.0F, 8.0F),
                PartPose.offset(-5.8F, 3.0F, -9.5F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(36, 85).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                        .texOffs(59, 0).addBox(-3.5F, 9.0F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 67).addBox(-4.0F, -6.0F, -5.0F, 8.0F, 16.0F, 10.0F),
                PartPose.offset(-5.8F, 3.0F, 15.0F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(60, 85).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                        .texOffs(59, 0).addBox(-3.5F, 9.0F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 9.0F, 0.8F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(96, 58).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 14.0F, 8.0F),
                PartPose.offset(5.8F, 3.0F, -9.5F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(36, 85).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                        .texOffs(59, 0).addBox(-3.5F, 9.0F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 67).addBox(-4.0F, -6.0F, -5.0F, 8.0F, 16.0F, 10.0F),
                PartPose.offset(5.8F, 3.0F, 15.0F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(60, 85).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                        .texOffs(59, 0).addBox(-3.5F, 9.0F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 9.0F, 0.8F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
