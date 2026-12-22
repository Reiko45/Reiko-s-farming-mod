package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.shorebird.PuffinEntity;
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
 * A puffin: upright, big-headed, with a tall, striped bill that holds a whole row of sand eels crosswise. It waddles, whirrs along through
 * the air on wings that are really made for swimming, and flies just the same under water. A tufted one has two long yellow plumes.
 * Texture 64x64.
 */
public class PuffinModel extends ShoreBirdModel<PuffinEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("puffin"), "main");

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightTuft;
    private final ModelPart leftTuft;
    private final ModelPart eels;

    public PuffinModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightTuft = head.getChild("right_tuft");
        this.leftTuft = head.getChild("left_tuft");
        this.eels = head.getChild("eels");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -5.5F, -4.0F, 7.0F, 10.0F, 7.0F)
                        .texOffs(34, 17).addBox(-3.0F, -4.0F, -5.0F, 6.0F, 7.0F, 1.0F),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(14, 17).addBox(-2.5F, -2.0F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, -4.8F, -1.8F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-3.0F, -5.5F, -3.0F, 6.0F, 6.0F, 6.0F)
                        .texOffs(48, 28).addBox(-1.0F, -4.2F, -4.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.05F))
                        .texOffs(54, 28).addBox(-1.0F, -4.0F, -5.0F, 2.0F, 4.0F, 1.0F)
                        .texOffs(58, 34).addBox(-1.0F, -3.4F, -6.0F, 2.0F, 3.0F, 1.0F)
                        .texOffs(0, 39).addBox(-1.0F, -2.8F, -7.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, -1.6F, -0.4F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(48, 34).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, -0.6F, -3.0F));
        head.addOrReplaceChild("right_tuft", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(0.0F, -1.5F, 0.0F, 0.0F, 4.0F, 7.0F),
                PartPose.offsetAndRotation(-2.6F, -4.6F, 0.5F, 0.0F, -0.35F, -0.25F));
        head.addOrReplaceChild("left_tuft", CubeListBuilder.create().mirror()
                        .texOffs(0, 17).addBox(0.0F, -1.5F, 0.0F, 0.0F, 4.0F, 7.0F),
                PartPose.offsetAndRotation(2.6F, -4.6F, 0.5F, 0.0F, 0.35F, 0.25F));
        head.addOrReplaceChild("eels", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-4.5F, -0.5F, 0.0F, 9.0F, 5.0F, 0.0F)
                        .texOffs(34, 34).addBox(-3.5F, -0.5F, -1.2F, 7.0F, 4.0F, 0.0F),
                PartPose.offset(0.0F, -1.0F, -5.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 17).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 2.6F, -0.5F, 0.0F, 0.0F));
        body.addOrReplaceChild("right_folded_wing", CubeListBuilder.create()
                        .texOffs(28, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 9.0F, 5.0F),
                PartPose.offsetAndRotation(-3.4F, -4.6F, -2.0F, 0.22F, 0.0F, 0.04F));
        body.addOrReplaceChild("left_folded_wing", CubeListBuilder.create().mirror()
                        .texOffs(28, 0).addBox(0.0F, 0.0F, 0.0F, 1.0F, 9.0F, 5.0F),
                PartPose.offsetAndRotation(3.4F, -4.6F, -2.0F, 0.22F, 0.0F, -0.04F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 6.0F),
                PartPose.offset(-3.4F, -4.0F, -2.5F));
        rightWing.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(24, 28).addBox(-7.0F, 0.0F, 0.0F, 7.0F, 0.0F, 5.0F),
                PartPose.offset(-6.0F, 0.0F, 0.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 28).addBox(0.0F, 0.0F, 0.0F, 6.0F, 0.0F, 6.0F),
                PartPose.offset(3.4F, -4.0F, -2.5F));
        leftWing.addOrReplaceChild("left_tip", CubeListBuilder.create().mirror()
                        .texOffs(24, 28).addBox(0.0F, 0.0F, 0.0F, 7.0F, 0.0F, 5.0F),
                PartPose.offset(6.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(60, 28).addBox(-0.5F, -0.4F, -0.5F, 1.0F, 3.0F, 1.0F)
                        .texOffs(18, 34).addBox(-2.0F, 2.6F, -3.5F, 4.0F, 0.0F, 4.0F),
                PartPose.offset(-1.8F, 21.3F, -0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                        .texOffs(60, 28).addBox(-0.5F, -0.4F, -0.5F, 1.0F, 3.0F, 1.0F)
                        .texOffs(18, 34).addBox(-2.0F, 2.6F, -3.5F, 4.0F, 0.0F, 4.0F),
                PartPose.offset(1.8F, 21.3F, -0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected float stride() {
        return 1.3F;
    }

    @Override
    public void setupAnim(PuffinEntity puffin, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(puffin, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean tufted = puffin.getKind() == PuffinEntity.Kind.TUFTED && !puffin.isBaby();
        rightTuft.visible = tufted;
        leftTuft.visible = tufted;
        eels.visible = puffin.getEels() > 0;
        eels.xScale = 0.6F + 0.4F * puffin.getEels() / PuffinEntity.BILLFUL;
    }

    /** Lies it down flat on the air, or the water, and beats its wings by {@code up}, swept back by {@code sweep}. */
    private void prone(float amount, float pitch, float up, float tip, float sweep) {
        body.xRot = (1.3F + pitch) * amount;
        neck.xRot -= 0.55F * amount;
        head.xRot -= 0.6F * amount;
        // Its wings are set on a body that stands upright, so they turn with it.
        rightWing.xRot = -1.45F * amount;
        leftWing.xRot = -1.45F * amount;
        rightWing.yRot = up;
        leftWing.yRot = -up;
        rightWing.zRot = -sweep;
        leftWing.zRot = sweep;
        rightTip.zRot = tip;
        leftTip.zRot = -tip;
        trail(amount, 1.5F);
    }

    @Override
    protected void fly(PuffinEntity puffin, float spread, float age, float pitch) {
        rightWing.xScale = 0.3F + 0.7F * spread;
        leftWing.xScale = rightWing.xScale;
        float beat = Mth.sin(age * 1.5F);
        prone(spread, pitch * 0.5F, 0.1F + beat * 0.6F, Mth.sin(age * 1.5F - 0.8F) * 0.3F, 0.1F);
        // Feet out to the sides to steer with.
        rightLeg.zRot = 0.35F * spread;
        leftLeg.zRot = -0.35F * spread;
    }

    @Override
    protected void stand(PuffinEntity puffin, float step, float moving, float age, float yaw, float pitch) {
        if (puffin.getAction() == PuffinEntity.Action.SWIMMING) {
            show(true);
            float beat = Mth.sin(age * 0.55F);
            prone(1.0F, pitch, -0.1F + beat * 0.55F, Mth.sin(age * 0.55F - 0.9F) * 0.35F, 0.55F);
            return;
        }
        // A waddle.
        body.zRot = Mth.sin(step) * 0.13F * moving;
        head.zRot = -body.zRot * 0.7F;
        head.yRot = yaw * 0.8F;
        if (puffin.getAction() == PuffinEntity.Action.BILLING) {
            // Bill to bill with its mate, rattling them together from side to side.
            float lean = into(puffin, 8.0F);
            body.xRot = 0.22F * lean;
            neck.xRot += 0.1F * lean;
            neck.zRot = Mth.sin(age * 0.9F) * 0.32F * lean;
            head.xRot -= 0.15F * lean;
            head.yRot = 0.0F;
        } else {
            head.xRot += pitch * 0.6F;
        }
    }

    @Override
    public void translateToMouth(PuffinEntity puffin, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, -1.0F / 16.0F, -6.0F / 16.0F);
    }
}
