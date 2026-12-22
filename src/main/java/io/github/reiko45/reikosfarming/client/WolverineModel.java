package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smallhunter.WolverineEntity;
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
 * A wolverine: low, heavy and shaggy, with a pale stripe down each flank that meets over a bushy tail. It lopes with a roll, lays back its
 * ears and bares its teeth, digs with both forepaws, and sleeps flat out. Its renderer draws it at {@value #SCALE}. Texture 128x64.
 */
public class WolverineModel extends PartsModel<WolverineEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wolverine"), "main");
    /** How big it's drawn. */
    public static final float SCALE = 0.66F;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart fangs;
    private final ModelPart tail;
    private final ModelPart[] ears;
    private final ModelPart[] arms;
    private final ModelPart[] legs;

    public WolverineModel(ModelPart root) {
        super(root);
        body = find("body");
        neck = find("neck");
        head = find("head");
        fangs = find("fangs");
        tail = find("tail");
        ears = pair("ear");
        arms = pair("arm");
        legs = pair("leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Built like a small bear: heavy shoulders, a humped back and a shaggy skirt of fur.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-4.5F, -4.5F, -8.0F, 9.0F, 9.0F, 8.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition hind = body.addOrReplaceChild("hind", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.0F, 0.0F, 10.0F, 10.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, -0.6F, -1.0F, -0.08F, 0.0F, 0.0F));
        // A bushy tail, thickest in the middle.
        PartDefinition tail = hind.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 4.0F)
                        .texOffs(34, 17).addBox(-2.5F, -2.2F, 2.5F, 5.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -2.6F, 9.2F, -0.55F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 8.0F, 0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_skirt", CubeListBuilder.create()
                        .texOffs(88, 12).addBox(-0.5F, 0.0F, -7.0F, 1.0F, 6.0F, 16.0F),
                PartPose.offsetAndRotation(-4.8F, 1.5F, 0.0F, 0.0F, 0.0F, 0.12F));
        body.addOrReplaceChild("left_skirt", CubeListBuilder.create()
                        .texOffs(88, 12).mirror().addBox(-0.5F, 0.0F, -7.0F, 1.0F, 6.0F, 16.0F),
                PartPose.offsetAndRotation(4.8F, 1.5F, 0.0F, 0.0F, 0.0F, -0.12F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(104, 0).addBox(-4.0F, -3.5F, -3.0F, 8.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.0F, 0.1F, 0.0F, 0.0F));
        // A broad head with small round ears and a short, strong muzzle.
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-4.0F, -3.5F, -6.0F, 8.0F, 7.0F, 7.0F)
                        .texOffs(18, 24).addBox(-2.0F, -0.4F, -9.0F, 4.0F, 3.0F, 4.0F)
                        .texOffs(50, 17).addBox(-1.5F, 2.3F, -8.3F, 3.0F, 1.0F, 4.0F)
                        .texOffs(75, 0).addBox(-1.0F, -0.9F, -9.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, -0.6F, -2.5F));
        head.addOrReplaceChild("fangs", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.9F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
                        .texOffs(0, 0).mirror().addBox(0.9F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 2.4F, -8.7F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(97, 0).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-3.2F, -3.1F, -2.2F, 0.0F, 0.25F, -0.25F));
        head.addOrReplaceChild("right_cheek", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(-3.8F, -1.8F, -3.2F, 0.0F, -0.15F, 0.12F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(97, 0).mirror().addBox(-1.5F, -2.0F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(3.2F, -3.1F, -2.2F, 0.0F, -0.25F, 0.25F));
        head.addOrReplaceChild("left_cheek", CubeListBuilder.create()
                        .texOffs(0, 0).mirror().addBox(-0.5F, 0.0F, 0.0F, 1.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(3.8F, -1.8F, -3.2F, 0.0F, 0.15F, -0.12F));
        // Thick, bowed legs on paws like snowshoes, with long pale claws.
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(106, 12).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 20).addBox(-2.5F, 8.5F, -4.0F, 5.0F, 2.0F, 6.0F)
                        .texOffs(42, 0).addBox(-1.9F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-0.6F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(0.7F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(-3.0F, 13.5F, -5.5F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(68, 14).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 8.0F, 6.0F, new CubeDeformation(0.2F))
                        .texOffs(88, 14).addBox(-2.0F, 5.0F, -1.0F, 4.0F, 5.0F, 4.0F)
                        .texOffs(0, 20).addBox(-2.5F, 9.0F, -3.5F, 5.0F, 2.0F, 6.0F)
                        .texOffs(42, 0).addBox(-1.9F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-0.6F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(0.7F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(-3.2F, 13.0F, 6.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(106, 12).mirror().addBox(-2.0F, -2.0F, -2.0F, 4.0F, 11.0F, 4.0F, new CubeDeformation(0.1F))
                        .texOffs(0, 20).addBox(-2.5F, 8.5F, -4.0F, 5.0F, 2.0F, 6.0F)
                        .texOffs(42, 0).addBox(0.9F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-0.4F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-1.7F, 9.6F, -5.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(3.0F, 13.5F, -5.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(68, 14).mirror().addBox(-2.0F, -2.0F, -3.0F, 4.0F, 8.0F, 6.0F, new CubeDeformation(0.2F))
                        .texOffs(88, 14).addBox(-2.0F, 5.0F, -1.0F, 4.0F, 5.0F, 4.0F)
                        .texOffs(0, 20).addBox(-2.5F, 9.0F, -3.5F, 5.0F, 2.0F, 6.0F)
                        .texOffs(42, 0).addBox(0.9F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-0.4F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F))
                        .texOffs(42, 0).addBox(-1.7F, 10.1F, -5.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(3.2F, 13.0F, 6.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(WolverineEntity wolverine, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        fangs.visible = wolverine.isSnarling();
        if (wolverine.isAsleep()) {
            sleep(ageInTicks);
            return;
        }
        look(head, netHeadYaw, headPitch);
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.7F;
        for (int i = 0; i < 2; i++) {
            float swing = Mth.cos(stride + i * Mth.PI) * amount;
            arms[i].xRot = swing * 0.85F;
            legs[i].xRot = -swing * 0.85F;
        }
        body.zRot = Mth.sin(stride) * 0.06F * amount;
        body.y -= Math.abs(Mth.sin(stride)) * 0.6F * amount;
        tail.yRot = Mth.sin(ageInTicks * 0.1F) * 0.12F;
        if (wolverine.isSnarling()) {
            neck.xRot += 0.3F;
            head.xRot -= 0.3F;
            head.zRot = Mth.sin(ageInTicks * 1.3F) * 0.05F;
            for (int i = 0; i < 2; i++) {
                float side = i == 0 ? -1.0F : 1.0F;
                turn(ears[i], -0.5F, 0.4F * side, 0.5F * side);
            }
            tail.xRot += 0.5F;
        } else if (wolverine.isDigging()) {
            // Head down, and dirt flying.
            body.xRot = 0.2F;
            body.y += 1.5F;
            neck.xRot += 0.35F;
            arms[0].xRot = -0.55F + Mth.sin(ageInTicks * 1.2F) * 0.6F;
            arms[1].xRot = -0.55F - Mth.sin(ageInTicks * 1.2F) * 0.6F;
        }
    }

    /** Flat out on its belly, its chin on its paws. */
    private void sleep(float ageInTicks) {
        body.y += 5.5F;
        body.yScale = 1.0F + Mth.sin(ageInTicks * 0.06F) * 0.015F;
        turn(neck, 0.35F, 0.2F, 0.0F);
        turn(head, -0.2F, 0.25F, 0.0F);
        turn(tail, -0.65F, 0.7F, 0.0F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1.0F : 1.0F;
            at(arms[i], 3.2F * side, 21.8F, -5.5F);
            turn(arms[i], -1.45F, -0.2F * side, 0.0F);
            at(legs[i], 4.2F * side, 20.6F, 7.0F);
            turn(legs[i], -1.3F, -0.25F * side, 0.0F);
        }
    }

    /** To its mouth, as posed. */
    public void translateToMouth(PoseStack pose) {
        body.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 2.6F / 16.0F, -9.0F / 16.0F);
    }
}
