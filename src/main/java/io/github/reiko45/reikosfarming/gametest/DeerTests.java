package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.AntlerHaftingRecipe;
import io.github.reiko45.reikosfarming.deer.AntlerMountBlock;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the deer farm: winning wild fallow deer over with food, breeding only trusting deer, the buck's antler year and the
 * Shed Antlers it drops, re-hafting tools with Antler Handles, the antler decor, and venison.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeerTests {
    private static final BlockPos DEER = new BlockPos(2, 1, 2);

    private DeerTests() {
    }

    // --- Taming and breeding

    @GameTest(template = "empty")
    public static void feedingWinsAWildDeerOver(GameTestHelper helper) {
        double chance = Config.DEER_TAME_CHANCE.get();
        try {
            Config.DEER_TAME_CHANCE.set(1.0);
            FallowDeerEntity deer = deer(helper);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertTrue(deer.scares(player), "a wild deer should shy away from someone with nothing for it");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 4));
            helper.assertFalse(deer.scares(player), "but not from someone holding an apple");
            helper.assertFalse(deer.canFallInLove(), "a wild deer won't breed");
            deer.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(deer.isTame(), "fed an apple, the deer should trust the player");
            helper.assertTrue(player.getMainHandItem().getCount() == 3, "and eat the apple");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertFalse(deer.scares(player), "a trusting deer doesn't shy away from anyone");
            helper.assertTrue(deer.canFallInLove(), "and will breed");
        } finally {
            Config.DEER_TAME_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aWaryDeerTakesTheFoodButStaysWild(GameTestHelper helper) {
        double chance = Config.DEER_TAME_CHANCE.get();
        try {
            Config.DEER_TAME_CHANCE.set(0.0);
            FallowDeerEntity deer = deer(helper);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 2));
            deer.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(deer.isTame(), "this time the deer should stay wild");
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "though it takes the carrot");
            Player creative = helper.makeMockPlayer(GameType.CREATIVE);
            helper.assertFalse(deer.scares(creative), "deer don't run from players in creative");
        } finally {
            Config.DEER_TAME_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fawnsTrustAndTakeAfterAParent(GameTestHelper helper) {
        FallowDeerEntity menil = deer(helper);
        FallowDeerEntity black = deer(helper);
        menil.setTame(true);
        black.setTame(true);
        menil.setVariant(FallowDeerEntity.Variant.MENIL);
        black.setVariant(FallowDeerEntity.Variant.BLACK);
        Set<FallowDeerEntity.Variant> seen = EnumSet.noneOf(FallowDeerEntity.Variant.class);
        boolean bucks = false;
        boolean does = false;
        for (int i = 0; i < 40; i++) {
            FallowDeerEntity fawn = (FallowDeerEntity) menil.getBreedOffspring(helper.getLevel(), black);
            helper.assertTrue(fawn != null && fawn.isTame(), "a fawn of trusting deer should be born trusting");
            seen.add(fawn.getVariant());
            bucks |= fawn.isBuck();
            does |= !fawn.isBuck();
        }
        helper.assertTrue(Set.of(FallowDeerEntity.Variant.MENIL, FallowDeerEntity.Variant.BLACK, FallowDeerEntity.Variant.WHITE)
                .containsAll(seen), "a fawn should look like a parent (or now and then be white), not " + seen);
        helper.assertTrue(seen.contains(FallowDeerEntity.Variant.MENIL) && seen.contains(FallowDeerEntity.Variant.BLACK),
                "fawns should take after either parent, saw " + seen);
        helper.assertTrue(bucks && does, "there should be bucks and does among the fawns");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Antlers

    @GameTest(template = "empty")
    public static void aBuckGrowsAndShedsHisAntlers(GameTestHelper helper) {
        FallowDeerEntity buck = deer(helper);
        buck.setBuck(true);
        helper.assertTrue(buck.getAntlers() == FallowDeerEntity.Antlers.NONE, "a buck starts the year bare");
        helper.assertTrue(buck.nextAntlers() == 0 && buck.getAntlers() == FallowDeerEntity.Antlers.VELVET, "then grows antlers in velvet");
        helper.assertTrue(buck.nextAntlers() == 0 && buck.getAntlers() == FallowDeerEntity.Antlers.HARD, "which harden");
        helper.assertTrue(buck.nextAntlers() == FallowDeerEntity.ANTLERS_SHED, "and then he sheds them");
        helper.assertTrue(buck.getAntlers() == FallowDeerEntity.Antlers.NONE, "and is bare again");
        int antlers = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2),
                drop -> drop.getItem().is(Deer.SHED_ANTLER.get())).stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(antlers == 2, "two Shed Antlers should drop, dropped " + antlers);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theAntlerYearIsOnlyForGrownBucks(GameTestHelper helper) {
        FallowDeerEntity buck = deer(helper);
        FallowDeerEntity doe = deer(helper);
        FallowDeerEntity fawn = deer(helper);
        buck.setBuck(true);
        fawn.setBuck(true);
        fawn.setBaby(true);
        for (FallowDeerEntity deer : List.of(buck, doe, fawn)) {
            deer.antlerTime = 1;
        }
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(buck.getAntlers() == FallowDeerEntity.Antlers.VELVET, "the buck should be growing antlers");
            helper.assertTrue(buck.antlerTime > 1000, "with a good while to go, has " + buck.antlerTime);
            helper.assertTrue(doe.getAntlers() == FallowDeerEntity.Antlers.NONE, "a doe grows no antlers");
            helper.assertTrue(fawn.getAntlers() == FallowDeerEntity.Antlers.NONE, "nor a young buck");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSickBucksVelvetStopsGrowing(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        FallowDeerEntity buck = deer(helper);
        buck.setBuck(true);
        buck.setAntlers(FallowDeerEntity.Antlers.VELVET);
        buck.antlerTime = 3;
        helper.assertTrue(AnimalCare.isCaredFor(buck), "deer should be looked after by animal care");
        AnimalCare.setSick(buck, true);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(buck.getAntlers() == FallowDeerEntity.Antlers.VELVET && buck.antlerTime == 3,
                    "a sick buck's velvet shouldn't grow on, has " + buck.antlerTime + " to go");
            AnimalCare.setSick(buck, false);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(buck.getAntlers() == FallowDeerEntity.Antlers.HARD, "once he's well his antlers should harden");
                cleanUp(helper);
                helper.succeed();
            });
        });
    }

    // --- Antler goods

    @GameTest(template = "empty")
    public static void anAntlerHandleRehaftsATool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamageValue(100);
        int uses = pickaxe.getMaxDamage();
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Deer.ANTLER_HANDLE.get()), pickaxe));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent() && recipe.get().value() instanceof AntlerHaftingRecipe,
                "an Antler Handle and a pickaxe should make a re-hafting recipe");
        ItemStack hafted = recipe.get().value().assemble(input, level.registryAccess());
        int expected = (int) Math.round(uses * (1.0 + Config.ANTLER_HANDLE_BONUS.get()));
        helper.assertTrue(hafted.is(Items.IRON_PICKAXE) && hafted.getMaxDamage() == expected,
                "the pickaxe should last " + expected + " uses, lasts " + hafted.getMaxDamage());
        helper.assertTrue(hafted.getDamageValue() == 100, "and keep the wear it had");
        helper.assertTrue(hafted.has(Deer.ANTLER_HAFTED.get()), "and be marked as hafted");
        helper.assertFalse(AntlerHaftingRecipe.canRehaft(hafted), "a tool can only be re-hafted once");
        CraftingInput again = CraftingInput.of(2, 1, List.of(new ItemStack(Deer.ANTLER_HANDLE.get()), hafted));
        helper.assertFalse(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, again, level)
                .filter(holder -> holder.value() instanceof AntlerHaftingRecipe).isPresent(), "so a second handle won't fit");
        helper.assertFalse(AntlerHaftingRecipe.canRehaft(new ItemStack(Items.SHEARS)), "shears have no haft");
        helper.assertTrue(new ItemStack(Items.WOODEN_SWORD).is(Deer.HAFTABLE), "a sword's hilt takes an Antler Handle");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void antlerDecorHangsFromWallsAndCeilings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos mount = new BlockPos(2, 1, 2);
        // A mount facing north hangs on the wall to its south.
        helper.setBlock(mount.south(), Blocks.OAK_PLANKS);
        var facingNorth = Deer.ANTLER_MOUNT.get().defaultBlockState().setValue(AntlerMountBlock.FACING, Direction.NORTH);
        helper.assertTrue(facingNorth.canSurvive(level, helper.absolutePos(mount)), "an Antler Mount should hang on a wall");
        helper.setBlock(mount, facingNorth);
        helper.setBlock(mount.south(), Blocks.AIR);
        helper.assertBlockNotPresent(Deer.ANTLER_MOUNT.get(), mount);
        BlockPos chandelier = new BlockPos(2, 1, 1);
        var hanging = Deer.ANTLER_CHANDELIER.get().defaultBlockState();
        helper.assertFalse(hanging.canSurvive(level, helper.absolutePos(chandelier)), "a chandelier needs something to hang from");
        helper.setBlock(chandelier.above(), Blocks.CHAIN);
        helper.assertTrue(hanging.canSurvive(level, helper.absolutePos(chandelier)), "a chain will do");
        helper.setBlock(chandelier.above(), Blocks.STONE);
        helper.assertTrue(hanging.canSurvive(level, helper.absolutePos(chandelier)), "or a ceiling");
        helper.assertTrue(hanging.getLightEmission(level, helper.absolutePos(chandelier)) >= 14, "and it should light the room");
        helper.setBlock(chandelier.above(), Blocks.AIR);
        helper.succeed();
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void fallowDeerAreFarmAnimalsOfTheWoods(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.MEADOW)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), Deer.ENTITY.get()), "fallow deer should spawn in " + key.location());
        }
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), Deer.ENTITY.get()), "not in the desert");
        EntityType<?> type = Deer.ENTITY.get();
        helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed deer");
        helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd deer");
        helper.assertTrue(type.is(RotationalGrazing.GRAZERS), "deer should graze paddocks");
        helper.assertTrue(type.is(Tanning.HIDE_ANIMALS), "deer should leave a Raw Hide for tanning");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void venisonAndAntlersWorkInRecipes(GameTestHelper helper) {
        ItemStack raw = new ItemStack(Deer.RAW_VENISON.get());
        helper.assertTrue(raw.is(Tags.Items.FOODS_RAW_MEAT), "raw venison should be raw meat");
        helper.assertTrue(raw.is(RatiteTests.itemTag("c", "rawmeats")), "raw venison should be in c:rawmeats");
        helper.assertTrue(new ItemStack(Deer.SMOKED_VENISON.get()).is(Tags.Items.FOODS_COOKED_MEAT), "smoked venison is cooked meat");
        RatiteTests.assertCooks(helper, Deer.RAW_VENISON.get(), Deer.VENISON_STEAK.get());
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("smokehouse/smoked_venison", "drying/venison_jerky", "venison_stew", "antler_handle",
                "milling/bone_meal_from_shed_antler", "antler_hafting", "antler_mount", "antler_chandelier", "game_fence",
                "game_fence_gate")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        FallowDeerEntity deer = deer(helper);
        deer.kill();
        helper.assertFalse(helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2),
                drop -> drop.getItem().is(Deer.RAW_VENISON.get())).isEmpty(), "a deer should drop venison");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Helpers

    private static FallowDeerEntity deer(GameTestHelper helper) {
        FallowDeerEntity deer = helper.spawn(Deer.ENTITY.get(), DEER);
        deer.setNoAi(true);
        return deer;
    }

    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(4);
        helper.getLevel().getEntitiesOfClass(FallowDeerEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
