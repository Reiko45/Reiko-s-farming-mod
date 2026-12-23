package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.swan.CallDucks;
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
 * A duck: a long, low body with a tail that turns up at the back (curled feathers on it, on a drake), a short neck, a round head with
 * a broad flat bill, wings folded along its sides that open when it flaps ({@link BirdWings}), and short legs with webbed feet. A
 * Muscovy has a bare red face: what a duck hasn't got is left clear in its texture.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. It waddles (the body rocks from side to side as it
 * walks), flaps when it's in the air, and dips its head right down to peck the bugs off a crop. Ducklings are the same
 * model drawn half size, with bigger heads. A call duck has a big round head, a short stubby bill and a short, compact body, and
 * throws its head up when it calls the alarm. An Indian Runner stands up tall, like a bottle on legs.
 */
public class DuckModel extends HierarchicalModel<DuckEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("duck"), "main");

    private static final float BODY_Y = 18.5F;
    /** How far an Indian Runner's body tips back to stand tall, in radians, and how much longer its neck is, in pixels. */
    private static final float RUNNER_STANCE = 0.85F;
    private static final float RUNNER_NECK = 2.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart neck;
    private final ModelPart bill;
    private final ModelPart body;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public DuckModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.neck = head.getChild("neck");
        this.bill = head.getChild("bill");
        this.body = root.getChild("body");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.0F, 6.0F, 5.0F, 8.0F)
                        .texOffs(28, 0).addBox(-2.5F, -3.0F, -3.5F, 5.0F, 0.5F, 7.5F)
                        .texOffs(50, 13).addBox(-2.5F, -2.375F, -5.125F, 5.0F, 4.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(49, 21).addBox(-2.0F, -1.375F, -5.625F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(0, 13).addBox(-2.5F, 2.125F, -3.75F, 5.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(8, 21).addBox(-2.5F, -2.375F, 3.625F, 5.0F, 4.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 18.5F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(13, 27).addBox(-2.0F, -0.75F, -0.375F, 4.0F, 1.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(36, 35).addBox(-1.75F, -0.5F, 1.25F, 3.5F, 0.5F, 1.5F)
                        .texOffs(55, 35).addBox(-1.0F, -0.35F, 2.5F, 2.0F, 0.5F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -1.75F, 4.5F, 0.38F, 0.0F, 0.0F));
        // A drake's curled tail feathers.
        tail.addOrReplaceChild("curl", CubeListBuilder.create()
                        .texOffs(59, 27).addBox(-0.5F, -1.0F, -0.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(59, 29).addBox(-0.5F, -1.625F, -1.125F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -0.75F, 1.75F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 13).addBox(-2.0F, -6.5F, -2.5F, 4.0F, 3.5F, 4.0F)
                        .texOffs(25, 27).addBox(-1.5F, -7.0F, -2.0F, 3.0F, 0.5F, 3.0F)
                        .texOffs(37, 27).addBox(-1.5F, -3.25F, -2.0F, 3.0F, 0.5F, 3.0F),
                PartPose.offset(0.0F, 16.5F, -3.0F));
        head.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(40, 13).addBox(-1.25F, -4.0F, -1.25F, 2.5F, 4.5F, 2.5F)
                        .texOffs(48, 8).addBox(-1.75F, -1.0F, -1.5F, 3.5F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 0.25F, -0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(55, 31).addBox(-1.0F, -1.0F, -1.25F, 2.0F, 1.5F, 1.5F)
                        .texOffs(38, 31).addBox(-1.25F, -0.375F, -3.0F, 2.5F, 1.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(49, 27).addBox(-1.0F, 0.4F, -2.875F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -4.25F, -2.25F, 0.06F, 0.0F, 0.0F));
        // A Muscovy's bare red face.
        head.addOrReplaceChild("caruncle", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-2.25F, -4.875F, -2.875F, 4.5F, 1.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(47, 31).addBox(-1.25F, -5.875F, -3.375F, 2.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.ZERO);
        head.addOrReplaceChild("nape", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-1.5F, -6.0F, 1.125F, 3.0F, 2.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(53, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 4.0F, 3.5F)
                            .texOffs(0, 21).addBox(left ? -0.1F : -0.9F, 0.25F, 3.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(21, 21).addBox(left ? -0.225F : -0.775F, 0.5F, 5.0F, 1.0F, 1.5F, 3.0F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, 16.25F, -3.25F, -0.05F, -0.03F * out, -0.05F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 35).addBox(left ? 0.0F : -5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.5F, new CubeDeformation(0.04F))
                            .texOffs(23, 31).addBox(left ? 0.0F : -5.0F, -0.25F, 1.0F, 5.0F, 0.5F, 2.5F)
                            .texOffs(28, 8).addBox(left ? 0.0F : -5.0F, 0.0F, 0.0F, 5.0F, 0.0F, 5.0F),
                    PartPose.offset(2.75F * out, 16.5F, -2.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 35).addBox(left ? -0.1F : -3.4F, -0.5F, -0.25F, 3.5F, 1.0F, 1.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F))
                            .texOffs(29, 21).addBox(left ? 0.0F : -6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 4.0F),
                    PartPose.offset(5.0F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(8, 31).addBox(-1.0F, -0.75F, -1.0F, 2.0F, 1.5F, 2.0F, new CubeDeformation(-0.125F, 0.0F, -0.125F))
                            .texOffs(59, 21).addBox(-0.5F, 0.275F, -0.5F, 1.0F, 2.5F, 1.0F, new CubeDeformation(-0.125F, -0.225F, -0.125F))
                            .texOffs(25, 35).addBox(-1.5F, 2.7F, -2.25F, 3.0F, 0.0F, 2.5F, new CubeDeformation(-0.125F, 0.0F, 0.0F)),
                    PartPose.offset(1.5F * out, 21.0F, 1.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 35).addBox(-0.25F, 0.0F, -2.2525F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.0475F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 31).addBox(-0.25F, 0.0F, -2.57F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.04F, 0.04F, -0.19F)),
                    PartPose.offset(0.0F, 2.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 35).addBox(-0.25F, 0.0F, -2.2525F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.08F, 0.08F, 0.0325F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(61, 8).addBox(-0.25F, 0.0F, -0.875F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.0F, 2.4F, 0.2F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(DuckEntity duck, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(DuckEntity duck, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A waddle: the legs step and the body rocks from side to side with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.4F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.4F * limbSwingAmount;
        body.zRot = Mth.sin(step) * 0.12F * limbSwingAmount;

        // Wings: folded, or flapping in the air.
        wings.flap(Mth.lerp(partialTick, duck.oFlapSpeed, duck.flapSpeed), Mth.lerp(partialTick, duck.oFlap, duck.flap));
        wings.rock(BODY_Y, body.zRot);

        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        if (duck.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.25F;
        } else if (Breeds.is(duck, AnimalBreed.INDIAN_RUNNER)) {
            standTall(1.0F - duck.peckAmount(partialTick));
        } else if (CallDucks.isCallDuck(duck)) {
            // A big round head on a short body, and a stubby little bill.
            head.xScale = head.yScale = head.zScale = 1.3F;
            head.y += 0.6F;
            head.z += 0.8F;
            bill.zScale = 0.55F;
            body.zScale = 0.82F;
            wings.shorten(0.82F);
        }
        float call = duck.callAmount(partialTick);
        if (call > 0.0F) {
            // Head thrown up and back, calling.
            head.xRot -= call * 0.8F;
        }
        float peck = duck.peckAmount(partialTick);
        if (peck > 0.0F) {
            // Bill right down to the crop, and back up.
            head.xRot = peck * 1.25F;
            head.z -= peck * 1.0F;
        }
        if (duck.isInWater()) {
            // Paddling: the feet kick slowly under the water whether or not it's going anywhere.
            rightLeg.xRot = Mth.cos(duck.tickCount * 0.3F) * 0.6F;
            leftLeg.xRot = -rightLeg.xRot;
        }
    }

    /**
     * An Indian Runner's: its slim body tipped up over legs set well back, and a long neck; {@code tall} from 1, standing, to 0, bent
     * down level.
     */
    private void standTall(float tall) {
        float stance = -RUNNER_STANCE * tall;
        float raised = 1.5F * tall;
        float longer = RUNNER_NECK * tall;
        body.xScale = 0.85F;
        body.xRot = stance;
        body.y -= raised;
        ModelPoses.tilt(head, BODY_Y, 0.0F, stance);
        head.xRot -= stance;
        head.y -= raised + longer;
        neck.yScale = (4.0F + longer) / 4.0F;
        neck.y += longer;
        wings.tilt(BODY_Y, 0.0F, stance);
        wings.move(-0.4F, -raised, 0.0F);
    }
}
