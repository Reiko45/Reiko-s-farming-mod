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
 * The models of the tractor's upgrades, the Front Tank and the Tractor Toolbox. Drawn as the attachments are (see
 * {@link AttachmentModel}): facing +z, the way the tractor faces, with -y up, the origin at the foot of the upgrade's
 * middle.
 */
public class UpgradeModel {
    public static final ModelLayerLocation FRONT_TANK = new ModelLayerLocation(ReikosFarming.id("front_tank"), "main");
    public static final ModelLayerLocation TOOLBOX = new ModelLayerLocation(ReikosFarming.id("tractor_toolbox"), "main");
    /** The front tank's sight gauge: how tall its fuel column is when full, in pixels. */
    private static final float GAUGE_HEIGHT = 8.0F;

    private final ModelPart root;
    /** The fuel column in the front tank's sight gauge, scaled to how full it is; null for the toolbox. */
    private final ModelPart gauge;

    public UpgradeModel(ModelPart root) {
        this.root = root;
        this.gauge = root.hasChild("gauge") ? root.getChild("gauge") : null;
    }

    /**
     * A Front Tank: a tank 14 pixels wide on a cradle, a filler cap on top, a sight gauge down its front, and two arms
     * back to the tractor's front weight bracket. The tractor's nose is 6 pixels behind the origin.
     */
    public static LayerDefinition createFrontTankLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("tank", CubeListBuilder.create()
                // The tank, its two straps, and the filler neck and cap.
                .texOffs(0, 0).addBox(-7.0F, -15.0F, -4.0F, 14.0F, 11.0F, 8.0F)
                .texOffs(0, 34).addBox(-7.5F, -15.5F, -1.5F, 15.0F, 12.0F, 1.0F)
                .texOffs(0, 34).addBox(-7.5F, -15.5F, 2.0F, 15.0F, 12.0F, 1.0F)
                .texOffs(42, 19).addBox(-2.0F, -16.0F, -2.0F, 4.0F, 1.0F, 4.0F)
                .texOffs(52, 24).addBox(-1.5F, -17.0F, -1.5F, 3.0F, 1.0F, 3.0F)
                // The cradle under it, and the arms back to the tractor.
                .texOffs(0, 47).addBox(-6.0F, -4.0F, -3.5F, 12.0F, 1.0F, 7.0F)
                .texOffs(42, 24).addBox(-6.0F, -8.0F, -6.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(42, 24).addBox(4.0F, -8.0F, -6.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(52, 28).addBox(-6.0F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F)
                .texOffs(52, 28).addBox(4.0F, -6.0F, -3.5F, 2.0F, 2.0F, 2.0F)
                // The sight gauge's frame on the front.
                .texOffs(44, 0).addBox(-1.5F, -14.0F, 4.0F, 3.0F, 10.0F, 1.0F)
                // The dished ends of the tank, the swell of its front either side of the gauge, and the pipe from its foot.
                .texOffs(0, 19).addBox(-7.4F, -14.0F, -3.0F, 14.8F, 9.0F, 6.0F)
                .texOffs(52, 0).addBox(-6.0F, -14.0F, 3.5F, 4.0F, 9.0F, 1.0F)
                .texOffs(52, 0).addBox(2.0F, -14.0F, 3.5F, 4.0F, 9.0F, 1.0F)
                .texOffs(42, 29).addBox(-6.5F, -4.5F, 3.0F, 1.0F, 1.0F, 2.0F),
                PartPose.ZERO);
        // The fuel column inside the gauge glass: its foot at the bottom of the glass, scaled up from there.
        root.addOrReplaceChild("gauge", CubeListBuilder.create()
                .texOffs(52, 10).addBox(-0.5F, -GAUGE_HEIGHT, 0.0F, 1.0F, GAUGE_HEIGHT, 1.0F),
                PartPose.offset(0.0F, -5.0F, 4.3F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** A Tractor Toolbox: a lidded steel box 16 pixels wide and 7 deep, with a handle and two latches on its lid. */
    public static LayerDefinition createToolboxLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("box", CubeListBuilder.create()
                // The box, its lid, and a strip of trim round its foot.
                .texOffs(0, 0).addBox(-8.0F, -6.0F, -3.5F, 16.0F, 6.0F, 7.0F)
                .texOffs(0, 26).addBox(-8.5F, -8.5F, -4.0F, 17.0F, 2.5F, 8.0F)
                .texOffs(0, 37).addBox(-8.25F, -1.0F, -3.75F, 16.5F, 1.0F, 7.5F)
                // The handle on top, and the latches down the back (the side you open it from).
                .texOffs(56, 4).addBox(-3.0F, -10.0F, -0.5F, 1.0F, 1.5F, 1.0F)
                .texOffs(56, 4).addBox(2.0F, -10.0F, -0.5F, 1.0F, 1.5F, 1.0F)
                .texOffs(50, 8).addBox(-3.0F, -11.0F, -0.5F, 6.0F, 1.0F, 1.0F)
                .texOffs(50, 4).addBox(-6.0F, -7.5F, -4.5F, 2.0F, 3.0F, 1.0F)
                .texOffs(50, 4).addBox(4.0F, -7.5F, -4.5F, 2.0F, 3.0F, 1.0F)
                // Steel corners up the box, and a plate on its front.
                .texOffs(0, 13).addBox(-8.4F, -6.0F, -3.9F, 1.5F, 5.0F, 7.8F)
                .texOffs(0, 13).addBox(6.9F, -6.0F, -3.9F, 1.5F, 5.0F, 7.8F)
                .texOffs(50, 0).addBox(-3.0F, -5.0F, 3.25F, 6.0F, 3.0F, 0.5F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Poses the front tank's gauge for a tank {@code level} full (0 to 1); does nothing for the toolbox. */
    public void setupAnim(float level) {
        if (gauge != null) {
            gauge.visible = level > 0.0F;
            gauge.yScale = Mth.clamp(level, 0.05F, 1.0F);
        }
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay) {
        root.render(poseStack, buffer, packedLight, packedOverlay);
    }
}
