package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.OctopusEntity;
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
 * An octopus: a soft bag of a body behind two gold eyes on knobs, and eight arms, each of which has a mind of its own. It walks on them,
 * feels about under things with them, trails them behind it as it shoots off backward, and folds itself up in a pot with only its eyes and
 * the tips of a few arms over the rim. Its skin is painted pale, and drawn in whatever colour it has turned. Texture 128x64.
 */
public class OctopusModel extends SeaAnimalModel<OctopusEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("octopus"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.52F;
    private static final int ARMS = 8;

    private final ModelPart[] arms = new ModelPart[ARMS];
    private final ModelPart[] mids = new ModelPart[ARMS];
    private final ModelPart[] tips = new ModelPart[ARMS];
    private final ModelPart[] ends = new ModelPart[ARMS];
    /** The colour it's drawn in. */
    private int tint = -1;
    private final ModelPart head;
    private final ModelPart mantle;

    public OctopusModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.mantle = head.getChild("mantle");
        for (int arm = 0; arm < ARMS; arm++) {
            arms[arm] = body.getChild("arm_" + arm);
            mids[arm] = arms[arm].getChild("mid");
            tips[arm] = mids[arm].getChild("tip");
            ends[arm] = tips[arm].getChild("end");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 20.6F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-4.0F, -7.3F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.3F, -0.1F))
                        .texOffs(0, 19).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 4.0F, 10.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // The bag behind its head.
        head.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(40, 19).addBox(-5.0F, -3.2F, -4.0F, 10.0F, 4.0F, 8.0F)
                        .texOffs(0, 0).addBox(-6.0F, -11.0F, -4.6F, 12.0F, 9.0F, 10.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(76, 0).addBox(-7.0F, -10.0F, -3.6F, 14.0F, 7.0F, 8.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(0, 33).addBox(-5.0F, -12.3F, -3.6F, 10.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(36, 33).addBox(-5.0F, -10.0F, 4.7F, 10.0F, 7.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -5.4F, 1.6F, -0.75F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its eyes stand up on knobs.
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(60, 33).addBox(left ? -1.5F : -2.5F, -2.1F, -2.2F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(3.4F * out, -5.4F, -2.2F, 0.0F, -0.45F * out, 0.0F));
        }
        head.addOrReplaceChild("siphon", CubeListBuilder.create()
                        .texOffs(92, 33).addBox(-1.0F, -1.0F, -0.8F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(3.4F, -2.0F, 2.4F, 0.3F, 0.9F, 0.0F));
        // Eight arms round it, each in four pieces, every other one curling the other way.
        for (int arm = 0; arm < ARMS; arm++) {
            float turn = turnOf(arm);
            float curl = arm % 2 == 0 ? -1.0F : 1.0F;
            PartDefinition root = body.addOrReplaceChild("arm_" + arm, CubeListBuilder.create()
                            .texOffs(76, 19).addBox(-2.0F, -1.9F, -6.8F, 4.0F, 4.0F, 8.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(-Mth.sin(turn) * 3.4F, 1.4F, -Mth.cos(turn) * 3.4F, 0.16F, turn, 0.0F));
            PartDefinition mid = root.addOrReplaceChild("mid", CubeListBuilder.create()
                            .texOffs(100, 19).addBox(-1.5F, -1.5F, -6.2F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.15F, -0.25F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.25F, -6.2F, -0.1F, 0.12F * curl, 0.0F));
            PartDefinition tip = mid.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(78, 33).addBox(-1.0F, -1.0F, -4.6F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.15F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.2F, -5.7F, -0.14F, 0.3F * curl, 0.0F));
            tip.addOrReplaceChild("end", CubeListBuilder.create()
                            .texOffs(104, 33).addBox(-0.5F, -0.5F, -3.5F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.1F, -4.3F, -0.25F, 0.7F * curl, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Which way arm {@code arm} points, in radians. */
    private static float turnOf(int arm) {
        return (22.5F + 45.0F * arm) * Mth.DEG_TO_RAD;
    }

    @Override
    protected void swim(OctopusEntity octopus, float stroke, float going, float age) {
        tint = octopus.getTint();
        OctopusEntity.Action action = octopus.getAction();
        float jet = action == OctopusEntity.Action.JETTING ? into(octopus, 5.0F) : 0.0F;
        float den = action == OctopusEntity.Action.DENNED ? into(octopus, 10.0F) : 0.0F;
        float grope = action == OctopusEntity.Action.GROPING ? into(octopus, 8.0F) : 0.0F;
        // Off the bottom, its arms hang; on it, they spread out over it.
        float hang = octopus.onGround() ? 0.0F : 0.35F * (1.0F - den);
        body.xRot = Mth.lerp(jet, body.xRot * 0.4F + 0.12F * grope, body.xRot + 1.35F);
        body.y -= 4.0F * jet + 10.0F * den;
        // It breathes, and pumps itself along.
        float breath = Mth.sin(age * (0.12F + 0.4F * jet)) * (0.045F + 0.08F * jet);
        mantle.xScale = 1.0F + breath;
        mantle.zScale = 1.0F + breath;
        mantle.yScale = 1.0F - breath * 0.6F;
        mantle.xRot = Mth.lerp(jet, mantle.xRot + Mth.sin(age * 0.05F) * 0.06F, 0.0F);
        mantle.xRot = Mth.lerp(den, mantle.xRot, -0.2F);
        head.yRot = Mth.sin(age * 0.037F) * 0.2F * (1.0F - jet);
        for (int arm = 0; arm < ARMS; arm++) {
            float wave = Mth.sin(age * 0.11F + arm * 2.1F);
            float step = Mth.sin(stroke * 0.9F + arm * 2.4F) * going;
            // The two in front do the feeling about.
            float reach = grope * (arm == 0 || arm == 7 ? 1.0F : 0.25F);
            ModelPart root = arms[arm];
            root.xRot += wave * 0.03F + hang - Math.max(0.0F, step) * 0.25F - reach * 0.08F;
            root.yRot += step * 0.24F + Mth.sin(age * 0.19F + arm) * 0.18F * reach;
            mids[arm].xRot += hang * 0.4F;
            mids[arm].yRot += wave * 0.14F + Mth.sin(age * 0.27F + arm) * 0.3F * reach;
            tips[arm].yRot += Mth.sin(age * 0.11F + arm * 2.1F - 0.9F) * (0.24F + 0.4F * reach);
            ends[arm].yRot += Mth.sin(age * 0.11F + arm * 2.1F - 1.8F) * (0.4F + 0.5F * reach);
            if (jet > 0.0F) {
                bend(root, jet, 1.32F, turnOf(arm));
                bend(mids[arm], jet, wave * 0.05F, 0.0F);
                bend(tips[arm], jet, wave * 0.08F, 0.0F);
                bend(ends[arm], jet, wave * 0.1F, 0.0F);
            }
            if (den > 0.0F) {
                // Every other arm up the side of the pot and over the rim, the rest under it.
                boolean over = arm % 2 == 0;
                bend(root, den, over ? -1.42F : 1.35F, turnOf(arm));
                bend(mids[arm], den, over ? 0.1F : 0.0F, 0.0F);
                bend(tips[arm], den, over ? 1.3F + wave * 0.12F : 0.0F, wave * 0.1F);
                bend(ends[arm], den, over ? 0.9F : 0.0F, wave * 0.3F);
            }
        }
    }

    private static void bend(ModelPart part, float by, float xRot, float yRot) {
        part.xRot = Mth.lerp(by, part.xRot, xRot);
        part.yRot = Mth.lerp(by, part.yRot, yRot);
    }

    /** In the colour it has turned. */
    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        super.renderToBuffer(pose, buffer, light, overlay, FastColor.ARGB32.multiply(colour, tint));
    }

    /** As its texture's painted, whatever colour it has turned: its eyes. */
    public void renderPlain(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        root.render(pose, buffer, light, overlay);
    }
}
