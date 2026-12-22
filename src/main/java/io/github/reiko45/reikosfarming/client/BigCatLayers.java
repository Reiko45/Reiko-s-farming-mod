package io.github.reiko45.reikosfarming.client;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/**
 * The shapes of the big cats, built nearly twice as fine as their size in the world for the detail in their coats and faces: the
 * renderers draw them at the scales in {@link BigCatModel}. All share the same named parts, so {@link BigCatModel} moves them all.
 */
final class BigCatLayers {
    /** A sheet of hair is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private BigCatLayers() {
    }

    /** A lion with his mane: a ring of fur in three steps, with ragged edges, and a bib down his chest. Texture 256x128. */
    static LayerDefinition lion() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -7.0F, -17.0F, 12.0F, 14.0F, 15.0F)
                        .texOffs(135, 27).addBox(-5.0F, -6.0F, -3.0F, 10.0F, 11.0F, 13.0F)
                        .texOffs(0, 29).addBox(-5.5F, -7.0F, 7.0F, 11.0F, 12.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(172, 43).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 16.4F, -1.05F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(48, 52).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.25F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(70, 52).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F)
                        .texOffs(168, 27).addBox(-2.0F, -2.0F, 8.0F, 4.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(144, 51).addBox(-4.5F, -5.0F, -9.0F, 9.0F, 10.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -14.0F, -0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild("chest_mane", CubeListBuilder.create()
                        .texOffs(196, 0).addBox(-6.0F, -1.0F, -3.0F, 12.0F, 16.0F, 10.0F)
                        .texOffs(98, 42).addBox(-7.0F, 2.0F, -1.0F, 14.0F, 11.0F, 9.0F)
                        .texOffs(232, 26).addBox(-6.0F, 14.0F, -1.0F, 12.0F, 5.0F, 0.0F, ONE_FACE)
                        .texOffs(123, 28).addBox(-6.0F, 12.0F, 5.0F, 12.0F, 5.0F, 0.0F, ONE_FACE)
                        .texOffs(98, 28).addBox(-4.0F, -1.4F, 5.0F, 8.0F, 5.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, -19.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(206, 49).addBox(-6.0F, -5.5F, -9.0F, 12.0F, 11.0F, 9.0F)
                        .texOffs(180, 54).addBox(-4.0F, 0.5F, -14.0F, 8.0F, 5.0F, 5.0F)
                        .texOffs(0, 0).addBox(-2.0F, 0.1F, -14.4F, 4.0F, 2.0F, 2.0F)
                        .texOffs(47, 0).addBox(-2.8F, 5.2F, -13.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(47, 0).addBox(1.8F, 5.2F, -13.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -8.0F, -20.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(109, 62).addBox(-3.5F, -0.2F, -5.7F, 7.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 5.5F, -8.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(196, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(106, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-5.264F, -5.6F, -7.4F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(39, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-3.9F, 1.5F, -12.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(196, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(106, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(5.264F, -5.6F, -7.4F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(39, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(3.9F, 1.5F, -12.8F, 0.0F, -0.5F, 0.0F));
        head.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(54, 28).addBox(-11.0F, -12.0F, 0.0F, 22.0F, 24.0F, 0.0F, ONE_FACE)
                        .texOffs(0, 51).addBox(-9.0F, -7.0F, 0.6F, 18.0F, 13.0F, 6.0F)
                        .texOffs(106, 0).addBox(-6.0F, -10.0F, 0.4F, 12.0F, 19.0F, 9.0F)
                        .texOffs(54, 0).addBox(-13.0F, -13.0F, 3.6F, 26.0F, 28.0F, 0.0F, ONE_FACE)
                        .texOffs(148, 0).addBox(-12.0F, -12.0F, 7.6F, 24.0F, 27.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, 0.5F, -6.8F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(215, 26).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 16.0F, 7.0F),
                PartPose.offset(-3.9F, -1.0F, -12.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(240, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(85, 62).addBox(-2.5F, 0.0F, -4.8F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(187, 26).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(-3.5F, -1.0F, 11.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(240, 13).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(85, 62).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(215, 26).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 16.0F, 7.0F),
                PartPose.offset(3.9F, -1.0F, -12.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(240, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(85, 62).addBox(-2.5F, 0.0F, -4.8F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(187, 26).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(3.5F, -1.0F, 11.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(240, 13).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(85, 62).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A lioness, or a cub: sleek, round-eared and tuft-tailed. Texture 128x128. */
    static LayerDefinition lioness() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -7.0F, -17.0F, 10.0F, 13.0F, 15.0F)
                        .texOffs(78, 0).addBox(-4.5F, -6.0F, -3.0F, 9.0F, 11.0F, 13.0F)
                        .texOffs(0, 28).addBox(-5.0F, -7.0F, 7.0F, 10.0F, 12.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(41, 26).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 16.4F, -1.05F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(63, 47).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.25F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 50).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F)
                        .texOffs(35, 0).addBox(-2.0F, -2.0F, 8.0F, 4.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.45F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(40, 38).addBox(-3.5F, -4.0F, -9.0F, 7.0F, 8.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -14.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(86, 38).addBox(-6.0F, -5.0F, -9.0F, 12.0F, 10.0F, 9.0F)
                        .texOffs(22, 55).addBox(-4.0F, 0.0F, -14.0F, 8.0F, 5.0F, 5.0F)
                        .texOffs(0, 0).addBox(-2.0F, -0.4F, -14.4F, 4.0F, 2.0F, 2.0F)
                        .texOffs(35, 0).addBox(-2.8F, 4.7F, -13.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(35, 0).addBox(1.8F, 4.7F, -13.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -7.0F, -21.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(102, 57).addBox(-3.5F, -0.2F, -5.7F, 7.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 5.0F, -8.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(69, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(79, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.7F, -4.5F, -3.78F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-3.9F, 1.0F, -12.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(69, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(79, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(4.7F, -4.5F, -3.78F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(48, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(3.9F, 1.0F, -12.8F, 0.0F, -0.5F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(71, 24).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 16.0F, 7.0F),
                PartPose.offset(-2.9F, -1.0F, -12.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(109, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(78, 57).addBox(-2.5F, 0.0F, -4.8F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(-3.0F, -1.0F, 11.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(95, 24).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(78, 57).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(71, 24).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 16.0F, 7.0F),
                PartPose.offset(2.9F, -1.0F, -12.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(109, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(78, 57).addBox(-2.5F, 0.0F, -4.8F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(50, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(3.0F, -1.0F, 11.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(95, 24).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(78, 57).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A tiger: the longest and heaviest of them, with a ruff at each cheek. Texture 128x128. */
    static LayerDefinition tiger() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -7.0F, -18.0F, 12.0F, 14.0F, 15.0F)
                        .texOffs(54, 0).addBox(-5.5F, -6.0F, -4.0F, 11.0F, 12.0F, 15.0F)
                        .texOffs(0, 29).addBox(-6.0F, -7.0F, 8.0F, 12.0F, 13.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 51).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 17.4F, -0.95F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(98, 55).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.3F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(27, 63).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.5F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-4.5F, -5.0F, -9.0F, 9.0F, 10.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, -15.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(65, 44).addBox(-6.0F, -5.5F, -9.0F, 12.0F, 11.0F, 9.0F)
                        .texOffs(51, 64).addBox(-4.0F, 0.5F, -14.0F, 8.0F, 5.0F, 5.0F)
                        .texOffs(54, 0).addBox(-2.0F, 0.1F, -14.4F, 4.0F, 2.0F, 2.0F)
                        .texOffs(8, 0).addBox(-2.8F, 5.2F, -13.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(8, 0).addBox(1.8F, 5.2F, -13.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -6.0F, -21.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(101, 7).addBox(-3.5F, -0.2F, -5.7F, 7.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 5.5F, -8.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(111, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(121, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.7F, -5.0F, -3.78F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(103, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-3.9F, 1.5F, -12.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("right_cheek", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, 0.0F, 0.0F, 4.0F, 11.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-5.4F, -2.5F, -5.58F, 0.0F, 0.75F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(111, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(121, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(4.7F, -5.0F, -3.78F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(103, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(3.9F, 1.5F, -12.8F, 0.0F, -0.5F, 0.0F));
        head.addOrReplaceChild("left_cheek", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 4.0F, 11.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(5.4F, -2.5F, -5.58F, 0.0F, -0.75F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(46, 27).addBox(-3.0F, -1.0F, -4.0F, 6.0F, 16.0F, 8.0F),
                PartPose.offset(-3.4F, -1.0F, -13.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(39, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(77, 64).addBox(-3.0F, 0.0F, -4.3F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(97, 18).addBox(-3.0F, -2.0F, -4.5F, 6.0F, 17.0F, 9.0F),
                PartPose.offset(-3.5F, -1.0F, 12.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(91, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(77, 64).addBox(-3.0F, 0.0F, -3.4F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(46, 27).addBox(-3.0F, -1.0F, -4.0F, 6.0F, 16.0F, 8.0F),
                PartPose.offset(3.4F, -1.0F, -13.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(39, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(77, 64).addBox(-3.0F, 0.0F, -4.3F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(97, 18).addBox(-3.0F, -2.0F, -4.5F, 6.0F, 17.0F, 9.0F),
                PartPose.offset(3.5F, -1.0F, 12.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(91, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(77, 64).addBox(-3.0F, 0.0F, -3.4F, 6.0F, 3.0F, 7.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A leopard: long and low, on short strong legs. Texture 128x64. */
    static LayerDefinition leopard() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-5.0F, -3.0F, -17.0F, 10.0F, 12.0F, 13.0F)
                        .texOffs(0, 0).addBox(-4.5F, -2.0F, -5.0F, 9.0F, 10.0F, 15.0F)
                        .texOffs(84, 23).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 11.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(33, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 16.4F, -1.1F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(15, 42).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.45F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(75, 44).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F, 0.65F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(52, 34).addBox(-4.0F, -4.0F, -8.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, -14.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 25).addBox(-5.0F, -4.5F, -8.0F, 10.0F, 9.0F, 8.0F)
                        .texOffs(81, 0).addBox(-3.0F, 0.5F, -12.0F, 6.0F, 4.0F, 4.0F)
                        .texOffs(33, 0).addBox(-1.0F, 0.1F, -12.4F, 2.0F, 2.0F, 2.0F)
                        .texOffs(9, 0).addBox(-1.8F, 4.2F, -11.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(9, 0).addBox(0.8F, 4.2F, -11.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -2.5F, -19.5F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(30, 42).addBox(-2.5F, -0.2F, -4.7F, 5.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 4.5F, -7.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(122, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-3.7F, -4.0F, -3.36F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-2.9F, 1.5F, -10.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(112, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(122, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(3.7F, -4.0F, -3.36F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(48, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(2.9F, 1.5F, -10.8F, 0.0F, -0.5F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 14.0F, 7.0F),
                PartPose.offset(-2.9F, 2.0F, -12.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(99, 44).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(60, 25).addBox(-2.5F, 0.0F, -3.8F, 5.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-2.5F, -2.0F, -4.0F, 5.0F, 15.0F, 8.0F),
                PartPose.offset(-3.0F, 2.0F, 11.5F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 8.0F, 3.0F),
                PartPose.offset(0.0F, 12.0F, 1.8F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(60, 25).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 25).addBox(-2.5F, -1.0F, -3.5F, 5.0F, 14.0F, 7.0F),
                PartPose.offset(2.9F, 2.0F, -12.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(99, 44).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(60, 25).addBox(-2.5F, 0.0F, -3.8F, 5.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(94, 0).addBox(-2.5F, -2.0F, -4.0F, 5.0F, 15.0F, 8.0F),
                PartPose.offset(3.0F, 2.0F, 11.5F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 8.0F, 3.0F),
                PartPose.offset(0.0F, 12.0F, 1.8F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(60, 25).addBox(-2.5F, 0.0F, -3.4F, 5.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A cougar: small-headed, long-legged behind, with a long heavy tail. Texture 128x64. */
    static LayerDefinition cougar() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(76, 0).addBox(-4.5F, -4.0F, -17.0F, 9.0F, 11.0F, 13.0F)
                        .texOffs(0, 0).addBox(-4.0F, -3.0F, -5.0F, 8.0F, 10.0F, 16.0F)
                        .texOffs(65, 24).addBox(-4.5F, -5.0F, 8.0F, 9.0F, 12.0F, 11.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 18.4F, -1.05F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(95, 44).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.5F, 0.35F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(50, 47).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.5F, 0.6F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-3.5F, -4.0F, -9.0F, 7.0F, 8.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -14.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 35).addBox(-5.0F, -4.0F, -8.0F, 10.0F, 8.0F, 8.0F)
                        .texOffs(107, 0).addBox(-3.0F, 0.0F, -11.0F, 6.0F, 4.0F, 3.0F)
                        .texOffs(44, 0).addBox(-1.0F, -0.4F, -11.4F, 2.0F, 2.0F, 2.0F)
                        .texOffs(9, 0).addBox(-1.8F, 3.7F, -10.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(9, 0).addBox(0.8F, 3.7F, -10.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -4.5F, -19.5F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(107, 7).addBox(-2.5F, -0.2F, -3.7F, 5.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, -7.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(44, 4).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(50, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-3.7F, -3.5F, -3.36F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(81, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-2.9F, 1.0F, -9.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(44, 4).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 2.0F, 1.0F)
                        .texOffs(50, 0).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(3.7F, -3.5F, -3.36F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(81, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(2.9F, 1.0F, -9.8F, 0.0F, -0.5F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(105, 24).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 14.0F, 6.0F),
                PartPose.offset(-2.9F, 1.0F, -12.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(67, 0).addBox(-2.0F, 0.0F, -4.3F, 4.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(-2.5F, -1.0F, 13.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(67, 0).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(105, 24).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 14.0F, 6.0F),
                PartPose.offset(2.9F, 1.0F, -12.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(67, 0).addBox(-2.0F, 0.0F, -4.3F, 4.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(48, 0).addBox(-2.5F, -2.0F, -4.5F, 5.0F, 17.0F, 9.0F),
                PartPose.offset(2.5F, -1.0F, 13.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(32, 0).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 14.0F, 2.3F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(67, 0).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
