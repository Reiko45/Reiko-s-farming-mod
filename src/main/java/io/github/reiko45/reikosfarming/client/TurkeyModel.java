package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.turkey.TurkeyEntity;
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
 * A turkey: a plump body on long legs, a thin bare neck, a small head with a red wattle under its chin and a snood hanging
 * over its beak, a tuft of beard on its breast, wings at its sides and a broad tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The tail is one flat fan (its texture cut out round
 * the feathers): folded and tipped back as it walks, and spread out upright behind it when it struts, when its body puffs
 * up, its head draws back and its wingtips drop. Poults are the same model drawn half size.
 */
public class TurkeyModel extends HierarchicalModel<TurkeyEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("turkey"), "main");

    private static final float BODY_Y = 15.5F;
    private static final float HEAD_Y = 13.0F;
    private static final float HEAD_Z = -4.0F;
    private static final float TAIL_Y = 12.5F;
    private static final float TAIL_Z = 4.5F;
    private static final float WING_Y = 12.5F;
    private static final float LEG_Y = 19.0F;
    private static final float LEG_Z = 1.0F;
    /** How far the tail tips back when it's folded (back and drooping over the rump), and when it's fanned. */
    private static final float TAIL_FOLDED = -1.95F;
    private static final float TAIL_FANNED = -0.2F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public TurkeyModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The neck, the head on top of it, the beak, the snood over the beak and the wattle under the chin.
                        .texOffs(36, 8).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                        .texOffs(36, 0).addBox(-1.5F, -9.0F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(50, 0).addBox(-0.5F, -8.0F, -3.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(54, 0).addBox(-0.5F, -8.5F, -3.6F, 1.0F, 3.0F, 0.0F)
                        .texOffs(56, 0).addBox(-0.5F, -6.5F, -2.0F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, HEAD_Y, HEAD_Z));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the beard hanging from the breast.
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -5.0F, 8.0F, 7.0F, 10.0F)
                        .texOffs(60, 0).addBox(-0.5F, -1.5F, -5.1F, 1.0F, 3.0F, 0.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(20, 18).addBox(-6.0F, -10.0F, -0.5F, 12.0F, 10.0F, 1.0F, new CubeDeformation(-0.01F)),
                PartPose.offsetAndRotation(0.0F, TAIL_Y, TAIL_Z, TAIL_FOLDED, 0.0F, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-1.0F, 0.0F, -4.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(-4.0F, WING_Y, 0.0F));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 17).mirror().addBox(0.0F, 0.0F, -4.0F, 1.0F, 5.0F, 8.0F),
                PartPose.offset(4.0F, WING_Y, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(44, 8).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(48, 8).addBox(-1.5F, 4.0F, -2.0F, 3.0F, 1.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(44, 8).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(48, 8).addBox(-1.5F, 4.0F, -2.0F, 3.0F, 1.0F, 3.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-2.0F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(2.0F, LEG_Y, LEG_Z));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(TurkeyEntity turkey, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link TurkeyRenderer#getBob}). */
    @Override
    public void setupAnim(TurkeyEntity turkey, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float fan = turkey.fanAmount(partialTick);

        // A stately walk: long steps, the head bobbing back and forth with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.z += Mth.sin(step * 2.0F) * 0.8F * limbSwingAmount;

        // Wings: folded, or flapping in the air; drooping with their tips down while it struts.
        rightWing.zRot = flap + fan * 0.12F;
        leftWing.zRot = -flap - fan * 0.12F;
        rightWing.y += fan * 1.0F;
        leftWing.y += fan * 1.0F;

        // The tail: folded and drooping as it walks, fanned out upright (and broader than its body) when it struts.
        tail.xRot = Mth.lerp(fan, TAIL_FOLDED, TAIL_FANNED);
        tail.xScale = Mth.lerp(fan, 0.45F, 1.3F);
        tail.yScale = Mth.lerp(fan, 0.7F, 1.2F);
        tail.y += fan * 0.5F;

        // Puffed up, with the head drawn back into its shoulders.
        float puff = 1.0F + fan * 0.12F;
        body.xScale = puff;
        body.yScale = puff;
        body.zScale = puff;
        head.z += fan * 1.5F;
        head.y += fan * 1.0F;
        head.xRot -= fan * 0.25F;
    }
}
