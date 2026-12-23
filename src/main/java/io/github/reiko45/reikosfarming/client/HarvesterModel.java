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
 * A harvester header: a pan three blocks wide (five with its wings) with a cutter bar along its front edge, walls at the
 * back and sides, a reel of four bats that turns as it goes and sweeps the crops in, and a bin behind for what it picks. A beam across the
 * front carries it on a short tongue from the tow ball. See {@link AttachmentModel} for how it's placed and raised.
 */
public class HarvesterModel extends AttachmentModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("harvester"), "main");
    private static final int BATS = 4;

    private final ModelPart reel;
    private final ModelPart sideWalls;
    private final ModelPart leftReel;
    private final ModelPart rightReel;

    public HarvesterModel(ModelPart root) {
        super(root);
        this.reel = frame().getChild("reel");
        this.sideWalls = frame().getChild("side_walls");
        this.leftReel = wing(1).getChild("reel");
        this.rightReel = wing(-1).getChild("reel");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Boxes below are given relative to the hitch: subtract (0, HITCH_Y, HITCH_Z) from a position on the harvester.
        PartDefinition frame = root.addOrReplaceChild("frame", CubeListBuilder.create()
                // The coupler on the ball, the tongue, and the beam across the front of the header.
                .texOffs(108, 66).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(90, 58).addBox(-1.0F, -1.0F, -8.0F, 2.0F, 2.0F, 7.0F)
                .texOffs(0, 88).addBox(-22.0F, -2.0F, -10.0F, 44.0F, 3.0F, 3.0F)
                // The pan, on the ground, with the cutter bar along its front edge.
                .texOffs(0, 31).addBox(-22.0F, 8.0F, -26.0F, 44.0F, 2.0F, 16.0F)
                .texOffs(0, 102).addBox(-22.0F, 9.0F, -10.0F, 44.0F, 1.0F, 2.0F)
                // The back wall, and the bin behind.
                .texOffs(0, 79).addBox(-22.0F, 0.0F, -27.0F, 44.0F, 8.0F, 1.0F)
                .texOffs(40, 0).addBox(-12.0F, -4.0F, -37.0F, 24.0F, 12.0F, 10.0F)
                // The bin's lid, its two hinges, a lamp at each back corner, and the gearbox and guard over the reel's drive.
                .texOffs(0, 67).addBox(-12.5F, -5.0F, -37.5F, 25.0F, 1.0F, 11.0F)
                .texOffs(74, 98).addBox(-8.0F, -5.5F, -27.5F, 3.0F, 2.0F, 1.5F)
                .texOffs(74, 98).addBox(5.0F, -5.5F, -27.5F, 3.0F, 2.0F, 1.5F)
                .texOffs(92, 101).addBox(-11.5F, -3.0F, -37.5F, 2.5F, 2.0F, 1.0F)
                .texOffs(92, 101).addBox(9.0F, -3.0F, -37.5F, 2.5F, 2.0F, 1.0F)
                .texOffs(108, 58).addBox(-3.0F, -3.5F, -9.5F, 6.0F, 4.0F, 4.0F),
                PartPose.offset(0.0F, HITCH_Y, HITCH_Z));
        // The two side walls up to the beam. With wings on, the wings' own walls close the ends instead.
        frame.addOrReplaceChild("side_walls", CubeListBuilder.create()
                .texOffs(0, 0).addBox(22.0F, -2.0F, -26.0F, 1.0F, 12.0F, 19.0F)
                .texOffs(0, 0).addBox(-23.0F, -2.0F, -26.0F, 1.0F, 12.0F, 19.0F),
                PartPose.ZERO);
        // The reel turns on an axle between the side walls, its bats just clear of the pan.
        PartDefinition reel = frame.addOrReplaceChild("reel", CubeListBuilder.create()
                .texOffs(38, 94).addBox(-21.0F, -1.0F, -1.0F, 42.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 2.0F, -16.0F));
        for (int i = 0; i < BATS; i++) {
            reel.addOrReplaceChild("bat_" + i, CubeListBuilder.create()
                    .texOffs(0, 105).addBox(-21.0F, -6.0F, -0.5F, 42.0F, 1.0F, 1.0F)
                    .texOffs(124, 66).addBox(-20.0F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                    .texOffs(124, 66).addBox(19.0F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                    PartPose.rotation(i * Mth.HALF_PI, 0.0F, 0.0F));
        }
        // The wings: a block more of header each side, hinged at the pan's ends: pan, cutter bar, back wall, beam, a
        // side wall to close the end, and a length of reel that turns with the middle one.
        for (int side = 1; side >= -1; side -= 2) {
            float in = Math.min(0.0F, side * WING_SPAN); // the wing's inner edge in x, whichever side it's on
            PartDefinition wing = frame.addOrReplaceChild(side > 0 ? "left_wing" : "right_wing", CubeListBuilder.create()
                    .texOffs(0, 49).addBox(in, -1.0F, -26.0F, WING_SPAN, 2.0F, 16.0F)
                    .texOffs(92, 98).addBox(in, 0.0F, -10.0F, WING_SPAN, 1.0F, 2.0F)
                    .texOffs(90, 49).addBox(in, -9.0F, -27.0F, WING_SPAN, 8.0F, 1.0F)
                    .texOffs(0, 94).addBox(in, -11.0F, -10.0F, WING_SPAN, 3.0F, 3.0F)
                    .texOffs(0, 0).addBox(side > 0 ? WING_SPAN : -WING_SPAN - 1.0F, -11.0F, -26.0F, 1.0F, 12.0F, 19.0F),
                    PartPose.offset(side * HINGE_X, 9.0F, 0.0F));
            PartDefinition wingReel = wing.addOrReplaceChild("reel", CubeListBuilder.create()
                    .texOffs(38, 98).addBox(in, -1.0F, -1.0F, WING_SPAN, 2.0F, 2.0F),
                    PartPose.offset(0.0F, -7.0F, -16.0F));
            for (int i = 0; i < BATS; i++) {
                wingReel.addOrReplaceChild("bat_" + i, CubeListBuilder.create()
                        .texOffs(92, 104).addBox(in, -6.0F, -0.5F, WING_SPAN, 1.0F, 1.0F)
                        .texOffs(124, 66).addBox(side * 13.0F - 0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                        PartPose.rotation(i * Mth.HALF_PI, 0.0F, 0.0F));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(float lift, float spin, boolean wings) {
        super.setupAnim(lift, spin, wings);
        reel.xRot = -spin; // the top of the reel moves towards the tractor, sweeping crops back onto the cutter
        leftReel.xRot = -spin;
        rightReel.xRot = -spin;
        sideWalls.visible = !wings;
    }
}
