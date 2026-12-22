package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.woodland.PineMartenEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A pine marten: it lopes along, stretches out after a squirrel, and pours itself up a tree. */
class PineMartenModel extends BoxSleeperModel<PineMartenEntity> {
    private final ModelPart neck;
    private final ModelPart rump;
    private final ModelPart jaw;

    PineMartenModel(ModelPart root) {
        super(root, "front_leg", "hind_leg");
        this.neck = find("neck");
        this.rump = find("rump");
        this.jaw = find("jaw");
    }

    @Override
    protected float pace() {
        return 0.75F;
    }

    @Override
    protected Posture leaping() {
        return new Posture(this).move("body", 0.0F, -1.5F, 0.0F, -0.1F, 0.0F, 0.0F).turn("front_leg", -1.3F, 0.0F, 0.1F).turn("hind_leg", 1.1F, 0.0F, 0.1F)
                .turn("hind_shin", -0.4F, 0.0F, 0.0F).turn("tail", 0.2F, 0.0F, 0.0F);
    }

    @Override
    protected Posture climbing() {
        return new Posture(this).turn("front_leg", -0.6F, 0.0F, 0.35F).turn("hind_leg", 0.2F, 0.0F, 0.35F).turn("neck", -0.4F, 0.0F, 0.0F).turn("tail", -0.1F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).move("body", 0.0F, 4.7F, 0.0F, 0.0F, 0.0F, 0.0F).move("front_leg", 0.0F, 0.6F, 0.0F, -1.5F, 0.15F, 0.0F)
                .turn("front_paw", 0.6F, 0.0F, 0.0F).move("hind_leg", 0.0F, 0.6F, 0.0F, -1.15F, 0.2F, 0.0F).turn("hind_shin", -0.45F, 0.0F, 0.0F)
                .turn("hind_paw", 1.2F, 0.0F, 0.0F).move("neck", 0.0F, 0.9F, 0.0F, 0.45F, 0.8F, 0.0F).turn("head", 0.15F, 0.95F, 0.0F)
                .turn("rump", 0.0F, -0.4F, 0.0F).turn("tail", 0.25F, -1.0F, 0.0F).turn("tail_middle", -0.1F, -0.95F, 0.0F).turn("tail_end", 0.0F, -0.7F, 0.0F)
                .turn("ear", -0.3F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sitting() {
        return new Posture(this).move("body", 0.0F, -2.6F, 2.0F, -0.95F, 0.0F, 0.0F).turn("neck", 0.5F, 0.0F, 0.0F).turn("head", 0.45F, 0.0F, 0.0F)
                .turn("front_leg", 0.35F, 0.0F, 0.0F).turn("rump", 0.2F, 0.0F, 0.0F).turn("hind_leg", 0.75F, 0.0F, 0.0F).turn("tail", 1.0F, 0.0F, 0.0F);
    }

    @Override
    protected void extra(PineMartenEntity marten, float age, float awake, float sit) {
        float hunting = marten.getHunting(partialTick) * awake;
        neck.xRot += 0.25F * hunting;
        head.xRot -= 0.3F * hunting;
        for (ModelPart ear : ears) {
            ear.xRot -= 0.4F * hunting;
        }
        jaw.xRot += 0.25F * hunting;
        rump.yRot += Mth.sin(age * 0.05F) * 0.03F * awake;
    }
}
