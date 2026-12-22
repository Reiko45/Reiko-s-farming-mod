package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smallhunter.RedPandaEntity;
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
 * A red panda: round-faced and rusty red, with white ears and cheeks, black legs and a great ringed tail. It ambles along, sits up to
 * strip bamboo, sleeps with its tail round its nose, goes up trunks, and stands with its arms in the air to frighten people. Its renderer
 * draws it at {@value #SCALE}. Texture 128x64.
 */
public class RedPandaModel extends PartsModel<RedPandaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("red_panda"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.58F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] ears;
    private final ModelPart[] arms;
    private final ModelPart[] legs;
    private final ModelPart[] tail = new ModelPart[4];

    public RedPandaModel(ModelPart root) {
        super(root);
        body = find("body");
        head = find("head");
        ears = pair("ear");
        arms = pair("arm");
        legs = pair("leg");
        for (int i = 0; i < tail.length; i++) {
            tail[i] = find("tail" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // A plump, soft trunk.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(70, 0).addBox(-4.0F, -4.0F, -7.5F, 8.0F, 8.0F, 8.0F)
                        .texOffs(0, 0).addBox(-4.5F, -4.5F, -0.5F, 9.0F, 9.0F, 9.0F),
                PartPose.offset(0.0F, 13.5F, 0.0F));
        // A thick tail as long as the rest of it, ringed in red and buff.
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(96, 12).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -1.8F, 7.8F, -0.25F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(30, 16).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.7F, 0.05F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(50, 16).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.7F, 0.15F, 0.0F, 0.0F));
        tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(70, 16).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.7F, 0.2F, 0.0F, 0.0F));
        // A broad, round head: big pointed ears edged in white, wide cheek ruffs and a short white muzzle.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 9.0F, 7.0F)
                        .texOffs(27, 0).addBox(-2.0F, 0.0F, -8.5F, 4.0F, 3.0F, 3.0F)
                        .texOffs(0, 0).addBox(-1.0F, -0.4F, -9.1F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.02F))
                        .texOffs(0, 18).addBox(-4.0F, -5.8F, -5.0F, 8.0F, 1.0F, 5.0F),
                PartPose.offset(0.0F, 10.5F, -7.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(44, 16).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-4.0F, -4.3F, -2.4F, 0.0F, 0.3F, -0.38F));
        head.addOrReplaceChild("right_ruff", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-2.0F, 0.0F, -0.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(-4.6F, -1.8F, -4.2F, 0.0F, 0.4F, 0.18F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(44, 16).mirror().addBox(-2.0F, -4.0F, -0.5F, 4.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(4.0F, -4.3F, -2.4F, 0.0F, -0.3F, 0.38F));
        head.addOrReplaceChild("left_ruff", CubeListBuilder.create()
                        .texOffs(118, 0).mirror().addBox(0.0F, 0.0F, -0.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(4.6F, -1.8F, -4.2F, 0.0F, -0.4F, -0.18F));
        // Black legs, turned in a little, with furry soles.
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(116, 9).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.15F))
                        .texOffs(85, 21).addBox(-1.5F, 6.5F, -3.0F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.2F)),
                PartPose.offset(-2.7F, 15.5F, -4.7F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(102, 0).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 7.0F, 5.0F, new CubeDeformation(0.3F))
                        .texOffs(63, 0).addBox(-1.5F, 4.0F, -0.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.1F))
                        .texOffs(85, 21).addBox(-1.5F, 7.0F, -2.7F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.2F)),
                PartPose.offset(-2.9F, 15.0F, 5.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(116, 9).mirror().addBox(-1.5F, -2.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.15F))
                        .texOffs(85, 21).addBox(-1.5F, 6.5F, -3.0F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.2F)),
                PartPose.offset(2.7F, 15.5F, -4.7F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(102, 0).mirror().addBox(-1.5F, -2.0F, -2.5F, 3.0F, 7.0F, 5.0F, new CubeDeformation(0.3F))
                        .texOffs(63, 0).addBox(-1.5F, 4.0F, -0.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.1F))
                        .texOffs(85, 21).addBox(-1.5F, 7.0F, -2.7F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.2F)),
                PartPose.offset(2.9F, 15.0F, 5.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(RedPandaEntity panda, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        show(!panda.isAsleep(), legs);
        if (panda.isAsleep()) {
            sleep(ageInTicks);
        } else if (panda.isStanding()) {
            stand(ageInTicks);
            look(head, netHeadYaw * 0.5F, headPitch * 0.5F);
        } else if (panda.isClimbing()) {
            climb(panda, ageInTicks);
        } else if (panda.isInSittingPose() || panda.isEating()) {
            sit(panda, ageInTicks);
            look(head, netHeadYaw, headPitch);
        } else {
            walk(limbSwing, limbSwingAmount, ageInTicks);
            look(head, netHeadYaw, headPitch);
        }
    }

    private void walk(float limbSwing, float limbSwingAmount, float ageInTicks) {
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.75F;
        for (int i = 0; i < 2; i++) {
            float swing = Mth.cos(stride + i * Mth.PI) * amount;
            arms[i].xRot = swing * 0.9F;
            legs[i].xRot = -swing * 0.9F;
        }
        body.zRot = Mth.sin(stride) * 0.05F * amount;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(ageInTicks * 0.06F - i * 0.7F) * 0.1F + Mth.sin(stride - i * 0.6F) * 0.08F * amount;
        }
        // An ear flicks now and then.
        ears[0].xRot = Math.max(0.0F, Mth.sin(ageInTicks * 0.09F) - 0.95F) * 8.0F;
    }

    /** Up on its hind legs with its arms in the air: terrible to behold. */
    private void stand(float ageInTicks) {
        float sway = Mth.sin(ageInTicks * 0.35F);
        at(body, 0.0F, 13.5F, 3.0F);
        turn(body, -1.45F, 0.0F, sway * 0.03F);
        at(head, 0.0F, 5.5F, 1.2F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            at(arms[i], 3.6F * side, 9.0F, 1.0F);
            turn(arms[i], -2.6F + sway * 0.12F, 0.0F, (0.35F + sway * 0.05F) * side);
            at(legs[i], 2.6F * side, 15.0F, 3.5F);
            turn(legs[i], -0.1F, -0.2F * side, 0.0F);
        }
        turn(tail[0], 1.2F, 0.0F, 0.0F);
        turn(tail[1], 0.2F, 0.3F, 0.0F);
    }

    /** Sat on its rump, its tail round it, its paws at its mouth when it's eating. */
    private void sit(RedPandaEntity panda, float ageInTicks) {
        at(body, 0.0F, 16.0F, 2.0F);
        turn(body, -1.0F, 0.0F, 0.0F);
        at(head, 0.0F, 9.0F, -2.6F);
        boolean eating = panda.isEating();
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            at(arms[i], 3.1F * side, 13.5F, -2.5F);
            turn(arms[i], eating ? -1.5F + Mth.sin(ageInTicks * 0.5F) * 0.12F : -0.45F, eating ? 0.45F * side : 0.0F, 0.0F);
            at(legs[i], 3.4F * side, 20.5F, 3.0F);
            turn(legs[i], -1.4F, -0.35F * side, 0.0F);
        }
        turn(tail[0], 0.8F, 0.3F, 0.0F);
        turn(tail[1], 0.1F, 0.5F, 0.0F);
        turn(tail[2], 0.05F, 0.5F, 0.0F);
        turn(tail[3], 0.0F, 0.5F, 0.0F);
        if (eating) {
            head.xRot = 0.15F + Mth.sin(ageInTicks * 1.0F) * 0.05F;
        }
    }

    /** Curled up on its belly, its chin on a paw and its tail round to its nose. */
    private void sleep(float ageInTicks) {
        body.y += 5.6F;
        body.z += 1.0F;
        body.yScale = 1.0F + Mth.sin(ageInTicks * 0.07F) * 0.02F;
        at(head, 1.2F, 18.3F, -6.5F);
        turn(head, 0.15F, -0.7F, 0.12F);
        at(arms[0], -2.4F, 22.3F, -5.0F);
        turn(arms[0], -1.5F, 0.3F, 0.0F);
        at(arms[1], 2.4F, 22.3F, -5.0F);
        turn(arms[1], -1.5F, 0.5F, 0.0F);
        at(tail[0], 1.5F, -1.0F, 6.8F);
        turn(tail[0], -0.2F, 1.0F, 0.0F);
        turn(tail[1], 0.0F, 0.75F, 0.0F);
        turn(tail[2], 0.0F, 0.8F, 0.0F);
        turn(tail[3], 0.0F, 0.6F, 0.0F);
    }

    /** Up a trunk, arms and legs round it, its tail hanging. */
    private void climb(RedPandaEntity panda, float ageInTicks) {
        tip(-1.4F, 13.5F, 13.0F, 1.5F);
        float reach = Mth.sin(ageInTicks * 0.8F) * climbing(panda);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            turn(arms[i], -0.45F + reach * 0.4F * side, -0.15F * side, 0.0F);
            turn(legs[i], 0.1F - reach * 0.4F * side, -0.2F * side, 0.0F);
        }
        turn(head, 1.0F, Mth.sin(ageInTicks * 0.05F) * 0.6F, 0.0F);
        tail[0].xRot = 0.1F;
    }

    /** Between its paws, as posed. */
    public void translateToPaws(PoseStack pose) {
        arms[0].translateAndRotate(pose);
        pose.translate(1.6F / 16.0F, 8.0F / 16.0F, -1.5F / 16.0F);
    }
}
