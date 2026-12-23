package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.capybara.CapybaraEntity;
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
 * A capybara: a barrel of a body on short legs with webbed toes, and a great square block of a head with its eyes, ears and nostrils all along
 * the top, to look out of the water with. It sits like a loaf, or flops over on its side for a scratch. Texture 128x128.
 */
public class CapybaraModel extends PartsModel<CapybaraEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("capybara"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.791F;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] ears;
    private final ModelPart[] frontLegs;
    private final ModelPart[] hindLegs;

    public CapybaraModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.jaw = find("jaw");
        this.ears = new ModelPart[] {find("right_ear"), find("left_ear")};
        this.frontLegs = new ModelPart[] {find("right_front_leg"), find("left_front_leg")};
        this.hindLegs = new ModelPart[] {find("right_hind_leg"), find("left_hind_leg")};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -7.4F, -10.0F, 13.0F, 13.0F, 9.0F, new CubeDeformation(-0.1F, -0.2F, -0.4F))
                        .texOffs(44, 0).addBox(-7.0F, -8.2F, -2.6F, 14.0F, 14.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(88, 0).addBox(-6.5F, -8.2F, 4.0F, 13.0F, 13.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 22).addBox(-5.0F, -9.2F, -7.6F, 10.0F, 2.0F, 17.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 41).addBox(-5.5F, -7.1F, 10.1F, 11.0F, 11.0F, 2.0F, new CubeDeformation(-0.3F))
                        .texOffs(26, 41).addBox(-5.5F, -6.6F, -11.1F, 11.0F, 11.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                PartPose.offset(0.0F, 13.5F, 0.0F));
        // A great square block of a head.
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(54, 22).addBox(-4.5F, -5.0F, -6.6F, 9.0F, 9.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(88, 22).addBox(-4.0F, -3.9F, -11.9F, 8.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(92, 41).addBox(-3.5F, -4.1F, -12.9F, 7.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                PartPose.offset(0.0F, -2.6F, -10.0F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Little round ears.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 29).addBox(-1.5F, -2.3F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(3.2F * out, -4.4F, -0.6F, -0.1F, -0.3F * out, 0.35F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 54).addBox(-3.0F, -0.35F, -5.8F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.35F, 0.0F)),
                PartPose.offset(0.0F, 3.4F, -5.6F));
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 41).addBox(-2.0F, -3.6F, -2.6F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                            .texOffs(116, 22).addBox(-1.5F, 2.6F, -1.6F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                            .texOffs(42, 54).addBox(-1.5F, 5.55F, -2.4F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.45F, -0.1F)),
                    PartPose.offset(4.0F * out, 3.4F, -6.4F));
        }
        for (boolean left : ModelPoses.SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 41).addBox(-2.5F, -3.6F, -3.1F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.1F))
                            .texOffs(110, 41).addBox(-1.5F, 2.6F, -2.1F, 3.0F, 4.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.4F))
                            .texOffs(24, 54).addBox(-2.0F, 5.55F, -2.9F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.45F, -0.1F)),
                    PartPose.offset(4.0F * out, 3.4F, 7.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CapybaraEntity capybara, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        // Breathing, slow and deep.
        float breath = Mth.sin(ageInTicks * 0.08F) * 0.012F;
        body.xScale = 1.0F + breath;
        body.yScale = 1.0F + breath;
        for (int i = 0; i < 2; i++) {
            ears[i].zRot += GiraffeModel.flick(ageInTicks + capybara.getId() * 23.0F, i == 0 ? 89.0F : 131.0F) * (i == 0 ? -1.2F : 1.2F);
        }

        switch (capybara.getRest()) {
            case SIT -> {
                // Lying down like a loaf, its front paws out a little ahead of it, its eyes shut.
                body.y += 4.7F;
                for (int i = 0; i < 2; i++) {
                    frontLegs[i].xRot = -1.45F;
                    frontLegs[i].yScale = 0.75F;
                    hindLegs[i].xRot = 1.45F;
                    hindLegs[i].yScale = 0.5F;
                }
                head.y += 0.8F;
                head.xRot = 0.08F + Mth.sin(ageInTicks * 0.03F) * 0.03F;
                head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.3F;
                chew(ageInTicks);
            }
            case FLOP -> {
                // Right over on its side for a scratch: chin up, legs out, blissful.
                body.zRot = 1.48F;
                body.y += 3.6F;
                for (int i = 0; i < 2; i++) {
                    frontLegs[i].xRot = -0.35F + i * 0.1F;
                    hindLegs[i].xRot = 0.35F - i * 0.1F;
                }
                head.xRot = -0.3F;
                head.zRot = -0.15F;
                frontLegs[0].zRot = Mth.sin(ageInTicks * 0.2F) * 0.05F;
            }
            case NONE -> {
                look(head, netHeadYaw * 0.7F, headPitch * 0.7F);
                // An unhurried walk; paddling when it swims.
                float stride = limbSwing * (capybara.isInWater() ? 1.2F : 0.9F);
                float swing = Math.min(1.0F, limbSwingAmount);
                for (int i = 0; i < 2; i++) {
                    frontLegs[i].xRot = Mth.cos(stride + Mth.PI * (1 - i)) * swing;
                    hindLegs[i].xRot = Mth.cos(stride + Mth.PI * i) * swing;
                }
                body.y -= Math.abs(Mth.cos(stride)) * 0.5F * swing;
                head.xRot += Mth.sin(stride) * 0.04F * swing;
                chew(ageInTicks + capybara.getId() * 50.0F);
            }
        }
    }

    /** Grinding away at some grass, for a while at a time. */
    private void chew(float age) {
        float busy = Mth.clamp(Mth.sin(age * 0.015F) * 3.0F, 0.0F, 1.0F);
        jaw.y += (0.5F + 0.5F * Mth.sin(age * 0.6F)) * 0.6F * busy;
    }
}
