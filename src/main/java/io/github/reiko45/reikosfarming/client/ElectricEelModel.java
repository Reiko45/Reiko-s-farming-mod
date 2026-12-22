package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.river.ElectricEelEntity;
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
 * An electric eel: a thick olive cable with an orange throat and a flat head, eight lengths of it, with one long fin all the way along
 * underneath. It holds itself nearly straight and lets the fin do the work; curls up tight as it charges; and goes rigid when it lets go.
 * There's one in the Eel Tank too, going round and round. Texture 128x128.
 */
public class ElectricEelModel extends SeaAnimalModel<ElectricEelEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("electric_eel"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;
    private static final int COILS = 7;

    /** The rest of its body, each length on from the one before. */
    private final ModelPart[] coils = new ModelPart[COILS];
    /** How long each length is. */
    private static final float LENGTH = 6.0F;

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public ElectricEelModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        ModelPart at = body;
        for (int coil = 0; coil < COILS; coil++) {
            at = at.getChild("coil" + (coil + 1));
            coils[coil] = at;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(0, 27).addBox(-4.5F, -2.5F, 0.0F, 9.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(100, 49).addBox(-3.0F, -4.1F, 0.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(116, 0).addBox(-0.5F, 3.1F, 1.7F, 1.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 14.5F, -20.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-4.0F, -3.6F, -6.9F, 8.0F, 5.0F, 8.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(58, 66).addBox(-3.5F, -2.75F, -8.1F, 7.0F, 4.0F, 2.0F, new CubeDeformation(-0.4F, -0.35F, -0.1F))
                        .texOffs(0, 59).addBox(-3.0F, -3.9F, -5.3F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.2F, -0.2F));
        // A wide mouth, for gulping air at the top.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(82, 14).addBox(-4.0F, -0.3F, -7.4F, 8.0F, 3.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F))
                        .texOffs(24, 59).addBox(-3.0F, -0.55F, -6.4F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 1.0F, -0.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 7).addBox(-0.5F, -1.5F, -0.3F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.15F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(3.8F * out, 1.2F, 1.6F, 0.0F, -0.7F * out, -0.1F * out));
        }
        PartDefinition coil1 = body.addOrReplaceChild("coil1", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-4.0F, -3.5F, -0.6F, 8.0F, 7.0F, 7.0F, new CubeDeformation(-0.4969F, -0.0862F, -0.2F))
                        .texOffs(30, 27).addBox(-4.5F, -2.5F, 0.0F, 9.0F, 5.0F, 6.0F, new CubeDeformation(-0.4969F, -0.2862F, 0.0F))
                        .texOffs(48, 59).addBox(-3.0F, -4.0138F, 0.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.2969F, 0.0F, 0.0F))
                        .texOffs(110, 27).addBox(-0.5F, 2.6138F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.065F, -0.365F, -0.265F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition coil2 = coil1.addOrReplaceChild("coil2", CubeListBuilder.create()
                        .texOffs(60, 0).addBox(-3.5F, -3.5F, -0.6F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.1938F, -0.2612F, -0.2F))
                        .texOffs(60, 27).addBox(-4.0F, -2.5F, 0.0F, 8.0F, 5.0F, 6.0F, new CubeDeformation(-0.1938F, -0.4612F, 0.0F))
                        .texOffs(72, 59).addBox(-3.0F, -3.8388F, 0.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.4938F, 0.0F, 0.0F))
                        .texOffs(20, 38).addBox(-0.5F, 2.4388F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition coil3 = coil2.addOrReplaceChild("coil3", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-3.5F, -3.5F, -0.6F, 7.0F, 7.0F, 7.0F, new CubeDeformation(-0.4621F, -0.4996F, -0.2F))
                        .texOffs(0, 49).addBox(-4.0F, -2.0F, 0.0F, 8.0F, 4.0F, 6.0F, new CubeDeformation(-0.4621F, -0.1996F, 0.0F))
                        .texOffs(96, 59).addBox(-2.5F, -3.6004F, 0.0F, 5.0F, 1.0F, 6.0F, new CubeDeformation(-0.2621F, 0.0F, 0.0F))
                        .texOffs(36, 38).addBox(-0.5F, 2.2004F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.065F, -0.365F, -0.265F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition coil4 = coil3.addOrReplaceChild("coil4", CubeListBuilder.create()
                        .texOffs(32, 14).addBox(-3.0F, -3.0F, -0.6F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.2907F, -0.2917F, -0.2F))
                        .texOffs(28, 49).addBox(-3.5F, -2.0F, 0.0F, 7.0F, 4.0F, 6.0F, new CubeDeformation(-0.2907F, -0.4917F, 0.0F))
                        .texOffs(0, 66).addBox(-2.0F, -3.3083F, 0.0F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.0907F, 0.0F, 0.0F))
                        .texOffs(52, 38).addBox(-0.5F, 1.9083F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition coil5 = coil4.addOrReplaceChild("coil5", CubeListBuilder.create()
                        .texOffs(58, 14).addBox(-2.5F, -2.5F, -0.6F, 5.0F, 5.0F, 7.0F, new CubeDeformation(-0.1728F, -0.1314F, -0.2F))
                        .texOffs(54, 49).addBox(-3.0F, -1.5F, 0.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(-0.1728F, -0.3314F, 0.0F))
                        .texOffs(20, 66).addBox(-2.0F, -2.9686F, 0.0F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.4728F, 0.0F, 0.0F))
                        .texOffs(68, 38).addBox(-0.5F, 1.5686F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.065F, -0.365F, -0.265F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        PartDefinition coil6 = coil5.addOrReplaceChild("coil6", CubeListBuilder.create()
                        .texOffs(88, 27).addBox(-2.0F, -2.0F, -0.6F, 4.0F, 4.0F, 7.0F, new CubeDeformation(-0.104F, -0.0146F, -0.2F))
                        .texOffs(78, 49).addBox(-2.5F, -1.0F, 0.0F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.104F, -0.2146F, 0.0F))
                        .texOffs(40, 66).addBox(-1.5F, -2.5854F, 0.0F, 3.0F, 1.0F, 6.0F, new CubeDeformation(-0.404F, 0.0F, 0.0F))
                        .texOffs(84, 38).addBox(-0.5F, 1.1854F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        coil6.addOrReplaceChild("coil7", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-1.5F, -2.0F, -0.6F, 3.0F, 4.0F, 7.0F, new CubeDeformation(-0.0806F, -0.4383F, -0.2F))
                        .texOffs(100, 38).addBox(-0.5F, 0.7617F, -0.3F, 1.0F, 4.0F, 7.0F, new CubeDeformation(-0.065F, -0.365F, -0.265F))
                        .texOffs(114, 14).addBox(-0.5F, -0.8F, 5.8F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(ElectricEelEntity eel, float stroke, float going, float age) {
        body.y += 4.5F;
        float swing = 0.07F + 0.13F * going;
        float beat = age * (0.09F + 0.12F * going);
        float curl = 0.0F;
        float shake = 0.0F;
        switch (eel.getAction()) {
            case CHARGING -> {
                curl = into(eel, 14.0F);
                shake = Mth.sin(age * 2.6F) * 0.03F * curl;
            }
            case DISCHARGING -> {
                swing *= 1.0F - into(eel, 2.0F);
                shake = Mth.sin(age * 3.4F) * 0.07F;
                jaw.xRot += 0.3F;
            }
            default -> {
            }
        }
        wave(beat, swing, curl * 0.34F, shake);
        rightFin.zRot += Mth.sin(age * 0.5F) * 0.3F;
        leftFin.zRot -= Mth.sin(age * 0.5F) * 0.3F;
        jaw.xRot += 0.04F + Math.max(0.0F, Mth.sin(age * 0.05F) - 0.75F) * 0.8F;
    }

    /** A wave running down its body from its head, each length turned {@code curl} further than the one before. */
    private void wave(float beat, float swing, float curl, float shake) {
        body.yRot += Mth.sin(beat) * swing * 0.5F - curl * 1.5F;
        head.yRot += curl * 0.8F - Mth.sin(beat) * swing * 0.4F;
        for (int coil = 0; coil < COILS; coil++) {
            coils[coil].yRot += Mth.sin(beat - (coil + 1) * 0.75F) * swing * (0.7F + coil * 0.1F) + curl + (coil % 2 == 0 ? shake : -shake);
        }
    }

    /** Curled round in a ring about the middle of a tank, swimming round it: {@code age} is a clock. */
    public void poseInTank(float age) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float turn = Mth.TWO_PI / (COILS + 1.6F);
        root.yRot = -age * 0.045F;
        body.x = -LENGTH / (2.0F * (float) Math.tan(turn / 2.0F));
        body.z = -LENGTH / 2.0F;
        head.yRot = -turn * 0.75F + Mth.sin(age * 0.05F) * 0.08F;
        for (int coil = 0; coil < COILS; coil++) {
            coils[coil].yRot = turn + Mth.sin(age * 0.12F - coil * 0.8F) * 0.06F;
        }
        jaw.xRot = 0.05F + Math.max(0.0F, Mth.sin(age * 0.05F) - 0.75F) * 0.8F;
    }
}
