package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.porcupine.PorcupineEntity;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * A porcupine: a round, humped body on short legs, a blunt face, a stout tail, and a coat of quills, each one a needle of its own
 * with a thin black point, that lie back sleek till it's frightened, then stand up all round. It waddles, tips up to hug a tree
 * trunk as it climbs, tucks its head down to doze there, and works its jaws on the bark. Texture 64x64.
 */
public class PorcupineModel extends HierarchicalModel<PorcupineEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("porcupine"), "main");
    /** How thick a quill is, and its point, in pixels. */
    private static final float SHAFT = 0.42F;
    private static final float POINT = 0.2F;
    /** How long the point is. */
    private static final float POINT_LENGTH = 1.7F;
    /** The sides of a quill that can be seen: all but its foot, down in the fur. */
    private static final Set<Direction> SIDES = EnumSet.complementOf(EnumSet.of(Direction.UP));
    /** The painted quills: six of them, then two of hair. */
    private static final int HAIR = 6;
    private static final List<Quill> QUILLS = quills();

    /**
     * One quill: which part it grows on and where, how long it is, how it's turned when it lies sleek and when it bristles, and
     * which of the painted quills it wears.
     */
    private record Quill(String name, String on, Vector3f at, float length, Vector3f sleek, Vector3f bristling, int paint) {
    }

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] quills = new ModelPart[QUILLS.size()];
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public PorcupineModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        for (int i = 0; i < quills.length; i++) {
            Quill quill = QUILLS.get(i);
            ModelPart on = switch (quill.on()) {
                case "head" -> head;
                case "tail" -> tail;
                default -> body;
            };
            quills[i] = on.getChild(quill.name());
        }
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -5.0F, 8.0F, 7.0F, 10.0F)
                        // Its round flanks.
                        .texOffs(26, 26).addBox(-4.5F, -2.5F, -4.0F, 9.0F, 5.0F, 8.0F)
                        // The hump of its shoulders and back.
                        .texOffs(0, 17).addBox(-3.0F, -5.0F, -4.0F, 6.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 5.0F, 4.0F)
                        // Its blunt nose.
                        .texOffs(54, 0).addBox(-1.5F, -0.5F, -5.0F, 3.0F, 3.0F, 1.0F)
                        .texOffs(54, 4).addBox(-3.0F, -2.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(54, 4).mirror().addBox(2.0F, -2.0F, -1.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 15).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 4.5F, -0.35F, 0.0F, 0.0F));
        for (Quill quill : QUILLS) {
            float shaft = quill.length() - POINT_LENGTH;
            (switch (quill.on()) {
                case "head" -> head;
                case "tail" -> tail;
                default -> body;
            }).addOrReplaceChild(quill.name(), CubeListBuilder.create()
                            .texOffs(quill.paint() * 2, 27).addBox(-SHAFT / 2, -shaft, -SHAFT / 2, SHAFT, shaft, SHAFT, SIDES)
                            .texOffs(quill.paint() * 2, 37)
                            .addBox(-POINT / 2, -quill.length(), -POINT / 2, POINT, POINT_LENGTH, POINT, SIDES),
                    PartPose.offsetAndRotation(quill.at().x, quill.at().y, quill.at().z,
                            quill.sleek().x, quill.sleek().y, quill.sleek().z));
        }
        CubeListBuilder leg = CubeListBuilder.create().texOffs(28, 17).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(28, 17).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.6F, 3.0F, -3.5F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.6F, 3.0F, -3.5F));
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.6F, 3.0F, 3.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.6F, 3.0F, 3.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Lays out its quills: close rows over its back, longer toward the rump, two down each flank, its tail, a ruff, a mane and a crest. */
    private static List<Quill> quills() {
        List<Quill> all = new ArrayList<>();
        // The same dice every time: every porcupine grows them alike, just not in ruled lines.
        Random dice = new Random(45L);
        for (int row = 0; row < 8; row++) {
            int across = row % 2 == 0 ? 7 : 6;
            float z = -4.2F + row * 1.25F;
            for (int i = 0; i < across; i++) {
                float x = (i - (across - 1) / 2.0F) * 1.15F + wobble(dice, 0.22F);
                float y = Math.abs(x) < 3.0F && Math.abs(z) < 4.0F ? -4.8F : -3.8F;
                all.add(new Quill("back_" + row + "_" + i, "body", new Vector3f(x, y, z + wobble(dice, 0.3F)),
                        4.6F + row * 0.5F - Math.abs(x) * 0.25F + wobble(dice, 0.7F),
                        new Vector3f(-1.24F + wobble(dice, 0.12F), x * 0.1F + wobble(dice, 0.12F), x * 0.04F),
                        new Vector3f(0.45F - row * 0.2F + wobble(dice, 0.12F), 0.0F, x * 0.21F + wobble(dice, 0.1F)), paint(dice)));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int row = 0; row < 2; row++) {
                for (int i = 0; i < 5 - row; i++) {
                    all.add(new Quill((side < 0 ? "right_" : "left_") + row + "_" + i, "body",
                            new Vector3f(side * (row == 0 ? 3.8F : 4.3F), (row == 0 ? -3.0F : -1.2F) + wobble(dice, 0.7F),
                                    -3.0F + row * 0.8F + i * 1.6F + wobble(dice, 0.3F)),
                            4.6F + i * 0.35F + wobble(dice, 0.5F),
                            new Vector3f(-1.36F - row * 0.18F + wobble(dice, 0.16F), side * (0.24F + wobble(dice, 0.12F)),
                                    side * (0.35F + row * 0.3F)),
                            new Vector3f(-0.3F - i * 0.13F, 0.0F, side * (1.0F + row * 0.32F) + wobble(dice, 0.1F)), paint(dice)));
                }
            }
        }
        for (int row = 0; row < 4; row++) {
            int across = row % 2 == 0 ? 3 : 2;
            for (int i = 0; i < across; i++) {
                float x = (i - (across - 1) / 2.0F) * 1.4F;
                all.add(new Quill("tail_" + row + "_" + i, "tail", new Vector3f(x, -1.4F, 0.9F + row * 1.15F), 4.0F + wobble(dice, 0.5F),
                        new Vector3f(-1.25F + wobble(dice, 0.1F), x * 0.2F, 0.0F),
                        new Vector3f(-0.75F + wobble(dice, 0.1F), 0.0F, x * 0.4F), paint(dice)));
            }
        }
        // A ruff of short hair round its shoulders, where the quills begin.
        for (int i = 0; i < 9; i++) {
            float round = (i - 4) / 4.0F;
            float x = Mth.clamp(round * 5.2F, -3.8F, 3.8F);
            float y = Math.abs(round) > 0.8F ? -1.2F : -3.7F;
            all.add(new Quill("ruff_" + i, "body", new Vector3f(x, y, -4.7F + wobble(dice, 0.2F)), 3.3F + wobble(dice, 0.4F),
                    new Vector3f(-1.15F + wobble(dice, 0.1F), round * 0.2F, round * 0.9F),
                    new Vector3f(0.1F + wobble(dice, 0.1F), 0.0F, round * 1.3F), HAIR + i % 2));
        }
        for (int i = 0; i < 6; i++) {
            float x = (i - 2.5F) * 1.05F;
            all.add(new Quill("mane_" + i, "body", new Vector3f(x, -4.8F, -4.0F + wobble(dice, 0.15F)), 3.8F + wobble(dice, 0.4F),
                    new Vector3f(-1.0F + wobble(dice, 0.1F), x * 0.08F, 0.0F),
                    new Vector3f(0.45F + wobble(dice, 0.1F), 0.0F, x * 0.2F), HAIR + i % 2));
        }
        // The crest on its crown is long pale hair.
        for (int i = 0; i < 7; i++) {
            float x = (i - 3) * 0.7F;
            all.add(new Quill("crest_" + i, "head", new Vector3f(x, -2.4F, -1.6F + i % 2 * 0.9F), 3.6F + wobble(dice, 0.5F),
                    new Vector3f(-1.05F + wobble(dice, 0.12F), x * 0.16F, 0.0F),
                    new Vector3f(-0.2F + wobble(dice, 0.1F), 0.0F, x * 0.25F), HAIR + i % 2));
        }
        return List.copyOf(all);
    }

    private static int paint(Random dice) {
        return dice.nextInt(HAIR);
    }

    private static float wobble(Random dice, float most) {
        return (dice.nextFloat() * 2.0F - 1.0F) * most;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PorcupineEntity porcupine, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float bristle = porcupine.getBristle(partialTick);
        float climb = porcupine.getClimb(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F * (1.0F - climb);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F * (1.0F - climb) + 0.15F;

        // A slow, flat-footed waddle, rolling from side to side.
        float moving = Math.min(1.0F, limbSwingAmount * 2.2F) * (1.0F - climb);
        float stride = limbSwing * 1.2F;
        rightFrontLeg.xRot = Mth.cos(stride) * 0.8F * moving;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * moving;
        rightHindLeg.xRot = leftFrontLeg.xRot;
        leftHindLeg.xRot = rightFrontLeg.xRot;
        body.zRot = Mth.sin(stride) * 0.09F * moving;
        tail.yRot = Mth.cos(stride) * 0.2F * moving;

        // Sleek, the quills lie back along it; bristling, they stand right up and shiver, and it swells to twice the size.
        for (int i = 0; i < quills.length; i++) {
            Quill quill = QUILLS.get(i);
            ModelPart part = quills[i];
            float shiver = Mth.sin(ageInTicks * 2.7F + i * 1.9F) * 0.045F * bristle;
            part.xRot = Mth.lerp(bristle, quill.sleek().x, quill.bristling().x) + shiver;
            part.yRot = Mth.lerp(bristle, quill.sleek().y, quill.bristling().y);
            part.zRot = Mth.lerp(bristle, quill.sleek().z, quill.bristling().z) + shiver;
        }
        if (bristle > 0.0F) {
            // Back arched, head down, the tail up and swinging, ready to slap.
            body.xRot += 0.12F * bristle;
            head.xRot += 0.3F * bristle;
            tail.xRot += 0.55F * bristle;
            tail.yRot += Mth.sin(ageInTicks * 0.8F) * 0.4F * bristle;
        }

        PorcupineEntity.Action action = porcupine.getAction();
        if (climb > 0.0F) {
            // Belly to the bark, its arms and legs round the trunk, the stiff tail propping it from below.
            body.xRot = Mth.lerp(climb, body.xRot, -Mth.HALF_PI);
            body.y -= 1.5F * climb;
            tail.xRot = Mth.lerp(climb, tail.xRot, -0.15F);
            boolean dozing = action == PorcupineEntity.Action.DOZING;
            float reach = dozing ? 0.0F : Mth.sin(ageInTicks * 0.45F) * 0.45F;
            rightFrontLeg.xRot = (-0.5F + reach) * climb;
            leftFrontLeg.xRot = (-0.5F - reach) * climb;
            rightHindLeg.xRot = (0.2F - reach) * climb;
            leftHindLeg.xRot = (0.2F + reach) * climb;
            rightFrontLeg.zRot = 0.3F * climb;
            leftFrontLeg.zRot = -0.3F * climb;
            rightHindLeg.zRot = 0.3F * climb;
            leftHindLeg.zRot = -0.3F * climb;
            if (dozing) {
                // Nose tucked down to its chest, breathing slowly.
                head.xRot = 0.75F + Mth.sin(ageInTicks * 0.06F) * 0.04F;
                body.yScale = 1.0F + Mth.sin(ageInTicks * 0.06F) * 0.015F;
            } else {
                head.xRot = -0.35F;
            }
        } else if (action == PorcupineEntity.Action.GNAWING) {
            // Up on its hind feet against the trunk, its head going at the bark.
            body.xRot = -0.55F;
            body.y -= 1.0F;
            rightFrontLeg.xRot = -0.8F;
            leftFrontLeg.xRot = -0.8F;
            rightHindLeg.xRot = 0.5F;
            leftHindLeg.xRot = 0.5F;
            head.xRot = 0.35F + Mth.sin(ageInTicks * 1.1F) * 0.12F;
            head.yRot = Mth.sin(ageInTicks * 0.4F) * 0.15F;
        }

        if (young) {
            // A porcupette: a big head, and short soft quills.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
            for (ModelPart quill : quills) {
                quill.yScale = 0.6F;
            }
        }
    }
}
