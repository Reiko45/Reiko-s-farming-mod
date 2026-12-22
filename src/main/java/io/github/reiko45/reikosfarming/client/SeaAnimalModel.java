package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** What the models of a whale, a shark, a manta ray and a seahorse share: a body that tilts the way it's swimming. */
public abstract class SeaAnimalModel<T extends SeaAnimal> extends HierarchicalModel<T> {
    protected final ModelPart root;
    protected final ModelPart body;
    protected float partialTick;

    protected SeaAnimalModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(T animal, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(T animal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        body.xRot += headPitch * Mth.DEG_TO_RAD;
        swim(animal, limbSwing, Math.min(1.0F, limbSwingAmount), ageInTicks + animal.getId() * 13.0F);
    }

    /** Moves the rest of it: {@code going} is how fast it's swimming, from 0 to 1, and {@code age} a clock of its own. */
    protected abstract void swim(T animal, float stroke, float going, float age);

    /** From 0 to 1 over the first {@code time} ticks of what it's doing, smoothed. */
    protected float into(T animal, float time) {
        return (float) Mth.smoothstep(Mth.clamp(animal.actionTicks(partialTick) / time, 0.0F, 1.0F));
    }
}
