package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.PythonEntity;
import java.util.Arrays;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3f;

/**
 * A python: a thick, heavy snake with a narrow neck and a broad head, in seventeen lengths laid from joint to joint. It winds along the
 * ground, heaps itself up in a coil with its head on top, or lies round the shoulders of whoever's carrying it, and its dinner makes
 * a lump that moves slowly down it. Texture 128x128.
 */
public class PythonModel extends HierarchicalModel<PythonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("python"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.6F;

    /** How many lengths of body there are, how long each is, and how thick, from its neck to its tail. */
    private static final int SEGMENTS = 17;
    private static final float LENGTH = 5.0F;
    private static final float[] HEIGHTS = {4.0F, 4.0F, 4.0F, 5.0F, 6.0F, 6.0F, 7.0F, 7.0F, 7.0F, 7.0F, 6.0F, 6.0F, 5.0F, 5.0F, 4.0F, 3.0F, 2.0F};
    /** Where its joints lie round somebody's neck: down over the left shoulder, round behind and down over the right. */
    private static final float[][] DRAPED = {
            {4.5F, 29.5F, -15.5F}, {6.4F, 30.5F, -11.2F}, {8.3F, 28.1F, -7.9F}, {9.6F, 23.5F, -7.6F}, {10.5F, 20.0F, -4.7F},
            {10.5F, 18.2F, -0.3F}, {9.5F, 17.7F, 4.4F}, {6.8F, 17.5F, 8.3F}, {2.4F, 17.4F, 10.3F}, {-2.3F, 17.4F, 10.3F},
            {-6.7F, 17.5F, 8.3F}, {-9.5F, 17.7F, 4.5F}, {-10.5F, 18.1F, -0.1F}, {-10.5F, 20.3F, -4.4F}, {-9.9F, 23.9F, -7.4F},
            {-9.2F, 28.6F, -7.6F}, {-8.6F, 33.4F, -7.7F}, {-7.6F, 38.0F, -7.4F}};

    private final ModelPart root;
    private final ModelPart[] segments = new ModelPart[SEGMENTS];
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tongue;
    /** Where the joints between its lengths lie. */
    private final Vector3f[] joints = new Vector3f[SEGMENTS + 1];
    private final Vector3f coiledJoint = new Vector3f();

    public PythonModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < SEGMENTS; i++) {
            segments[i] = root.getChild("segment" + i);
        }
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tongue = head.getChild("tongue");
        Arrays.setAll(joints, i -> new Vector3f());
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("segment0", CubeListBuilder.create()
                        .texOffs(38, 63).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 6.0F)
                        .texOffs(88, 52).addBox(-1.0F, -2.5F, -0.6F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 22.0F, -44.0F));
        parts.addOrReplaceChild("segment1", CubeListBuilder.create()
                        .texOffs(58, 63).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(104, 52).addBox(-1.0F, -2.5F, -0.6F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 22.0F, -39.0F));
        parts.addOrReplaceChild("segment2", CubeListBuilder.create()
                        .texOffs(16, 63).addBox(-2.5F, -2.0F, -0.6F, 5.0F, 4.0F, 6.0F)
                        .texOffs(70, 52).addBox(-1.5F, -2.5F, -0.6F, 3.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 22.0F, -34.0F));
        parts.addOrReplaceChild("segment3", CubeListBuilder.create()
                        .texOffs(0, 52).addBox(-3.0F, -2.5F, -0.6F, 6.0F, 5.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(108, 14).addBox(-2.0F, -3.0F, -0.6F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 21.5F, -29.0F));
        parts.addOrReplaceChild("segment4", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.5F, -3.0F, -0.6F, 7.0F, 6.0F, 6.0F)
                        .texOffs(24, 27).addBox(-2.5F, -3.5F, -0.6F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 21.0F, -24.0F));
        parts.addOrReplaceChild("segment5", CubeListBuilder.create()
                        .texOffs(68, 27).addBox(-4.0F, -3.0F, -0.6F, 8.0F, 6.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(84, 14).addBox(-3.0F, -3.5F, -0.6F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 21.0F, -19.0F));
        parts.addOrReplaceChild("segment6", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 6.0F)
                        .texOffs(0, 0).addBox(-3.0F, -4.0F, -0.6F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 20.5F, -14.0F));
        parts.addOrReplaceChild("segment7", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(24, 0).addBox(-3.0F, -4.0F, -0.6F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 20.5F, -9.0F));
        parts.addOrReplaceChild("segment8", CubeListBuilder.create()
                        .texOffs(28, 14).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 6.0F)
                        .texOffs(48, 0).addBox(-3.0F, -4.0F, -0.6F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 20.5F, -4.0F));
        parts.addOrReplaceChild("segment9", CubeListBuilder.create()
                        .texOffs(56, 14).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(72, 0).addBox(-3.0F, -4.0F, -0.6F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 20.5F, 1.0F));
        parts.addOrReplaceChild("segment10", CubeListBuilder.create()
                        .texOffs(96, 27).addBox(-4.0F, -3.0F, -0.6F, 8.0F, 6.0F, 6.0F)
                        .texOffs(0, 27).addBox(-3.0F, -3.5F, -0.6F, 6.0F, 7.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 21.0F, 6.0F));
        parts.addOrReplaceChild("segment11", CubeListBuilder.create()
                        .texOffs(26, 40).addBox(-3.5F, -3.0F, -0.6F, 7.0F, 6.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(46, 27).addBox(-2.5F, -3.5F, -0.6F, 5.0F, 7.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 21.0F, 11.0F));
        parts.addOrReplaceChild("segment12", CubeListBuilder.create()
                        .texOffs(24, 52).addBox(-3.0F, -2.5F, -0.6F, 6.0F, 5.0F, 6.0F)
                        .texOffs(52, 40).addBox(-2.0F, -3.0F, -0.6F, 4.0F, 6.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 21.5F, 16.0F));
        parts.addOrReplaceChild("segment13", CubeListBuilder.create()
                        .texOffs(48, 52).addBox(-2.5F, -2.5F, -0.6F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.06F))
                        .texOffs(72, 40).addBox(-1.5F, -3.0F, -0.6F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.04F, 0.01F, -0.04F)),
                PartPose.offset(0.0F, 21.5F, 21.0F));
        parts.addOrReplaceChild("segment14", CubeListBuilder.create()
                        .texOffs(78, 63).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 6.0F)
                        .texOffs(0, 63).addBox(-1.0F, -2.5F, -0.6F, 2.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, -0.05F, -0.1F)),
                PartPose.offset(0.0F, 22.0F, 26.0F));
        parts.addOrReplaceChild("segment15", CubeListBuilder.create()
                        .texOffs(0, 74).addBox(-1.5F, -1.5F, -0.6F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.5F, 31.0F));
        parts.addOrReplaceChild("segment16", CubeListBuilder.create()
                        .texOffs(40, 74).addBox(-1.0F, -1.0F, -0.6F, 2.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 23.0F, 36.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 40).addBox(-3.5F, -2.4F, -6.0F, 7.0F, 4.0F, 7.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(56, 74).addBox(-3.0F, -2.6F, -5.4F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(98, 63).addBox(-3.0F, -1.8F, -11.6F, 6.0F, 3.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(104, 74).addBox(-2.0F, -2.3F, -9.8F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 21.0F, -44.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 44).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F)),
                    PartPose.offset(2.7F * out, -1.4F, -7.4F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(80, 74).addBox(-3.5F, -0.35F, -4.8F, 7.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.35F, 0.0F))
                        .texOffs(18, 74).addBox(-2.5F, -0.4F, -10.4F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.3F, -0.45F, 0.0F)),
                PartPose.offset(0.0F, 1.1F, -0.6F));
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(118, 40).addBox(-0.5F, 0.0F, -4.0F, 1.0F, 0.0F, 4.0F, FLAT_FACE)
                        .texOffs(118, 48).addBox(-1.5F, 0.0F, -6.0F, 3.0F, 0.0F, 2.0F, FLAT_FACE),
                PartPose.offset(0.0F, 1.0F, -10.5F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Where joint {@code i} lies when it's coiled up: a heap, its tail round the outside at the bottom and its head resting on top. */
    private static Vector3f coil(int i, Vector3f to) {
        if (i == 0) {
            return to.set(0.0F, 11.2F, -5.5F);
        }
        if (i == 1) {
            return to.set(0.6F, 11.6F, -1.0F);
        }
        float along = (i - 1) / (SEGMENTS - 1.0F);
        float radius = 4.2F + 6.4F * along;
        float angle = COIL_ANGLES[i];
        return to.set(Mth.sin(angle) * radius, 13.4F + 8.0F * Math.min(1.0F, along * 1.35F), Mth.cos(angle) * radius * 0.95F);
    }

    /** How far round the heap each joint is: every length takes up less of a turn the further out it lies. */
    private static final float[] COIL_ANGLES = new float[SEGMENTS + 1];

    static {
        float angle = -0.3F;
        for (int i = 2; i <= SEGMENTS; i++) {
            angle += LENGTH * 0.95F / (4.2F + 6.4F * (i - 1) / (SEGMENTS - 1.0F));
            COIL_ANGLES[i] = angle;
        }
    }

    @Override
    public void setupAnim(PythonEntity snake, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - snake.tickCount;
        float strike = snake.getStrike(partial);
        float headX = headPitch * Mth.DEG_TO_RAD * 0.5F;
        if (snake.getVehicle() instanceof Player) {
            for (int i = 0; i <= SEGMENTS; i++) {
                joints[i].set(DRAPED[i]);
            }
            // Its head goes looking about, and the end of its tail curls and uncurls.
            joints[0].add(Mth.sin(ageInTicks * 0.05F) * 1.6F, Mth.sin(ageInTicks * 0.037F) * 1.0F, 0.0F);
            joints[1].add(Mth.sin(ageInTicks * 0.05F) * 0.6F, 0.0F, 0.0F);
            joints[SEGMENTS].add(Mth.sin(ageInTicks * 0.06F) * 1.5F, 0.0F, Mth.cos(ageInTicks * 0.06F) - 1.0F);
        } else {
            float coiled = snake.getRest(partial);
            coiled = coiled * coiled * (3.0F - 2.0F * coiled);
            float time = snake.isInWater() ? ageInTicks * 0.25F : limbSwing * 1.1F;
            for (int i = 0; i <= SEGMENTS; i++) {
                float wave = i * 0.62F - time;
                joints[i].set(Mth.sin(wave) * 5.0F * Math.min(1.0F, 0.25F + i * 0.12F), 23.55F - HEIGHTS[Math.min(i, SEGMENTS - 1)] * 0.5F,
                        (i - SEGMENTS * 0.5F) * LENGTH * 0.86F);
                if (coiled > 0.0F) {
                    joints[i].lerp(coil(i, coiledJoint), coiled);
                }
            }
            headX += 0.1F * coiled;
        }
        if (strike > 0.0F) {
            // Its head shoots out, its neck straightening after it.
            for (int i = 0; i < 4; i++) {
                joints[i].z -= strike * 9.0F * (1.0F - i * 0.25F);
            }
        }
        for (int i = 0; i < SEGMENTS; i++) {
            lay(segments[i], joints[i], joints[i + 1]);
        }
        // Its dinner, on the way down.
        int meal = snake.getMeal();
        if (meal > 0) {
            float at = 9.5F - meal * 0.05F;
            for (int i = 2; i < SEGMENTS - 2; i++) {
                float lump = Math.max(0.0F, 1.0F - Math.abs(i - at) / 2.2F) * (0.25F + 0.35F * meal / 100.0F);
                segments[i].xScale = 1.0F + lump;
                segments[i].yScale = 1.0F + lump * 0.8F;
                segments[i].y -= lump * HEIGHTS[i] * 0.35F;
            }
        }
        float headScale = young ? 1.25F : 1.0F;
        head.setPos(joints[0].x, joints[0].y, joints[0].z);
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        head.xRot = headX - 0.25F * strike;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        jaw.xRot = 0.7F * strike;
        // It tastes the air.
        tongue.visible = ageInTicks % 60.0F < 14.0F && ageInTicks % 4.0F < 3.0F && strike <= 0.0F;
    }

    /** Lays {@code part} along from {@code from} to {@code to}. */
    private static void lay(ModelPart part, Vector3f from, Vector3f to) {
        float x = to.x - from.x;
        float y = to.y - from.y;
        float z = to.z - from.z;
        part.setPos(from.x, from.y, from.z);
        part.setRotation((float) -Mth.atan2(y, Mth.sqrt(x * x + z * z)), (float) Mth.atan2(x, z), 0.0F);
    }
}
