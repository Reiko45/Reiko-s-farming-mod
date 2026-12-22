package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cleanup.SecretaryBirdEntity;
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
 * A secretary bird: a grey eagle in black knee breeches on a crane's legs, with an orange face, a crest of loose quills and two long
 * feathers to its tail. It stamps with one foot and then the other, wings out for balance. Texture 128x128.
 */
public class SecretaryBirdModel extends WaderModel<SecretaryBirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("secretary_bird"), "main");

    private static final float[] FLYING = {1.14F, 0.18F, -1.3F};
    private static final float[] PICKING = {1.95F, 0.35F, -0.75F};
    private static final float[] NAPPING = {-0.05F, -0.2F, 0.45F};
    private static final float[] AIMING = {0.75F, 0.2F, -0.15F};
    private static final int QUILLS = 5;

    private final ModelPart[] quills = new ModelPart[QUILLS * 2];
    private final ModelPart tail;

    public SecretaryBirdModel(ModelPart root) {
        super(root, 2, 5.0F);
        ModelPart crest = head.getChild("crest");
        for (int i = 0; i < QUILLS; i++) {
            quills[i * 2] = crest.getChild("right_quill_" + (i + 1));
            quills[i * 2 + 1] = crest.getChild("left_quill_" + (i + 1));
        }
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.9F, -6.0F, 8.0F, 9.0F, 12.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(62, 0).addBox(-3.5F, -5.85F, -5.3F, 7.0F, 2.0F, 13.0F, new CubeDeformation(-0.4F, -0.45F, -0.3F))
                        .texOffs(0, 21).addBox(-3.5F, 3.15F, -5.3F, 7.0F, 2.0F, 10.0F, new CubeDeformation(-0.4F, -0.45F, -0.3F))
                        .texOffs(88, 33).addBox(-3.5F, -3.7F, -8.2F, 7.0F, 7.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.4F))
                        .texOffs(108, 33).addBox(-3.5F, -4.4F, 5.3F, 7.0F, 7.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 6.4F, 0.0F, -0.16F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.2F))
                        .texOffs(16, 44).addBox(-2.5F, -2.4F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -6.0F, 0.24F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(116, 21).addBox(-1.5F, -4.9F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, 0.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 44).addBox(-2.0F, -3.0F, -2.6F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(66, 16).addBox(-1.5F, -3.6F, -1.9F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(120, 16).addBox(-1.5F, -2.4F, 2.05F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                        .texOffs(56, 60).addBox(-2.5F, -2.925F, -2.2F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.325F, -0.2F))
                        .texOffs(64, 60).addBox(1.5F, -2.925F, -2.2F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.325F, -0.2F)),
                PartPose.offset(0.0F, -4.2F, 0.0F));
        PartDefinition bill = head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(80, 16).addBox(-1.0F, -1.0F, -2.55F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.25F))
                        .texOffs(72, 60).addBox(-1.0F, -1.0725F, -1.3F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.1725F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -0.9F, -2.4F, 0.16F, 0.0F, 0.0F));
        bill.addOrReplaceChild("bill_tip", CubeListBuilder.create()
                        .texOffs(80, 60).addBox(-1.0F, -0.95F, -1.65F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.45F, -0.4F, -0.05F))
                        .texOffs(118, 48).addBox(-0.5F, -0.25F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.45F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -2.2F, 0.65F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(118, 44).addBox(-1.0F, -0.3F, -2.4F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.35F, -0.1F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -2.2F, 0.12F, 0.0F, 0.0F));
        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "quill_1", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 54).addBox(-0.5F, -0.5F, -0.025F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.35F, -0.025F))
                            .texOffs(106, 54).addBox(-1.0F, -0.47F, 4.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.35F, 0.0F)),
                    PartPose.offsetAndRotation(0.5F * out, -2.6F, 1.0F, 0.42F, 0.1F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "quill_2", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 54).addBox(-0.5F, -0.5F, -0.025F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.35F, -0.025F))
                            .texOffs(116, 54).addBox(-1.0F, -0.47F, 4.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.35F, 0.0F)),
                    PartPose.offsetAndRotation(0.9F * out, -2.0F, 1.8F, 0.16F, 0.26F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "quill_3", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 54).addBox(-0.5F, -0.5F, -0.355F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.15F, -0.35F, -0.355F))
                            .texOffs(26, 60).addBox(-1.0F, -0.47F, 3.7F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.35F, -0.2F)),
                    PartPose.offsetAndRotation(0.9F * out, -1.0F, 2.1F, -0.12F, 0.4F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "quill_4", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 16).addBox(-0.5F, -0.5F, -0.02F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.02F))
                            .texOffs(36, 60).addBox(-1.0F, -0.47F, 3.3F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(0.4F * out, -0.2F, 2.2F, -0.4F, 0.12F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            crest.addOrReplaceChild(side + "quill_5", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 16).addBox(-0.5F, -0.5F, -0.02F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.15F, -0.35F, -0.02F))
                            .texOffs(46, 60).addBox(-1.0F, -0.47F, 3.3F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(1.1F * out, -2.4F, 0.4F, 0.62F, 0.42F * out, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(100, 44).addBox(-2.0F, -0.9F, 0.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(54, 44).addBox(-2.5F, -0.2F, 3.4F, 5.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, 6.6F, -0.3F, 0.0F, 0.0F));
        PartDefinition tailLong = tail.addOrReplaceChild("tail_long", CubeListBuilder.create()
                        .texOffs(90, 21).addBox(-1.5F, -0.55F, -0.4F, 3.0F, 1.0F, 10.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -0.2F, 4.0F, -0.1F, 0.0F, 0.0F));
        tailLong.addOrReplaceChild("tail_long_2", CubeListBuilder.create()
                        .texOffs(66, 33).addBox(-1.0F, -0.45F, -0.2F, 2.0F, 1.0F, 9.0F, new CubeDeformation(-0.1F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, -0.14F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 0).addBox(left ? -0.7F : -1.3F, -0.4F, -0.2F, 2.0F, 7.0F, 9.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                            .texOffs(102, 0).addBox(left ? -0.7F : -1.3F, 0.5775F, 6.6F, 2.0F, 6.0F, 7.0F, new CubeDeformation(-0.35F, -0.4225F, -0.4F))
                            .texOffs(90, 44).addBox(left ? -0.2F : -0.8F, 2.0F, 12.4F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.05F, -0.4F, 0.0F)),
                    PartPose.offsetAndRotation(3.8F * out, -4.2F, -5.6F, -0.02F, 0.05F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 54).addBox(left ? 0.0F : -14.0F, -1.0F, -0.7F, 14.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(0, 54).addBox(left ? 0.0F : -14.0F, -0.5F, 1.175F, 14.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.12F, -0.025F))
                            .texOffs(0, 33).addBox(left ? 0.0F : -14.0F, 0.0F, 0.0F, 14.0F, 0.0F, 11.0F),
                    PartPose.offset(3.6F * out, -3.8F, -5.0F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 60).addBox(left ? -0.23F : -10.77F, -1.0F, -0.7F, 11.0F, 2.0F, 2.0F, new CubeDeformation(-0.23F, -0.44F, -0.2F))
                            .texOffs(40, 16).addBox(left ? -0.25F : -8.75F, -0.5F, 0.98F, 9.0F, 1.0F, 4.0F, new CubeDeformation(-0.25F, -0.2F, -0.02F))
                            .texOffs(34, 21).addBox(left ? 0.0F : -17.0F, 0.0F, 0.0F, 17.0F, 0.0F, 11.0F),
                    PartPose.offset(14.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 33).addBox(-2.0F, -3.82F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F))
                            .texOffs(78, 44).addBox(-1.5F, 1.8F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.45F, -0.4F, -0.3F))
                            .texOffs(88, 60).addBox(-1.0F, 5.9F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.37F, -0.1F, -0.37F)),
                    PartPose.offset(2.0F * out, 9.0F, 0.6F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.425F, -0.4F, -0.425F))
                            .texOffs(96, 60).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.25F)),
                    PartPose.offset(0.0F, 7.6F, 0.0F));
            PartDefinition foot = shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 16).addBox(-0.5F, -0.475F, -3.35F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.175F, -0.35F)),
                    PartPose.offset(0.0F, 7.2F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 60).addBox(-0.5F, -0.5325F, -2.78F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.2225F, -0.02F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -0.55F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 60).addBox(-0.5F, -0.5325F, -2.78F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.2675F, -0.02F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, 0.55F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 10).addBox(-0.5F, -0.5325F, -1.575F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.3125F, -0.225F)),
                    PartPose.offsetAndRotation(0.0F, 0.05F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Raises its crest and spreads it. */
    private void crest(float up) {
        for (int i = 0; i < quills.length; i++) {
            quills[i].xRot += 0.35F * up;
            quills[i].yRot += (i % 2 == 0 ? -0.35F : 0.35F) * up;
        }
    }

    @Override
    protected void fly(SecretaryBirdEntity bird, float spread, float age, float pitch) {
        float hard = beating(age, 0.045F);
        float beat = Mth.sin(age * 0.36F) * hard;
        wings(spread, 0.14F + beat * 0.42F, 0.04F + Mth.sin(age * 0.36F - 0.9F) * 0.26F * hard);
        body.y -= beat;
        body.xRot = pitch * 0.35F * spread;
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.05F);
        neck(spread, FLYING);
        trail(spread, 1.45F);
    }

    @Override
    protected void stand(SecretaryBirdEntity bird, float step, float moving, float age, float yaw, float pitch) {
        stepping(step, moving);
        float into = into(bird, 10.0F);
        switch (bird.getAction()) {
            case FORAGING -> {
                body.xRot += 0.45F * into;
                neck(into, PICKING);
                probe(age, into);
            }
            case RESTING -> {
                onOneLeg(into, age);
                neck(into, NAPPING);
            }
            case STOMPING -> stamp(bird.actionTicks(partialTick), into(bird, 4.0F), age);
            default -> {
                nod(step, moving);
                look(yaw, pitch);
                crest(Mth.clamp((Mth.sin(age * 0.023F) - 0.8F) * 6.0F, 0.0F, 1.0F));
            }
        }
    }

    /** Up with a knee, and down like a hammer; then the other. */
    private void stamp(float at, float into, float age) {
        neck(into, AIMING);
        body.xRot -= 0.1F * into;
        crest(into);
        show(true);
        wings(0.7F * into, (0.55F + 0.12F * Mth.sin(age * 0.9F)) * into, 0.12F);
        float kick = at / SecretaryBirdEntity.KICK_EVERY;
        // Slowly up, and down in no time.
        float lift = Mth.frac(kick);
        lift = lift < 0.75F ? Mth.sin(lift / 0.75F * Mth.HALF_PI) : 1.0F - (lift - 0.75F) * 4.0F;
        boolean right = Mth.floor(kick) % 2 == 0;
        ModelPart leg = right ? rightLeg : leftLeg;
        ModelPart shin = right ? rightShin : leftShin;
        leg.xRot = -1.15F * lift * into;
        shin.xRot = 0.95F * lift * into;
        body.y -= 0.5F * lift * into;
    }
}
