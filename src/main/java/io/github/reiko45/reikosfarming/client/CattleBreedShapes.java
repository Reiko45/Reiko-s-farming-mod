package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The builds of the cattle that aren't built like the others: the humps, dewlaps, ears and horns of the zebu and the Ankole-Watusi, and
 * a Highland's shaggy coat. Each is {@link CattleFeaturesModel}'s shape with parts of its own added, or put in the place of the
 * common ones. Their textures have the common parts' at the top and their own below.
 */
final class CattleBreedShapes {
    private CattleBreedShapes() {
    }

    /** A Brahman: a great hump, a deep dewlap, long drooping ears and short horns curving up. */
    static LayerDefinition brahman() {
        MeshDefinition mesh = CattleFeaturesModel.shape();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.getChild("head");
        // A rounded forehead.
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(0, 80).addBox(-2.5F, -5.0F, -5.5F, 5.0F, 2.5F, 5.0F),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long ears hanging down and out.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 74).addBox(left ? 0.0F : -5.5F, -1.25F, -0.5F, 5.5F, 2.5F, 1.0F)
                            .texOffs(60, 68).addBox(left ? 5.5F : -6.5F, -0.75F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(3.8F * out, -2.6F, -2.2F, 0.15F, -0.1F * out, 1.0F * out));
            // Short horns curving up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 64).addBox(left ? 0.0F : -2.5F, -1.0F, -1.0F, 2.5F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(2.8F * out, -3.9F, -2.2F, 0.0F, -0.2F * out, -0.55F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 74).addBox(left ? 0.0F : -2.5F, -0.75F, -0.75F, 2.5F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(2.2F * out, 0.0F, 0.0F, 0.0F, -0.2F * out, -0.5F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 74).addBox(left ? 0.0F : -2.0F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.2F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.35F * out));
        }
        PartDefinition body = parts.getChild("body");
        // A great hump over the shoulders, leaning back.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(23, 64).addBox(-3.5F, -9.5F, 2.5F, 7.0F, 7.0F, 3.0F)
                        .texOffs(20, 80).addBox(-2.5F, -8.2F, 5.5F, 5.0F, 5.0F, 1.5F)
                        .texOffs(52, 68).addBox(-1.5F, -6.7F, 6.875F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        // A deep dewlap, from the throat to between the front legs.
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-1.0F, -13.0F, -10.5F, 2.0F, 6.0F, 9.5F)
                        .texOffs(43, 64).addBox(-0.75F, -8.0F, -9.5F, 1.5F, 6.0F, 3.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** A Gir: a domed forehead, very long ears, and horns that sweep down and back. */
    static LayerDefinition gir() {
        MeshDefinition mesh = CattleFeaturesModel.shape();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.getChild("head");
        // A domed forehead, bulging over the face.
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(21, 64).addBox(-3.5F, -5.0F, -6.6F, 7.0F, 4.0F, 6.0F)
                        .texOffs(19, 79).addBox(-2.5F, -6.0F, -5.6F, 5.0F, 1.0F, 4.5F),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Very long ears, hanging close to the face.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 74).addBox(left ? 0.0F : -7.5F, -1.25F, -0.5F, 7.5F, 2.5F, 1.0F)
                            .texOffs(58, 74).addBox(left ? 7.5F : -8.5F, -0.75F, -0.5F, 1.0F, 1.5F, 1.0F),
                    PartPose.offsetAndRotation(3.8F * out, -1.8F, -2.6F, -0.1F, 0.15F * out, 1.3F * out));
            // Horns that sweep out, down and back, and turn up at the tips.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(21, 74).addBox(left ? 0.0F : -3.5F, -1.0F, -1.0F, 3.5F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(3.0F * out, -2.4F, -1.8F, 0.0F, -0.7F * out, 0.35F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(49, 74).addBox(left ? 0.0F : -3.0F, -0.75F, -0.75F, 3.0F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(3.2F * out, 0.0F, 0.0F, 0.0F, -0.75F * out, -0.35F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 79).addBox(left ? 0.0F : -2.5F, -0.5F, -0.5F, 2.5F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(2.7F * out, 0.0F, 0.0F, 0.0F, 0.2F * out, -1.1F * out));
        }
        PartDefinition body = parts.getChild("body");
        // A hump over the shoulders.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(47, 64).addBox(-3.0F, -9.5F, 2.5F, 6.0F, 6.5F, 2.5F)
                        .texOffs(8, 79).addBox(-2.0F, -8.2F, 4.875F, 4.0F, 4.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        // Its dewlap.
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-1.0F, -13.0F, -9.5F, 2.0F, 6.0F, 8.5F)
                        .texOffs(0, 79).addBox(-0.75F, -8.0F, -9.0F, 1.5F, 5.0F, 2.5F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** A Nelore: a hump, a thin dewlap, short level ears and stubby horns. */
    static LayerDefinition nelore() {
        MeshDefinition mesh = CattleFeaturesModel.shape();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.getChild("head");
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short, pointed ears held out level.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(37, 70).addBox(left ? -0.5F : -3.5F, -0.75F, -0.5F, 4.0F, 1.5F, 1.0F)
                            .texOffs(48, 68).addBox(left ? 3.4F : -4.4F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.9F * out, -2.4F, -2.0F, 0.1F, -0.35F * out, 0.05F * out));
            // Short, stubby horns.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 64).addBox(left ? 0.0F : -2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(2.4F * out, -3.8F, -2.2F, 0.0F, -0.15F * out, -1.0F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 64).addBox(left ? 0.0F : -1.5F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(1.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.3F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 68).addBox(left ? 0.0F : -1.0F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(1.3F * out, 0.0F, 0.0F, 0.0F, 0.0F, -0.1F * out));
        }
        PartDefinition body = parts.getChild("body");
        // A hump over the shoulders.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(19, 64).addBox(-3.0F, -9.5F, 2.375F, 6.0F, 6.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(37, 64).addBox(-2.0F, -8.2F, 5.125F, 4.0F, 4.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        // A thin dewlap.
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-0.75F, -12.5F, -9.5F, 1.5F, 5.5F, 8.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 80);
    }

    /** An Ankole-Watusi: a small hump, and horns as wide as the cow is long. */
    static LayerDefinition watusi() {
        MeshDefinition mesh = CattleFeaturesModel.shape();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.getChild("head");
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The biggest horns of any cow: thick at the root, out and up in a lyre as wide as the cow is long.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 64).addBox(left ? 0.0F : -6.0F, -2.0F, -2.0F, 6.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(2.4F * out, -3.4F, -2.6F, 0.0F, -0.25F * out, -0.32F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 76).addBox(left ? 0.0F : -6.0F, -1.75F, -1.75F, 6.0F, 3.5F, 3.5F),
                    PartPose.offsetAndRotation(5.6F * out, 0.0F, 0.0F, 0.0F, -0.05F * out, -0.28F * out));
            PartDefinition hornUpper = hornMiddle.addOrReplaceChild(side + "horn_upper", CubeListBuilder.create().mirror(left)
                            .texOffs(19, 76).addBox(left ? 0.0F : -5.5F, -1.25F, -1.25F, 5.5F, 2.5F, 2.5F),
                    PartPose.offsetAndRotation(5.6F * out, 0.0F, 0.0F, 0.0F, 0.05F * out, -0.36F * out));
            PartDefinition hornTip = hornUpper.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(51, 64).addBox(left ? 0.0F : -4.5F, -0.75F, -0.75F, 4.5F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(5.2F * out, 0.0F, 0.0F, 0.0F, 0.1F * out, -0.4F * out));
            hornTip.addOrReplaceChild(side + "horn_point", CubeListBuilder.create().mirror(left)
                            .texOffs(51, 67).addBox(left ? 0.0F : -3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(4.2F * out, 0.0F, 0.0F, 0.0F, 0.1F * out, -0.3F * out));
        }
        PartDefinition body = parts.getChild("body");
        // A small hump over the shoulders.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(37, 64).addBox(-2.5F, -9.5F, 2.375F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        // A thin dewlap.
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-0.75F, -12.5F, -9.0F, 1.5F, 5.0F, 7.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 96);
    }

    /** A Highland: long shaggy hair, a forelock down over its eyes, and long horns. */
    static LayerDefinition highland() {
        MeshDefinition mesh = CattleFeaturesModel.shape();
        PartDefinition parts = mesh.getRoot();
        PartDefinition head = parts.getChild("head");
        // A thick forelock, down over its eyes.
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(0, 113).addBox(-4.5F, -5.35F, -7.2F, 9.0F, 7.5F, 5.0F, new CubeDeformation(-0.1F, -0.15F, -0.2F)),
                PartPose.ZERO);
        // Long hair on its cheeks.
        head.addOrReplaceChild("cheeks", CubeListBuilder.create()
                        .texOffs(28, 113).addBox(-4.5F, -1.0F, -3.45F, 9.0F, 7.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F)),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Ears with a fringe hanging from them.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 126).addBox(left ? -0.5F : -4.0F, -1.0F, -0.5F, 4.5F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(4.0F * out, -2.0F, -1.6F, 0.12F, -0.3F * out, 0.25F * out));
            // Long horns that sweep out, forward and up.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(11, 126).addBox(left ? 0.0F : -5.5F, -1.0F, -1.0F, 5.5F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(3.0F * out, -3.4F, -3.0F, 0.0F, -0.05F * out, -0.1F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 126).addBox(left ? 0.0F : -4.5F, -0.75F, -0.75F, 4.5F, 1.5F, 1.5F),
                    PartPose.offsetAndRotation(5.2F * out, 0.0F, 0.0F, 0.0F, 0.35F * out, -0.3F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 98).addBox(left ? 0.0F : -4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(4.2F * out, 0.0F, 0.0F, 0.0F, 0.1F * out, -0.85F * out));
        }
        PartDefinition body = parts.getChild("body");
        // A long coat over its back and sides, hanging below the belly.
        body.addOrReplaceChild("coat", CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-6.75F, -10.75F, -10.1F, 13.5F, 19.5F, 14.0F, new CubeDeformation(-0.15F, -0.15F, -0.2F)),
                PartPose.ZERO);
        // And from its chest.
        body.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(22, 98).addBox(-3.5F, -12.2F, -9.5F, 7.0F, 4.0F, 9.0F),
                PartPose.ZERO);
        for (String leg : new String[] {"right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg"}) {
            // Shaggy down to the knee.
            parts.getChild(leg).addOrReplaceChild("shag", CubeListBuilder.create()
                            .texOffs(0, 98).addBox(-2.75F, -1.0F, -2.75F, 5.5F, 9.5F, 5.5F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                    PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 144);
    }
}
