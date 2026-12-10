package io.github.reiko45.reikosfarming.client;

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
 * A harvester header: a pan three blocks wide with a cutter bar along its front edge, walls at the back and sides, a reel
 * of four bats that turns as it goes and sweeps the crops in, and a bin behind for what it picks. A beam across the
 * front carries it on a short tongue from the tow ball. See {@link AttachmentModel} for how it's placed and raised.
 */
public class HarvesterModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("harvester"), "main");
    private static final int BATS = 4;

    private final ModelPart reel;

    public HarvesterModel(ModelPart root) {
        super(root);
        this.reel = frame().getChild("reel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the harvester.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, the tongue, and the beam across the front of the header.
                .texOffs(108, 42).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(108, 49).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 7.0F)
                .texOffs(0, 27).addBox(-23.0F, -2.0F, -10.0F, 46.0F, 3.0F, 3.0F)
                // The pan, on the ground, with the cutter bar along its front edge.
                .texOffs(0, 0).addBox(-22.0F, 8.0F, -26.0F, 44.0F, 2.0F, 16.0F)
                .texOffs(0, 33).addBox(-22.0F, 9.0F, -10.0F, 44.0F, 1.0F, 2.0F)
                // The back wall, the two side walls up to the beam, and the bin behind.
                .texOffs(0, 18).addBox(-22.0F, 0.0F, -27.0F, 44.0F, 8.0F, 1.0F)
                .texOffs(0, 42).addBox(22.0F, -2.0F, -26.0F, 1.0F, 12.0F, 19.0F)
                .texOffs(0, 42).addBox(-23.0F, -2.0F, -26.0F, 1.0F, 12.0F, 19.0F)
                .texOffs(40, 42).addBox(-12.0F, -4.0F, -37.0F, 24.0F, 12.0F, 10.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The reel turns on an axle between the side walls, its bats just clear of the pan.
        PartDefinition reel = frame.addOrReplaceChild("reel", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-21.0F, -1.0F, -1.0F, 42.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 2.0F, -16.0F));
        for (int i = 0; i < BATS; i++) {
            reel.addOrReplaceChild("bat_" + i, CubeListBuilder.create()
                    .texOffs(0, 40).addBox(-21.0F, -6.0F, -0.5F, 42.0F, 1.0F, 1.0F)
                    .texOffs(108, 58).addBox(-20.0F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                    .texOffs(108, 58).addBox(19.0F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.rotation(i * Mth.HALF_PI, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(float lift, float spin) {
        super.setupAnim(lift, spin);
        reel.xRot = -spin; // the top of the reel moves towards the tractor, sweeping crops back onto the cutter
    }
}
