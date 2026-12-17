package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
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
 * A barn owl: a big round head with a crown, its flat, heart-shaped facial disc standing out in front of it (a thin plane
 * cut to the heart in the texture, wider than the head so it frames it like a ruff) and a small hooked beak; an upright
 * body with a rounded white breast; long wings folded down its sides, their barred flight feathers crossing behind over a
 * short barred tail; and long feathered legs on grey toes with dark talons.
 *
 * <p>Perched, it sits a little forward and now and then cocks its head; asleep, it sinks its head into its shoulders. In
 * flight its body lies out behind its head, its legs trail under its tail, and its broad wings beat slowly, the flight
 * feathers spread out at their ends.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z; {@link BarnOwlRenderer} draws it a little smaller. The
 * renderer passes the wing beat in as {@code ageInTicks}, the way a parrot's is.
 */
public class BarnOwlModel extends HierarchicalModel<BarnOwlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("barn_owl"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightPrimaries;
    private final ModelPart leftPrimaries;
    private final ModelPart tail;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BarnOwlModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightPrimaries = rightWing.getChild("primaries");
        this.leftPrimaries = leftWing.getChild("primaries");
        this.tail = root.getChild("tail");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 10)
                .addBox(-2.5F, 0.0F, -2.0F, 5.0F, 7.0F, 4.0F), PartPose.offset(0.0F, 14.0F, 0.0F));
        // The breast swells out in front, and the body rounds off underneath.
        body.addOrReplaceChild("breast", CubeListBuilder.create().texOffs(18, 10).addBox(-2.0F, 1.5F, -3.0F, 4.0F, 5.0F, 1.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("rump", CubeListBuilder.create().texOffs(28, 10).addBox(-1.5F, 6.5F, -1.5F, 3.0F, 1.0F, 3.0F),
                PartPose.ZERO);

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 14.5F, -0.5F));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(22, 0).addBox(-2.0F, -6.0F, -2.5F, 4.0F, 1.0F, 4.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("face", CubeListBuilder.create().texOffs(38, 0).addBox(-4.0F, -6.0F, -3.1F, 8.0F, 7.0F, 0.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(54, 0).addBox(-0.5F, -3.0F, -3.6F, 1.0F, 2.0F, 1.0F),
                PartPose.ZERO);

        PartDefinition rightWing = root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 22)
                .addBox(-1.0F, 0.0F, -2.0F, 1.0F, 6.0F, 5.0F), PartPose.offset(-2.5F, 14.5F, 0.0F));
        rightWing.addOrReplaceChild("primaries", CubeListBuilder.create().texOffs(12, 22)
                .addBox(-1.0F, 0.0F, -1.5F, 1.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 4.5F, 1.5F));
        PartDefinition leftWing = root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 22).mirror()
                .addBox(0.0F, 0.0F, -2.0F, 1.0F, 6.0F, 5.0F), PartPose.offset(2.5F, 14.5F, 0.0F));
        leftWing.addOrReplaceChild("primaries", CubeListBuilder.create().texOffs(12, 22).mirror()
                .addBox(0.0F, 0.0F, -1.5F, 1.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 4.5F, 1.5F));

        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(20, 22).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, 20.5F, 1.5F));

        // Feathered thighs, a bare shank, and toes reaching forward with dark talons.
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(40, 10).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(48, 10).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 1.0F, 1.0F)
                .texOffs(52, 10).addBox(-1.0F, 3.0F, -2.0F, 2.0F, 1.0F, 2.0F), PartPose.offset(-1.2F, 20.0F, 0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(40, 10).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(48, 10).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 1.0F, 1.0F)
                .texOffs(52, 10).addBox(-1.0F, 3.0F, -2.0F, 2.0F, 1.0F, 2.0F), PartPose.offset(1.2F, 20.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BarnOwlEntity owl, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (owl.isFlying()) {
            // Its body lies out behind its head, its legs trail under its tail, and its wings beat, spread to their tips.
            body.xRot = 1.2F;
            head.y = 15.5F;
            head.z = -2.0F;
            // Looking down for mice as it goes.
            head.xRot += 0.3F;
            tail.y = 16.0F;
            tail.z = 6.5F;
            tail.xRot = -0.15F;
            rightLeg.y = 17.0F;
            leftLeg.y = 17.0F;
            rightLeg.z = 4.0F;
            leftLeg.z = 4.0F;
            rightLeg.xRot = 1.45F;
            leftLeg.xRot = 1.45F;
            rightWing.y = 14.0F;
            leftWing.y = 14.0F;
            rightWing.z = 0.5F;
            leftWing.z = 0.5F;
            rightWing.zRot = 1.0F + wingBeat * 0.5F;
            leftWing.zRot = -rightWing.zRot;
            // The flight feathers lag the beat a little.
            rightPrimaries.xRot = 0.15F;
            leftPrimaries.xRot = 0.15F;
            rightPrimaries.zRot = (1.0F - wingBeat) * 0.25F;
            leftPrimaries.zRot = -rightPrimaries.zRot;
            return;
        }
        // Perched, leaning a little forward, its wings folded and their flight feathers crossed behind over the tail.
        body.xRot = 0.15F;
        tail.xRot = -1.0F;
        rightWing.zRot = 0.05F;
        leftWing.zRot = -0.05F;
        rightPrimaries.xRot = 0.7F;
        leftPrimaries.xRot = 0.7F;
        rightPrimaries.zRot = -0.25F;
        leftPrimaries.zRot = 0.25F;
        if (owl.isResting()) {
            // Asleep: its head sunk into its shoulders and tipped down, its wings fluffed out a little.
            head.y += 0.7F;
            head.xRot = 0.25F;
            head.yRot *= 0.2F;
            rightWing.zRot = 0.12F;
            leftWing.zRot = -0.12F;
            return;
        }
        // Awake, now and then it cocks its head one way or the other, as owls do.
        float time = owl.tickCount + owl.getId() * 37.0F;
        float cocking = Mth.clamp((Mth.sin(time * 0.05F) - 0.6F) * 2.5F, 0.0F, 1.0F);
        head.zRot = 0.4F * Mth.sin(time * 0.02F) * cocking;
    }
}
