package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.ratite.EmuEntity;
import io.github.reiko45.reikosfarming.ratite.FeatherDusterItem;
import io.github.reiko45.reikosfarming.ratite.OstrichEntity;
import io.github.reiko45.reikosfarming.ratite.RatiteEntity;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for ostriches and emus: giant eggs in the Nesting Box and the Incubator, plumes and feathers, the ostrich's kick, the
 * Feather Duster, where they live, and their goods in recipes.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RatiteTests {
    private static final BlockPos BOX = new BlockPos(3, 1, 3);
    private static final BlockPos BIRD = new BlockPos(1, 1, 1);
    private static final BlockPos INCUBATOR = new BlockPos(2, 1, 2);

    private RatiteTests() {
    }

    // --- Giant eggs

    @GameTest(template = "empty")
    public static void anOstrichHenLaysAGiantEggInTheNestingBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(BOX);
        OstrichEntity hen = helper.spawn(Ratites.OSTRICH.get(), BIRD);
        hen.setHen(true);
        hen.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() >= 1, "the ostrich's egg should be in the Nesting Box");
            helper.assertTrue(box.contents().stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> stack.is(Ratites.OSTRICH_EGG.get())),
                    "it should be an Ostrich Egg");
            helper.assertTrue(hen.eggTime >= Config.GIANT_EGG_TIME.get(), "and the next a day or more off, it's " + hen.eggTime);
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void onlyHensLayAndSickOnesDont(GameTestHelper helper) {
        OstrichEntity cock = helper.spawn(Ratites.OSTRICH.get(), BIRD);
        EmuEntity hen = helper.spawn(Ratites.EMU.get(), BIRD.east());
        cock.setNoAi(true);
        hen.setNoAi(true);
        cock.setHen(false);
        hen.setHen(true);
        helper.assertTrue(cock.layEgg() == 0, "an ostrich cock shouldn't lay");
        helper.assertTrue(hen.layEgg() >= 1, "an emu hen should lay");
        helper.assertFalse(loose(helper, Ratites.EMU_EGG.get()).isEmpty(), "an Emu Egg should be on the ground");
        if (Config.ANIMAL_CARE.get() && Config.ANIMAL_SICKNESS.get()) {
            helper.assertTrue(AnimalCare.isCaredFor(hen), "emus should be farm animals that animal care looks after");
            AnimalCare.setSick(hen, true);
            helper.assertTrue(hen.layEgg() == 0, "a sick hen shouldn't lay");
            helper.assertTrue(hen.dropFeathers() == 0, "or shed feathers");
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void giantEggsHatchInTheIncubator(GameTestHelper helper) {
        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(Ratites.OSTRICH_EGG.get())) == Ratites.OSTRICH.get(),
                "an Ostrich Egg should hatch into an ostrich");
        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(Ratites.EMU_EGG.get())) == Ratites.EMU.get(),
                "an Emu Egg should hatch into an emu");
        helper.setBlock(INCUBATOR, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR);
        helper.assertTrue(incubator.add(new ItemStack(Ratites.OSTRICH_EGG.get())), "an Ostrich Egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "and hatch once it's warmed long enough");
        List<OstrichEntity> chicks = helper.getLevel().getEntitiesOfClass(OstrichEntity.class, helper.getBounds());
        helper.assertTrue(chicks.size() == 1 && chicks.getFirst().isBaby(), "an ostrich chick should have hatched, found " + chicks);
        cleanUp(helper);
        helper.succeed();
    }

    // --- Plumes and feathers

    @GameTest(template = "empty")
    public static void ostrichesShedPlumesAndEmusFeathers(GameTestHelper helper) {
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), BIRD);
        EmuEntity emu = helper.spawn(Ratites.EMU.get(), BIRD.south(2));
        ostrich.featherTime = 1;
        emu.featherTime = 1;
        helper.succeedWhen(() -> {
            helper.assertFalse(loose(helper, Ratites.OSTRICH_PLUME.get()).isEmpty(), "the ostrich should shed a plume");
            helper.assertFalse(loose(helper, Items.FEATHER).isEmpty(), "the emu should shed a feather");
            helper.assertTrue(ostrich.featherTime > 1 && emu.featherTime > 1, "and their next should be a while off");
            cleanUp(helper);
        });
    }

    // --- The kick

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anOstrichKicksWhoeverHitsIt(GameTestHelper helper) {
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), BIRD);
        Husk husk = helper.spawn(EntityType.HUSK, BIRD.east(2));
        husk.setNoAi(true);
        float health = husk.getHealth();
        ostrich.hurt(helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        helper.succeedWhen(() -> {
            helper.assertTrue(ostrich.getTarget() == husk, "the ostrich should turn on the husk that hit it");
            helper.assertTrue(husk.getHealth() < health, "and kick it");
            husk.discard();
            cleanUp(helper);
        });
    }

    // --- The Feather Duster

    @GameTest(template = "empty")
    public static void theFeatherDusterBrushesPestsOff(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
            }
        }
        BlockPos middle = helper.absolutePos(new BlockPos(2, 1, 2));
        List<BlockPos> bugs = List.of(middle, middle.east(), middle.north().west());
        for (BlockPos pos : bugs) {
            helper.assertTrue(CropDiseases.infect(level, pos, Affliction.PESTS), "the wheat should catch pests");
        }
        BlockPos blighted = middle.south();
        CropDiseases.infect(level, blighted, Affliction.BLIGHT);
        ItemStack duster = new ItemStack(Ratites.FEATHER_DUSTER.get());
        int cleared = FeatherDusterItem.dust(level, middle, duster, null, EquipmentSlot.MAINHAND);
        helper.assertTrue(cleared == 3, "the duster should clear the three crops with pests, cleared " + cleared);
        for (BlockPos pos : bugs) {
            helper.assertTrue(CropDiseases.getAffliction(level, pos) == null, "the pests should be gone from " + pos);
        }
        helper.assertTrue(CropDiseases.getAffliction(level, blighted) == Affliction.BLIGHT, "it's no help against blight");
        helper.assertTrue(duster.getDamageValue() == 3, "it should wear once for each crop it cleared, worn " + duster.getDamageValue());
        helper.succeed();
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void ostrichesAndEmusLiveInDryCountry(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.SAVANNA), Ratites.OSTRICH.get()), "ostriches should spawn on the savanna");
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.BADLANDS), Ratites.EMU.get()), "emus should spawn in the badlands");
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.WINDSWEPT_SAVANNA), Ratites.EMU.get()), "and on windswept savannas");
        helper.assertFalse(spawns(biomes.getOrThrow(Biomes.FOREST), Ratites.OSTRICH.get()), "ostriches shouldn't spawn in forests");
        helper.assertFalse(spawns(biomes.getOrThrow(Biomes.DESERT), Ratites.EMU.get()), "emus shouldn't spawn in the desert");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigBirdsAreFarmAnimals(GameTestHelper helper) {
        for (EntityType<?> type : List.of(Ratites.OSTRICH.get(), Ratites.EMU.get())) {
            helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed " + type);
            helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd " + type);
            helper.assertTrue(type.is(Composting.MAKES_MANURE), type + " should leave manure");
            helper.assertTrue(type.is(AnimalCare.CARED_FOR), type + " should be looked after by animal care");
        }
        OstrichEntity ostrich = helper.spawn(Ratites.OSTRICH.get(), BIRD);
        ostrich.setNoAi(true);
        helper.assertTrue(ostrich.isFood(new ItemStack(Items.WHEAT)), "ostriches breed on wheat");
        helper.assertFalse(ostrich.isFood(new ItemStack(Items.WHEAT_SEEDS)), "not seeds");
        ostrich.kill();
        helper.assertFalse(loose(helper, Ratites.RAW_OSTRICH.get()).isEmpty(), "an ostrich should drop Raw Ostrich");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigBirdGoodsWorkInRecipes(GameTestHelper helper) {
        for (Item egg : List.of(Ratites.OSTRICH_EGG.get(), Ratites.EMU_EGG.get())) {
            helper.assertTrue(new ItemStack(egg).is(Tags.Items.EGGS), egg + " should be in c:eggs");
            helper.assertTrue(new ItemStack(egg).is(itemTag("c", "egg")), egg + " should be in c:egg, which HarvestCraft's recipes take");
            helper.assertTrue(new ItemStack(egg).is(Ratites.GIANT_EGGS), egg + " should be a giant egg");
        }
        for (Item raw : List.of(Ratites.RAW_OSTRICH.get(), Ratites.RAW_EMU.get())) {
            helper.assertTrue(new ItemStack(raw).is(Tags.Items.FOODS_RAW_MEAT), raw + " should be raw meat");
            helper.assertTrue(new ItemStack(raw).is(itemTag("c", "rawmeats")), raw + " should be in c:rawmeats");
        }
        assertCooks(helper, Ratites.RAW_OSTRICH.get(), Ratites.OSTRICH_STEAK.get());
        assertCooks(helper, Ratites.RAW_EMU.get(), Ratites.EMU_STEAK.get());
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("giant_omelette", "feather_duster", "feathers_from_ostrich_plume", "ostrich_steak_from_smoking",
                "emu_steak_from_campfire_cooking")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        helper.succeed();
    }

    // --- Helpers

    static void assertCooks(GameTestHelper helper, Item raw, Item cooked) {
        cooks(helper, RecipeType.SMELTING, raw, cooked);
        cooks(helper, RecipeType.SMOKING, raw, cooked);
        cooks(helper, RecipeType.CAMPFIRE_COOKING, raw, cooked);
    }

    private static <T extends AbstractCookingRecipe> void cooks(GameTestHelper helper, RecipeType<T> type, Item raw, Item cooked) {
        ServerLevel level = helper.getLevel();
        var recipe = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(raw)), level);
        helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(level.registryAccess()).is(cooked),
                raw + " should cook into " + cooked + " by " + type);
    }

    static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    static boolean spawns(Biome biome, EntityType<?> type) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == type) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemEntity> loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), drop -> drop.getItem().is(item));
    }

    /** Removes the test's birds and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(4);
        helper.getLevel().getEntitiesOfClass(RatiteEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
