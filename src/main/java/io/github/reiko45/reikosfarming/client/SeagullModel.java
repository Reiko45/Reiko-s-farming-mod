package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.shorebird.SeagullEntity;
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
 * A seagull: a deep-chested body, a stout, hooked bill, webbed feet, and long wings that run out past its tail when they're folded. To
 * call it puts its head down, then throws it back with its bill wide open. Texture 128x64.
 */
public class SeagullModel extends ShoreBirdModel<SeagullEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("seagull"), "main");

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;

    public SeagullModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-3.5F, -3.0F, -6.0F, 7.0F, 6.0F, 12.0F)
                        .texOffs(112, 0).addBox(-3.0F, -2.5F, -7.0F, 6.0F, 5.0F, 1.0F)
                        .texOffs(96, 22).addBox(-2.5F, -2.6F, 6.0F, 5.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -1.4F, -5.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-2.5F, -4.5F, -3.5F, 5.0F, 5.0F, 6.0F)
                        .texOffs(114, 22).addBox(-1.0F, -2.2F, -7.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(28, 30).addBox(-1.0F, -1.9F, -8.2F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)),
                PartPose.offset(0.0F, -3.5F, -0.3F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-1.0F, 0.0F, -3.6F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, -1.2F, -3.5F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(74, 22).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -2.2F, 7.5F, -0.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_folded_wing", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 17.0F),
                PartPose.offsetAndRotation(-3.4F, -3.2F, -5.0F, -0.05F, -0.05F, 0.0F));
        body.addOrReplaceChild("left_folded_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 17.0F),
                PartPose.offsetAndRotation(3.4F, -3.2F, -5.0F, -0.05F, 0.05F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-9.0F, 0.0F, 0.0F, 9.0F, 0.0F, 8.0F),
                PartPose.offset(-3.4F, -3.2F, -5.0F));
        rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(34, 22).addBox(-13.0F, 0.0F, 0.0F, 13.0F, 0.0F, 7.0F),
                PartPose.offset(-9.0F, 0.0F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 22).addBox(0.0F, 0.0F, 0.0F, 9.0F, 0.0F, 8.0F),
                PartPose.offset(3.4F, -3.2F, -5.0F));
        leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().mirror()
                        .texOffs(34, 22).addBox(0.0F, 0.0F, 0.0F, 13.0F, 0.0F, 7.0F),
                PartPose.offset(9.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(110, 22).addBox(-0.5F, 0.35F, -0.5F, 1.0F, 5.0F, 1.0F)
                        .texOffs(12, 30).addBox(-2.0F, 5.35F, -3.5F, 4.0F, 0.0F, 4.0F),
                PartPose.offset(-1.8F, 18.6F, 0.8F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                        .texOffs(110, 22).addBox(-0.5F, 0.35F, -0.5F, 1.0F, 5.0F, 1.0F)
                        .texOffs(12, 30).addBox(-2.0F, 5.35F, -3.5F, 4.0F, 0.0F, 4.0F),
                PartPose.offset(1.8F, 18.6F, 0.8F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected float stride() {
        return 1.1F;
    }

    @Override
    protected void fly(SeagullEntity gull, float spread, float age, float pitch) {
        float hard = beating(age, 0.045F);
        float beat = Mth.sin(age * 0.5F);
        float lag = Mth.sin(age * 0.5F - 0.9F);
        // Gliding, its wings are held up in a shallow M.
        wings(spread, 0.22F + beat * 0.55F * hard, -0.3F + lag * 0.4F * hard);
        body.y -= beat * 0.8F * hard;
        body.xRot = pitch * 0.5F * spread;
        neck.xRot += 0.7F * spread;
        head.xRot -= 0.7F * spread;
        trail(spread, 1.5F);
    }

    @Override
    protected void stand(SeagullEntity gull, float step, float moving, float age, float yaw, float pitch) {
        neck.xRot += Mth.sin(step * 2.0F) * 0.12F * moving;
        head.xRot -= Mth.sin(step * 2.0F) * 0.12F * moving;
        head.yRot = yaw * 0.75F;
        neck.yRot = yaw * 0.25F;
        if (gull.getAction() != SeagullEntity.Action.CALLING) {
            head.xRot += pitch * 0.6F;
            return;
        }
        // Head down for the first notes, then flung back for the long ones.
        float ticks = gull.actionTicks(partialTick);
        float down = Mth.sin(Mth.clamp(ticks / 14.0F, 0.0F, 1.0F) * Mth.PI);
        float up = Mth.sin(Mth.clamp((ticks - 10.0F) / 30.0F, 0.0F, 1.0F) * Mth.PI);
        neck.xRot += 1.1F * down - 0.4F * up;
        head.xRot += 0.1F * down - 0.85F * up;
        head.yRot *= 1.0F - gull.callAmount(partialTick);
        body.xRot = 0.1F * down - 0.22F * up;
        jaw.xRot += (0.35F + 0.15F * Mth.sin(ticks * 1.3F)) * Math.max(down, up);
    }

    @Override
    public void translateToMouth(SeagullEntity gull, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, -1.0F / 16.0F, -7.0F / 16.0F);
    }
}
