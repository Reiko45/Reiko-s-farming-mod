package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ambient.Bat;

/** Draws a brown bat: the vanilla bat's model in its own warm brown coat and dark wings. */
public class BrownBatRenderer extends BatRenderer {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/brown_bat.png");

    public BrownBatRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Bat bat) {
        return TEXTURE;
    }
}
