package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.critter.Lounger;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Moves the small wild cats, the fennec fox and the pet breeds of cat, which are built from the same parts ({@link PadfootLayers},
 * {@link PetCatLayers}). They pad along on jointed legs;
 * creep with their bellies to the ground; spring at full stretch; sit up straight with their tail round their feet; dig; blink and twitch
 * their ears; and sleep curled up nose to tail.
 */
public class PadfootModel<T extends Mob & Lounger> extends HierarchicalModel<T> {
    /**
     * How one is built: how far its body reaches before and behind its middle, how deep it is, and how big it's drawn (it's built finer than its
     * size in the world, for the detail in its coat).
     */
    record Build(ModelLayerLocation layer, float front, float back, float depth, float scale) {
    }

    /** How high off the ground its hips are when it sits, and how low it creeps, as a share of its shoulder. */
    private static final float SITTING_HIP = 4.6F;
    private static final float CREEP = 4.0F;

    private final Build build;
    private final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart neck;
    protected final ModelPart head;
    protected final ModelPart lids;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    protected final ModelPart tail;
    protected final ModelPart tailMiddle;
    /** The end of its tail, or the middle again on a bobtail. */
    protected final ModelPart tailTip;
    protected final JointedLeg rightFront;
    protected final JointedLeg leftFront;
    protected final JointedLeg rightHind;
    protected final JointedLeg leftHind;
    /** Sitting: how far back it leans, and how far down its middle goes. Creeping, how low; asleep, how far down the ground is. */
    private final float sitTilt;
    private final float sitDrop;
    private final float sitHip;
    private final float creep;
    private final float ground;

    PadfootModel(ModelPart root, Build build) {
        this.build = build;
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.lids = head.getChild("lids");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.hasChild("tail_tip") ? tailMiddle.getChild("tail_tip") : tailMiddle;
        this.rightFront = ModelPoses.leg(root, "right_front_leg", "right_front_shin", "right_front_paw", false);
        this.leftFront = ModelPoses.leg(root, "left_front_leg", "left_front_shin", "left_front_paw", false);
        this.rightHind = ModelPoses.leg(root, "right_hind_leg", "right_hind_shin", "right_hind_paw", true);
        this.leftHind = ModelPoses.leg(root, "left_hind_leg", "left_hind_shin", "left_hind_paw", true);
        float middle = body.getInitialPose().y;
        // It leans back till its rump is on the ground, its chest as high as ever.
        float chest = build.front() * 0.85F;
        float tilt = 0.1F;
        while (tilt < 1.2F && Mth.sin(tilt) * (chest + build.back()) + build.depth() * 0.5F * Mth.cos(tilt) < 23.3F - middle) {
            tilt += 0.01F;
        }
        sitTilt = tilt;
        sitDrop = chest * Mth.sin(tilt);
        sitHip = Math.max(0.0F, 24.0F - SITTING_HIP - rightHind.upper().getInitialPose().y);
        creep = Math.min(CREEP, rightFront.length() * 0.42F);
        ground = 24.0F - build.depth() * 0.5F - 0.4F - middle;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T animal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - animal.tickCount;
        float age = ageInTicks + animal.getId() * 37.0F;
        float sleep = animal.getSleep(partial);
        float awake = 1.0F - sleep;
        float leap = animal.getSpring(partial) * awake;
        float sit = sitting(animal, partial) * awake * (1.0F - leap);
        float low = animal.getCrouch(partial) * awake * (1.0F - sit) * (1.0F - leap);
        float listen = animal.getListening(partial) * awake;
        float dig = animal.getDigging(partial) * awake * (1.0F - sit) * (1.0F - leap);
        float walk = Math.min(1.0F, limbSwingAmount * 1.3F) * awake * (1.0F - sit) * (1.0F - leap);
        float pace = limbSwing * 1.15F;
        // resetPose leaves scale and visibility alone.
        float headScale = young ? 1.3F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        lids.visible = sleep > 0.6F || age % 120.0F < 3.0F;

        body.y += sitDrop * sit + creep * low + ground * sleep - Math.abs(Mth.sin(pace)) * 0.35F * walk + 1.2F * dig;
        body.xRot = Mth.lerp(sleep, body.xRot, 0.0F) - sitTilt * sit - 0.25F * leap + 0.1F * dig;
        body.zRot = Mth.sin(pace) * 0.035F * walk;
        body.yScale = 1.0F + Mth.sin(age * 0.07F) * 0.012F * (1.0F + sleep);

        // Its neck, and its head held level on it whichever way that leans.
        float neckPitch = body.getInitialPose().xRot + neck.getInitialPose().xRot + 0.6F * low + 0.5F * dig + 0.15F * walk - 0.05F * sit;
        neckPitch = Mth.lerp(sleep, neckPitch, Mth.HALF_PI);
        neck.xRot = neckPitch - body.xRot;
        neck.y = Mth.lerp(sleep, neck.y, build.depth() * 0.5F + 0.4F);
        neck.z += 3.4F * sleep;
        neck.x += 0.8F * sleep;
        float yaw = Mth.lerp(sleep, netHeadYaw * Mth.DEG_TO_RAD, 1.25F);
        float pitch = (headPitch * Mth.DEG_TO_RAD * (1.0F - 0.5F * dig) + 0.45F * dig + 0.25F * listen) * awake;
        ModelPoses.face(head, neckPitch, yaw, pitch);
        head.zRot += Mth.sin(age * 0.06F) * 0.32F * listen;

        ears(animal, partial, age, sleep, listen, low);
        tail(age, sit, sleep, low, leap, walk, animal.isStalking());

        boolean tucked = sleep > 0.9F;
        for (JointedLeg leg : new JointedLeg[] {rightFront, leftFront, rightHind, leftHind}) {
            leg.setVisible(!tucked);
        }
        float reach = rightFront.length() * 0.34F * walk;
        float height = rightFront.length() * 0.2F * walk;
        float down = creep * low + (rightFront.length() - 1.0F) * sleep;
        // Digging, its front feet go like a dog's, one after the other.
        float scrabble = Mth.sin(age * 1.3F) * 2.2F * dig;
        rightFront.step(pace, reach, height, down + 1.2F * dig, 1.2F * low - 1.0F * sit + 1.5F * dig + scrabble);
        leftFront.step(pace + Mth.PI, reach, height, down + 1.2F * dig, 1.2F * low - 1.0F * sit + 1.5F * dig - scrabble);
        rightHind.step(pace + Mth.PI, reach, height, down + sitHip * sit, 3.4F * sit);
        leftHind.step(pace, reach, height, down + sitHip * sit, 3.4F * sit);
        if (leap > 0.0F) {
            for (JointedLeg leg : new JointedLeg[] {rightFront, leftFront}) {
                leg.upper().y -= 2.4F * leap;
                leg.stretch(leap, -1.35F, 0.1F, 0.5F);
            }
            rightHind.stretch(leap, 1.0F, 0.25F, 0.5F);
            leftHind.stretch(leap, 1.1F, 0.25F, 0.5F);
        }
    }

    /** How far into sitting up straight, its tail round its feet, it is. */
    protected float sitting(T animal, float partial) {
        return animal.getSitting(partial);
    }

    /** Never quite still: one or the other turns to a sound; pricked to listen, back as it creeps, flat out when it hides, folded to sleep. */
    private void ears(T animal, float partial, float age, float sleep, float listen, float low) {
        float flat = animal.getFlattened(partial);
        float back = 0.75F * sleep + 0.2F * low + 0.3F * flat - 0.3F * listen;
        rightEar.xRot -= back;
        leftEar.xRot -= back;
        rightEar.zRot += -0.45F * flat + 0.12F * listen;
        leftEar.zRot += 0.45F * flat - 0.12F * listen;
        float awake = 1.0F - sleep;
        float turn = Mth.sin(age * 0.031F);
        rightEar.yRot += Math.max(0.0F, turn) * 0.45F * awake;
        leftEar.yRot -= Math.max(0.0F, -turn) * 0.45F * awake;
        if (age % 97.0F < 4.0F) {
            rightEar.zRot -= Mth.sin(age * 1.6F) * 0.2F;
        }
    }

    /** Swaying behind it, held out straight as it creeps with its end twitching, and wrapped round it when it sits or sleeps. */
    private void tail(float age, float sit, float sleep, float low, float leap, float walk, boolean stalking) {
        float still = Math.max(sit, sleep);
        float free = 1.0F - still;
        float sway = Mth.sin(age * 0.07F);
        tail.xRot = Mth.lerp(sleep, Mth.lerp(sit, tail.xRot + 0.75F * low + 0.8F * leap + 0.35F * walk, sitTilt - 0.05F), 0.0F);
        tail.yRot = sway * 0.12F * free + 0.6F * sit * (1.0F - sleep) - 1.35F * sleep;
        tail.y += build.depth() * 0.45F * sleep;
        tailMiddle.xRot *= free;
        tailMiddle.yRot = sway * 0.2F * free + 1.0F * sit * (1.0F - sleep) - 0.9F * sleep;
        if (tailTip != tailMiddle) {
            tailTip.xRot *= free;
            tailTip.yRot = (stalking ? Mth.sin(age * 0.8F) * 0.55F : Mth.sin(age * 0.07F - 0.8F) * 0.35F) * free
                    + (0.9F + Mth.sin(age * 0.11F) * 0.25F) * sit * (1.0F - sleep) - 0.7F * sleep;
        }
    }
}
