package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.jungle.MacawEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * A macaw: a big, upright parrot with a bare face, a hooked bill and a tail longer than it is. It walks with a roll, holds what it's
 * eating up in one foot, clings to a clay bank, and rides on a shoulder with its tail down your back. Its renderer draws it at
 * {@value #SCALE}. Texture 64x64.
 */
public class MacawModel extends PartsModel<MacawEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("macaw"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.6F;

    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart head;
    private final ModelPart lowerBill;
    private final ModelPart[] folded;
    private final ModelPart[] wings;
    private final ModelPart[] wingTips;
    private final ModelPart[] legs;

    public MacawModel(ModelPart root) {
        super(root);
        body = find("body");
        tail = find("tail");
        head = find("head");
        lowerBill = find("lower_bill");
        folded = pair("folded");
        wings = pair("wing");
        wingTips = pair("wing_tip");
        legs = pair("leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The body, upright on its perch, and the long, long tail in two steps.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 12.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.5F, 0.42F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(28, 15).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 11.0F, 1.0F)
                        .texOffs(56, 0).addBox(-1.0F, 10.0F, -0.5F, 2.0F, 9.0F, 1.0F, new CubeDeformation(-0.05F)),
                PartPose.offsetAndRotation(0.0F, 5.4F, 2.2F, 0.02F, 0.0F, 0.0F));
        // Its wings folded along its sides, and opened out to fly, in two joints.
        body.addOrReplaceChild("right_folded", CubeListBuilder.create()
                        .texOffs(48, 9).addBox(-1.0F, 0.0F, -3.0F, 1.0F, 13.0F, 6.0F),
                PartPose.offsetAndRotation(-3.5F, -4.8F, 0.8F, 0.06F, 0.0F, 0.03F));
        body.addOrReplaceChild("left_folded", CubeListBuilder.create()
                        .texOffs(48, 9).mirror().addBox(0.0F, 0.0F, -3.0F, 1.0F, 13.0F, 6.0F),
                PartPose.offsetAndRotation(3.5F, -4.8F, 0.8F, 0.06F, 0.0F, -0.03F));
        // The head, bare of feathers round the eye, and the big hooked bill.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-3.0F, -6.0F, -3.5F, 6.0F, 8.0F, 7.0F),
                PartPose.offset(0.0F, 9.0F, -2.6F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(21, 0).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.15F))
                        .texOffs(47, 0).addBox(-1.0F, 1.4F, -3.6F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.2F, -3.2F, 0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("lower_bill", CubeListBuilder.create()
                        .texOffs(56, 10).addBox(-1.0F, 0.0F, -1.8F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -3.2F, 0.1F, 0.0F, 0.0F));
        PartDefinition rightWing = root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-8.0F, 0.0F, -2.0F, 8.0F, 1.0F, 9.0F),
                PartPose.offset(-3.2F, 11.5F, -1.5F));
        rightWing.addOrReplaceChild("right_wing_tip", CubeListBuilder.create()
                        .texOffs(26, 28).addBox(-9.0F, 0.0F, -2.0F, 9.0F, 1.0F, 8.0F),
                PartPose.offset(-8.0F, 0.0F, 0.0F));
        PartDefinition leftWing = root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 19).mirror().addBox(0.0F, 0.0F, -2.0F, 8.0F, 1.0F, 9.0F),
                PartPose.offset(3.2F, 11.5F, -1.5F));
        leftWing.addOrReplaceChild("left_wing_tip", CubeListBuilder.create()
                        .texOffs(26, 28).mirror().addBox(0.0F, 0.0F, -2.0F, 9.0F, 1.0F, 8.0F),
                PartPose.offset(8.0F, 0.0F, 0.0F));
        // Short legs, two toes forward and two back.
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 29).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(-1.7F, 20.0F, -0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 29).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(1.7F, 20.0F, -0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** {@code wingBeat} is how far up its wings are, from the renderer. */
    @Override
    public void setupAnim(MacawEntity macaw, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        reset(head);
        boolean flying = macaw.isFlying();
        show(!flying, folded);
        show(flying, wings);
        if (flying) {
            BirdFlight.fly(body, tail, head, legs, wings, wingTips, wingBeat);
            look(head, netHeadYaw, headPitch * 0.5F);
            return;
        }
        look(head, netHeadYaw, headPitch);
        float time = macaw.tickCount + partialTick;
        // On the ground its tail trails out behind; on a perch it hangs.
        tail.xRot += 0.38F;
        if (macaw.isInSittingPose()) {
            body.y += 1.5F;
            head.y += 1.5F;
            for (ModelPart leg : legs) {
                leg.y += 1.5F;
                leg.yScale = 0.65F;
            }
        }
        if (macaw.isNibbling()) {
            head.xRot = 0.45F + Mth.sin(time * 0.9F) * 0.22F;
            lowerBill.xRot += Math.max(0.0F, Mth.sin(time * 0.9F)) * 0.3F;
            return;
        }
        if (!macaw.getCarried().isEmpty()) {
            // Its nut up in its right foot, turned over and bitten.
            at(legs[0], -1.5F, 16.0F, -3.2F);
            legs[0].xRot = -1.7F + Mth.sin(time * 0.3F) * 0.12F;
            head.xRot = 0.35F + Mth.sin(time * 0.7F) * 0.1F;
            head.yRot *= 0.2F;
            lowerBill.xRot += Math.max(0.0F, Mth.sin(time * 0.7F)) * 0.35F;
            return;
        }
        float amount = Math.min(1.0F, limbSwingAmount);
        float step = Mth.sin(limbSwing * 0.9F) * amount;
        legs[0].xRot = step * 0.7F;
        legs[1].xRot = -step * 0.7F;
        body.zRot = step * 0.12F;
        head.zRot = -step * 0.1F;
    }

    /** On somebody's shoulder, looking where they look, with a bob of its head now and then. */
    public void renderOnShoulder(PoseStack pose, VertexConsumer buffer, int light, float netHeadYaw, float headPitch, float time) {
        young = false;
        reset(head);
        show(true, folded);
        show(false, wings);
        look(head, netHeadYaw * 0.8F, headPitch * 0.7F);
        float bob = Math.max(0.0F, Mth.sin(time * 0.05F) - 0.7F) * 3.3F;
        head.y += Math.abs(Mth.sin(time * 0.45F)) * bob;
        head.zRot = Mth.sin(time * 0.03F) * 0.15F;
        root.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    /** To the foot it's holding its nut in, as posed. */
    public void translateToFoot(PoseStack pose) {
        legs[0].translateAndRotate(pose);
        pose.translate(0.0F, 4.6F / 16.0F, -0.6F / 16.0F);
    }
}
