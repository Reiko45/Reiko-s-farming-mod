package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDE_FACE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import io.github.reiko45.reikosfarming.reindeer.ReindeerSledEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A reindeer: a stocky deer with a pale neck and a long mane under it, a broad furry muzzle, white socks over wide hooves, and antlers in a
 * great C, with a flat "shovel" over its nose on one side. Between the shafts it wears a harness, and bells if its sled has them. Texture 128x128.
 */
public class ReindeerModel extends HoofedModel<ReindeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("reindeer"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.775F;

    private final ModelPart[] velvet;
    private final ModelPart[] hard;
    private final ModelPart udder;
    private final ModelPart[] harness;
    private final ModelPart bells;

    public ReindeerModel(ModelPart root) {
        super(root);
        this.velvet = new ModelPart[] {find("right_velvet"), find("left_velvet"), find("velvet_shovel")};
        this.hard = new ModelPart[] {find("right_hard"), find("left_hard"), find("hard_shovel")};
        this.udder = find("udder");
        this.harness = new ModelPart[] {find("collar"), find("girth")};
        this.bells = find("bells");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -6.5F, -11.6F, 11.0F, 13.0F, 9.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(38, 22).addBox(-5.5F, -5.9F, -3.5F, 11.0F, 11.0F, 8.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(0, 22).addBox(-5.5F, -6.7F, 3.7F, 11.0F, 12.0F, 8.0F, new CubeDeformation(-0.25F, -0.35F, -0.15F))
                        .texOffs(40, 0).addBox(-3.5F, -6.8F, -10.5F, 7.0F, 1.0F, 20.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(0, 57).addBox(-3.5F, -4.4F, -13.05F, 7.0F, 9.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.05F))
                        .texOffs(64, 57).addBox(-3.5F, -5.9F, 11.2F, 7.0F, 8.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 4.3F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(58, 42).addBox(-2.5F, -11.6F, -3.0F, 5.0F, 8.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                        .texOffs(94, 0).addBox(-3.5F, -6.8F, -4.0F, 7.0F, 9.0F, 8.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, -9.7F, 0.8F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(98, 42).addBox(-3.0F, -3.8F, -4.4F, 6.0F, 5.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                        .texOffs(46, 57).addBox(-2.0F, -2.4F, -8.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(34, 68).addBox(-2.5F, -2.8F, -10.5F, 5.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -10.4F, -1.4F, -0.62F, 0.0F, 0.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 76).addBox(-1.5F, -3.5F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                            .texOffs(122, 17).addBox(-1.0F, -4.75F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.45F, -0.1F)),
                    PartPose.offsetAndRotation(2.3F * out, -2.8F, 0.9F, -0.15F, -0.4F * out, 1.12F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 68).addBox(-1.5F, -0.55F, -5.6F, 3.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.45F, 0.0F)),
                PartPose.offset(0.0F, 1.0F, -3.6F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Antlers in a great C, up and back and forward again; cows carry them too.
            PartDefinition hard = head.addOrReplaceChild(side + "hard", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 57).addBox(-1.0F, -5.8F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.25F, -0.4F, -0.25F)),
                    PartPose.offsetAndRotation(1.5F * out, -3.8F, -0.2F, -1.05F, 0.0F, 0.52F * out));
            PartDefinition hardTine00 = hard.addOrReplaceChild(side + "hard_tine_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 42).addBox(-0.5F, -4.6F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 1.45F, 0.0F, 0.1F * out));
            hardTine00.addOrReplaceChild(side + "hard_point_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 13).addBox(-0.5F, -2.6F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, -4.1F, 0.0F, -0.6F, 0.0F, 0.0F));
            PartDefinition hard1 = hard.addOrReplaceChild(side + "hard_1", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 68).addBox(-1.0F, -5.5F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.3F, 0.0F, -0.1F * out));
            hard1.addOrReplaceChild(side + "hard_tine_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 17).addBox(-0.5F, -2.4F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.05F, -0.4F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, -1.2F, 0.0F, 0.1F * out));
            PartDefinition hard2 = hard1.addOrReplaceChild(side + "hard_2", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 68).addBox(-1.0F, -5.2F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.35F, -0.4F, -0.35F)),
                    PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.55F, 0.0F, -0.16F * out));
            PartDefinition hard3 = hard2.addOrReplaceChild(side + "hard_3", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 68).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, 0.5F, 0.0F, -0.12F * out));
            hard3.addOrReplaceChild(side + "hard_tine_3_0", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 48).addBox(-0.5F, -3.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, -0.1F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -1.4F, 0.0F, -1.0F, 0.0F, -0.05F * out));
            hard3.addOrReplaceChild(side + "hard_tine_3_1", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 57).addBox(-0.5F, -3.8F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, -0.62F, 0.0F, -0.12F * out));
            hard3.addOrReplaceChild(side + "hard_4", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 76).addBox(-0.5F, -3.6F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.25F, 0.0F, -0.12F * out));
        }
        // The shovel: a flat tine over its nose, on one side.
        head.addOrReplaceChild("hard_shovel", CubeListBuilder.create()
                        .texOffs(18, 57).addBox(-0.5F, -4.0F, -5.6F, 1.0F, 5.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(-0.9F, -3.9F, -1.0F, 0.3F, 0.1F, 0.1F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The same in velvet.
            PartDefinition velvet = head.addOrReplaceChild(side + "velvet", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 57).addBox(-1.5F, -4.044F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.4375F, -0.106F, -0.4375F)),
                    PartPose.offsetAndRotation(1.5F * out, -3.8F, -0.2F, -1.05F, 0.0F, 0.52F * out));
            PartDefinition velvetTine00 = velvet.addOrReplaceChild(side + "velvet_tine_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 68).addBox(-1.0F, -3.484F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.325F, -0.316F, -0.325F)),
                    PartPose.offsetAndRotation(0.0F, -1.44F, 0.0F, 1.45F, 0.0F, 0.1F * out));
            velvetTine00.addOrReplaceChild(side + "velvet_point_0_0", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 17).addBox(-1.0F, -1.764F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.41F, 0.014F, -0.41F)),
                    PartPose.offsetAndRotation(0.0F, -2.868F, 0.0F, -0.6F, 0.0F, 0.0F));
            PartDefinition velvet1 = velvet.addOrReplaceChild(side + "velvet_1", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 68).addBox(-1.0F, -4.244F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.055F, -0.356F, -0.055F)),
                    PartPose.offsetAndRotation(0.0F, -3.488F, 0.0F, 0.3F, 0.0F, -0.1F * out));
            velvet1.addOrReplaceChild(side + "velvet_tine_1_0", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 17).addBox(-1.0F, -1.62F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3925F, -0.18F, -0.3925F)),
                    PartPose.offsetAndRotation(0.0F, -2.88F, 0.0F, -1.2F, 0.0F, 0.1F * out));
            PartDefinition velvet2 = velvet1.addOrReplaceChild(side + "velvet_2", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 76).addBox(-1.0F, -3.528F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.1225F, -0.072F, -0.1225F)),
                    PartPose.offsetAndRotation(0.0F, -3.488F, 0.0F, 0.55F, 0.0F, -0.16F * out));
            PartDefinition velvet3 = velvet2.addOrReplaceChild(side + "velvet_3", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 76).addBox(-1.0F, -3.384F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.19F, -0.216F, -0.19F)),
                    PartPose.offsetAndRotation(0.0F, -3.056F, 0.0F, 0.5F, 0.0F, -0.12F * out));
            velvet3.addOrReplaceChild(side + "velvet_tine_3_0", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 76).addBox(-1.0F, -2.696F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.3925F, -0.104F, -0.3925F)),
                    PartPose.offsetAndRotation(0.0F, -1.008F, 0.0F, -1.0F, 0.0F, -0.05F * out));
            velvet3.addOrReplaceChild(side + "velvet_tine_3_1", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 76).addBox(-1.0F, -2.768F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.3925F, -0.032F, -0.3925F)),
                    PartPose.offsetAndRotation(0.0F, -2.592F, 0.0F, -0.62F, 0.0F, -0.12F * out));
            velvet3.addOrReplaceChild(side + "velvet_4", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 76).addBox(-1.0F, -2.596F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2925F, 0.096F, -0.2925F)),
                    PartPose.offsetAndRotation(0.0F, -2.768F, 0.0F, 0.25F, 0.0F, -0.12F * out));
        }
        head.addOrReplaceChild("velvet_shovel", CubeListBuilder.create()
                        .texOffs(64, 68).addBox(-1.0F, -2.2F, -3.5F, 2.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.15F, -0.05F)),
                PartPose.offsetAndRotation(-0.9F, -3.9F, -1.0F, 0.3F, 0.1F, 0.1F));
        // The long white hair down its throat.
        neck.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(80, 42).addBox(-3.0F, -8.1F, -5.5F, 6.0F, 11.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(124, 0).addBox(0.0F, -8.4F, -6.8F, 0.0F, 10.4F, 1.9F, SIDE_FACE),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // Its harness: a collar, a girth, and bells if the sled has them.
        neck.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(20, 42).addBox(-4.0F, -1.6F, -6.0F, 8.0F, 3.0F, 11.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, -0.6F, 0.2F));
        neck.addOrReplaceChild("bells", CubeListBuilder.create()
                        .texOffs(110, 17).addBox(-3.2F, 0.4F, -6.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F))
                        .texOffs(110, 17).addBox(-1.0F, 0.4F, -7.1F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F))
                        .texOffs(110, 17).addBox(1.2F, 0.4F, -6.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F))
                        .texOffs(110, 17).addBox(-4.9F, 0.4F, -4.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F))
                        .texOffs(110, 17).addBox(2.9F, 0.4F, -4.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.35F, -0.3F, -0.35F)),
                PartPose.offset(0.0F, -0.6F, 0.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(76, 68).addBox(-1.5F, -0.7F, -0.9F, 3.0F, 5.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -5.9F, 11.9F, 0.3F, 0.0F, 0.0F));
        body.addOrReplaceChild("girth", CubeListBuilder.create()
                        .texOffs(98, 22).addBox(-6.0F, -6.6F, -5.9F, 12.0F, 13.0F, 3.0F, new CubeDeformation(0.05F, -0.25F, -0.25F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(102, 68).addBox(-2.0F, -0.6F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 5.0F, 5.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 42).addBox(-2.0F, -3.42F, -3.0F, 4.0F, 9.0F, 6.0F, new CubeDeformation(-0.25F, 0.0F, -0.3F))
                            .texOffs(32, 76).addBox(-1.5F, 4.68F, -2.0F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offset(3.5F * out, 10.62F, -8.5F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 76).addBox(-1.5F, -0.75F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.05F, -0.05F))
                            .texOffs(80, 57).addBox(-1.5F, 0.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.35F)),
                    PartPose.offset(0.0F, 5.58F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 76).addBox(-2.0F, 0.0F, -2.32F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offset(0.0F, 5.8F, 0.0F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 22).addBox(-2.0F, -4.04F, -3.5F, 4.0F, 10.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                            .texOffs(32, 57).addBox(-1.5F, 4.584F, -1.35F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.376F, 0.0F)),
                    PartPose.offset(3.4F * out, 5.992F, 7.7F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 68).addBox(-1.5F, -1.4F, -1.75F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.4F, -0.35F))
                            .texOffs(92, 57).addBox(-1.5F, 0.8F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.35F, 0.0F, -0.2F)),
                    PartPose.offset(0.0F, 9.408F, 1.3F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 76).addBox(-2.0F, 0.0F, -2.32F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offset(0.0F, 6.6F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ReindeerEntity reindeer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        ReindeerSledEntity sled = reindeer.sled();
        if (sled != null) {
            // A rider's legs don't move; a reindeer's in the traces keep pace with the sled (see ReindeerEntity#rideTick).
            limbSwing = reindeer.walkAnimation.position(partialTick);
            limbSwingAmount = Math.min(1.0F, reindeer.walkAnimation.speed(partialTick));
        }
        move(reindeer, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, 0.9F);
        ReindeerEntity.Antlers antlers = young ? ReindeerEntity.Antlers.NONE : reindeer.getAntlers();
        show(antlers == ReindeerEntity.Antlers.VELVET, velvet);
        show(antlers == ReindeerEntity.Antlers.HARD, hard);
        show(!young, udder);
        show(sled != null, harness);
        show(sled != null && sled.hasBells(), bells);
    }
}
