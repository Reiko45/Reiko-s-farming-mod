package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.downunder.EchidnaEntity;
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
 * An echidna: a dome of long yellow and black spines on four short legs, with a beak like a pencil out in front and feet that point the
 * wrong way behind. It waddles, pushes its beak into the ground after ants, and when it's frightened tucks everything in and is only
 * spines. Texture 128x64.
 */
public class EchidnaModel extends HierarchicalModel<EchidnaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("echidna"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.42F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart coat;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public EchidnaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.coat = body.getChild("coat");
        this.head = body.getChild("head");
        this.tongue = head.getChild("beak").getChild("tongue");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A low dome of a body.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 23).addBox(-6.0F, -3.0F, -6.4F, 12.0F, 7.0F, 13.0F, new CubeDeformation(-0.4F))
                        .texOffs(0, 0).addBox(-4.5F, -4.6F, -6.9F, 9.0F, 9.0F, 14.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                        .texOffs(46, 0).addBox(-3.5F, -3.4F, -8.1F, 7.0F, 7.0F, 16.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F))
                        .texOffs(92, 0).addBox(-3.0F, -5.0F, -4.8F, 6.0F, 1.0F, 10.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 17.8F, 0.0F));
        // Its spines, each one a box of its own, lying back over the fur.
        PartDefinition coat = body.addOrReplaceChild("coat", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        coat.addOrReplaceChild("spine0", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-3.73F, -0.06F, -7.0F, 0.089F, -0.753F, 0.0F));
        coat.addOrReplaceChild("spine1", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.14F, -1.57F, -7.0F, 0.453F, -0.823F, 0.0F));
        coat.addOrReplaceChild("spine2", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.97F, -2.63F, -7.0F, 0.815F, -0.709F, 0.0F));
        coat.addOrReplaceChild("spine3", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-0.71F, -3.09F, -7.0F, 0.955F, -0.275F, 0.0F));
        coat.addOrReplaceChild("spine4", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.92F, -3.05F, -7.0F, 0.997F, 0.4F, 0.0F));
        coat.addOrReplaceChild("spine5", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.19F, -2.5F, -7.0F, 0.712F, 0.664F, 0.0F));
        coat.addOrReplaceChild("spine6", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.3F, -1.32F, -7.0F, 0.409F, 0.906F, 0.0F));
        coat.addOrReplaceChild("spine7", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(3.75F, 0.05F, -7.0F, 0.078F, 0.919F, 0.0F));
        coat.addOrReplaceChild("spine8", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-4.54F, 0.59F, -5.4F, -0.029F, -0.715F, 0.0F));
        coat.addOrReplaceChild("spine9", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-4.28F, -1.04F, -5.4F, 0.224F, -0.696F, 0.0F));
        coat.addOrReplaceChild("spine10", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.33F, -2.53F, -5.4F, 0.5F, -0.628F, 0.0F));
        coat.addOrReplaceChild("spine11", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.67F, -3.6F, -5.4F, 0.831F, -0.446F, 0.0F));
        coat.addOrReplaceChild("spine12", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-0.23F, -3.89F, -5.4F, 0.797F, -0.053F, 0.0F));
        coat.addOrReplaceChild("spine13", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(1.73F, -3.58F, -5.4F, 0.745F, 0.387F, 0.0F));
        coat.addOrReplaceChild("spine14", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.12F, -2.72F, -5.4F, 0.484F, 0.52F, 0.0F));
        coat.addOrReplaceChild("spine15", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.3F, -0.99F, -5.4F, 0.236F, 0.783F, 0.0F));
        coat.addOrReplaceChild("spine16", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.55F, 0.49F, -5.4F, -0.013F, 0.646F, 0.0F));
        coat.addOrReplaceChild("spine17", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.03F, -0.07F, -3.8F, 0.051F, -0.54F, 0.0F));
        coat.addOrReplaceChild("spine18", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-4.31F, -2.09F, -3.8F, 0.336F, -0.609F, 0.0F));
        coat.addOrReplaceChild("spine19", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.12F, -3.35F, -3.8F, 0.484F, -0.426F, 0.0F));
        coat.addOrReplaceChild("spine20", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.29F, -4.22F, -3.8F, 0.663F, -0.207F, 0.0F));
        coat.addOrReplaceChild("spine21", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.85F, -4.31F, -3.8F, 0.721F, 0.15F, 0.0F));
        coat.addOrReplaceChild("spine22", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.92F, -3.5F, -3.8F, 0.607F, 0.514F, 0.0F));
        coat.addOrReplaceChild("spine23", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(4.44F, -1.88F, -3.8F, 0.36F, 0.764F, 0.0F));
        coat.addOrReplaceChild("spine24", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.02F, -0.17F, -3.8F, 0.079F, 0.723F, 0.0F));
        coat.addOrReplaceChild("spine25", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.34F, 0.72F, -2.2F, -0.032F, -0.525F, 0.0F));
        coat.addOrReplaceChild("spine26", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.12F, -1.09F, -2.2F, 0.138F, -0.467F, 0.0F));
        coat.addOrReplaceChild("spine27", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-4.01F, -2.96F, -2.2F, 0.372F, -0.456F, 0.0F));
        coat.addOrReplaceChild("spine28", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-2.38F, -4.13F, -2.2F, 0.519F, -0.288F, 0.0F));
        coat.addOrReplaceChild("spine29", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.23F, -4.66F, -2.2F, 0.844F, 0.049F, 0.0F));
        coat.addOrReplaceChild("spine30", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.03F, -4.28F, -2.2F, 0.613F, 0.292F, 0.0F));
        coat.addOrReplaceChild("spine31", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.87F, -3.09F, -2.2F, 0.433F, 0.506F, 0.0F));
        coat.addOrReplaceChild("spine32", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.99F, -1.43F, -2.2F, 0.198F, 0.545F, 0.0F));
        coat.addOrReplaceChild("spine33", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.35F, 0.68F, -2.2F, -0.03F, 0.569F, 0.0F));
        coat.addOrReplaceChild("spine34", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.43F, -0.33F, -0.6F, 0.065F, -0.476F, 0.0F));
        coat.addOrReplaceChild("spine35", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-4.77F, -2.17F, -0.6F, 0.227F, -0.417F, 0.0F));
        coat.addOrReplaceChild("spine36", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.29F, -3.76F, -0.6F, 0.419F, -0.339F, 0.0F));
        coat.addOrReplaceChild("spine37", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.11F, -4.68F, -0.6F, 0.636F, -0.153F, 0.0F));
        coat.addOrReplaceChild("spine38", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(1.21F, -4.66F, -0.6F, 0.674F, 0.181F, 0.0F));
        coat.addOrReplaceChild("spine39", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.29F, -3.75F, -0.6F, 0.526F, 0.45F, 0.0F));
        coat.addOrReplaceChild("spine40", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(4.64F, -2.37F, -0.6F, 0.28F, 0.473F, 0.0F));
        coat.addOrReplaceChild("spine41", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.42F, -0.43F, -0.6F, 0.075F, 0.485F, 0.0F));
        coat.addOrReplaceChild("spine42", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.47F, 0.41F, 1.0F, -0.001F, -0.503F, 0.0F));
        coat.addOrReplaceChild("spine43", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.19F, -1.23F, 1.0F, 0.118F, -0.365F, 0.0F));
        coat.addOrReplaceChild("spine44", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.88F, -3.25F, 1.0F, 0.378F, -0.411F, 0.0F));
        coat.addOrReplaceChild("spine45", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-2.03F, -4.4F, 1.0F, 0.559F, -0.252F, 0.0F));
        coat.addOrReplaceChild("spine46", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-0.18F, -4.77F, 1.0F, 0.535F, -0.02F, 0.0F));
        coat.addOrReplaceChild("spine47", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.3F, -4.29F, 1.0F, 0.552F, 0.29F, 0.0F));
        coat.addOrReplaceChild("spine48", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(4.16F, -2.96F, 1.0F, 0.385F, 0.493F, 0.0F));
        coat.addOrReplaceChild("spine49", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.06F, -1.57F, 1.0F, 0.143F, 0.357F, 0.0F));
        coat.addOrReplaceChild("spine50", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.47F, 0.47F, 1.0F, -0.004F, 0.329F, 0.0F));
        coat.addOrReplaceChild("spine51", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-5.25F, -0.27F, 2.6F, 0.042F, -0.314F, 0.0F));
        coat.addOrReplaceChild("spine52", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-4.61F, -2.06F, 2.6F, 0.152F, -0.274F, 0.0F));
        coat.addOrReplaceChild("spine53", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.04F, -3.7F, 2.6F, 0.36F, -0.267F, 0.0F));
        coat.addOrReplaceChild("spine54", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.36F, -4.44F, 2.6F, 0.371F, -0.104F, 0.0F));
        coat.addOrReplaceChild("spine55", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(1.13F, -4.49F, 2.6F, 0.517F, 0.124F, 0.0F));
        coat.addOrReplaceChild("spine56", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.08F, -3.67F, 2.6F, 0.388F, 0.297F, 0.0F));
        coat.addOrReplaceChild("spine57", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(4.48F, -2.27F, 2.6F, 0.207F, 0.338F, 0.0F));
        coat.addOrReplaceChild("spine58", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(5.25F, -0.28F, 2.6F, 0.052F, 0.389F, 0.0F));
        coat.addOrReplaceChild("spine59", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-4.92F, 0.91F, 4.2F, -0.014F, -0.13F, 0.0F));
        coat.addOrReplaceChild("spine60", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-4.59F, -1.34F, 4.2F, 0.13F, -0.333F, 0.0F));
        coat.addOrReplaceChild("spine61", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.75F, -2.65F, 4.2F, 0.162F, -0.191F, 0.0F));
        coat.addOrReplaceChild("spine62", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-1.9F, -3.92F, 4.2F, 0.392F, -0.173F, 0.0F));
        coat.addOrReplaceChild("spine63", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.15F, -4.27F, 4.2F, 0.516F, 0.017F, 0.0F));
        coat.addOrReplaceChild("spine64", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.04F, -3.86F, 4.2F, 0.406F, 0.197F, 0.0F));
        coat.addOrReplaceChild("spine65", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.68F, -2.73F, 4.2F, 0.272F, 0.315F, 0.0F));
        coat.addOrReplaceChild("spine66", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.6F, -1.33F, 4.2F, 0.094F, 0.24F, 0.0F));
        coat.addOrReplaceChild("spine67", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.93F, 0.73F, 4.2F, -0.021F, 0.297F, 0.0F));
        coat.addOrReplaceChild("spine68", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(-4.33F, -0.27F, 5.8F, 0.035F, -0.22F, 0.0F));
        coat.addOrReplaceChild("spine69", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-3.65F, -1.9F, 5.8F, 0.173F, -0.265F, 0.0F));
        coat.addOrReplaceChild("spine70", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-2.69F, -2.87F, 5.8F, 0.151F, -0.119F, 0.0F));
        coat.addOrReplaceChild("spine71", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(-0.88F, -3.66F, 5.8F, 0.349F, -0.075F, 0.0F));
        coat.addOrReplaceChild("spine72", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(0.89F, -3.66F, 5.8F, 0.349F, 0.075F, 0.0F));
        coat.addOrReplaceChild("spine73", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(2.47F, -3.02F, 5.8F, 0.235F, 0.164F, 0.0F));
        coat.addOrReplaceChild("spine74", CubeListBuilder.create()
                        .texOffs(112, 11).addBox(-0.5F, -0.5F, -1.15F, 1.0F, 1.0F, 7.0F, new CubeDeformation(-0.05F, -0.05F, -0.25F)),
                PartPose.offsetAndRotation(3.67F, -1.87F, 5.8F, 0.116F, 0.179F, 0.0F));
        coat.addOrReplaceChild("spine75", CubeListBuilder.create()
                        .texOffs(82, 23).addBox(-0.5F, -0.5F, -1.25F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.05F, -0.05F, -0.35F)),
                PartPose.offsetAndRotation(4.34F, -0.17F, 5.8F, 0.032F, 0.236F, 0.0F));
        // A little head with a long, thin beak, and a longer tongue in it.
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(92, 11).addBox(-2.5F, -2.5F, -3.7F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(96, 23).addBox(-2.0F, -2.0F, -5.4F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.8F, -7.2F, 0.22F, 0.0F, 0.0F));
        PartDefinition beak = head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(78, 31).addBox(-1.5F, -1.0F, -2.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, -0.05F, -0.1F))
                        .texOffs(50, 23).addBox(-1.0F, -0.97F, -7.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.28F, -0.35F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -4.6F, -0.1F, 0.0F, 0.0F));
        beak.addOrReplaceChild("tongue", CubeListBuilder.create()
                        .texOffs(102, 31).addBox(-0.5F, -0.5F, -3.5F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F)),
                PartPose.offset(0.0F, 0.1F, -7.4F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 0).addBox(-0.5F, -1.1F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(2.5F * out, -0.6F, -0.4F, 0.0F, 0.0F, -0.1F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short legs and a digger's feet.
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 23).addBox(-2.0F, -1.6F, -1.5F, 4.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(3.9F * out, 2.8F, -4.4F, 0.0F, 0.0F, -0.25F * out));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 31).addBox(-2.0F, -0.75F, -1.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                            .texOffs(50, 36).addBox(left ? 0.64F : -1.64F, 0.225F, -3.2F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.25F))
                            .texOffs(58, 36).addBox(left ? -0.04F : -0.96F, 0.225F, -3.45F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.25F))
                            .texOffs(66, 36).addBox(left ? -0.72F : -0.28F, 0.225F, -3.7F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.25F))
                            .texOffs(74, 36).addBox(left ? -1.4F : 0.4F, 0.225F, -3.45F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.25F))
                            .texOffs(82, 36).addBox(left ? -2.08F : 1.08F, 0.225F, -3.2F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.25F)),
                    PartPose.offsetAndRotation(0.2F * out, 2.6F, -0.2F, 0.0F, -0.25F * out, 0.25F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its hind feet point backwards, with one long claw to scratch between its spines.
            PartDefinition hindLeg = body.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 23).addBox(-2.0F, -1.6F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(3.9F * out, 2.8F, 4.2F, 0.0F, 0.0F, -0.25F * out));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 31).addBox(-2.0F, -0.75F, -1.5F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.15F, -0.1F))
                            .texOffs(90, 36).addBox(left ? 0.64F : -1.64F, 0.225F, 0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.35F))
                            .texOffs(112, 31).addBox(left ? -0.04F : -0.96F, 0.225F, 0.8F, 1.0F, 1.0F, 4.0F, new CubeDeformation(-0.24F, -0.075F, -0.15F))
                            .texOffs(98, 36).addBox(left ? -0.72F : -0.28F, 0.225F, 0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.35F))
                            .texOffs(106, 36).addBox(left ? -1.4F : 0.4F, 0.225F, 0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.24F, -0.075F, -0.35F))
                            .texOffs(114, 36).addBox(left ? -2.08F : 1.08F, 0.225F, 0.6F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.29F, -0.125F, -0.4F)),
                    PartPose.offsetAndRotation(0.2F * out, 2.6F, 0.2F, 0.0F, 0.35F * out, 0.25F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(90, 31).addBox(-1.5F, -1.0F, -0.7F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, 7.8F, -0.3F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(EchidnaEntity echidna, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - echidna.tickCount;
        float curl = echidna.getCurl(partialTick);
        float dig = echidna.getDig(partialTick) * (1.0F - curl);
        float headScale = (young ? 1.2F : 1.0F) * (1.0F - 0.5F * curl);
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F * (1.0F - curl);
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F * (1.0F - curl);
        float amount = Math.min(1.0F, limbSwingAmount * 2.0F);
        float stride = limbSwing * 1.6F;
        rightHindLeg.xRot += Mth.cos(stride) * 0.6F * amount;
        leftHindLeg.xRot += Mth.cos(stride + Mth.PI) * 0.6F * amount;
        rightFrontLeg.xRot += Mth.cos(stride + Mth.PI) * 0.6F * amount;
        leftFrontLeg.xRot += Mth.cos(stride) * 0.6F * amount;
        body.zRot = Mth.sin(stride) * 0.1F * amount;
        tongue.visible = dig > 0.5F || ageInTicks % 70.0F < 10.0F;
        tongue.zScale = tongue.visible ? 0.6F + 0.4F * Mth.sin(ageInTicks * 1.1F) : 1.0F;
        if (dig > 0.0F) {
            // Its beak in the ground, and its front feet going.
            float scratch = Mth.sin(ageInTicks * 0.9F);
            body.xRot = 0.22F * dig;
            head.xRot += (0.45F + Mth.sin(ageInTicks * 0.3F) * 0.06F) * dig;
            head.z += 0.6F * dig;
            rightFrontLeg.xRot -= (0.5F + scratch * 0.4F) * dig;
            leftFrontLeg.xRot -= (0.5F - scratch * 0.4F) * dig;
        }
        // Rolled up: its head and feet drawn in under it, and it's all spines.
        body.y += 2.4F * curl;
        head.y += 0.6F * curl;
        head.z += 6.4F * curl;
        for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
            leg.y -= 2.0F * curl;
        }
        coat.xScale = 1.0F + 0.06F * curl;
        coat.yScale = 1.0F + 0.06F * curl;
    }
}
