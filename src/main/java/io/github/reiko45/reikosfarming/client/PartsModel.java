package io.github.reiko45.reikosfarming.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** A model whose parts are found by name, and posed afresh each frame: what the jungle's animals and the small hunters share. */
public abstract class PartsModel<T extends Entity> extends HierarchicalModel<T> {
    protected static final String[] SIDES = {"right", "left"};

    protected final ModelPart root;
    /** How far on it is between ticks, for what doesn't get told. */
    protected float partialTick;

    protected PartsModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** The part called {@code name}, wherever it hangs. */
    protected final ModelPart find(String name) {
        return getAnyDescendantWithName(name).orElseThrow(() -> new IllegalStateException("No part called " + name));
    }

    /** The right and the left {@code name}, in that order. */
    protected final ModelPart[] pair(String name) {
        return new ModelPart[] {find("right_" + name), find("left_" + name)};
    }

    @Override
    public void prepareMobModel(T animal, float limbSwing, float limbSwingAmount, float partialTick) {
        super.prepareMobModel(animal, limbSwing, limbSwingAmount, partialTick);
        this.partialTick = partialTick;
    }

    /** Everything back where it was built. A baby's head is big for the rest of it. */
    protected final void reset(ModelPart head) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
        }
    }

    /** The head turns to look where the animal's looking. */
    protected static void look(ModelPart head, float netHeadYaw, float headPitch) {
        head.yRot += Mth.clamp(netHeadYaw, -75.0F, 75.0F) * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
    }

    protected static void at(ModelPart part, float x, float y, float z) {
        part.setPos(x, y, z);
    }

    protected static void turn(ModelPart part, float xRot, float yRot, float zRot) {
        part.setRotation(xRot, yRot, zRot);
    }

    protected static void show(boolean visible, ModelPart... parts) {
        for (ModelPart part : parts) {
            part.visible = visible;
        }
    }

    /** {@code part}, {@code amount} of the way from how it is to there. */
    protected static void ease(ModelPart part, float amount, float x, float y, float z, float xRot, float yRot, float zRot) {
        part.setPos(Mth.lerp(amount, part.x, x), Mth.lerp(amount, part.y, y), Mth.lerp(amount, part.z, z));
        easeTurn(part, amount, xRot, yRot, zRot);
    }

    protected static void easeTurn(ModelPart part, float amount, float xRot, float yRot, float zRot) {
        part.setRotation(Mth.lerp(amount, part.xRot, xRot), Mth.lerp(amount, part.yRot, yRot), Mth.lerp(amount, part.zRot, zRot));
    }

    /** Tips the whole animal over by {@code xRot} round its middle (at 0, {@code y}), which comes to {@code toY}, {@code toZ}. */
    protected final void tip(float xRot, float y, float toY, float toZ) {
        root.xRot = xRot;
        root.y = toY - y * Mth.cos(xRot);
        root.z = toZ - y * Mth.sin(xRot);
    }

    /** How fast {@code animal} is going up or down, 0 to 1. */
    protected static float climbing(Entity animal) {
        return Mth.clamp((float) Math.abs(animal.getY() - animal.yOld) * 10.0F, 0.0F, 1.0F);
    }
}
