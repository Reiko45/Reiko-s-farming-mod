package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.LeopardEntity;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.Wallower;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws one of the savanna's animals, or a big cat, in its coat ({@code textures/entity/<kind>/<coat>.png}), its young at half its
 * size, a sleeping one with its eyes shut ({@code <coat>_asleep.png}), and one fresh from a wallow caked in mud ({@code muddy.png}).
 */
class SafariRenderer<T extends SafariAnimal, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private static final float BABY_SCALE = 0.5F;

    private final String kind;
    private final float scale;
    private final float shadow;
    private final Map<String, ResourceLocation> textures = new HashMap<>();

    SafariRenderer(EntityRendererProvider.Context context, M model, String kind, float scale, float shadow) {
        super(context, model, shadow);
        this.kind = kind;
        this.scale = scale;
        this.shadow = shadow;
    }

    /** What its coat's picture is called, without {@code .png}. */
    protected String picture(T animal) {
        String coat = animal instanceof Wallower mud && mud.isMuddy() ? "muddy" : animal.getCoat();
        return animal.isAsleep() ? coat + "_asleep" : coat;
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return textures.computeIfAbsent(picture(animal), name -> ReikosFarming.id("textures/entity/" + kind + "/" + name + ".png"));
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float size = animal.isBaby() ? scale * BABY_SCALE : scale;
        pose.scale(size, size, size);
    }

    @Override
    protected void setupRotations(T animal, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(animal, pose, bob, yBodyRot, partialTick, scale);
        if (animal instanceof LeopardEntity leopard && leopard.isClimbing()) {
            // Straight up the trunk, belly to the bark.
            pose.translate(0.0F, 0.4F * scale, -0.35F * scale);
            pose.mulPose(Axis.XP.rotationDegrees(82.0F));
        }
    }

    @Override
    public void render(T animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? shadow * BABY_SCALE : shadow;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }

    /** A lion, with his mane once he's grown; lionesses and cubs without. */
    static final class Lion extends SafariRenderer<LionEntity, BigCatModel<LionEntity>> {
        private final BigCatModel<LionEntity> maned;
        private final BigCatModel<LionEntity> sleek;

        Lion(EntityRendererProvider.Context context) {
            super(context, new BigCatModel<>(context.bakeLayer(BigCatModel.LION)), "lion", BigCatModel.LION_SCALE, 0.7F);
            this.maned = getModel();
            this.sleek = new BigCatModel<>(context.bakeLayer(BigCatModel.LIONESS));
        }

        @Override
        protected String picture(LionEntity lion) {
            String coat = lion.hasMane() ? lion.getCoat() : lion.getCoat() + "_lioness";
            return lion.isAsleep() ? coat + "_asleep" : coat;
        }

        /** A lioness is smaller than a lion, too. */
        @Override
        protected void scale(LionEntity lion, PoseStack pose, float partialTick) {
            super.scale(lion, pose, partialTick);
            if (!lion.hasMane()) {
                pose.scale(0.92F, 0.92F, 0.92F);
            }
        }

        @Override
        public void render(LionEntity lion, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            model = lion.hasMane() ? maned : sleek;
            super.render(lion, entityYaw, partialTick, pose, buffers, light);
        }
    }
}
