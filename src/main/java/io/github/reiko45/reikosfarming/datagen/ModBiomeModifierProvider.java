package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.silk.MulberryBushBlock;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.spirits.AgaveBlock;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.fortified.WormwoodBlock;
import io.github.reiko45.reikosfarming.tea.BeverageBushBlock;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import io.github.reiko45.reikosfarming.spice.SpicePlantBlock;
import io.github.reiko45.reikosfarming.fruit.StrawberryPlantBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.wildlife.CommonAnimalsModifier;
import io.github.reiko45.reikosfarming.wildlife.Wildlife;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import io.github.reiko45.reikosfarming.hedge.HedgeKind;
import io.github.reiko45.reikosfarming.hedge.HedgerowFeature;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Biome modifiers that belong to this mod, and the features they add: where its mobs live wild, and its wild bushes. */
public final class ModBiomeModifierProvider extends DatapackBuiltinEntriesProvider {
    /** Farm Dogs in the plains and meadows, rarer than cows: a weight of 3, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> FARM_DOG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("farm_dog_spawns"));
    /** Border Collies on the windswept hills: a weight of 3, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> BORDER_COLLIE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("border_collie_spawns"));
    /** Corgis in flower forests, forests and birch forests: a weight of 2, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> CORGI_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("corgi_spawns"));

    /** Ducks by rivers, in swamps, plains and woods: a weight of 6, in twos to fours. */
    public static final ResourceKey<BiomeModifier> DUCK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("duck_spawns"));
    /** Turkeys in woods and meadows: a weight of 5, in twos to fours. */
    public static final ResourceKey<BiomeModifier> TURKEY_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("turkey_spawns"));
    /** Geese by rivers and on plains, meadows and swamps: a weight of 4, in twos to fours. */
    public static final ResourceKey<BiomeModifier> GOOSE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("goose_spawns"));
    /** Quail in grassland and savanna: a weight of 6, in coveys of two to five. */
    public static final ResourceKey<BiomeModifier> QUAIL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("quail_spawns"));
    /** Water buffalo in swamps and mangroves and on the edges of jungles: a weight of 6, in twos to fours. */
    public static final ResourceKey<BiomeModifier> WATER_BUFFALO_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("water_buffalo_spawns"));
    /** Ostriches on the savanna, emus in the dry scrub of windswept savannas and badlands: weights of 4, in twos to fours. */
    public static final ResourceKey<BiomeModifier> OSTRICH_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("ostrich_spawns"));
    public static final ResourceKey<BiomeModifier> EMU_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("emu_spawns"));
    /** Fallow deer in open woods and meadows: a weight of 6, in herds of two to five. */
    public static final ResourceKey<BiomeModifier> FALLOW_DEER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("fallow_deer_spawns"));
    /** Yaks on snowy slopes, in groves and on windswept hills: a weight of 5, in herds of two to five. */
    public static final ResourceKey<BiomeModifier> YAK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("yak_spawns"));
    /** Reindeer in snowy taiga, snowy plains, groves and ice spikes: a weight of 5, in herds of three to six. */
    public static final ResourceKey<BiomeModifier> REINDEER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("reindeer_spawns"));
    /** Elk in taiga and meadows: a weight of 4, in herds of three to six. */
    public static final ResourceKey<BiomeModifier> ELK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("elk_spawns"));
    /** Moose in taiga, snowy taiga and swamps: a weight of 2, alone or a cow and calf. */
    public static final ResourceKey<BiomeModifier> MOOSE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("moose_spawns"));
    /** Wild ferrets in woods and meadows: a weight of 2, alone or in pairs. */
    public static final ResourceKey<BiomeModifier> FERRET_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("ferret_spawns"));
    /** Crayfish in rivers and swamps: a weight of 5, one to three together. */
    public static final ResourceKey<BiomeModifier> CRAYFISH_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("crayfish_spawns"));
    /** Bison on the plains and snowy plains: a weight of 4, in herds of three to six. */
    public static final ResourceKey<BiomeModifier> BISON_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("bison_spawns"));
    /** Guinea fowl on the savanna: a weight of 6, in flocks of three to six. */
    public static final ResourceKey<BiomeModifier> GUINEA_FOWL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("guinea_fowl_spawns"));
    /** Wild camels in the desert: a weight of 2, alone or two or three together. */
    public static final ResourceKey<BiomeModifier> CAMEL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("camel_spawns"));
    /** Peafowl in the jungle: a weight of 5, in parties of two to four. */
    public static final ResourceKey<BiomeModifier> PEAFOWL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("peafowl_spawns"));
    /** Pigeons on stony shores, windswept hills, meadows and the plains: a weight of 6, in flocks of two to five. */
    public static final ResourceKey<BiomeModifier> PIGEON_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("pigeon_spawns"));
    /** Pheasants in the woods, on the plains and in meadows: a weight of 5, a cock and a hen or two. */
    public static final ResourceKey<BiomeModifier> PHEASANT_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("pheasant_spawns"));
    /** Partridges on the plains, in meadows and on the savanna: a weight of 5, in coveys of three to six. */
    public static final ResourceKey<BiomeModifier> PARTRIDGE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("partridge_spawns"));
    /** Mini cows, goats and pigs in meadows, flower forests, sunflower plains and cherry groves: rare, alone or a few together. */
    public static final ResourceKey<BiomeModifier> MINI_ANIMAL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("mini_animal_spawns"));
    /** Alpacas in meadows, on windswept hills and savanna plateaus: a weight of 5, in herds of two to four. */
    public static final ResourceKey<BiomeModifier> ALPACA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("alpaca_spawns"));
    /** Musk oxen on the snowy plains, the ice spikes and in the snowy taiga: a weight of 4, in herds of three to six. */
    public static final ResourceKey<BiomeModifier> MUSK_OX_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("musk_ox_spawns"));
    /** Guinea pigs in meadows and on the plains: a weight of 2, in little herds of two to four. */
    public static final ResourceKey<BiomeModifier> GUINEA_PIG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("guinea_pig_spawns"));
    /** Capybaras in swamps, mangrove swamps and sparse jungle: a weight of 4, in groups of two to five. */
    public static final ResourceKey<BiomeModifier> CAPYBARA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("capybara_spawns"));
    /** Swans on rivers and in swamps: a weight of 3, in pairs. */
    public static final ResourceKey<BiomeModifier> SWAN_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("swan_spawns"));
    /** Patches of Pond Algae on the still water of swamps. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_POND_ALGAE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_pond_algae"));
    public static final ResourceKey<PlacedFeature> WILD_POND_ALGAE_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_pond_algae"));
    /** Wild Pond Algae in {@code #reikosfarming:has_wild_pond_algae}. */
    public static final ResourceKey<BiomeModifier> WILD_POND_ALGAE_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_pond_algae"));
    /** Rheas on the plains and windswept hills: a weight of 3, in flocks of two to five. */
    public static final ResourceKey<BiomeModifier> RHEA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("rhea_spawns"));
    /** Alligators in swamps and mangrove swamps: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> ALLIGATOR_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("alligator_spawns"));
    /** Hedgehogs in plains, meadows and the broadleaf woods: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> HEDGEHOG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("hedgehog_spawns"));
    /** Badgers in the broadleaf and dark woods and meadows: a weight of 2, one or two at a time. */
    public static final ResourceKey<BiomeModifier> BADGER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("badger_spawns"));
    /** Moles under the plains, meadows and broadleaf woods: a weight of 3, one at a time. */
    public static final ResourceKey<BiomeModifier> MOLE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("mole_spawns"));
    /** Wild boar in the woods and the taiga: a weight of 6, in sounders of one to four. */
    public static final ResourceKey<BiomeModifier> WILD_BOAR_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_boar_spawns"));
    /** Pond turtles in rivers and swamps: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> POND_TURTLE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("pond_turtle_spawns"));
    /** Raccoons in the woods, swamps and by rivers: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> RACCOON_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("raccoon_spawns"));
    /** Black bears in the woods, the taiga and swamps: a weight of 2, one at a time (a sow brings her cubs). */
    public static final ResourceKey<BiomeModifier> BLACK_BEAR_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("black_bear_spawns"));
    /** Grizzlies in the cold north and the mountain meadows: a weight of 2, one at a time. */
    public static final ResourceKey<BiomeModifier> GRIZZLY_BEAR_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("grizzly_bear_spawns"));
    /** Coyotes in the open country: a weight of 2, in packs of one to three. */
    public static final ResourceKey<BiomeModifier> COYOTE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("coyote_spawns"));
    /** Bobcats in the woods, swamps and wooded badlands: a weight of 2, one at a time. */
    public static final ResourceKey<BiomeModifier> KANGAROO_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("kangaroo_spawns"));
    public static final ResourceKey<BiomeModifier> KOALA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("koala_spawns"));
    public static final ResourceKey<BiomeModifier> WOMBAT_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wombat_spawns"));
    public static final ResourceKey<BiomeModifier> PLATYPUS_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("platypus_spawns"));
    public static final ResourceKey<BiomeModifier> WILD_EUCALYPTUS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_eucalyptus"));
    public static final ResourceKey<BiomeModifier> BOBCAT_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("bobcat_spawns"));
    /** Skunks on the plains, in meadows and the broadleaf woods: a weight of 2, one or two at a time. */
    public static final ResourceKey<BiomeModifier> SKUNK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("skunk_spawns"));
    /** Opossums in the woods, swamps and on the plains: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> OPOSSUM_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("opossum_spawns"));
    /** Squirrels in the broadleaf and pine woods: a weight of 5, one to three at a time. */
    public static final ResourceKey<BiomeModifier> SQUIRREL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("squirrel_spawns"));

    /** Porcupines in the woods, broadleaf and pine: a weight of 3, on their own. */
    public static final ResourceKey<BiomeModifier> PORCUPINE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("porcupine_spawns"));

    /** Chipmunks in the woods: a weight of 4, one or two at a time. */
    public static final ResourceKey<BiomeModifier> CHIPMUNK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("chipmunk_spawns"));

    /** Prairie dogs on the plains and savanna: a weight of 3, three to five at a time, to found a town. */
    public static final ResourceKey<BiomeModifier> PRAIRIE_DOG_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("prairie_dog_spawns"));

    /** Lizards where it's warm: a weight of 4, one or two at a time. */
    public static final ResourceKey<BiomeModifier> LIZARD_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("lizard_spawns"));

    /** Garden snakes in the grass and the woods: a weight of 2, on their own. */
    public static final ResourceKey<BiomeModifier> GARDEN_SNAKE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("garden_snake_spawns"));
    /** Beavers along rivers and in swamps: a weight of 2, in pairs. */
    public static final ResourceKey<BiomeModifier> BEAVER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("beaver_spawns"));
    /** River otters along rivers and in swamps: a weight of 3, one or two at a time. */
    public static final ResourceKey<BiomeModifier> OTTER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("otter_spawns"));
    public static final ResourceKey<BiomeModifier> HERON_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("heron_spawns"));
    public static final ResourceKey<BiomeModifier> KINGFISHER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("kingfisher_spawns"));
    public static final ResourceKey<BiomeModifier> SEAL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("seal_spawns"));
    public static final ResourceKey<BiomeModifier> PENGUIN_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("penguin_spawns"));
    public static final ResourceKey<BiomeModifier> AFRICAN_PENGUIN_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("african_penguin_spawns"));
    /** Red-tailed hawks over open country: a weight of 2, one or two at a time. */
    public static final ResourceKey<BiomeModifier> HAWK_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("hawk_spawns"));
    /** Eagles along rivers and in the mountains: a weight of 1, one or two at a time. */
    public static final ResourceKey<BiomeModifier> EAGLE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("eagle_spawns"));
    /** Hummingbirds in flower forests, meadows, cherry groves and jungles: a weight of 4, one to three at a time. */
    public static final ResourceKey<BiomeModifier> HUMMINGBIRD_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("hummingbird_spawns"));
    /** Woodpeckers in the woods, the taiga and swamps: a weight of 4, one or two at a time. */
    public static final ResourceKey<BiomeModifier> WOODPECKER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("woodpecker_spawns"));
    /** Monkeys in the jungles: a weight of 14, in troops of three to five. */
    public static final ResourceKey<BiomeModifier> MONKEY_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("monkey_spawns"));
    /** Toucans in the jungles: a weight of 12, one or two at a time. */
    public static final ResourceKey<BiomeModifier> TOUCAN_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("toucan_spawns"));
    /** Macaws in the jungles: a weight of 12, in twos to fours. */
    public static final ResourceKey<BiomeModifier> MACAW_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("macaw_spawns"));
    /** Sloths in the jungles: a weight of 8, one at a time. */
    public static final ResourceKey<BiomeModifier> SLOTH_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("sloth_spawns"));
    /** Weasels in fields, woods and snow: a weight of 2, one at a time. */
    public static final ResourceKey<BiomeModifier> WEASEL_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("weasel_spawns"));
    /** Wolverines in the taiga and the snow: a weight of 1, one at a time. */
    public static final ResourceKey<BiomeModifier> WOLVERINE_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wolverine_spawns"));
    /** Red pandas in bamboo jungles, cherry groves and groves: a weight of 6, one or two at a time. */
    public static final ResourceKey<BiomeModifier> RED_PANDA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("red_panda_spawns"));
    /** Ponies in meadows and on windswept hills: a weight of 3, in bands of two to four. */
    public static final ResourceKey<BiomeModifier> PONY_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("pony_spawns"));
    /** Mule deer on savanna plateaus, windswept savanna and in the wooded badlands: a weight of 4, in herds of two to five. */
    public static final ResourceKey<BiomeModifier> MULE_DEER_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("mule_deer_spawns"));
    /** Pronghorn on the savanna, savanna plateaus and windswept savanna: a weight of 4, in bands of three to six. */
    public static final ResourceKey<BiomeModifier> PRONGHORN_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("pronghorn_spawns"));
    /** Shoals of carp in rivers and swamps, and of trout in rivers and taiga lakes. */
    public static final ResourceKey<BiomeModifier> CARP_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("carp_spawns"));
    public static final ResourceKey<BiomeModifier> TROUT_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("trout_spawns"));
    /** Catfish in swamps, mangrove swamps and rivers, and shoals of tilapia in jungles, savannas and mangrove swamps. */
    public static final ResourceKey<BiomeModifier> CATFISH_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("catfish_spawns"));
    public static final ResourceKey<BiomeModifier> TILAPIA_SPAWNS =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("tilapia_spawns"));

    /** A patch of ripe wild Tea Bushes on grass. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_TEA_BUSHES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_tea_bushes"));
    /** A patch of ripe wild Coffee Bushes on grass or podzol. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_COFFEE_BUSHES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_coffee_bushes"));
    public static final ResourceKey<PlacedFeature> WILD_TEA_BUSHES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_tea_bushes"));
    public static final ResourceKey<PlacedFeature> WILD_COFFEE_BUSHES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_coffee_bushes"));
    /** Wild Tea Bushes in {@code #reikosfarming:has_wild_tea_bushes}. */
    public static final ResourceKey<BiomeModifier> WILD_TEA_BUSHES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_tea_bushes"));
    /** Wild Coffee Bushes in {@code #reikosfarming:has_wild_coffee_bushes}. */
    public static final ResourceKey<BiomeModifier> WILD_COFFEE_BUSHES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_coffee_bushes"));
    /** A patch of ripe wild Mulberry Bushes on grass or podzol. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_MULBERRY_BUSHES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_mulberry_bushes"));
    public static final ResourceKey<PlacedFeature> WILD_MULBERRY_BUSHES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_mulberry_bushes"));
    /** Wild Mulberry Bushes in {@code #reikosfarming:has_wild_mulberry_bushes}. */
    public static final ResourceKey<BiomeModifier> WILD_MULBERRY_BUSHES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_mulberry_bushes"));
    /** A patch of ripe wild Juniper Bushes on grass, podzol or coarse dirt. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_JUNIPER =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_juniper"));
    public static final ResourceKey<PlacedFeature> WILD_JUNIPER_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_juniper"));
    /** Wild Juniper Bushes in {@code #reikosfarming:has_wild_juniper}. */
    public static final ResourceKey<BiomeModifier> WILD_JUNIPER_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_juniper"));
    /** A patch of wild Wormwood in flower on grass or coarse dirt. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_WORMWOOD =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_wormwood"));
    public static final ResourceKey<PlacedFeature> WILD_WORMWOOD_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_wormwood"));
    /** Wild Wormwood in {@code #reikosfarming:has_wild_wormwood}. */
    public static final ResourceKey<BiomeModifier> WILD_WORMWOOD_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_wormwood"));
    /** A patch of ripe wild Agaves on sand, red sand or terracotta. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_AGAVE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_agave"));
    public static final ResourceKey<PlacedFeature> WILD_AGAVE_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_agave"));
    /** Wild Agaves in {@code #reikosfarming:has_wild_agave}. */
    public static final ResourceKey<BiomeModifier> WILD_AGAVE_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_agave"));
    /** A patch of a spice plant growing wild, ripe: {@code wild_pepper}, {@code wild_cinnamon} or {@code wild_vanilla}. */
    public static ResourceKey<ConfiguredFeature<?, ?>> wildSpice(SpiceKind kind) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    public static ResourceKey<PlacedFeature> wildSpicePlaced(SpiceKind kind) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    /** Wild spice plants of {@code kind} in {@code #reikosfarming:has_wild_<kind>}. */
    public static ResourceKey<BiomeModifier> wildSpiceModifier(SpiceKind kind) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    /** A patch of a wildflower: {@code wild_<flower>}. */
    public static ResourceKey<ConfiguredFeature<?, ?>> wildFlower(WildflowerKind kind) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    public static ResourceKey<PlacedFeature> wildFlowerPlaced(WildflowerKind kind) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    /** Wildflowers of {@code kind} in {@code #reikosfarming:has_wild_<flower>}. */
    public static ResourceKey<BiomeModifier> wildFlowerModifier(WildflowerKind kind) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_" + kind.getSerializedName()));
    }

    /** A patch of ripe wild Strawberry Plants on grass. */
    public static final ResourceKey<ConfiguredFeature<?, ?>> WILD_STRAWBERRIES =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_strawberries"));
    public static final ResourceKey<PlacedFeature> WILD_STRAWBERRIES_PLACED =
            ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_strawberries"));
    /** Wild Strawberry Plants in {@code #reikosfarming:has_wild_strawberries}. */
    public static final ResourceKey<BiomeModifier> WILD_STRAWBERRIES_MODIFIER =
            ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_strawberries"));

    /** A patch of wildflowers turns up in about one chunk in this many where they grow: more often than wild bushes. */
    public static final int WILDFLOWER_RARITY = 4;

    /** A wild hedgerow of {@code kind}: {@code wild_<kind>_hedgerow}. */
    public static ResourceKey<ConfiguredFeature<?, ?>> wildHedgerow(HedgeKind kind) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName() + "_hedgerow"));
    }

    public static ResourceKey<PlacedFeature> wildHedgerowPlaced(HedgeKind kind) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_" + kind.getSerializedName() + "_hedgerow"));
    }

    /** Wild hawthorn and blackthorn in {@code #reikosfarming:has_wild_thorn_hedges}, elder in {@code #reikosfarming:has_wild_elder}. */
    public static ResourceKey<BiomeModifier> wildHedgerowModifier(HedgeKind kind) {
        return ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("wild_" + kind.getSerializedName() + "_hedgerow"));
    }

    /** A patch of wild bushes turns up in about one chunk in this many where they grow. */
    public static final int WILD_BUSH_RARITY = 8;

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.STRUCTURE, IslandData::structures)
            .add(Registries.STRUCTURE_SET, IslandData::structureSets)
            .add(Registries.CONFIGURED_FEATURE, context -> {
                SafariData.configured(context);
                WetlandCaveData.configured(context);
                PlainsData.configured(context);
                context.register(WILD_TEA_BUSHES, bushPatch(TeaAndCoffee.TEA_BUSH.get()));
                context.register(WILD_COFFEE_BUSHES, bushPatch(TeaAndCoffee.COFFEE_BUSH.get()));
                for (SpiceKind kind : SpiceKind.values()) {
                    context.register(wildSpice(kind), spicePatch(SpiceGarden.plant(kind)));
                }
                context.register(WILD_MULBERRY_BUSHES, ripePatch(Sericulture.MULBERRY_BUSH.get().defaultBlockState()
                        .setValue(MulberryBushBlock.AGE, MulberryBushBlock.MAX_AGE)));
                context.register(WILD_JUNIPER, ripePatch(Spirits.JUNIPER_BUSH.get().defaultBlockState()
                        .setValue(JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE), Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.COARSE_DIRT));
                context.register(WILD_WORMWOOD, ripePatch(FortifiedWines.WORMWOOD_PLANT.get().defaultBlockState()
                        .setValue(WormwoodBlock.AGE, WormwoodBlock.MAX_AGE), Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT));
                context.register(WILD_AGAVE, ripePatch(Spirits.AGAVE.get().defaultBlockState().setValue(AgaveBlock.AGE, AgaveBlock.MAX_AGE),
                        Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA));
                for (WildflowerKind kind : WildflowerKind.values()) {
                    context.register(wildFlower(kind), ripePatch(Meadows.flower(kind).defaultBlockState(), Blocks.GRASS_BLOCK));
                }
                context.register(WILD_POND_ALGAE, SwanCallDuckData.wildAlgae());
                AustralianBugData.configuredFeatures(context);
                ArcticReefData.configuredFeatures(context);
                CreepyCrawlyData.configuredFeatures(context);
                KelpReefData.configuredFeatures(context);
                RainforestData.configured(context);
                NightForestData.configured(context);
                HighlandSteppeData.configured(context);
                WorkingWildDogData.configured(context);
                DuneCatData.configured(context);
                ForestWildsData.configured(context);
                context.register(WILD_STRAWBERRIES, ripePatch(GreenhouseFruits.STRAWBERRY_PLANT.get().defaultBlockState()
                        .setValue(StrawberryPlantBlock.AGE, StrawberryPlantBlock.MAX_AGE), Blocks.GRASS_BLOCK));
                // A run of three to seven grown hedges, in fruit.
                for (HedgeKind kind : HedgeKind.values()) {
                    context.register(wildHedgerow(kind), new ConfiguredFeature<>(Hedgerows.HEDGEROW_FEATURE.get(),
                            new HedgerowFeature.Config(kind.hedge(), UniformInt.of(3, 7))));
                }
            })
            .add(Registries.PLACED_FEATURE, context -> {
                var configured = context.lookup(Registries.CONFIGURED_FEATURE);
                SafariData.placed(context, configured);
                WetlandCaveData.placed(context, configured);
                PlainsData.placed(context, configured);
                context.register(WILD_TEA_BUSHES_PLACED, wildPatch(configured.getOrThrow(WILD_TEA_BUSHES)));
                context.register(WILD_COFFEE_BUSHES_PLACED, wildPatch(configured.getOrThrow(WILD_COFFEE_BUSHES)));
                for (SpiceKind kind : SpiceKind.values()) {
                    context.register(wildSpicePlaced(kind), wildPatch(configured.getOrThrow(wildSpice(kind))));
                }
                context.register(WILD_MULBERRY_BUSHES_PLACED, wildPatch(configured.getOrThrow(WILD_MULBERRY_BUSHES)));
                context.register(WILD_JUNIPER_PLACED, wildPatch(configured.getOrThrow(WILD_JUNIPER)));
                context.register(WILD_AGAVE_PLACED, wildPatch(configured.getOrThrow(WILD_AGAVE)));
                context.register(WILD_WORMWOOD_PLACED, wildPatch(configured.getOrThrow(WILD_WORMWOOD)));
                for (WildflowerKind kind : WildflowerKind.values()) {
                    context.register(wildFlowerPlaced(kind), wildPatch(configured.getOrThrow(wildFlower(kind)), WILDFLOWER_RARITY));
                }
                AustralianBugData.placedFeatures(context);
                ArcticReefData.placedFeatures(context);
                CreepyCrawlyData.placedFeatures(context);
                KelpReefData.placedFeatures(context);
                RainforestData.placed(context, configured);
                NightForestData.placed(context, configured);
                HighlandSteppeData.placed(context, configured);
                WorkingWildDogData.placed(context, configured);
                DuneCatData.placed(context, configured);
                ForestWildsData.placed(context, configured);
                context.register(WILD_STRAWBERRIES_PLACED, wildPatch(configured.getOrThrow(WILD_STRAWBERRIES)));
                context.register(WILD_POND_ALGAE_PLACED, SwanCallDuckData.wildAlgaePlaced(configured.getOrThrow(WILD_POND_ALGAE)));
                for (HedgeKind kind : HedgeKind.values()) {
                    context.register(wildHedgerowPlaced(kind), wildPatch(configured.getOrThrow(wildHedgerow(kind))));
                }
            })
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, context -> {
                var biomes = context.lookup(Registries.BIOME);
                var placed = context.lookup(Registries.PLACED_FEATURE);
                SafariData.biomeModifiers(context, biomes, placed);
                WetlandCaveData.biomeModifiers(context, biomes, placed);
                ShowyCleanupData.biomeModifiers(context, biomes);
                RainforestData.biomeModifiers(context, biomes, placed);
                NightForestData.biomeModifiers(context, biomes, placed);
                PlainsData.biomeModifiers(context, biomes, placed);
                HighlandSteppeData.biomeModifiers(context, biomes, placed);
                WorkingWildDogData.biomeModifiers(context, biomes, placed);
                DuneCatData.biomeModifiers(context, biomes, placed);
                ForestWildsData.biomeModifiers(context, biomes, placed);
                context.register(FARM_DOG_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(FarmDogs.SPAWNS_IN), new MobSpawnSettings.SpawnerData(FarmDogs.ENTITY.get(), 3, 1, 2)));
                context.register(BORDER_COLLIE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.dog.HerdingDogs.BORDER_COLLIES_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.dog.HerdingDogs.BORDER_COLLIE.get(), 3, 1, 2)));
                context.register(CORGI_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.dog.HerdingDogs.CORGIS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.dog.HerdingDogs.CORGI.get(), 2, 1, 2)));
                context.register(DUCK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(Ducks.SPAWNS_IN), new MobSpawnSettings.SpawnerData(Ducks.ENTITY.get(), 6, 2, 4)));
                context.register(TURKEY_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(Turkeys.SPAWNS_IN), new MobSpawnSettings.SpawnerData(Turkeys.ENTITY.get(), 5, 2, 4)));
                context.register(GOOSE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.goose.Geese.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.goose.Geese.ENTITY.get(), 4, 2, 4)));
                context.register(QUAIL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.quail.Quails.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get(), 6, 2, 5)));
                context.register(WATER_BUFFALO_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.ENTITY.get(), 6, 2, 4)));
                context.register(OSTRICH_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH.get(), 4, 2, 4)));
                context.register(EMU_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ratite.Ratites.EMU.get(), 4, 2, 4)));
                context.register(FALLOW_DEER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.deer.Deer.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.deer.Deer.ENTITY.get(), 6, 2, 5)));
                context.register(YAK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.yak.Yaks.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.yak.Yaks.ENTITY.get(), 5, 2, 5)));
                context.register(REINDEER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.reindeer.Reindeer.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.reindeer.Reindeer.ENTITY.get(), 5, 3, 6)));
                context.register(BISON_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.bison.Bison.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.bison.Bison.ENTITY.get(), 4, 3, 6)));
                context.register(ELK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.elk.ElkMoose.ELK_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.elk.ElkMoose.ELK.get(), 4, 3, 6)));
                context.register(MOOSE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE.get(), 2, 1, 2)));
                context.register(FERRET_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ferret.Ferrets.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ferret.Ferrets.ENTITY.get(), 2, 1, 2)));
                context.register(CRAYFISH_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.ENTITY.get(), 5, 1, 3)));
                context.register(GUINEA_FOWL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.guinea.GuineaFowl.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.guinea.GuineaFowl.ENTITY.get(), 6, 3, 6)));
                context.register(CAMEL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.camel.Camels.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(net.minecraft.world.entity.EntityType.CAMEL, 2, 1, 3)));
                context.register(PEAFOWL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.peafowl.Peafowl.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.peafowl.Peafowl.ENTITY.get(), 5, 2, 4)));
                context.register(PIGEON_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.pigeon.Pigeons.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.pigeon.Pigeons.ENTITY.get(), 6, 2, 5)));
                context.register(PHEASANT_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.gamebird.GameBirds.SPAWNS_PHEASANTS),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.gamebird.GameBirds.PHEASANT.get(), 5, 2, 3)));
                context.register(PARTRIDGE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.gamebird.GameBirds.SPAWNS_PARTRIDGES),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.gamebird.GameBirds.PARTRIDGE.get(), 5, 3, 6)));
                context.register(MINI_ANIMAL_SPAWNS, new BiomeModifiers.AddSpawnsBiomeModifier(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.mini.MiniAnimals.SPAWNS_IN), java.util.List.of(
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_COW.get(), 2, 1, 3),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_GOAT.get(), 2, 1, 3),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.mini.MiniAnimals.MINI_PIG.get(), 2, 1, 3))));
                context.register(ALPACA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.alpaca.Alpacas.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.alpaca.Alpacas.ENTITY.get(), 5, 2, 4)));
                context.register(MUSK_OX_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.muskox.MuskOxen.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.muskox.MuskOxen.ENTITY.get(), 4, 3, 6)));
                context.register(GUINEA_PIG_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.ENTITY.get(), 2, 2, 4)));
                context.register(CAPYBARA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.capybara.Capybaras.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.capybara.Capybaras.ENTITY.get(), 4, 2, 5)));
                context.register(SWAN_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.swan.Swans.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.swan.Swans.ENTITY.get(), 3, 2, 2)));
                context.register(WILD_POND_ALGAE_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.swan.Swans.HAS_WILD_ALGAE),
                        HolderSet.direct(placed.getOrThrow(WILD_POND_ALGAE_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(RHEA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ratite.Rheas.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ratite.Rheas.RHEA.get(), 3, 2, 5)));
                context.register(ALLIGATOR_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.alligator.Alligators.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.alligator.Alligators.ENTITY.get(), 3, 1, 2)));
                context.register(HEDGEHOG_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.ENTITY.get(), 3, 1, 2)));
                context.register(BADGER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.badger.Badgers.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.badger.Badgers.ENTITY.get(), 2, 1, 2)));
                context.register(MOLE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.mole.Moles.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.mole.Moles.ENTITY.get(), 3, 1, 1)));
                context.register(WILD_BOAR_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.boar.WildBoars.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.boar.WildBoars.ENTITY.get(), 6, 1, 4)));
                context.register(POND_TURTLE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.pondturtle.PondTurtles.ENTITY.get(), 3, 1, 2)));
                context.register(RACCOON_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.critter.NightCritters.RACCOONS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.critter.NightCritters.RACCOON.get(), 3, 1, 2)));
                context.register(SKUNK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.critter.NightCritters.SKUNKS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.critter.NightCritters.SKUNK.get(), 2, 1, 2)));
                context.register(OPOSSUM_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.critter.NightCritters.OPOSSUMS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.critter.NightCritters.OPOSSUM.get(), 3, 1, 2)));
                context.register(BLACK_BEAR_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.bear.Bears.BLACK_BEARS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.bear.Bears.BLACK_BEAR.get(), 2, 1, 1)));
                context.register(GRIZZLY_BEAR_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.bear.Bears.GRIZZLY_BEARS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.bear.Bears.GRIZZLY_BEAR.get(), 2, 1, 1)));
                context.register(COYOTE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.predator.Predators.COYOTES_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.predator.Predators.COYOTE.get(), 2, 1, 3)));
                BigReptileDownUnderData.spawns(context, biomes);
                context.register(KANGAROO_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.ENTITY.get(), 7, 2, 5)));
                context.register(KOALA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.koala.Koalas.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.koala.Koalas.ENTITY.get(), 5, 1, 2)));
                context.register(WOMBAT_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.wombat.Wombats.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.wombat.Wombats.ENTITY.get(), 4, 1, 2)));
                context.register(PLATYPUS_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.platypus.Platypuses.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.platypus.Platypuses.ENTITY.get(), 4, 1, 2)));
                context.register(WILD_EUCALYPTUS, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.GROW_IN),
                        HolderSet.direct(placed.getOrThrow(AustralianBugData.WILD_TREES_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(BOBCAT_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.predator.Predators.BOBCATS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT.get(), 2, 1, 1)));
                context.register(SQUIRREL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.squirrel.Squirrels.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.squirrel.Squirrels.ENTITY.get(), 5, 1, 3)));
                context.register(PORCUPINE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.porcupine.Porcupines.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.porcupine.Porcupines.ENTITY.get(), 3, 1, 1)));
                context.register(CHIPMUNK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.ENTITY.get(), 4, 1, 2)));
                context.register(PRAIRIE_DOG_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.ENTITY.get(), 3, 3, 5)));
                context.register(LIZARD_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.reptile.Reptiles.LIZARDS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.reptile.Reptiles.LIZARD.get(), 4, 1, 2)));
                context.register(GARDEN_SNAKE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.reptile.Reptiles.SNAKES_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.reptile.Reptiles.GARDEN_SNAKE.get(), 2, 1, 1)));
                context.register(BEAVER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.beaver.Beavers.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.beaver.Beavers.ENTITY.get(), 2, 2, 2)));
                context.register(OTTER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.otter.Otters.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.otter.Otters.ENTITY.get(), 3, 1, 2)));
                context.register(HERON_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.heron.Herons.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.heron.Herons.ENTITY.get(), 4, 1, 2)));
                context.register(KINGFISHER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.kingfisher.Kingfishers.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.kingfisher.Kingfishers.ENTITY.get(), 4, 1, 2)));
                context.register(SEAL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.seal.Seals.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.seal.Seals.ENTITY.get(), 4, 2, 4)));
                context.register(PENGUIN_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.penguin.Penguins.ENTITY.get(), 6, 4, 7)));
                context.register(AFRICAN_PENGUIN_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWNS_AFRICAN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.penguin.Penguins.ENTITY.get(), 2, 3, 5)));
                // Runs after all the others, whatever its place here: it keeps the farm animals from being crowded out.
                context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id("common_animals")),
                        new CommonAnimalsModifier(context.lookup(Registries.ENTITY_TYPE).getOrThrow(Wildlife.COMMON_ANIMALS)));
                MountainDesertData.spawns(context, biomes);
                SeaLifeData.spawns(context, biomes);
                ArcticReefData.spawns(context, biomes);
                CreepyCrawlyData.spawns(context, biomes);
                RiverDeepData.spawns(context, biomes);
                KelpReefData.spawns(context, biomes);
                GameFishData.spawns(context, biomes);
                WoodPetData.biomeModifiers(context, biomes);
                context.register(HAWK_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.raptor.Raptors.HAWKS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.raptor.Raptors.HAWK.get(), 2, 1, 2)));
                context.register(EAGLE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.raptor.Raptors.EAGLES_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.raptor.Raptors.EAGLE.get(), 1, 1, 2)));
                context.register(HUMMINGBIRD_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.ENTITY.get(), 4, 1, 3)));
                context.register(WOODPECKER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.ENTITY.get(), 4, 1, 2)));
                context.register(MONKEY_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.jungle.Jungles.MONKEY.get(), 14, 3, 5)));
                context.register(TOUCAN_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.jungle.Jungles.TOUCAN.get(), 12, 1, 2)));
                context.register(MACAW_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.jungle.Jungles.MACAW.get(), 12, 2, 4)));
                context.register(SLOTH_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.jungle.Jungles.SLOTH.get(), 8, 1, 1)));
                context.register(WEASEL_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASELS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WEASEL.get(), 2, 1, 1)));
                context.register(WOLVERINE_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WOLVERINES_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.WOLVERINE.get(), 1, 1, 1)));
                context.register(RED_PANDA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.RED_PANDAS_SPAWN_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.RED_PANDA.get(), 6, 1, 2)));
                context.register(PONY_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.pony.Ponies.SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.pony.Ponies.PONY.get(), 3, 2, 4)));
                context.register(MULE_DEER_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ranch.RangeGame.MULE_DEER.get(), 4, 2, 5)));
                context.register(PRONGHORN_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN_SPAWNS_IN),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.ranch.RangeGame.PRONGHORN.get(), 4, 3, 6)));
                context.register(CARP_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(FishFarming.SPAWNS_CARP), new MobSpawnSettings.SpawnerData(FishFarming.CARP.get(), 4, 1, 3)));
                context.register(TROUT_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(FishFarming.SPAWNS_TROUT), new MobSpawnSettings.SpawnerData(FishFarming.TROUT.get(), 4, 1, 4)));
                context.register(CATFISH_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.SPAWNS_CATFISH),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.CATFISH.get(), 3, 1, 2)));
                context.register(TILAPIA_SPAWNS, BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(
                        biomes.getOrThrow(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.SPAWNS_TILAPIA),
                        new MobSpawnSettings.SpawnerData(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA.get(), 4, 2, 4)));
                context.register(WILD_TEA_BUSHES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(TeaAndCoffee.HAS_WILD_TEA_BUSHES), HolderSet.direct(placed.getOrThrow(WILD_TEA_BUSHES_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(WILD_COFFEE_BUSHES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(TeaAndCoffee.HAS_WILD_COFFEE_BUSHES), HolderSet.direct(placed.getOrThrow(WILD_COFFEE_BUSHES_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
                for (SpiceKind kind : SpiceKind.values()) {
                    context.register(wildSpiceModifier(kind), new BiomeModifiers.AddFeaturesBiomeModifier(
                            biomes.getOrThrow(SpiceGarden.wildBiomes(kind)), HolderSet.direct(placed.getOrThrow(wildSpicePlaced(kind))),
                            GenerationStep.Decoration.VEGETAL_DECORATION));
                }
                context.register(WILD_MULBERRY_BUSHES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(Sericulture.HAS_WILD_MULBERRY_BUSHES),
                        HolderSet.direct(placed.getOrThrow(WILD_MULBERRY_BUSHES_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(WILD_JUNIPER_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Spirits.HAS_WILD_JUNIPER),
                        HolderSet.direct(placed.getOrThrow(WILD_JUNIPER_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(WILD_AGAVE_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(biomes.getOrThrow(Spirits.HAS_WILD_AGAVE),
                        HolderSet.direct(placed.getOrThrow(WILD_AGAVE_PLACED)), GenerationStep.Decoration.VEGETAL_DECORATION));
                context.register(WILD_WORMWOOD_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(FortifiedWines.HAS_WILD_WORMWOOD), HolderSet.direct(placed.getOrThrow(WILD_WORMWOOD_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
                for (WildflowerKind kind : WildflowerKind.values()) {
                    context.register(wildFlowerModifier(kind), new BiomeModifiers.AddFeaturesBiomeModifier(
                            biomes.getOrThrow(Meadows.wildBiomes(kind)), HolderSet.direct(placed.getOrThrow(wildFlowerPlaced(kind))),
                            GenerationStep.Decoration.VEGETAL_DECORATION));
                }
                context.register(WILD_STRAWBERRIES_MODIFIER, new BiomeModifiers.AddFeaturesBiomeModifier(
                        biomes.getOrThrow(GreenhouseFruits.HAS_WILD_STRAWBERRIES), HolderSet.direct(placed.getOrThrow(WILD_STRAWBERRIES_PLACED)),
                        GenerationStep.Decoration.VEGETAL_DECORATION));
                for (HedgeKind kind : HedgeKind.values()) {
                    context.register(wildHedgerowModifier(kind), new BiomeModifiers.AddFeaturesBiomeModifier(
                            biomes.getOrThrow(kind.thorny() ? Hedgerows.HAS_WILD_THORN_HEDGES : Hedgerows.HAS_WILD_ELDER),
                            HolderSet.direct(placed.getOrThrow(wildHedgerowPlaced(kind))), GenerationStep.Decoration.VEGETAL_DECORATION));
                }
            })
            // A thorny hedge's scratch: tired a little, like a sweet berry bush's, and "<player> was pricked to death by a hedge".
            .add(Registries.DAMAGE_TYPE, context -> {
                context.register(Hedgerows.HEDGE_THORNS, new net.minecraft.world.damagesource.DamageType("reikosfarming.hedgeThorns", 0.1F));
                CreepyCrawlyData.damageTypes(context);
                RiverDeepData.damageTypes(context);
                KelpReefData.damageTypes(context);
            });

    public ModBiomeModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup, BUILDER, Set.of(ReikosFarming.MOD_ID));
    }

    /** Two dozen tries at a ripe bush within five blocks, each on grass or podzol with air above. */
    private static ConfiguredFeature<?, ?> bushPatch(BeverageBushBlock bush) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(24, 5, 2, PlacementUtils.filtered(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(bush.defaultBlockState().setValue(BeverageBushBlock.AGE,
                        BeverageBushBlock.MAX_AGE))),
                BlockPredicate.allOf(BlockPredicate.ONLY_IN_AIR_PREDICATE,
                        BlockPredicate.matchesBlocks(Direction.DOWN.getNormal(), List.of(Blocks.GRASS_BLOCK, Blocks.PODZOL))))));
    }

    /** Two dozen tries at {@code ripe} within five blocks, each on grass or podzol with air above, like a wild tea bush. */
    private static ConfiguredFeature<?, ?> ripePatch(BlockState ripe) {
        return ripePatch(ripe, Blocks.GRASS_BLOCK, Blocks.PODZOL);
    }

    /** Two dozen tries at {@code ripe} within five blocks, each on one of {@code ground} with air above. */
    private static ConfiguredFeature<?, ?> ripePatch(BlockState ripe, Block... ground) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(24, 5, 2, PlacementUtils.filtered(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(ripe)),
                BlockPredicate.allOf(BlockPredicate.ONLY_IN_AIR_PREDICATE,
                        BlockPredicate.matchesBlocks(Direction.DOWN.getNormal(), List.of(ground))))));
    }

    /** Two dozen tries at a ripe spice plant within five blocks, each on grass or podzol with air above, like a wild bush. */
    private static ConfiguredFeature<?, ?> spicePatch(SpicePlantBlock plant) {
        return new ConfiguredFeature<>(Feature.RANDOM_PATCH, new RandomPatchConfiguration(24, 5, 2, PlacementUtils.filtered(
                Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(plant.defaultBlockState().setValue(SpicePlantBlock.AGE,
                        SpicePlantBlock.MAX_AGE))),
                BlockPredicate.allOf(BlockPredicate.ONLY_IN_AIR_PREDICATE,
                        BlockPredicate.matchesBlocks(Direction.DOWN.getNormal(), List.of(Blocks.GRASS_BLOCK, Blocks.PODZOL))))));
    }

    /** Now and then, on the ground under any trees' leaves (jungle canopies would hide it from the sky). */
    private static PlacedFeature wildPatch(net.minecraft.core.Holder<ConfiguredFeature<?, ?>> feature) {
        return wildPatch(feature, WILD_BUSH_RARITY);
    }

    /** About once in {@code rarity} chunks, on the ground under any trees' leaves. */
    private static PlacedFeature wildPatch(net.minecraft.core.Holder<ConfiguredFeature<?, ?>> feature, int rarity) {
        return new PlacedFeature(feature, List.of(RarityFilter.onAverageOnceEvery(rarity), InSquarePlacement.spread(),
                HeightmapPlacement.onHeightmap(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES), BiomeFilter.biome()));
    }
}
