package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.grain.GrainKind;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.pepper.PepperKind;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import net.minecraft.tags.BiomeTags;
import java.util.concurrent.CompletableFuture;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BiomeTagsProvider;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Biome tags that belong to this mod. */
public final class ModBiomeTagsProvider extends BiomeTagsProvider {
    public ModBiomeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Wild carp live in rivers and swamps; wild trout in rivers (frozen ones too) and the lakes of taigas.
        tag(FishFarming.SPAWNS_CARP).addTag(BiomeTags.IS_RIVER).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag(FishFarming.SPAWNS_TROUT).addTag(BiomeTags.IS_RIVER).addTag(BiomeTags.IS_TAIGA);
        WarmFishKoiData.biomes(this::tag);
        // Water buffalo wallow in swamps and mangroves, and graze the wet edges of jungles.
        tag(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.SPAWNS_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.SPARSE_JUNGLE);
        // Ostriches roam the savanna; emus the dry scrub of windswept savannas and badlands. Fallow deer browse open woods.
        tag(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_SPAWNS_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU);
        tag(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_SPAWNS_IN).add(Biomes.WINDSWEPT_SAVANNA, Biomes.BADLANDS,
                Biomes.WOODED_BADLANDS);
        tag(io.github.reiko45.reikosfarming.deer.Deer.SPAWNS_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST,
                Biomes.DARK_FOREST, Biomes.FLOWER_FOREST, Biomes.MEADOW);
        // Yaks roam the high, cold mountains: snowy slopes, groves and windswept hills.
        tag(io.github.reiko45.reikosfarming.yak.Yaks.SPAWNS_IN).add(Biomes.SNOWY_SLOPES, Biomes.GROVE, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST);
        // Reindeer roam the snowy north: snowy taiga and snowy plains, groves and the ice spikes.
        tag(io.github.reiko45.reikosfarming.reindeer.Reindeer.SPAWNS_IN).add(Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS, Biomes.GROVE,
                Biomes.ICE_SPIKES);
        // Elk roam the taiga and the mountain meadows; moose the northern woods, the snowy taiga and the swamps, where they wade.
        // A few wild ferrets hunt the rabbits of the woods and meadows.
        tag(io.github.reiko45.reikosfarming.elk.ElkMoose.ELK_SPAWNS_IN).add(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.MEADOW);
        tag(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE_SPAWNS_IN).add(Biomes.TAIGA, Biomes.SNOWY_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SWAMP);
        tag(io.github.reiko45.reikosfarming.ferret.Ferrets.SPAWNS_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FLOWER_FOREST, Biomes.MEADOW, Biomes.TAIGA);
        // Crayfish creep about the beds of rivers and swamps.
        tag(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.SPAWNS_IN).addTag(BiomeTags.IS_RIVER).add(Biomes.SWAMP,
                Biomes.MANGROVE_SWAMP);
        // Bison roam the open plains, the snowy plains too: their thick winter coats keep out the cold.
        tag(io.github.reiko45.reikosfarming.bison.Bison.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SNOWY_PLAINS);
        // Flocks of guinea fowl scratch about the savanna; a few wild camels wander the desert.
        tag(io.github.reiko45.reikosfarming.guinea.GuineaFowl.SPAWNS_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        tag(io.github.reiko45.reikosfarming.camel.Camels.SPAWNS_IN).add(Biomes.DESERT);
        // Peafowl strut about the jungle, as they do the forests of India and Java.
        tag(io.github.reiko45.reikosfarming.peafowl.Peafowl.SPAWNS_IN).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        // Rock doves nest on sea cliffs and crags, and feed out over the fields.
        tag(io.github.reiko45.reikosfarming.pigeon.Pigeons.SPAWNS_IN).add(Biomes.STONY_SHORE, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.MEADOW, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        // Pheasants keep to woodland edges and the fields beside them; partridges to open grassland and scrub.
        tag(io.github.reiko45.reikosfarming.gamebird.GameBirds.SPAWNS_PHEASANTS).add(Biomes.FOREST, Biomes.BIRCH_FOREST,
                Biomes.FLOWER_FOREST, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
        tag(io.github.reiko45.reikosfarming.gamebird.GameBirds.SPAWNS_PARTRIDGES).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
                Biomes.MEADOW, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA);
        // Now and then a few mini cows, goats or pigs in the gentlest, flowery country.
        tag(io.github.reiko45.reikosfarming.mini.MiniAnimals.SPAWNS_IN).add(Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS,
                Biomes.CHERRY_GROVE);
        // Alpacas graze the high grassland, as they do the Andes: meadows, windswept hills and savanna plateaus.
        tag(io.github.reiko45.reikosfarming.alpaca.Alpacas.SPAWNS_IN).add(Biomes.MEADOW, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.SAVANNA_PLATEAU);
        // Musk oxen graze the frozen tundra: the snowy plains, the ice spikes and the edges of the snowy taiga.
        tag(io.github.reiko45.reikosfarming.muskox.MuskOxen.SPAWNS_IN).add(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.SNOWY_TAIGA);
        // Guinea pigs live wild in the grass of meadows and plains; capybaras by the water in swamps, mangroves and sparse jungle.
        tag(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.SPAWNS_IN).add(Biomes.MEADOW, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        tag(io.github.reiko45.reikosfarming.capybara.Capybaras.SPAWNS_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.SPARSE_JUNGLE);
        // Greater rheas live on the open plains, and the smaller Darwin's rheas up on the cold, windswept hills; alligators in
        // warm swamps and mangroves.
        tag(io.github.reiko45.reikosfarming.ratite.Rheas.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS);
        tag(io.github.reiko45.reikosfarming.alligator.Alligators.SPAWNS_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        // Hedgehogs live wild where there's grass and leaf litter: the plains and meadows, and the broadleaf woods.
        tag(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
                Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST);
        // Badgers dig their setts in the woods and meadows; moles tunnel under any good grassland; wild boar root through the
        // woods and the taiga.
        tag(io.github.reiko45.reikosfarming.badger.Badgers.SPAWNS_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.MEADOW);
        tag(io.github.reiko45.reikosfarming.mole.Moles.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
                Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST);
        tag(io.github.reiko45.reikosfarming.boar.WildBoars.SPAWNS_IN).add(Biomes.FOREST, Biomes.DARK_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        // Pond turtles live along rivers and in swamps, where there are logs to bask on.
        tag(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        // Red-tailed hawks soar over open country; bald eagles fish along rivers and golden eagles hunt the mountains.
        // Hummingbirds live where it's full of flowers and in the jungle, and woodpeckers in the woods.
        tag(io.github.reiko45.reikosfarming.raptor.Raptors.HAWKS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
                Biomes.SAVANNA, Biomes.WINDSWEPT_HILLS, Biomes.BADLANDS);
        tag(io.github.reiko45.reikosfarming.raptor.Raptors.EAGLES_SPAWN_IN).add(Biomes.RIVER, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.MEADOW, Biomes.GROVE);
        tag(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.SPAWNS_IN).addTag(BiomeTags.IS_JUNGLE).add(Biomes.FLOWER_FOREST,
                Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.SUNFLOWER_PLAINS);
        tag(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SPAWNS_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.SWAMP);
        // Monkeys, toucans, macaws and sloths live in the jungles. Weasels live anywhere with cover and mice, up into the snow (where
        // they're white), wolverines in the cold north, and red pandas in the bamboo and the mountain woods.
        tag(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_IN).addTag(BiomeTags.IS_JUNGLE);
        tag(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASELS_SPAWN_IN).add(Biomes.PLAINS, Biomes.MEADOW, Biomes.FOREST,
                Biomes.BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS);
        tag(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WOLVERINES_SPAWN_IN).add(Biomes.TAIGA, Biomes.SNOWY_TAIGA,
                Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.GROVE, Biomes.SNOWY_PLAINS, Biomes.SNOWY_SLOPES);
        tag(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.RED_PANDAS_SPAWN_IN).add(Biomes.BAMBOO_JUNGLE, Biomes.CHERRY_GROVE,
                Biomes.GROVE);
        // Raccoons live in the woods and by the water, skunks on the plains and woodland edges, and opossums in the woods,
        // swamps and plains.
        tag(io.github.reiko45.reikosfarming.critter.NightCritters.RACCOONS_SPAWN_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST,
                Biomes.BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.RIVER);
        tag(io.github.reiko45.reikosfarming.critter.NightCritters.SKUNKS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
                Biomes.MEADOW, Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST);
        tag(io.github.reiko45.reikosfarming.critter.NightCritters.OPOSSUMS_SPAWN_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST,
                Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.PLAINS);
        // Black bears live in the woods, the taiga and swamps; grizzlies in the cold north, the big timber and the mountain
        // meadows. Coyotes roam the open country, and bobcats the woods, swamps and wooded badlands.
        tag(io.github.reiko45.reikosfarming.bear.Bears.BLACK_BEARS_SPAWN_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.SWAMP, Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.bear.Bears.GRIZZLY_BEARS_SPAWN_IN).add(Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.MEADOW, Biomes.WINDSWEPT_HILLS, Biomes.SNOWY_PLAINS);
        tag(io.github.reiko45.reikosfarming.predator.Predators.COYOTES_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA,
                Biomes.SAVANNA_PLATEAU, Biomes.DESERT, Biomes.BADLANDS, Biomes.WINDSWEPT_HILLS);
        tag(io.github.reiko45.reikosfarming.predator.Predators.BOBCATS_SPAWN_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.TAIGA,
                Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.SWAMP, Biomes.WOODED_BADLANDS);
        SafariData.biomes(this::tag);
        PlainsData.biomes(this::tag);
        // Squirrels live in the woods, broadleaf and pine; in the pine and spruce woods they're red squirrels. Beavers and
        // otters live along rivers and in swamps.
        tag(io.github.reiko45.reikosfarming.squirrel.Squirrels.SPAWNS_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        tag(io.github.reiko45.reikosfarming.squirrel.Squirrels.RED_SQUIRREL_BIOMES).add(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SNOWY_TAIGA, Biomes.GROVE);
        // Porcupines live in the woods, broadleaf and pine, and so do chipmunks (the small grey ones in the pines); prairie dogs dig
        // their towns on the open plains.
        tag(io.github.reiko45.reikosfarming.porcupine.Porcupines.SPAWNS_IN).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA,
                Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.SPAWNS_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST, Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.LEAST_CHIPMUNK_BIOMES).add(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SNOWY_TAIGA, Biomes.GROVE, Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.SAVANNA,
                Biomes.SAVANNA_PLATEAU);
        // Lizards live wherever it's warm: collared ones in the deserts, green anoles in the jungles and swamps. Garden snakes like
        // it milder, and damper.
        tag(io.github.reiko45.reikosfarming.reptile.Reptiles.LIZARDS_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST,
                Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS,
                Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag(io.github.reiko45.reikosfarming.reptile.Reptiles.COLLARED_LIZARD_BIOMES).add(Biomes.DESERT, Biomes.BADLANDS,
                Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);
        tag(io.github.reiko45.reikosfarming.reptile.Reptiles.ANOLE_BIOMES).add(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE,
                Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        tag(io.github.reiko45.reikosfarming.reptile.Reptiles.SNAKES_SPAWN_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW,
                Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.SWAMP);
        tag(io.github.reiko45.reikosfarming.beaver.Beavers.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP);
        tag(io.github.reiko45.reikosfarming.otter.Otters.SPAWNS_IN).add(Biomes.RIVER, Biomes.SWAMP);
        ShorelineData.biomes(this::tag);
        MountainDesertData.biomes(this::tag);
        SeaLifeData.biomes(this::tag);
        WetlandCaveData.biomes(this::tag);
        ShowyCleanupData.biomes(this::tag);
        AustralianBugData.biomes(this::tag);
        BigReptileDownUnderData.biomes(this::tag);
        ArcticReefData.biomes(this::tag);
        CreepyCrawlyData.biomes(this::tag);
        RiverDeepData.biomes(this::tag);
        KelpReefData.biomes(this::tag);
        GameFishData.biomes(this::tag);
        WoodPetData.biomes(this::tag);
        ForestWildsData.biomes(this::tag);
        IslandData.biomes(this::tag);
        RainforestData.biomes(this::tag);
        NightForestData.biomes(this::tag);
        HighlandSteppeData.biomes(this::tag);
        WorkingWildDogData.biomes(this::tag);
        DuneCatData.biomes(this::tag);
        // Ponies run wild in meadows and on the windswept hills; mule deer on the dry plateaus and in the wooded badlands, and
        // pronghorn on the open savanna.
        tag(io.github.reiko45.reikosfarming.pony.Ponies.SPAWNS_IN).add(Biomes.MEADOW, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER_SPAWNS_IN).add(Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA,
                Biomes.WOODED_BADLANDS);
        tag(io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN_SPAWNS_IN).add(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU,
                Biomes.WINDSWEPT_SAVANNA);
        // Shellfish grow in salt water: the sea, beaches and shores, and mangroves. Oysters like it warm, mussels cold.
        tag(io.github.reiko45.reikosfarming.shellfish.Shellfish.SALT_WATER).addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH)
                .add(Biomes.MANGROVE_SWAMP, Biomes.STONY_SHORE);
        tag(io.github.reiko45.reikosfarming.shellfish.Shellfish.WARM_SEAS).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN,
                Biomes.DEEP_LUKEWARM_OCEAN, Biomes.MANGROVE_SWAMP);
        tag(io.github.reiko45.reikosfarming.shellfish.Shellfish.COLD_SEAS).add(Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN,
                Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.SNOWY_BEACH);
        // Swans live wild in pairs on rivers and in swamps (whoopers on the frozen rivers); Pond Algae grows wild in swamps.
        tag(io.github.reiko45.reikosfarming.swan.Swans.SPAWNS_IN).add(Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.SWAMP);
        tag(io.github.reiko45.reikosfarming.swan.Swans.HAS_WILD_ALGAE).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
        // Farm Dogs live wild in open grassland, where farms are.
        tag(FarmDogs.SPAWNS_IN).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
        HerdingDogData.biomes(this::tag);
        // Ducks live by rivers and in swamps, and in the plains and woods round about.
        tag(Ducks.SPAWNS_IN).addTag(BiomeTags.IS_RIVER).add(Biomes.SWAMP, Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST);
        // Wild turkeys live in open woods and the meadows and plains at their edges.
        tag(Turkeys.SPAWNS_IN).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST,
                Biomes.DARK_FOREST, Biomes.MEADOW, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        // Wild geese graze by rivers and on the plains, meadows and swamps round about.
        tag(io.github.reiko45.reikosfarming.goose.Geese.SPAWNS_IN).addTag(BiomeTags.IS_RIVER)
                .add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.SWAMP);
        // Quail hide in the long grass of plains, meadows and savannas.
        tag(io.github.reiko45.reikosfarming.quail.Quails.SPAWNS_IN).addTag(BiomeTags.IS_SAVANNA)
                .add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
        // Kitchen herbs grow wild where their seeds turn up in the grass: basil in warm jungles and savannas, mint by water,
        // parsley on the plains, rosemary on dry sunny ground, thyme on the hills.
        tag(io.github.reiko45.reikosfarming.planter.HerbKind.BASIL.wildBiomes()).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA);
        tag(io.github.reiko45.reikosfarming.planter.HerbKind.MINT.wildBiomes()).addTag(BiomeTags.IS_RIVER)
                .add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.FOREST);
        tag(io.github.reiko45.reikosfarming.planter.HerbKind.PARSLEY.wildBiomes()).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW);
        tag(io.github.reiko45.reikosfarming.planter.HerbKind.ROSEMARY.wildBiomes()).addTag(BiomeTags.IS_SAVANNA)
                .add(Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.WINDSWEPT_SAVANNA);
        tag(io.github.reiko45.reikosfarming.planter.HerbKind.THYME.wildBiomes()).add(Biomes.MEADOW, Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.CHERRY_GROVE);
        // Tea grows wild on the misty slopes of cherry groves and meadows, and in bamboo jungles; coffee in every jungle.
        tag(TeaAndCoffee.HAS_WILD_TEA_BUSHES).add(Biomes.CHERRY_GROVE, Biomes.MEADOW, Biomes.BAMBOO_JUNGLE);
        tag(TeaAndCoffee.HAS_WILD_COFFEE_BUSHES).addTag(BiomeTags.IS_JUNGLE);
        // Mulberry Bushes in broadleaf woods: forests, flower forests and birch forests.
        tag(Sericulture.HAS_WILD_MULBERRY_BUSHES).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST);
        // Juniper Bushes on the cold slopes of taigas and windswept hills, Agaves on the sand of deserts and badlands.
        tag(Spirits.HAS_WILD_JUNIPER).addTag(BiomeTags.IS_TAIGA).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST,
                Biomes.WINDSWEPT_GRAVELLY_HILLS);
        tag(Spirits.HAS_WILD_AGAVE).add(Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
        // Wormwood on the dry, sunny ground of plains, meadows and savannas.
        // Soil is acid under conifers, in swamps and in jungles, and alkaline in the dry country and on beaches.
        tag(io.github.reiko45.reikosfarming.soil.SoilAcidity.ACIDIC_SOIL_BIOMES).addTag(BiomeTags.IS_TAIGA).addTag(BiomeTags.IS_JUNGLE)
                .addTag(net.neoforged.neoforge.common.Tags.Biomes.IS_SWAMP).addTag(net.neoforged.neoforge.common.Tags.Biomes.IS_CONIFEROUS_TREE)
                .add(Biomes.DARK_FOREST, Biomes.GROVE);
        tag(io.github.reiko45.reikosfarming.soil.SoilAcidity.ALKALINE_SOIL_BIOMES).addTag(BiomeTags.IS_BADLANDS).addTag(BiomeTags.IS_SAVANNA)
                .addTag(BiomeTags.IS_BEACH).addTag(net.neoforged.neoforge.common.Tags.Biomes.IS_DESERT).add(Biomes.DESERT);
        tag(FortifiedWines.HAS_WILD_WORMWOOD).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.SAVANNA);
        // Pepper vines climb in every jungle, cinnamon grows in savannas and sparse jungles, vanilla orchids in the wettest jungles.
        tag(SpiceGarden.wildBiomes(SpiceKind.PEPPER)).addTag(BiomeTags.IS_JUNGLE);
        tag(SpiceGarden.wildBiomes(SpiceKind.CINNAMON)).addTag(BiomeTags.IS_SAVANNA).add(Biomes.SPARSE_JUNGLE);
        tag(SpiceGarden.wildBiomes(SpiceKind.VANILLA)).add(Biomes.JUNGLE, Biomes.BAMBOO_JUNGLE);
        // What a Fish Trap catches depends on the water: warm seas first, then any sea or beach, rivers, swamps; anywhere else
        // is a pond.
        tag(FishTraps.WaterKind.WARM_OCEAN.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        tag(FishTraps.WaterKind.OCEAN.biomes()).addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH);
        tag(FishTraps.WaterKind.RIVER.biomes()).addTag(BiomeTags.IS_RIVER);
        tag(FishTraps.WaterKind.SWAMP.biomes()).addTag(Tags.Biomes.IS_SWAMP);
        // Wild rice in the grass of swamps, jungles and riversides.
        tag(SakeBrewing.WILD_RICE_BIOMES).addTag(Tags.Biomes.IS_SWAMP).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_RIVER);
        // Wild sorghum in the grass of savannas, where it first grew.
        tag(GrainSpirits.WILD_SORGHUM_BIOMES).addTag(BiomeTags.IS_SAVANNA);
        // Wild peanuts in the grass of jungles and savannas, warm lands like the ones they first grew in.
        tag(Peanuts.WILD_PEANUT_BIOMES).addTag(BiomeTags.IS_JUNGLE).addTag(BiomeTags.IS_SAVANNA);
        // Chickpeas grow wild on savannas, and garlic in woods.
        tag(io.github.reiko45.reikosfarming.spread.SpreadCrop.CHICKPEA.wildBiomes()).addTag(BiomeTags.IS_SAVANNA);
        tag(io.github.reiko45.reikosfarming.spread.SpreadCrop.GARLIC.wildBiomes()).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.DARK_FOREST,
                Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FLOWER_FOREST);
        // The root crops: ginger wild in jungles, turmeric on savannas, wasabi by the cool streams of cherry groves and old taigas,
        // sugar beets in the cool of taigas and windswept hills, and saffron crocuses on meadows.
        tag(io.github.reiko45.reikosfarming.rootcrop.RootCrop.GINGER.wildBiomes()).addTag(BiomeTags.IS_JUNGLE);
        tag(io.github.reiko45.reikosfarming.rootcrop.RootCrop.TURMERIC.wildBiomes()).addTag(BiomeTags.IS_SAVANNA);
        tag(io.github.reiko45.reikosfarming.rootcrop.RootCrop.WASABI.wildBiomes()).add(Biomes.CHERRY_GROVE, Biomes.OLD_GROWTH_PINE_TAIGA,
                Biomes.OLD_GROWTH_SPRUCE_TAIGA);
        tag(io.github.reiko45.reikosfarming.rootcrop.RootCrop.SUGAR_BEET.wildBiomes()).addTag(BiomeTags.IS_TAIGA).add(Biomes.WINDSWEPT_HILLS,
                Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST);
        tag(io.github.reiko45.reikosfarming.rootcrop.RootSpices.WILD_SAFFRON_BIOMES).add(Biomes.MEADOW);
        // The wildflowers: clover and buckwheat in the plains, lavender on meadows and in cherry groves, heather on the moors of
        // windswept hills and taigas, fireweed in the cool woods of taigas and windswept forests. Wild strawberries in woods,
        // flower forests and meadows.
        tag(Meadows.wildBiomes(WildflowerKind.CLOVER)).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.FOREST);
        tag(Meadows.wildBiomes(WildflowerKind.LAVENDER)).add(Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.FLOWER_FOREST, Biomes.SAVANNA_PLATEAU);
        tag(Meadows.wildBiomes(WildflowerKind.HEATHER)).add(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.TAIGA,
                Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.GROVE);
        tag(Meadows.wildBiomes(WildflowerKind.BUCKWHEAT)).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.BIRCH_FOREST);
        tag(Meadows.wildBiomes(WildflowerKind.FIREWEED)).add(Biomes.TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.WINDSWEPT_FOREST,
                Biomes.SNOWY_TAIGA);
        tag(GreenhouseFruits.HAS_WILD_STRAWBERRIES).add(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.MEADOW,
                Biomes.DARK_FOREST);
        // Hawthorn and blackthorn hedgerows across plains, meadows and the edges of woods; elder in broadleaf woods and by rivers.
        tag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HAS_WILD_THORN_HEDGES).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS,
                Biomes.MEADOW, Biomes.FOREST, Biomes.FLOWER_FOREST);
        tag(io.github.reiko45.reikosfarming.hedge.Hedgerows.HAS_WILD_ELDER).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.FLOWER_FOREST,
                Biomes.DARK_FOREST, Biomes.RIVER);
        // Wild hemp in the grass of plains, meadows and the cool steppes of taigas.
        tag(io.github.reiko45.reikosfarming.paper.Papermaking.WILD_HEMP_BIOMES).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW)
                .addTag(BiomeTags.IS_TAIGA);
        // Hot peppers in the grass of hot lands: jalapeños in savannas and badlands, chili peppers in savannas and jungles,
        // habaneros in jungles. The ghost pepper is only ever crossbred.
        tag(PepperKind.JALAPENO.wildBiomes()).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_BADLANDS);
        tag(PepperKind.CHILI_PEPPER.wildBiomes()).addTag(BiomeTags.IS_SAVANNA).addTag(BiomeTags.IS_JUNGLE);
        tag(PepperKind.HABANERO.wildBiomes()).addTag(BiomeTags.IS_JUNGLE);
        // The bread grains in the grass where they'd grow: hardy rye in the taiga, barley on the plains, oats in cool, damp
        // woods, and spelt on meadows and windswept hills.
        tag(GrainKind.RYE.wildBiomes()).addTag(BiomeTags.IS_TAIGA);
        tag(GrainKind.BARLEY.wildBiomes()).add(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
        tag(GrainKind.OATS.wildBiomes()).add(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FLOWER_FOREST);
        tag(GrainKind.SPELT.wildBiomes()).add(Biomes.MEADOW, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS);
        // Willow Cuttings in the grass of swamps and riverbanks.
        tag(io.github.reiko45.reikosfarming.basketry.Basketry.WILD_WILLOW_BIOMES).addTag(Tags.Biomes.IS_SWAMP).addTag(BiomeTags.IS_RIVER);
        // A well strikes water at sea level in wet lands, by rivers and on beaches, and deep down in deserts, savannas and
        // badlands. Everywhere else it's some way under sea level (see Wells.waterTable).
        tag(io.github.reiko45.reikosfarming.well.Wells.SHALLOW_WATER_TABLE).addTag(Tags.Biomes.IS_WET_OVERWORLD)
                .addTag(Tags.Biomes.IS_SWAMP).addTag(BiomeTags.IS_RIVER).addTag(BiomeTags.IS_BEACH);
        tag(io.github.reiko45.reikosfarming.well.Wells.DEEP_WATER_TABLE).addTag(Tags.Biomes.IS_DRY_OVERWORLD);
        // Stony ground, where tilling turns up more field stones: hills and mountains, and stony shores.
        tag(io.github.reiko45.reikosfarming.fieldstone.FieldStones.STONY_GROUND).addTag(BiomeTags.IS_MOUNTAIN).addTag(BiomeTags.IS_HILL)
                .add(Biomes.STONY_SHORE, Biomes.WINDSWEPT_GRAVELLY_HILLS);
    }
}
