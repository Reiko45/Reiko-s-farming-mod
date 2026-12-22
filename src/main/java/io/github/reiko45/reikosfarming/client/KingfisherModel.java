package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kingfisher.KingfisherEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A kingfisher: a stubby body with a head too big for it, a long straight dagger of a bill, a shaggy crest (raised on a belted one), a
 * short tail and tiny feet. It sits upright and still, dives with its wings swept back and its bill straight ahead, knocks a fish
 * from side to side on its perch, and sleeps with its head drawn in. The renderer passes the wing beat in as {@code ageInTicks},
 * the way a parrot's is. Texture 32x32.
 */
public class KingfisherModel extends HierarchicalModel<KingfisherEntity> implements MouthItemLayer.Mouth<KingfisherEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("kingfisher"), "main");
    /** How far a perched one's body tips up from level, in radians. */
    private static final float PERCH_TILT = 0.75F;

    private final ModelPart root;
    /** The whole bird, turned about its middle in a dive. */
    private final ModelPart bird;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart crest;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart feet;
    private float partialTick;

    public KingfisherModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.bird = root.getChild("bird");
        this.body = bird.getChild("body");
        this.head = bird.getChild("head");
        this.crest = head.getChild("crest");
        this.rightWing = bird.getChild("right_wing");
        this.leftWing = bird.getChild("left_wing");
        this.tail = bird.getChild("tail");
        this.feet = bird.getChild("feet");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition bird = mesh.getRoot().addOrReplaceChild("bird", CubeListBuilder.create(), PartPose.offset(0.0F, 20.5F, 0.0F));
        bird.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 5.0F),
                PartPose.ZERO);
        PartDefinition head = bird.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 8).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 3.0F, 4.0F)
                        .texOffs(16, 8).addBox(-0.5F, -1.6F, -6.5F, 1.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, -1.0F, -1.8F));
        // The crest: a ragged flat tuft over the crown and down the back of the head.
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(16, 14).addBox(0.0F, -2.0F, -2.0F, 0.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, -2.9F, 0.0F));
        bird.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(16, 0).addBox(0.0F, 0.0F, -1.5F, 0.0F, 5.0F, 3.0F),
                PartPose.offset(-1.6F, -1.2F, -0.8F));
        bird.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(16, 0).mirror().addBox(0.0F, 0.0F, -1.5F, 0.0F, 5.0F, 3.0F),
                PartPose.offset(1.6F, -1.2F, -0.8F));
        bird.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 0.0F, 3.0F),
                PartPose.offset(0.0F, -0.5F, 2.3F));
        bird.addOrReplaceChild("feet", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 2.5F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(KingfisherEntity kingfisher, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(KingfisherEntity kingfisher, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        feet.visible = true;
        crest.visible = kingfisher.getKind() == KingfisherEntity.Kind.BELTED;
        KingfisherEntity.Action action = kingfisher.getAction();
        if (action == KingfisherEntity.Action.DIVING) {
            // Bill first, wings swept back.
            bird.xRot = headPitch * Mth.DEG_TO_RAD;
            rightWing.xRot = 1.45F;
            leftWing.xRot = 1.45F;
            rightWing.zRot = 0.35F;
            leftWing.zRot = -0.35F;
            crest.xRot = -0.3F;
            feet.visible = false;
            return;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.7F;
        if (kingfisher.isFlying()) {
            rightWing.xRot = 0.2F;
            leftWing.xRot = 0.2F;
            rightWing.zRot = 1.2F + wingBeat * 0.6F;
            leftWing.zRot = -rightWing.zRot;
            feet.visible = false;
            return;
        }
        // Perched: sat well up, its folded wings along its back.
        body.xRot = -PERCH_TILT;
        head.y = -2.3F;
        head.z = -1.0F;
        rightWing.xRot = 1.45F - PERCH_TILT;
        leftWing.xRot = 1.45F - PERCH_TILT;
        rightWing.y = -1.6F;
        leftWing.y = -1.6F;
        tail.y = 1.2F;
        tail.z = 1.8F;
        tail.xRot = -PERCH_TILT * 0.9F;
        float time = kingfisher.tickCount + partialTick;
        if (action == KingfisherEntity.Action.BEATING) {
            // Whack, whack, from side to side.
            head.yRot = Mth.sin(time * 0.9F) * 0.8F;
            head.zRot = Mth.cos(time * 0.9F) * 0.25F;
            head.xRot = 0.35F;
        } else if (action == KingfisherEntity.Action.ROOSTING) {
            head.y = -1.5F;
            head.yRot = 0.0F;
            head.xRot = 0.3F;
            crest.xRot = -0.3F;
        }
    }

    @Override
    public void translateToMouth(KingfisherEntity kingfisher, PoseStack pose) {
        root.translateAndRotate(pose);
        bird.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, -0.8F / 16.0F, -5.5F / 16.0F);
    }
}
