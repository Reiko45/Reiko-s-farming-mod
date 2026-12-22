package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.savanna.ElephantEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * An elephant. Its trunk sways as it goes, sucks up water and carries it to its mouth when it drinks, and goes up to trumpet or to
 * spray; its ears fan, and stand right out from its head when it means business. A calf hasn't got its tusks yet.
 */
class ElephantModel extends SafariModel<ElephantEntity> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("elephant"), "main");

    private final ModelPart head;
    private final ModelPart mouth;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightTusk;
    private final ModelPart leftTusk;
    private final ModelPart tail;
    private final ModelPart[] trunk = new ModelPart[6];

    ElephantModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.mouth = head.getChild("mouth");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightTusk = head.getChild("right_tusk");
        this.leftTusk = head.getChild("left_tusk");
        this.tail = body.getChild("tail");
        ModelPart part = head;
        for (int i = 0; i < trunk.length; i++) {
            part = part.getChild("trunk" + (i + 1));
            trunk[i] = part;
        }
    }

    @Override
    protected void pose(ElephantEntity elephant, float walked, float speed, float age, float yaw, float pitch, float partialTick) {
        rightTusk.visible = !young;
        leftTusk.visible = !young;
        if (young) {
            bigger(head, 1.15F);
        } else if (!elephant.isMale()) {
            bigger(rightTusk, 0.8F);
            bigger(leftTusk, 0.8F);
        }
        walk(walked * 0.45F, 0.55F * speed, 0.5F * speed, false);
        head.yRot = yaw * 0.6F;
        head.xRot = pitch * 0.5F + Mth.cos(walked * 0.9F) * 0.04F * speed;
        tail.zRot = Mth.sin(age * 0.09F) * 0.18F;

        float warning = elephant.getWarning(partialTick);
        float call = elephant.getCall(partialTick);
        float spray = elephant.getSpray(partialTick);
        float down = elephant.getHeadDown(partialTick) * (1.0F - Math.max(call, spray));

        // Ears: a slow fan, and flung wide in a temper.
        float fan = Mth.sin(age * 0.11F) * 0.12F + Math.max(0.0F, Mth.sin(age * 0.031F)) * 0.15F;
        float spread = Math.max(warning, call * 0.7F);
        rightEar.yRot = Mth.lerp(spread, rightEar.yRot + fan, 0.1F + Mth.sin(age * 0.5F) * 0.06F);
        leftEar.yRot = Mth.lerp(spread, leftEar.yRot - fan, -0.1F - Mth.sin(age * 0.5F) * 0.06F);

        for (int i = 0; i < trunk.length; i++) {
            trunk[i].xRot += Mth.sin(age * 0.05F + i * 0.6F) * 0.045F;
            trunk[i].zRot += Mth.sin(age * 0.037F + i * 0.5F) * 0.035F + Mth.sin(walked * 0.45F + i * 0.3F) * 0.05F * speed;
        }
        if (down > 0.0F) {
            // Down to the water with its trunk, then round and up to its mouth.
            float sip = Mth.clamp(Mth.sin(age * 0.09F) * 2.2F, -1.0F, 1.0F) * 0.5F + 0.5F;
            head.xRot += 0.28F * down;
            float[] reach = {-0.5F, 0.05F, 0.1F, 0.05F, 0.05F, 0.1F};
            float[] curl = {-0.35F, 0.25F, 0.5F, 0.75F, 0.85F, 0.7F};
            for (int i = 0; i < trunk.length; i++) {
                toward(trunk[i], Mth.lerp(sip, reach[i], curl[i]), down);
            }
            mouth.xRot += 0.35F * sip * down;
        }
        float up = Math.max(Math.max(call, spray), warning * 0.45F);
        if (up > 0.0F) {
            // Up it goes, in a great S.
            head.xRot -= 0.25F * up;
            float[] raise = {-1.55F, -0.35F, -0.4F, -0.35F, 0.25F, 0.45F};
            for (int i = 0; i < trunk.length; i++) {
                toward(trunk[i], raise[i], up);
            }
            mouth.xRot += 0.45F * up;
        }
        float blow = elephant.getBlow(partialTick);
        head.xRot += 0.35F * warning - 0.9F * blow * warning + 0.5F * blow;
    }
}
