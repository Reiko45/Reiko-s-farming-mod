package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.WalrusEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A walrus: a great creased barrel with a small head, two cushions of bristles as thick as quills and a pair of tusks hanging down from
 * them. It heaves itself along on its fore flippers, drawing the rest after it; sprawls in the sun with its chin propped on its tusks;
 * rears up to square off with another; swims sculling with its hind flippers; and noses along the sea bed for clams. A cow's tusks are
 * shorter and slimmer, and a calf has none. Texture 256x128.
 */
public class WalrusModel extends HierarchicalModel<WalrusEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("walrus"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.84F;
    /** A sheet is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart rightTusk;
    private final ModelPart leftTusk;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart rightHand;
    private final ModelPart leftArm;
    private final ModelPart leftHand;
    private final ModelPart rear;
    private final ModelPart hips;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;

    public WalrusModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.rightWhiskers = head.getChild("muzzle").getChild("right_cushion").getChild("right_whiskers");
        this.leftWhiskers = head.getChild("muzzle").getChild("left_cushion").getChild("left_whiskers");
        this.rightTusk = head.getChild("muzzle").getChild("right_tusk");
        this.leftTusk = head.getChild("muzzle").getChild("left_tusk");
        this.jaw = head.getChild("jaw");
        this.rightArm = chest.getChild("right_arm");
        this.rightHand = rightArm.getChild("right_hand");
        this.leftArm = chest.getChild("left_arm");
        this.leftHand = leftArm.getChild("left_hand");
        this.rear = body.getChild("rear");
        this.hips = rear.getChild("hips");
        this.rightFoot = hips.getChild("right_foot");
        this.leftFoot = hips.getChild("left_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A barrel of blubber, and on from it the chest, the neck and the head, each its own part so it can heave itself along.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-12.5F, -10.6F, -9.0F, 25.0F, 21.0F, 21.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(0, 70).addBox(-11.0F, -11.6F, -8.0F, 22.0F, 2.0F, 19.0F)
                        .texOffs(64, 42).addBox(-13.0F, -7.25F, -1.0F, 26.0F, 17.0F, 8.0F, new CubeDeformation(0.0F, -0.25F, 0.0F)),
                PartPose.offset(0.0F, 13.4F, 3.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(92, 0).addBox(-12.0F, -11.25F, -13.0F, 24.0F, 22.0F, 16.0F, new CubeDeformation(0.0F, -0.25F, 0.0F))
                        .texOffs(0, 91).addBox(-11.0F, -12.1F, -11.5F, 22.0F, 2.0F, 14.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(82, 70).addBox(-13.0F, -7.6F, -9.0F, 26.0F, 16.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, -7.5F, -0.24F, 0.0F, 0.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(172, 0).addBox(-9.5F, -9.0F, -8.5F, 19.0F, 18.0F, 11.0F)
                        .texOffs(182, 42).addBox(-10.5F, -8.3F, -5.0F, 21.0F, 18.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(190, 70).addBox(-8.0F, -7.8F, -11.0F, 16.0F, 15.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.5F, -11.5F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(144, 70).addBox(-6.5F, -6.5F, -8.0F, 13.0F, 11.0F, 10.0F)
                        .texOffs(0, 107).addBox(-5.0F, -7.6F, -7.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.2F, -11.0F, 0.44F, 0.0F, 0.0F));
        PartDefinition muzzle = head.addOrReplaceChild("muzzle", CubeListBuilder.create()
                        .texOffs(138, 91).addBox(-6.0F, -3.1F, -4.0F, 12.0F, 7.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(230, 29).addBox(-3.0F, -4.1F, -4.6F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 0.4F, -7.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The two cushions its whiskers stand in.
            PartDefinition cushion = muzzle.addOrReplaceChild(side + "cushion", CubeListBuilder.create().mirror(left)
                            .texOffs(72, 91).addBox(left ? -3.8F : -4.2F, -3.2F, -3.4F, 8.0F, 7.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(172, 29).addBox(left ? -2.9F : -3.1F, -3.7F, -3.1F, 6.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                            .texOffs(232, 0).addBox(left ? 2.6F : -4.6F, -2.0F, -2.9F, 2.0F, 5.0F, 5.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(3.75F * out, 0.6F, -2.0F, 0.0F, -0.12F * out, -0.06F * out));
            cushion.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 38).addBox(left ? -3.2F : -3.8F, 0.6F, -0.5F, 7.0F, 4.0F, 0.0F, ONE_FACE)
                            .texOffs(106, 38).addBox(left ? -3.0F : -4.0F, -1.8F, 0.0F, 7.0F, 4.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(0.2F * out, 0.6F, -3.7F, -0.5F, 0.0F, 0.0F));
            cushion.addOrReplaceChild(side + "side_whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 6).addBox(left ? -2.6F : -2.4F, -0.5F, 0.0F, 5.0F, 4.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(4.3F * out, 0.2F, -0.6F, 0.0F, -1.25F * out, -0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The tusks curve back a little toward the tips.
            PartDefinition tusk = muzzle.addOrReplaceChild(side + "tusk", CubeListBuilder.create().mirror(left)
                            .texOffs(232, 19).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(3.5F * out, 3.4F, -2.6F, 0.06F, 0.0F, -0.05F * out));
            PartDefinition tuskMid = tusk.addOrReplaceChild(side + "tusk_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(244, 19).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.6F, 0.0F, 0.1F, 0.0F, 0.03F * out));
            tuskMid.addOrReplaceChild(side + "tusk_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(246, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                            .texOffs(248, 29).addBox(-0.5F, 3.4F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 4.6F, 0.0F, 0.12F, 0.0F, 0.03F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(226, 91).addBox(-4.0F, -0.8F, -5.0F, 8.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(208, 29).addBox(-3.0F, -1.05F, -4.4F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 3.6F, -5.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its fore flippers, turned out to prop it up.
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(230, 70).addBox(left ? -1.6F : -3.4F, -2.8F, -3.8F, 5.0F, 10.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, -0.2F)),
                    PartPose.offsetAndRotation(10.0F * out, 4.6F, -5.0F, 0.1F, 0.0F, -0.12F * out));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 91).addBox(left ? -2.7F : -7.3F, -1.6F, -4.7F, 10.0F, 3.0F, 9.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                            .texOffs(70, 107).addBox(left ? 6.4F : -11.4F, -1.05F, -4.1F, 5.0F, 2.0F, 8.0F, new CubeDeformation(-0.2F, -0.15F, -0.3F)),
                    PartPose.offsetAndRotation(1.2F * out, 6.4F, 0.4F, 0.0F, 0.0F, 0.12F * out));
        }
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 42).addBox(-10.5F, -8.8F, -1.5F, 21.0F, 17.0F, 11.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F))
                        .texOffs(172, 91).addBox(-9.0F, -9.6F, -1.0F, 18.0F, 2.0F, 9.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.6F, 11.0F, -0.06F, 0.0F, 0.0F));
        PartDefinition hips = rear.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(132, 42).addBox(-8.0F, -6.8F, -0.9F, 16.0F, 14.0F, 9.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(194, 29).addBox(-2.0F, -3.7F, 6.6F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 1.2F, 8.6F, -0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its hind flippers, webbed like fans.
            hips.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(232, 10).addBox(left ? -2.8F : -3.2F, -1.5F, -1.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(36, 107).addBox(left ? -4.4F : -4.6F, -1.0F, 3.8F, 9.0F, 2.0F, 8.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(3.8F * out, 1.8F, 6.4F, 0.0F, 0.35F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WalrusEntity walrus, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        boolean calf = walrus.isBaby();
        float headScale = calf ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        rightTusk.visible = !calf;
        leftTusk.visible = !calf;
        float slim = walrus.isBull() ? 1.0F : 0.82F;
        for (ModelPart tusk : new ModelPart[] {rightTusk, leftTusk}) {
            tusk.xScale = slim;
            tusk.zScale = slim;
            tusk.yScale = walrus.isBull() ? 1.0F : 0.7F;
        }
        float age = ageInTicks + walrus.getId() * 19.0F;
        float partialTick = ageInTicks - walrus.tickCount;
        // Its bristles are never quite still.
        float quiver = Mth.sin(age * 0.5F) * Math.max(0.0F, Mth.sin(age * 0.045F)) * 0.12F;
        rightWhiskers.xRot += quiver;
        leftWhiskers.xRot += quiver;
        if (walrus.isInWater()) {
            swim(walrus, Math.min(1.0F, limbSwingAmount * 1.5F), age, headPitch * Mth.DEG_TO_RAD, partialTick);
            return;
        }
        float lie = walrus.lie(partialTick);
        float awake = 1.0F - lie;
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.35F * awake;
        head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.35F * awake;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F * awake;
        chest.xRot += Mth.sin(age * 0.06F) * 0.012F;
        lollop(limbSwing * 1.3F, Math.min(1.0F, limbSwingAmount * 2.2F));
        if (lie > 0.0F) {
            lie(lie, age);
        }
        float time = walrus.actionTicks(partialTick);
        switch (walrus.getAction()) {
            case SPARRING -> spar(into(time, 8.0F), time);
            case HAULING -> haul(Mth.clamp(time / WalrusEntity.HAUL_TIME, 0.0F, 1.0F));
            case WHISTLING -> whistle(into(time, 6.0F), time);
            default -> {
            }
        }
    }

    /** From 0 to 1 over the first {@code over} ticks, smoothed. */
    private static float into(float time, float over) {
        return (float) Mth.smoothstep(Mth.clamp(time / over, 0.0F, 1.0F));
    }

    /** Up on its fore flippers and forward, then the hind end's drawn after it. */
    private void lollop(float step, float moving) {
        float heave = Math.max(0.0F, Mth.sin(step)) * moving;
        chest.xRot -= heave * 0.16F;
        chest.y -= heave * 1.2F;
        head.xRot += heave * 0.12F;
        float reach = Mth.cos(step) * moving;
        rightArm.xRot -= reach * 0.4F;
        leftArm.xRot -= reach * 0.4F;
        float draw = Math.max(0.0F, Mth.sin(step - 2.2F)) * moving;
        rear.xRot += draw * 0.22F;
        rear.y -= draw * 0.8F;
        hips.xRot -= draw * 0.3F;
        body.zRot = Mth.sin(step * 0.5F) * 0.03F * moving;
    }

    /** Sprawled half on its side with its chin on its tusks, breathing deep, and now and then fanning itself with a flipper. */
    private void lie(float down, float age) {
        float breath = Mth.sin(age * 0.045F);
        body.zRot += 0.16F * down;
        body.y += 0.6F * down;
        chest.xRot += (0.31F + breath * 0.015F) * down;
        neck.xRot += 0.52F * down;
        neck.zRot += 0.1F * down;
        head.xRot -= 0.6F * down;
        head.zRot += 0.12F * down;
        rightArm.xRot -= 0.5F * down;
        leftArm.xRot -= 0.7F * down;
        rear.xRot += 0.12F * down;
        rear.yRot += 0.25F * down;
        hips.yRot += 0.3F * down;
        float fan = Math.max(0.0F, Mth.sin(age * 0.021F) - 0.55F) * 2.2F * down;
        leftArm.zRot -= fan * 0.9F;
        leftHand.zRot += Mth.sin(age * 0.3F) * 0.3F * fan;
    }

    /** Reared up with its head thrown back, then down it comes with its tusks. */
    private void spar(float up, float time) {
        float strike = (float) Math.pow(Math.max(0.0F, Mth.sin(time * Mth.TWO_PI / 20.0F)), 3.0);
        chest.xRot -= (0.38F - strike * 0.2F) * up;
        chest.y -= up;
        neck.xRot -= (0.25F - strike * 0.45F) * up;
        head.xRot -= (0.3F - strike * 0.35F) * up;
        jaw.xRot += 0.35F * (1.0F - strike) * up;
        rightArm.xRot += 0.38F * up;
        leftArm.xRot += 0.38F * up;
        rightArm.y += 1.5F * up;
        leftArm.y += 1.5F * up;
    }

    /** It hooks its tusks into the ice and pulls itself up by them, {@code at} from 0 to 1. */
    private void haul(float at) {
        float hook = Mth.sin(Mth.clamp(at * 2.0F, 0.0F, 1.0F) * Mth.PI);
        float heave = Mth.sin(Mth.clamp(at * 1.5F - 0.5F, 0.0F, 1.0F) * Mth.PI);
        neck.xRot += 0.5F * hook - 0.15F * heave;
        head.xRot += 0.35F * hook - 0.3F * heave;
        chest.xRot += 0.12F * hook - 0.3F * heave;
        rightArm.xRot -= 0.6F * heave;
        leftArm.xRot -= 0.6F * heave;
        body.xRot -= 0.12F * heave;
    }

    /** Head up, cheeks full, keeping time with one flipper. */
    private void whistle(float up, float time) {
        chest.xRot -= 0.3F * up;
        chest.y -= up;
        neck.xRot -= 0.1F * up;
        head.xRot -= 0.3F * up;
        head.zRot += Mth.sin(time * 0.35F) * 0.12F * up;
        jaw.xRot += (0.2F + Mth.sin(time * 0.9F) * 0.12F) * up;
        rightArm.xRot -= 1.2F * up;
        rightArm.yRot += (0.9F + Mth.sin(time * 0.7F) * 0.35F) * up;
        rightArm.zRot += 0.2F * up;
        leftArm.xRot += 0.3F * up;
    }

    /** Stretched out straight, its hind flippers sculling from side to side; or nose down on the sea bed, rooting about. */
    private void swim(WalrusEntity walrus, float going, float age, float pitch, float partialTick) {
        float dig = walrus.getAction() == WalrusEntity.Action.DIGGING ? into(walrus.actionTicks(partialTick), 12.0F) : 0.0F;
        float scull = age * (0.12F + 0.14F * going);
        float swing = 0.12F + 0.2F * going;
        body.xRot += pitch * (1.0F - dig) + 0.42F * dig;
        body.yRot = Mth.sin(scull) * 0.06F;
        chest.xRot = 0.0F;
        neck.xRot = 0.02F + 0.15F * dig;
        head.xRot = 0.05F + (0.3F + Mth.sin(age * 0.45F) * 0.1F) * dig;
        head.yRot = Mth.sin(age * 0.21F) * 0.22F * dig;
        rear.xRot = 0.05F;
        rear.yRot = -Mth.sin(scull) * swing;
        hips.yRot = -Mth.sin(scull - 0.7F) * swing * 1.3F;
        rightFoot.yRot -= Mth.sin(scull - 1.4F) * swing * 1.6F;
        leftFoot.yRot -= Mth.sin(scull - 1.4F) * swing * 1.6F;
        float steer = Mth.sin(age * 0.09F) * 0.12F;
        rightArm.xRot = 0.6F;
        leftArm.xRot = 0.6F;
        rightArm.zRot = 0.5F + steer;
        leftArm.zRot = -0.5F + steer;
        rightHand.xRot = 0.4F;
        leftHand.xRot = 0.4F;
        rightHand.zRot = -1.2F;
        leftHand.zRot = 1.2F;
    }
}
