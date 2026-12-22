package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.forest.DuikerEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A duiker: head down and tail up when it dives for cover, and as flat as it goes once it's there. */
class DuikerModel extends ForestGrazerModel<DuikerEntity> {
    private final Posture hiding;
    private final Posture diving;

    DuikerModel(ModelPart root) {
        super(root);
        this.hiding = new Posture(this).move("neck", 0.0F, 1.6F, 0.0F, 1.0F, 0.0F, 0.0F).turn("head", -1.75F, 0.0F, 0.0F)
                .turn("ear", -1.0F, -0.3F, 0.25F);
        this.diving = new Posture(this).move("body", 0.0F, 0.8F, 0.0F, 0.16F, 0.0F, 0.0F).turn("neck", 0.75F, 0.0F, 0.0F)
                .turn("head", -0.55F, 0.0F, 0.0F).turn("ear", -0.7F, 0.0F, 0.0F).turn("tail", 1.6F, 0.0F, 0.0F);
    }

    @Override
    protected Posture lying() {
        return new Posture(this).move("body", 0.0F, 6.8F, 0.0F, 0.0F, 0.0F, 0.0F)
                .move("front_leg", 0.0F, 7.0F, -0.4F, -1.5F, 0.0F, 0.0F).turn("front_shin", 3.05F, 0.0F, 0.0F)
                .move("hind_leg", 0.0F, 6.6F, -1.0F, -1.35F, 0.25F, 0.0F).turn("hind_shin", 2.88F, 0.0F, 0.0F)
                .turn("tail", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).turn("neck", 0.6F, 0.5F, 0.0F).turn("head", 0.35F, 0.5F, 0.0F).turn("ear", 0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture grazing() {
        return new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.1F, 0.0F, 0.0F).turn("neck", 1.75F, 0.0F, 0.0F)
                .turn("head", -1.0F, 0.0F, 0.0F).move("front_leg", 0.0F, 0.3F, 0.0F, -0.3F, 0.0F, 0.0F);
    }

    @Override
    protected float pose(DuikerEntity duiker, float lying, float age) {
        float flat = duiker.getHiding(partialTick) * lying;
        float dive = duiker.getDiving(partialTick) * (1.0F - lying);
        hiding.apply(flat);
        diving.apply(dive);
        // Its tail goes all the time, unless it's hiding.
        tail.xRot += Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.5F * (1.0F - lying);
        return Math.max(flat, dive);
    }
}
