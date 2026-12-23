package io.github.reiko45.reikosfarming;

import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.client.BakeryOvenRenderer;
import io.github.reiko45.reikosfarming.client.BakeryOvenScreen;
import io.github.reiko45.reikosfarming.client.WoodlotClient;
import io.github.reiko45.reikosfarming.client.BreadClient;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.client.FarmBellRenderer;
import io.github.reiko45.reikosfarming.client.HorseStallRenderer;
import io.github.reiko45.reikosfarming.client.SeedDrillModel;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.client.SeedDrillRenderer;
import io.github.reiko45.reikosfarming.drill.SeedDrills;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.client.WheelbarrowModel;
import io.github.reiko45.reikosfarming.client.WheelbarrowRenderer;
import io.github.reiko45.reikosfarming.client.TurningBinRenderer;
import io.github.reiko45.reikosfarming.compost.Composting;
import net.neoforged.neoforge.client.event.ModelEvent;
import io.github.reiko45.reikosfarming.textiles.HarvestSackItem;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.client.MilkingMachineRenderer;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.client.CellarShelfRenderer;
import io.github.reiko45.reikosfarming.client.CanningStoveScreen;
import io.github.reiko45.reikosfarming.client.PantryShelfRenderer;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.client.IceHouseClient;
import io.github.reiko45.reikosfarming.client.KnittingClient;
import io.github.reiko45.reikosfarming.client.DrinksClient;
import io.github.reiko45.reikosfarming.client.DrinkwareClient;
import io.github.reiko45.reikosfarming.client.ScytheClient;
import io.github.reiko45.reikosfarming.client.SewingClient;
import io.github.reiko45.reikosfarming.client.PapermakingClient;
import io.github.reiko45.reikosfarming.client.FloristClient;
import io.github.reiko45.reikosfarming.client.BakeShopClient;
import io.github.reiko45.reikosfarming.client.KitchenClient;
import io.github.reiko45.reikosfarming.client.DyeVatRenderer;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlock;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import io.github.reiko45.reikosfarming.client.DryingRackRenderer;
import io.github.reiko45.reikosfarming.client.DryingHookRenderer;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.client.SmokehouseRenderer;
import io.github.reiko45.reikosfarming.client.WaterWheelRenderer;
import io.github.reiko45.reikosfarming.client.WindmillRenderer;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.client.DuckModel;
import io.github.reiko45.reikosfarming.client.DuckRenderer;
import io.github.reiko45.reikosfarming.client.MouseModel;
import io.github.reiko45.reikosfarming.client.FishFarmingClient;
import io.github.reiko45.reikosfarming.client.MouseRenderer;
import io.github.reiko45.reikosfarming.client.TurkeyModel;
import io.github.reiko45.reikosfarming.client.TurkeyRenderer;
import io.github.reiko45.reikosfarming.client.GooseModel;
import io.github.reiko45.reikosfarming.client.GooseRenderer;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.client.FarmDogModel;
import io.github.reiko45.reikosfarming.client.FarmDogRenderer;
import io.github.reiko45.reikosfarming.client.FarmGolemModel;
import io.github.reiko45.reikosfarming.client.FarmGolemRenderer;
import io.github.reiko45.reikosfarming.client.FarmSignRenderer;
import io.github.reiko45.reikosfarming.client.ProduceCrateRenderer;
import io.github.reiko45.reikosfarming.client.DiseaseClient;
import io.github.reiko45.reikosfarming.client.AttachmentClient;
import io.github.reiko45.reikosfarming.client.CabWeather;
import io.github.reiko45.reikosfarming.client.ProofingClient;
import io.github.reiko45.reikosfarming.client.QualityClient;
import io.github.reiko45.reikosfarming.client.SeedVaultScreen;
import io.github.reiko45.reikosfarming.catalog.ClientCatalog;
import io.github.reiko45.reikosfarming.checklist.ClientAnimalChecklist;
import io.github.reiko45.reikosfarming.crossbreeding.ClientDiscoveries;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.mushroom.SporeJarItem;
import io.github.reiko45.reikosfarming.mushroom.Spores;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.compost.CompostTeaBrewerBlock;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point. Code that touches rendering, screens or key binds goes here,
 * so it never loads on a dedicated server.
 */
@Mod(value = ReikosFarming.MOD_ID, dist = Dist.CLIENT)
public final class ReikosFarmingClient {
    public ReikosFarmingClient(IEventBus modEventBus, ModContainer container) {
        // Adds a "Config" button for this mod on the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(ReikosFarmingClient::registerRenderers);
        modEventBus.addListener(ReikosFarmingClient::registerBlockColors);
        // Coppice stools' shoots in the colours of their trees' leaves.
        WoodlotClient.register(modEventBus);
        // The Stone Hearth Oven's hearth, the Bread Box's screen, and how fresh bread is.
        BreadClient.register(modEventBus);
        // Compost Tea: water's textures, tinted brown.
        modEventBus.addListener(ReikosFarmingClient::registerClientExtensions);
        // Bronze, silver and gold stars on quality produce, and a tooltip line; and how well dough proofed.
        modEventBus.addListener(QualityClient::registerDecorations);
        NeoForge.EVENT_BUS.addListener(QualityClient::onTooltip);
        NeoForge.EVENT_BUS.addListener(ProofingClient::onTooltip);
        // Butterflies and fireflies, and the glow in a Firefly Jar.
        io.github.reiko45.reikosfarming.client.InsectClient.register(modEventBus);
        // Bumblebees and mason bees, wings a blur in flight and folded back on a flower.
        io.github.reiko45.reikosfarming.client.WildBeeClient.register(modEventBus);
        // Spores and bugs on sick crops.
        modEventBus.addListener(DiseaseClient::registerParticles);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onLoggingOut);
        // Tractor attachments: their models, the seeder's and harvester's screens, and the key to lower and raise them
        // from the tractor's seat.
        modEventBus.addListener(AttachmentClient::registerKeys);
        modEventBus.addListener(AttachmentClient::registerLayers);
        modEventBus.addListener(AttachmentClient::registerRenderers);
        modEventBus.addListener(AttachmentClient::registerScreens);
        io.github.reiko45.reikosfarming.client.SmithyClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.HayMakingClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.LeatherStoneClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.DenimSeedClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.HedgeCutterClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.ConveyingClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.GrainCartClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.BaleWrappingClient.register(modEventBus);
        // Peafowl, their plumes in worn hats, and the potatoes in a Chitting Tray.
        io.github.reiko45.reikosfarming.client.PotatoPeafowlClient.register(modEventBus);
        // Pigeons, pheasants and partridges, and the poults in a Release Pen.
        io.github.reiko45.reikosfarming.client.PigeonGameBirdClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.PigFarmClient.register(modEventBus);
        // Ear tags and Name Collars on the animals that wear them, and in their colour in the hand.
        io.github.reiko45.reikosfarming.client.HerdClient.register(modEventBus);
        // The Vet Bench's herd health board, and the card a Stethoscope shows for the animal it's pointed at.
        io.github.reiko45.reikosfarming.client.VetClient.register(modEventBus);
        // Graded beef's stamp and marbling.
        io.github.reiko45.reikosfarming.client.BeefClient.register(modEventBus);
        // The ears, horns, manes and tails of the breeds of cattle, sheep, goats, pigs and horses, over their skins.
        io.github.reiko45.reikosfarming.client.BreedFeaturesClient.register(modEventBus);
        // The combs, tails and wings of the chicken breeds, over their skins.
        io.github.reiko45.reikosfarming.client.ChickenFeaturesLayer.register(modEventBus);
        // Elk and moose with their antlers in velvet or hard, and ferrets, flat out asleep or doing their war dance.
        io.github.reiko45.reikosfarming.client.ElkFerretClient.register(modEventBus);
        // Guinea pigs, nibbling and popcorning, and capybaras sitting, soaking and flopped over for a scratch.
        io.github.reiko45.reikosfarming.client.GuineaPigCapybaraClient.register(modEventBus);
        // Crayfish walking the bottom of the pond, claws out and antennae feeling about.
        io.github.reiko45.reikosfarming.client.FrogCrayfishClient.register(modEventBus);
        // Swans gliding, busking and upending, with cygnets riding on their backs.
        io.github.reiko45.reikosfarming.client.SwanCallDuckClient.register(modEventBus);
        // Alligators sprawled out basking with their jaws open or swimming with their tails, and rheas, the cocks sat on their nests.
        io.github.reiko45.reikosfarming.client.AlligatorRheaClient.register(modEventBus);
        // Brown bats in their warm brown coats, barn swallows on the wing, and the flies they catch off the livestock.
        io.github.reiko45.reikosfarming.client.BatSwallowClient.register(modEventBus);
        // Hedgehogs trundling and snuffling about, rolled up tight in a ball of spines, or asleep.
        io.github.reiko45.reikosfarming.client.HedgehogClient.register(modEventBus);
        // Badgers shuffling and snuffling or curled up asleep, moles swimming along the ground, wild boar rooting with their
        // snouts, and the Mole Chaser's sails turning in the wind.
        io.github.reiko45.reikosfarming.client.BadgerMoleBoarClient.register(modEventBus);
        // Robins, cardinals and blue jays pecking at the feeder, singing and asleep on their roosts, and pond turtles basking.
        io.github.reiko45.reikosfarming.client.SongbirdTurtleClient.register(modEventBus);
        // Raccoons sat up washing their loot, skunks with their tails up, opossums keeled over, and what's in a Live Trap.
        io.github.reiko45.reikosfarming.client.NightCritterClient.register(modEventBus);
        // Bears stood up huffing, fishing or asleep in a heap, coyotes howling at the moon, and bobcats slinking along in the grass.
        io.github.reiko45.reikosfarming.client.BearPredatorClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.SavannaClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.PlainsClient.register(modEventBus);
        // Squirrels bounding up trunks with a nut, beavers slapping their tails and carrying sticks, otters sliding and juggling.
        io.github.reiko45.reikosfarming.client.SquirrelBeaverOtterClient.register(modEventBus);
        // Porcupines with their quills up, chipmunks with their cheeks full, prairie dogs standing sentry, lizards and coiled snakes.
        io.github.reiko45.reikosfarming.client.PricklyBurrowerReptileClient.register(modEventBus);
        // Bighorn rams rearing up to clash, marmots and meerkats bolt upright, roadrunners flat out, and rattlesnakes coiled to strike.
        io.github.reiko45.reikosfarming.client.HighAndDryRenderer.register(modEventBus);
        // Herons wading, striking and flapping off, kingfishers diving, seals basking, and penguins waddling and tobogganing.
        io.github.reiko45.reikosfarming.client.ShorelineClient.register(modEventBus);
        // Whales, sharks, manta rays, seahorses, seagulls, pelicans, puffins and flamingos.
        io.github.reiko45.reikosfarming.client.SeaLifeClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.WetlandCaveClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.ShowyCleanupClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.HighlandSteppeClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.DuneCatClient.register(modEventBus);
        // Hawks and eagles soaring and stooping, hummingbirds hovering on a blur of wings, and woodpeckers clinging and drumming.
        io.github.reiko45.reikosfarming.client.WildBirdClient.register(modEventBus);
        // Monkeys up trunks with your fruit, toucans tossing theirs, macaws on your shoulder and sloths hanging about, weasels at their war
        // dance, wolverines baring their teeth and red pandas with their arms in the air, and the fruit on a Fruit Table.
        io.github.reiko45.reikosfarming.client.JungleHunterClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.RainforestClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.NightForestClient.register(modEventBus);
        // Kangaroos bounding and boxing, koalas hugging their trees, wombats, platypuses, and the bugs in the garden.
        io.github.reiko45.reikosfarming.client.AustralianBugClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.BigReptileDownUnderClient.register(modEventBus);
        // Walruses sprawled in the sun, narwhals and belugas, arctic hares and snowy owls; octopuses, jellyfish, stingrays, starfish and
        // hermit crabs, the jellyfish in a Jellyfish Lamp and the shells on a Shell Wind Chime.
        io.github.reiko45.reikosfarming.client.ArcticReefClient.register(modEventBus);
        // Tarantulas, scorpions, stick insects and leafcutter ants, and who's to be seen in a Terrarium and an Ant Farm
        io.github.reiko45.reikosfarming.client.CreepyCrawlyClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.RiverDeepClient.register(modEventBus);
        // Sea otters on their backs, sea lions with a ball on their nose, cuttlefish, sunfish and sea urchins; and clownfish, lionfish,
        // parrotfish (asleep in a bubble) and cleaner shrimp on the reef.
        io.github.reiko45.reikosfarming.client.KelpReefClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.GameFishClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.WoodPetClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.ForestWildsClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.IslandClient.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(AttachmentClient::onClientTick);
        // The rain sounds quieter from inside a Tractor Cab (it stops at the cab's roof by a mixin).
        NeoForge.EVENT_BUS.addListener(CabWeather::onPlaySound);
        // The Farm Golem's model, with the harvest in its basket.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(FarmGolemModel.LAYER, FarmGolemModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(FarmGolems.ENTITY.get(), FarmGolemRenderer::new));
        // The Farm Dog's model, in its coat and collar.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(FarmDogModel.LAYER, FarmDogModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(FarmDogs.ENTITY.get(), FarmDogRenderer::farmDog));
        // The Border Collie and the Corgi, drawn like the Farm Dog with models of their own.
        io.github.reiko45.reikosfarming.client.HerdingDogClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.DogsClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.PetsClient.register(modEventBus);
        // Ducks, in their plumage, and fluffy yellow ducklings.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(DuckModel.LAYER, DuckModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Ducks.ENTITY.get(), DuckRenderer::new));
        // Turkeys, in their plumage, fanning their tails, and mice.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(TurkeyModel.LAYER, TurkeyModel::createBodyLayer);
            event.registerLayerDefinition(MouseModel.LAYER, MouseModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Turkeys.ENTITY.get(), TurkeyRenderer::new);
            event.registerEntityRenderer(Mice.ENTITY.get(), MouseRenderer::new);
        });
        // Geese, in their breeds' plumage, honking and pecking.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(GooseModel.LAYER, GooseModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Geese.ENTITY.get(), GooseRenderer::new));
        // Quail in their plumage, scurrying, and the quail in a Quail Cage, pecking at the straw by its egg tray.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.QuailModel.LAYER,
                        io.github.reiko45.reikosfarming.client.QuailModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get(),
                    io.github.reiko45.reikosfarming.client.QuailRenderer::new);
            event.registerBlockEntityRenderer(io.github.reiko45.reikosfarming.quail.Quails.QUAIL_CAGE_BLOCK_ENTITY.get(),
                    io.github.reiko45.reikosfarming.client.QuailCageRenderer::new);
        });
        // Water buffalo, with their yoke and plough when they wear it.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.WaterBuffaloModel.LAYER,
                        io.github.reiko45.reikosfarming.client.WaterBuffaloModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.ENTITY.get(),
                        io.github.reiko45.reikosfarming.client.WaterBuffaloRenderer::new));
        // Ostriches (cocks black and white, hens grey-brown) and emus, kicking and bounding over fences, and fallow deer with the
        // antlers of the bucks' year.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.RatiteModel.OSTRICH_LAYER,
                    io.github.reiko45.reikosfarming.client.RatiteModel::createOstrichLayer);
            event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.RatiteModel.EMU_LAYER,
                    io.github.reiko45.reikosfarming.client.RatiteModel::createEmuLayer);
            event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.FallowDeerModel.LAYER,
                    io.github.reiko45.reikosfarming.client.FallowDeerModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH.get(),
                    io.github.reiko45.reikosfarming.client.RatiteRenderer::ostrich);
            event.registerEntityRenderer(io.github.reiko45.reikosfarming.ratite.Ratites.EMU.get(),
                    io.github.reiko45.reikosfarming.client.RatiteRenderer::emu);
            event.registerEntityRenderer(io.github.reiko45.reikosfarming.deer.Deer.ENTITY.get(),
                    io.github.reiko45.reikosfarming.client.FallowDeerRenderer::new);
        });
        // Yaks in their four coats, with the skirt of long hair they lose to the shears.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.YakModel.LAYER,
                        io.github.reiko45.reikosfarming.client.YakModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(io.github.reiko45.reikosfarming.yak.Yaks.ENTITY.get(),
                        io.github.reiko45.reikosfarming.client.YakRenderer::new));
        // Bison, with the winter cape they lose to the shears, and barn owls; Bison Wool in its colour.
        io.github.reiko45.reikosfarming.client.BisonOwlClient.register(modEventBus);
        // Oxen in their coats, with the yoke on while they work, and musk oxen in their qiviut.
        io.github.reiko45.reikosfarming.client.OxMuskOxClient.register(modEventBus);
        // Ponies built by breed in horse coats, the Pony Cart with its turning wheels, and mule deer and pronghorn.
        io.github.reiko45.reikosfarming.client.PonyRangeClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.GuineaCamelClient.register(modEventBus);
        // Mini cows, goats and pigs on short legs, and alpacas in their fleece.
        io.github.reiko45.reikosfarming.client.MiniAlpacaClient.register(modEventBus);
        // Reindeer, and the Reindeer Sled with its traces to the team pulling it.
        io.github.reiko45.reikosfarming.client.ReindeerClient.register(modEventBus);
        // The Horse Plough, Harrow and Seeder, with their traces to the animal pulling them.
        io.github.reiko45.reikosfarming.client.HorseImplementsClient.register(modEventBus);
        // The parts of the Turning Bin and the Farm Bell that move, drawn by their renderers.
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(TurningBinRenderer.DRUM);
            event.register(FarmBellRenderer.BELL);
        });
        // The Windmill's sails, and the Water Wheel.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WindmillRenderer.LAYER, WindmillRenderer::createLayer);
            event.registerLayerDefinition(WaterWheelRenderer.LAYER, WaterWheelRenderer::createLayer);
            event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.MillSweepRenderer.LAYER,
                    io.github.reiko45.reikosfarming.client.MillSweepRenderer::createLayer);
            event.registerLayerDefinition(io.github.reiko45.reikosfarming.client.SaddlebagsLayer.LAYER,
                    io.github.reiko45.reikosfarming.client.SaddlebagsLayer::createLayer);
        });
        // Saddlebags on donkeys and mules.
        modEventBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            net.minecraft.client.renderer.entity.ChestedHorseRenderer<net.minecraft.world.entity.animal.horse.Donkey> donkey =
                    event.getRenderer(net.minecraft.world.entity.EntityType.DONKEY);
            if (donkey != null) {
                donkey.addLayer(new io.github.reiko45.reikosfarming.client.SaddlebagsLayer<>(donkey, event.getEntityModels()));
            }
            net.minecraft.client.renderer.entity.ChestedHorseRenderer<net.minecraft.world.entity.animal.horse.Mule> mule =
                    event.getRenderer(net.minecraft.world.entity.EntityType.MULE);
            if (mule != null) {
                mule.addLayer(new io.github.reiko45.reikosfarming.client.SaddlebagsLayer<>(mule, event.getEntityModels()));
            }
        });
        // The Seed Vault's screen.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(SeedVaults.MENU.get(), SeedVaultScreen::new));
        // The Bakery Oven's screen, the batch drawn on its hearth, and what it bakes gathered again when the recipes change.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(Bakery.BAKERY_OVEN_MENU.get(), BakeryOvenScreen::new));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Bakery.BAKERY_OVEN_BLOCK_ENTITY.get(), BakeryOvenRenderer::new));
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> OvenRecipes.forget());
        // The Canning Stove's screen, and what's kept on a Pantry Shelf.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(Canning.CANNING_STOVE_MENU.get(), CanningStoveScreen::new));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Pantry.PANTRY_SHELF_BLOCK_ENTITY.get(), PantryShelfRenderer::new));
        // A Milking Machine's hose, out to the animal it's milking.
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(MilkingParlor.MILKING_MACHINE_BLOCK_ENTITY.get(), MilkingMachineRenderer::new));
        // The Spore Jar shows which spores it holds.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ReikosFarmingClient::registerItemProperties));
        // Compost Tea is see-through like water.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ReikosFarmingClient::registerFluidRenderTypes));
        // Forget the last world's discovered crosses when leaving it.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientDiscoveries.clear());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientCatalog.clear());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientAnimalChecklist.clear());
        // A Harvest Sack shows a knot when it's tied shut.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(Textiles.HARVEST_SACK.get(),
                ReikosFarming.id("tied"), (stack, level, entity, seed) -> HarvestSackItem.isOpen(stack) ? 0.0F : 1.0F)));
        // Dyed cloth and Harvest Sacks show their colour, and a Dye Vat's bath its dye. The vat shows the cloth soaking in
        // it, and a Cellar Shelf what's kept on it.
        modEventBus.addListener(ReikosFarmingClient::registerDyeColors);
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(Dyeing.DYE_VAT_BLOCK_ENTITY.get(), DyeVatRenderer::new);
            event.registerBlockEntityRenderer(RootCellars.SHELF_BLOCK_ENTITY.get(), CellarShelfRenderer::new);
        });
        // Drinks standing in an Ice Box, the catch in a Fish Trap, and what a chilled drink does.
        IceHouseClient.register(modEventBus);
        // The Bottle Rack, Bar Counter and Infusion Jar, the tipsy wobble, and drink tooltips.
        DrinksClient.register(modEventBus);
        // Glasses standing on tables, and full glasses tinted the colour of their drink.
        DrinkwareClient.register(modEventBus);
        // The Spinning Wheel turning, yarn and knitted clothes in their colours.
        KnittingClient.register(modEventBus);
        // A scythe held in both hands, and wound back for a sweep.
        ScytheClient.register(modEventBus);
        // Carp and trout and their fry, and the meat lying on a Butchery Block.
        FishFarmingClient.register(modEventBus);
        // The Sewing Table's screen, and quilts, curtains, rugs and overalls in the colours of their cloth.
        SewingClient.register(modEventBus);
        // Labels with an item and writing on them, and Seed Packets with their seeds printed on the front.
        PapermakingClient.register(modEventBus);
        // How hot peppers, sauces and spiced food are; bouquets and wreaths in their flowers' colours, flowers on the Florist's
        // Bench and in vases, and pressed flowers.
        FloristClient.register(modEventBus);
        // What leans on a Toaster Rack and what's piled on a Sandwich Board, and sandwiches striped in their fillings' colours.
        KitchenClient.register(modEventBus);
        // Loaves, pies and pastries on Bread Shelves and in Bakery Counters.
        BakeShopClient.register(modEventBus);
        // What lies on a Griddle, and pies and quiches in their fillings' colours.
        io.github.reiko45.reikosfarming.client.WorldBreadClient.register(modEventBus);
        // Cakes in their frosting, sponge and piping colours, what's on a Cake Stand, and cookies and cutters in their shapes.
        io.github.reiko45.reikosfarming.client.CakeClient.register(modEventBus);
        io.github.reiko45.reikosfarming.client.FryerHolidayClient.register(modEventBus);
        // A cup of tea tinted the colour of the tea, and what a food was seasoned with.
        io.github.reiko45.reikosfarming.client.TeaHouseClient.register(modEventBus);
        // The Market Stall's screen, its canopy in its colour, and the goods and price tags on its counter.
        io.github.reiko45.reikosfarming.client.MarketClient.register(modEventBus);
        // Greywater, and the water in a Wash Tub.
        io.github.reiko45.reikosfarming.client.GreywaterClient.register(modEventBus);
        // The Potter's Wheel's head spinning, and the clay or the pot on it.
        io.github.reiko45.reikosfarming.client.PotteryClient.register(modEventBus);
        // The candy kitchen's pot and spinner, and carved pumpkins.
        io.github.reiko45.reikosfarming.client.CandyDecorClient.register(modEventBus);
        // What's heaped in a Wicker Basket, a Windpump's wheel, a Water Trough's water, and how fresh an egg is.
        io.github.reiko45.reikosfarming.client.WillowWellClient.register(modEventBus);
        // What's on a Felting Table and its rolling pin, felt goods in their colour, and Saddle Pads on horses.
        io.github.reiko45.reikosfarming.client.FeltingClient.register(modEventBus);
        // Hams and sausages hanging on a Curing Rack.
        io.github.reiko45.reikosfarming.client.CuringClient.register(modEventBus);

        // The name of the horse that lives at a Horse Stall, on its name plate.
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Stables.HORSE_STALL_BLOCK_ENTITY.get(), HorseStallRenderer::new));

        // The Seed Drill's model, with the seeds in its box.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(SeedDrillModel.LAYER, SeedDrillModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(SeedDrills.ENTITY.get(), SeedDrillRenderer::new));
        // The Wheelbarrow's model, with its load heaped in the tub.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(WheelbarrowModel.LAYER, WheelbarrowModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Wheelbarrows.ENTITY.get(), WheelbarrowRenderer::new));
    }

    /** A dyed piece's colour on its cloth (layer 0), and a Dye Vat's dye in its water, or the biome's water colour. */
    private static void registerDyeColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            DyeColor color = Dyeing.colorOf(stack);
            return tintIndex == 0 && color != null ? FastColor.ARGB32.opaque(color.getTextureDiffuseColor()) : -1;
        }, Textiles.LINEN.get(), Textiles.COTTON_CLOTH.get(), Textiles.WOOLEN_CLOTH.get(), Sericulture.SILK_CLOTH.get(),
                Textiles.HARVEST_SACK.get(), LlamaFleece.LLAMA_FIBER.get(), LlamaFleece.LLAMA_CLOTH.get(), Papermaking.CANVAS.get(),
                io.github.reiko45.reikosfarming.yak.Yaks.YAK_FIBER.get());
        event.getBlockColors().register((state, level, pos, tintIndex) -> {
            if (state.getValue(DyeVatBlock.DYED)) {
                return state.getValue(DyeVatBlock.COLOR).getTextureDiffuseColor();
            }
            return level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4;
        }, Dyeing.DYE_VAT.get());
    }

    /** The water in a Rain Collector, a Hydroponic Tray or a Water Tower takes the colour of the biome's water, like a cauldron. */
    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4, ModRegistries.RAIN_COLLECTOR.get(), IndoorFarming.HYDROPONIC_TRAY.get(),
                WaterTowers.TANK.get());
        // A Compost Tea Brewer shows its tea brown, and plain water like a cauldron does.
        event.register((state, level, pos, tintIndex) -> {
            if (state.getValue(CompostTeaBrewerBlock.TEA)) {
                return CompostTea.COLOR;
            }
            return level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4;
        }, CompostTea.BREWER.get());
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_overlay");
            }

            @Override
            public int getTintColor() {
                return CompostTea.COLOR;
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                    float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.36F, 0.24F, 0.13F);
            }
        }, CompostTea.TYPE.get());
    }

    @SuppressWarnings("deprecation") // NeoForge still reads fluid render types from here
    private static void registerFluidRenderTypes() {
        ItemBlockRenderTypes.setRenderLayer(CompostTea.SOURCE.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(CompostTea.FLOWING.get(), RenderType.translucent());
    }

    /** {@code reikosfarming:spores}: 0 for an empty Spore Jar, then 1, 2, 3 for each mushroom crop's spores in turn. */
    private static void registerItemProperties() {
        ItemProperties.register(MushroomFarm.SPORE_JAR.get(), ReikosFarming.id("spores"), (stack, level, entity, seed) -> {
            Spores spores = SporeJarItem.getSpores(stack);
            if (spores == null) {
                return 0.0F;
            }
            for (int i = 0; i < MushroomFarm.CROPS.size(); i++) {
                if (MushroomFarm.CROPS.get(i).get() == spores.crop()) {
                    return i + 1;
                }
            }
            return 0.0F;
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Shows what a Produce Crate holds on its front.
        event.registerBlockEntityRenderer(ModRegistries.PRODUCE_CRATE_BLOCK_ENTITY.get(), ProduceCrateRenderer::new);
        // Shows what lies drying on a Drying Rack.
        event.registerBlockEntityRenderer(Drying.DRYING_RACK_BLOCK_ENTITY.get(), DryingRackRenderer::new);
        // Shows the meat and fish hanging in a Smokehouse.
        event.registerBlockEntityRenderer(Smokehouse.SMOKEHOUSE_BLOCK_ENTITY.get(), SmokehouseRenderer::new);
        // Writes what's planted, and how ripe it is, on a Farm Sign's board.
        event.registerBlockEntityRenderer(FarmSigns.BLOCK_ENTITY.get(), FarmSignRenderer::new);
        // Turns a Windmill's sails in the wind, and a Water Wheel in the stream.
        event.registerBlockEntityRenderer(Milling.WINDMILL_BLOCK_ENTITY.get(), WindmillRenderer::new);
        event.registerBlockEntityRenderer(Milling.WATER_WHEEL_BLOCK_ENTITY.get(), WaterWheelRenderer::new);
        // A Mill Sweep's arm, pointing at the donkey, mule or horse walking it round.
        event.registerBlockEntityRenderer(io.github.reiko45.reikosfarming.pack.MillSweeps.MILL_SWEEP_BLOCK_ENTITY.get(),
                io.github.reiko45.reikosfarming.client.MillSweepRenderer::new);
        // Turns a Turning Bin's drum, and swings a Farm Bell after it's rung.
        event.registerBlockEntityRenderer(Composting.TURNING_BIN_BLOCK_ENTITY.get(), TurningBinRenderer::new);
        event.registerBlockEntityRenderer(FarmBells.FARM_BELL_BLOCK_ENTITY.get(), FarmBellRenderer::new);
        // Shows the bunches of herbs hanging from a Drying Hook.
        event.registerBlockEntityRenderer(HerbDrying.DRYING_HOOK_BLOCK_ENTITY.get(), DryingHookRenderer::new);
    }
}
