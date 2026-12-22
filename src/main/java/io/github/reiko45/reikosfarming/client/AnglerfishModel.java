package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.AnglerfishEntity;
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
 * An anglerfish: a warty brown ball that's mostly mouth, with teeth like splinters of glass and a light hanging before them on a rod. She
 * hangs in the dark with her mouth a little open and jiggles the light; then the mouth's wide open, and then it's shut. Her mate's no bigger
 * than a fin, and hangs on underneath. Texture 128x64.
 */
public class AnglerfishModel extends SeaAnimalModel<AnglerfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("anglerfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    private final ModelPart head;
    private final ModelPart rod;
    private final ModelPart rodTip;
    private final ModelPart lure;
    private final ModelPart jaw;
    private final ModelPart rightFin;
    private final ModelPart leftFin;
    private final ModelPart mate;
    private final ModelPart tail;
    private final ModelPart tailFin;

    public AnglerfishModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.rod = head.getChild("rod");
        this.rodTip = rod.getChild("rod_tip");
        this.lure = rodTip.getChild("lure");
        this.jaw = head.getChild("jaw");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
        this.mate = body.getChild("mate");
        this.tail = body.getChild("tail");
        this.tailFin = tail.getChild("tail_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -6.4F, -1.6F, 12.0F, 13.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(40, 0).addBox(-6.5F, -4.7F, -1.7F, 13.0F, 10.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(0, 46).addBox(-4.5F, -7.4F, -1.5F, 9.0F, 2.0F, 7.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(32, 46).addBox(-4.5F, 5.7F, -1.7F, 9.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(42, 21).addBox(-4.5F, -4.8F, 5.4F, 9.0F, 10.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F))
                        .texOffs(0, 55).addBox(-0.5F, -9.8F, 3.8F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.2F))
                        .texOffs(56, 55).addBox(-0.5F, 6.4F, 3.2F, 1.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 13.6F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(80, 0).addBox(-6.0F, -6.5F, -6.4F, 12.0F, 8.0F, 8.0F, new CubeDeformation(-0.365F, -0.265F, 0.035F))
                        .texOffs(98, 46).addBox(-4.5F, -7.4F, -5.0F, 9.0F, 2.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                        .texOffs(76, 21).addBox(-6.5F, -3.4F, -4.3F, 13.0F, 5.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(58, 35).addBox(-5.0F, 0.6F, -6.3F, 10.0F, 1.0F, 8.0F, new CubeDeformation(-0.165F, -0.165F, -0.265F))
                        .texOffs(40, 17).addBox(-1.0F, -8.5F, -3.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(66, 17).addBox(-3.8F, -8.3F, -2.6F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(70, 17).addBox(2.6F, -8.4F, -1.4F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -2.2F));
        // A spine of her back fin, grown forward over her mouth, with a light on the end that's all alive with glowing bacteria.
        PartDefinition rod = head.addOrReplaceChild("rod", CubeListBuilder.create()
                        .texOffs(20, 55).addBox(-0.5F, -6.2F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -6.4F, -4.2F, 0.45F, 0.0F, 0.0F));
        PartDefinition rodTip = rod.addOrReplaceChild("rod_tip", CubeListBuilder.create()
                        .texOffs(66, 55).addBox(-0.5F, -5.7F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -5.6F, 0.0F, 0.95F, 0.0F, 0.0F));
        rodTip.addOrReplaceChild("lure", CubeListBuilder.create()
                        .texOffs(70, 55).addBox(-1.5F, -2.9F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F))
                        .texOffs(74, 17).addBox(-0.5F, -4.5F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F))
                        .texOffs(78, 17).addBox(-2.15F, -3.8F, -0.45F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F))
                        .texOffs(82, 17).addBox(1.15F, -3.6F, -0.55F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                PartPose.offsetAndRotation(0.0F, -5.4F, 0.0F, 0.5F, 0.0F, 0.0F));
        // Wider than she is.
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-6.0F, -1.2F, -8.6F, 12.0F, 5.0F, 9.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F))
                        .texOffs(24, 55).addBox(-6.5F, -3.6F, -9.2F, 13.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F))
                        .texOffs(22, 35).addBox(-6.4F, -3.2F, -7.0F, 2.0F, 4.0F, 7.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(40, 35).addBox(4.4F, -3.2F, -7.0F, 2.0F, 4.0F, 7.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(64, 46).addBox(-5.0F, -1.8F, -6.8F, 10.0F, 1.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F))
                        .texOffs(94, 35).addBox(-5.0F, 3.3F, -7.3F, 10.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 3.8F, 0.6F, 0.36F, 0.0F, 0.0F));
        jaw.addOrReplaceChild("low_teeth", CubeListBuilder.create()
                        .texOffs(92, 55).addBox(-5.5F, -3.6F, 0.25F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(62, 17).addBox(-3.9F, -2.4F, 0.25F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                        .texOffs(82, 55).addBox(-2.1F, -4.4F, 0.25F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                        .texOffs(62, 17).addBox(-0.1F, -2.5F, 0.25F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(92, 55).addBox(1.7F, -3.7F, 0.25F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(62, 17).addBox(3.3F, -2.5F, 0.25F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(92, 55).addBox(4.7F, -3.4F, 0.25F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                        .texOffs(62, 17).addBox(-6.2F, -2.5F, 2.85F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(62, 17).addBox(5.2F, -2.7F, 2.85F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, -3.0F, -8.4F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("top_teeth", CubeListBuilder.create()
                        .texOffs(62, 17).addBox(-5.1F, -0.7F, 0.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(92, 55).addBox(-3.5F, -0.6F, 0.05F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                        .texOffs(62, 17).addBox(-1.8F, -0.6F, 0.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F))
                        .texOffs(92, 55).addBox(0.5F, -0.5F, 0.05F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.15F, -0.2F, -0.15F))
                        .texOffs(62, 17).addBox(2.1F, -0.7F, 0.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.4F, -0.15F))
                        .texOffs(62, 17).addBox(3.9F, -0.3F, 0.05F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, 0.0F, -0.15F))
                        .texOffs(62, 17).addBox(-5.9F, -0.4F, 2.25F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.15F))
                        .texOffs(62, 17).addBox(4.9F, -0.6F, 2.25F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -7.2F, 0.18F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fin", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 55).addBox(-0.5F, -1.9F, -0.1F, 1.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F)),
                    PartPose.offsetAndRotation(5.4F * out, 2.2F, 3.4F, 0.0F, -0.6F * out, 0.0F));
        }
        // Her mate: he has bitten hold of her for good.
        body.addOrReplaceChild("mate", CubeListBuilder.create()
                        .texOffs(114, 21).addBox(-1.0F, -1.5F, -0.8F, 2.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, -0.4F))
                        .texOffs(120, 10).addBox(-0.5F, -2.0F, 3.4F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.25F, -0.4F, 0.0F))
                        .texOffs(48, 17).addBox(-1.0F, -0.9F, -1.8F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(3.4F, 5.2F, 4.6F, 0.9F, 0.5F, 0.2F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-3.0F, -3.0F, -1.0F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 0.2F, 7.0F));
        tail.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                        .texOffs(120, 0).addBox(-0.5F, -3.5F, -0.6F, 1.0F, 7.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.4F))
                        .texOffs(66, 21).addBox(-0.5F, -4.5F, 1.5F, 1.0F, 9.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(56, 17).addBox(-0.5F, -3.0F, 4.6F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F, 0.0F, -0.4F))
                        .texOffs(86, 55).addBox(-0.5F, 0.5F, 4.6F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.15F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, 0.0F, 3.4F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void swim(AnglerfishEntity angler, float stroke, float going, float age) {
        lure.visible = angler.hasLure();
        mate.visible = angler.hasMate() && !angler.isBaby();
        float beat = age * (0.1F + 0.25F * going);
        body.y += Mth.sin(age * 0.05F) * 0.7F;
        body.zRot = Mth.sin(age * 0.037F) * 0.05F;
        tail.yRot += Mth.sin(beat) * (0.12F + 0.3F * going);
        tailFin.yRot += Mth.sin(beat - 0.9F) * (0.16F + 0.35F * going);
        rightFin.yRot += Mth.sin(age * 0.22F) * 0.3F;
        leftFin.yRot -= Mth.sin(age * 0.22F) * 0.3F;
        mate.yRot += Mth.sin(age * 0.3F) * 0.1F;
        jaw.xRot += Mth.sin(age * 0.06F) * 0.05F - 0.12F;
        float nod = Mth.sin(age * 0.09F) * 0.06F;
        float wiggle = 0.0F;
        switch (angler.getAction()) {
            case LURING -> {
                // The mouth stays wide open and quite still. Only the light moves.
                float up = into(angler, 12.0F);
                jaw.xRot += 0.22F * up;
                head.xRot -= 0.08F * up;
                nod += Mth.sin(age * 0.55F) * 0.14F * up;
                wiggle = Mth.sin(age * 0.8F) * 0.3F * up;
            }
            case SNAPPING -> {
                float time = angler.actionTicks(partialTick) / AnglerfishEntity.SNAP_TIME;
                float open = Mth.sin(Mth.clamp(time * 1.6F, 0.0F, 1.0F) * Mth.PI);
                jaw.xRot += 0.5F * open - 0.3F * (1.0F - open);
                head.xRot -= 0.35F * open;
                body.z -= 3.0F * open;
                nod -= 0.5F * open;
            }
            default -> {
            }
        }
        rod.xRot += nod;
        rodTip.xRot += nod * 0.8F;
        lure.xRot -= nod * 1.6F;
        lure.zRot += wiggle;
    }
}
