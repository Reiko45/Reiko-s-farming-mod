package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dune.OryxEntity;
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
 * An oryx: a deep-chested antelope with a painted face, a tufted tail and a yard of ringed horn on its head, straight or swept back by its kind.
 * It paces along with its head nodding; grazes; paws at the ground where there's water under it; lies down with its legs folded under it in
 * the heat of the day; and lowers its horns at whatever thinks it's dinner. Texture 128x128.
 */
public class OryxModel extends HierarchicalModel<OryxEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("oryx"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.74F;

    private final JointedLeg[] legs;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart rightScimitarHorn;
    private final ModelPart leftScimitarHorn;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailTuft;

    public OryxModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.rightScimitarHorn = head.getChild("right_scimitar_horn");
        this.leftScimitarHorn = head.getChild("left_scimitar_horn");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailTuft = tail.getChild("tail_tuft");
        this.legs = new JointedLeg[] {ModelPoses.leg(root, "right_front_leg", "right_front_shin", "right_front_hoof", false),
                ModelPoses.leg(root, "left_front_leg", "left_front_shin", "left_front_hoof", false),
                ModelPoses.leg(root, "right_hind_leg", "right_hind_shin", "right_hind_hoof", true),
                ModelPoses.leg(root, "left_hind_leg", "left_hind_shin", "left_hind_hoof", true)};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -5.5F, -10.3F, 9.0F, 11.0F, 22.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(62, 0).addBox(-5.0F, -6.8F, -10.9F, 10.0F, 13.0F, 9.0F, new CubeDeformation(-0.1F, -0.4F, -0.3F))
                        .texOffs(0, 33).addBox(-5.0F, -6.2F, 4.3F, 10.0F, 12.0F, 8.0F, new CubeDeformation(-0.065F, -0.265F, -0.265F)),
                PartPose.offset(0.0F, 3.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(36, 33).addBox(-2.5F, -8.9F, -3.2F, 5.0F, 11.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(74, 33).addBox(-3.0F, -2.6F, -3.9F, 6.0F, 5.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -9.4F, 0.72F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 53).addBox(-2.5F, -6.0F, -5.0F, 5.0F, 6.0F, 6.0F)
                        .texOffs(62, 22).addBox(-2.0F, -5.2F, -10.5F, 4.0F, 5.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -9.0F, -0.4F, -0.02F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(80, 53).addBox(-1.5F, -6.0F, -0.5F, 3.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(2.4F * out, -4.6F, 0.6F, 0.1F, -0.5F * out, 1.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Straight as a pair of rapiers; an Arabian oryx's and a gemsbok's.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 22).addBox(-1.0F, -7.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.25F, -0.1F, -0.25F)),
                    PartPose.offsetAndRotation(1.3F * out, -5.2F, -1.0F, -1.12F, 0.0F, 0.1F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 22).addBox(-1.0F, -7.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, -0.05F, 0.0F, 0.0F));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 0).addBox(-0.5F, -5.8F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, -0.05F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // And a scimitar-horned oryx's, swept back over its shoulders.
            PartDefinition scimitarHorn = head.addOrReplaceChild(side + "scimitar_horn", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 22).addBox(-1.0F, -7.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.18F, -0.03F, -0.18F)),
                    PartPose.offsetAndRotation(1.3F * out, -5.2F, -1.0F, -0.7F, 0.0F, 0.1F * out));
            PartDefinition scimitarHornMiddle = scimitarHorn.addOrReplaceChild(side + "scimitar_horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 22).addBox(-1.0F, -7.7F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.4F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, -0.42F, 0.0F, 0.0F));
            scimitarHornMiddle.addOrReplaceChild(side + "scimitar_horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 7).addBox(-0.5F, -5.8F, -0.5F, 1.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, -0.46F, 0.0F, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(34, 53).addBox(-1.5F, -0.7F, -5.6F, 3.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -0.6F, -4.2F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(114, 22).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, 11.4F, 0.16F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_tuft", CubeListBuilder.create()
                        .texOffs(22, 53).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 7.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(58, 33).addBox(-2.0F, -2.3F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                    PartPose.offset(2.8F * out, 7.0F, -7.6F));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 33).addBox(-1.5F, -0.7F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                    PartPose.offset(0.0F, 7.2F, 0.2F));
            frontShin.addOrReplaceChild(side + "front_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 53).addBox(-1.5F, -0.7F, -2.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offset(0.0F, 7.8F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 0).addBox(-2.0F, -4.3F, -3.6F, 4.0F, 13.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(2.8F * out, 6.3022F, 8.0F, -0.12F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(102, 33).addBox(-1.5F, -1.8F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 8.2F, 1.5F, 0.3F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_hoof", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 53).addBox(-1.5F, -0.7F, -2.3F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 7.6F, 0.0F, -0.18F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(OryxEntity oryx, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - oryx.tickCount;
        float age = ageInTicks + oryx.getId() * 31.0F;
        boolean swept = oryx.getCoat().equals("scimitar");
        rightHorn.visible = !swept;
        leftHorn.visible = !swept;
        rightScimitarHorn.visible = swept;
        leftScimitarHorn.visible = swept;
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        // A calf's horns are only stumps yet.
        float horns = young ? 0.3F : 1.0F;
        for (ModelPart horn : new ModelPart[] {rightHorn, leftHorn, rightScimitarHorn, leftScimitarHorn}) {
            horn.yScale = horns;
        }

        float lying = oryx.getLying(partial);
        float up = 1.0F - lying;
        float grazing = oryx.getHeadDown(partial) * up;
        float warning = oryx.getWarning(partial) * up;
        float blow = oryx.getBlow(partial) * up;
        float pawing = oryx.getPawing(partial) * up * (1.0F - warning);
        float moving = Math.min(1.0F, limbSwingAmount) * up;
        float pace = limbSwing * 0.85F;

        body.y += 13.6F * lying - Math.abs(Mth.sin(pace)) * 0.5F * moving + 0.6F * warning;
        body.xRot = 0.06F * warning - 0.05F * blow;
        // Its neck: down to graze, stretched out low to show its horns, and thrown up as it hooks at something with them.
        float neckPitch = 0.72F + Mth.sin(pace * 2.0F) * 0.05F * moving + 0.12F * moving + 1.5F * grazing + 0.75F * warning + 0.45F * pawing - 0.95F * blow
                - 0.12F * lying + Mth.sin(age * 0.05F) * 0.02F;
        neck.xRot = neckPitch;
        neck.y += 1.5F * grazing + 1.0F * warning;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F * (1.0F - grazing);
        float look = (1.0F - grazing) * (1.0F - warning);
        // Chin on its chest, so the horns point at them.
        float pitch = 0.7F + headPitch * Mth.DEG_TO_RAD * 0.6F * look + 0.85F * grazing + 1.35F * warning - 0.9F * blow + 0.3F * pawing;
        ModelPoses.face(head, body.xRot + neckPitch, netHeadYaw * Mth.DEG_TO_RAD * 0.5F * look, pitch);
        jaw.xRot = Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.13F * Math.max(grazing, lying * Math.max(0.0F, Mth.sin(age * 0.013F)));

        rightEar.yRot += Mth.sin(age * 0.055F) * 0.25F;
        leftEar.yRot += Mth.sin(age * 0.047F + 2.0F) * 0.25F;
        rightEar.zRot -= 0.35F * warning;
        leftEar.zRot += 0.35F * warning;
        float swish = Math.max(0.0F, Mth.sin(age * 0.04F));
        tail.zRot = Mth.sin(age * 0.3F) * 0.45F * swish;
        tail.xRot += 0.25F * moving + 0.35F * lying;
        tailTuft.zRot = Mth.sin(age * 0.3F - 0.9F) * 0.55F * swish;

        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            // The legs of opposite corners go together.
            float swing = pace + (i == 0 || i == 3 ? 0.0F : Mth.PI);
            float ahead = front && i == 0 && pawing > 0.0F ? (1.5F + Mth.sin(age * 0.45F) * 3.0F) * pawing : front ? 0.8F * warning : -0.6F * warning;
            float lift = front && i == 0 ? Math.max(0.0F, Mth.cos(age * 0.45F)) * 3.0F * pawing : 0.0F;
            JointedLeg leg = legs[i];
            leg.stand(0.6F * warning, ahead + Mth.sin(swing) * 5.2F * moving, lift + Math.max(0.0F, Mth.cos(swing)) * 2.6F * moving);
            if (lying > 0.0F) {
                leg.upper().y += (front ? 13.4F : 13.0F) * lying;
                leg.upper().z += (front ? -1.6F : -0.8F) * lying;
                leg.stretch(lying, front ? -1.5F : -1.35F, front ? 2.9F : 2.7F, front ? 0.2F : 0.1F);
            }
        }
    }
}
