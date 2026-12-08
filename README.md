# Reiko's Farming

A farming mod for **Minecraft 1.21.1** on **NeoForge**, built to work alongside
[Pam's HarvestCraft 2](https://modrinth.com/user/matrexsvigil). HarvestCraft 2 is optional:
the mod runs on its own, and turns on its HarvestCraft features when HarvestCraft is installed.

| | |
|---|---|
| Mod ID | `reikosfarming` |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (works with 21.1.0 and later) |
| Java | 21 |

## Getting started

You need a Java 21 JDK. Everything else is downloaded by Gradle the first time you build.

```sh
./gradlew build              # builds the mod jar into build/libs/
./gradlew runClient          # starts Minecraft with the mod (and HarvestCraft 2) loaded
./gradlew runServer          # starts a dedicated server
./gradlew runGameTestServer  # runs the in-game tests on a headless server, then exits
./gradlew runData            # runs data generators into src/generated/resources
```

On Windows use `gradlew.bat` instead of `./gradlew`. In IntelliJ IDEA, open the folder as a
Gradle project and the run configurations above appear automatically.

## Project layout

```
src/main/java/io/github/reiko45/reikosfarming/
  ReikosFarming.java          mod entry point
  ReikosFarmingClient.java    client-only setup (config screen)
  Config.java                 common config (config/reikosfarming-common.toml)
  registry/ModRegistries.java where new blocks, items and creative tabs are registered
  tags/ModTags.java           the shared c: item tags the mod reads
  compat/HarvestCraftCompat.java  checks which HarvestCraft 2 modules are installed
  gametest/                   in-game tests
src/main/templates/META-INF/neoforge.mods.toml   mod metadata and dependencies
src/main/resources/           textures, models, lang files, recipes, tags
gradle.properties             versions, mod ID, name and licence
```

## Working with Pam's HarvestCraft 2

HarvestCraft 2 for 1.21.1 NeoForge comes as four separate mods. All four are declared as
**optional** dependencies, so players can install any mix of them, or none.

| Module | Mod ID | Version tested | Download |
|---|---|---|---|
| Food Core | `pamhc2foodcore` | 1.0.2 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-food-core) |
| Crops | `pamhc2crops` | 1.0.0 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-crops) |
| Trees | `pamhc2trees` | 1.0.4 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-trees) |
| Food Extended | `pamhc2foodextended` | 1.0.0 | [Modrinth](https://modrinth.com/mod/pams-harvestcraft-2-food-extended) |

### In the dev environment

With `harvestcraft_in_dev=true` in `gradle.properties` (the default), Gradle downloads all four
modules from Modrinth and loads them in `runClient`, `runServer` and `runGameTestServer`. They are
never packed into this mod's jar. To test without them, set it to `false`, or run once with
`./gradlew runClient -Pharvestcraft_in_dev=false`.

### Use tags, not item IDs

The mod does not compile against HarvestCraft's code. Instead it uses the shared `c:` item tags
that HarvestCraft fills in. That keeps it working when HarvestCraft is missing, and also picks up
crops from vanilla and other farming mods that use the same tags.

| Tag | What is in it | Example from HarvestCraft |
|---|---|---|
| `c:crops`, `c:crops/<name>` | harvested crops | `c:crops/tomato` → `pamhc2crops:tomatoitem` |
| `c:seeds`, `c:seeds/<name>` | plantable seeds | `c:seeds/tomato` → `pamhc2crops:tomatoseeditem` |
| `c:fruits`, `c:fruits/<name>` | fruits (crops and trees) | `c:fruits/banana` |
| `c:vegetables`, `c:berries`, `c:nuts`, `c:grain` | groupings | `c:nuts/almond` |
| `c:tool_cuttingboard`, `c:tool_pot`, `c:tool_skillet`, `c:tool_saucepan`, `c:tool_bakeware`, `c:tool_mixingbowl`, `c:tool_juicer`, `c:tool_grinder`, `c:tool_roller` | Food Core cooking tools | `c:tool_cuttingboard` → `pamhc2foodcore:cuttingboarditem` |

Item IDs follow the pattern `pamhc2crops:<name>item` and `pamhc2crops:<name>seeditem`; crop
blocks are `pamhc2crops:pam<name>crop` and are ordinary vanilla `CropBlock`s, so anything that
handles vanilla crops handles HarvestCraft's too.

Two things worth knowing: HarvestCraft uses its own `c:fruits` / `c:vegetables` tags rather than
NeoForge's `c:foods/fruit` / `c:foods/vegetable`, and its crop blocks are not in Minecraft's
`minecraft:crops` block tag.

In Java code, check before using a HarvestCraft feature:

```java
if (HarvestCraftCompat.isEnabled()) { ... }                      // any module, and not turned off in config
if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) { ... } // a specific module
```

In data files (recipes, loot modifiers, and so on), load a file only when HarvestCraft is present:

```json
{
  "neoforge:conditions": [
    { "type": "neoforge:mod_loaded", "modid": "pamhc2foodcore" }
  ],
  "type": "minecraft:crafting_shapeless",
  "ingredients": [ { "tag": "c:tool_cuttingboard" }, { "tag": "c:crops/tomato" } ],
  "result": { "id": "reikosfarming:example_item" }
}
```

## Licence

Set to **All Rights Reserved** for now (`mod_license` in `gradle.properties`). Change it there,
and add a `LICENSE` file, if you want to open-source the mod.
