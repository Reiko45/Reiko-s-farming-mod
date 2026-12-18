package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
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

/**
 * An alpaca: smaller and rounder than a llama, a compact body in a thick, even fleece, a long upright neck in its own fleece,
 * a short blunt face with a fluffy topknot over the eyes, tall spear-shaped ears, slim legs with woolly "leg warmers" at the
 * top, and a short tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The fleece is drawn as a second, bigger shell around the
 * body, neck and upper legs, and is hidden while the alpaca is shorn (the topknot is always left on, as shearers do). Crias are
 * this model drawn small by the renderer.
 *
 * <p>Two breeds wear their fleece their own way. A Huacaya's is fluffier all over: thicker shells round the body, neck, legs and
 * topknot. A Suri's hangs in long locks: the body's shell, hung from the top of its back and drawn half again as deep, falls
 * like a curtain past its belly over its upper legs (the leg tufts are hidden under it), its texture streaked into locks.
 */
public class AlpacaModel extends HierarchicalModel<AlpacaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("alpaca"), "main");

    /** How much deeper a Suri's locks hang than the shell they're drawn from. */
    private static final float SURI_DROP = 1.45F;

    private final ModelPart root;
    private final ModelPart fleece;
    private final ModelPart huacayaFleece;
    private final ModelPart suriLocks;
    private final ModelPart neck;
    private final ModelPart neckFleece;
    private final ModelPart neckHuacaya;
    private final ModelPart head;
    private final ModelPart topknotHuacaya;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public AlpacaModel(ModelPart root) {
        this.root = root;
        this.fleece = root.getChild("fleece");
        this.huacayaFleece = root.getChild("huacaya_fleece");
        this.suriLocks = root.getChild("suri_locks");
        this.neck = root.getChild("neck");
        this.neckFleece = neck.getChild("fleece");
        this.neckHuacaya = neck.getChild("huacaya_fleece");
        this.head = neck.getChild("head");
        this.topknotHuacaya = head.getChild("huacaya_topknot");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.5F, -6.0F, 7.0F, 7.0F, 12.0F),
                PartPose.offset(0.0F, 12.5F, 0.0F));
        root.addOrReplaceChild("fleece", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-3.5F, -3.5F, -6.0F, 7.0F, 7.0F, 12.0F, new CubeDeformation(1.5F)),
                PartPose.offset(0.0F, 12.5F, 0.0F));
        // A Huacaya's fluffier shell, on the same texture; and a Suri's locks, hung from the top of the back (see setupAnim).
        root.addOrReplaceChild("huacaya_fleece", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-3.5F, -3.5F, -6.0F, 7.0F, 7.0F, 12.0F, new CubeDeformation(2.1F)),
                PartPose.offset(0.0F, 12.5F, 0.0F));
        root.addOrReplaceChild("suri_locks", CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-3.5F, 0.0F, -6.0F, 7.0F, 7.0F, 12.0F, new CubeDeformation(1.4F)),
                PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(38, 0).addBox(-2.0F, -7.0F, -2.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offset(0.0F, 10.5F, -4.5F));
        neck.addOrReplaceChild("fleece", CubeListBuilder.create()
                        .texOffs(38, 12).addBox(-2.0F, -7.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(1.1F)),
                PartPose.ZERO);
        neck.addOrReplaceChild("huacaya_fleece", CubeListBuilder.create()
                        .texOffs(38, 12).addBox(-2.0F, -7.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(1.6F)),
                PartPose.ZERO);
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, the short blunt muzzle, and the topknot of fleece over the brow.
                        .texOffs(0, 38).addBox(-2.5F, -4.0F, -3.5F, 5.0F, 4.0F, 5.0F)
                        .texOffs(20, 38).addBox(-1.5F, -2.5F, -6.0F, 3.0F, 2.0F, 3.0F)
                        .texOffs(32, 38).addBox(-3.0F, -6.5F, -3.0F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.3F)),
                PartPose.offset(0.0F, -7.0F, 0.0F));
        head.addOrReplaceChild("huacaya_topknot", CubeListBuilder.create()
                        .texOffs(32, 38).addBox(-3.0F, -6.5F, -3.0F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.8F)),
                PartPose.ZERO);
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, -5.5F, 0.5F, 0.0F, 0.0F, -0.15F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(54, 0).mirror().addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, -5.5F, 0.5F, 0.0F, 0.0F, 0.15F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(54, 6).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 6.0F, 0.5F, 0.0F, 0.0F));
        leg(root, "right_hind_leg", -2.0F, 4.0F, false);
        leg(root, "left_hind_leg", 2.0F, 4.0F, true);
        leg(root, "right_front_leg", -2.0F, -4.0F, false);
        leg(root, "left_front_leg", 2.0F, -4.0F, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A slim leg with a tuft of fleece round its top (and a Huacaya's fluffier one). */
    private static void leg(PartDefinition root, String name, float x, float z, boolean mirror) {
        PartDefinition leg = root.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                        .texOffs(0, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offset(x, 16.0F, z));
        leg.addOrReplaceChild("fleece", CubeListBuilder.create().mirror(mirror)
                        .texOffs(12, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.6F)),
                PartPose.ZERO);
        leg.addOrReplaceChild("huacaya_fleece", CubeListBuilder.create().mirror(mirror)
                        .texOffs(12, 47).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.95F)),
                PartPose.ZERO);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AlpacaEntity alpaca, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // The long neck turns most of the way, and the head the rest; the head nods on its own.
        float yaw = netHeadYaw * Mth.DEG_TO_RAD;
        neck.yRot = yaw * 0.6F;
        head.yRot = yaw * 0.4F;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        neck.xRot = Mth.sin(ageInTicks * 0.03F) * 0.03F;
        float stride = limbSwing * 0.6662F;
        float swing = 1.2F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        tail.xRot = 0.5F + Mth.cos(stride) * 0.2F * limbSwingAmount;
        // Now and then an ear flicks.
        float flick = Mth.sin(ageInTicks * 0.9F) * Math.max(0.0F, Mth.sin(ageInTicks * 0.05F) - 0.9F) * 4.0F;
        rightEar.zRot = -0.15F + flick;
        leftEar.zRot = 0.15F - flick * 0.5F;
        boolean fleeced = !alpaca.isShorn() || young;
        AnimalBreed breed = Breeds.breed(alpaca);
        boolean huacaya = breed == AnimalBreed.HUACAYA;
        boolean suri = breed == AnimalBreed.SURI;
        fleece.visible = fleeced && !huacaya && !suri;
        huacayaFleece.visible = fleeced && huacaya;
        suriLocks.visible = fleeced && suri;
        suriLocks.yScale = SURI_DROP;
        neckFleece.visible = fleeced && !huacaya;
        neckHuacaya.visible = fleeced && huacaya;
        topknotHuacaya.visible = huacaya;
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.getChild("fleece").visible = fleeced && !huacaya && !suri;
            leg.getChild("huacaya_fleece").visible = fleeced && huacaya;
        }
    }
}
