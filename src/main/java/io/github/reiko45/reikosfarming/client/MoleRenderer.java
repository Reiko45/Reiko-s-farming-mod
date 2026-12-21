package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a mole in its coat when it's above ground; tunnelling, it isn't seen at all (only the soil it stirs). */
public class MoleRenderer extends MobRenderer<MoleEntity, MoleModel> {
    private static final Map<MoleEntity.Coat, ResourceLocation> COATS = new EnumMap<>(MoleEntity.Coat.class);

    static {
        for (MoleEntity.Coat coat : MoleEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/mole/" + coat.getSerializedName() + ".png"));
        }
    }

    public MoleRenderer(EntityRendererProvider.Context context) {
        super(context, new MoleModel(context.bakeLayer(MoleModel.LAYER)), 0.15F);
    }

    @Override
    public ResourceLocation getTextureLocation(MoleEntity mole) {
        return COATS.get(mole.getCoat());
    }

    @Override
    public boolean shouldRender(MoleEntity mole, Frustum frustum, double x, double y, double z) {
        return !mole.isBurrowed() && super.shouldRender(mole, frustum, x, y, z);
    }
}
