package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.SharkEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The sharks: a stout great white with its pointed snout, a hammerhead with its eyes at the ends of its wide, flat head and a dorsal fin
 * like a sickle, and a slim reef shark, its fins tipped with black. They swim by swinging their tails from side to side. Textures
 * 128x128.
 */
public class SharkModel extends SeaAnimalModel<SharkEntity> {
    public static final ModelLayerLocation GREAT_WHITE = new ModelLayerLocation(ReikosFarming.id("great_white_shark"), "main");
    public static final ModelLayerLocation HAMMERHEAD = new ModelLayerLocation(ReikosFarming.id("hammerhead_shark"), "main");
    public static final ModelLayerLocation REEF = new ModelLayerLocation(ReikosFarming.id("reef_shark"), "main");

    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rear;
    private final ModelPart tail;
    private final ModelPart caudal;
    private final ModelPart rightFin;
    private final ModelPart leftFin;

    public SharkModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.rear = body.getChild("rear");
        this.tail = rear.getChild("tail");
        this.caudal = tail.getChild("caudal");
        this.rightFin = body.getChild("right_fin");
        this.leftFin = body.getChild("left_fin");
    }

    public static LayerDefinition createGreatWhiteLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(58, 0).addBox(-6.5F, -6.0F, -11.0F, 13.0F, 12.0F, 22.0F)
                        .texOffs(0, 0).addBox(-4.5F, -7.5F, -10.0F, 9.0F, 15.0F, 20.0F),
                PartPose.offset(0.0F, 15.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(82, 35).addBox(-5.5F, -5.0F, -9.0F, 11.0F, 9.0F, 10.0F)
                        .texOffs(50, 58).addBox(-4.0F, -6.2F, -8.0F, 8.0F, 2.0F, 9.0F)
                        .texOffs(84, 58).addBox(-4.5F, -4.0F, -14.0F, 9.0F, 6.0F, 5.0F)
                        .texOffs(12, 89).addBox(-3.0F, -4.8F, -13.0F, 6.0F, 1.0F, 5.0F)
                        .texOffs(52, 82).addBox(-3.0F, -3.0F, -17.0F, 6.0F, 4.0F, 3.0F)
                        .texOffs(78, 89).addBox(-2.0F, -2.5F, -19.0F, 4.0F, 3.0F, 2.0F)
                        .texOffs(102, 72).addBox(-3.5F, 2.0F, -12.6F, 7.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -0.5F, -10.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 72).addBox(-4.0F, 0.0F, -7.0F, 8.0F, 2.0F, 8.0F)
                        .texOffs(0, 82).addBox(-3.5F, -1.0F, -6.8F, 7.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, 3.6F, -4.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 35).addBox(-4.5F, -5.0F, -1.0F, 9.0F, 9.0F, 14.0F)
                        .texOffs(46, 35).addBox(-3.0F, -6.0F, -1.0F, 6.0F, 11.0F, 12.0F)
                        .texOffs(114, 89).addBox(-0.5F, -7.5F, 8.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(0, 96).addBox(-0.5F, 4.0F, 8.0F, 1.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 10.0F));
        PartDefinition tail = rear.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 58).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 9.0F)
                        .texOffs(26, 82).addBox(-3.5F, -0.5F, 2.0F, 7.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, -0.5F, 12.0F));
        tail.addOrReplaceChild("caudal", CubeListBuilder.create()
                        .texOffs(112, 58).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 2.0F, 6.0F)
                        .texOffs(86, 82).addBox(-0.5F, -3.5F, 1.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(98, 82).addBox(-0.5F, -5.5F, 2.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(48, 89).addBox(-0.5F, -7.5F, 3.5F, 1.0F, 2.0F, 4.0F)
                        .texOffs(8, 96).addBox(-0.5F, -9.5F, 5.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(16, 96).addBox(-0.5F, -11.5F, 6.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(110, 82).addBox(-0.5F, 0.5F, 0.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(58, 89).addBox(-0.5F, 2.5F, 1.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(24, 96).addBox(-0.5F, 4.5F, 2.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(122, 82).addBox(-0.5F, 6.5F, 3.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(124, 35).addBox(-0.5F, 8.5F, 4.0F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -0.5F, 7.0F));
        rear.addOrReplaceChild("right_pelvic", CubeListBuilder.create()
                        .texOffs(90, 89).addBox(-2.0F, -0.5F, 0.0F, 2.0F, 1.0F, 4.0F)
                        .texOffs(40, 96).addBox(-4.0F, -0.5F, 1.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-2.5F, 4.2F, 3.0F, 0.0F, 0.2F, -0.6F));
        rear.addOrReplaceChild("left_pelvic", CubeListBuilder.create().mirror()
                        .texOffs(90, 89).addBox(0.0F, -0.5F, 0.0F, 2.0F, 1.0F, 4.0F)
                        .texOffs(40, 96).addBox(2.0F, -0.5F, 1.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(2.5F, 4.2F, 3.0F, 0.0F, -0.2F, 0.6F));
        body.addOrReplaceChild("dorsal", CubeListBuilder.create()
                        .texOffs(28, 58).addBox(-0.5F, -1.5F, -3.0F, 1.0F, 2.0F, 10.0F)
                        .texOffs(32, 72).addBox(-0.5F, -3.5F, -1.5F, 1.0F, 2.0F, 8.0F)
                        .texOffs(88, 72).addBox(-0.5F, -5.5F, 0.0F, 1.0F, 2.0F, 6.0F)
                        .texOffs(0, 89).addBox(-0.5F, -7.5F, 1.5F, 1.0F, 2.0F, 5.0F)
                        .texOffs(68, 89).addBox(-0.5F, -9.5F, 3.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(32, 96).addBox(-0.5F, -11.5F, 4.5F, 1.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, -7.0F, -2.0F));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create()
                        .texOffs(50, 72).addBox(-2.0F, -0.5F, -3.0F, 2.0F, 1.0F, 8.0F)
                        .texOffs(70, 72).addBox(-4.0F, -0.5F, -2.0F, 2.0F, 1.0F, 7.0F)
                        .texOffs(70, 82).addBox(-6.0F, -0.5F, -0.5F, 2.0F, 1.0F, 6.0F)
                        .texOffs(34, 89).addBox(-8.0F, -0.5F, 1.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(102, 89).addBox(-10.0F, -0.5F, 2.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(50, 96).addBox(-12.0F, -0.5F, 4.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-6.0F, 3.0F, -5.0F, 0.0F, 0.1F, -0.42F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().mirror()
                        .texOffs(50, 72).addBox(0.0F, -0.5F, -3.0F, 2.0F, 1.0F, 8.0F)
                        .texOffs(70, 72).addBox(2.0F, -0.5F, -2.0F, 2.0F, 1.0F, 7.0F)
                        .texOffs(70, 82).addBox(4.0F, -0.5F, -0.5F, 2.0F, 1.0F, 6.0F)
                        .texOffs(34, 89).addBox(6.0F, -0.5F, 1.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(102, 89).addBox(8.0F, -0.5F, 2.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(50, 96).addBox(10.0F, -0.5F, 4.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(6.0F, 3.0F, -5.0F, 0.0F, -0.1F, 0.42F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    public static LayerDefinition createHammerheadLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-5.0F, -5.0F, -11.0F, 10.0F, 9.0F, 21.0F)
                        .texOffs(0, 0).addBox(-3.5F, -6.5F, -10.0F, 7.0F, 12.0F, 19.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(78, 31).addBox(-3.5F, -4.0F, -8.0F, 7.0F, 7.0F, 9.0F)
                        .texOffs(26, 54).addBox(-3.0F, -2.0F, -12.0F, 6.0F, 3.0F, 9.0F)
                        .texOffs(74, 75).addBox(-2.0F, 2.6F, -5.4F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, -10.0F));
        head.addOrReplaceChild("right_lobe", CubeListBuilder.create()
                        .texOffs(56, 54).addBox(-5.0F, -1.5F, -5.0F, 5.0F, 3.0F, 8.0F)
                        .texOffs(102, 54).addBox(-9.0F, -1.5F, -4.0F, 4.0F, 3.0F, 6.0F)
                        .texOffs(114, 0).addBox(-11.0F, -2.0F, -4.0F, 2.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(-2.5F, -0.5F, -6.0F, 0.0F, 0.08F, 0.0F));
        head.addOrReplaceChild("left_lobe", CubeListBuilder.create().mirror()
                        .texOffs(56, 54).addBox(0.0F, -1.5F, -5.0F, 5.0F, 3.0F, 8.0F)
                        .texOffs(102, 54).addBox(5.0F, -1.5F, -4.0F, 4.0F, 3.0F, 6.0F)
                        .texOffs(114, 0).addBox(9.0F, -2.0F, -4.0F, 2.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(2.5F, -0.5F, -6.0F, 0.0F, -0.08F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(32, 67).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 1.0F, 6.0F)
                        .texOffs(90, 75).addBox(-2.0F, -1.0F, -4.8F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 3.0F, -1.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 31).addBox(-3.5F, -4.0F, -1.0F, 7.0F, 8.0F, 15.0F)
                        .texOffs(44, 31).addBox(-2.5F, -5.0F, -1.0F, 5.0F, 10.0F, 12.0F)
                        .texOffs(118, 67).addBox(-0.5F, -7.0F, 8.0F, 1.0F, 3.0F, 4.0F)
                        .texOffs(14, 75).addBox(-0.5F, 3.5F, 8.0F, 1.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 9.0F));
        PartDefinition tail = rear.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 54).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 9.0F),
                PartPose.offset(0.0F, -0.5F, 13.0F));
        tail.addOrReplaceChild("caudal", CubeListBuilder.create()
                        .texOffs(70, 67).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(82, 67).addBox(-0.5F, -3.5F, 1.5F, 1.0F, 2.0F, 5.0F)
                        .texOffs(94, 67).addBox(-0.5F, -5.5F, 3.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(24, 75).addBox(-0.5F, -7.5F, 5.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(34, 75).addBox(-0.5F, -9.5F, 7.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(118, 75).addBox(-0.5F, -11.5F, 9.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(122, 54).addBox(-0.5F, -13.5F, 11.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(44, 75).addBox(-0.5F, 0.5F, 0.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(12, 81).addBox(-0.5F, 2.5F, 1.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(48, 81).addBox(-0.5F, 4.5F, 2.5F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -0.5F, 7.0F));
        rear.addOrReplaceChild("right_pelvic", CubeListBuilder.create()
                        .texOffs(106, 75).addBox(-2.0F, -0.5F, 0.0F, 2.0F, 1.0F, 4.0F)
                        .texOffs(28, 81).addBox(-4.0F, -0.5F, 1.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-2.0F, 3.4F, 3.0F, 0.0F, 0.2F, -0.6F));
        rear.addOrReplaceChild("left_pelvic", CubeListBuilder.create().mirror()
                        .texOffs(106, 75).addBox(0.0F, -0.5F, 0.0F, 2.0F, 1.0F, 4.0F)
                        .texOffs(28, 81).addBox(2.0F, -0.5F, 1.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(2.0F, 3.4F, 3.0F, 0.0F, -0.2F, 0.6F));
        body.addOrReplaceChild("dorsal", CubeListBuilder.create()
                        .texOffs(82, 54).addBox(-0.5F, -1.5F, -3.0F, 1.0F, 2.0F, 9.0F)
                        .texOffs(110, 31).addBox(-0.5F, -3.5F, -1.5F, 1.0F, 2.0F, 7.0F)
                        .texOffs(18, 67).addBox(-0.5F, -5.5F, 0.0F, 1.0F, 2.0F, 6.0F)
                        .texOffs(106, 67).addBox(-0.5F, -7.5F, 1.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(54, 75).addBox(-0.5F, -9.5F, 2.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(64, 75).addBox(-0.5F, -11.5F, 3.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(20, 81).addBox(-0.5F, -13.5F, 4.5F, 1.0F, 2.0F, 3.0F)
                        .texOffs(54, 81).addBox(-0.5F, -15.5F, 6.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -6.0F, -3.0F));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create()
                        .texOffs(0, 67).addBox(-2.0F, -0.5F, -3.0F, 2.0F, 1.0F, 7.0F)
                        .texOffs(54, 67).addBox(-4.0F, -0.5F, -2.0F, 2.0F, 1.0F, 6.0F)
                        .texOffs(0, 75).addBox(-6.0F, -0.5F, -1.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(0, 81).addBox(-8.0F, -0.5F, 0.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(38, 81).addBox(-10.0F, -0.5F, 2.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-4.6F, 2.5F, -5.0F, 0.0F, 0.1F, -0.35F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().mirror()
                        .texOffs(0, 67).addBox(0.0F, -0.5F, -3.0F, 2.0F, 1.0F, 7.0F)
                        .texOffs(54, 67).addBox(2.0F, -0.5F, -2.0F, 2.0F, 1.0F, 6.0F)
                        .texOffs(0, 75).addBox(4.0F, -0.5F, -1.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(0, 81).addBox(6.0F, -0.5F, 0.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(38, 81).addBox(8.0F, -0.5F, 2.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(4.6F, 2.5F, -5.0F, 0.0F, -0.1F, 0.35F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    public static LayerDefinition createReefLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -9.0F, 8.0F, 7.0F, 18.0F)
                        .texOffs(52, 0).addBox(-3.0F, -5.0F, -8.0F, 6.0F, 9.0F, 16.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 25).addBox(-3.5F, -3.5F, -7.0F, 7.0F, 6.0F, 8.0F)
                        .texOffs(22, 44).addBox(-3.0F, -2.8F, -10.0F, 6.0F, 4.0F, 3.0F)
                        .texOffs(52, 51).addBox(-2.0F, -2.2F, -12.0F, 4.0F, 3.0F, 2.0F)
                        .texOffs(20, 51).addBox(-2.0F, 1.5F, -8.4F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, -0.3F, -9.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-2.5F, 0.0F, -5.0F, 5.0F, 1.0F, 6.0F)
                        .texOffs(36, 51).addBox(-2.0F, -1.0F, -4.8F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 2.4F, -3.0F));
        PartDefinition rear = body.addOrReplaceChild("rear", CubeListBuilder.create()
                        .texOffs(0, 25).addBox(-3.0F, -3.5F, -1.0F, 6.0F, 6.0F, 13.0F)
                        .texOffs(96, 0).addBox(-2.0F, -4.0F, -1.0F, 4.0F, 7.0F, 11.0F)
                        .texOffs(120, 25).addBox(-0.5F, -5.8F, 6.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(76, 51).addBox(-0.5F, 2.6F, 6.0F, 1.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 8.0F));
        PartDefinition tail = rear.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(68, 25).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 8.0F),
                PartPose.offset(0.0F, -0.3F, 11.0F));
        tail.addOrReplaceChild("caudal", CubeListBuilder.create()
                        .texOffs(56, 44).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(68, 44).addBox(-0.5F, -3.5F, 1.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(106, 44).addBox(-0.5F, -5.5F, 2.5F, 1.0F, 2.0F, 4.0F)
                        .texOffs(116, 44).addBox(-0.5F, -7.5F, 4.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(84, 51).addBox(-0.5F, -9.5F, 5.5F, 1.0F, 2.0F, 3.0F)
                        .texOffs(0, 51).addBox(-0.5F, 0.5F, 0.0F, 1.0F, 2.0F, 4.0F)
                        .texOffs(92, 51).addBox(-0.5F, 2.5F, 1.0F, 1.0F, 2.0F, 3.0F)
                        .texOffs(0, 57).addBox(-0.5F, 4.5F, 2.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -0.3F, 6.0F));
        rear.addOrReplaceChild("right_pelvic", CubeListBuilder.create()
                        .texOffs(108, 51).addBox(-2.0F, -0.5F, 0.0F, 2.0F, 1.0F, 3.0F)
                        .texOffs(6, 57).addBox(-4.0F, -0.5F, 1.5F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.0F, 2.4F, 3.0F, 0.0F, 0.2F, -0.6F));
        rear.addOrReplaceChild("left_pelvic", CubeListBuilder.create().mirror()
                        .texOffs(108, 51).addBox(0.0F, -0.5F, 0.0F, 2.0F, 1.0F, 3.0F)
                        .texOffs(6, 57).addBox(2.0F, -0.5F, 1.5F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.0F, 2.4F, 3.0F, 0.0F, -0.2F, 0.6F));
        body.addOrReplaceChild("dorsal", CubeListBuilder.create()
                        .texOffs(90, 25).addBox(-0.5F, -1.5F, -3.0F, 1.0F, 2.0F, 7.0F)
                        .texOffs(106, 25).addBox(-0.5F, -3.5F, -1.5F, 1.0F, 2.0F, 6.0F)
                        .texOffs(80, 44).addBox(-0.5F, -5.5F, 0.0F, 1.0F, 2.0F, 5.0F)
                        .texOffs(10, 51).addBox(-0.5F, -7.5F, 1.5F, 1.0F, 2.0F, 4.0F)
                        .texOffs(100, 51).addBox(-0.5F, -9.5F, 3.0F, 1.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, -4.6F, -2.0F));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create()
                        .texOffs(40, 44).addBox(-2.0F, -0.5F, -3.0F, 2.0F, 1.0F, 6.0F)
                        .texOffs(92, 44).addBox(-4.0F, -0.5F, -2.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(64, 51).addBox(-6.0F, -0.5F, -0.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(118, 51).addBox(-8.0F, -0.5F, 1.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-3.6F, 2.0F, -4.0F, 0.0F, 0.1F, -0.35F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().mirror()
                        .texOffs(40, 44).addBox(0.0F, -0.5F, -3.0F, 2.0F, 1.0F, 6.0F)
                        .texOffs(92, 44).addBox(2.0F, -0.5F, -2.0F, 2.0F, 1.0F, 5.0F)
                        .texOffs(64, 51).addBox(4.0F, -0.5F, -0.5F, 2.0F, 1.0F, 4.0F)
                        .texOffs(118, 51).addBox(6.0F, -0.5F, 1.0F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(3.6F, 2.0F, -4.0F, 0.0F, -0.1F, 0.35F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(SharkEntity shark, float stroke, float going, float age) {
        float beat = age * 0.12F + stroke * 0.45F;
        float strength = 0.5F + 0.5F * going;
        body.yRot = Mth.sin(beat + 1.0F) * 0.05F * strength;
        head.yRot = Mth.sin(beat + 2.2F) * 0.09F * strength;
        rear.yRot = Mth.sin(beat) * 0.16F * strength;
        tail.yRot = Mth.sin(beat - 0.8F) * 0.28F * strength;
        caudal.yRot = Mth.sin(beat - 1.6F) * 0.4F * strength;
        float tilt = Mth.sin(age * 0.04F) * 0.06F;
        rightFin.zRot += tilt;
        leftFin.zRot -= tilt;
        if (shark.getAction() == SharkEntity.Action.CIRCLING) {
            // Fins down, leaning into the ring it's swimming.
            float set = into(shark, 20.0F);
            rightFin.zRot -= 0.25F * set;
            leftFin.zRot += 0.25F * set;
            body.zRot = -0.16F * set;
        }
        // Snout up, jaw out.
        float open = shark.jaws(partialTick);
        jaw.xRot += 0.75F * open;
        jaw.z -= 1.2F * open;
        head.xRot -= 0.35F * open;
    }
}
