package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.forest.BongoEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A bongo: horns that wind up over its head, and lie along its back when it runs. */
class BongoModel extends ForestGrazerModel<BongoEntity> {
    private final ModelPart[] horns;
    private final Posture bolting;
    private final Posture wallowing;

    BongoModel(ModelPart root) {
        super(root);
        this.horns = pair("horn");
        this.bolting = new Posture(this).turn("neck", 0.45F, 0.0F, 0.0F).turn("head", -1.6F, 0.0F, 0.0F).turn("ear", -0.3F, 0.0F, 0.0F);
        this.wallowing = new Posture(this).move("body", 0.0F, 12.6F, 0.0F, 0.05F, 0.0F, 0.0F).turn("neck", 0.5F, 0.0F, 0.0F)
                .turn("head", -0.3F, 0.0F, 0.0F).move("front_leg", 0.0F, 12.6F, -1.0F, -1.5F, 0.0F, 0.0F)
                .turn("front_shin", 3.05F, 0.0F, 0.0F).move("hind_leg", 0.0F, 12.0F, -2.0F, -1.35F, 0.28F, 0.0F)
                .turn("hind_shin", 2.88F, 0.0F, 0.0F);
    }

    @Override
    protected Posture lying() {
        return new Posture(this).move("body", 0.0F, 15.4F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 15.0F, -1.0F, -1.5F, 0.0F, 0.0F).turn("front_shin", 3.05F, 0.0F, 0.0F)
                .turn("front_hoof", 0.3F, 0.0F, 0.0F).move("hind_leg", 0.0F, 14.6F, -2.0F, -1.35F, 0.28F, 0.0F)
                .turn("hind_shin", 2.88F, 0.0F, 0.0F).turn("hind_hoof", 0.2F, 0.0F, 0.0F).turn("tail", 0.35F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).turn("neck", 0.55F, 0.5F, 0.0F).turn("head", 0.4F, 0.5F, 0.0F).turn("ear", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture grazing() {
        return new Posture(this).move("body", 0.0F, 1.2F, 0.0F, 0.1F, 0.0F, 0.0F).turn("neck", 1.95F, 0.0F, 0.0F)
                .turn("head", -1.45F, 0.0F, 0.0F).move("front_leg", 0.0F, 0.6F, 0.0F, -0.35F, 0.0F, 0.12F)
                .move("hind_leg", 0.0F, 0.4F, 0.0F, 0.0F, 0.0F, 0.0F);
    }

    @Override
    protected float pose(BongoEntity bongo, float lying, float age) {
        show(!bongo.isBaby(), horns);
        float bolt = bongo.getBolting(partialTick) * (1.0F - lying);
        float mud = bongo.getWallow(partialTick) * (1.0F - lying);
        bolting.apply(bolt * (1.0F - mud));
        wallowing.apply(mud);
        // It rolls from side to side in it, and digs its horns in.
        body.zRot += Mth.sin(age * 0.18F) * 0.16F * mud;
        head.zRot += Mth.sin(age * 0.24F) * 0.35F * mud;
        neck.xRot += (0.5F + 0.5F * Mth.sin(age * 0.12F)) * 0.45F * mud;
        return Math.max(bolt, mud);
    }
}
