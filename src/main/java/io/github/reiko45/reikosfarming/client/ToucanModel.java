package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.jungle.ToucanEntity;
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
 * A toucan: a stout black bird behind a bill as long as the rest of it. It tosses its head back to swallow, and roosts with its bill laid
 * along its back. Its renderer draws it at {@value #SCALE}. Texture 64x64.
 */
public class ToucanModel extends PartsModel<ToucanEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("toucan"), "main");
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

    public ToucanModel(ModelPart root) {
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
        // The body, leaning forward on its perch, and the tail.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 11.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 15.0F, 0.5F, 0.62F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.2F, 2.4F, 0.18F, 0.0F, 0.0F));
        // Its wings folded along its sides, and opened out to fly, in two joints.
        body.addOrReplaceChild("right_folded", CubeListBuilder.create()
                        .texOffs(46, 7).addBox(-1.0F, 0.0F, -3.0F, 1.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(-3.5F, -4.6F, 0.6F, 0.06F, 0.0F, 0.03F));
        body.addOrReplaceChild("left_folded", CubeListBuilder.create()
                        .texOffs(46, 7).mirror().addBox(0.0F, 0.0F, -3.0F, 1.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(3.5F, -4.6F, 0.6F, 0.06F, 0.0F, -0.03F));
        // The head, and the great curved bill it's known by: longer than its head and deep as its face.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-3.0F, -5.5F, -3.5F, 6.0F, 7.0F, 6.0F),
                PartPose.offset(0.0F, 9.6F, -3.4F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-1.5F, -1.6F, -9.0F, 3.0F, 3.0F, 9.0F)
                        .texOffs(0, 30).addBox(-1.0F, -2.2F, -8.0F, 2.0F, 1.0F, 8.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -3.2F, 0.08F, 0.0F, 0.0F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(21, 0).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.12F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, -9.0F, 0.45F, 0.0F, 0.0F));
        head.addOrReplaceChild("lower_bill", CubeListBuilder.create()
                        .texOffs(36, 24).addBox(-1.5F, 0.0F, -9.0F, 3.0F, 2.0F, 9.0F, new CubeDeformation(-0.15F)),
                PartPose.offsetAndRotation(0.0F, -1.3F, -3.2F, 0.1F, 0.0F, 0.0F));
        PartDefinition rightWing = root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(20, 15).addBox(-7.0F, 0.0F, -2.0F, 7.0F, 1.0F, 8.0F),
                PartPose.offset(-3.2F, 11.5F, -1.5F));
        rightWing.addOrReplaceChild("right_wing_tip", CubeListBuilder.create()
                        .texOffs(17, 24).addBox(-7.0F, 0.0F, -2.0F, 7.0F, 1.0F, 7.0F),
                PartPose.offset(-7.0F, 0.0F, 0.0F));
        PartDefinition leftWing = root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(20, 15).mirror().addBox(0.0F, 0.0F, -2.0F, 7.0F, 1.0F, 8.0F),
                PartPose.offset(3.2F, 11.5F, -1.5F));
        leftWing.addOrReplaceChild("left_wing_tip", CubeListBuilder.create()
                        .texOffs(17, 24).mirror().addBox(0.0F, 0.0F, -2.0F, 7.0F, 1.0F, 7.0F),
                PartPose.offset(7.0F, 0.0F, 0.0F));
        // Short legs, two toes forward and two back.
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.1F))
                        .texOffs(12, 32).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(-1.7F, 20.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.1F))
                        .texOffs(12, 32).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(1.7F, 20.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** {@code wingBeat} is how far up its wings are, from the renderer. */
    @Override
    public void setupAnim(ToucanEntity toucan, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        reset(head);
        boolean flying = toucan.isFlying();
        show(!flying, folded);
        show(flying, wings);
        if (flying) {
            BirdFlight.fly(body, tail, head, legs, wings, wingTips, wingBeat);
            look(head, netHeadYaw, headPitch * 0.5F);
            return;
        }
        if (toucan.isResting()) {
            // Fluffed down on its feet, its bill laid along its back.
            body.y += 1.2F;
            body.xRot = 0.45F;
            tail.xRot = -0.5F;
            at(head, 0.0F, 11.5F, -2.0F);
            turn(head, 0.25F, 2.6F, 0.0F);
            return;
        }
        look(head, netHeadYaw, headPitch);
        float call = toucan.callAmount(partialTick);
        head.xRot += toucan.peckAmount(partialTick) * 0.9F - call * 0.35F;
        lowerBill.xRot += call * 0.3F;
        float toss = toucan.tossAmount(partialTick);
        if (toss > 0.0F) {
            // Back goes its head, open goes its bill, up goes the fruit, and down.
            float back = Mth.sin(Math.min(1.0F, toss * 1.15F) * Mth.PI);
            head.xRot = -1.05F * back;
            head.yRot *= 1.0F - back;
            lowerBill.xRot += 0.4F * back;
            body.xRot -= 0.15F * back;
        }
        float hop = Math.min(1.0F, limbSwingAmount) * Mth.sin(limbSwing * 0.8F);
        legs[0].xRot = hop * 0.6F;
        legs[1].xRot = hop * 0.6F;
    }

    /** To the end of its bill, as posed. */
    public void translateToBill(PoseStack pose) {
        head.translateAndRotate(pose);
        pose.translate(0.0F, -1.6F / 16.0F, -12.0F / 16.0F);
    }
}
