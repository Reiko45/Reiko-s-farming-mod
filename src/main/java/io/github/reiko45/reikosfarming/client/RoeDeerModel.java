package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.woodland.RoeDeerEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A roe deer: up goes its head when it hears something, and out go the white hairs on its rump. A doe has no antlers, and nor does a buck in winter. */
class RoeDeerModel extends ForestGrazerModel<RoeDeerEntity> {
    private final ModelPart jaw;
    private final ModelPart[] antlers;
    private final Posture hiding;
    private final Posture alarmed;

    RoeDeerModel(ModelPart root) {
        super(root);
        this.jaw = find("jaw");
        this.antlers = pair("antler");
        this.hiding = new Posture(this).move("neck", 0.0F, 2.0F, 0.0F, 1.1F, 0.0F, 0.0F).turn("head", -1.5F, 0.0F, 0.0F)
                .turn("ear", -0.9F, -0.2F, 0.2F);
        this.alarmed = new Posture(this).move("tail", 0.0F, -0.6F, 0.2F, 0.0F, 0.0F, 0.0F).turn("neck", -0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture lying() {
        return new Posture(this).move("body", 0.0F, 9.2F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 9.4F, -0.6F, -1.5F, 0.0F, 0.0F).turn("front_shin", 3.05F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, 9.0F, -1.4F, -1.35F, 0.25F, 0.0F).turn("hind_shin", 2.88F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).turn("neck", 0.7F, 0.6F, 0.0F).turn("head", 0.4F, 0.6F, 0.0F).turn("ear", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture grazing() {
        return new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.08F, 0.0F, 0.0F).turn("neck", 1.75F, 0.0F, 0.0F)
                .turn("head", -1.0F, 0.0F, 0.0F).move("front_leg", 0.0F, 0.3F, 0.0F, -0.3F, 0.0F, 0.0F);
    }

    @Override
    protected float pose(RoeDeerEntity deer, float lying, float age) {
        RoeDeerEntity.Antlers now = deer.getAntlers();
        show(now != RoeDeerEntity.Antlers.NONE, antlers);
        float flare = deer.getFlare(partialTick);
        tail.xScale = 1.0F + 0.3F * flare;
        tail.yScale = 1.0F + 0.25F * flare;
        tail.zScale = 1.0F + 0.6F * flare;
        alarmed.apply(flare * (1.0F - lying));
        jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.5F) - 0.6F) * 0.7F * flare;
        // Fawns lie as flat as they can.
        float flat = deer.isBaby() && deer.isHidden() ? lying : 0.0F;
        hiding.apply(flat);
        return flat;
    }
}
