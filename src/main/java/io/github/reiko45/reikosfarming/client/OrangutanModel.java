package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ape.OrangutanEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/** An orangutan, a leaf held over its head when it rains. Only a grown male has the broad pads at his cheeks. */
class OrangutanModel extends PrimateModel<OrangutanEntity> {
    private final ModelPart[] cheekPads;

    OrangutanModel(ModelPart root) {
        super(root, -1.2F);
        this.cheekPads = pair("flange");
        actions.put(Action.EAT, new Posture(this).turn("right_arm", -0.75F, -0.5F, -0.1F).turn("right_forearm", -1.05F, -0.25F, 0.0F)
                .turn("right_hand", -0.2F, 0.0F, 0.0F));
        actions.put(Action.GROOM, new Posture(this).turn("arm", -0.6F, -0.25F, 0.0F).turn("forearm", -0.25F, -0.15F, 0.0F)
                .turn("head", 0.25F, 0.0F, 0.0F));
        actions.put(Action.SHELTER, new Posture(this).turn("right_arm", -2.0F, 0.0F, 0.25F).turn("right_forearm", -0.75F, 0.0F, -0.55F)
                .turn("right_hand", 0.6F, 0.0F, 0.0F));
    }

    @Override
    protected Posture sitting() {
        return new Posture(this).move("body", 0.0F, 5.2F, 0.0F, -1.2F, 0.0F, 0.0F).move("head", 0.0F, 3.0F, -1.5F, 1.12F, 0.0F, 0.0F)
                .turn("arm", 0.55F, 0.0F, 0.12F).turn("forearm", -0.55F, 0.0F, -0.12F)
                .move("leg", 0.0F, 5.0F, -1.0F, -1.45F, 0.5F, 0.0F).turn("shin", 0.95F, 0.0F, 0.0F);
    }

    @Override
    protected Posture sleeping() {
        return new Posture(this).move("body", 0.0F, 7.4F, 0.0F, 0.0F, 0.0F, 0.0F).turn("chest", 0.3F, 0.0F, 0.0F)
                .move("head", 0.0F, 3.5F, 0.0F, 0.12F, 0.35F, 0.0F).move("arm", 0.0F, 1.0F, 0.0F, -1.95F, -0.25F, 0.0F)
                .turn("forearm", 0.25F, 0.0F, -1.25F).move("leg", 0.0F, 5.8F, 0.0F, -1.35F, 0.35F, 0.0F).turn("shin", 1.15F, 0.0F, 0.0F);
    }

    @Override
    protected Posture climbing() {
        return new Posture(this).move("body", 0.0F, 1.0F, -2.0F, -1.15F, 0.0F, 0.0F).move("head", 0.0F, 3.0F, -1.5F, 0.75F, 0.0F, 0.0F)
                .turn("arm", -1.15F, 0.0F, 0.12F).turn("forearm", -0.55F, 0.0F, -0.1F)
                .move("leg", 0.0F, 1.0F, -2.0F, -1.25F, 0.45F, 0.0F).turn("shin", 1.35F, 0.0F, 0.0F).turn("foot", -0.5F, 0.0F, 0.0F);
    }

    @Override
    protected Posture riding() {
        return new Posture(this).move("body", 0.0F, 6.9F, 0.0F, 0.0F, 0.0F, 0.0F).turn("head", -0.1F, 0.0F, 0.0F)
                .turn("arm", -0.45F, 0.0F, 0.75F).turn("forearm", 0.2F, 0.0F, -0.35F).move("leg", 0.0F, 4.8F, 0.0F, -0.2F, 0.0F, 0.85F)
                .turn("shin", 0.3F, 0.0F, -0.35F);
    }

    /** Where the top of its head is as it's posed just now, in the model's blocks. */
    Vector3f crown() {
        PoseStack pose = new PoseStack();
        for (ModelPart part : List.of(root, body, find("chest"), head)) {
            part.translateAndRotate(pose);
        }
        return pose.last().pose().transformPosition(0.0F, -8.5F / 16.0F, -0.5F / 16.0F, new Vector3f());
    }

    @Override
    protected void animate(OrangutanEntity ape, float walked, float speed, float age, float upright) {
        show(ape.hasCheekPads(), cheekPads);
    }
}
