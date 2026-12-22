package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.nocturnal.SugarGliderEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** A sugar glider: the skin between its wrists and ankles only shows when it's in the air. */
class SugarGliderModel extends PartsModel<SugarGliderEntity> {
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] sails;
    private final ModelPart[] tail;
    private final ModelPart[] ears;
    private final ModelPart[] frontLegs;
    private final ModelPart[] hindLegs;
    private final Posture gliding;
    private final Posture climbing;
    private final Posture sleeping;

    SugarGliderModel(ModelPart root) {
        super(root);
        this.body = find("body");
        this.head = find("head");
        this.sails = pair("sail");
        this.tail = new ModelPart[] {find("tail"), find("tail_middle"), find("tail_end")};
        this.ears = pair("ear");
        this.frontLegs = pair("front_leg");
        this.hindLegs = pair("hind_leg");
        this.gliding = new Posture(this).move("front_leg", -2.4F, -0.2F, -1.0F, -0.2F, 0.0F, 1.45F)
                .move("hind_leg", -2.4F, 0.0F, 1.6F, 0.2F, 0.0F, 1.45F).turn("head", -0.12F, 0.0F, 0.0F).turn("tail", 0.1F, 0.0F, 0.0F);
        this.climbing = new Posture(this).move("front_leg", -0.6F, 0.0F, 0.0F, -0.7F, 0.0F, 0.75F)
                .move("hind_leg", -0.6F, 0.0F, 0.0F, 0.35F, 0.0F, 0.75F).turn("head", -0.45F, 0.0F, 0.0F)
                .turn("tail", 0.25F, 0.0F, 0.0F);
        this.sleeping = new Posture(this).move("body", 0.0F, 0.9F, 0.0F, 0.0F, 0.0F, 0.0F).turn("head", 0.45F, 0.75F, 0.0F)
                .move("tail", -0.6F, 0.0F, 0.0F, 0.1F, -1.55F, 0.0F).turn("tail_middle", 0.05F, -1.45F, 0.0F)
                .turn("tail_end", 0.0F, -1.0F, 0.0F).turn("ear", -0.5F, 0.0F, 0.0F).turn("front_leg", -0.9F, 0.0F, 0.0F)
                .turn("hind_leg", -0.9F, 0.0F, 0.0F);
    }

    @Override
    public void setupAnim(SugarGliderEntity glider, float walked, float speed, float age, float yaw, float pitch) {
        reset(head);
        root.setRotation(0.0F, 0.0F, 0.0F);
        root.setPos(0.0F, 0.0F, 0.0F);
        float glide = glider.getGlide(partialTick);
        boolean up = glider.isClimbing() && glide < 0.5F;
        float asleep = up ? 0.0F : glider.getSleep(partialTick);
        float awake = 1.0F - asleep;
        show(glide > 0.3F, sails);
        for (ModelPart sail : sails) {
            sail.xScale = 0.3F + 0.7F * glide;
        }
        float stride = walked * 1.4F;
        float swing = Math.min(speed, 1.0F) * awake * (1.0F - glide);
        for (int i = 0; i < 2; i++) {
            float turn = i * Mth.PI;
            // It bounds along, both hind legs nearly together.
            frontLegs[i].xRot += Mth.cos(stride + turn * 0.25F) * 0.8F * swing;
            hindLegs[i].xRot -= Mth.cos(stride + turn * 0.25F) * 0.9F * swing;
            ears[i].yRot += Mth.sin(age * (i == 0 ? 0.11F : 0.14F)) * 0.25F * (i == 0 ? 1.0F : -1.0F) * awake;
        }
        body.y -= Math.max(0.0F, Mth.sin(stride)) * 1.2F * swing;
        body.xRot += Mth.cos(stride) * 0.15F * swing;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.08F - i * 0.7F) * 0.12F * awake;
            tail[i].xRot += Mth.sin(age * 0.35F - i * 0.8F) * 0.06F * glide;
        }
        sleeping.apply(asleep);
        gliding.apply(glide);
        if (up) {
            climbing.apply(1.0F);
            float reach = Mth.sin(age * 0.9F) * climbing(glider);
            for (int i = 0; i < 2; i++) {
                frontLegs[i].xRot += reach * 0.5F * (i == 0 ? 1.0F : -1.0F);
                hindLegs[i].xRot -= reach * 0.5F * (i == 0 ? 1.0F : -1.0F);
            }
            // Belly to the bark, head up.
            tip(-Mth.HALF_PI, 21.4F, 20.0F, -2.5F);
        }
        look(head, yaw * 0.7F * awake * (1.0F - glide), pitch * 0.6F * awake * (1.0F - glide));
    }

    /** On somebody's shoulder, looking about. */
    void renderOnShoulder(PoseStack pose, VertexConsumer buffer, int light, float netHeadYaw, float headPitch, float time) {
        young = false;
        reset(head);
        root.setRotation(0.0F, 0.0F, 0.0F);
        root.setPos(0.0F, 0.0F, 0.0F);
        show(false, sails);
        look(head, netHeadYaw * 0.6F + Mth.sin(time * 0.04F) * 25.0F, headPitch * 0.5F);
        // Its tail hangs down behind.
        tail[0].xRot -= 0.7F;
        tail[1].xRot -= 0.35F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(time * 0.07F - i * 0.7F) * 0.15F;
        }
        ears[0].yRot += Mth.sin(time * 0.11F) * 0.25F;
        ears[1].yRot -= Mth.sin(time * 0.14F) * 0.25F;
        root.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
    }
}
