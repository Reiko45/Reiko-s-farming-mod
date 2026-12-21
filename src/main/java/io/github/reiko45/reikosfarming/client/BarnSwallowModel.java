package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swallow.BarnSwallowEntity;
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
 * A barn swallow: a slim body, steel-blue above and warm buff below; a round head with a rusty-red forehead and throat and a
 * tiny black bill; long, narrow, pointed wings (flat planes, blue on top and pale beneath); a short tail with its two long
 * outer streamers making the deep fork, white-spotted underneath; and tiny dark legs.
 *
 * <p>Perched, it sits a little upright with its wings folded along its sides, their tips crossing over the base of the tail.
 * In flight its body lies level, its legs are tucked away, its wings swing out to the sides, swept back, and beat fast, and its
 * tail streamers spread.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The renderer passes the wing beat in as
 * {@code ageInTicks}, the way a parrot's is. The flat wings and tail have different colours on each face, so it's drawn with a
 * culled render type: the face turned away from you isn't drawn over the one turned towards you.
 */
public class BarnSwallowModel extends HierarchicalModel<BarnSwallowEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("barn_swallow"), "main");

    /** How far a perched swallow's body tips up from level, in radians. */
    private static final float PERCH_TILT = 0.45F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart rightStreamer;
    private final ModelPart leftStreamer;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BarnSwallowModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.tail = root.getChild("tail");
        this.rightStreamer = root.getChild("right_streamer");
        this.leftStreamer = root.getChild("left_streamer");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(12, 9).addBox(-0.5F, -0.8F, -3.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 19.5F, -3.0F));
        // Each wing a flat plane hanging from the shoulder: its length runs down, its width front to back.
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(18, 0).addBox(0.0F, 0.0F, -2.5F, 0.0F, 7.0F, 3.0F),
                PartPose.offset(-1.5F, 19.0F, -1.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(18, 0).mirror().addBox(0.0F, 0.0F, -2.5F, 0.0F, 7.0F, 3.0F),
                PartPose.offset(1.5F, 19.0F, -1.0F));
        // The tail: a short flat middle and the two long streamers either side, all flat planes lying back from the rump.
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 15).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 0.0F, 3.0F),
                PartPose.offset(0.0F, 19.8F, 3.0F));
        root.addOrReplaceChild("right_streamer", CubeListBuilder.create().texOffs(8, 15).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 6.0F),
                PartPose.offset(-0.6F, 19.7F, 3.2F));
        root.addOrReplaceChild("left_streamer", CubeListBuilder.create().texOffs(8, 15).mirror().addBox(-0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 6.0F),
                PartPose.offset(0.6F, 19.7F, 3.2F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(24, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(-0.8F, 22.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.8F, 22.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BarnSwallowEntity swallow, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // (Resetting the pose leaves visibility alone, and the model is shared: show the legs again after a flier hid them.)
        rightLeg.visible = true;
        leftLeg.visible = true;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        float tailLength = swallow.isYoungLooking() ? 0.55F : 1.0F;
        rightStreamer.zScale = tailLength;
        leftStreamer.zScale = tailLength;
        if (swallow.isFlying()) {
            // Level in the air: wings out to the sides and swept back, beating; legs tucked away; the tail fork spread.
            rightWing.xRot = 0.35F;
            leftWing.xRot = 0.35F;
            rightWing.zRot = 1.1F + wingBeat * 0.45F;
            leftWing.zRot = -rightWing.zRot;
            rightStreamer.yRot = -0.3F;
            leftStreamer.yRot = 0.3F;
            tail.xRot = -0.05F;
            rightLeg.visible = false;
            leftLeg.visible = false;
            return;
        }
        // Perched: sitting upright, its breast lifted and its tail dipped, the long wings folded along its sides with their
        // tips crossing down over the tail; everything is set where the tilted body puts it.
        body.xRot = -PERCH_TILT;
        head.y = 18.6F;
        head.z = -2.6F;
        rightWing.xRot = 1.42F - PERCH_TILT;
        leftWing.xRot = 1.42F - PERCH_TILT;
        rightWing.zRot = 0.06F;
        leftWing.zRot = -0.06F;
        rightWing.y = 18.7F;
        leftWing.y = 18.7F;
        rightWing.z = -0.25F;
        leftWing.z = -0.25F;
        tail.y = 21.2F;
        tail.xRot = 0.6F;
        rightStreamer.y = 21.15F;
        leftStreamer.y = 21.15F;
        rightStreamer.z = 3.2F;
        leftStreamer.z = 3.2F;
        rightStreamer.xRot = 0.5F;
        leftStreamer.xRot = 0.5F;
        rightStreamer.yRot = -0.12F;
        leftStreamer.yRot = 0.12F;
        rightLeg.y = 21.85F;
        leftLeg.y = 21.85F;
        rightLeg.z = -0.65F;
        leftLeg.z = -0.65F;
    }
}
