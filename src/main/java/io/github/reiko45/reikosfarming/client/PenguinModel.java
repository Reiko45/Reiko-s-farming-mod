package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.penguin.PenguinEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A penguin: a stout, upright body, a round head with a short bill, two stiff flippers, and big feet right underneath. It
 * waddles, rocking from side to side; tobogganing and swimming it lies flat on its belly, rowing with its flippers; huddled up at
 * night it tucks its chin down and sways. An emperor minding an egg holds it on its feet; the others sit down on theirs, on a nest
 * of pebbles. Texture 64x32.
 */
public class PenguinModel extends HierarchicalModel<PenguinEntity> implements MouthItemLayer.Mouth<PenguinEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("penguin"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;
    private final ModelPart egg;
    private final ModelPart nest;
    private float partialTick;

    public PenguinModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightFlipper = body.getChild("right_flipper");
        this.leftFlipper = body.getChild("left_flipper");
        this.rightFoot = root.getChild("right_foot");
        this.leftFoot = root.getChild("left_foot");
        this.egg = root.getChild("egg");
        this.nest = root.getChild("nest");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -12.0F, -3.0F, 7.0F, 12.0F, 6.0F),
                PartPose.offset(0.0F, 23.2F, 0.0F));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(26, 0).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F)
                        .texOffs(46, 0).addBox(-0.5F, -3.0F, -5.5F, 1.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -11.8F, -0.2F));
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create().texOffs(26, 10).addBox(-1.0F, 0.0F, -1.5F, 1.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(-3.4F, -11.0F, 0.0F, 0.0F, 0.0F, 0.15F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().texOffs(26, 10).mirror().addBox(0.0F, 0.0F, -1.5F, 1.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(3.4F, -11.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(34, 10).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -0.8F, 2.6F, -0.35F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(34, 14).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(-1.8F, 23.0F, -0.8F));
        root.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(34, 14).mirror().addBox(-1.5F, 0.0F, -3.0F, 3.0F, 1.0F, 4.0F),
                PartPose.offset(1.8F, 23.0F, -0.8F));
        root.addOrReplaceChild("egg", CubeListBuilder.create().texOffs(46, 4).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 23.2F, -3.2F));
        root.addOrReplaceChild("nest", CubeListBuilder.create().texOffs(0, 18).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 23.0F, -0.5F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(PenguinEntity penguin, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(PenguinEntity penguin, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves visibility and scale alone, so set them every time. A chick's head is big for it.
        boolean emperor = penguin.getKind() == PenguinEntity.Kind.EMPEROR;
        egg.visible = penguin.isBrooding();
        nest.visible = penguin.isBrooding() && !emperor;
        rightFoot.visible = true;
        leftFoot.visible = true;
        float headScale = penguin.isBaby() ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.6F;

        float moving = Math.min(1.0F, limbSwingAmount * 2.0F);
        float step = limbSwing * 1.3F;
        float prone = penguin.prone(partialTick);
        float upright = 1.0F - prone;
        // The waddle: rocking over each foot in turn, flippers held out.
        body.zRot = Mth.sin(step) * 0.2F * moving * upright;
        head.zRot = -body.zRot;
        rightFoot.y -= Math.max(0.0F, Mth.sin(step)) * 1.2F * moving * upright;
        leftFoot.y -= Math.max(0.0F, -Mth.sin(step)) * 1.2F * moving * upright;
        rightFoot.z -= Mth.cos(step) * 1.4F * moving * upright;
        leftFoot.z += Mth.cos(step) * 1.4F * moving * upright;
        rightFlipper.zRot += 0.35F * moving * upright;
        leftFlipper.zRot -= 0.35F * moving * upright;

        if (prone > 0.0F) {
            lieFlat(penguin, prone, ageInTicks, headPitch);
        } else if (penguin.isBrooding() && !emperor) {
            // Settled down over the egg on the pebbles.
            body.y += 0.4F;
            body.xRot = 0.55F;
            body.z += 3.0F;
            head.xRot = -0.45F + Mth.sin(ageInTicks * 0.05F) * 0.05F;
            egg.z = -0.8F;
            rightFoot.visible = false;
            leftFoot.visible = false;
        } else if (penguin.getAction() == PenguinEntity.Action.HUDDLING) {
            // Chin down, eyes shut, swaying a little with the rest.
            body.zRot = Mth.sin(ageInTicks * 0.05F + penguin.getId()) * 0.04F;
            head.xRot = 0.6F;
            head.yRot = 0.0F;
            head.y += 0.7F;
        }
    }

    /** On its belly: over the snow, pushing itself along, or through the water, rowing. */
    private void lieFlat(PenguinEntity penguin, float prone, float ageInTicks, float headPitch) {
        boolean wet = penguin.isInWater();
        float pitch = wet ? headPitch * Mth.DEG_TO_RAD : 0.0F;
        body.xRot = 1.5F * prone + pitch;
        body.y -= (wet ? 5.0F : 2.4F) * prone;
        body.z += 6.0F * prone;
        head.xRot = -1.35F * prone;
        head.yRot *= 1.0F - prone;
        float row = Mth.sin(ageInTicks * (wet ? 0.5F : 0.35F));
        rightFlipper.zRot = Mth.lerp(prone, rightFlipper.zRot, 0.7F + row * (wet ? 0.5F : 0.25F));
        leftFlipper.zRot = -rightFlipper.zRot;
        for (ModelPart foot : new ModelPart[] {rightFoot, leftFoot}) {
            foot.xRot = 2.6F * prone;
            foot.y -= (wet ? 5.0F : 2.4F) * prone;
            foot.z += 7.4F * prone;
        }
    }

    @Override
    public void translateToMouth(PenguinEntity penguin, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, -2.2F / 16.0F, -4.8F / 16.0F);
    }
}
