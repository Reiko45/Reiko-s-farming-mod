package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.island.FrigatebirdEntity;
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
 * A magnificent frigatebird: all wing, bent like a bow, with a long hooked bill and a tail like a pair of scissors. It hangs in the wind for
 * hours, opening and shutting its tail to steer. On the ground it's next to nothing, till he throws his head back, spreads his wings and blows
 * up a red balloon as big as he is, and drums on it with his bill. Texture 128x128.
 */
public class FrigatebirdModel extends ShoreBirdModel<FrigatebirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("frigatebird"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.66F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart pouch;
    private final ModelPart balloon;
    private final ModelPart tail;
    private final ModelPart rightFork;
    private final ModelPart leftFork;

    public FrigatebirdModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.pouch = neck.getChild("pouch");
        this.balloon = neck.getChild("balloon");
        this.tail = body.getChild("tail");
        this.rightFork = tail.getChild("right_fork");
        this.leftFork = tail.getChild("left_fork");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.6F, -6.0F, 7.0F, 7.0F, 12.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(94, 19).addBox(-3.0F, -4.45F, -5.2F, 6.0F, 2.0F, 10.0F, new CubeDeformation(-0.2F, -0.45F, 0.0F))
                        .texOffs(104, 49).addBox(-3.0F, -3.0F, -7.4F, 6.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(0, 59).addBox(-2.5F, -3.2F, 5.3F, 5.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.4F, -0.3F))
                        .texOffs(68, 38).addBox(-3.0F, 2.8F, -4.9F, 6.0F, 1.0F, 9.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 15.4F, 0.4F, -0.42F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(108, 0).addBox(-2.0F, -6.3F, -1.9F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(22, 49).addBox(-2.5F, -1.9F, -2.4F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, -5.4F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-2.5F, -3.4F, -3.2F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(76, 59).addBox(-2.0F, -3.6F, -2.6F, 4.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(42, 49).addBox(-1.5F, -1.3F, -9.4F, 3.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F))
                        .texOffs(94, 59).addBox(-1.0F, -1.2F, -12.4F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.065F, -0.165F, -0.365F))
                        .texOffs(120, 49).addBox(-1.0F, -1.3F, -13.5F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, -0.2F, -0.2F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 49).addBox(-1.0F, -0.25F, -8.6F, 2.0F, 1.0F, 9.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F)),
                PartPose.offset(0.0F, 0.6F, -2.6F));
        // The same, with the air let out.
        neck.addOrReplaceChild("pouch", CubeListBuilder.create()
                        .texOffs(52, 59).addBox(-2.0F, -0.6F, -1.4F, 4.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, -2.0F, 0.12F, 0.0F, 0.0F));
        // His bag, blown up as big as he is.
        neck.addOrReplaceChild("balloon", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-5.0F, 1.0F, -9.2F, 10.0F, 10.0F, 9.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F))
                        .texOffs(56, 19).addBox(-6.0F, 2.5F, -8.1F, 12.0F, 7.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F))
                        .texOffs(0, 19).addBox(-3.5F, 0.0F, -7.9F, 7.0F, 12.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(62, 49).addBox(-3.5F, 2.5F, -10.3F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -1.6F, -0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 0).addBox(left ? -1.15F : -1.85F, -1.0F, -1.4F, 3.0F, 6.0F, 13.0F, new CubeDeformation(-0.45F, -0.2F, 0.0F))
                            .texOffs(28, 19).addBox(left ? -0.7F : -1.3F, -0.2F, 10.4F, 2.0F, 4.0F, 12.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(3.4F * out, -2.6F, -4.4F, 0.0F, -0.03F * out, -0.06F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(22, 38).addBox(left ? -0.9F : -13.1F, -0.5F, -1.8F, 14.0F, 1.0F, 9.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                            .texOffs(0, 67).addBox(left ? -0.4F : -11.6F, -1.0F, -2.4F, 12.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.3F)),
                    PartPose.offset(2.8F * out, -2.8F, -3.4F));
            PartDefinition tip = wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 59).addBox(left ? -0.7F : -11.3F, -0.5F, -1.4F, 12.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(12.6F * out, 0.0F, -0.2F, 0.0F, -0.3F * out, 0.0F));
            tip.addOrReplaceChild(side + "finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 35).addBox(left ? -0.5F : -11.5F, -0.5F, -0.85F, 12.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(10.6F * out, -0.12F, -0.6F, 0.0F, -0.12F * out, -0.02F * out));
            tip.addOrReplaceChild(side + "finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 35).addBox(left ? -0.7F : -8.3F, -0.5F, -0.85F, 9.0F, 1.0F, 2.0F, new CubeDeformation(-0.3F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(10.6F * out, 0.0F, 0.8F, 0.0F, -0.19F * out, -0.02F * out));
            tip.addOrReplaceChild(side + "finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 35).addBox(left ? -0.4F : -4.6F, -0.5F, -0.85F, 5.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.25F, -0.15F)),
                    PartPose.offsetAndRotation(10.6F * out, 0.12F, 2.2F, 0.0F, -0.26F * out, -0.02F * out));
        }
        // Forked like a pair of scissors.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(80, 49).addBox(-2.5F, -0.5F, -1.1F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, 6.4F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "fork", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 38).addBox(left ? -1.4F : -1.6F, -0.5F, -0.8F, 3.0F, 1.0F, 9.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                            .texOffs(108, 12).addBox(left ? -0.85F : -1.15F, -0.5F, 7.8F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.25F, -0.15F, 0.0F)),
                    PartPose.offsetAndRotation(1.4F * out, 0.0F, 5.0F, 0.0F, 0.1F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 59).addBox(-1.5F, -2.1F, -1.4F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                    PartPose.offset(1.7F * out, 18.6F, 1.6F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 59).addBox(-1.0F, -0.1F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.45F, -0.3F, -0.45F))
                            .texOffs(114, 59).addBox(-1.5F, 3.25F, -2.9F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.1F, -0.05F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 1.2F, 0.0F, 0.0F, -0.15F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.4F;
    }

    @Override
    public void setupAnim(FrigatebirdEntity frigatebird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // resetPose leaves scale and visibility alone.
        balloon.visible = false;
        pouch.visible = true;
        super.setupAnim(frigatebird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float headScale = frigatebird.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
    }

    @Override
    protected void fly(FrigatebirdEntity frigatebird, float spread, float age, float pitch) {
        body.xRot = Mth.lerp(spread, body.xRot, pitch * 0.5F);
        neck.xRot = Mth.lerp(spread, neck.xRot, 1.1F);
        neck.y += 1.0F * spread;
        neck.z += 0.6F * spread;
        head.xRot = Mth.lerp(spread, head.xRot, -1.15F - pitch * 0.4F);
        head.yRot = Mth.sin(age * 0.037F) * 0.4F * spread;
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.02F);
        trail(spread, 1.42F);
        rightLeg.y -= 2.6F * spread;
        leftLeg.y -= 2.6F * spread;
        rightLeg.z += 3.0F * spread;
        leftLeg.z += 3.0F * spread;
        float climbing = Mth.clamp((float) (frigatebird.getY() - frigatebird.yo) * 9.0F, 0.0F, 1.0F);
        float beat = Mth.sin(age * 0.26F) * climbing;
        float wobble = Mth.sin(age * 0.08F) * 0.03F;
        wings(spread, 0.2F + wobble + beat * 0.45F, -0.22F + wobble + Mth.sin(age * 0.26F - 0.9F) * climbing * 0.4F);
        rightWing.yRot = -0.12F * spread;
        leftWing.yRot = 0.12F * spread;
        float turning = Mth.clamp(Mth.degreesDifference(frigatebird.yRotO, frigatebird.getYRot()) * 0.13F, -0.6F, 0.6F) * spread;
        body.zRot = -turning;
        body.y -= beat * 1.1F * spread;
        // The scissors open in a turn.
        float open = 0.12F + Math.abs(turning) * 0.7F + Math.max(0.0F, Mth.sin(age * 0.05F)) * 0.15F;
        rightFork.yRot -= open * spread;
        leftFork.yRot += open * spread;
        tail.zRot = turning * 0.5F;
    }

    @Override
    protected void stand(FrigatebirdEntity frigatebird, float step, float moving, float age, float yaw, float pitch) {
        body.zRot = Mth.sin(step) * 0.12F * moving;
        neck.zRot = -body.zRot;
        neck.yRot = yaw * 0.4F;
        head.yRot = yaw * 0.5F;
        head.xRot += pitch * 0.6F;
        if (frigatebird.getAction() == FrigatebirdEntity.Action.DISPLAYING) {
            show(into(frigatebird, 30.0F), age, frigatebird.isBaby());
        }
    }

    /** Wings out and shivering, head thrown back, and the balloon between them. */
    private void show(float full, float age, boolean baby) {
        boolean blown = !baby && full > 0.08F;
        balloon.visible = blown;
        pouch.visible = !blown;
        float tremble = Mth.sin(age * 0.9F) * 0.015F;
        balloon.xScale = 0.3F + 0.56F * full + tremble;
        balloon.yScale = balloon.xScale;
        balloon.zScale = balloon.xScale;
        balloon.xRot += 0.34F * full;
        balloon.y += 1.2F * full;
        neck.xRot -= 0.4F * full;
        // Now and then his bill comes rattling down on it.
        float drumming = Mth.clamp(Mth.sin(age * 0.105F) * 3.0F - 1.0F, 0.0F, 1.0F) * full;
        head.xRot -= 0.42F * full - (0.25F + 0.12F * Mth.sin(age * 1.9F)) * drumming;
        head.zRot = Mth.sin(age * 0.1F) * 0.16F * full;
        jaw.xRot += 0.1F * drumming;
        show(true);
        wings(0.45F + 0.4F * full, -0.12F * full + Mth.sin(age * 1.1F) * 0.05F * full, 0.1F);
        rightWing.yRot = 0.25F * full;
        leftWing.yRot = -0.25F * full;
        tail.xRot += 0.15F * full;
    }

    @Override
    public void translateToMouth(FrigatebirdEntity frigatebird, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, 0.5F / 16.0F, -8.0F / 16.0F);
    }
}
