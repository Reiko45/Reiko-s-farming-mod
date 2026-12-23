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

/**
 * A Reindeer Sled: a slatted deck on eight posts over two long iron-shod runners that sweep up and back over the front, side
 * rails, a curved dashboard leaning forward over the runners' curls (with a row of Sleigh Bells on it if it has them), a padded
 * bench for two with a backrest, and a lidded box behind the bench.
 *
 * <p>Drawn as the Farm Wagon is (see {@link FarmWagonModel}): facing +z, with -y up, the origin on the ground under its middle.
 */
public class ReindeerSledModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("reindeer_sled"), "main");
    /** Where the traces are buckled to the foot of the dashboard: how far out, up and forward, in blocks, in the sled's own frame. */
    public static final float TRACE_SIDE = 0.5F;
    public static final float TRACE_HEIGHT = 0.4F;
    public static final float TRACE_FORWARD = 1.0F;
    /** Where on the sled's texture the leather of the traces is, in pixels: a patch 8 wide and 4 high. */
    public static final int STRAP_U = 120;
    public static final int STRAP_V = 5;
    public static final int TEXTURE_WIDTH = 128;
    public static final int TEXTURE_HEIGHT = 256;

    private final ModelPart root;
    private final ModelPart bells;

    public ReindeerSledModel(ModelPart root) {
        this.root = root;
        this.bells = root.getChild("dash").getChild("bells");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The runners on the ground, each curling up over the front and back over itself.
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            PartDefinition runner = root.addOrReplaceChild(name + "_runner", CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-0.5F, -1.0F, -18.0F, 1.0F, 1.0F, 36.0F),
                    PartPose.offset(side * 8.6F, 0.0F, 0.0F));
            PartDefinition curl = runner.addOrReplaceChild("curl", CubeListBuilder.create()
                            .texOffs(102, 0).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 1.0F, 6.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 18.0F, 1.2F, 0.0F, 0.0F));
            curl.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(86, 184).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 1.0F, 5.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 1.2F, 0.0F, 0.0F));
        }
        // The deck on its posts, the side rails, the bench, and the box behind.
        CubeListBuilder body = CubeListBuilder.create()
                .texOffs(0, 109).addBox(-9.0F, -5.0F, -17.0F, 18.0F, 1.0F, 32.0F)
                .texOffs(0, 37).addBox(-10.0F, -9.0F, -17.0F, 1.0F, 4.0F, 32.0F)
                .texOffs(0, 33).mirror().texOffs(0, 73).addBox(9.0F, -9.0F, -17.0F, 1.0F, 4.0F, 32.0F).mirror(false)
                .texOffs(52, 168).addBox(-9.0F, -8.0F, -7.0F, 18.0F, 3.0F, 7.0F)
                .texOffs(50, 142).addBox(-8.0F, -12.0F, -17.0F, 16.0F, 7.0F, 8.0F)
                // The box's lid, the rails along the tops of the sides, the bench's cushion, a rolled blanket, and a lantern.
                .texOffs(0, 168).addBox(-8.5F, -13.0F, -17.5F, 17.0F, 1.0F, 9.0F)
                .texOffs(0, 142).addBox(-10.5F, -9.75F, -8.0F, 2.0F, 1.0F, 23.0F)
                .texOffs(0, 142).addBox(8.5F, -9.75F, -8.0F, 2.0F, 1.0F, 23.0F)
                .texOffs(0, 178).addBox(-8.5F, -9.0F, -6.5F, 17.0F, 1.0F, 6.75F)
                .texOffs(86, 178).addBox(-7.0F, -15.5F, -15.0F, 14.0F, 2.5F, 3.0F)
                .texOffs(120, 0).addBox(9.0F, -13.0F, 12.0F, 2.0F, 3.0F, 2.0F);
        for (int side = -1; side <= 1; side += 2) {
            for (float z : new float[] {-14.0F, -4.0F, 6.0F, 14.0F}) {
                body.texOffs(120, 9).addBox(side * 8.5F - 0.5F, -4.0F, z - 0.5F, 1.0F, 3.0F, 1.0F);
            }
        }
        root.addOrReplaceChild("body", body, PartPose.ZERO);
        root.addOrReplaceChild("backrest", CubeListBuilder.create()
                        .texOffs(48, 178).addBox(-9.0F, -7.0F, -1.0F, 18.0F, 7.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, -7.0F, 0.2F, 0.0F, 0.0F));
        // The dashboard leans forward from the front of the deck; the bells hang across its front.
        PartDefinition dash = root.addOrReplaceChild("dash", CubeListBuilder.create()
                        .texOffs(50, 157).addBox(-9.0F, -10.0F, 0.0F, 18.0F, 10.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 15.0F, -0.35F, 0.0F, 0.0F));
        CubeListBuilder bells = CubeListBuilder.create();
        for (float x : new float[] {-7.5F, -5.0F, -2.5F, 0.0F, 2.5F, 5.0F, 7.5F}) {
            bells.texOffs(124, 9).addBox(x - 0.5F, -8.5F + Math.abs(x) * 0.2F, 1.0F, 1.0F, 1.0F, 1.0F);
        }
        dash.addOrReplaceChild("bells", bells, PartPose.ZERO);
        return LayerDefinition.create(mesh, TEXTURE_WIDTH, TEXTURE_HEIGHT);
    }

    public void setupAnim(boolean hasBells) {
        bells.visible = hasBells;
    }

    public void render(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        root.render(pose, buffer, light, overlay);
    }
}
