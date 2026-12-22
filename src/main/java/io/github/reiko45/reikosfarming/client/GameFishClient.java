package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamefish.BassEntity;
import io.github.reiko45.reikosfarming.gamefish.ClientFishRecords;
import io.github.reiko45.reikosfarming.gamefish.GameFish;
import io.github.reiko45.reikosfarming.gamefish.GameFishEntity;
import io.github.reiko45.reikosfarming.gamefish.PerchEntity;
import io.github.reiko45.reikosfarming.gamefish.PikeEntity;
import io.github.reiko45.reikosfarming.gamefish.WalleyeEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The game fish on the client, with the Fishing Record Board and the Trophy Mount. */
public final class GameFishClient {
    /** Fry are drawn half as big as they come out at already: they're tiny. */
    private static final float FRY = 0.38F;
    /** How dark it has to be round a walleye for its eyes to shine. */
    private static final int DARK = 7;

    private GameFishClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BassModel.LAYER, BassModel::createBodyLayer);
            event.registerLayerDefinition(PikeModel.LAYER, PikeModel::createBodyLayer);
            event.registerLayerDefinition(PerchModel.LAYER, PerchModel::createBodyLayer);
            event.registerLayerDefinition(WalleyeModel.LAYER, WalleyeModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(GameFish.BASS.get(), context -> new Renderer<BassEntity, BassModel>(context,
                    new BassModel(context.bakeLayer(BassModel.LAYER)), "largemouth_bass", BassModel.SCALE));
            event.registerEntityRenderer(GameFish.PIKE.get(), context -> new Renderer<PikeEntity, PikeModel>(context,
                    new PikeModel(context.bakeLayer(PikeModel.LAYER)), "northern_pike", PikeModel.SCALE));
            event.registerEntityRenderer(GameFish.PERCH.get(), context -> new Renderer<PerchEntity, PerchModel>(context,
                    new PerchModel(context.bakeLayer(PerchModel.LAYER)), "yellow_perch", PerchModel.SCALE));
            event.registerEntityRenderer(GameFish.WALLEYE.get(), GameFishClient::walleye);
            event.registerBlockEntityRenderer(GameFish.RECORD_BOARD_BLOCK_ENTITY.get(), RecordBoardRenderer::new);
            event.registerBlockEntityRenderer(GameFish.TROPHY_MOUNT_BLOCK_ENTITY.get(), TrophyMountRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientFishRecords.clear());
    }

    /** How light it is round {@code fish}, from 0 to 15. The level doesn't know at this end that it's night. */
    private static int brightness(Entity fish, float partialTick) {
        Level level = fish.level();
        float day = level instanceof ClientLevel seen ? seen.getSkyDarken(partialTick) : 1.0F;
        int sky = level.getBrightness(LightLayer.SKY, fish.blockPosition()) - Math.round((1.0F - day) * 13.75F);
        return Math.max(sky, level.getBrightness(LightLayer.BLOCK, fish.blockPosition()));
    }

    /** With eyes that shine in the dark. */
    private static Renderer<WalleyeEntity, WalleyeModel> walleye(EntityRendererProvider.Context context) {
        Renderer<WalleyeEntity, WalleyeModel> renderer = new Renderer<>(context, new WalleyeModel(context.bakeLayer(WalleyeModel.LAYER)), "walleye", WalleyeModel.SCALE);
        RenderType eyes = RenderType.eyes(ReikosFarming.id("textures/entity/walleye/eyes.png"));
        renderer.addLayer(new EyesLayer<>(renderer) {
            @Override
            public RenderType renderType() {
                return eyes;
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, WalleyeEntity fish, float limbSwing, float limbSwingAmount, float partialTick,
                    float ageInTicks, float netHeadYaw, float headPitch) {
                if (!fish.isInvisible() && fish.isInWater() && brightness(fish, partialTick) <= DARK) {
                    super.render(pose, buffers, light, fish, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
        return renderer;
    }

    /** A game fish: it lies on its side on the bank, like any fish, but not when it leaps. */
    private static final class Renderer<T extends GameFishEntity, M extends EntityModel<T>> extends ScaledMobRenderer<T, M> {
        Renderer(EntityRendererProvider.Context context, M model, String name, float scale) {
            super(context, model, 0.5F, fish -> name + (fish.isFry() ? "/fry" : "/grown"), fish -> fish.isFry() ? scale * FRY : scale);
        }

        @Override
        protected void setupRotations(T fish, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
            super.setupRotations(fish, pose, bob, yBodyRot, partialTick, scale);
            if (!fish.isInWater() && fish.getMood() != GameFishEntity.Mood.LEAPING) {
                pose.translate(0.1F, 0.1F, -0.1F);
                pose.mulPose(Axis.ZP.rotationDegrees(90.0F + Mth.sin(bob * 0.6F) * 6.0F));
            }
        }
    }
}
