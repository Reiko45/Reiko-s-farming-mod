package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.jungle.MacawEntity;
import io.github.reiko45.reikosfarming.jungle.MacawTalk;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** The macaws on a player's shoulders. (The game's own layer only knows parrots.) */
public class MacawOnShoulderLayer<T extends Player> extends RenderLayer<T, PlayerModel<T>> {
    private final MacawModel model;

    public MacawOnShoulderLayer(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models) {
        super(parent);
        model = new MacawModel(models.bakeLayer(MacawModel.LAYER));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T player, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch) {
        draw(pose, buffers, light, player, player.getShoulderEntityLeft(), 0.4F, ageInTicks, netHeadYaw, headPitch);
        draw(pose, buffers, light, player, player.getShoulderEntityRight(), -0.4F, ageInTicks + 57.0F, netHeadYaw, headPitch);
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, T player, CompoundTag macaw, float side, float time, float netHeadYaw,
            float headPitch) {
        if (!MacawTalk.isMacaw(macaw) || player.isInvisible()) {
            return;
        }
        pose.pushPose();
        // Its feet on the shoulder, a head's breadth out from the neck.
        pose.translate(side, player.isCrouching() ? 0.2F : 0.0F, 0.0F);
        pose.scale(MacawModel.SCALE, MacawModel.SCALE, MacawModel.SCALE);
        pose.translate(0.0F, -1.5F, 0.0F);
        String kind = MacawEntity.Kind.byName(macaw.getString("Kind")).getSerializedName();
        model.renderOnShoulder(pose, buffers.getBuffer(model.renderType(WildAnimalRenderer.texture("macaw/" + kind))), light, netHeadYaw, headPitch,
                time);
        pose.popPose();
    }
}
