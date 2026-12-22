package io.github.reiko45.reikosfarming.client;

import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;

/**
 * The shapes of the rest of the savanna's animals ({@link io.github.reiko45.reikosfarming.plains.Plains}), each a tree of parts,
 * named for what they are, which its model ({@link HippoModel} and the like) moves. Laid out by the drawing tools the textures come
 * from, so each box and its patch of the texture always match.
 */
final class PlainsLayers {
    /** A sheet of hair or a row of scutes is drawn once and seen from both sides: drawn twice in one place it would flicker. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);
    private static final Set<Direction> ONE_SIDE = Set.of(Direction.WEST);
    private static final Set<Direction> TOP_ONLY = Set.of(Direction.DOWN);

    private PlainsLayers() {
    }

    /** A hippo: a barrel on stumps, with a gape that opens on a pink cavern and a pair of tusks. Texture 256x128. */
    static LayerDefinition hippo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(86, 0).addBox(-11.0F, -5.0F, -16.0F, 22.0F, 21.0F, 13.0F)
                        .texOffs(0, 0).addBox(-12.0F, -6.15F, -4.0F, 24.0F, 24.0F, 19.0F)
                        .texOffs(156, 0).addBox(-11.0F, -5.5F, 14.0F, 22.0F, 21.0F, 9.0F)
                        .texOffs(34, 43).addBox(-8.0F, -3.5F, 22.0F, 16.0F, 16.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(146, 30).addBox(-8.5F, -8.5F, -8.0F, 17.0F, 17.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, -14.0F, 0.08F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 8.0F, 1.0F)
                        .texOffs(88, 0).addBox(-1.0F, 7.4F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, 24.6F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(206, 18).addBox(-6.0F, -7.0F, -9.0F, 12.0F, 13.0F, 12.0F)
                        .texOffs(72, 54).addBox(-5.0F, -5.2F, -15.0F, 10.0F, 9.0F, 7.0F)
                        .texOffs(75, 34).addBox(-8.5F, -5.0F, -25.0F, 17.0F, 9.0F, 11.0F)
                        .texOffs(26, 62).addBox(-7.0F, -6.0F, -24.0F, 14.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -19.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(106, 54).addBox(-5.0F, 0.0F, -11.0F, 10.0F, 4.0F, 11.0F)
                        .texOffs(200, 43).addBox(-8.0F, 0.0F, -20.5F, 16.0F, 5.0F, 11.0F)
                        .texOffs(210, 59).addBox(-6.0F, -0.8F, -19.5F, 12.0F, 1.0F, 9.0F),
                PartPose.offset(0.0F, 4.0F, -4.0F));
        jaw.addOrReplaceChild("right_tusk", CubeListBuilder.create()
                        .texOffs(8, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(-6.2F, 0.4F, -18.6F, 0.1F, 0.0F, -0.18F));
        jaw.addOrReplaceChild("left_tusk", CubeListBuilder.create()
                        .mirror().texOffs(8, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(6.2F, 0.4F, -18.6F, 0.1F, 0.0F, 0.18F));
        jaw.addOrReplaceChild("teeth", CubeListBuilder.create()
                        .texOffs(67, 0).addBox(-3.0F, -2.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                        .mirror().texOffs(67, 0).addBox(2.0F, -2.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                        .mirror(false).texOffs(67, 0).addBox(-1.5F, -1.6F, -1.0F, 1.0F, 3.0F, 1.0F)
                        .mirror().texOffs(67, 0).addBox(0.5F, -1.6F, -1.0F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -18.4F, 0.5F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                        .texOffs(143, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(-4.6F, -6.6F, -6.0F));
        head.addOrReplaceChild("right_nostril", CubeListBuilder.create()
                        .texOffs(209, 0).addBox(-1.5F, -1.4F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-4.0F, -6.0F, -22.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(153, 0).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-5.0F, -6.4F, -0.5F, -0.1F, 0.35F, -0.45F));
        head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                        .mirror().texOffs(143, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(4.6F, -6.6F, -6.0F));
        head.addOrReplaceChild("left_nostril", CubeListBuilder.create()
                        .mirror().texOffs(209, 0).addBox(-1.5F, -1.4F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(4.0F, -6.0F, -22.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(153, 0).addBox(-1.5F, -3.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(5.0F, -6.4F, -0.5F, -0.1F, -0.35F, 0.45F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(218, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 10.0F, 8.0F),
                PartPose.offset(-6.8F, 12.0F, -9.5F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(67, 0).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                        .texOffs(176, 59).addBox(-4.0F, 5.0F, -5.0F, 8.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 43).addBox(-4.0F, -5.0F, -4.5F, 8.0F, 11.0F, 9.0F),
                PartPose.offset(-6.8F, 12.0F, 16.0F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(148, 57).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                        .texOffs(176, 59).addBox(-4.0F, 5.0F, -5.0F, 8.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 5.0F, 0.5F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(218, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 10.0F, 8.0F),
                PartPose.offset(6.8F, 12.0F, -9.5F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(67, 0).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                        .texOffs(176, 59).addBox(-4.0F, 5.0F, -5.0F, 8.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 43).addBox(-4.0F, -5.0F, -4.5F, 8.0F, 11.0F, 9.0F),
                PartPose.offset(6.8F, 12.0F, 16.0F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(148, 57).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                        .texOffs(176, 59).addBox(-4.0F, 5.0F, -5.0F, 8.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 5.0F, 0.5F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    /** A Nile crocodile: a long, toothy snout, rows of keels down its back, a crested tail in four joints, and a plover. Texture 128x128. */
    static LayerDefinition crocodile() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(48, 29).addBox(-7.0F, 13.0F, -15.0F, 14.0F, 8.0F, 9.0F)
                        .texOffs(0, 0).addBox(-8.5F, 12.15F, -7.0F, 17.0F, 9.0F, 14.0F)
                        .texOffs(39, 46).addBox(-7.0F, 13.0F, 6.0F, 14.0F, 8.0F, 9.0F)
                        .texOffs(0, 0).addBox(-6.5F, 11.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE)
                        .texOffs(54, 0).addBox(-4.0F, 10.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE)
                        .texOffs(54, 0).addBox(-1.4F, 10.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE)
                        .texOffs(54, 0).addBox(1.4F, 10.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE)
                        .texOffs(54, 0).addBox(4.0F, 10.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE)
                        .texOffs(0, 0).addBox(6.5F, 11.0F, -14.0F, 0.0F, 2.0F, 27.0F, ONE_SIDE),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(25, 63).addBox(-5.5F, -2.0F, -5.0F, 11.0F, 7.0F, 7.0F)
                        .texOffs(60, 0).addBox(-3.0F, -4.0F, -4.4F, 0.0F, 2.0F, 6.0F, ONE_SIDE)
                        .texOffs(60, 0).addBox(3.0F, -4.0F, -4.4F, 0.0F, 2.0F, 6.0F, ONE_SIDE)
                        .texOffs(60, 0).addBox(-1.0F, -4.0F, -4.4F, 0.0F, 2.0F, 6.0F, ONE_SIDE)
                        .texOffs(60, 0).addBox(1.0F, -4.0F, -4.4F, 0.0F, 2.0F, 6.0F, ONE_SIDE),
                PartPose.offset(0.0F, 14.0F, -14.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(62, 0).addBox(-5.0F, -3.5F, -1.0F, 10.0F, 7.0F, 12.0F)
                        .texOffs(0, 11).addBox(3.4F, -5.5F, -1.0F, 0.0F, 2.0F, 12.0F, ONE_SIDE)
                        .texOffs(0, 11).addBox(-3.4F, -5.5F, -1.0F, 0.0F, 2.0F, 12.0F, ONE_SIDE),
                PartPose.offset(0.0F, 16.7F, 14.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(83, 35).addBox(-3.5F, -3.0F, -0.5F, 7.0F, 6.0F, 11.0F)
                        .texOffs(24, 12).addBox(2.5F, -5.0F, -0.5F, 0.0F, 2.0F, 11.0F, ONE_SIDE)
                        .texOffs(24, 12).addBox(-2.5F, -5.0F, -0.5F, 0.0F, 2.0F, 11.0F, ONE_SIDE),
                PartPose.offset(0.0F, 0.4F, 10.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(94, 7).addBox(-2.5F, -2.5F, -0.5F, 5.0F, 5.0F, 12.0F)
                        .texOffs(62, 10).addBox(0.0F, -5.5F, -0.5F, 0.0F, 3.0F, 12.0F, ONE_SIDE),
                PartPose.offset(0.0F, 0.6F, 10.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(0, 47).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 13.0F)
                        .texOffs(62, 6).addBox(0.0F, -5.0F, 0.6F, 0.0F, 3.0F, 13.0F, ONE_SIDE),
                PartPose.offset(0.0F, 0.4F, 11.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(85, 52).addBox(-5.0F, -4.0F, -9.0F, 10.0F, 6.0F, 10.0F)
                        .texOffs(0, 68).addBox(-4.0F, -3.0F, -17.0F, 8.0F, 5.0F, 9.0F)
                        .texOffs(61, 63).addBox(-3.0F, -2.0F, -26.0F, 6.0F, 4.0F, 10.0F)
                        .texOffs(33, 29).addBox(-3.5F, -3.0F, -27.4F, 7.0F, 4.0F, 4.0F)
                        .texOffs(83, 68).addBox(-3.4F, 1.4F, -26.5F, 7.0F, 3.0F, 10.0F)
                        .texOffs(80, 81).addBox(-4.3F, 1.6F, -17.2F, 9.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, 14.5F, -17.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-4.5F, -0.6F, -14.0F, 9.0F, 3.0F, 15.0F)
                        .texOffs(24, 77).addBox(-3.0F, -0.4F, -23.6F, 6.0F, 2.0F, 10.0F)
                        .texOffs(56, 77).addBox(-3.6F, -2.6F, -23.0F, 7.0F, 3.0F, 9.0F),
                PartPose.offset(0.0F, 2.0F, -3.0F));
        PartDefinition plover = jaw.addOrReplaceChild("plover", CubeListBuilder.create()
                        .texOffs(94, 0).addBox(-1.0F, -5.0F, -2.0F, 2.0F, 3.0F, 4.0F)
                        .texOffs(102, 0).addBox(-1.0F, -4.4F, 2.0F, 2.0F, 1.0F, 3.0F)
                        .texOffs(9, 0).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.4F, -0.6F, -11.0F));
        plover.addOrReplaceChild("plover_head", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.0F, -2.0F, -1.6F, 2.0F, 2.0F, 2.0F)
                        .texOffs(57, 0).addBox(-0.5F, -1.0F, -3.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, -4.6F, -1.6F));
        head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(-1.5F, -1.6F, -2.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(-3.0F, -4.0F, -5.5F, 0.0F, -0.08F, 0.0F));
        head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                        .mirror().texOffs(60, 0).addBox(-1.5F, -1.6F, -2.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(3.0F, -4.0F, -5.5F, 0.0F, 0.08F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(106, 81).addBox(-6.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(-6.2F, 17.0F, -10.0F, 0.0F, -0.25F, -0.28F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F)
                        .texOffs(19, 47).addBox(-3.0F, 4.0F, -5.0F, 6.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(-5.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.28F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 83).addBox(-7.0F, -2.5F, -3.0F, 8.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(-6.2F, 16.5F, 9.0F, 0.0F, 0.3F, -0.26F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F)
                        .texOffs(100, 24).addBox(-3.0F, 4.0F, -6.0F, 6.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(-6.0F, 1.0F, 0.5F, 0.0F, 0.0F, 0.26F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(106, 81).addBox(-1.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(6.2F, 17.0F, -10.0F, 0.0F, 0.25F, 0.28F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F)
                        .texOffs(19, 47).addBox(-3.0F, 4.0F, -5.0F, 6.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(5.0F, 1.0F, 0.0F, 0.0F, 0.0F, -0.28F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 83).addBox(-1.0F, -2.5F, -3.0F, 8.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(6.2F, 16.5F, 9.0F, 0.0F, -0.3F, 0.26F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(48, 0).addBox(-1.5F, -1.1F, -1.5F, 3.0F, 6.0F, 3.0F)
                        .texOffs(100, 24).addBox(-3.0F, 4.0F, -6.0F, 6.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(6.0F, 1.0F, 0.5F, 0.0F, 0.0F, -0.26F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A warthog: a flat wedge of a head with warts and upswept tusks, a mane along its spine and a tufted tail. Texture 128x128. */
    static LayerDefinition warthog() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -2.0F, -12.0F, 11.0F, 13.0F, 11.0F)
                        .texOffs(44, 0).addBox(-5.0F, -1.2F, -2.0F, 10.0F, 12.0F, 9.0F)
                        .texOffs(74, 20).addBox(-4.5F, -1.5F, 6.0F, 9.0F, 12.0F, 8.0F)
                        .texOffs(52, 28).addBox(-1.5F, -6.0F, -12.0F, 3.0F, 5.0F, 12.0F)
                        .texOffs(73, 40).addBox(-6.0F, -2.6F, -11.0F, 12.0F, 6.0F, 9.0F)
                        .texOffs(0, 41).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(27, 40).addBox(-4.5F, -4.5F, -4.0F, 9.0F, 10.0F, 7.0F)
                        .texOffs(106, 35).addBox(-1.0F, -9.0F, -3.4F, 2.0F, 5.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -10.0F, 0.2F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F)
                        .texOffs(100, 20).addBox(-1.0F, 8.4F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 13.6F, 0.14F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(82, 0).addBox(-5.0F, -5.0F, -8.0F, 10.0F, 10.0F, 10.0F)
                        .texOffs(0, 24).addBox(-3.5F, -2.5F, -17.0F, 7.0F, 7.0F, 10.0F)
                        .texOffs(75, 55).addBox(-4.0F, -2.0F, -18.6F, 8.0F, 6.0F, 2.0F)
                        .texOffs(0, 55).addBox(-4.0F, 3.4F, -13.0F, 8.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, -11.0F, 0.42F, 0.0F, 0.0F));
        head.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(53, 51).addBox(-2.5F, -3.0F, 0.0F, 5.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, -4.0F, 0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(52, 21).addBox(-2.0F, -5.0F, -0.5F, 4.0F, 5.0F, 1.0F)
                        .texOffs(85, 0).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-4.0F, -4.4F, -0.5F, -0.1F, 0.35F, -0.5F));
        head.addOrReplaceChild("right_wart", CubeListBuilder.create()
                        .texOffs(41, 0).addBox(-3.0F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(-4.9F, -0.4F, -7.0F, 0.0F, 0.0F, -0.12F));
        head.addOrReplaceChild("right_small_wart", CubeListBuilder.create()
                        .texOffs(82, 6).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(-3.4F, -1.4F, -13.0F));
        head.addOrReplaceChild("right_whisker", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-4.0F, -0.5F, -5.0F, 4.0F, 0.0F, 9.0F, TOP_ONLY),
                PartPose.offsetAndRotation(-3.8F, 3.6F, -9.0F, 0.0F, 0.0F, -0.7F));
        PartDefinition rightTusk1 = head.addOrReplaceChild("right_tusk1", CubeListBuilder.create()
                        .texOffs(62, 21).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, 1.6F, -15.4F, 0.35F, 0.0F, -1.25F));
        PartDefinition rightTusk2 = rightTusk1.addOrReplaceChild("right_tusk2", CubeListBuilder.create()
                        .texOffs(70, 21).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.0F, 0.0F, 0.75F));
        rightTusk2.addOrReplaceChild("right_tusk3", CubeListBuilder.create()
                        .texOffs(4, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.0F, 0.0F, 0.65F));
        head.addOrReplaceChild("right_low_tusk", CubeListBuilder.create()
                        .texOffs(73, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-3.6F, 2.4F, -13.6F, 0.2F, 0.0F, -0.6F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(52, 21).addBox(-2.0F, -5.0F, -0.5F, 4.0F, 5.0F, 1.0F)
                        .texOffs(85, 0).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(4.0F, -4.4F, -0.5F, -0.1F, -0.35F, 0.5F));
        head.addOrReplaceChild("left_wart", CubeListBuilder.create()
                        .mirror().texOffs(41, 0).addBox(0.0F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(4.9F, -0.4F, -7.0F, 0.0F, 0.0F, 0.12F));
        head.addOrReplaceChild("left_small_wart", CubeListBuilder.create()
                        .mirror().texOffs(82, 6).addBox(0.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(3.4F, -1.4F, -13.0F));
        head.addOrReplaceChild("left_whisker", CubeListBuilder.create()
                        .mirror().texOffs(24, 0).addBox(0.0F, -0.5F, -5.0F, 4.0F, 0.0F, 9.0F, TOP_ONLY),
                PartPose.offsetAndRotation(3.8F, 3.6F, -9.0F, 0.0F, 0.0F, 0.7F));
        PartDefinition leftTusk1 = head.addOrReplaceChild("left_tusk1", CubeListBuilder.create()
                        .mirror().texOffs(62, 21).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, 1.6F, -15.4F, 0.35F, 0.0F, 1.25F));
        PartDefinition leftTusk2 = leftTusk1.addOrReplaceChild("left_tusk2", CubeListBuilder.create()
                        .mirror().texOffs(70, 21).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.0F, 0.0F, -0.75F));
        leftTusk2.addOrReplaceChild("left_tusk3", CubeListBuilder.create()
                        .mirror().texOffs(4, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.0F, 0.0F, -0.65F));
        head.addOrReplaceChild("left_low_tusk", CubeListBuilder.create()
                        .mirror().texOffs(73, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(3.6F, 2.4F, -13.6F, 0.2F, 0.0F, 0.6F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(108, 20).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 10.0F, 5.0F),
                PartPose.offset(-3.4F, 9.0F, -7.0F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                        .texOffs(73, 0).addBox(-2.0F, 6.4F, -2.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 6.6F, 0.4F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(37, 21).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 12.0F, 7.0F),
                PartPose.offset(-3.2F, 8.0F, 9.8F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(24, 24).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                        .texOffs(73, 0).addBox(-2.0F, 6.4F, -2.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 7.6F, 1.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(108, 20).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 10.0F, 5.0F),
                PartPose.offset(3.4F, 9.0F, -7.0F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                        .texOffs(73, 0).addBox(-2.0F, 6.4F, -2.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 6.6F, 0.4F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(37, 21).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 12.0F, 7.0F),
                PartPose.offset(3.2F, 8.0F, 9.8F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(24, 24).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                        .texOffs(73, 0).addBox(-2.0F, 6.4F, -2.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 7.6F, 1.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A wildebeest: humped shoulders, a long face, a beard and a mane, and horns that sweep out and up. Texture 128x128. */
    static LayerDefinition wildebeest() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(21, 53).addBox(-4.0F, -11.5F, -13.0F, 8.0F, 4.0F, 13.0F)
                        .texOffs(0, 0).addBox(-6.0F, -9.0F, -15.0F, 12.0F, 16.0F, 13.0F)
                        .texOffs(50, 0).addBox(-6.5F, -7.5F, -3.0F, 13.0F, 14.0F, 13.0F)
                        .texOffs(77, 27).addBox(-5.5F, -7.0F, 8.0F, 11.0F, 12.0F, 10.0F)
                        .texOffs(28, 70).addBox(-1.45F, -14.0F, -12.0F, 3.0F, 4.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(39, 27).addBox(-4.0F, -7.0F, -6.0F, 8.0F, 14.0F, 11.0F)
                        .texOffs(94, 58).addBox(-3.0F, -11.4F, -4.6F, 6.0F, 8.0F, 9.0F)
                        .texOffs(59, 66).addBox(-1.5F, -11.0F, 3.2F, 3.0F, 12.0F, 4.0F)
                        .texOffs(71, 49).addBox(-5.0F, -10.6F, -1.1F, 10.0F, 12.0F, 6.0F)
                        .texOffs(20, 48).addBox(-1.5F, -8.0F, -8.0F, 3.0F, 14.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -4.5F, -12.0F, 0.98F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-3.5F, -4.0F, -7.0F, 7.0F, 9.0F, 10.0F)
                        .texOffs(0, 67).addBox(-3.0F, -2.5F, -15.0F, 6.0F, 7.0F, 8.0F)
                        .texOffs(37, 0).addBox(-4.0F, -2.0F, -18.0F, 8.0F, 6.0F, 4.0F)
                        .texOffs(0, 29).addBox(-4.4F, -1.4F, -6.7F, 1.0F, 3.0F, 4.0F)
                        .mirror().texOffs(0, 29).addBox(3.4F, -1.4F, -6.7F, 1.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -11.5F, -2.5F, 0.02F, 0.0F, 0.0F));
        head.addOrReplaceChild("boss", CubeListBuilder.create()
                        .texOffs(24, 29).addBox(-4.0F, -1.5F, -2.0F, 8.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, -4.0F, -3.4F));
        head.addOrReplaceChild("forelock", CubeListBuilder.create()
                        .texOffs(66, 27).addBox(-2.5F, -2.0F, -1.4F, 5.0F, 6.0F, 2.0F),
                PartPose.offset(0.0F, -3.6F, -6.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(50, 52).addBox(-6.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-3.4F, -1.6F, 1.0F, 0.0F, 0.35F, -0.38F));
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-3.0F, -4.4F, -1.6F, -0.95F, 0.0F, 0.0F));
        PartDefinition rightHorn1 = rightHorn.addOrReplaceChild("right_horn1", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.95F));
        PartDefinition rightHorn2 = rightHorn1.addOrReplaceChild("right_horn2", CubeListBuilder.create()
                        .texOffs(103, 49).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, 0.95F));
        PartDefinition rightHorn3 = rightHorn2.addOrReplaceChild("right_horn3", CubeListBuilder.create()
                        .texOffs(119, 35).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, 0.95F));
        rightHorn3.addOrReplaceChild("right_horn4", CubeListBuilder.create()
                        .texOffs(89, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, 0.5F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(50, 52).addBox(0.0F, -1.5F, -0.5F, 6.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(3.4F, -1.6F, 1.0F, 0.0F, -0.35F, 0.38F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create(),
                PartPose.offsetAndRotation(3.0F, -4.4F, -1.6F, -0.95F, 0.0F, 0.0F));
        PartDefinition leftHorn1 = leftHorn.addOrReplaceChild("left_horn1", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.95F));
        PartDefinition leftHorn2 = leftHorn1.addOrReplaceChild("left_horn2", CubeListBuilder.create()
                        .mirror().texOffs(103, 49).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, -0.95F));
        PartDefinition leftHorn3 = leftHorn2.addOrReplaceChild("left_horn3", CubeListBuilder.create()
                        .mirror().texOffs(119, 35).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, -0.95F));
        leftHorn3.addOrReplaceChild("left_horn4", CubeListBuilder.create()
                        .mirror().texOffs(89, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.05F, 0.0F, 0.0F, -0.5F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                        .texOffs(116, 46).addBox(-1.5F, 5.0F, -1.5F, 3.0F, 15.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 17.4F, 0.16F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 13.0F, 6.0F),
                PartPose.offset(-3.8F, 3.0F, -10.0F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(109, 23).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                        .texOffs(89, 0).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(102, 0).addBox(-2.0F, -5.0F, -4.0F, 4.0F, 15.0F, 8.0F),
                PartPose.offset(-3.6F, 2.0F, 13.8F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(73, 67).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(89, 0).addBox(-2.0F, 10.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 9.0F, 1.6F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 48).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 13.0F, 6.0F),
                PartPose.offset(3.8F, 3.0F, -10.0F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(109, 23).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                        .texOffs(89, 0).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(102, 0).addBox(-2.0F, -5.0F, -4.0F, 4.0F, 15.0F, 8.0F),
                PartPose.offset(3.6F, 2.0F, 13.8F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(73, 67).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(89, 0).addBox(-2.0F, 10.0F, -2.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 9.0F, 1.6F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A gazelle: slight, long-legged and long-necked, with ringed horns leaning back. Texture 64x64. */
    static LayerDefinition gazelle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -1.0F, -9.0F, 8.0F, 10.0F, 9.0F)
                        .texOffs(0, 19).addBox(-4.5F, -0.8F, -1.0F, 9.0F, 9.0F, 9.0F)
                        .texOffs(0, 37).addBox(-4.0F, -2.0F, 7.0F, 8.0F, 10.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(36, 19).addBox(-2.5F, -10.0F, -2.5F, 5.0F, 12.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -7.0F, 0.42F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(35, 45).addBox(-3.0F, -4.0F, -5.0F, 6.0F, 7.0F, 7.0F)
                        .texOffs(0, 53).addBox(-2.0F, -1.8F, -10.0F, 4.0F, 4.0F, 6.0F)
                        .texOffs(42, 37).addBox(-1.5F, -1.4F, -11.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -9.6F, -0.6F, 0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(25, 0).addBox(-1.5F, -6.0F, -0.5F, 3.0F, 6.0F, 1.0F)
                        .texOffs(46, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-2.4F, -3.0F, 0.6F, 0.15F, 0.3F, -0.95F));
        PartDefinition rightHorn1 = head.addOrReplaceChild("right_horn1", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-1.5F, -3.6F, -1.4F, -0.75F, 0.0F, -0.12F));
        PartDefinition rightHorn2 = rightHorn1.addOrReplaceChild("right_horn2", CubeListBuilder.create()
                        .texOffs(27, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, -0.45F, 0.0F, -0.14F));
        rightHorn2.addOrReplaceChild("right_horn3", CubeListBuilder.create()
                        .texOffs(33, 0).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.7F, 0.0F, 0.2F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(25, 0).addBox(-1.5F, -6.0F, -0.5F, 3.0F, 6.0F, 1.0F)
                        .texOffs(46, 0).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(2.4F, -3.0F, 0.6F, 0.15F, -0.3F, 0.95F));
        PartDefinition leftHorn1 = head.addOrReplaceChild("left_horn1", CubeListBuilder.create()
                        .mirror().texOffs(0, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(1.5F, -3.6F, -1.4F, -0.75F, 0.0F, 0.12F));
        PartDefinition leftHorn2 = leftHorn1.addOrReplaceChild("left_horn2", CubeListBuilder.create()
                        .mirror().texOffs(27, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, -0.45F, 0.0F, 0.14F));
        leftHorn2.addOrReplaceChild("left_horn3", CubeListBuilder.create()
                        .mirror().texOffs(33, 0).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -3.6F, 0.05F, 0.7F, 0.0F, -0.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -0.6F, 12.6F, 0.2F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(28, 37).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 11.0F, 4.0F),
                PartPose.offset(-2.4F, 8.0F, -6.0F));
        rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(52, 12).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F)
                        .texOffs(52, 37).addBox(-1.04F, 7.4F, -1.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-1.5F, -5.0F, -3.0F, 3.0F, 13.0F, 6.0F),
                PartPose.offset(-2.4F, 7.0F, 9.6F));
        rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F)
                        .texOffs(52, 37).addBox(-1.04F, 7.8F, -1.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 7.6F, 1.2F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(28, 37).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 11.0F, 4.0F),
                PartPose.offset(2.4F, 8.0F, -6.0F));
        leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(52, 12).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 9.0F, 2.0F)
                        .texOffs(52, 37).addBox(-1.04F, 7.4F, -1.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(34, 0).addBox(-1.5F, -5.0F, -3.0F, 3.0F, 13.0F, 6.0F),
                PartPose.offset(2.4F, 7.0F, 9.6F));
        leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(52, 0).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 10.0F, 2.0F)
                        .texOffs(52, 37).addBox(-1.04F, 7.8F, -1.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 7.6F, 1.2F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A spotted hyena: all neck and shoulder, sloping to low hindquarters. Its parts are named as a cat's are. Texture 128x128. */
    static LayerDefinition hyena() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -6.0F, -15.0F, 11.0F, 14.0F, 13.0F)
                        .texOffs(48, 0).addBox(-5.0F, -4.2F, -3.0F, 10.0F, 12.0F, 11.0F)
                        .texOffs(81, 21).addBox(-4.5F, -2.0F, 6.0F, 9.0F, 11.0F, 9.0F)
                        .texOffs(68, 41).addBox(-1.5F, -9.0F, -15.1F, 3.0F, 5.0F, 13.0F)
                        .texOffs(100, 41).addBox(-1.0F, -6.4F, -2.6F, 2.0F, 4.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(114, 36).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 14.6F, -1.15F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(87, 41).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.15F, 0.0F, 0.0F));
        tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(79, 0).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.4F, 0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.0F, -5.0F, -9.0F, 8.0F, 10.0F, 11.0F)
                        .texOffs(29, 42).addBox(-1.45F, -8.0F, -7.6F, 3.0F, 4.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -13.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-5.0F, -5.0F, -8.0F, 10.0F, 9.0F, 9.0F)
                        .texOffs(53, 42).addBox(-3.0F, -0.8F, -15.0F, 6.0F, 4.0F, 8.0F)
                        .texOffs(47, 6).addBox(-2.0F, -1.3F, -15.5F, 4.0F, 2.0F, 2.0F)
                        .texOffs(9, 0).addBox(-2.4F, 2.9F, -14.4F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(9, 0).addBox(1.4F, 2.9F, -14.4F, 1.0F, 2.0F, 1.0F)
                        .mirror(false).texOffs(0, 50).addBox(-5.5F, -1.0F, -5.6F, 11.0F, 6.0F, 5.0F),
                PartPose.offset(0.0F, -7.0F, -19.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(44, 54).addBox(-2.5F, -0.2F, -8.2F, 5.0F, 2.0F, 9.0F),
                PartPose.offset(0.0F, 3.2F, -6.4F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(47, 0).addBox(-2.5F, -5.0F, -0.5F, 5.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-4.0F, -3.6F, -2.6F, -0.05F, 0.35F, -0.55F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(47, 0).addBox(-2.5F, -5.0F, -0.5F, 5.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(4.0F, -3.6F, -2.6F, -0.05F, -0.35F, 0.55F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(63, 23).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 14.0F, 5.0F),
                PartPose.offset(-3.6F, 2.0F, -10.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(108, 21).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(41, 23).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 12.0F, 7.0F),
                PartPose.offset(-3.0F, 5.0F, 10.8F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(35, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 7.5F, 1.0F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(108, 21).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 8.5F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(63, 23).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 14.0F, 5.0F),
                PartPose.offset(3.6F, 2.0F, -10.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 11.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(108, 21).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(41, 23).addBox(-2.0F, -4.0F, -3.0F, 4.0F, 12.0F, 7.0F),
                PartPose.offset(3.0F, 5.0F, 10.8F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(35, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offset(0.0F, 7.5F, 1.0F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(108, 21).addBox(-2.0F, 0.0F, -3.4F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 8.5F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** A cheetah: deep-chested, slim and long-legged, with a cub's mantle and a grown one's crest down its nape. Texture 128x128. */
    static LayerDefinition cheetah() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -9.0F, -16.0F, 9.0F, 12.0F, 12.0F)
                        .texOffs(42, 39).addBox(-3.5F, -8.0F, -5.0F, 7.0F, 8.0F, 14.0F)
                        .texOffs(94, 0).addBox(-4.0F, -9.0F, 6.0F, 8.0F, 10.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(96, 55).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 14.4F, -0.95F, 0.0F, 0.0F));
        PartDefinition tail2 = tail.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 58).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.05F, 0.0F, 8.5F, 0.3F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(22, 58).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(-0.05F, 0.0F, 8.5F, 0.3F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(35, 61).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.05F, 0.0F, 8.5F, 0.35F, 0.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(84, 39).addBox(-3.0F, -3.5F, -9.0F, 6.0F, 7.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, -13.0F, -0.72F, 0.0F, 0.0F));
        body.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, 0.0F, 7.0F, 4.0F, 30.0F)
                        .texOffs(46, 6).addBox(-5.0F, -0.6F, 1.0F, 10.0F, 5.0F, 28.0F),
                PartPose.offset(0.0F, -9.0F, -15.9F));
        body.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(30, 34).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 3.0F, 9.0F),
                PartPose.offset(0.0F, -9.0F, -15.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(94, 19).addBox(-4.5F, -4.0F, -7.0F, 9.0F, 8.0F, 7.0F)
                        .texOffs(58, 0).addBox(-2.5F, 1.0F, -10.0F, 5.0F, 3.0F, 3.0F)
                        .texOffs(16, 0).addBox(-1.5F, 0.6F, -10.4F, 3.0F, 2.0F, 2.0F)
                        .texOffs(26, 0).addBox(-1.3F, 3.7F, -9.2F, 1.0F, 2.0F, 1.0F)
                        .mirror().texOffs(26, 0).addBox(0.3F, 3.7F, -9.2F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -11.5F, -19.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-2.0F, -0.2F, -3.7F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 4.0F, -6.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(86, 0).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 1.0F, 1.0F)
                        .texOffs(44, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-3.7F, -3.5F, -2.94F, -0.05F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_whiskers", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(-2.4F, 2.0F, -8.8F, 0.0F, 0.5F, 0.0F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .mirror().texOffs(86, 0).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 1.0F, 1.0F)
                        .texOffs(44, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(3.7F, -3.5F, -2.94F, -0.05F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_whiskers", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(0.0F, -1.0F, 0.0F, 4.0F, 4.0F, 0.0F, ONE_FACE),
                PartPose.offsetAndRotation(2.4F, 2.0F, -8.8F, 0.0F, -0.5F, 0.0F));
        PartDefinition rightFrontLeg = parts.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 17.0F, 6.0F),
                PartPose.offset(-2.9F, -5.0F, -11.5F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(114, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 15.0F, 0.0F));
        rightFrontShin.addOrReplaceChild("right_front_paw", CubeListBuilder.create()
                        .texOffs(44, 23).addBox(-2.0F, 0.0F, -3.3F, 4.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition rightHindLeg = parts.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 18.0F, 8.0F),
                PartPose.offset(-2.5F, -5.0F, 9.5F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(84, 55).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 15.0F, 1.8F));
        rightHindShin.addOrReplaceChild("right_hind_paw", CubeListBuilder.create()
                        .texOffs(44, 23).addBox(-2.0F, 0.0F, -2.4F, 4.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition leftFrontLeg = parts.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .mirror().texOffs(44, 0).addBox(-2.0F, -1.0F, -3.0F, 4.0F, 17.0F, 6.0F),
                PartPose.offset(2.9F, -5.0F, -11.5F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .mirror().texOffs(114, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 15.0F, 0.0F));
        leftFrontShin.addOrReplaceChild("left_front_paw", CubeListBuilder.create()
                        .mirror().texOffs(44, 23).addBox(-2.0F, 0.0F, -3.3F, 4.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition leftHindLeg = parts.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .mirror().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 18.0F, 8.0F),
                PartPose.offset(2.5F, -5.0F, 9.5F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .mirror().texOffs(84, 55).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 13.0F, 3.0F),
                PartPose.offset(0.0F, 15.0F, 1.8F));
        leftHindShin.addOrReplaceChild("left_hind_paw", CubeListBuilder.create()
                        .mirror().texOffs(44, 23).addBox(-2.0F, 0.0F, -2.4F, 4.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
