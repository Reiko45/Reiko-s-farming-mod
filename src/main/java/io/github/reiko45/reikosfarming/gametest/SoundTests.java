package io.github.reiko45.reikosfarming.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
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
 * the animals that speak with real recordings, which their licences ask for. A bison speaks with its own voice, not a cow's.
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

    @GameTest(template = "empty", batch = "reindeer_voice")
    public static void aReindeerGruntsLikeAReindeer(GameTestHelper helper) {
        ReindeerEntity reindeer = helper.spawnWithNoFreeWill(Reindeer.ENTITY.get(), new BlockPos(2, 1, 2));
        List<ResourceLocation> heard = hear(helper, reindeer, () -> {
            reindeer.playAmbientSound();
            reindeer.hurt(reindeer.damageSources().generic(), 0.5F);
        });
        helper.assertTrue(heard.equals(List.of(Reindeer.AMBIENT.getId(), Reindeer.HURT.getId())), "A reindeer should grunt, then cry out, not " + heard);
        helper.succeed();
    }
}
