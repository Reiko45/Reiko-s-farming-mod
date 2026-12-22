package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.woodpecker.WoodpeckerEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A woodpecker, in small blocks: a wedge of a head with a chisel of a bill (and a pointed crest, on a pileated one), a body with
 * wings folded over its back, and a stiff tail.
 *
 * <p>On a trunk it hangs upright, leaning back on its tail with its feet out in front of it, and swings its whole head and
 * shoulders at the wood: a hard blow at a time as it taps, a blur as it drums. In flight its wings are out flat.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z (the trunk, when it's on one). {@link WoodpeckerRenderer} passes
 * the wing beat in as {@code ageInTicks}.
 */
public class WoodpeckerModel extends HierarchicalModel<WoodpeckerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("woodpecker"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart crest;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightFolded;
    private final ModelPart leftFolded;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public WoodpeckerModel(ModelPart root) {
        // The flat feathers have a top and an underside: draw only the one that's seen.
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.crest = head.getChild("crest");
        this.tail = body.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightFolded = body.getChild("right_folded");
        this.leftFolded = body.getChild("left_folded");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 7)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F), PartPose.offset(0.0F, 14.5F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 7).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 5.0F, 1.0F),
                PartPose.offset(0.0F, 6.5F, 1.0F));
        body.addOrReplaceChild("right_folded", CubeListBuilder.create().texOffs(24, 7).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 7.0F, 3.0F,
                new CubeDeformation(-0.1F)), PartPose.offset(-1.8F, 0.2F, 0.4F));
        body.addOrReplaceChild("left_folded", CubeListBuilder.create().texOffs(24, 7).mirror().addBox(0.0F, 0.0F, -1.0F, 1.0F, 7.0F, 3.0F,
                new CubeDeformation(-0.1F)), PartPose.offset(1.8F, 0.2F, 0.4F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -3.0F, -2.5F, 3.0F, 3.0F, 4.0F), PartPose.offset(0.0F, 15.0F, -0.3F));
        head.addOrReplaceChild("bill", CubeListBuilder.create().texOffs(14, 0).addBox(-0.5F, -2.0F, -5.5F, 1.0F, 1.0F, 3.0F,
                new CubeDeformation(-0.12F, -0.12F, 0.0F)), PartPose.ZERO);
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(22, 0).addBox(-0.5F, -1.5F, -1.0F, 1.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.45F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 18).addBox(-9.0F, 0.0F, -1.5F, 9.0F, 0.0F, 6.0F),
                PartPose.offset(-1.5F, 15.0F, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 18).mirror().addBox(0.0F, 0.0F, -1.5F, 9.0F, 0.0F, 6.0F),
                PartPose.offset(1.5F, 15.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(16, 13).addBox(-0.5F, 0.0F, -1.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F));
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.1F, 21.8F, 0.0F));
        root.addOrReplaceChild("left_leg", leg, PartPose.offset(1.1F, 21.8F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(WoodpeckerEntity bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(WoodpeckerEntity bird, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean flying = bird.isFlying();
        crest.visible = bird.kind() == WoodpeckerEntity.Kind.PILEATED;
        rightWing.visible = flying;
        leftWing.visible = flying;
        rightFolded.visible = !flying;
        leftFolded.visible = !flying;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + bird.peckAmount(partialTick) * 0.9F;
        if (bird.isClinging()) {
            cling(bird);
        } else if (flying) {
            body.xRot = 1.35F;
            head.y = 16.5F;
            head.z = -1.5F;
            rightLeg.visible = false;
            leftLeg.visible = false;
            rightWing.zRot = 0.1F + (wingBeat - bird.flapSpeed) * 0.9F;
            leftWing.zRot = -rightWing.zRot;
        } else {
            // On the ground: hunched forward, its tail off the earth.
            body.xRot = 0.6F;
            tail.xRot = 0.1F;
        }
        if (!flying) {
            rightLeg.visible = true;
            leftLeg.visible = true;
        }
    }

    /** Upright against the bark, propped on its tail; its head and shoulders draw back and drive in. */
    private void cling(WoodpeckerEntity bird) {
        body.xRot = 0.12F;
        tail.xRot = -0.5F;
        rightLeg.y = 19.5F;
        leftLeg.y = 19.5F;
        rightLeg.z = -2.2F;
        leftLeg.z = -2.2F;
        rightLeg.xRot = -0.9F;
        leftLeg.xRot = -0.9F;
        head.yRot = 0.0F;
        head.xRot = 0.0F;
        head.z = 0.6F;
        if (bird.isResting()) {
            // Asleep, its bill tucked over its shoulder.
            head.yRot = 2.2F;
            head.y = 15.6F;
            return;
        }
        float back = bird.drumAmount(partialTick) * 0.6F;
        float tap = bird.peckAmount(partialTick);
        body.xRot += (back + tap) * 0.1F;
        head.z += back * 1.6F - tap * 1.2F;
        head.xRot = -back * 0.5F + tap * 0.25F;
    }
}
