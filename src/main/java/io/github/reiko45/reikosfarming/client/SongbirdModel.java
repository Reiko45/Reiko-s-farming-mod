package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A songbird, shared by the robin, the cardinal and the blue jay (their textures tell them apart): a plump little body, a round
 * head with a short beak whose lower half opens when it sings, a crest that only the cardinal and the jay raise, short rounded
 * wings (folded over its back, or spread: see {@link BirdWings}), a square tail and thin legs.
 *
 * <p>Perched, it sits a little upright with its wings folded over its back and its tail dipped. Pecking, it tips forward and
 * dips its head; a robin tugging a worm leans back with its head up. Asleep at night it sits low and fluffed up, its head drawn
 * in. In flight its body lies level and its wings beat out to the sides.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The flat feathers have different colours on each face, so it's drawn
 * with a culled render type.
 */
public class SongbirdModel extends HierarchicalModel<SongbirdEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("songbird"), "main");

    /** How far a perched bird's body tips up from level, in radians. */
    private static final float PERCH_TILT = 0.35F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart crest;
    private final BirdWings wings;
    private final ModelPart tail;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public SongbirdModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.jaw = head.getChild("jaw");
        this.crest = head.getChild("crest");
        this.wings = new BirdWings(body, root);
        this.tail = root.getChild("tail");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.5F, -2.375F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 8).addBox(-1.25F, -1.875F, -1.75F, 2.5F, 0.5F, 4.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 17).addBox(-1.25F, -1.25F, -2.875F, 2.5F, 2.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(13, 8).addBox(-1.25F, 1.25F, -1.75F, 2.5F, 0.5F, 3.5F)
                        .texOffs(21, 17).addBox(-1.0F, -1.25F, 2.125F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 20.5F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(27, 0).addBox(left ? 0.0F : -0.5F, -0.125F, 0.0F, 0.5F, 2.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(25, 8).addBox(left ? -0.1F : -0.4F, 0.25F, 1.5F, 0.5F, 2.0F, 2.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(7, 17).addBox(left ? -0.225F : -0.275F, 0.5F, 2.375F, 0.5F, 1.0F, 2.5F, new CubeDeformation(-0.225F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(1.45F * out, -1.35F, -1.75F, -0.1F, -0.04F * out, -0.06F * out));
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(16, 0).addBox(-1.25F, -2.5F, -1.75F, 2.5F, 2.5F, 3.0F, new CubeDeformation(0.04F))
                        .texOffs(0, 24).addBox(-1.0F, -2.875F, -1.25F, 2.0F, 0.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(13, 17).addBox(-1.0F, -0.375F, -1.25F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offset(0.0F, 19.5F, -2.5F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(24, 6).addBox(-0.5F, -0.05F, -1.125F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.0F, -0.05F, -0.125F)),
                PartPose.offset(0.0F, -0.85F, -1.6F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(27, 17).addBox(-0.5F, -0.5F, -1.175F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.075F))
                        .texOffs(14, 24).addBox(-0.75F, -0.975F, -0.75F, 1.5F, 1.0F, 1.0F, new CubeDeformation(-0.11F, -0.085F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -0.85F, -1.6F, 0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(20, 13).addBox(-0.75F, -0.75F, -0.875F, 1.5F, 1.0F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 21).addBox(-0.5F, -1.5F, -0.25F, 1.0F, 1.0F, 2.0F)
                        .texOffs(28, 13).addBox(-0.25F, -2.25F, 0.5F, 0.5F, 1.0F, 1.5F),
                PartPose.offsetAndRotation(0.0F, -2.3F, -0.3F, 0.1F, 0.0F, 0.0F));
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(8, 24).addBox(-0.75F, -0.475F, -0.625F, 1.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(0, 13).addBox(-1.0F, -0.225F, 0.5F, 2.0F, 0.5F, 3.5F, new CubeDeformation(0.0F, -0.075F, 0.0F)),
                PartPose.offset(0.0F, 19.9F, 2.3F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(11, 13).addBox(left ? -0.125F : -0.875F, -0.175F, -0.125F, 1.0F, 0.5F, 3.5F, new CubeDeformation(-0.125F)),
                    PartPose.offsetAndRotation(0.5F * out, 0.0F, 0.5F, 0.0F, 0.1F * out, -0.05F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 6).addBox(left ? 0.0F : -2.5F, -0.25F, -0.5F, 2.5F, 0.5F, 1.5F)
                            .texOffs(0, 27).addBox(left ? 0.0F : -2.5F, -0.25F, 1.0F, 2.5F, 0.5F, 1.0F)
                            .texOffs(18, 21).addBox(left ? 0.0F : -2.5F, 0.0F, 0.0F, 2.5F, 0.0F, 2.5F),
                    PartPose.offset(1.35F * out, 19.4F, -1.0F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(7, 27).addBox(left ? -0.0375F : -1.9625F, -0.25F, -0.25F, 2.0F, 0.5F, 1.0F, new CubeDeformation(-0.0375F, -0.1F, 0.0F))
                            .texOffs(6, 21).addBox(left ? 0.0F : -3.5F, 0.0F, 0.0F, 3.5F, 0.0F, 2.5F),
                    PartPose.offset(2.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 21).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(29, 6).addBox(-0.25F, 0.15F, -0.25F, 0.5F, 1.5F, 0.5F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offset(0.8F * out, 22.0F, 0.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(19, 24).addBox(-0.25F, 0.0F, -1.1F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 24).addBox(-0.25F, 0.0F, -1.15F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.04F, 0.04F, -0.11F)),
                    PartPose.offset(0.0F, 1.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(27, 24).addBox(-0.25F, 0.0F, -1.075F, 0.5F, 0.5F, 1.5F, new CubeDeformation(0.08F, 0.08F, -0.145F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(27, 5).addBox(-0.25F, 0.0F, -0.475F, 0.5F, 0.5F, 0.5F, new CubeDeformation(0.08F, 0.08F, 0.055F)),
                    PartPose.offsetAndRotation(0.0F, 1.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SongbirdEntity bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(SongbirdEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // (Resetting the pose leaves visibility alone, and the model is shared by all three birds.)
        rightLeg.visible = true;
        leftLeg.visible = true;
        crest.visible = bird.species() != SongbirdEntity.Species.ROBIN;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        jaw.xRot = bird.singAmount(partialTick) * 0.7F;
        if (bird.isFlying()) {
            // Level in the air: wings out to the sides, beating; legs tucked away; the tail spread a little.
            wings.flap(1.0F, Mth.lerp(partialTick, bird.oFlap, bird.flap));
            tail.xRot = -0.05F;
            tail.xScale = 1.3F;
            rightLeg.visible = false;
            leftLeg.visible = false;
            return;
        }
        wings.fold();
        // Perched: sitting a little upright, its wings folded over its back with their tips over the tail, its tail dipped.
        float tilt = PERCH_TILT;
        float peck = bird.peckAmount(partialTick);
        float tug = bird.tugAmount(partialTick);
        tilt -= peck * 0.6F;
        tilt += tug * 0.35F;
        body.xRot = -tilt;
        head.y = 19.0F + peck * 1.6F - tug * 0.3F;
        head.z = -2.3F - peck * 0.6F + tug * 0.4F;
        head.xRot += peck * 0.9F - tug * 0.5F;
        ModelPoses.tilt(tail, body.y, body.z, -tilt);
        tail.xRot += 0.15F;
        rightLeg.y = 21.9F;
        leftLeg.y = 21.9F;
        if (bird.isResting()) {
            // Asleep on its roost: sat down low over its feet, fluffed out, head drawn in and the beak tucked down.
            body.y = 21.2F;
            body.xScale = 1.15F;
            body.yScale = 1.1F;
            head.y = 20.3F;
            head.z = -1.9F;
            head.xRot = 0.35F;
            head.yRot *= 0.2F;
            tail.y = 21.3F;
            rightLeg.visible = false;
            leftLeg.visible = false;
        }
    }
}
