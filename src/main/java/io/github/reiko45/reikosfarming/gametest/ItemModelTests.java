package io.github.reiko45.reikosfarming.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests that every item of the mod has a 3D model, and isn't a flat picture given a pixel of thickness by the game. Only the spawn
 * eggs are meant to be flat, like vanilla's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemModelTests {
    /** The parents the game makes a flat picture for: item/generated and those built on it. */
    private static final Set<String> FLAT = Set.of("item/generated", "builtin/generated", "item/handheld", "item/handheld_rod",
            "item/handheld_mace", "item/template_music_disc", "item/tooting_goat_horn");

    private ItemModelTests() {
    }

    @GameTest(template = "empty")
    public static void everyItemHasA3dModel(GameTestHelper helper) {
        Set<String> missing = new TreeSet<>();
        Set<String> flat = new TreeSet<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(ReikosFarming.MOD_ID)) {
                check(id.withPrefix("item/"), missing, flat, new HashSet<>());
            }
        }
        helper.assertTrue(missing.isEmpty(), "item models that aren't there: " + missing);
        helper.assertTrue(flat.isEmpty(), "items that are still flat pictures: " + flat);
        helper.succeed();
    }

    /** Follows a model of the mod up through its parents, and into the models it changes to and the ones it's made of. */
    private static void check(ResourceLocation id, Set<String> missing, Set<String> flat, Set<ResourceLocation> seen) {
        if (!seen.add(id)) {
            return;
        }
        JsonObject model;
        try (InputStream in = ReikosFarming.class.getResourceAsStream("/assets/" + id.getNamespace() + "/models/" + id.getPath() + ".json")) {
            if (in == null) {
                missing.add(id.toString());
                return;
            }
            model = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("can't read the model " + id, e);
        }
        checkParts(id, model, missing, flat, seen);
    }

    private static void checkParts(ResourceLocation id, JsonElement part, Set<String> missing, Set<String> flat, Set<ResourceLocation> seen) {
        if (part.isJsonArray()) {
            part.getAsJsonArray().forEach(each -> checkParts(id, each, missing, flat, seen));
        } else if (part.isJsonObject()) {
            JsonObject object = part.getAsJsonObject();
            for (String key : object.keySet()) {
                JsonElement value = object.get(key);
                // "parent" in a model or a part of one, "model" in an override. (An OBJ model's "model" is its file.)
                if (value.isJsonPrimitive() && (key.equals("parent") || key.equals("model") && !value.getAsString().endsWith(".obj"))) {
                    ResourceLocation other = ResourceLocation.parse(value.getAsString());
                    if (other.getNamespace().equals(ReikosFarming.MOD_ID)) {
                        check(other, missing, flat, seen);
                    } else if (FLAT.contains(other.getPath())) {
                        flat.add(id.toString());
                    }
                } else {
                    checkParts(id, value, missing, flat, seen);
                }
            }
        }
    }
}
