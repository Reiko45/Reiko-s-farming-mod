package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.ape.ChimpanzeeEntity;
import io.github.reiko45.reikosfarming.ape.GorillaEntity;
import io.github.reiko45.reikosfarming.ape.LemurEntity;
import io.github.reiko45.reikosfarming.ape.OrangutanEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import io.github.reiko45.reikosfarming.rainforest.DartFrogEntity;
import io.github.reiko45.reikosfarming.rainforest.JaguarEntity;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.rainforest.TapirEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/** The apes, lemurs and the animals of the rainforest floor on the client. */
public final class RainforestClient {
    /** How big each is drawn: they're built finer than their size in the world. */
    private static final float SILVERBACK_SCALE = 0.72F;
    private static final float GORILLA_SCALE = 0.6F;
    private static final float CHIMPANZEE_SCALE = 0.56F;
    private static final float ORANGUTAN_SCALE = 0.56F;
    /** A grown male with cheek pads is a good deal bigger than a female. */
    private static final float MALE_ORANGUTAN_SCALE = 0.66F;
    private static final float LEMUR_SCALE = 0.44F;
    private static final float TAPIR_SCALE = 0.95F;
    private static final float ANTEATER_SCALE = 0.72F;
    private static final float DART_FROG_SCALE = 0.45F;
    private static final float JAGUAR_SCALE = 0.62F;

    private RainforestClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(RainforestLayers.GORILLA, RainforestLayers::gorilla);
            event.registerLayerDefinition(RainforestLayers.CHIMPANZEE, RainforestLayers::chimpanzee);
            event.registerLayerDefinition(RainforestLayers.ORANGUTAN, RainforestLayers::orangutan);
            event.registerLayerDefinition(RainforestLayers.LEMUR, RainforestLayers::lemur);
            event.registerLayerDefinition(RainforestLayers.TAPIR, RainforestLayers::tapir);
            event.registerLayerDefinition(RainforestLayers.ANTEATER, RainforestLayers::anteater);
            event.registerLayerDefinition(RainforestLayers.DART_FROG, RainforestLayers::frog);
            event.registerLayerDefinition(RainforestLayers.JAGUAR, RainforestLayers::jaguar);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Apes.GORILLA.get(), RainforestClient::gorilla);
            event.registerEntityRenderer(Apes.CHIMPANZEE.get(), RainforestClient::chimpanzee);
            event.registerEntityRenderer(Apes.ORANGUTAN.get(), RainforestClient::orangutan);
            event.registerEntityRenderer(Apes.LEMUR.get(), context -> new WildAnimalRenderer<>(context,
                    new LemurModel(context.bakeLayer(RainforestLayers.LEMUR)), 0.25F, (LemurEntity lemur) -> LEMUR_SCALE,
                    lemur -> picture("ring_tailed_lemur", lemur.getCoat(), lemur)));
            event.registerEntityRenderer(Rainforest.TAPIR.get(), context -> new SafariRenderer<>(context,
                    new TapirModel(context.bakeLayer(RainforestLayers.TAPIR)), "tapir", TAPIR_SCALE, 0.5F) {
                /** A calf is striped and spotted like a watermelon, whatever its parents are. */
                @Override
                protected String picture(TapirEntity tapir) {
                    return tapir.isBaby() ? tapir.isAsleep() ? "calf_asleep" : "calf" : super.picture(tapir);
                }
            });
            event.registerEntityRenderer(Rainforest.GIANT_ANTEATER.get(), context -> new SafariRenderer<>(context,
                    new AnteaterModel(context.bakeLayer(RainforestLayers.ANTEATER)), "giant_anteater", ANTEATER_SCALE, 0.5F));
            event.registerEntityRenderer(Rainforest.DART_FROG.get(), context -> new WildAnimalRenderer<>(context,
                    new DartFrogModel(context.bakeLayer(RainforestLayers.DART_FROG)), 0.13F, (DartFrogEntity frog) -> DART_FROG_SCALE,
                    frog -> "poison_dart_frog/" + frog.getKind().getName() + (frog.isAsleep() ? "_asleep" : "")));
            event.registerEntityRenderer(Rainforest.JAGUAR.get(), context -> new SafariRenderer<>(context,
                    new BigCatModel<JaguarEntity>(context.bakeLayer(RainforestLayers.JAGUAR)), "jaguar", JAGUAR_SCALE, 0.6F));
        });
    }

    private static String picture(String kind, String coat, PrimateEntity ape) {
        return kind + "/" + coat + (ape.isAsleep() ? "_asleep" : "");
    }

    private static WildAnimalRenderer<GorillaEntity, GorillaModel> gorilla(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new GorillaModel(context.bakeLayer(RainforestLayers.GORILLA)), 0.7F,
                (GorillaEntity gorilla) -> gorilla.isSilverback() ? SILVERBACK_SCALE : GORILLA_SCALE,
                gorilla -> picture("gorilla", gorilla.getCoat() + (gorilla.isSilverback() ? "_silverback" : ""), gorilla))
                .carrying(context, GorillaEntity::getCarried, 0.8F, GorillaModel::translateToHand);
    }

    private static WildAnimalRenderer<ChimpanzeeEntity, ChimpanzeeModel> chimpanzee(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new ChimpanzeeModel(context.bakeLayer(RainforestLayers.CHIMPANZEE)), 0.4F,
                (ChimpanzeeEntity chimp) -> CHIMPANZEE_SCALE, chimp -> picture("chimpanzee", chimp.getCoat(), chimp))
                .carrying(context, ChimpanzeeEntity::getCarried, 0.7F, ChimpanzeeModel::translateToHand);
    }

    private static WildAnimalRenderer<OrangutanEntity, OrangutanModel> orangutan(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new OrangutanModel(context.bakeLayer(RainforestLayers.ORANGUTAN)), 0.45F,
                (OrangutanEntity ape) -> ape.hasCheekPads() ? MALE_ORANGUTAN_SCALE : ORANGUTAN_SCALE,
                ape -> picture("orangutan", ape.getCoat(), ape)) {
            {
                addLayer(new LeafLayer(this, context.getBlockRenderDispatcher()));
            }
        }.carrying(context, ape -> ape.getAction() == Action.SHELTER ? ItemStack.EMPTY : ape.getCarried(), 0.7F, OrangutanModel::translateToHand);
    }

    /** The big leaf an orangutan sits out the rain under: held up by its stem, and spread over the whole of its head and shoulders. */
    private static final class LeafLayer extends RenderLayer<OrangutanEntity, OrangutanModel> {
        /** How big the leaf is, across and up, and how far over its head and how far round to the front it's held, in the model's blocks. */
        private static final float ACROSS = 1.75F;
        private static final float UP = 0.75F;
        private static final float OVER = 0.2F;

        private final BlockRenderDispatcher blocks;

        LeafLayer(RenderLayerParent<OrangutanEntity, OrangutanModel> parent, BlockRenderDispatcher blocks) {
            super(parent);
            this.blocks = blocks;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, OrangutanEntity ape, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float held = ape.getPose(Action.SHELTER, partialTick);
            if (held < 0.6F || ape.isInvisible()) {
                return;
            }
            Vector3f crown = getParentModel().crown();
            pose.pushPose();
            pose.translate(crown.x, crown.y - OVER, crown.z);
            pose.mulPose(Axis.YP.rotationDegrees(105.0F)); // the stem's at the back of the leaf, and it's to come down to its right hand
            pose.mulPose(Axis.ZP.rotationDegrees(6.0F + Mth.sin(ageInTicks * 0.07F) * 2.0F));
            pose.scale(ACROSS, -UP, -ACROSS);
            pose.translate(-0.5F, -15.0F / 16.0F, -0.5F);
            pose.last().normal().set(0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F); // lit alike above and below, as in a block
            blocks.renderSingleBlock(Blocks.BIG_DRIPLEAF.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
    }
}
