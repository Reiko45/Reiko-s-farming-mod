package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import io.github.reiko45.reikosfarming.asianforest.SnowMonkeyEntity;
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
 * A snow monkey: a ball of thick grey fur with a bare red face looking out of it. It sits in the hot spring up to its chest with its eyes shut, rinses
 * what it's given in the water, stands up to throw a snowball, picks through a friend's coat, and sleeps hunched up small. Texture 128x64.
 */
public class SnowMonkeyModel extends PartsModel<SnowMonkeyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("snow_monkey"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.72F;

    private final Posture sit;
    private final Posture eat;
    private final Posture groom;
    private final Posture soak;
    private final Posture wash;
    private final Posture toss;
    private final Posture climb;
    private final Posture sleep;
    private final Posture ride;

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart jaw;
    private final ModelPart lids;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftFoot;

    public SnowMonkeyModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.jaw = head.getChild("jaw");
        this.lids = head.getChild("lids");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftLeg = root.getChild("left_leg");
        this.leftFoot = leftLeg.getChild("left_foot");
        this.sit = new Posture(this).move("body", 0.0F, 3.4F, 0.0F, -1.0F, 0.0F, 0.0F).move("head", 0.0F, 0.6F, 1.0F, 1.0F, 0.0F, 0.0F)
                .move("arm", 0.0F, -0.2F, 0.8F, -0.5F, 0.0F, 0.0F).move("leg", 0.0F, 5.4F, -2.0F, -1.4F, -0.35F, 0.0F);
        this.eat = new Posture(this).move("right_arm", 0.0F, -1.6F, 0.0F, -1.15F, 0.0F, -0.42F).turn("right_hand", -0.5F, 0.0F, 0.0F)
                .turn("head", 0.1F, 0.0F, 0.0F);
        this.groom = new Posture(this).move("arm", 0.0F, -1.2F, -0.4F, -0.85F, 0.0F, -0.18F).turn("head", 0.25F, 0.0F, 0.0F);
        this.soak = new Posture(this).move("body", 0.0F, 4.6F, 0.0F, -1.05F, 0.0F, 0.0F).move("head", 0.0F, 0.6F, 1.0F, 0.98F, 0.0F, 0.0F)
                .move("arm", 0.0F, 2.2F, 1.4F, -0.75F, 0.0F, 0.0F).move("leg", 0.0F, 6.2F, -2.0F, -1.35F, -0.4F, 0.0F);
        this.wash = new Posture(this).move("body", 0.0F, 2.2F, 0.4F, 0.22F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F)
                .move("arm", 0.0F, 1.6F, -0.8F, -0.75F, 0.0F, -0.15F).move("leg", 0.0F, 0.8F, 0.0F, -0.35F, -0.25F, 0.0F);
        this.toss = new Posture(this).move("body", 0.0F, -2.593F, 3.124F, -1.05F, 0.0F, 0.0F)
                .move("arm", 0.0F, -7.286F, 4.22F, -0.55F, 0.0F, 0.0F).move("head", 0.0F, 0.4F, 0.8F, 0.95F, 0.0F, 0.0F)
                .turn("leg", 0.05F, -0.15F, 0.0F);
        this.climb = new Posture(this).move("body", 0.0F, -2.636F, 4.132F, -1.3F, 0.0F, 0.0F)
                .move("arm", 0.0F, -8.094F, 6.153F, -1.9F, 0.0F, 0.15F).move("head", 0.0F, 0.4F, 0.8F, 0.7F, 0.0F, 0.0F)
                .turn("leg", -0.95F, 0.0F, 0.3F);
        this.sleep = new Posture(this).move("body", 0.0F, 4.6F, 0.0F, -0.35F, 0.0F, 0.0F).move("head", 0.0F, 1.6F, 0.6F, 0.95F, 0.0F, 0.0F)
                .move("arm", 0.0F, 3.6F, 0.6F, -1.35F, 0.2F, 0.0F).move("leg", 0.0F, 5.8F, -1.4F, -1.45F, -0.2F, 0.0F);
        this.ride = new Posture(this).move("body", 0.0F, 6.5F, 0.0F, 0.0F, 0.0F, 0.0F).turn("head", -0.1F, 0.0F, 0.0F)
                .move("arm", 0.0F, 6.2F, 0.0F, -0.5F, 0.0F, 0.75F).move("leg", 0.0F, 6.2F, 0.0F, 0.4F, 0.0F, 0.75F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.1F, -6.2F, 10.0F, 10.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(34, 0).addBox(-4.5F, -4.5F, -0.2F, 9.0F, 9.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(38, 17).addBox(-5.5F, -4.7F, -5.8F, 11.0F, 7.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(0, 17).addBox(-4.0F, -5.9F, -5.6F, 8.0F, 2.0F, 11.0F, new CubeDeformation(-0.4F, -0.3F, -0.2F))
                        .texOffs(90, 30).addBox(-2.5F, -2.3F, 5.8F, 5.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 13.4F, 0.6F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 0).addBox(-4.0F, -5.1F, -3.6F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F))
                        .texOffs(16, 30).addBox(-3.0F, -6.2F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(72, 17).addBox(-4.5F, -3.5F, -3.0F, 9.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(40, 30).addBox(-3.5F, 0.9F, -3.3F, 7.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(114, 17).addBox(-2.5F, -3.2F, -4.5F, 5.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(66, 14).addBox(-2.5F, -3.7F, -4.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(116, 30).addBox(-2.0F, -0.9F, -5.4F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, -3.0F, -6.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 39).addBox(left ? -0.4F : -0.6F, -1.5F, -0.85F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.35F)),
                    PartPose.offsetAndRotation(3.7F * out, -1.6F, 0.4F, 0.0F, -0.5F * out, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(102, 30).addBox(-2.0F, -0.55F, -2.1F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.45F, -0.4F)),
                PartPose.offset(0.0F, 1.5F, -3.6F));
        // Shut when it sleeps, and in the bath.
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(78, 14).addBox(-2.5F, -0.5F, -0.45F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.35F)),
                PartPose.offset(0.0F, -1.6F, -4.35F));
        // Next to no tail at all.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-1.5F, -0.6F, -0.6F, 3.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, 6.0F, 0.7F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = parts.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 0).addBox(-2.0F, -1.9F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                            .texOffs(98, 17).addBox(-2.0F, 3.7F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)),
                    PartPose.offset(3.3F * out, 14.8F, -4.0F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 30).addBox(-1.5F, -0.5F, -2.2F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.07F, -0.23F, -0.13F))
                            .texOffs(96, 11).addBox(left ? 0.625F : -1.625F, 0.1F, -3.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.175F, 0.0F, -0.05F))
                            .texOffs(102, 11).addBox(left ? -0.125F : -0.875F, 0.1F, -3.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.175F, 0.0F, -0.05F))
                            .texOffs(108, 11).addBox(left ? -0.875F : -0.125F, 0.1F, -3.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.175F, 0.0F, -0.05F))
                            .texOffs(114, 11).addBox(left ? -1.625F : 0.625F, 0.1F, -3.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.175F, 0.0F, -0.05F)),
                    PartPose.offset(0.0F, 8.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 0).addBox(-2.0F, -1.9F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                            .texOffs(0, 30).addBox(-2.0F, 3.7F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                    PartPose.offset(3.0F * out, 14.8F, 4.4F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 30).addBox(-1.5F, -0.5F, -2.2F, 3.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                            .texOffs(16, 39).addBox(left ? 0.625F : -1.625F, 0.1F, -4.35F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.175F, 0.0F, -0.35F))
                            .texOffs(24, 39).addBox(left ? -0.125F : -0.875F, 0.1F, -4.35F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.175F, 0.0F, -0.35F))
                            .texOffs(32, 39).addBox(left ? -0.875F : -0.125F, 0.1F, -4.35F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.175F, 0.0F, -0.35F))
                            .texOffs(40, 39).addBox(left ? -1.625F : 0.625F, 0.1F, -4.35F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.175F, 0.0F, -0.35F)),
                    PartPose.offset(0.0F, 8.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(SnowMonkeyEntity monkey, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + monkey.getId() * 37.0F;
        float sleeping = monkey.getSleeping(partialTick);
        float riding = monkey.getVehicle() instanceof PrimateEntity ? 1.0F - sleeping : 0.0F;
        float climbing = monkey.getClimbing(partialTick) * (1.0F - sleeping);
        float still = (1.0F - sleeping) * (1.0F - climbing);
        float soaking = monkey.getPose(Action.SOAK, partialTick) * still;
        float sitting = Math.max(0.0F, monkey.getSitting(partialTick) * still - soaking);
        float moving = Math.min(1.0F, limbSwingAmount) * Math.max(0.0F, 1.0F - sleeping - riding - climbing - sitting - soaking);
        float stride = limbSwing * 0.85F;
        ModelPoses.walk(rightArm, leftArm, rightLeg, leftLeg, limbSwing, moving, 0.85F, 0.8F);
        rightFoot.xRot += Math.max(0.0F, Mth.sin(stride)) * 0.5F * moving;
        leftFoot.xRot += Math.max(0.0F, -Mth.sin(stride)) * 0.5F * moving;
        body.y -= Math.abs(Mth.sin(stride)) * 0.5F * moving;
        body.zRot += Mth.sin(stride) * 0.04F * moving;
        sit.apply(sitting);
        soak.apply(soaking);
        sleep.apply(sleeping);
        ride.apply(riding);
        climb.apply(climbing);
        float pull = Mth.sin(age * 0.45F) * climbing(monkey) * climbing;
        rightArm.xRot += pull * 0.4F;
        leftArm.xRot -= pull * 0.4F;
        rightLeg.xRot -= pull * 0.3F;
        leftLeg.xRot += pull * 0.3F;
        float eating = monkey.getPose(Action.EAT, partialTick) * still;
        eat.apply(eating);
        rightArm.xRot += Mth.clamp(Mth.sin(age * 0.16F) * 1.5F, 0.0F, 1.0F) * 0.6F * eating;
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.7F)) * 0.22F * eating;
        float grooming = monkey.getPose(Action.GROOM, partialTick) * still;
        groom.apply(grooming);
        rightArm.xRot += Mth.sin(age * 0.35F) * 0.12F * grooming;
        leftArm.xRot += Mth.sin(age * 0.35F + 2.1F) * 0.12F * grooming;
        float washing = monkey.getPose(Action.WASH, partialTick) * still;
        wash.apply(washing);
        // Round and round between its hands.
        rightArm.xRot += Mth.sin(age * 0.6F) * 0.22F * washing;
        leftArm.xRot -= Mth.sin(age * 0.6F) * 0.22F * washing;
        rightArm.zRot += Mth.cos(age * 0.6F) * 0.12F * washing;
        leftArm.zRot += Mth.cos(age * 0.6F) * 0.12F * washing;
        float throwing = monkey.getPose(Action.THROW, partialTick) * still;
        toss.apply(throwing);
        rightArm.xRot -= Mth.sin(throwing * Mth.PI * 0.85F) * 2.6F;
        // Eyes shut for sleep and for hot water, and a blink now and then.
        lids.visible = sleeping > 0.5F || soaking > 0.6F && Mth.sin(age * 0.013F) > -0.75F || age % 90.0F < 3.0F;
        rightEar.zRot += Math.max(0.0F, Mth.sin(age * 0.06F) - 0.92F) * 3.0F;
        look(head, netHeadYaw * (1.0F - sleeping) * (1.0F - soaking * 0.7F), headPitch * 0.7F * (1.0F - sleeping) * (1.0F - soaking));
        body.y += Mth.sin(age * (sleeping > 0.5F || soaking > 0.5F ? 0.05F : 0.09F)) * 0.12F;
    }

    /** Moves {@code pose} to its right hand. */
    void translateToHand(PoseStack pose) {
        root.translateAndRotate(pose);
        rightArm.translateAndRotate(pose);
        pose.translate(0.0F, 9.0F / 16.0F, -1.8F / 16.0F);
    }
}
