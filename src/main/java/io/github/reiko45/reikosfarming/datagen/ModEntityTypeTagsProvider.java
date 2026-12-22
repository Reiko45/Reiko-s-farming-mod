package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklist;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import io.github.reiko45.reikosfarming.cart.Tipping;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import io.github.reiko45.reikosfarming.stable.Stables;
import net.minecraft.world.entity.EntityType;
import net.minecraft.tags.EntityTypeTags;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.wildlife.Wildlife;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Entity type tags that belong to this mod. */
public final class ModEntityTypeTagsProvider extends EntityTypeTagsProvider {
    public ModEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
        super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Farm animals that breed and grow up. Mules are left out because they can't breed.
        tag(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(
                EntityType.COW, EntityType.MOOSHROOM, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN,
                EntityType.RABBIT, EntityType.GOAT, EntityType.HORSE, EntityType.DONKEY, EntityType.LLAMA,
                EntityType.CAMEL, Ducks.ENTITY.get(), Turkeys.ENTITY.get());
        // Creatures that aren't on the Animal Checklist: people, spirits and the undead, the Farm Golem, and animals that are
        // another one on the list (a tadpole is a young frog).
        tag(AnimalChecklist.IGNORED).add(EntityType.WANDERING_TRADER, EntityType.ALLAY, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE,
                EntityType.TADPOLE, EntityType.TRADER_LLAMA, FarmGolems.ENTITY.get());
        // Leafcutter ants aren't living things to the game, but they are to anyone looking.
        tag(AnimalChecklist.EXTRA).add(Crawlies.LEAFCUTTER_ANT.get());
        // Animals that no number of new wild ones may crowd out: a farm starts with them, or people go looking for them where they live.
        tag(Wildlife.COMMON_ANIMALS).add(EntityType.COW, EntityType.SHEEP, EntityType.PIG, EntityType.CHICKEN, EntityType.GOAT,
                EntityType.HORSE, EntityType.DONKEY, EntityType.ARMADILLO, EntityType.TURTLE, EntityType.POLAR_BEAR,
                EntityType.SQUID, EntityType.COD, EntityType.SALMON);
        // Fish that breed in a pond with a Fish Feeder.
        tag(FishPonds.POND_FISH).add(EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, EntityType.PUFFERFISH,
                FishFarming.CARP.get(), FishFarming.TROUT.get());
        // Carp and trout are fish to everything else too: Impaling hurts them more, and axolotls hunt them.
        tag(EntityTypeTags.AQUATIC).add(FishFarming.CARP.get(), FishFarming.TROUT.get());
        tag(EntityTypeTags.AXOLOTL_HUNT_TARGETS).add(FishFarming.CARP.get(), FishFarming.TROUT.get());
        // Farm animals a working Farm Dog herds into pens. Goats are left out: they think with a brain, which a dog can't drive.
        tag(FarmDogs.HERDS).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.PIG, EntityType.CHICKEN,
                Ducks.ENTITY.get(), Turkeys.ENTITY.get());
        // Animals that raid the crops (and mice, that raid the stores), which a working Farm Dog chases off.
        tag(FarmDogs.CHASES).add(EntityType.RABBIT, EntityType.FOX, Mice.ENTITY.get());
        // Animals a Shearing Station shears. Not mooshrooms, which shearing turns into cows.
        tag(Shearing.SHEARS).add(EntityType.SHEEP, EntityType.LLAMA, EntityType.TRADER_LLAMA);
        // Llamas whose fleece shears off into Llama Fiber.
        tag(LlamaFleece.FLEECY).add(EntityType.LLAMA, EntityType.TRADER_LLAMA);
        // Animals a Milking Machine milks.
        tag(MilkingParlor.MILKS).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.GOAT);
        // Grown farm animals that leave Manure round a Feeding Trough.
        tag(Composting.MAKES_MANURE).add(
                EntityType.COW, EntityType.MOOSHROOM, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN, EntityType.GOAT,
                EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.LLAMA, EntityType.CAMEL, Turkeys.ENTITY.get());
        // Farm animals that get hungry, have moods and fall sick, and give more when they're happy.
        tag(AnimalCare.CARED_FOR).add(
                EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.GOAT, EntityType.CHICKEN, EntityType.PIG,
                Ducks.ENTITY.get(), EntityType.RABBIT, EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.LLAMA,
                Turkeys.ENTITY.get());
        // The animals that live at a Horse Stall.
        tag(Stables.STABLED).add(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE);
        // The animals a Blacksmith's Forge can shoe.
        SmithyCombineData.entities(this::tag);
        PackGrazingData.entities(this::tag);
        ShellfishBuffaloData.entities(this::tag);
        LeatherStoneData.entities(this::tag);
        RatiteDeerData.entities(this::tag);
        YakData.entities(this::tag);
        ReindeerData.entities(this::tag);
        HorsePloughData.entities(this::tag);
        BisonOwlData.entities(this::tag);
        ElkFerretData.entities(this::tag);
        FeltCheeseData.entities(this::tag);
        GuineaCamelData.entities(this::tag);
        MiniAlpacaData.entities(this::tag);
        PotatoPeafowlData.entities(this::tag);
        PigeonGameBirdData.entities(this::tag);
        PigFarmData.entities(this::tag);
        BeefData.entities(this::tag);
        OxMuskOxData.entities(this::tag);
        GuineaPigCapybaraData.entities(this::tag);
        PonyRangeData.entities(this::tag);
        FrogCrayfishData.entities(this::tag);
        SwanCallDuckData.entities(this::tag);
        WarmFishKoiData.entities(this::tag);
        AlligatorRheaData.entities(this::tag);
        BatSwallowData.entities(this::tag);
        HedgehogData.entities(this::tag);
        BadgerMoleBoarData.entities(this::tag);
        SongbirdTurtleData.entities(this::tag);
        NightCritterData.entities(this::tag);
        BearPredatorData.entities(this::tag);
        SafariData.entities(this::tag);
        PlainsData.entities(this::tag);
        SquirrelBeaverOtterData.entities(this::tag);
        PricklyBurrowerReptileData.entities(this::tag);
        ShorelineData.entities(this::tag);
        MountainDesertData.entities(this::tag);
        SeaLifeData.entities(this::tag);
        WetlandCaveData.entities(this::tag);
        ShowyCleanupData.entities(this::tag);
        WildBirdData.entities(this::tag);
        JungleHunterData.entities(this::tag);
        AustralianBugData.entities(this::tag);
        BigReptileDownUnderData.entities(this::tag);
        ArcticReefData.entities(this::tag);
        CreepyCrawlyData.entities(this::tag);
        RiverDeepData.entities(this::tag);
        KelpReefData.entities(this::tag);
        GameFishData.entities(this::tag);
        WoodPetData.entities(this::tag);
        ForestWildsData.entities(this::tag);
        IslandData.entities(this::tag);
        RainforestData.entities(this::tag);
        NightForestData.entities(this::tag);
        HighlandSteppeData.entities(this::tag);
        WorkingWildDogData.entities(this::tag);
        DuneCatData.entities(this::tag);
        PetData.entities(this::tag);
        HerdingDogData.entities(this::tag);
        // The animals that pull a Farm Wagon: ones a player can ride and steer.
        tag(FarmWagons.PULLERS).add(
                EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.CAMEL, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);
        // The carts a Wheelbarrow or a tractor's Front Loader tips its load into.
        tag(Tipping.TAKES_LOADS).add(FarmTrailers.ENTITY.get(), FarmWagons.ENTITY.get(), Wheelbarrows.ENTITY.get(),
                EntityType.CHEST_MINECART, EntityType.HOPPER_MINECART);
        // A wheelbarrow of Manure from round the troughs, or a loader bucket, tips straight into the Manure Spreader's box.
        tag(Tipping.TAKES_LOADS).add(ManureSpreaders.ENTITY.get());
        geese();
        quail();
        // The farm animals that ride in Reiko's Car Mod's livestock trailers along with its own.
        LoadingChuteData.entities(this::tag);
    }

    /** Quail are farm animals like the rest: the Feeding Trough feeds them, the Farm Dog herds them, and animal care looks after them. */
    private void quail() {
        EntityType<?> quail = io.github.reiko45.reikosfarming.quail.Quails.ENTITY.get();
        tag(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(quail);
        tag(FarmDogs.HERDS).add(quail);
        tag(AnimalCare.CARED_FOR).add(quail);
    }

    /**
     * Geese are farm animals like the rest: the Feeding Trough feeds them, the Farm Dog herds them, they leave manure in a barn,
     * and animal care looks after them. Besides monsters they see off foxes and wolves, which keep away from them; they only honk
     * at creepers, and at monsters too big to peck.
     */
    private void geese() {
        EntityType<?> goose = io.github.reiko45.reikosfarming.goose.Geese.ENTITY.get();
        tag(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(goose);
        tag(FarmDogs.HERDS).add(goose);
        tag(Composting.MAKES_MANURE).add(goose);
        tag(AnimalCare.CARED_FOR).add(goose);
        tag(io.github.reiko45.reikosfarming.goose.Geese.INTRUDERS).add(EntityType.FOX, EntityType.WOLF);
        tag(io.github.reiko45.reikosfarming.goose.Geese.AFRAID_OF_GEESE).add(EntityType.FOX, EntityType.WOLF);
        tag(io.github.reiko45.reikosfarming.goose.Geese.KEEPS_CLEAR_OF).add(EntityType.CREEPER, EntityType.WARDEN, EntityType.RAVAGER,
                EntityType.WITHER, EntityType.ELDER_GUARDIAN, EntityType.ENDER_DRAGON);
        tag(io.github.reiko45.reikosfarming.goose.Geese.IGNORES);
    }
}
