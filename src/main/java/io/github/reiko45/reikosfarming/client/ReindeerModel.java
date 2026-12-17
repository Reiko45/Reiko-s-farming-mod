package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import io.github.reiko45.reikosfarming.reindeer.ReindeerSledEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A reindeer: a deep, sturdy body on longish legs with broad hooves, a thick neck carried forward with a long pale mane hanging
 * from the throat, a long head with a broad, furry muzzle, short rounded ears, a short white tail, and long sweeping antlers:
 * each main beam rises back from the crown and curves forward at the top into a little palm of tines, with a tine forward off
 * the middle and, on the right side only, the flat brow "shovel" reaching forward over the face. The antlers are drawn in velvet
 * or hard, and not at all when it has none. Hitched to a sled it wears a red collar and girth (with bells on the collar when the
 * sled has Sleigh Bells).
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Calves are this model drawn smaller, without antlers.
 */
public class ReindeerModel extends HierarchicalModel<ReindeerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("reindeer"), "main");

    /** How far the neck leans forward from upright, in radians. */
    private static final float NECK_TILT = 0.75F;
    /** How far the head hangs below level, in radians, before it looks anywhere. */
    private static final float HEAD_DROOP = 0.2F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart velvet;
    private final ModelPart hard;
    private final ModelPart collar;
    private final ModelPart bells;
    private final ModelPart girth;
    private final ModelPart tail;
    private final ModelPart udder;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public ReindeerModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.velvet = head.getChild("antlers_velvet");
        this.hard = head.getChild("antlers_hard");
        this.collar = neck.getChild("collar");
        this.bells = neck.getChild("bells");
        this.girth = root.getChild("girth");
        this.tail = root.getChild("tail");
        this.udder = root.getChild("udder");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, 4.0F, -9.0F, 9.0F, 9.0F, 18.0F),
                PartPose.ZERO);
        // The neck rises from the top of the chest and leans forward; the mane hangs from the throat in front of it.
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-3.0F, -9.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                        .texOffs(24, 27).addBox(-2.5F, -7.0F, -4.5F, 5.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, -7.0F, NECK_TILT, 0.0F, 0.0F));
        // The head, level again at the top of the neck: the skull, the long broad muzzle and the ears.
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 27).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 5.0F, 5.0F)
                        .texOffs(58, 27).addBox(-2.0F, -1.5F, -8.0F, 4.0F, 4.0F, 5.0F)
                        .texOffs(76, 27).addBox(-5.0F, -3.0F, -0.5F, 3.0F, 2.0F, 1.0F)
                        .texOffs(76, 27).mirror().addBox(2.0F, -3.0F, -0.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -8.5F, -0.5F, -NECK_TILT + HEAD_DROOP, 0.0F, 0.0F));
        antlers(head.addOrReplaceChild("antlers_velvet", CubeListBuilder.create(), PartPose.ZERO), 100, 0);
        antlers(head.addOrReplaceChild("antlers_hard", CubeListBuilder.create(), PartPose.ZERO), 100, 12);
        // The harness, worn in a sled's traces: a collar at the foot of the neck (bells on it, if the sled has Sleigh Bells) and a
        // girth round the chest behind the front legs.
        neck.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(34, 43).addBox(-3.5F, -1.5F, -3.5F, 7.0F, 2.0F, 7.0F),
                PartPose.ZERO);
        neck.addOrReplaceChild("bells", CubeListBuilder.create()
                        .texOffs(86, 43).addBox(-2.5F, 0.5F, -4.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(86, 43).addBox(-0.5F, 0.5F, -4.75F, 1.0F, 1.0F, 1.0F)
                        .texOffs(86, 43).addBox(1.5F, 0.5F, -4.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(86, 43).addBox(-4.25F, 0.5F, -2.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(86, 43).addBox(3.25F, 0.5F, -2.0F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("girth", CubeListBuilder.create()
                        .texOffs(62, 43).addBox(-5.0F, 3.5F, -5.5F, 10.0F, 10.0F, 2.0F),
                PartPose.ZERO);
        // A short, white tail over the white rump.
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(12, 43).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 4.5F, 9.0F, 0.35F, 0.0F, 0.0F));
        root.addOrReplaceChild("udder", CubeListBuilder.create()
                        .texOffs(22, 43).addBox(-1.5F, 13.0F, 2.5F, 3.0F, 2.0F, 3.0F),
                PartPose.ZERO);
        CubeListBuilder leg = CubeListBuilder.create().texOffs(0, 43).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(0, 43).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F);
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.75F, 13.0F, 6.5F));
        root.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.75F, 13.0F, 6.5F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.75F, 13.0F, -6.5F));
        root.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.75F, 13.0F, -6.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /**
     * A pair of antlers on {@code parent}, every piece cut from the plain patch of antler (velvet or bone) at ({@code u},
     * {@code v}). Each main beam rises up and back and out from the crown, then curves forward into a small palm of tines; a tine
     * reaches forward off the middle of each, and the right one has the flat brow shovel over the face.
     */
    private static void antlers(PartDefinition parent, int u, int v) {
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            // The beam sweeps up and well back from the crown, spreading out...
            PartDefinition beam = parent.addOrReplaceChild(name + "_beam", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F),
                    PartPose.offsetAndRotation(side * 1.5F, -2.5F, 0.5F, -1.0F, 0.0F, side * 0.5F));
            // ...then curves up and forward at the top into a small palm of tines.
            PartDefinition top = beam.addOrReplaceChild("top", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -7.5F, 0.0F, 1.55F, 0.0F, -side * 0.15F));
            top.addOrReplaceChild("tine_up", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, -0.6F, 0.0F, side * 0.45F));
            top.addOrReplaceChild("tine_in", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, 0.4F, 0.0F, -side * 0.6F));
            top.addOrReplaceChild("tine_back", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.5F, 0.0F, -1.3F, 0.0F, side * 0.25F));
            // A tine reaching forward off the middle of the beam.
            beam.addOrReplaceChild("bez", CubeListBuilder.create()
                            .texOffs(u, v).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, 1.6F, 0.0F, side * 0.1F));
            if (side < 0) {
                // The shovel: a flat, upright plate reaching forward and down from the foot of the beam, out over the face.
                beam.addOrReplaceChild("shovel", CubeListBuilder.create()
                                .texOffs(u, v).addBox(-0.5F, -2.5F, -5.0F, 1.0F, 3.0F, 5.0F),
                        PartPose.offsetAndRotation(0.5F, -1.0F, 0.0F, 1.25F, -0.15F, 0.45F));
            }
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ReindeerEntity reindeer, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        ReindeerSledEntity sled = reindeer.sled();
        if (sled != null) {
            // A rider's legs don't move; a reindeer's in the traces keep pace with the sled (see ReindeerEntity#rideTick).
            float partialTick = Mth.frac(ageInTicks);
            limbSwing = reindeer.walkAnimation.position(partialTick);
            limbSwingAmount = Math.min(1.0F, reindeer.walkAnimation.speed(partialTick));
        }
        // It turns its head with its neck, mostly, and nods it.
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.xRot = -NECK_TILT + HEAD_DROOP + headPitch * Mth.DEG_TO_RAD * 0.6F;
        float stride = limbSwing * 0.6662F;
        float swing = 1.2F * limbSwingAmount;
        rightHindLeg.xRot = Mth.cos(stride) * swing;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * swing;
        leftFrontLeg.xRot = Mth.cos(stride) * swing;
        // At a trot the head bobs a little; the tail flicks now and then.
        neck.xRot = NECK_TILT + Mth.sin(stride * 2.0F) * 0.05F * limbSwingAmount;
        tail.xRot = 0.35F + Math.max(0.0F, Mth.sin(ageInTicks * 0.09F)) * 0.25F;
        ReindeerEntity.Antlers antlers = young ? ReindeerEntity.Antlers.NONE : reindeer.getAntlers();
        velvet.visible = antlers == ReindeerEntity.Antlers.VELVET;
        hard.visible = antlers == ReindeerEntity.Antlers.HARD;
        udder.visible = !young;
        boolean hitched = sled != null;
        collar.visible = hitched;
        girth.visible = hitched;
        bells.visible = hitched && sled.hasBells();
    }
}
