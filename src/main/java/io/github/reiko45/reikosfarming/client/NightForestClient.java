package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.forest.BongoEntity;
import io.github.reiko45.reikosfarming.forest.ForestGrazers;
import io.github.reiko45.reikosfarming.nocturnal.BushbabyEntity;
import io.github.reiko45.reikosfarming.nocturnal.FruitBatEntity;
import io.github.reiko45.reikosfarming.nocturnal.GliderWatch;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.nocturnal.PangolinEntity;
import io.github.reiko45.reikosfarming.nocturnal.SugarGliderEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The night's animals and the forest's grazers on the client. */
public final class NightForestClient {
    /** How big each is drawn: they're built finer than their size in the world. */
    private static final float OKAPI_SCALE = 0.74F;
    private static final float BONGO_SCALE = 0.72F;
    private static final float DUIKER_SCALE = 0.72F;
    private static final float AARDVARK_SCALE = 0.74F;
    private static final float PANGOLIN_SCALE = 0.85F;
    private static final float SUGAR_GLIDER_SCALE = 0.75F;
    private static final float BUSHBABY_SCALE = 0.58F;
    private static final float FRUIT_BAT_SCALE = 0.95F;

    private NightForestClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(NightForestLayers.OKAPI, NightForestLayers::okapi);
            event.registerLayerDefinition(NightForestLayers.BONGO, NightForestLayers::bongo);
            event.registerLayerDefinition(NightForestLayers.DUIKER, NightForestLayers::duiker);
            event.registerLayerDefinition(NightForestLayers.AARDVARK, NightForestLayers::aardvark);
            event.registerLayerDefinition(NightForestLayers.PANGOLIN, NightForestLayers::pangolin);
            event.registerLayerDefinition(NightForestLayers.SUGAR_GLIDER, NightForestLayers::sugarGlider);
            event.registerLayerDefinition(NightForestLayers.BUSHBABY, NightForestLayers::bushbaby);
            event.registerLayerDefinition(NightForestLayers.FRUIT_BAT, NightForestLayers::fruitBat);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ForestGrazers.OKAPI.get(), context -> new SafariRenderer<>(context,
                    new OkapiModel(context.bakeLayer(NightForestLayers.OKAPI)), "okapi", OKAPI_SCALE, 0.6F));
            event.registerEntityRenderer(ForestGrazers.BONGO.get(), context -> new SafariRenderer<>(context,
                    new BongoModel(context.bakeLayer(NightForestLayers.BONGO)), "bongo", BONGO_SCALE, 0.6F) {
                /** A grown bull is a good deal darker than his cows, under the mud. */
                @Override
                protected String picture(BongoEntity bongo) {
                    return !bongo.isMuddy() && bongo.isDark() ? bongo.isAsleep() ? "chestnut_bull_asleep" : "chestnut_bull" : super.picture(bongo);
                }
            });
            event.registerEntityRenderer(ForestGrazers.DUIKER.get(), context -> new SafariRenderer<>(context,
                    new DuikerModel(context.bakeLayer(NightForestLayers.DUIKER)), "duiker", DUIKER_SCALE, 0.3F));
            event.registerEntityRenderer(Nocturnals.AARDVARK.get(), context -> new SafariRenderer<>(context,
                    new AardvarkModel(context.bakeLayer(NightForestLayers.AARDVARK)), "aardvark", AARDVARK_SCALE, 0.45F));
            event.registerEntityRenderer(Nocturnals.PANGOLIN.get(), context -> new SafariRenderer<PangolinEntity, PangolinModel>(context,
                    new PangolinModel(context.bakeLayer(NightForestLayers.PANGOLIN)), "pangolin", PANGOLIN_SCALE, 0.35F));
            event.registerEntityRenderer(Nocturnals.SUGAR_GLIDER.get(), context -> new WildAnimalRenderer<>(context,
                    new SugarGliderModel(context.bakeLayer(NightForestLayers.SUGAR_GLIDER)), 0.18F, (SugarGliderEntity glider) -> SUGAR_GLIDER_SCALE,
                    glider -> "sugar_glider/" + glider.getCoat() + (glider.isAsleep() ? "_asleep" : "")));
            event.registerEntityRenderer(Nocturnals.BUSHBABY.get(), NightForestClient::bushbaby);
            event.registerEntityRenderer(Nocturnals.FRUIT_BAT.get(), context -> new WildAnimalRenderer<>(context,
                    new FruitBatModel(context.bakeLayer(NightForestLayers.FRUIT_BAT)), 0.35F, (FruitBatEntity bat) -> FRUIT_BAT_SCALE,
                    bat -> "fruit_bat/" + bat.kindName() + (bat.isResting() ? "_asleep" : ""))
                    .carrying(context, FruitBatEntity::getFruit, 0.4F, FruitBatModel::translateToMouth));
        });
        modEventBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new GliderOnShoulderLayer<>(renderer, event.getEntityModels()));
                }
            }
        });
    }

    private static WildAnimalRenderer<BushbabyEntity, BushbabyModel> bushbaby(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new BushbabyModel(context.bakeLayer(NightForestLayers.BUSHBABY)), 0.2F,
                (BushbabyEntity bushbaby) -> BUSHBABY_SCALE, bushbaby -> "bushbaby/" + bushbaby.getCoat() + (bushbaby.isAsleep() ? "_asleep" : "")) {
            {
                addLayer(new ShiningEyes(this));
            }
        };
    }

    /** A bushbaby's eyes catch what light there is, and shine in the dark. */
    private static final class ShiningEyes extends RenderLayer<BushbabyEntity, BushbabyModel> {
        ShiningEyes(RenderLayerParent<BushbabyEntity, BushbabyModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, BushbabyEntity bushbaby, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!bushbaby.isAsleep() && !bushbaby.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(WildAnimalRenderer.texture("bushbaby/" + bushbaby.getCoat() + "_eyes"))),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    /** The sugar gliders on a player's shoulders. (The game's own layer only knows parrots.) */
    private static final class GliderOnShoulderLayer<T extends Player> extends RenderLayer<T, PlayerModel<T>> {
        private final SugarGliderModel model;

        GliderOnShoulderLayer(RenderLayerParent<T, PlayerModel<T>> parent, EntityModelSet models) {
            super(parent);
            model = new SugarGliderModel(models.bakeLayer(NightForestLayers.SUGAR_GLIDER));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T player, float limbSwing, float limbSwingAmount, float partialTick,
                float ageInTicks, float netHeadYaw, float headPitch) {
            draw(pose, buffers, light, player, player.getShoulderEntityLeft(), 0.38F, ageInTicks, netHeadYaw, headPitch);
            draw(pose, buffers, light, player, player.getShoulderEntityRight(), -0.38F, ageInTicks + 57.0F, netHeadYaw, headPitch);
        }

        private void draw(PoseStack pose, MultiBufferSource buffers, int light, T player, CompoundTag glider, float side, float time, float netHeadYaw,
                float headPitch) {
            if (!GliderWatch.isGlider(glider) || player.isInvisible()) {
                return;
            }
            pose.pushPose();
            pose.translate(side, player.isCrouching() ? 0.2F : 0.0F, 0.0F);
            pose.scale(SUGAR_GLIDER_SCALE, SUGAR_GLIDER_SCALE, SUGAR_GLIDER_SCALE);
            pose.translate(0.0F, -1.5F, 0.0F);
            String coat = SugarGliderEntity.COATS.contains(glider.getString("Coat")) ? glider.getString("Coat") : SugarGliderEntity.COATS.getFirst();
            model.renderOnShoulder(pose, buffers.getBuffer(model.renderType(WildAnimalRenderer.texture("sugar_glider/" + coat))), light, netHeadYaw,
                    headPitch, time);
            pose.popPose();
        }
    }
}
