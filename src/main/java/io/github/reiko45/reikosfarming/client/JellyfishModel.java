package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.JellyfishEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A jellyfish: a clear bell with a scalloped rim, frilled arms and trailing tentacles, which each kind has more or less of: the moon jelly
 * a wide, flat bell and hardly a tentacle, the lion's mane a great skirt of them, and the blue blubber none, but a bunch of stout clubs. It
 * squeezes its bell to swim, and everything under it follows a little after. The Jellyfish Lamp has one in it too. Texture 128x64.
 */
public class JellyfishModel extends HierarchicalModel<JellyfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("jellyfish"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.7F;
    /** A sheet is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private final ModelPart[] frills = new ModelPart[4];
    private final ModelPart[] frillEnds = new ModelPart[4];
    private final ModelPart[] tentacles = new ModelPart[8];
    private final ModelPart[] tentacleEnds = new ModelPart[8];
    private final ModelPart[] clubs = new ModelPart[8];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart bell;

    public JellyfishModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.body = root.getChild("body");
        this.bell = body.getChild("bell");
        for (int arm = 0; arm < frills.length; arm++) {
            frills[arm] = body.getChild("frill_" + arm);
            frillEnds[arm] = frills[arm].getChild("end");
        }
        for (int arm = 0; arm < tentacles.length; arm++) {
            tentacles[arm] = body.getChild("tentacle_" + arm);
            tentacleEnds[arm] = tentacles[arm].getChild("end");
            clubs[arm] = body.getChild("club_" + arm);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 10.0F, 0.0F));
        body.addOrReplaceChild("bell", CubeListBuilder.create()
                        .texOffs(48, 0).addBox(-5.5F, -6.3F, -5.5F, 11.0F, 7.0F, 11.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(0, 34).addBox(-4.5F, -7.7F, -4.5F, 9.0F, 2.0F, 9.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F))
                        .texOffs(0, 19).addBox(-7.0F, -4.4F, -5.0F, 14.0F, 5.0F, 10.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(0, 0).addBox(-5.0F, -4.375F, -7.0F, 10.0F, 5.0F, 14.0F, new CubeDeformation(-0.33F, -0.355F, -0.23F))
                        .texOffs(48, 19).addBox(-6.0F, 0.25F, -6.0F, 12.0F, 2.0F, 12.0F, new CubeDeformation(-0.2F, -0.05F, -0.2F))
                        .texOffs(36, 34).addBox(-4.5F, -4.6F, -4.5F, 9.0F, 0.0F, 9.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // Four frilled arms round its mouth, and tentacles hanging from its rim; or, on a blue blubber, a bunch of clubs.
        for (int arm = 0; arm < 4; arm++) {
            float turn = (45.0F + 90.0F * arm) * Mth.DEG_TO_RAD;
            PartDefinition frill = body.addOrReplaceChild("frill_" + arm, CubeListBuilder.create()
                            .texOffs(96, 19).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 9.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(-Mth.sin(turn) * 1.8F, 0.4F, -Mth.cos(turn) * 1.8F, 0.0F, turn, 0.0F));
            frill.addOrReplaceChild("end", CubeListBuilder.create()
                            .texOffs(106, 19).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 9.0F, 0.0F, ONE_FACE),
                    PartPose.offset(0.0F, 9.0F, 0.0F));
        }
        for (int arm = 0; arm < 8; arm++) {
            float turn = 45.0F * arm * Mth.DEG_TO_RAD;
            PartDefinition tentacle = body.addOrReplaceChild("tentacle_" + arm, CubeListBuilder.create()
                            .texOffs(92, 0).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 12.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(-Mth.sin(turn) * 5.4F, 0.6F, -Mth.cos(turn) * 5.4F, 0.0F, turn, 0.0F));
            tentacle.addOrReplaceChild("end", CubeListBuilder.create()
                            .texOffs(102, 0).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 12.0F, 0.0F, ONE_FACE),
                    PartPose.offset(0.0F, 12.0F, 0.0F));
            float between = turn + 22.5F * Mth.DEG_TO_RAD;
            body.addOrReplaceChild("club_" + arm, CubeListBuilder.create()
                            .texOffs(112, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                            .texOffs(92, 12).addBox(-1.0F, 6.6F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(-Mth.sin(between) * 2.9F, 0.2F, -Mth.cos(between) * 2.9F, -0.12F, between, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** What a kind's shaped like: its bell, against the model's, how long its tentacles and its frills are, and whether it has clubs. */
    private record Shape(float wide, float tall, float tentacles, float frills, boolean clubs) {
        static Shape of(JellyfishEntity.Kind kind) {
            return switch (kind) {
                case MOON -> new Shape(1.12F, 0.72F, 0.45F, 0.65F, false);
                case SEA_NETTLE -> new Shape(0.95F, 1.0F, 1.0F, 1.25F, false);
                case BLUE_BLUBBER -> new Shape(0.95F, 1.15F, 0.0F, 0.0F, true);
                case LIONS_MANE -> new Shape(1.2F, 0.8F, 1.15F, 0.95F, false);
                case CRYSTAL -> new Shape(0.9F, 0.85F, 0.7F, 0.45F, false);
            };
        }
    }

    @Override
    public void setupAnim(JellyfishEntity jellyfish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float partialTick = ageInTicks - jellyfish.tickCount;
        pose(jellyfish.getKind(), jellyfish.getPulse(partialTick), ageInTicks + jellyfish.getId() * 13.0F);
        if (!jellyfish.isInWater()) {
            // Out of the water it's a puddle.
            body.y = 23.6F;
            body.xRot = 0.0F;
            body.zRot = 0.0F;
            bell.yScale *= 0.45F;
            for (ModelPart[] hanging : new ModelPart[][] {frills, tentacles, clubs}) {
                for (ModelPart part : hanging) {
                    part.visible = false;
                }
            }
        }
    }

    /** Sets it as a {@code kind}, {@code pulse} of the way through a beat of its bell (1 is at rest). */
    public void pose(JellyfishEntity.Kind kind, float pulse, float age) {
        pose(kind, pulse, age, Float.MAX_VALUE);
    }

    /** As above, with what trails after it no longer than {@code longest}, 1 being a block and a half: for a glass. */
    public void pose(JellyfishEntity.Kind kind, float pulse, float age, float longest) {
        root.getAllParts().forEach(ModelPart::resetPose);
        Shape shape = Shape.of(kind);
        // Quickly in, and slowly out again.
        float squeeze = (float) (pulse < 0.3F ? Mth.smoothstep(pulse / 0.3F) : 1.0 - Mth.smoothstep((pulse - 0.3F) / 0.7F));
        body.xRot = Mth.sin(age * 0.031F) * 0.13F;
        body.zRot = Mth.cos(age * 0.027F) * 0.13F;
        bell.xScale = shape.wide * (1.0F - 0.22F * squeeze);
        bell.zScale = bell.xScale;
        bell.yScale = shape.tall * (1.0F + 0.2F * squeeze);
        for (int arm = 0; arm < frills.length; arm++) {
            ModelPart frill = frills[arm];
            frill.visible = shape.frills > 0.0F;
            frill.yScale = Math.min(shape.frills, longest);
            frill.xRot = Mth.sin(age * 0.06F + arm * 1.6F) * 0.12F - 0.1F * squeeze;
            frill.zRot = Mth.cos(age * 0.05F + arm) * 0.08F;
            frillEnds[arm].xRot = Mth.sin(age * 0.06F + arm * 1.6F - 1.0F) * 0.2F;
        }
        for (int arm = 0; arm < tentacles.length; arm++) {
            ModelPart tentacle = tentacles[arm];
            tentacle.visible = shape.tentacles > 0.0F;
            tentacle.yScale = Math.min(shape.tentacles, longest);
            tentacle.x *= bell.xScale;
            tentacle.z *= bell.xScale;
            tentacle.xRot = -0.12F + 0.3F * squeeze + Mth.sin(age * 0.05F + arm * 0.8F) * 0.07F;
            tentacle.zRot = Mth.sin(age * 0.04F + arm * 1.3F) * 0.07F;
            tentacleEnds[arm].xRot = -0.2F * squeeze + Mth.sin(age * 0.05F + arm * 0.8F - 1.1F) * 0.16F;
            ModelPart club = clubs[arm];
            club.visible = shape.clubs;
            club.xRot += 0.25F * squeeze + Mth.sin(age * 0.07F + arm * 0.9F) * 0.06F;
        }
    }
}
