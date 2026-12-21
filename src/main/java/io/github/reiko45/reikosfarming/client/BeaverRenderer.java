package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.beaver.BeaverEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a beaver in its coat, a stick in its teeth on its way to the dam; a kit small. */
public class BeaverRenderer extends MobRenderer<BeaverEntity, BeaverModel> {
    private static final Map<BeaverEntity.Coat, ResourceLocation> COATS = new EnumMap<>(BeaverEntity.Coat.class);
    private static final float SCALE = 0.85F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.4F;
    private static final ItemStack STICK = new ItemStack(Items.STICK);

    static {
        for (BeaverEntity.Coat coat : BeaverEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/beaver/" + coat.getSerializedName() + ".png"));
        }
    }

    public BeaverRenderer(EntityRendererProvider.Context context) {
        super(context, new BeaverModel(context.bakeLayer(BeaverModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), beaver -> beaver.getWork() == BeaverEntity.Work.BUILDING ? STICK : ItemStack.EMPTY, 1.0F));
    }

    @Override
    public ResourceLocation getTextureLocation(BeaverEntity animal) {
        return COATS.get(animal.getCoat());
    }

    @Override
    protected void scale(BeaverEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(BeaverEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
