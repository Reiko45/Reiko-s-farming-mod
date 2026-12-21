package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.ratite.RheaEntity;
import io.github.reiko45.reikosfarming.ratite.Rheas;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for rheas: hens giving their eggs to a cock to brood, his clutch hatching round him (and not while he's sick), taking an
 * egg from under him, his guarding the nest, where rheas live and how they look, and their goods.
 *
 * <p>They run on the 25 by 25 dog yard in a batch of their own, the birds in the middle, so no other test's cock is near enough
 * for a hen to give her egg to.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RheaTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "rheas";
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    private RheaTests() {
    }

    private static RheaEntity rhea(GameTestHelper helper, BlockPos pos, boolean hen) {
        RheaEntity rhea = helper.spawnWithNoFreeWill(Rheas.RHEA.get(), pos);
        rhea.setAge(0);
        rhea.setHen(hen);
        rhea.setVariant(RheaEntity.Variant.GREY);
        return rhea;
    }

    // --- Brooding

    @GameTest(template = YARD, batch = BATCH)
    public static void aHenGivesHerEggToTheCockToBrood(GameTestHelper helper) {
        RheaEntity cock = rhea(helper, MIDDLE, false);
        RheaEntity hen = rhea(helper, MIDDLE.east(3), true);
        helper.assertFalse(cock.isBrooding() || cock.isSittingDown(), "a cock with no eggs isn't brooding");
        int laid = hen.layEgg();
        helper.assertTrue(laid >= 1 && cock.clutch() == laid && cock.isBrooding() && cock.isSittingDown(),
                "the cock takes her egg and sits on it");
        helper.assertTrue(cock.broodTime() == Config.RHEA_BROOD_TIME.get(), "and starts brooding, " + cock.broodTime());
        laid += hen.layEgg();
        helper.assertTrue(cock.clutch() == laid, "her next egg goes under him too");
        helper.assertTrue(loose(helper, Rheas.RHEA_EGG.get()).isEmpty(), "and none is left on the ground");

        // A full clutch takes no more: her egg goes on the ground, as there's no Nesting Box.
        while (cock.clutch() < Config.RHEA_CLUTCH_SIZE.get()) {
            helper.assertTrue(cock.acceptEgg(), "he takes eggs until his clutch is full");
        }
        helper.assertFalse(cock.canTakeAnEgg(), "a full clutch has no room");
        hen.layEgg();
        helper.assertFalse(loose(helper, Rheas.RHEA_EGG.get()).isEmpty(), "so the hen's egg goes on the ground");
        helper.assertFalse(hen.canTakeAnEgg(), "and a hen never broods");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void theWholeClutchHatchesRoundTheCock(GameTestHelper helper) {
        RheaEntity cock = rhea(helper, MIDDLE, false);
        for (int i = 0; i < 3; i++) {
            cock.acceptEgg();
        }
        cock.setBroodTime(2);
        helper.succeedWhen(() -> {
            List<RheaEntity> chicks = helper.getLevel().getEntitiesOfClass(RheaEntity.class, helper.getBounds().inflate(1, 3, 1),
                    RheaEntity::isBaby);
            helper.assertTrue(chicks.size() == 3, "three chicks should hatch, found " + chicks.size());
            helper.assertFalse(cock.isBrooding() || cock.clutch() > 0, "and he gets up off the empty nest");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aSickCockSitsOnWithoutHatching(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed();
            return;
        }
        RheaEntity cock = rhea(helper, MIDDLE, false);
        cock.acceptEgg();
        cock.setBroodTime(2);
        AnimalCare.setSick(cock, true);
        helper.assertFalse(cock.canTakeAnEgg(), "a sick cock takes no more eggs");
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(cock.clutch() == 1 && cock.isBrooding(), "a sick cock sits on, his egg unhatched");
            AnimalCare.setSick(cock, false);
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(cock.clutch() == 0, "once he's well the clutch hatches");
                cleanUp(helper);
                helper.succeed();
            });
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void takingAnEggFromUnderHimGetsYouPecked(GameTestHelper helper) {
        RheaEntity cock = rhea(helper, MIDDLE, false);
        cock.acceptEgg();
        cock.acceptEgg();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE.east())));
        float health = player.getHealth();
        player.interactOn(cock, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().countItem(Rheas.RHEA_EGG.get()) == 1, "an empty hand takes an egg from under him");
        helper.assertTrue(cock.clutch() == 1 && cock.isBrooding(), "leaving him sitting on the rest");
        if (Config.RHEA_GUARDS_NEST.get() && helper.getLevel().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
            helper.assertTrue(player.getHealth() < health, "and he pecks the hand that took it");
        }

        // Someone in creative takes one without a peck.
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        float creativeHealth = creative.getHealth();
        creative.interactOn(cock, InteractionHand.MAIN_HAND);
        helper.assertTrue(creative.getInventory().countItem(Rheas.RHEA_EGG.get()) == 1 && creative.getHealth() == creativeHealth,
                "someone in creative takes the last egg unpecked");
        helper.assertFalse(cock.isBrooding(), "and with his eggs gone he gets up");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aBroodingCockGuardsHisNest(GameTestHelper helper) {
        RheaEntity cock = rhea(helper, MIDDLE, false);
        Player near = helper.makeMockPlayer(GameType.SURVIVAL);
        near.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE.east(2))));
        Player far = helper.makeMockPlayer(GameType.SURVIVAL);
        far.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE.east(6))));
        helper.assertTrue(cock.threatAmong(List.of(near, far)) == null, "a cock off his nest minds nobody");
        cock.acceptEgg();
        if (Config.RHEA_GUARDS_NEST.get()) {
            helper.assertTrue(cock.threatAmong(List.of(near, far)) == near, "on his eggs he goes for whoever comes close");
            helper.assertTrue(cock.threatAmong(List.of(far)) == null, "but not someone keeping their distance");
        }
        // His peck lands on a husk too, though not twice running.
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE.west());
        float health = husk.getHealth();
        helper.assertTrue(cock.peck(husk) && husk.getHealth() < health, "his peck hurts");
        helper.assertFalse(cock.peck(husk), "and he waits a moment before the next");
        husk.discard();
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCockKilledOnHisNestLeavesHisEggs(GameTestHelper helper) {
        RheaEntity cock = rhea(helper, MIDDLE, false);
        cock.acceptEgg();
        cock.acceptEgg();
        cock.kill();
        helper.succeedWhen(() -> {
            helper.assertTrue(loose(helper, Rheas.RHEA_EGG.get()).stream().mapToInt(drop -> drop.getItem().getCount()).sum() == 2,
                    "the eggs he sat on should be left behind");
            cleanUp(helper);
        });
    }

    // --- Where they live, how they look

    @GameTest(template = YARD, batch = BATCH)
    public static void rheasLiveOnThePlainsAndDarwinsInTheHills(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        EntityType<RheaEntity> type = Rheas.RHEA.get();
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.PLAINS), type), "rheas should live on the plains");
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.WINDSWEPT_HILLS), type), "and on the windswept hills");
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), type), "but not in the desert");
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 40; i++) {
            helper.assertTrue(RheaEntity.Variant.wild(random, true) == RheaEntity.Variant.DARWINS,
                    "a rhea in cold country is a Darwin's rhea");
            helper.assertTrue(RheaEntity.Variant.wild(random, false) != RheaEntity.Variant.DARWINS,
                    "one on the warm plains is a greater rhea");
        }
        RheaEntity rhea = rhea(helper, MIDDLE, false);
        rhea.setVariant(RheaEntity.Variant.WHITE);
        rhea.acceptEgg();
        var tag = new net.minecraft.nbt.CompoundTag();
        rhea.saveWithoutId(tag);
        RheaEntity copy = Rheas.RHEA.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.getVariant() == RheaEntity.Variant.WHITE && copy.clutch() == 1 && copy.isBrooding(),
                "a rhea keeps its look and its clutch through a save");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Goods

    @GameTest(template = YARD, batch = BATCH)
    public static void rheaGoodsGoWhereTheyShould(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack egg = new ItemStack(Rheas.RHEA_EGG.get());
        helper.assertTrue(egg.is(Ratites.GIANT_EGGS) && egg.is(Tags.Items.EGGS) && egg.is(RatiteTests.itemTag("c", "egg")),
                "a Rhea Egg is a giant egg, and an egg");
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == Rheas.RHEA.get(), "and hatches into a rhea in an Incubator");
        ItemStack feather = new ItemStack(Rheas.RHEA_FEATHER.get());
        helper.assertTrue(feather.is(Tags.Items.FEATHERS) && feather.is(Rheas.DUSTER_PLUMES), "a Rhea Feather is a feather and a plume");
        helper.assertTrue(new ItemStack(Rheas.RAW_RHEA.get()).is(RatiteTests.itemTag("c", "rawmeats")), "Raw Rhea is raw meat");
        RatiteTests.assertCooks(helper, Rheas.RAW_RHEA.get(), Rheas.RHEA_STEAK.get());

        // Three Rhea Feathers tie a Feather Duster, as an ostrich's plumes do.
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 3; i++) {
            grid.set(i, feather.copy());
        }
        grid.set(4, new ItemStack(Items.STRING));
        grid.set(7, new ItemStack(Items.STICK));
        var duster = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, grid), level);
        helper.assertTrue(duster.isPresent() && duster.get().value().getResultItem(level.registryAccess()).is(Ratites.FEATHER_DUSTER.get()),
                "rhea feathers should tie a Feather Duster");
        helper.succeed();
    }

    // --- Helpers

    private static List<ItemEntity> loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2, 4, 2), drop -> drop.getItem().is(item));
    }

    /** Removes the test's birds and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(4);
        helper.getLevel().getEntitiesOfClass(RheaEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
