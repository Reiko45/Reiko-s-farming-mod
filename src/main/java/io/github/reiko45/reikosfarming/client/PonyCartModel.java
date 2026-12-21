package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A Pony Cart: a little plank cart on two big spoked wheels, iron-tyred, with a bench for two across its middle (a backrest
 * behind), a lidded box at the back, and two long shafts reaching forward for the pony to stand between.
 *
 * <p>Drawn as the Reindeer Sled is (see {@link ReindeerSledModel}): facing +z, with -y up, the origin on the ground under its
 * middle. Texture 128x64.
 */
public class PonyCartModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pony_cart"), "main");
    /** The wheels' radius and how far out they are, in pixels. */
    private static final float WHEEL = 7.0F;
    private static final float WHEEL_OUT = 10.5F;
    private static final int SPOKES = 8;

    private final ModelPart root;
    private final ModelPart rightWheel;
    private final ModelPart leftWheel;

    public PonyCartModel(ModelPart root) {
        this.root = root;
        this.rightWheel = root.getChild("right_wheel");
        this.leftWheel = root.getChild("left_wheel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The bed, its sides and front board, the box at the back with its lid, and the axle under the middle.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -9.0F, -10.0F, 16.0F, 1.0F, 18.0F)
                        .texOffs(0, 20).addBox(-9.0F, -13.0F, -10.0F, 1.0F, 4.0F, 18.0F)
                        .texOffs(0, 20).mirror().addBox(8.0F, -13.0F, -10.0F, 1.0F, 4.0F, 18.0F).mirror(false)
                        .texOffs(40, 20).addBox(-8.0F, -13.0F, 7.0F, 16.0F, 4.0F, 1.0F)
                        .texOffs(70, 0).addBox(-8.0F, -15.0F, -10.0F, 16.0F, 6.0F, 6.0F)
                        .texOffs(70, 13).addBox(-8.5F, -16.0F, -10.5F, 17.0F, 1.0F, 7.0F)
                        .texOffs(0, 54).addBox(-11.0F, -7.5F, -0.5F, 22.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        // The bench, on two legs, and its backrest leaning back over the box.
        root.addOrReplaceChild("bench", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-7.0F, -13.0F, -3.0F, 14.0F, 2.0F, 6.0F)
                        .texOffs(42, 44).addBox(-6.0F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(42, 44).addBox(5.0F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("backrest", CubeListBuilder.create()
                        .texOffs(42, 50).addBox(-7.0F, -6.0F, -1.0F, 14.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -13.0F, -3.0F, -0.2F, 0.0F, 0.0F));
        // The shafts, from the front of the bed forward along the pony's sides, and the crossbar joining them.
        root.addOrReplaceChild("shafts", CubeListBuilder.create()
                        .texOffs(76, 22).addBox(-6.5F, -10.5F, 8.0F, 1.0F, 1.0F, 22.0F)
                        .texOffs(76, 22).addBox(5.5F, -10.5F, 8.0F, 1.0F, 1.0F, 22.0F)
                        .texOffs(48, 58).addBox(-6.0F, -10.5F, 8.0F, 12.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition wheel = root.addOrReplaceChild(side < 0 ? "right_wheel" : "left_wheel", CubeListBuilder.create()
                            .texOffs(100, 48).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                    PartPose.offset(side * WHEEL_OUT, -WHEEL, 0.0F));
            float rim = 2.0F * WHEEL * Mth.sin(Mth.PI / SPOKES) + 0.2F;
            for (int i = 0; i < SPOKES; i++) {
                float angle = i * Mth.TWO_PI / SPOKES;
                wheel.addOrReplaceChild("rim_" + i, CubeListBuilder.create()
                                .texOffs(100, 56).addBox(-0.5F, -WHEEL, -rim / 2.0F, 1.0F, 1.0F, rim),
                        PartPose.rotation(angle, 0.0F, 0.0F));
                if (i % 2 == 0) {
                    wheel.addOrReplaceChild("spoke_" + i, CubeListBuilder.create()
                                    .texOffs(110, 48).addBox(-0.5F, -WHEEL + 0.5F, -0.5F, 1.0F, 2.0F * WHEEL - 1.0F, 1.0F),
                            PartPose.rotation(angle + Mth.PI / SPOKES, 0.0F, 0.0F));
                }
            }
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Turns the wheels to {@code turn}, in radians. */
    public void setupAnim(float turn) {
        rightWheel.xRot = turn;
        leftWheel.xRot = turn;
    }

    public void render(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        root.render(pose, buffer, light, overlay);
    }
}
