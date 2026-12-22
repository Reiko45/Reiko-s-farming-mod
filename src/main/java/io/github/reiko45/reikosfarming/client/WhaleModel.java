package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.WhaleEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The whales. A humpback has a knobbly snout, a pleated throat that hangs open to scoop, and flippers a third as long as it is; a
 * sperm whale is all forehead, with a thin jaw slung under it, and a row of knuckles for a fin; an orca has its tall dorsal fin.
 * They all swim alike, their tails going up and down, not from side to side as a shark's does. Textures 256x256, an orca's 128x256.
 */
public class WhaleModel extends SeaAnimalModel<WhaleEntity> {
    public static final ModelLayerLocation HUMPBACK = new ModelLayerLocation(ReikosFarming.id("humpback_whale"), "main");
    public static final ModelLayerLocation SPERM = new ModelLayerLocation(ReikosFarming.id("sperm_whale"), "main");
    public static final ModelLayerLocation ORCA = new ModelLayerLocation(ReikosFarming.id("orca"), "main");

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rear;
    private final ModelPart stock;
    private final ModelPart flukes;
    private final ModelPart rightFlipper;
    private final ModelPart leftFlipper;

    public WhaleModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rear = body.getChild("rear");
        this.stock = rear.getChild("stock");
        this.flukes = stock.getChild("flukes");
        this.rightFlipper = body.getChild("right_flipper");
        this.leftFlipper = body.getChild("left_flipper");
    }

    public static LayerDefinition createHumpbackLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-14.0F, -7.5F, -14.0F, 28.0F, 16.0F, 28.0F)
                        .texOffs(0, 0).addBox(-10.5F, -11.0F, -13.0F, 21.0F, 23.0F, 27.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(78, 88).addBox(-11.0F, -9.0F, -13.0F, 22.0F, 9.0F, 14.0F)
                        .texOffs(188, 112).addBox(-8.0F, -11.0F, -11.0F, 16.0F, 2.0F, 12.0F)
                        .texOffs(0, 112).addBox(-8.5F, -8.0F, -25.0F, 17.0F, 8.0F, 12.0F)
                        .texOffs(0, 132).addBox(-6.0F, -9.0F, -23.0F, 12.0F, 1.0F, 12.0F)
                        .texOffs(150, 132).addBox(-5.5F, -6.5F, -31.0F, 11.0F, 6.0F, 6.0F)
                        .texOffs(252, 50).addBox(-0.5F, -10.0F, -20.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(106, 145).addBox(-0.5F, -9.7F, -24.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(110, 145).addBox(-0.5F, -7.4F, -28.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(114, 145).addBox(-0.5F, -12.0F, -8.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(118, 145).addBox(-0.5F, -12.0F, -3.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(122, 145).addBox(-7.6F, -8.6F, -23.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(126, 145).addBox(-8.6F, -8.6F, -18.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(130, 145).addBox(-10.0F, -9.8F, -10.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(134, 145).addBox(6.6F, -8.6F, -23.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(138, 145).addBox(7.6F, -8.6F, -18.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(142, 145).addBox(9.0F, -9.8F, -10.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(146, 145).addBox(-4.8F, -7.0F, -29.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(150, 145).addBox(3.8F, -7.0F, -29.5F, 1.0F, 1.0F, 1.0F)
                        .texOffs(70, 145).addBox(-2.0F, -11.8F, -6.0F, 4.0F, 1.0F, 5.0F)
                        .texOffs(156, 50).addBox(-7.5F, -0.5F, -27.0F, 15.0F, 3.0F, 24.0F),
                PartPose.offset(0.0F, 0.0F, -13.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 88).addBox(-12.0F, -0.5F, -14.0F, 24.0F, 9.0F, 15.0F)
                        .texOffs(58, 112).addBox(-9.5F, -0.5F, -26.0F, 19.0F, 7.0F, 12.0F)
                        .texOffs(110, 132).addBox(-6.5F, 0.0F, -32.5F, 13.0F, 5.0F, 7.0F)
                        .texOffs(150, 88).addBox(-8.5F, 8.0F, -20.0F, 17.0F, 2.0F, 20.0F)
                        .texOffs(154, 145).addBox(-7.6F, 2.0F, -30.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(158, 145).addBox(6.6F, 2.0F, -30.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(162, 145).addBox(-10.4F, 2.0F, -23.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(166, 145).addBox(9.4F, 2.0F, -23.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(170, 145).addBox(-0.5F, 3.4F, -33.2F, 1.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 50).addBox(-10.0F, -7.5F, -1.0F, 20.0F, 15.0F, 23.0F)
                        .texOffs(86, 50).addBox(-7.5F, -9.0F, -1.0F, 15.0F, 18.0F, 20.0F)
                        .texOffs(82, 132).addBox(-2.0F, -11.5F, 4.0F, 4.0F, 3.0F, 10.0F)
                        .texOffs(230, 132).addBox(-1.0F, -14.0F, 8.0F, 2.0F, 3.0F, 5.0F)
                        .texOffs(244, 112).addBox(-1.0F, -15.0F, 11.0F, 2.0F, 1.0F, 3.0F)
                        .texOffs(234, 50).addBox(-1.0F, -10.0F, 16.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        PartDefinition stock = rear.addOrReplaceChild("stock", CubeListBuilder.create()
                        .texOffs(208, 0).addBox(-5.5F, -5.0F, -1.0F, 11.0F, 10.0F, 12.0F)
                        .texOffs(224, 88).addBox(-3.5F, -3.5F, 10.0F, 7.0F, 7.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 21.0F));
        PartDefinition flukes = stock.addOrReplaceChild("flukes", CubeListBuilder.create()
                        .texOffs(48, 132).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 11.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        flukes.addOrReplaceChild("right_fluke", CubeListBuilder.create()
                        .texOffs(120, 112).addBox(-21.0F, -0.5F, -3.0F, 21.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(-1.0F, 0.0F, 9.0F, 0.0F, 0.12F, 0.05F));
        flukes.addOrReplaceChild("left_fluke", CubeListBuilder.create().mirror()
                        .texOffs(120, 112).addBox(0.0F, -0.5F, -3.0F, 21.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(1.0F, 0.0F, 9.0F, 0.0F, -0.12F, -0.05F));
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create()
                        .texOffs(184, 132).addBox(-13.0F, -1.0F, -4.0F, 14.0F, 2.0F, 9.0F)
                        .texOffs(0, 145).addBox(-25.0F, -0.5F, -3.0F, 12.0F, 1.0F, 8.0F)
                        .texOffs(40, 145).addBox(-34.0F, -0.5F, -1.5F, 9.0F, 1.0F, 6.0F)
                        .texOffs(244, 132).addBox(-6.0F, -0.5F, -5.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(250, 132).addBox(-11.0F, -0.5F, -5.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(88, 145).addBox(-17.0F, -0.5F, -4.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(94, 145).addBox(-23.0F, -0.5F, -4.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(100, 145).addBox(-29.0F, -0.5F, -2.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-12.5F, 5.0F, -8.0F, 0.0F, 0.42F, -0.38F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().mirror()
                        .texOffs(184, 132).addBox(-1.0F, -1.0F, -4.0F, 14.0F, 2.0F, 9.0F)
                        .texOffs(0, 145).addBox(13.0F, -0.5F, -3.0F, 12.0F, 1.0F, 8.0F)
                        .texOffs(40, 145).addBox(25.0F, -0.5F, -1.5F, 9.0F, 1.0F, 6.0F)
                        .texOffs(244, 132).addBox(4.0F, -0.5F, -5.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(250, 132).addBox(9.0F, -0.5F, -5.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(88, 145).addBox(15.0F, -0.5F, -4.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(94, 145).addBox(21.0F, -0.5F, -4.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(100, 145).addBox(27.0F, -0.5F, -2.5F, 2.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(12.5F, 5.0F, -8.0F, 0.0F, -0.42F, 0.38F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition createSpermLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(88, 0).addBox(-11.5F, -8.0F, -13.0F, 23.0F, 17.0F, 27.0F)
                        .texOffs(0, 0).addBox(-9.0F, -11.0F, -12.0F, 18.0F, 22.0F, 26.0F),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(74, 48).addBox(-10.5F, -9.0F, -20.0F, 21.0F, 17.0F, 22.0F)
                        .texOffs(0, 48).addBox(-8.0F, -12.0F, -20.0F, 16.0F, 22.0F, 21.0F)
                        .texOffs(150, 91).addBox(-9.5F, -9.0F, -35.0F, 19.0F, 15.0F, 15.0F)
                        .texOffs(188, 0).addBox(-7.0F, -12.0F, -34.5F, 14.0F, 20.0F, 15.0F)
                        .texOffs(218, 91).addBox(-6.5F, -9.5F, -37.0F, 13.0F, 14.0F, 3.0F)
                        .texOffs(152, 151).addBox(-7.0F, -12.6F, -35.5F, 5.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, -1.0F, -12.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(84, 91).addBox(-2.5F, 0.0F, -27.0F, 5.0F, 3.0F, 28.0F)
                        .texOffs(32, 151).addBox(-6.0F, -1.0F, -6.0F, 12.0F, 4.0F, 7.0F)
                        .texOffs(46, 128).addBox(-2.5F, -1.0F, -26.0F, 1.0F, 1.0F, 20.0F)
                        .texOffs(88, 128).addBox(1.5F, -1.0F, -26.0F, 1.0F, 1.0F, 20.0F),
                PartPose.offset(0.0F, 8.5F, -4.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 91).addBox(-9.5F, -7.0F, -1.0F, 19.0F, 14.0F, 23.0F)
                        .texOffs(160, 48).addBox(-7.0F, -9.0F, -1.0F, 14.0F, 18.0F, 21.0F)
                        .texOffs(224, 128).addBox(-2.5F, -12.0F, 2.0F, 5.0F, 4.0F, 9.0F)
                        .texOffs(110, 151).addBox(-1.5F, -13.5F, 4.0F, 3.0F, 2.0F, 5.0F)
                        .texOffs(126, 151).addBox(-1.0F, -10.0F, 14.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        PartDefinition stock = rear.addOrReplaceChild("stock", CubeListBuilder.create()
                        .texOffs(0, 128).addBox(-5.0F, -5.0F, -1.0F, 10.0F, 10.0F, 13.0F)
                        .texOffs(130, 128).addBox(-3.0F, -3.5F, 11.0F, 6.0F, 7.0F, 8.0F)
                        .texOffs(140, 151).addBox(-1.0F, -6.0F, 1.0F, 2.0F, 2.0F, 4.0F)
                        .texOffs(246, 0).addBox(-1.0F, -5.7F, 7.0F, 2.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 21.0F));
        PartDefinition flukes = stock.addOrReplaceChild("flukes", CubeListBuilder.create()
                        .texOffs(0, 151).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        flukes.addOrReplaceChild("right_fluke", CubeListBuilder.create()
                        .texOffs(158, 128).addBox(-20.0F, -0.5F, -3.0F, 20.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(-1.0F, 0.0F, 8.0F, 0.0F, 0.1F, 0.03F));
        flukes.addOrReplaceChild("left_fluke", CubeListBuilder.create().mirror()
                        .texOffs(158, 128).addBox(0.0F, -0.5F, -3.0F, 20.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(1.0F, 0.0F, 8.0F, 0.0F, -0.1F, -0.03F));
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create()
                        .texOffs(70, 151).addBox(-11.0F, -1.0F, -3.0F, 12.0F, 2.0F, 8.0F)
                        .texOffs(230, 48).addBox(-14.0F, -1.0F, -1.5F, 3.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(-10.0F, 6.0F, -8.0F, 0.0F, 0.45F, -0.45F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().mirror()
                        .texOffs(70, 151).addBox(-1.0F, -1.0F, -3.0F, 12.0F, 2.0F, 8.0F)
                        .texOffs(230, 48).addBox(11.0F, -1.0F, -1.5F, 3.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(10.0F, 6.0F, -8.0F, 0.0F, -0.45F, 0.45F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    public static LayerDefinition createOrcaLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-9.0F, -6.5F, -12.0F, 18.0F, 13.0F, 24.0F)
                        .texOffs(0, 0).addBox(-7.0F, -9.0F, -11.0F, 14.0F, 18.0F, 22.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(58, 77).addBox(-7.5F, -6.5F, -11.0F, 15.0F, 11.0F, 12.0F)
                        .texOffs(0, 119).addBox(-5.5F, -8.0F, -9.0F, 11.0F, 2.0F, 10.0F)
                        .texOffs(30, 104).addBox(-5.5F, -4.0F, -17.0F, 11.0F, 8.0F, 6.0F)
                        .texOffs(54, 141).addBox(-4.0F, -2.5F, -19.0F, 8.0F, 6.0F, 2.0F)
                        .texOffs(120, 131).addBox(-1.0F, -8.4F, -4.0F, 2.0F, 1.0F, 2.0F)
                        .texOffs(108, 119).addBox(-5.0F, 3.6F, -17.0F, 1.0F, 1.0F, 9.0F)
                        .texOffs(80, 131).addBox(4.0F, 3.6F, -17.0F, 1.0F, 1.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, -12.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(64, 104).addBox(-6.5F, 0.0F, -9.0F, 13.0F, 3.0F, 10.0F)
                        .texOffs(0, 141).addBox(-4.5F, 0.0F, -15.5F, 9.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 4.0F, -2.0F));
        body.addOrReplaceChild("dorsal", CubeListBuilder.create()
                        .texOffs(0, 104).addBox(-1.5F, -2.0F, -5.0F, 3.0F, 3.0F, 12.0F)
                        .texOffs(42, 119).addBox(-1.0F, -4.0F, -4.0F, 2.0F, 2.0F, 10.0F)
                        .texOffs(66, 119).addBox(-1.0F, -6.0F, -3.0F, 2.0F, 2.0F, 9.0F)
                        .texOffs(100, 131).addBox(-1.0F, -8.0F, -2.0F, 2.0F, 2.0F, 8.0F)
                        .texOffs(110, 104).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 2.0F, 7.0F)
                        .texOffs(112, 77).addBox(-1.0F, -12.0F, 0.0F, 2.0F, 2.0F, 6.0F)
                        .texOffs(92, 141).addBox(-1.0F, -14.0F, 1.0F, 2.0F, 2.0F, 6.0F)
                        .texOffs(108, 141).addBox(-1.0F, -16.0F, 2.5F, 2.0F, 2.0F, 5.0F)
                        .texOffs(116, 40).addBox(-1.0F, -18.0F, 4.0F, 2.0F, 2.0F, 4.0F)
                        .texOffs(120, 0).addBox(-0.5F, -19.0F, 5.5F, 1.0F, 1.0F, 3.0F),
                PartPose.offset(0.0F, -9.0F, 0.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 77).addBox(-6.5F, -5.5F, -1.0F, 13.0F, 11.0F, 16.0F)
                        .texOffs(72, 0).addBox(-5.0F, -6.8F, -1.0F, 10.0F, 13.0F, 14.0F),
                PartPose.offset(0.0F, 0.0F, 11.0F));
        PartDefinition stock = rear.addOrReplaceChild("stock", CubeListBuilder.create()
                        .texOffs(84, 40).addBox(-3.5F, -4.0F, -1.0F, 7.0F, 8.0F, 9.0F)
                        .texOffs(88, 119).addBox(-2.0F, -2.5F, 7.0F, 4.0F, 5.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 15.0F));
        PartDefinition flukes = stock.addOrReplaceChild("flukes", CubeListBuilder.create()
                        .texOffs(32, 141).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 9.0F));
        flukes.addOrReplaceChild("right_fluke", CubeListBuilder.create()
                        .texOffs(0, 131).addBox(-13.0F, -0.5F, -2.0F, 13.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(-1.0F, 0.0F, 6.0F, 0.0F, 0.1F, 0.04F));
        flukes.addOrReplaceChild("left_fluke", CubeListBuilder.create().mirror()
                        .texOffs(0, 131).addBox(0.0F, -0.5F, -2.0F, 13.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(1.0F, 0.0F, 6.0F, 0.0F, -0.1F, -0.04F));
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create()
                        .texOffs(44, 131).addBox(-9.0F, -1.0F, -3.0F, 10.0F, 2.0F, 8.0F)
                        .texOffs(74, 141).addBox(-12.0F, -1.0F, -2.0F, 3.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(-8.0F, 4.5F, -5.0F, 0.0F, 0.35F, -0.5F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().mirror()
                        .texOffs(44, 131).addBox(-1.0F, -1.0F, -3.0F, 10.0F, 2.0F, 8.0F)
                        .texOffs(74, 141).addBox(9.0F, -1.0F, -2.0F, 3.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(8.0F, 4.5F, -5.0F, 0.0F, -0.35F, 0.5F));
        return LayerDefinition.create(mesh, 128, 256);
    }

    @Override
    protected void swim(WhaleEntity whale, float stroke, float going, float age) {
        boolean orca = whale.getKind() == WhaleEntity.Kind.ORCA;
        float beat = age * (orca ? 0.09F : 0.05F) + stroke * (orca ? 0.3F : 0.2F);
        float strength = 0.45F + 0.55F * going;
        // The stroke runs down it: the back first, the flukes last and furthest.
        body.xRot += Mth.sin(beat + 0.6F) * 0.035F * strength;
        head.xRot -= Mth.sin(beat + 0.3F) * 0.04F * strength;
        rear.xRot = Mth.sin(beat) * 0.11F * strength;
        stock.xRot = Mth.sin(beat - 0.7F) * 0.2F * strength;
        flukes.xRot = Mth.sin(beat - 1.5F) * 0.38F * strength;
        flippers(Mth.sin(beat * 0.6F) * 0.09F, Mth.cos(beat * 0.6F) * 0.06F);
        jaw.xRot = 0.02F + Mth.sin(age * 0.03F) * 0.01F;

        float ticks = whale.actionTicks(partialTick);
        switch (whale.getAction()) {
            case LUNGING -> {
                // Mouth wide open, throat hanging, coming up through its dinner.
                float gape = into(whale, 14.0F);
                jaw.xRot += 0.62F * gape;
                head.xRot -= 0.3F * gape;
                flippers(-0.25F * gape, 0.0F);
            }
            case BREACHING -> {
                // Flippers flung wide, rolling over onto its side as it comes down.
                float over = into(whale, 26.0F);
                body.zRot = over * 1.25F * ((whale.getId() & 1) == 0 ? 1.0F : -1.0F);
                flippers(0.55F * over, 0.35F * over);
                rear.xRot += 0.18F * over;
                stock.xRot += 0.12F * over;
            }
            case DIVING -> {
                // Down it goes, its back arched, and the last thing to be seen is its tail.
                float arch = Mth.sin(Mth.clamp(ticks / 60.0F, 0.0F, 1.0F) * Mth.PI);
                body.xRot += 0.35F * arch;
                rear.xRot += 0.2F * arch;
                stock.xRot += 0.35F * arch;
                flukes.xRot += 0.3F * arch;
            }
            default -> {
            }
        }
    }

    /** Lifts both flippers by {@code up} and sweeps them forward by {@code forward}. */
    private void flippers(float up, float forward) {
        rightFlipper.zRot += up;
        leftFlipper.zRot -= up;
        rightFlipper.yRot -= forward;
        leftFlipper.yRot += forward;
    }
}
