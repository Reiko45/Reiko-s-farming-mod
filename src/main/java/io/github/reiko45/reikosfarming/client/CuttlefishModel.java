package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.CuttlefishEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/**
 * A cuttlefish: a broad flat cushion with a ruffle of fin right round it, big eyes with a pupil like a W, and a bunch of arms for a face. The
 * fin ripples along either side; the arms lift and spread as it hypnotizes a fish, and out come the tentacles. Its skin is painted pale, and
 * drawn in whatever colour it has turned. Texture 64x64.
 */
public class CuttlefishModel extends SeaAnimalModel<CuttlefishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cuttlefish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;
    private static final int ARMS = 4;
    private static final int FINS = 4;

    /** The arms, those on its right first, from the bottom outside one round to the top, and their tips. */
    private final ModelPart[][] arms = new ModelPart[2][ARMS];
    private final ModelPart[][] tips = new ModelPart[2][ARMS];
    private final ModelPart[] rightFins = new ModelPart[FINS];
    private final ModelPart[] leftFins = new ModelPart[FINS];
    /** The colour it's drawn in. */
    private int tint = -1;
    private final ModelPart head;
    private final ModelPart rightLash;
    private final ModelPart rightClub;
    private final ModelPart leftLash;
    private final ModelPart leftClub;
    private final ModelPart finBack;
    private final ModelPart rightFrill;
    private final ModelPart leftFrill;

    public CuttlefishModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.rightLash = head.getChild("right_lash");
        this.rightClub = rightLash.getChild("right_club");
        this.leftLash = head.getChild("left_lash");
        this.leftClub = leftLash.getChild("left_club");
        this.finBack = body.getChild("fin_back");
        this.rightFrill = body.getChild("right_frill");
        this.leftFrill = body.getChild("left_frill");
        for (int side = 0; side < 2; side++) {
            for (int arm = 0; arm < ARMS; arm++) {
                String name = side == 0 ? "right_" : "left_";
                arms[side][arm] = head.getChild(name + "arm_" + arm);
                tips[side][arm] = arms[side][arm].getChild(name + "tip_" + arm);
            }
        }
        for (int length = 0; length < FINS; length++) {
            rightFins[length] = body.getChild("right_fin_" + length);
            leftFins[length] = body.getChild("left_fin_" + length);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.1F, -5.6F, 8.0F, 6.0F, 12.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(0, 18).addBox(-4.5F, -2.0F, -4.9F, 9.0F, 4.0F, 11.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(0, 33).addBox(-3.0F, -3.9F, -4.8F, 6.0F, 2.0F, 10.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(40, 11).addBox(-3.0F, -2.05F, 5.75F, 6.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.05F, -0.05F)),
                PartPose.offset(0.0F, 19.4F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-3.0F, -2.5F, -5.1F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(40, 18).addBox(-3.5F, -2.0F, -4.4F, 7.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.4F))
                        .texOffs(32, 40).addBox(-2.0F, -3.0F, -3.7F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 0.4F, -5.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Eight arms, held together in front of it like the fingers of two hands.
            PartDefinition arm0 = head.addOrReplaceChild(side + "arm_0", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 27).addBox(-1.0F, -1.0F, -3.45F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.15F)),
                    PartPose.offsetAndRotation(2.3F * out, 0.6F, -4.6F, 0.1F, -0.12F * out, 0.0F));
            arm0.addOrReplaceChild(side + "tip_0", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 45).addBox(-0.5F, -0.5F, -3.4F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.3F, 0.18F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm1 = head.addOrReplaceChild(side + "arm_1", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 33).addBox(-1.0F, -1.0F, -4.115F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.485F)),
                    PartPose.offsetAndRotation(1.5F * out, -0.9F, -4.6F, 0.15F, -0.09F * out, 0.0F));
            arm1.addOrReplaceChild(side + "tip_1", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 51).addBox(-0.5F, -0.5F, -3.55F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.25F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.63F, 0.18F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm2 = head.addOrReplaceChild(side + "arm_2", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 33).addBox(-1.0F, -1.0F, -4.225F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.375F)),
                    PartPose.offsetAndRotation(0.6F * out, -1.5F, -4.6F, 0.2F, -0.06F * out, 0.0F));
            arm2.addOrReplaceChild(side + "tip_2", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 51).addBox(-0.5F, -0.5F, -3.65F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.85F, 0.18F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm3 = head.addOrReplaceChild(side + "arm_3", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 27).addBox(-1.0F, -1.0F, -3.285F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.315F)),
                    PartPose.offsetAndRotation(2.0F * out, 1.8F, -4.6F, 0.25F, -0.03F * out, 0.0F));
            arm3.addOrReplaceChild(side + "tip_3", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 51).addBox(-0.5F, -0.5F, -2.75F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.05F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -2.97F, 0.18F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // And two long tentacles with a club on the end, that it keeps folded away till it strikes.
            PartDefinition lash = head.addOrReplaceChild(side + "lash", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 45).addBox(-0.5F, -0.5F, -4.3F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F)),
                    PartPose.offset(0.8F * out, 0.8F, -4.4F));
            lash.addOrReplaceChild(side + "club", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 51).addBox(-1.0F, -1.0F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                    PartPose.offset(0.0F, 0.0F, -4.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The fin that goes right round it, in lengths, so that a ripple can run along it.
            body.addOrReplaceChild(side + "fin_0", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 40).addBox(left ? -0.6F : -2.4F, -0.5F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F)),
                    PartPose.offsetAndRotation(3.8F * out, 0.7F, -5.0F, 0.0F, 0.0F, 0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin_1", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 45).addBox(left ? -0.6F : -2.4F, -0.5F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F)),
                    PartPose.offsetAndRotation(4.3F * out, 0.7F, -1.6F, 0.0F, 0.0F, 0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin_2", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 45).addBox(left ? -0.6F : -2.4F, -0.5F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.13F, -0.18F, -0.13F)),
                    PartPose.offsetAndRotation(4.3F * out, 0.7F, 1.8F, 0.0F, 0.0F, 0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin_3", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 45).addBox(left ? -0.6F : -2.4F, -0.5F, -0.2F, 3.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F)),
                    PartPose.offsetAndRotation(3.3F * out, 0.7F, 5.2F, 0.0F, 0.0F, 0.05F * out));
        }
        body.addOrReplaceChild("fin_back", CubeListBuilder.create()
                        .texOffs(30, 51).addBox(-3.5F, -0.5F, -0.7F, 7.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, -0.25F, -0.3F)),
                PartPose.offset(0.0F, 0.7F, 8.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Flaps of skin it can put up like seaweed.
            body.addOrReplaceChild(side + "frill", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 56).addBox(-1.0F, -1.8F, -0.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F))
                            .texOffs(8, 56).addBox(-1.0F, -1.6F, 4.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(1.8F * out, -3.0F, -2.0F, 0.0F, 0.0F, 0.3F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void swim(CuttlefishEntity cuttlefish, float stroke, float going, float age) {
        tint = cuttlefish.getTint();
        for (int length = 0; length < FINS; length++) {
            float ripple = Mth.sin(age * 0.32F - length * 1.15F) * (0.28F + 0.12F * going);
            rightFins[length].zRot += ripple;
            leftFins[length].zRot -= ripple;
        }
        finBack.xRot += Mth.sin(age * 0.32F - FINS * 1.15F) * 0.25F;
        body.xRot += Mth.sin(age * 0.05F) * 0.05F;
        head.xRot += Mth.sin(age * 0.05F + 0.8F) * 0.04F;
        float spread = 0.0F;
        float strike = 0.0F;
        float lift = Mth.sin(age * 0.06F) * 0.05F;
        float frills = 0.0F;
        switch (cuttlefish.getAction()) {
            case HYPNOTIZING -> {
                spread = into(cuttlefish, 14.0F);
                lift -= 0.35F * spread;
                frills = spread;
            }
            case STRIKING -> {
                float time = cuttlefish.actionTicks(partialTick) / CuttlefishEntity.STRIKE_TIME;
                strike = Mth.sin(Mth.clamp(time, 0.0F, 1.0F) * Mth.PI);
                spread = 1.0F;
                lift = -0.35F;
            }
            case JETTING -> {
                // Arms in, fins flat, off backwards.
                lift = 0.1F;
                for (int length = 0; length < FINS; length++) {
                    rightFins[length].zRot -= 0.9F;
                    leftFins[length].zRot += 0.9F;
                }
            }
            default -> {
            }
        }
        for (int arm = 0; arm < ARMS; arm++) {
            float wave = Mth.sin(age * 0.09F + arm * 1.7F) * 0.07F;
            // The top pair goes up like a pair of horns, and the rest open out.
            float raise = arm == 2 ? 1.3F : arm == 1 ? 0.8F : 0.15F;
            for (int side = 0; side < 2; side++) {
                float out = side == 0 ? 1.0F : -1.0F;
                ModelPart one = arms[side][arm];
                one.xRot += lift * raise * 2.0F + wave;
                one.yRot += spread * out * (0.28F + 0.08F * (3 - arm));
                tips[side][arm].xRot += wave * 1.4F - spread * 0.3F;
            }
        }
        // resetPose leaves scale and visibility alone.
        boolean out = strike > 0.02F;
        rightLash.visible = out;
        leftLash.visible = out;
        rightLash.zScale = 1.0F + strike * 6.0F;
        leftLash.zScale = 1.0F + strike * 6.0F;
        rightClub.zScale = 1.0F / rightLash.zScale;
        leftClub.zScale = 1.0F / leftLash.zScale;
        boolean flaps = cuttlefish.getKind() != CuttlefishEntity.Kind.COMMON;
        rightFrill.visible = flaps;
        leftFrill.visible = flaps;
        rightFrill.zRot -= 0.35F * frills;
        leftFrill.zRot += 0.35F * frills;
    }

    /** The colour it has turned goes over the paint. */
    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        super.renderToBuffer(pose, buffer, light, overlay, FastColor.ARGB32.multiply(colour, tint));
    }

    /** As its texture's painted, whatever colour it has turned: its eyes. */
    public void renderPlain(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        root.render(pose, buffer, light, overlay);
    }
}
