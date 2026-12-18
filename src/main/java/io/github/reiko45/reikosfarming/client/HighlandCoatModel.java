package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.Cow;

/**
 * A Highland cow's shaggy coat and long horns, drawn over the vanilla cow: laid out like vanilla's cow model (the same parts at the
 * same pivots, and a calf drawn the same way), so it takes the cow's pose and walk straight from it.
 *
 * <ul>
 *   <li>Its head: a shaggy cap of hair over the vanilla head, and a thick forelock hanging down over its eyes. Its horns sweep out
 *       sideways and curl up at the tips (a calf has none yet).</li>
 *   <li>Its body: a long coat over the vanilla body, and a fringe of hair hanging below its belly.</li>
 *   <li>Its legs: shaggy hair down to the knee.</li>
 * </ul>
 */
public class HighlandCoatModel extends QuadrupedModel<Cow> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("highland_coat"), "main");

    private final ModelPart horns;

    public HighlandCoatModel(ModelPart root) {
        // As vanilla's cow model: a calf's head drawn bigger and lower, its body half size.
        super(root, false, 10.0F, 4.0F, 2.0F, 2.0F, 24);
        this.horns = head.getChild("horns");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -6.0F, 8.0F, 8.0F, 6.0F, new CubeDeformation(0.4F))
                        .texOffs(28, 0).addBox(-4.5F, -5.5F, -7.0F, 9.0F, 5.0F, 3.0F),
                PartPose.offset(0.0F, 4.0F, -8.0F));
        // Each horn: a thick base out of the side of the head, a longer middle a little higher, and a tip curling up.
        head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-8.0F, -4.5F, -4.5F, 4.0F, 2.0F, 2.0F)
                        .texOffs(52, 4).addBox(-11.0F, -5.5F, -4.5F, 3.0F, 2.0F, 2.0F)
                        .texOffs(52, 8).addBox(-12.5F, -9.0F, -4.5F, 2.0F, 4.0F, 2.0F)
                        .mirror()
                        .texOffs(52, 0).addBox(4.0F, -4.5F, -4.5F, 4.0F, 2.0F, 2.0F)
                        .texOffs(52, 4).addBox(8.0F, -5.5F, -4.5F, 3.0F, 2.0F, 2.0F)
                        .texOffs(52, 8).addBox(10.5F, -9.0F, -4.5F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        // The body is turned on its side as vanilla's is: its -z face is the belly, so the fringe hangs out past it.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-6.0F, -10.0F, -7.0F, 12.0F, 18.0F, 10.0F, new CubeDeformation(0.5F))
                        .texOffs(0, 44).addBox(-6.5F, -9.0F, -10.0F, 13.0F, 17.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(44, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.45F));
        root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-4.0F, 12.0F, 7.0F));
        root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(4.0F, 12.0F, 7.0F));
        root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-4.0F, 12.0F, -6.0F));
        root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(4.0F, 12.0F, -6.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(Cow cow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(cow, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        horns.visible = !young; // a calf's horns haven't grown yet
    }
}
