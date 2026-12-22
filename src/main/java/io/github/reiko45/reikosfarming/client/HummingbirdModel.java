package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity;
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
 * A hummingbird, in tiny blocks: a round head on hardly any neck, a needle of a bill as long as its head, a slip of a body and a
 * little fan of a tail. In flight it hangs upright in the air, its wings a see-through blur; sitting, they fold down its back.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z; {@link HummingbirdRenderer} draws it well under half its
 * size, and passes the wing beat in as {@code ageInTicks}.
 */
public class HummingbirdModel extends HierarchicalModel<HummingbirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hummingbird"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightFolded;
    private final ModelPart leftFolded;
    private float partialTick;

    public HummingbirdModel(ModelPart root) {
        // The blurred wings are see-through.
        super(RenderType::entityTranslucentCull);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.tail = body.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightFolded = body.getChild("right_folded");
        this.leftFolded = body.getChild("left_folded");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 8).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 1.0F,
                new CubeDeformation(0.0F, 0.0F, -0.2F)), PartPose.offset(0.0F, 4.5F, 0.8F));
        body.addOrReplaceChild("right_folded", CubeListBuilder.create().texOffs(0, 13).addBox(-1.0F, 0.0F, -1.0F, 1.0F, 6.0F, 2.0F,
                new CubeDeformation(-0.2F, 0.0F, 0.0F)), PartPose.offset(-1.3F, 0.0F, 0.5F));
        body.addOrReplaceChild("left_folded", CubeListBuilder.create().texOffs(0, 13).mirror().addBox(0.0F, 0.0F, -1.0F, 1.0F, 6.0F, 2.0F,
                new CubeDeformation(-0.2F, 0.0F, 0.0F)), PartPose.offset(1.3F, 0.0F, 0.5F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(12, 0)
                .addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 17.5F, -0.3F));
        // The bill: a needle, thinner than a pixel.
        head.addOrReplaceChild("bill", CubeListBuilder.create().texOffs(12, 6).addBox(-0.5F, -1.75F, -6.0F, 1.0F, 1.0F, 5.0F,
                new CubeDeformation(-0.28F, -0.28F, 0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 21).addBox(-9.0F, 0.0F, -2.0F, 9.0F, 0.0F, 5.0F),
                PartPose.offset(-1.0F, 17.8F, 0.8F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 21).mirror().addBox(0.0F, 0.0F, -2.0F, 9.0F, 0.0F, 5.0F),
                PartPose.offset(1.0F, 17.8F, 0.8F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(HummingbirdEntity bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(HummingbirdEntity bird, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean flying = bird.isFlying();
        rightWing.visible = flying;
        leftWing.visible = flying;
        rightFolded.visible = !flying;
        leftFolded.visible = !flying;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        // A sip pushes its whole head forward.
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.z -= bird.peckAmount(partialTick) * 0.8F;
        if (flying) {
            // Hung in the air, its tail tucked forward under it; the faster it goes, the flatter it lies.
            float speed = (float) Math.min(1.0, bird.getDeltaMovement().horizontalDistance() * 3.0);
            body.xRot = 0.45F + speed * 0.7F;
            tail.xRot = 0.25F - speed * 0.3F;
            // Its wings beat forward and back as much as up and down.
            rightWing.zRot = 0.25F + (wingBeat - bird.flapSpeed) * 0.75F;
            rightWing.yRot = (wingBeat - bird.flapSpeed) * 0.4F;
            leftWing.zRot = -rightWing.zRot;
            leftWing.yRot = -rightWing.yRot;
            return;
        }
        // Sitting: upright, its wings folded down its back past its tail.
        body.xRot = 0.35F;
        body.y += 0.7F;
        head.y += 0.7F;
        if (bird.isResting()) {
            // In torpor: fluffed up, its bill pointing at the sky.
            head.xRot = -0.55F;
            head.yRot = 0.0F;
            body.xScale = 1.25F;
            body.zScale = 1.25F;
        }
    }
}
