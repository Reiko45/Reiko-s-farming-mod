package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.jungle.MacawEntity;
import io.github.reiko45.reikosfarming.jungle.MonkeyEntity;
import io.github.reiko45.reikosfarming.jungle.SlothEntity;
import io.github.reiko45.reikosfarming.jungle.ToucanEntity;
import io.github.reiko45.reikosfarming.smallhunter.RedPandaEntity;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.smallhunter.WeaselEntity;
import io.github.reiko45.reikosfarming.smallhunter.WolverineEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The jungle's animals and the small hunters on the client: monkeys, toucans, macaws (on your shoulder too), sloths, weasels,
 * wolverines, red pandas, and the fruit on a Fruit Table.
 */
public final class JungleHunterClient {
    private JungleHunterClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(MonkeyModel.LAYER, MonkeyModel::createBodyLayer);
            event.registerLayerDefinition(ToucanModel.LAYER, ToucanModel::createBodyLayer);
            event.registerLayerDefinition(MacawModel.LAYER, MacawModel::createBodyLayer);
            event.registerLayerDefinition(SlothModel.LAYER, SlothModel::createBodyLayer);
            event.registerLayerDefinition(WeaselModel.LAYER, WeaselModel::createBodyLayer);
            event.registerLayerDefinition(WolverineModel.LAYER, WolverineModel::createBodyLayer);
            event.registerLayerDefinition(RedPandaModel.LAYER, RedPandaModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Jungles.MONKEY.get(), JungleHunterClient::monkey);
            event.registerEntityRenderer(Jungles.TOUCAN.get(), JungleHunterClient::toucan);
            event.registerEntityRenderer(Jungles.MACAW.get(), JungleHunterClient::macaw);
            event.registerEntityRenderer(Jungles.SLOTH.get(), JungleHunterClient::sloth);
            event.registerEntityRenderer(SmallHunters.WEASEL.get(), context -> new WildAnimalRenderer<>(context,
                    new WeaselModel(context.bakeLayer(WeaselModel.LAYER)), 0.22F, (WeaselEntity weasel) -> WeaselModel.SCALE,
                    weasel -> "weasel/" + weasel.variantName() + (weasel.isAsleep() ? "_asleep" : ""))
                    .carrying(context, WeaselEntity::getCarried, 0.45F, WeaselModel::translateToMouth));
            event.registerEntityRenderer(SmallHunters.WOLVERINE.get(), context -> new WildAnimalRenderer<>(context,
                    new WolverineModel(context.bakeLayer(WolverineModel.LAYER)), 0.42F, (WolverineEntity wolverine) -> WolverineModel.SCALE,
                    wolverine -> wolverine.isAsleep() ? "wolverine/wolverine_asleep" : "wolverine/wolverine")
                    .carrying(context, WolverineEntity::getCarried, 0.42F, WolverineModel::translateToMouth));
            event.registerEntityRenderer(SmallHunters.RED_PANDA.get(), context -> new WildAnimalRenderer<>(context,
                    new RedPandaModel(context.bakeLayer(RedPandaModel.LAYER)), 0.35F, (RedPandaEntity panda) -> RedPandaModel.SCALE,
                    panda -> panda.isAsleep() ? "red_panda/red_panda_asleep" : "red_panda/red_panda")
                    .carrying(context, RedPandaEntity::getMeal, 0.6F, RedPandaModel::translateToPaws));
            event.registerBlockEntityRenderer(Jungles.FRUIT_TABLE_BLOCK_ENTITY.get(), FruitTableRenderer::new);
        });
        modEventBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                    renderer.addLayer(new MacawOnShoulderLayer<>(renderer, event.getEntityModels()));
                }
            }
        });
    }

    private static WildAnimalRenderer<MonkeyEntity, MonkeyModel> monkey(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new MonkeyModel(context.bakeLayer(MonkeyModel.LAYER)), 0.3F,
                (MonkeyEntity monkey) -> monkey.getKind().scale(),
                monkey -> "monkey/" + monkey.getKind().getSerializedName() + (monkey.isAsleep() ? "_asleep" : ""))
                .carrying(context, MonkeyEntity::getCarried, 0.45F, MonkeyModel::translateToHand);
    }

    private static WildAnimalRenderer<ToucanEntity, ToucanModel> toucan(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<ToucanEntity, ToucanModel>(context, new ToucanModel(context.bakeLayer(ToucanModel.LAYER)), 0.2F,
                toucan -> ToucanModel.SCALE, toucan -> "toucan/" + toucan.kindName()) {
            @Override
            protected float getBob(ToucanEntity toucan, float partialTick) {
                return BirdFlight.beat(Mth.lerp(partialTick, toucan.oFlap, toucan.flap), Mth.lerp(partialTick, toucan.oFlapSpeed, toucan.flapSpeed));
            }
        }.carrying(context, ToucanEntity::getInBill, 0.4F, ToucanModel::translateToBill);
    }

    private static WildAnimalRenderer<MacawEntity, MacawModel> macaw(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<MacawEntity, MacawModel>(context, new MacawModel(context.bakeLayer(MacawModel.LAYER)), 0.2F,
                macaw -> MacawModel.SCALE, macaw -> "macaw/" + macaw.getKind().getSerializedName()) {
            @Override
            protected float getBob(MacawEntity macaw, float partialTick) {
                return BirdFlight.beat(Mth.lerp(partialTick, macaw.oFlap, macaw.flap), Mth.lerp(partialTick, macaw.oFlapSpeed, macaw.flapSpeed));
            }
        }.carrying(context, MacawEntity::getCarried, 0.4F, MacawModel::translateToFoot);
    }

    private static WildAnimalRenderer<SlothEntity, SlothModel> sloth(EntityRendererProvider.Context context) {
        return new WildAnimalRenderer<>(context, new SlothModel(context.bakeLayer(SlothModel.LAYER)), 0.35F, (SlothEntity sloth) -> SlothModel.SCALE,
                sloth -> "sloth/" + sloth.getKind().getSerializedName()
                        + (sloth.isFemale() && sloth.getKind() == SlothEntity.Kind.THREE_TOED ? "_female" : "") + (sloth.isAsleep() ? "_asleep" : ""))
                .wearing(sloth -> switch (sloth.getMoss()) {
                    case 0 -> null;
                    case 1 -> "sloth/moss_thin";
                    default -> "sloth/moss_thick";
                });
    }
}
