package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.showybird.LyrebirdEntity;
import io.github.reiko45.reikosfarming.showybird.StageBird;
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
 * A lyrebird: a brown bird with strong grey legs. A cock's tail is as long as he is, and when he dances it goes up and over his head: two
 * barred ribbons curled at the ends, in the shape of a lyre, and between them a veil of lace that shivers. A hen's is plain. Texture 128x128.
 */
public class LyrebirdModel extends LandBirdModel<LyrebirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("lyrebird"), "main");

    private static final float[] FLYING = {1.2F, 0.1F, -1.3F};
    private static final float[] PICKING = {1.75F, 0.25F, -0.65F};
    private static final float[] NAPPING = {0.15F, -0.6F, 0.65F};
    private static final int VEILS = 3;

    private final ModelPart train;
    private final ModelPart henTail;
    private final ModelPart[][] sides = new ModelPart[2][];

    public LyrebirdModel(ModelPart root) {
        super(root, 2, 4.0F);
        this.train = tail.getChild("train");
        this.henTail = tail.getChild("hen_tail");
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "right_" : "left_";
            ModelPart lyre = train.getChild(side + "lyre");
            ModelPart second = lyre.getChild(side + "lyre_2");
            sides[i] = new ModelPart[4 + VEILS * 2];
            sides[i][0] = lyre;
            sides[i][1] = second;
            sides[i][2] = second.getChild(side + "lyre_3");
            sides[i][3] = train.getChild(side + "wire");
            for (int v = 0; v < VEILS; v++) {
                sides[i][4 + v * 2] = train.getChild(side + "veil_" + (v + 1));
                sides[i][5 + v * 2] = sides[i][4 + v * 2].getChild(side + "veil_" + (v + 1) + "_end");
            }
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.2F, -5.6F, 8.0F, 8.0F, 11.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(38, 0).addBox(-3.0F, -5.05F, -4.7F, 6.0F, 2.0F, 11.0F, new CubeDeformation(-0.1F, -0.45F, -0.1F))
                        .texOffs(30, 19).addBox(-3.0F, 3.1F, -4.9F, 6.0F, 1.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(100, 49).addBox(-3.0F, -3.2F, -6.95F, 6.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.05F))
                        .texOffs(50, 40).addBox(-3.0F, -3.8F, 4.4F, 6.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.2F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create()
                        .texOffs(104, 40).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(108, 30).addBox(-2.5F, -2.1F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -5.6F, 0.42F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
                        .texOffs(116, 49).addBox(-1.5F, -4.2F, -1.5F, 3.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -3.8F, 0.0F, 0.14F, 0.0F, 0.0F));
        PartDefinition head = neck2.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(68, 40).addBox(-2.0F, -2.9F, -2.5F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                        .texOffs(114, 13).addBox(-1.5F, -3.5F, -1.7F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(32, 58).addBox(-1.0F, -1.0F, -2.7F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.25F, -0.4F, -0.1F))
                        .texOffs(114, 9).addBox(-0.5F, -0.4F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.05F, -0.05F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -2.3F, 0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(12, 65).addBox(-1.0F, -0.15F, -2.7F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                        .texOffs(120, 9).addBox(-0.5F, -0.255F, -4.05F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.275F, -0.35F)),
                PartPose.offsetAndRotation(0.0F, -0.3F, -2.2F, 0.08F, 0.0F, 0.0F));
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(20, 58).addBox(-1.5F, -0.85F, -0.4F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.45F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.9F, 1.9F, 0.25F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(38, 13).addBox(-2.0F, -1.0F, -1.1F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 5.6F, 0.22F, 0.0F, 0.0F));
        PartDefinition train = tail.addOrReplaceChild("train", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition lyre = train.addOrReplaceChild(side + "lyre", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 49).addBox(-1.5F, -0.4775F, 0.0F, 3.0F, 1.0F, 7.0F, new CubeDeformation(-0.2F, -0.3225F, 0.0F)),
                    PartPose.offsetAndRotation(1.0F * out, 0.0F, 0.4F, 0.0F, 0.3F * out, 0.0F));
            PartDefinition lyre2 = lyre.addOrReplaceChild(side + "lyre_2", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 40).addBox(-2.0F, -0.5F, -0.3F, 4.0F, 1.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 6.6F, 0.05F, -0.22F * out, 0.0F));
            PartDefinition lyre3 = lyre2.addOrReplaceChild(side + "lyre_3", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 58).addBox(-2.0F, -0.5F, -0.3F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 7.4F, 0.1F, -0.3F * out, 0.0F));
            PartDefinition lyre4 = lyre3.addOrReplaceChild(side + "lyre_4", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 13).addBox(-2.0F, -0.5F, -0.6F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 5.4F, 0.2F, 0.85F * out, 0.0F));
            lyre4.addOrReplaceChild(side + "lyre_5", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 65).addBox(-1.5F, -0.5F, -0.4F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 2.8F, 0.25F, 0.95F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wire = train.addOrReplaceChild(side + "wire", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 0).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 11.0F, new CubeDeformation(-0.25F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(0.5F * out, -0.7F, 0.4F, 0.03F, 0.05F * out, 0.0F));
            wire.addOrReplaceChild(side + "wire_2", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 40).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 8.0F, new CubeDeformation(-0.25F, -0.35F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.1F, 0.35F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition veil1 = train.addOrReplaceChild(side + "veil_1", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 30).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 9.0F),
                    PartPose.offsetAndRotation(0.5F * out, -0.42F, 0.2F, 0.0F, 0.24F * out, 0.0F));
            veil1.addOrReplaceChild(side + "veil_1_end", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 19).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 10.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, 0.1F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition veil2 = train.addOrReplaceChild(side + "veil_2", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 30).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 9.0F),
                    PartPose.offsetAndRotation(0.5F * out, -0.62F, 0.2F, 0.0F, 0.13F * out, 0.0F));
            veil2.addOrReplaceChild(side + "veil_2_end", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 19).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 10.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, 0.1F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition veil3 = train.addOrReplaceChild(side + "veil_3", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 40).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 0.0F, 9.0F),
                    PartPose.offsetAndRotation(0.5F * out, -0.82F, 0.2F, 0.0F, 0.04F * out, 0.0F));
            veil3.addOrReplaceChild(side + "veil_3_end", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 30).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 0.0F, 10.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, 0.1F, 0.0F, 0.0F));
        }
        tail.addOrReplaceChild("hen_tail", CubeListBuilder.create()
                        .texOffs(30, 30).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 9.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(0, 19).addBox(-2.5F, -0.45F, 7.0F, 5.0F, 1.0F, 10.0F, new CubeDeformation(-0.1F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 0).addBox(left ? -0.75F : -1.25F, 0.0F, -0.2F, 2.0F, 5.0F, 7.0F, new CubeDeformation(-0.25F, 0.0F, -0.2F))
                            .texOffs(114, 0).addBox(left ? -0.75F : -1.25F, 0.9F, 5.4F, 2.0F, 4.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                            .texOffs(66, 13).addBox(left ? -0.25F : -0.75F, 1.6F, 9.3F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                    PartPose.offsetAndRotation(3.6F * out, -3.2F, -4.4F, 0.02F, 0.04F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 58).addBox(left ? 0.0F : -8.0F, -1.0F, -0.7F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(74, 13).addBox(left ? 0.0F : -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.12F, -0.2F))
                            .texOffs(48, 49).addBox(left ? 0.0F : -8.0F, 0.0F, 0.0F, 8.0F, 0.0F, 8.0F),
                    PartPose.offset(3.4F * out, -3.0F, -3.8F));
            wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 58).addBox(left ? -0.21F : -5.79F, -1.0F, -0.7F, 6.0F, 2.0F, 2.0F, new CubeDeformation(-0.21F, -0.44F, -0.2F))
                            .texOffs(108, 58).addBox(left ? -0.25F : -4.75F, -0.5F, 0.94F, 5.0F, 1.0F, 3.0F, new CubeDeformation(-0.25F, -0.2F, -0.06F))
                            .texOffs(14, 49).addBox(left ? 0.0F : -9.0F, 0.0F, 0.0F, 9.0F, 0.0F, 8.0F),
                    PartPose.offset(8.0F * out, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 49).addBox(-1.5F, -2.72F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                            .texOffs(42, 58).addBox(-1.0F, 1.22F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.048F, -0.32F, -0.344F)),
                    PartPose.offset(1.9F * out, 17.2F, 0.6F));
            PartDefinition foot = leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 19).addBox(-1.0F, -4.7F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                    PartPose.offset(0.0F, 6.7F, 0.0F));
            foot.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 58).addBox(-0.5F, -0.76F, -3.556F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.185F, -0.244F))
                            .texOffs(120, 26).addBox(-0.5F, -0.67F, -4.212F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 13).addBox(-0.5F, -0.76F, -4.38F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.08F, -0.14F, -0.42F))
                            .texOffs(124, 26).addBox(-0.5F, -0.67F, -4.86F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offset(0.0F, 0.0F, 0.0F));
            foot.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 58).addBox(-0.5F, -0.7825F, -3.556F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.08F, -0.2525F, -0.244F))
                            .texOffs(120, 44).addBox(-0.5F, -0.67F, -4.212F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.5F * out, 0.0F));
            foot.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 40).addBox(-0.5F, -0.7825F, -2.57F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.08F, -0.2975F, -0.23F))
                            .texOffs(124, 44).addBox(-0.5F, -0.67F, -3.24F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.24F, -0.23F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LyrebirdEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(bird, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        train.visible = !bird.isFemale() && !bird.isBaby();
        henTail.visible = !train.visible;
        // A hair apart, so the two halves of the veil don't flicker where they cross.
        sides[1][0].y -= 0.1F;
        for (int v = 0; v < VEILS; v++) {
            sides[1][4 + v * 2].y -= 0.1F;
        }
    }

    @Override
    protected float[] flying() {
        return FLYING;
    }

    @Override
    protected float[] picking() {
        return PICKING;
    }

    @Override
    protected float[] napping() {
        return NAPPING;
    }

    @Override
    protected float pace() {
        return 0.6F;
    }

    @Override
    protected float gliding() {
        return 0.09F;
    }

    @Override
    protected void act(LyrebirdEntity bird, float into, float at, float age, float yaw, float pitch) {
        switch (bird.getAction()) {
            case DISPLAYING -> {
                float up = swell(at, StageBird.DISPLAY_TIME, 26.0F);
                open(up, age);
                body.xRot += 0.1F * up;
                // He steps from side to side under it, and sings.
                float step = Mth.sin(at * 0.2F);
                root.x = 1.6F * step * up;
                body.zRot = 0.08F * step * up;
                rightLeg.xRot = -Math.max(0.0F, Mth.cos(at * 0.2F)) * 0.5F * up;
                leftLeg.xRot = -Math.max(0.0F, -Mth.cos(at * 0.2F)) * 0.5F * up;
                sing(at, up);
            }
            case CALLING -> {
                tail.xRot += 0.25F * into;
                neck[0].xRot -= 0.12F * into;
                sing(at, into);
            }
            case FORAGING -> {
                super.act(bird, into, at, age, yaw, pitch);
                // One foot and then the other, throwing the litter out behind.
                float turn = Mth.sin(at * 0.05F);
                float rake = Mth.sin(at * 0.6F) * 0.75F * into;
                rightLeg.xRot = turn > 0.0F ? rake : 0.0F;
                leftLeg.xRot = turn > 0.0F ? 0.0F : rake;
            }
            default -> super.act(bird, into, at, age, yaw, pitch);
        }
    }

    private void sing(float at, float much) {
        head.xRot -= 0.2F * much;
        head.yRot = Mth.sin(at * 0.09F) * 0.3F * much;
        jaw.xRot += (0.1F + 0.28F * Mth.abs(Mth.sin(at * 0.55F)) * Mth.clamp(Mth.sin(at * 0.17F) * 2.0F + 1.0F, 0.0F, 1.0F)) * much;
    }

    /** Throws his tail {@code up} over his head: the lyre opens out to both sides, the veil arches between, and all of it shivers. */
    private void open(float up, float age) {
        tail.xRot += 1.95F * up;
        // Every feather stretched as far as it goes.
        float stretch = 1.0F + 0.3F * up;
        train.xScale = stretch;
        train.yScale = stretch;
        train.zScale = stretch;
        for (int i = 0; i < 2; i++) {
            float out = i == 0 ? 1.0F : -1.0F;
            ModelPart[] side = sides[i];
            side[0].yRot -= 0.62F * out * up;
            side[1].xRot += 0.10F * up;
            side[1].yRot += 0.38F * out * up;
            side[2].xRot += 0.10F * up;
            side[2].yRot += 0.12F * out * up;
            side[3].yRot -= 0.12F * out * up;
            for (int v = 0; v < VEILS; v++) {
                float shiver = Mth.sin(age * 1.7F + v * 1.3F + i * 2.0F) * 0.045F;
                side[4 + v * 2].xRot += (0.05F + shiver) * up;
                side[4 + v * 2].yRot -= (0.36F - 0.12F * v) * out * up;
                side[5 + v * 2].xRot += (0.55F + shiver * 1.6F) * up;
            }
        }
    }
}
