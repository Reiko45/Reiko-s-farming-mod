package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinEntity;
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
 * A sea urchin: a round shell, and spines standing out from it all the way round, each of which moves by itself. There are two of them: the
 * ordinary kind, thick with short spines, and the long-spined one, all knitting needles. Texture 64x32.
 */
public class SeaUrchinModel extends HierarchicalModel<SeaUrchinEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sea_urchin"), "main");
    public static final ModelLayerLocation LONG_LAYER = new ModelLayerLocation(ReikosFarming.id("sea_urchin"), "long");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;
    /** How far from the middle the spines start. */
    private static final float IN = 2.6F;
    private static final float THICK = 0.75F;
    private static final float THIN = 0.5F;
    /** Each spine: how far it leans over, which way, how long it is, and where it is in the texture. */
    private static final float[][] SHORT_SPINES = {
            {0.008F, -0.063F, 3.44F, 48, 0}, {0.383F, 0.549F, 3.08F, 48, 0}, {0.421F, 0.930F, 3.31F, 48, 0}, {0.449F, 2.554F, 3.56F, 48, 0},
            {0.356F, 3.222F, 3.77F, 48, 0}, {0.384F, 4.629F, 4.04F, 44, 0}, {0.403F, 5.242F, 3.81F, 48, 0}, {0.746F, 0.210F, 3.71F, 48, 0},
            {0.616F, 0.581F, 4.04F, 44, 0}, {0.739F, 1.564F, 4.05F, 44, 0}, {0.776F, 1.936F, 3.47F, 48, 0}, {0.690F, 2.900F, 4.12F, 44, 0},
            {0.628F, 3.233F, 3.16F, 48, 0}, {0.784F, 4.016F, 3.52F, 48, 0}, {0.664F, 4.429F, 3.61F, 48, 0}, {0.673F, 5.313F, 3.70F, 48, 0},
            {0.773F, 5.675F, 3.82F, 48, 0}, {1.114F, 0.345F, 4.19F, 44, 0}, {0.989F, 0.524F, 4.03F, 44, 0}, {1.123F, 1.320F, 3.68F, 48, 0},
            {0.998F, 1.501F, 4.00F, 48, 0}, {1.011F, 2.193F, 3.08F, 48, 0}, {1.138F, 2.502F, 3.11F, 48, 0}, {1.034F, 3.214F, 3.18F, 48, 0},
            {1.098F, 3.334F, 4.05F, 44, 0}, {1.071F, 3.999F, 3.05F, 48, 0}, {1.020F, 4.402F, 4.06F, 44, 0}, {1.051F, 5.190F, 4.20F, 44, 0},
            {0.974F, 5.271F, 3.72F, 48, 0}, {0.996F, 5.929F, 3.49F, 48, 0}, {1.318F, 0.027F, 2.44F, 52, 0}, {1.346F, 0.761F, 3.32F, 48, 0},
            {1.358F, 0.993F, 2.84F, 52, 0}, {1.406F, 1.576F, 2.97F, 52, 0}, {1.402F, 1.809F, 3.30F, 48, 0}, {1.368F, 2.470F, 3.09F, 48, 0},
            {1.344F, 2.630F, 3.34F, 48, 0}, {1.389F, 3.371F, 2.41F, 52, 0}, {1.394F, 3.570F, 2.42F, 52, 0}, {1.404F, 4.291F, 2.46F, 52, 0},
            {1.374F, 4.519F, 3.05F, 48, 0}, {1.417F, 5.126F, 3.11F, 48, 0}, {1.301F, 5.271F, 3.05F, 48, 0}, {1.335F, 6.170F, 2.84F, 52, 0},
            {1.688F, 0.022F, 2.75F, 52, 0}, {1.696F, 0.680F, 2.97F, 52, 0}, {1.698F, 0.919F, 3.14F, 48, 0}, {1.732F, 1.578F, 3.11F, 48, 0},
            {1.670F, 1.888F, 3.17F, 48, 0}, {1.664F, 2.596F, 2.82F, 52, 0}, {1.648F, 2.947F, 2.71F, 52, 0}, {1.780F, 3.585F, 2.82F, 52, 0},
            {1.660F, 3.952F, 2.72F, 52, 0}, {1.789F, 4.628F, 2.83F, 52, 0}, {1.652F, 4.767F, 2.91F, 52, 0}, {1.775F, 5.484F, 3.20F, 48, 0},
            {1.680F, 5.724F, 3.17F, 48, 0}
    };
    private static final float[][] LONG_SPINES = {
            {-0.063F, -0.042F, 8.69F, 48, 0}, {0.426F, 0.526F, 7.95F, 52, 0}, {0.421F, 1.151F, 7.10F, 52, 0}, {0.343F, 3.126F, 7.24F, 52, 0},
            {0.479F, 3.752F, 7.32F, 52, 0}, {0.443F, 5.588F, 9.46F, 20, 0}, {0.801F, 0.019F, 9.54F, 20, 0}, {0.885F, 1.069F, 7.75F, 52, 0},
            {0.751F, 1.485F, 7.80F, 52, 0}, {0.763F, 2.825F, 8.51F, 48, 0}, {0.797F, 3.175F, 8.42F, 48, 0}, {0.741F, 4.215F, 7.54F, 52, 0},
            {0.807F, 4.756F, 7.82F, 52, 0}, {0.812F, 5.911F, 7.78F, 52, 0}, {1.236F, 0.071F, 7.63F, 52, 0}, {1.205F, 0.960F, 9.28F, 20, 0},
            {1.162F, 1.312F, 9.55F, 20, 0}, {1.185F, 2.107F, 8.97F, 48, 0}, {1.198F, 2.430F, 7.10F, 52, 0}, {1.248F, 3.496F, 8.49F, 48, 0},
            {1.166F, 3.860F, 8.81F, 48, 0}, {1.214F, 4.735F, 8.19F, 48, 0}, {1.280F, 5.108F, 8.23F, 48, 0}, {1.121F, 6.008F, 8.82F, 48, 0},
            {1.639F, 0.035F, 7.31F, 52, 0}, {1.529F, 0.996F, 6.99F, 56, 0}, {1.543F, 1.282F, 5.95F, 60, 0}, {1.471F, 2.352F, 7.20F, 52, 0},
            {1.505F, 2.704F, 6.41F, 56, 0}, {1.475F, 3.929F, 6.53F, 56, 0}, {1.619F, 4.201F, 7.30F, 52, 0}, {1.510F, 5.323F, 6.46F, 56, 0},
            {1.619F, 5.551F, 7.59F, 52, 0}
    };

    private final ModelPart root;
    private final ModelPart[] spines;

    public SeaUrchinModel(ModelPart root, boolean longSpined) {
        this.root = root;
        ModelPart body = root.getChild("body");
        spines = new ModelPart[(longSpined ? LONG_SPINES : SHORT_SPINES).length];
        for (int spine = 0; spine < spines.length; spine++) {
            spines[spine] = body.getChild("spine_" + spine);
        }
    }

    public static LayerDefinition createShortLayer() {
        return createLayer(21.2F, CubeListBuilder.create()
                .texOffs(20, 0).addBox(-3.0F, -1.9F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                .texOffs(0, 0).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)), SHORT_SPINES, THICK);
    }

    public static LayerDefinition createLongLayer() {
        return createLayer(21.0F, CubeListBuilder.create()
                .texOffs(24, 0).addBox(-3.0F, -1.9F, -3.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                .texOffs(0, 0).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 6.0F, 5.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F)), LONG_SPINES, THIN);
    }

    private static LayerDefinition createLayer(float height, CubeListBuilder shell, float[][] table, float thick) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", shell, PartPose.offset(0.0F, height, 0.0F));
        for (int spine = 0; spine < table.length; spine++) {
            float[] one = table[spine];
            float tall = one[2];
            // Its texture is a whole number of dots long, drawn in a little to fit.
            int dots = Mth.ceil(tall);
            float grow = (tall - dots) / 2.0F;
            float grown = (thick - 1.0F) / 2.0F;
            body.addOrReplaceChild("spine_" + spine, CubeListBuilder.create().texOffs((int) one[3], (int) one[4])
                            .addBox(-0.5F, -tall - IN + grow, -0.5F, 1.0F, dots, 1.0F, new CubeDeformation(grown, grow, grown)),
                    PartPose.rotation(one[0], one[1], 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SeaUrchinEntity urchin, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float age = ageInTicks + urchin.getId() * 29.0F;
        // Under water they're feeling about all the time, never two of them the same way.
        float much = urchin.isInWater() ? 0.09F : 0.015F;
        for (int spine = 0; spine < spines.length; spine++) {
            spines[spine].xRot += Mth.sin(age * 0.06F + spine * 1.9F) * much;
            spines[spine].yRot += Mth.sin(age * 0.05F + spine * 2.7F) * much;
        }
    }
}
