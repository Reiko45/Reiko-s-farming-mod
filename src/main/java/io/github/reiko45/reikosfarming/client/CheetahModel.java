package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plains.CheetahEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * A cheetah: a big cat on longer legs, that gallops at full stretch with its tail out behind it to steer by, and pants after. Its cubs
 * have a mantle of long grey fur down their backs. Drawn at {@value #SCALE}.
 */
class CheetahModel extends BigCatModel<CheetahEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("cheetah"), "main");
    static final float SCALE = 0.5F;

    private final ModelPart mantle;
    private final ModelPart crest;

    CheetahModel(ModelPart root) {
        super(root, Rest.CHEETAH);
        this.mantle = body.getChild("mantle");
        this.crest = body.getChild("crest");
    }

    @Override
    protected void pose(CheetahEntity cheetah, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        super.pose(cheetah, walked, speed, age, yaw, pitch, partialTick);
        mantle.visible = young;
        crest.visible = !young;
        float gallop = cheetah.getSprint(partialTick) * speed * (1.0F - cheetah.getPounce(partialTick));
        if (gallop > 0.0F) {
            // Front legs together, then hind legs together, and its back bends and straightens between.
            float beat = walked * 0.75F;
            float reach = Mth.cos(beat);
            toward(rightFrontLeg, reach * 1.15F - 0.1F, gallop);
            toward(leftFrontLeg, Mth.cos(beat - 0.45F) * 1.15F - 0.1F, gallop);
            toward(rightHindLeg, -reach * 1.15F + 0.1F, gallop);
            toward(leftHindLeg, -Mth.cos(beat - 0.45F) * 1.15F + 0.1F, gallop);
            toward(rightFrontShin, Math.max(0.0F, Mth.sin(beat)) * 1.3F, gallop);
            toward(leftFrontShin, Math.max(0.0F, Mth.sin(beat - 0.45F)) * 1.3F, gallop);
            toward(rightHindShin, Math.max(0.0F, -Mth.sin(beat)) * 1.2F, gallop);
            toward(leftHindShin, Math.max(0.0F, -Mth.sin(beat - 0.45F)) * 1.2F, gallop);
            body.xRot += Mth.sin(beat) * 0.1F * gallop;
            body.y += (1.5F - Math.abs(reach) * 2.0F) * gallop;
            head.y += 4.0F * gallop;
            head.z -= 1.5F * gallop;
            toward(tail, -0.15F, gallop);
            tail.yRot += Mth.sin(age * 0.35F) * 0.25F * gallop;
        }
        float pant = cheetah.getPant(partialTick);
        if (pant > 0.0F) {
            float breath = Mth.sin(age * 1.1F);
            jaw.xRot += (0.3F + breath * 0.07F) * pant;
            head.y += (1.5F + breath * 0.25F) * pant;
            body.y += breath * 0.2F * pant;
        }
    }
}
