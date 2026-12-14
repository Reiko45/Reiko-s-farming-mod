package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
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
 * A carp or a trout: a body in two halves with the tail fin on the back half, a head, a fin along the back, one under the
 * tail and a little fin on each side. The carp is short, deep and broad; the trout long and slim.
 *
 * <p>The usual mob model space: -y up, the bottom at y 24, facing -z. The back half and the tail sweep from side to side
 * as it swims, faster when it's flopping on land, and the side fins paddle.
 */
public class FarmFishModel extends HierarchicalModel<FarmFishEntity> {
    public static final ModelLayerLocation CARP_LAYER = new ModelLayerLocation(ReikosFarming.id("carp"), "main");
    public static final ModelLayerLocation TROUT_LAYER = new ModelLayerLocation(ReikosFarming.id("trout"), "main");

    private final ModelPart root;
    private final ModelPart bodyBack;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public FarmFishModel(ModelPart root) {
        this.root = root;
        this.bodyBack = root.getChild("body_back");
        this.rightFin = root.getChild("right_fin");
        this.leftFin = root.getChild("left_fin");
    }

    /** The carp: a deep bronze body 3 wide and 6 tall, a blunt head, a long fin along its back. 64x32 texture. */
    public static LayerDefinition createCarpLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition front = root.addOrReplaceChild("body_front", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -3.0F, 0.0F, 3.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 21.0F, -3.0F));
        PartDefinition back = root.addOrReplaceChild("body_back", CubeListBuilder.create().texOffs(0, 11)
                .addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 21.0F, 2.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 0)
                .addBox(-1.0F, -2.5F, -3.0F, 2.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 21.0F, -3.0F));
        back.addOrReplaceChild("tail_fin", CubeListBuilder.create().texOffs(26, 0)
                .addBox(0.0F, -3.0F, 0.0F, 0.0F, 6.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 4.0F));
        front.addOrReplaceChild("back_fin", CubeListBuilder.create().texOffs(34, 0)
                .addBox(0.0F, -2.0F, 0.0F, 0.0F, 2.0F, 4.0F), PartPose.offset(0.0F, -3.0F, 1.0F));
        back.addOrReplaceChild("belly_fin", CubeListBuilder.create().texOffs(50, 0)
                .addBox(0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 2.0F, 0.0F));
        addSideFins(root, 1.5F, 23.0F);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** The trout: a slim olive body 2 wide and 4 tall, longer than the carp, with a smaller head. 64x32 texture. */
    public static LayerDefinition createTroutLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition front = root.addOrReplaceChild("body_front", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.0F, -2.0F, 0.0F, 2.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 22.0F, -3.0F));
        PartDefinition back = root.addOrReplaceChild("body_back", CubeListBuilder.create().texOffs(0, 10)
                .addBox(-1.0F, -1.5F, 0.0F, 2.0F, 3.0F, 5.0F), PartPose.offset(0.0F, 22.0F, 3.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(16, 0)
                .addBox(-1.0F, -1.5F, -3.0F, 2.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 22.0F, -3.0F));
        back.addOrReplaceChild("tail_fin", CubeListBuilder.create().texOffs(26, 0)
                .addBox(0.0F, -2.5F, 0.0F, 0.0F, 5.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        front.addOrReplaceChild("back_fin", CubeListBuilder.create().texOffs(34, 0)
                .addBox(0.0F, -2.0F, 0.0F, 0.0F, 2.0F, 3.0F), PartPose.offset(0.0F, -2.0F, 2.0F));
        back.addOrReplaceChild("belly_fin", CubeListBuilder.create().texOffs(50, 0)
                .addBox(0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 1.5F, 0.0F));
        addSideFins(root, 1.0F, 23.5F);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** A little fin on each side behind the head, angled down and out. */
    private static void addSideFins(PartDefinition root, float side, float y) {
        root.addOrReplaceChild("right_fin", CubeListBuilder.create().texOffs(42, 0)
                .addBox(-2.0F, 0.0F, 0.0F, 2.0F, 0.0F, 2.0F), PartPose.offsetAndRotation(-side, y, -2.0F, 0.0F, 0.0F, -Mth.PI / 4.0F));
        root.addOrReplaceChild("left_fin", CubeListBuilder.create().texOffs(42, 0)
                .addBox(0.0F, 0.0F, 0.0F, 2.0F, 0.0F, 2.0F), PartPose.offsetAndRotation(side, y, -2.0F, 0.0F, 0.0F, Mth.PI / 4.0F));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FarmFishEntity fish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float sweep = 1.0F;
        float speed = 1.0F;
        if (!fish.isInWater()) {
            sweep = 1.3F;
            speed = 1.7F;
        }
        bodyBack.yRot = -sweep * 0.3F * Mth.sin(speed * 0.6F * ageInTicks);
        float paddle = 0.25F * Mth.sin(0.4F * ageInTicks);
        rightFin.zRot = -Mth.PI / 4.0F - paddle;
        leftFin.zRot = Mth.PI / 4.0F + paddle;
    }
}
