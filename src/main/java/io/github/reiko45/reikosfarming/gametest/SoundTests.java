package io.github.reiko45.reikosfarming.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import io.github.reiko45.reikosfarming.pony.Ponies;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the mod's sounds: every sound event has clips to play and a subtitle, and the sound credits name every clip of
 * the animals that speak with real recordings, which their licences ask for. Animals speak with their own voices, not a cow's or a wolf's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoundTests {
    /** A heading of the credits, with the folder of the animal's clips. */
    private static final Pattern HEADING = Pattern.compile("## .* \\(`(\\w+)`\\)");
    /** A line of the credits: the clips, and where they come from. */
    private static final Pattern CLIPS = Pattern.compile("- ([\\w, ]+): .+");

    private SoundTests() {
    }

    private static Path file(String... path) {
        return ModList.get().getModFileById(ReikosFarming.MOD_ID).getFile().findResource(path);
    }

    private static JsonObject json(String... path) {
        return JsonParser.parseString(read(path)).getAsJsonObject();
    }

    private static String read(String... path) {
        try {
            return Files.readString(file(path));
        } catch (IOException e) {
            throw new IllegalStateException("can't read " + String.join("/", path), e);
        }
    }

    @GameTest(template = "empty")
    public static void everySoundHasClipsAndASubtitle(GameTestHelper helper) {
        JsonObject sounds = json("assets", ReikosFarming.MOD_ID, "sounds.json");
        JsonObject words = json("assets", ReikosFarming.MOD_ID, "lang", "en_us.json");
        List<String> wrong = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (id.getNamespace().equals(ReikosFarming.MOD_ID) && !sounds.has(id.getPath())) {
                wrong.add(id.getPath() + " has no clips");
            }
        }
        for (Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
            JsonObject sound = entry.getValue().getAsJsonObject();
            if (!BuiltInRegistries.SOUND_EVENT.containsKey(ReikosFarming.id(entry.getKey()))) {
                wrong.add(entry.getKey() + " isn't registered");
            }
            if (!sound.has("subtitle") || !words.has(sound.get("subtitle").getAsString())) {
                wrong.add(entry.getKey() + " has no subtitle");
            }
            for (JsonElement clip : sound.getAsJsonArray("sounds")) {
                ResourceLocation at = ResourceLocation.parse(clip.isJsonObject() ? clip.getAsJsonObject().get("name").getAsString() : clip.getAsString());
                if (at.getNamespace().equals(ReikosFarming.MOD_ID)
                        && !Files.exists(file("assets", ReikosFarming.MOD_ID, "sounds", at.getPath() + ".ogg"))) {
                    wrong.add(entry.getKey() + " plays the missing " + at.getPath());
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), "Sounds that don't work: " + wrong);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theCreditsNameEveryRealRecording(GameTestHelper helper) throws IOException {
        Map<String, Set<String>> credited = new TreeMap<>();
        String folder = null;
        for (String line : read("reikosfarming_sound_credits.md").split("\\R")) {
            Matcher heading = HEADING.matcher(line);
            Matcher clips = CLIPS.matcher(line);
            if (heading.matches()) {
                folder = heading.group(1);
                credited.put(folder, new TreeSet<>());
            } else if (folder != null && clips.matches()) {
                credited.get(folder).addAll(List.of(clips.group(1).split(", ")));
            }
        }
        helper.assertTrue(credited.containsKey("bison") && credited.containsKey("koala"), "The credits should have real animals, not " + credited.keySet());
        for (Map.Entry<String, Set<String>> animal : credited.entrySet()) {
            try (Stream<Path> files = Files.list(file("assets", ReikosFarming.MOD_ID, "sounds", "entity", animal.getKey()))) {
                Set<String> clips = files.map(path -> path.getFileName().toString().replace(".ogg", "")).collect(Collectors.toCollection(TreeSet::new));
                helper.assertTrue(clips.equals(animal.getValue()), "The credits of the " + animal.getKey() + " name " + animal.getValue() + ", but it has " + clips);
            }
        }
        helper.succeed();
    }

    /** The sounds {@code animal} makes while {@code doing} runs. */
    private static List<ResourceLocation> hear(GameTestHelper helper, Entity animal, Runnable doing) {
        AABB here = animal.getBoundingBox().inflate(1.0);
        List<ResourceLocation> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ears = event -> {
            if (event.getLevel() == helper.getLevel() && here.contains(event.getPosition()) && event.getSound() != null) {
                heard.add(event.getSound().value().getLocation());
            }
        };
        NeoForge.EVENT_BUS.addListener(ears);
        try {
            doing.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(ears);
        }
        return heard;
    }

    /** Spawns a grown {@code type}, or a young one, lets it speak and hurts it: it must say one of {@code calls}, then {@code cry}. */
    private static void speaks(GameTestHelper helper, EntityType<? extends AgeableMob> type, boolean young, String cry, String... calls) {
        speaks(helper, type, young, animal -> { }, cry, calls);
    }

    private static <T extends AgeableMob> void speaks(GameTestHelper helper, EntityType<T> type, boolean young, Consumer<T> change, String cry,
            String... calls) {
        T animal = helper.spawnWithNoFreeWill(type, new BlockPos(2, 1, 2));
        animal.setBaby(young);
        change.accept(animal);
        List<ResourceLocation> heard = hear(helper, animal, () -> {
            animal.playAmbientSound();
            animal.hurt(animal.damageSources().generic(), 0.5F);
        });
        animal.discard();
        String name = (young ? "A young " : "A grown ") + type.toShortString();
        helper.assertTrue(heard.size() == 2, name + " should call and cry out, not " + heard);
        helper.assertTrue(Stream.of(calls).map(ReikosFarming::id).anyMatch(heard.getFirst()::equals), name + " should say " + List.of(calls) + ", not "
                + heard.getFirst());
        helper.assertTrue(heard.getLast().equals(ReikosFarming.id(cry)), name + " should cry " + cry + ", not " + heard.getLast());
    }

    @GameTest(template = "empty", batch = "bison_voice")
    public static void aBisonGruntsAndBellowsLikeABison(GameTestHelper helper) {
        BisonEntity bison = helper.spawnWithNoFreeWill(Bison.ENTITY.get(), new BlockPos(2, 1, 2));
        List<ResourceLocation> heard = hear(helper, bison, () -> {
            bison.playAmbientSound();
            bison.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(5, 1, 5)));
        });
        helper.assertTrue(heard.equals(List.of(Bison.AMBIENT.getId(), Bison.BELLOW.getId())), "A bison should grunt, then bellow at its foe, not " + heard);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "farm_voices")
    public static void farmAnimalsSpeakWithTheirOwnVoices(GameTestHelper helper) {
        speaks(helper, Oxen.ENTITY.get(), false, "entity.ox.hurt", "entity.ox.ambient");
        speaks(helper, Yaks.ENTITY.get(), false, "entity.yak.hurt", "entity.yak.ambient");
        speaks(helper, WaterBuffaloes.ENTITY.get(), false, "entity.water_buffalo.hurt", "entity.water_buffalo.ambient");
        speaks(helper, MuskOxen.ENTITY.get(), false, "entity.musk_ox.hurt", "entity.musk_ox.ambient");
        speaks(helper, MiniAnimals.MINI_COW.get(), false, "entity.mini_cow.hurt", "entity.mini_cow.ambient");
        speaks(helper, MiniAnimals.MINI_GOAT.get(), false, "entity.mini_goat.hurt", "entity.mini_goat.ambient");
        speaks(helper, MiniAnimals.MINI_PIG.get(), false, "entity.mini_pig.hurt", "entity.mini_pig.ambient");
        speaks(helper, Ponies.PONY.get(), false, "entity.pony.hurt", "entity.pony.ambient");
        speaks(helper, Steppes.WILD_HORSE.get(), false, "entity.wild_horse.hurt", "entity.wild_horse.ambient");
        speaks(helper, Alpacas.ENTITY.get(), false, "entity.alpaca.hurt", "entity.alpaca.ambient");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pet_voices")
    public static void dogsBarkAndCatsMeowByTheirBreed(GameTestHelper helper) {
        speaks(helper, FarmDogs.ENTITY.get(), false, "entity.dog.hurt", "entity.dog.bark", "entity.dog.pant");
        speaks(helper, PetDogs.PUG.get(), false, "entity.dog.hurt", "entity.small_dog.bark", "entity.dog.pant");
        speaks(helper, PetDogs.SAINT_BERNARD.get(), false, "entity.dog.hurt", "entity.great_pyrenees.bark", "entity.dog.pant");
        speaks(helper, PetCats.PERSIAN.get(), false, "entity.pet_cat.hurt", "entity.pet_cat.ambient");
        speaks(helper, PetCats.SIAMESE.get(), false, "entity.pet_cat.hurt", "entity.siamese.ambient");
        speaks(helper, PetCats.MAINE_COON.get(), false, "entity.pet_cat.hurt", "entity.maine_coon.ambient");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "poultry_voices")
    public static void youngPoultryPeepAndSwansCallByTheirKind(GameTestHelper helper) {
        for (EntityType<? extends AgeableMob> type : List.of(Turkeys.ENTITY.get(), Geese.ENTITY.get(), GuineaFowl.ENTITY.get(), Peafowl.ENTITY.get(),
                Quails.ENTITY.get(), Swans.ENTITY.get())) {
            speaks(helper, type, true, "entity.chick.peep", "entity.chick.peep");
        }
        speaks(helper, Swans.ENTITY.get(), false, swan -> swan.setVariant(SwanEntity.Variant.MUTE), "entity.swan.hurt", "entity.swan.ambient");
        speaks(helper, Swans.ENTITY.get(), false, swan -> swan.setVariant(SwanEntity.Variant.BLACK), "entity.swan.hurt", "entity.swan.bugle");
        speaks(helper, Swans.ENTITY.get(), false, swan -> swan.setVariant(SwanEntity.Variant.WHOOPER), "entity.swan.hurt", "entity.swan.whoop");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "reindeer_voice")
    public static void aReindeerGruntsLikeAReindeer(GameTestHelper helper) {
        speaks(helper, Reindeer.ENTITY.get(), false, "entity.reindeer.hurt", "entity.reindeer.ambient");
        helper.succeed();
    }
}
