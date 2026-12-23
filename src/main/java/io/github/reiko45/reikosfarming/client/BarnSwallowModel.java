package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swallow.BarnSwallowEntity;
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
 * A barn swallow: a slim body, steel-blue above and warm buff below; a round head with a rusty-red forehead and throat and a
 * tiny black bill; long, narrow, pointed wings (folded along its back, or spread: see {@link BirdWings}); a short tail with its two long
 * outer streamers making the deep fork, white-spotted underneath; and tiny dark legs.
 *
 * <p>Perched, it sits a little upright with its wings folded along its sides, their tips crossing over the base of the tail.
 * In flight its body lies level, its legs are tucked away, its wings swing out to the sides, swept back, and beat fast, and its
 * tail streamers spread.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The flat wings and tail have different colours on each face, so it's drawn with a
 * culled render type: the face turned away from you isn't drawn over the one turned towards you.
 */
public class BarnSwallowModel extends HierarchicalModel<BarnSwallowEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("barn_swallow"), "main");

    /** How far a perched swallow's body tips up from level, in radians. */
    private static final float PERCH_TILT = 0.45F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final BirdWings wings;
    private final ModelPart tail;
    private final ModelPart rightStreamer;
    private final ModelPart leftStreamer;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public BarnSwallowModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.wings = new BirdWings(body, root);
        this.tail = root.getChild("tail");
        this.rightStreamer = root.getChild("right_streamer");
        this.leftStreamer = root.getChild("left_streamer");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.5F, -2.875F, 3.0F, 3.0F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 9).addBox(-1.25F, -1.875F, -2.375F, 2.5F, 0.5F, 5.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(0, 20).addBox(-1.25F, -1.25F, -3.375F, 2.5F, 2.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(7, 15).addBox(-1.25F, 1.25F, -2.25F, 2.5F, 0.5F, 4.0F)
                        .texOffs(24, 20).addBox(-1.0F, -1.25F, 2.25F, 2.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 15).addBox(left ? 0.0F : -0.5F, 0.0F, 0.0F, 0.5F, 2.0F, 3.0F)
                            .texOffs(26, 9).addBox(left ? -0.05F : -0.45F, 0.15F, 2.5F, 0.5F, 1.5F, 2.5F, new CubeDeformation(-0.01F, 0.04F, 0.04F))
                            .texOffs(20, 15).addBox(left ? -0.1F : -0.4F, 0.35F, 4.5F, 0.5F, 1.0F, 3.5F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(1.45F * out, -1.35F, -1.75F, 0.05F, -0.05F * out, -0.06F * out));
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(15, 9).addBox(-1.25F, -2.25F, -2.25F, 2.5F, 2.5F, 3.0F, new CubeDeformation(0.04F))
                        .texOffs(0, 27).addBox(-1.0F, -2.625F, -1.75F, 2.0F, 0.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(16, 20).addBox(-1.0F, -0.125F, -1.75F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, 19.5F, -3.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(0, 30).addBox(-0.75F, -0.325F, -0.625F, 1.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, -0.075F, -0.125F))
                        .texOffs(30, 13).addBox(-0.25F, -0.275F, -0.9F, 0.5F, 0.5F, 0.5F, new CubeDeformation(0.0F, -0.075F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -0.75F, -2.1F, 0.1F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(8, 27).addBox(-0.75F, -0.375F, -0.625F, 1.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(7, 20).addBox(-1.0F, -0.225F, 0.5F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, 19.8F, 3.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The long outer feathers of its forked tail.
            root.addOrReplaceChild(side + "streamer", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 0).addBox(-0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 6.5F),
                    PartPose.offset(0.6F * out, 19.7F, 3.2F));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 7).addBox(left ? 0.0F : -3.0F, -0.25F, -0.5F, 3.0F, 0.5F, 1.5F)
                            .texOffs(23, 27).addBox(left ? 0.0F : -3.0F, -0.25F, 1.0F, 3.0F, 0.5F, 1.0F)
                            .texOffs(17, 24).addBox(left ? 0.0F : -3.0F, 0.0F, 0.0F, 3.0F, 0.0F, 2.5F),
                    PartPose.offset(1.35F * out, 19.2F, -1.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 27).addBox(left ? -0.1F : -3.4F, -0.25F, -0.25F, 3.5F, 0.5F, 1.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                            .texOffs(0, 24).addBox(left ? 0.0F : -6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 2.5F),
                    PartPose.offset(3.0F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 7).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(30, 7).addBox(-0.25F, 0.15F, -0.25F, 0.5F, 1.5F, 0.5F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offset(0.8F * out, 22.0F, 0.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 13).addBox(-0.25F, 0.0F, -1.1F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 15).addBox(-0.25F, 0.0F, -1.15F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.04F, 0.04F, -0.11F)),
                    PartPose.offset(0.0F, 1.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 17).addBox(-0.25F, 0.0F, -1.075F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.145F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 14).addBox(-0.25F, 0.0F, -0.475F, 0.5F, 0.5F, 0.5F, new CubeDeformation(0.08F, 0.08F, 0.055F)),
                    PartPose.offsetAndRotation(0.0F, 1.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(BarnSwallowEntity swallow, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(BarnSwallowEntity swallow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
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
            wings.flap(1.0F, Mth.lerp(partialTick, swallow.oFlap, swallow.flap));
            rightStreamer.yRot = -0.3F;
            leftStreamer.yRot = 0.3F;
            tail.xRot = -0.05F;
            rightLeg.visible = false;
            leftLeg.visible = false;
            return;
        }
        // Perched: sitting upright, its breast lifted and its tail dipped, the long wings folded along its sides with their
        // tips crossing down over the tail; everything is set where the tilted body puts it.
        wings.fold();
        body.xRot = -PERCH_TILT;
        head.y = 18.6F;
        head.z = -2.6F;
        for (ModelPart feathers : new ModelPart[] {tail, rightStreamer, leftStreamer}) {
            ModelPoses.tilt(feathers, body.y, body.z, -PERCH_TILT);
        }
        tail.xRot += 0.15F;
        rightStreamer.xRot += 0.1F;
        leftStreamer.xRot += 0.1F;
        rightStreamer.yRot = -0.12F;
        leftStreamer.yRot = 0.12F;
        rightLeg.y = 21.85F;
        leftLeg.y = 21.85F;
        rightLeg.z = -0.65F;
        leftLeg.z = -0.65F;
    }
}
