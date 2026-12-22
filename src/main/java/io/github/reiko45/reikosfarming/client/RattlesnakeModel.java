package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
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
import org.joml.Vector3f;

/**
 * A rattlesnake: a thick, diamond-backed snake with a broad head, a black and white tail and a rattle on the end of it. Its body is
 * thirteen lengths laid from joint to joint: along the ground in curves that run down it as it goes, or round in a coil with its head
 * drawn back to strike and its rattle in the air. A sidewinder has a little horn over each eye.
 */
public class RattlesnakeModel extends HierarchicalModel<RattlesnakeEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("rattlesnake"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    /** How many lengths of body there are between its head and its rattle, how long each is, and how far off the ground its middle is. */
    private static final int SEGMENTS = 13;
    private static final float LENGTH = 4.0F;
    private static final float[] HEIGHTS = {3.0F, 3.0F, 3.0F, 4.0F, 4.0F, 4.0F, 4.0F, 4.0F, 4.0F, 3.0F, 3.0F, 3.0F, 2.0F};

    private final ModelPart root;
    private final ModelPart[] segments = new ModelPart[SEGMENTS];
    private final ModelPart rattle;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    /** Where the joints between its lengths lie. */
    private final Vector3f[] joints = new Vector3f[SEGMENTS + 1];
    private final Vector3f coiledJoint = new Vector3f();

    public RattlesnakeModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < SEGMENTS; i++) {
            segments[i] = root.getChild("segment" + i);
        }
        this.rattle = root.getChild("rattle");
        this.head = root.getChild("head");
        this.tongue = head.getChild("tongue");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        Arrays.setAll(joints, i -> new Vector3f());
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("segment0", CubeListBuilder.create()
                        .texOffs(0, 26).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, -22.0F));
        parts.addOrReplaceChild("segment1", CubeListBuilder.create()
                        .texOffs(16, 26).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, -18.0F));
        parts.addOrReplaceChild("segment2", CubeListBuilder.create()
                        .texOffs(18, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, -14.0F));
        parts.addOrReplaceChild("segment3", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, -10.0F));
        parts.addOrReplaceChild("segment4", CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, -6.0F));
        parts.addOrReplaceChild("segment5", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, -2.0F));
        parts.addOrReplaceChild("segment6", CubeListBuilder.create()
                        .texOffs(0, 9).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 2.0F));
        parts.addOrReplaceChild("segment7", CubeListBuilder.create()
                        .texOffs(20, 9).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, 6.0F));
        parts.addOrReplaceChild("segment8", CubeListBuilder.create()
                        .texOffs(40, 9).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 10.0F));
        parts.addOrReplaceChild("segment9", CubeListBuilder.create()
                        .texOffs(36, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, 14.0F));
        parts.addOrReplaceChild("segment10", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 18.0F));
        parts.addOrReplaceChild("segment11", CubeListBuilder.create()
                        .texOffs(32, 26).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 22.0F, 22.0F));
        parts.addOrReplaceChild("segment12", CubeListBuilder.create()
                        .texOffs(48, 26).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 26.0F));
        parts.addOrReplaceChild("rattle", CubeListBuilder.create()
                        .texOffs(34, 34).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
                        .texOffs(42, 34).addBox(-1.0F, -0.75F, 1.0F, 2.0F, 1.5F, 1.0F)
                        .texOffs(34, 34).addBox(-1.5F, -1.0F, 2.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.05F))
                        .texOffs(42, 34).addBox(-1.0F, -0.75F, 3.0F, 2.0F, 1.5F, 1.0F)
                        .texOffs(34, 37).addBox(-1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 22.0F, 30.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-3.0F, -1.6F, -3.5F, 6.0F, 3.0F, 4.0F)
                        .texOffs(48, 33).addBox(-2.0F, -1.6F, -6.5F, 4.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 22.0F, -22.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 37).addBox(-0.5F, -1.4F, -0.5F, 1.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(1.6F * out, -1.4F, -3.6F, 0.0F, 0.0F, 0.35F * out));
        }
        head.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(20, 34).addBox(-1.5F, 0.6F, -10.5F, 3.0F, 0.0F, 4.0F, FLAT_FACE),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Where joint {@code i} lies when it's coiled up: its neck drawn back in an S, its body round in a ring, its tail up in the middle. */
    private static Vector3f coil(int i, Vector3f to) {
        if (i < NECK.length) {
            return to.set(NECK[i]);
        }
        if (i >= SEGMENTS - 1) {
            return i == SEGMENTS - 1 ? to.set(0.6F, 18.6F, 1.4F) : to.set(0.6F, 14.2F, 2.2F);
        }
        int round = i - NECK.length + 1;
        float angle = 0.4F + round * 0.86F;
        float radius = 7.2F - round * 0.45F;
        return to.set(Mth.sin(angle) * radius, 19.4F + Math.min(2.6F, round * 1.1F), -Mth.cos(angle) * radius);
    }

    private static final Vector3f[] NECK = {new Vector3f(0.0F, 14.0F, -5.0F), new Vector3f(0.0F, 13.3F, -1.5F), new Vector3f(0.0F, 15.6F, 1.2F),
            new Vector3f(0.8F, 18.4F, -0.4F), new Vector3f(2.8F, 19.4F, -3.4F)};

    /** Lays {@code part} along from {@code from} to {@code to}. */
    private static void lay(ModelPart part, Vector3f at, Vector3f from, Vector3f to) {
        float x = to.x - from.x;
        float y = to.y - from.y;
        float z = to.z - from.z;
        part.setPos(at.x, at.y, at.z);
        part.setRotation((float) -Mth.atan2(y, Mth.sqrt(x * x + z * z)), (float) Mth.atan2(x, z), 0.0F);
    }

    /** How thick its body is at joint {@code segment}. */
    protected float height(int segment) {
        return HEIGHTS[Math.min(segment, SEGMENTS - 1)];
    }

    /** Whether it has a horn over each eye: only the old sidewinders do. */
    protected boolean isHorned(RattlesnakeEntity snake) {
        return snake.coatName().equals("sidewinder");
    }

    /** Where joint {@code joint} lies as it goes along the ground, or lies on it: in curves that run down its body. */
    protected void crawl(RattlesnakeEntity snake, int joint, float limbSwing, float moving, float partialTick, Vector3f to) {
        float wave = joint * 0.85F - limbSwing * 1.3F;
        to.set(Mth.sin(wave) * 2.6F * Math.min(1.0F, 0.3F + joint * 0.2F), 24.0F - height(joint) * 0.5F - Math.max(0.0F, Mth.cos(wave)) * 0.6F * moving,
                (joint - SEGMENTS * 0.5F) * LENGTH * 0.93F);
    }

    @Override
    public void setupAnim(RattlesnakeEntity snake, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - snake.tickCount;
        float coiled = snake.getCoiled(partial);
        coiled = coiled * coiled * (3.0F - 2.0F * coiled);
        float strike = snake.getStrike(partial);
        float moving = Math.min(1.0F, limbSwingAmount * 2.0F);
        for (int i = 0; i <= SEGMENTS; i++) {
            crawl(snake, i, limbSwing, moving, partial, joints[i]);
            if (coiled > 0.0F) {
                joints[i].lerp(coil(i, coiledJoint), coiled);
            }
        }
        if (strike > 0.0F) {
            // Its head shoots out, its neck straightening after it.
            for (int i = 0; i < 4; i++) {
                joints[i].z -= strike * (coiled > 0.5F ? 10.0F : 4.0F) * (1.0F - i * 0.25F);
            }
        }
        if (snake.isRattling()) {
            joints[SEGMENTS].add(Mth.sin(ageInTicks * 5.0F) * 0.8F, 0.0F, 0.0F);
        }
        for (int i = 0; i < SEGMENTS; i++) {
            lay(segments[i], joints[i], joints[i], joints[i + 1]);
        }
        lay(rattle, joints[SEGMENTS], joints[SEGMENTS - 1], joints[SEGMENTS]);
        rattle.zRot = snake.isRattling() ? Mth.sin(ageInTicks * 7.0F) * 0.5F : 0.0F;
        head.setPos(joints[0].x, joints[0].y, joints[0].z);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F + 0.12F * coiled - 0.25F * strike;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        // It tastes the air.
        tongue.visible = ageInTicks % 50.0F < 14.0F && ageInTicks % 4.0F < 3.0F && strike <= 0.0F;
        boolean horned = isHorned(snake);
        rightHorn.visible = horned;
        leftHorn.visible = horned;
    }
}
