package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deepsea.GiantSquidEntity;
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
 * A giant squid: a long red mantle with a fin either side of its point, a head that's mostly two gold eyes, eight arms lined with suckers and
 * two long tentacles with a club on the end. It swims the point first, with its arms trailing after it in a bunch; turns right round and
 * opens them like a flower to take hold of something; and shuts them round it. Texture 128x128.
 */
public class GiantSquidModel extends SeaAnimalModel<GiantSquidEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("giant_squid"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 1.6F;
    private static final int ARMS = 8;
    /** How long each piece of an arm is. */
    private static final float LENGTH = 6.2F;

    private final ModelPart[] arms = new ModelPart[ARMS];
    private final ModelPart[] mids = new ModelPart[ARMS];
    private final ModelPart[] tips = new ModelPart[ARMS];
    private final ModelPart[] ends = new ModelPart[ARMS];
    private final ModelPart head;
    private final ModelPart rightTentacle;
    private final ModelPart rightTentacleMid;
    private final ModelPart rightTentacleEnd;
    private final ModelPart rightClub;
    private final ModelPart leftTentacle;
    private final ModelPart leftTentacleMid;
    private final ModelPart leftTentacleEnd;
    private final ModelPart leftClub;
    private final ModelPart mantle;
    private final ModelPart rightLobe;
    private final ModelPart leftLobe;

    public GiantSquidModel(ModelPart root) {
        super(root);
        this.head = body.getChild("head");
        this.rightTentacle = head.getChild("right_tentacle");
        this.rightTentacleMid = rightTentacle.getChild("right_tentacle_mid");
        this.rightTentacleEnd = rightTentacleMid.getChild("right_tentacle_end");
        this.rightClub = rightTentacleEnd.getChild("right_club");
        this.leftTentacle = head.getChild("left_tentacle");
        this.leftTentacleMid = leftTentacle.getChild("left_tentacle_mid");
        this.leftTentacleEnd = leftTentacleMid.getChild("left_tentacle_end");
        this.leftClub = leftTentacleEnd.getChild("left_club");
        this.mantle = body.getChild("mantle");
        this.rightLobe = mantle.getChild("fins").getChild("right_lobe");
        this.leftLobe = mantle.getChild("fins").getChild("left_lobe");
        for (int arm = 0; arm < ARMS; arm++) {
            arms[arm] = head.getChild("arm_" + arm);
            mids[arm] = arms[arm].getChild("mid");
            tips[arm] = mids[arm].getChild("tip");
            ends[arm] = tips[arm].getChild("end");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 13.0F, 4.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(48, 24).addBox(-4.0F, -4.0F, -5.2F, 8.0F, 8.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(0, 55).addBox(-3.5F, -3.5F, -6.4F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -8.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The biggest eyes there are, for what little light there is.
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 43).addBox(left ? -0.6F : -1.4F, -3.0F, -3.0F, 2.0F, 6.0F, 6.0F)
                            .texOffs(78, 24).addBox(left ? -0.9F : -1.1F, -4.0F, -3.5F, 2.0F, 8.0F, 7.0F, new CubeDeformation(-0.13F, -0.33F, -0.03F)),
                    PartPose.offset(3.6F * out, -0.4F, -1.6F));
        }
        head.addOrReplaceChild("siphon", CubeListBuilder.create()
                        .texOffs(36, 55).addBox(-1.5F, -1.0F, -2.4F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 3.6F, -0.6F, 0.2F, 0.0F, 0.0F));
        // In the middle of all those arms there's a beak, like a parrot's.
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(120, 0).addBox(-1.0F, -1.5F, -1.4F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, -6.2F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Two of its ten arms are half as long again, with a club of suckers on the end.
            PartDefinition tentacle = head.addOrReplaceChild(side + "tentacle", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 24).addBox(-1.0F, -1.0F, -9.25F, 2.0F, 2.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.25F)),
                    PartPose.offsetAndRotation(2.0F * out, 1.0F, -5.4F, 0.02F, -0.05F * out, 0.0F));
            PartDefinition tentacleMid = tentacle.addOrReplaceChild(side + "tentacle_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 24).addBox(-1.0F, -1.0F, -9.25F, 2.0F, 2.0F, 10.0F, new CubeDeformation(-0.23F, -0.23F, -0.18F)),
                    PartPose.offset(0.0F, 0.0F, -9.0F));
            PartDefinition tentacleEnd = tentacleMid.addOrReplaceChild(side + "tentacle_end", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 24).addBox(-1.0F, -1.0F, -9.25F, 2.0F, 2.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.25F)),
                    PartPose.offset(0.0F, 0.0F, -9.0F));
            tentacleEnd.addOrReplaceChild(side + "club", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 43).addBox(-1.5F, -1.0F, -7.2F, 3.0F, 2.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.2F))
                            .texOffs(78, 55).addBox(-1.0F, -1.0F, -9.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F)),
                    PartPose.offset(0.0F, 0.0F, -9.0F));
        }
        // The long body behind its head, with a pair of fins at the point.
        PartDefinition mantle = body.addOrReplaceChild("mantle", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.0F, 0.0F, 10.0F, 10.0F, 14.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(0, 24).addBox(-6.0F, -3.5F, 0.8F, 12.0F, 7.0F, 12.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(48, 0).addBox(-4.0F, -6.0F, 0.8F, 8.0F, 12.0F, 12.0F, new CubeDeformation(-0.365F, -0.365F, 0.035F))
                        .texOffs(88, 0).addBox(-4.0F, -4.0F, 13.1F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(106, 43).addBox(-2.5F, -2.5F, 20.4F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(50, 55).addBox(-1.5F, -1.5F, 24.8F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, -7.0F));
        PartDefinition fins = mantle.addOrReplaceChild("fins", CubeListBuilder.create(),
                PartPose.offset(0.0F, -0.6F, 19.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            fins.addOrReplaceChild(side + "lobe", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 43).addBox(left ? -0.4F : -5.6F, -1.0F, -3.7F, 6.0F, 2.0F, 8.0F, new CubeDeformation(-0.2F, -0.4F, -0.1F))
                            .texOffs(104, 16).addBox(left ? 5.0F : -8.0F, -0.5F, -1.9F, 3.0F, 1.0F, 6.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                            .texOffs(62, 55).addBox(left ? -0.4F : -3.6F, -0.5F, 3.4F, 4.0F, 1.0F, 4.0F, new CubeDeformation(-0.13F, 0.07F, -0.33F)),
                    PartPose.offset(1.4F * out, 0.0F, 0.0F));
        }
        // Eight arms round the beak, each in four pieces, turned so that the suckers face in.
        for (int arm = 0; arm < ARMS; arm++) {
            float turn = (22.5F + 45.0F * arm) * Mth.DEG_TO_RAD;
            PartDefinition root = head.addOrReplaceChild("arm_" + arm, CubeListBuilder.create()
                            .texOffs(66, 43).addBox(-1.5F, -1.5F, -6.2F, 3.0F, 3.0F, 7.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(Mth.sin(turn) * 2.7F, -Mth.cos(turn) * 2.7F, -4.6F, -0.1F, 0.0F, turn));
            PartDefinition mid = root.addOrReplaceChild("mid", CubeListBuilder.create()
                            .texOffs(86, 43).addBox(-1.5F, -1.5F, -6.3F, 3.0F, 3.0F, 7.0F, new CubeDeformation(-0.3F, -0.35F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -LENGTH, -0.05F, 0.0F, 0.0F));
            PartDefinition tip = mid.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(18, 55).addBox(-1.0F, -1.0F, -6.35F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -LENGTH, 0.08F, 0.0F, 0.0F));
            tip.addOrReplaceChild("end", CubeListBuilder.create()
                            .texOffs(88, 16).addBox(-0.5F, -0.5F, -6.4F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -LENGTH, 0.15F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(GiantSquidEntity squid, float stroke, float going, float age) {
        GiantSquidEntity.Action action = squid.getAction();
        float reach = action == GiantSquidEntity.Action.REACHING ? into(squid, 10.0F) : 0.0F;
        float grab = action == GiantSquidEntity.Action.GRABBING ? into(squid, 8.0F) : 0.0F;
        float jet = action == GiantSquidEntity.Action.JETTING ? into(squid, 5.0F) : 0.0F;
        // Mantle first, unless it's after something: then it turns round. The model's built arms first.
        float front = (float) Mth.smoothstep(squid.getTurned(partialTick));
        body.yRot = Mth.PI * (1.0F - front);
        body.xRot *= front * 2.0F - 1.0F;
        body.y += 2.0F + Mth.sin(age * 0.04F) * 0.8F;
        // It takes in water and squeezes it out again.
        float breath = Mth.sin(age * (0.1F + 0.5F * jet)) * (0.035F + 0.07F * Math.max(jet, going * 0.6F));
        mantle.xScale = 1.0F + breath;
        mantle.yScale = 1.0F + breath;
        mantle.zScale = 1.0F - breath * 0.5F;
        float flap = Mth.sin(age * 0.16F) * (0.18F + 0.2F * going) * (1.0F - jet);
        rightLobe.zRot = flap + 1.0F * jet;
        leftLobe.zRot = -flap - 1.0F * jet;
        float open = Math.max(reach * 0.35F, grab);
        float squeeze = grab * (0.5F + 0.5F * Mth.sin(age * 0.25F));
        for (int arm = 0; arm < ARMS; arm++) {
            float wave = Mth.sin(age * 0.09F + arm * 2.3F);
            // Trailing, they lie together and wave a little; holding on, they go out round it and in again behind.
            bend(arms[arm], 0.05F + wave * 0.04F, -0.78F - squeeze * 0.06F, open);
            bend(mids[arm], wave * 0.06F, 0.42F + squeeze * 0.08F, open);
            bend(tips[arm], Mth.sin(age * 0.09F + arm * 2.3F - 0.9F) * 0.1F, 0.85F + squeeze * 0.1F, open);
            bend(ends[arm], Mth.sin(age * 0.09F + arm * 2.3F - 1.8F) * 0.16F, 0.9F + squeeze * 0.2F, open);
            mids[arm].yRot = Mth.sin(age * 0.07F + arm * 1.7F) * 0.08F * (1.0F - open);
            tips[arm].yRot = Mth.sin(age * 0.07F + arm * 1.7F - 0.9F) * 0.12F * (1.0F - open);
        }
        tentacle(rightTentacle, rightTentacleMid, rightTentacleEnd, rightClub, 1.0F, age, grab);
        tentacle(leftTentacle, leftTentacleMid, leftTentacleEnd, leftClub, -1.0F, age + 40.0F, grab);
    }

    private static void bend(ModelPart part, float loose, float held, float by) {
        part.xRot = Mth.lerp(by, loose, held);
    }

    /** One of the long two: it trails, or goes round what it has hold of from the side. */
    private static void tentacle(ModelPart root, ModelPart mid, ModelPart end, ModelPart club, float side, float age, float grab) {
        root.yRot += side * 0.75F * grab + Mth.sin(age * 0.05F) * 0.05F;
        mid.yRot += -side * 0.9F * grab + Mth.sin(age * 0.05F - 0.8F) * 0.1F;
        end.yRot += -side * 1.1F * grab + Mth.sin(age * 0.05F - 1.6F) * 0.14F;
        club.yRot += -side * 0.9F * grab + Mth.sin(age * 0.05F - 2.4F) * 0.18F;
        mid.xRot += Mth.sin(age * 0.06F) * 0.06F;
        end.xRot += Mth.sin(age * 0.06F - 0.9F) * 0.09F;
    }
}
