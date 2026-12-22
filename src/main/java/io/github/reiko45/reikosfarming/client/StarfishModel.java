package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.StarfishEntity;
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
 * A starfish: five arms with rows of knobs down them, which curl up at the tips one after another. One it has lost is a stub till it has grown
 * back. It's drawn lying on the ground, and its renderer sets it flat on whatever it's holding on to. Texture 64x32.
 */
public class StarfishModel extends HierarchicalModel<StarfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("starfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.3F;

    private final ModelPart[] arms = new ModelPart[StarfishEntity.ARMS];
    private final ModelPart[] mids = new ModelPart[StarfishEntity.ARMS];
    private final ModelPart[] tips = new ModelPart[StarfishEntity.ARMS];
    private final ModelPart root;

    public StarfishModel(ModelPart root) {
        this.root = root;
        for (int arm = 0; arm < StarfishEntity.ARMS; arm++) {
            arms[arm] = root.getChild("body").getChild("arm_" + arm);
            mids[arm] = arms[arm].getChild("mid");
            tips[arm] = mids[arm].getChild("tip");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.625F, -3.5F, 7.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.425F, -0.1F))
                        .texOffs(18, 11).addBox(-2.0F, -3.8F, -2.0F, 4.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        for (int arm = 0; arm < StarfishEntity.ARMS; arm++) {
            float turn = 72.0F * arm * Mth.DEG_TO_RAD;
            PartDefinition root = body.addOrReplaceChild("arm_" + arm, CubeListBuilder.create()
                            .texOffs(28, 0).addBox(-2.5F, -2.8F, -4.9F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(-Mth.sin(turn) * 2.2F, 0.0F, -Mth.cos(turn) * 2.2F, 0.0F, turn, 0.0F));
            PartDefinition mid = root.addOrReplaceChild("mid", CubeListBuilder.create()
                            .texOffs(0, 11).addBox(-2.0F, -2.55F, -4.4F, 4.0F, 3.0F, 5.0F, new CubeDeformation(-0.165F, -0.415F, -0.365F)),
                    PartPose.offset(0.0F, 0.0F, -4.4F));
            mid.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(50, 0).addBox(-1.5F, -1.75F, -3.4F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.25F, -0.4F)),
                    PartPose.offset(0.0F, 0.0F, -3.9F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(StarfishEntity starfish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + starfish.getId() * 23.0F;
        for (int arm = 0; arm < StarfishEntity.ARMS; arm++) {
            // resetPose leaves scale alone.
            float size = starfish.hasArm(arm) ? 1.0F : 0.38F;
            arms[arm].xScale = size;
            arms[arm].yScale = size;
            arms[arm].zScale = size;
            float curl = 0.5F + 0.5F * Mth.sin(age * 0.021F + arm * 2.6F);
            mids[arm].xRot = -0.12F * curl;
            mids[arm].yRot = Mth.sin(age * 0.013F + arm * 1.7F) * 0.18F;
            tips[arm].xRot = -0.38F * curl * curl;
            tips[arm].yRot = Mth.sin(age * 0.013F + arm * 1.7F - 0.8F) * 0.25F;
        }
    }
}
