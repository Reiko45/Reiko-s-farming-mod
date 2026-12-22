package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.forest.OkapiEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** An okapi: it reaches up for leaves with a long black tongue. Only a grown bull has horns. */
class OkapiModel extends ForestGrazerModel<OkapiEntity> {
    private final ModelPart tongue;
    private final ModelPart jaw;
    private final ModelPart[] horns;
    private final Posture browsing;
    private final Posture hiding;

    OkapiModel(ModelPart root) {
        super(root);
        this.tongue = find("tongue");
        this.jaw = find("jaw");
        this.horns = pair("horn");
        this.browsing = new Posture(this).move("body", 0.0F, 0.4F, 0.0F, -0.09F, 0.0F, 0.0F).turn("neck", -0.34F, 0.0F, 0.0F)
                .turn("head", -0.62F, 0.0F, 0.0F).turn("jaw", 0.16F, 0.0F, 0.0F);
        this.hiding = new Posture(this).move("neck", 0.0F, 0.8F, 0.0F, 1.2F, 0.0F, 0.0F).turn("head", -1.9F, 0.0F, 0.0F)
                .turn("ear", -1.1F, -0.2F, 0.0F);
    }

    @Override
    protected Posture lying() {
        return new Posture(this).move("body", 0.0F, 16.6F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 16.0F, -1.0F, -1.5F, 0.0F, 0.0F).turn("front_shin", 3.05F, 0.0F, 0.0F)
                .turn("front_hoof", 0.3F, 0.0F, 0.0F).move("hind_leg", 0.0F, 15.4F, -2.0F, -1.35F, 0.28F, 0.0F)
                .turn("hind_shin", 2.88F, 0.0F, 0.0F).turn("hind_hoof", 0.2F, 0.0F, 0.0F).turn("tail", 0.35F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).turn("neck", 0.75F, 0.55F, 0.0F).turn("head", 0.45F, 0.5F, 0.0F).turn("ear", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture grazing() {
        return new Posture(this).move("body", 0.0F, 2.0F, 0.0F, 0.14F, 0.0F, 0.0F).turn("neck", 2.05F, 0.0F, 0.0F)
                .turn("head", -1.45F, 0.0F, 0.0F).move("front_leg", 0.0F, 1.0F, 0.0F, -0.42F, 0.0F, 0.2F)
                .turn("front_shin", 0.1F, 0.0F, 0.0F).move("hind_leg", 0.0F, 0.6F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    @Override
    protected float pose(OkapiEntity okapi, float lying, float age) {
        show(okapi.isMale() && !okapi.isBaby(), horns);
        float up = okapi.getBrowsing(partialTick) * (1.0F - lying);
        browsing.apply(up);
        // Round a twig with its tongue, and a pull.
        tongue.visible = up > 0.4F;
        tongue.zRot += Mth.sin(age * 0.3F) * 0.45F * up;
        tongue.xRot += Mth.cos(age * 0.3F) * 0.3F * up;
        head.xRot += Math.max(0.0F, Mth.sin(age * 0.17F)) * 0.14F * up;
        // Chewing it over, lying down.
        float chew = Math.max(0.0F, Mth.sin(age * 0.02F)) * lying * (1.0F - okapi.getSleep(partialTick)) * (1.0F - okapi.getHiding(partialTick));
        jaw.yRot += Mth.sin(age * 0.45F) * 0.14F * chew;
        jaw.xRot += (0.5F + 0.5F * Mth.cos(age * 0.45F)) * 0.1F * chew;
        // A calf that has dropped: flat along the ground.
        hiding.apply(okapi.getHiding(partialTick) * lying);
        return up;
    }
}
