package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.AlligatorEntity;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.alligator.MoundWarmth;
import io.github.reiko45.reikosfarming.alligator.NestMoundBlock;
import io.github.reiko45.reikosfarming.alligator.NestMoundBlockEntity;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.leather.RackHide;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.leather.TanningRackBlockEntity;
import io.github.reiko45.reikosfarming.leather.TanningVatBlockEntity;
import io.github.reiko45.reikosfarming.leather.VatLiquor;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the alligator farm: the Nest Mound's warmth, rot and fillings, its eggs hatching bulls when hot and cows when cool, a
 * mated cow laying in a mound or heaping her own, guarding it, basking, alligator leather from the Tanning Vat and Rack and its
 * boots, where alligators live and their goods.
 *
 * <p>They run on the 25 by 25 dog yard in a batch of their own, on a patch of dirt in the middle, so no other test's mounds or
 * alligators are near enough to count.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlligatorTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "alligators";
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos MOUND = MIDDLE.north(3);

    private AlligatorTests() {
    }

    /** A patch of dirt round the middle of the yard, for mounds to stand on. */
    private static void dirt(GameTestHelper helper) {
        for (int x = 6; x <= 18; x++) {
            for (int z = 6; z <= 18; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static NestMoundBlockEntity mound(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Alligators.NEST_MOUND.get());
        NestMoundBlockEntity mound = helper.getBlockEntity(pos);
        mound.setRot(Alligators.fillTime() * NestMoundBlockEntity.FRESH_FILLINGS);
        return mound;
    }

    private static AlligatorEntity alligator(GameTestHelper helper, BlockPos pos, boolean male) {
        AlligatorEntity gator = helper.spawnWithNoFreeWill(Alligators.ENTITY.get(), pos);
        gator.setAge(0);
        gator.setMale(male);
        gator.setVariant(AlligatorEntity.Variant.COMMON);
        return gator;
    }

    private static boolean hasReason(Animal animal, String key) {
        return AnimalCare.reasons(animal).stream()
                .anyMatch(reason -> reason.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    // --- The Nest Mound

    @GameTest(template = YARD, batch = BATCH)
    public static void hotMoundsHatchBullsAndCoolOnesCows(GameTestHelper helper) {
        int time = Config.NEST_MOUND_HATCH_TIME.get();
        helper.assertTrue(NestMoundBlockEntity.hatchesMale(time, time, false), "eggs kept hot all along hatch bulls");
        helper.assertFalse(NestMoundBlockEntity.hatchesMale(time, -time, true), "eggs kept cool all along hatch cows");
        helper.assertTrue(NestMoundBlockEntity.hatchesMale(time, 0, true) && !NestMoundBlockEntity.hatchesMale(time, 0, false),
                "eggs kept warm hatch either, as chance has it");
        helper.assertTrue(MoundWarmth.of(4) == MoundWarmth.HOT && MoundWarmth.of(3) == MoundWarmth.WARM
                && MoundWarmth.of(2) == MoundWarmth.COOL && MoundWarmth.of(1) == MoundWarmth.COLD, "warmth goes by the score");
        helper.assertFalse(MoundWarmth.COLD.develops(), "eggs in a cold mound don't develop");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void aMoundIsWarmedByItsRotAndTheSun(GameTestHelper helper) {
        dirt(helper);
        NestMoundBlockEntity open = mound(helper, MOUND);
        NestMoundBlockEntity shaded = mound(helper, MOUND.east(4));
        helper.setBlock(MOUND.east(4).above(2), Blocks.STONE);
        NestMoundBlockEntity spent = mound(helper, MOUND.west(4));
        spent.setRot(0);
        // A few ticks for the sky light under the stone to catch up.
        helper.runAfterDelay(5, () -> {
            MoundWarmth fresh = open.warmth();
            helper.assertTrue(fresh.ordinal() > shaded.warmth().ordinal(), "a mound out in the sun is warmer than a shaded one, "
                    + fresh + " to " + shaded.warmth());
            helper.assertTrue(fresh.ordinal() > spent.warmth().ordinal(), "and a rotting one warmer than a spent one, "
                    + fresh + " to " + spent.warmth());
            helper.assertTrue(helper.getBlockState(MOUND).getValue(NestMoundBlock.FRESH)
                    && !helper.getBlockState(MOUND.west(4)).getValue(NestMoundBlock.FRESH), "a spent mound looks it");
            helper.assertTrue(open.describe().getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals("block.reikosfarming.nest_mound.no_eggs"), "an empty mound says so");
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void leavesAndHayKeepAMoundRotting(GameTestHelper helper) {
        dirt(helper);
        NestMoundBlockEntity mound = mound(helper, MOUND);
        mound.setRot(0);
        int fill = Config.NEST_MOUND_FILL_TIME.get();
        helper.assertTrue(new ItemStack(Items.OAK_LEAVES).is(Alligators.MOUND_FILLINGS)
                && new ItemStack(Items.SHORT_GRASS).is(Alligators.MOUND_FILLINGS), "leaves and grass fill a mound");
        helper.assertTrue(mound.fill(new ItemStack(Items.OAK_LEAVES)) && mound.rot() == fill, "a handful of leaves rots a while");
        helper.assertTrue(mound.fill(new ItemStack(Items.HAY_BLOCK)) && mound.rot() == fill * 10, "a hay bale nine times as long");
        helper.assertTrue(mound.rot() == NestMoundBlockEntity.maxRot(), "and that's as full as it gets");
        helper.assertFalse(mound.fill(new ItemStack(Items.OAK_LEAVES)), "a stuffed mound takes no more");

        // By hand: a player stuffs it with grass when there's room, and buries an egg in it.
        mound.setRot(0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHORT_GRASS, 2));
        helper.useBlock(MOUND, player);
        helper.assertTrue(mound.rot() == fill && player.getMainHandItem().getCount() == 1, "the grass goes into the mound");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Alligators.ALLIGATOR_EGG.get(), 2));
        helper.useBlock(MOUND, player);
        helper.assertTrue(mound.eggCount() == 1 && helper.getBlockState(MOUND).getValue(NestMoundBlock.EGGS), "the egg goes in");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(MOUND, player);
        helper.assertTrue(mound.eggCount() == 0 && player.getInventory().countItem(Alligators.ALLIGATOR_EGG.get()) >= 1,
                "sneaking with an empty hand takes it back out");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH, skyAccess = true)
    public static void aWarmMoundsEggsHatchBullsOrCows(GameTestHelper helper) {
        dirt(helper);
        NestMoundBlockEntity hot = mound(helper, MOUND);
        NestMoundBlockEntity cool = mound(helper, MOUND.east(4));
        if (!hot.warmth().develops()) {
            helper.succeed(); // too cold here for any mound
            return;
        }
        int time = Config.NEST_MOUND_HATCH_TIME.get();
        hot.addEggs(3);
        hot.setEggs(0, time * 3);
        cool.addEggs(2);
        cool.setEggs(0, -time * 3);
        helper.assertTrue(hot.work(time / 2).isEmpty(), "eggs don't hatch before their time");
        List<AlligatorEntity> bulls = hot.work(time);
        List<AlligatorEntity> cows = cool.work(time + 1);
        helper.assertTrue(bulls.size() == 3 && cows.size() == 2, "all the eggs hatch, " + bulls.size() + " and " + cows.size());
        helper.assertTrue(bulls.stream().allMatch(gator -> gator.isBaby() && gator.isMale()), "the hot mound's hatchlings are bulls");
        helper.assertTrue(cows.stream().allMatch(gator -> gator.isBaby() && !gator.isMale()), "the cool mound's are cows");
        helper.assertTrue(bulls.getFirst().getAge() <= AlligatorEntity.HATCHLING_AGE + time,
                "and they take twice as long as other animals to grow, " + bulls.getFirst().getAge());
        helper.assertFalse(helper.getBlockState(MOUND).getValue(NestMoundBlock.EGGS), "an empty mound shows no eggs");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void breakingAMoundLeavesItsEggs(GameTestHelper helper) {
        dirt(helper);
        NestMoundBlockEntity mound = mound(helper, MOUND);
        helper.assertTrue(mound.addEggs(NestMoundBlockEntity.MAX_EGGS + 3) == NestMoundBlockEntity.MAX_EGGS, "a mound holds eight eggs");
        helper.destroyBlock(MOUND);
        helper.succeedWhen(() -> {
            helper.assertTrue(loose(helper, Alligators.ALLIGATOR_EGG.get()) == NestMoundBlockEntity.MAX_EGGS, "its eggs are left");
            cleanUp(helper);
        });
    }

    // --- Mating, laying and guarding

    @GameTest(template = YARD, batch = BATCH)
    public static void aMatedCowLaysInTheNearestMound(GameTestHelper helper) {
        dirt(helper);
        AlligatorEntity bull = alligator(helper, MIDDLE, true);
        AlligatorEntity cow = alligator(helper, MIDDLE.east(), false);
        AlligatorEntity otherBull = alligator(helper, MIDDLE.west(), true);
        helper.assertFalse(bull.canMate(otherBull), "two bulls don't mate");
        bull.spawnChildFromBreeding(helper.getLevel(), cow);
        helper.assertTrue(cow.isGravid() && !bull.isGravid(), "mating leaves the cow heavy with eggs");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(AlligatorEntity.class, helper.getBounds().inflate(1, 3, 1),
                AlligatorEntity::isBaby).isEmpty(), "and no hatchling straight away");
        NestMoundBlockEntity mound = mound(helper, MOUND);
        helper.runAfterDelay(1, () -> {
            ServerLevel level = helper.getLevel();
            helper.assertTrue(Alligators.moundWithRoom(level, cow.blockPosition(), AlligatorEntity.NEST_RANGE) == mound,
                    "she finds the mound nearby");
            int laid = cow.layEggsIn(mound);
            helper.assertTrue(laid >= 3 && laid <= 5 && mound.eggCount() == laid, "she lays three to five eggs in it, " + laid);
            helper.assertFalse(cow.isGravid(), "and isn't carrying them any more");
            helper.assertTrue(cow.guardedMound() == mound && bull.guardedMound() == null, "she guards it; he doesn't");

            Player near = helper.makeMockPlayer(GameType.SURVIVAL);
            near.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MOUND.east(2))));
            Player far = helper.makeMockPlayer(GameType.SURVIVAL);
            far.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(MOUND.east(8))));
            if (Config.ALLIGATORS_GUARD_NESTS.get()) {
                helper.assertTrue(cow.threatToNest(List.of(far, near)) == near, "she goes for whoever comes near her mound");
                helper.assertTrue(cow.threatToNest(List.of(far)) == null, "but not someone keeping away");
            }
            while (mound.eggCount() > 0) {
                mound.takeEgg();
            }
            helper.assertTrue(cow.guardedMound() == null && cow.threatToNest(List.of(near)) == null, "an empty mound isn't guarded");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void withNoMoundSheHeapsHerOwn(GameTestHelper helper) {
        dirt(helper);
        AlligatorEntity cow = alligator(helper, MIDDLE, false);
        cow.setGravid(true);
        helper.runAfterDelay(2, () -> {
            BlockPos heaped = cow.heapMound();
            helper.assertTrue(heaped != null, "she heaps up a mound on the dirt beside her");
            ServerLevel level = helper.getLevel();
            helper.assertTrue(level.getBlockState(heaped).is(Alligators.NEST_MOUND.get())
                    && level.getBlockEntity(heaped) instanceof NestMoundBlockEntity mound && mound.eggCount() >= 3 && mound.rot() > 0,
                    "a fresh mound with her eggs in it");
            helper.assertFalse(cow.isGravid(), "and she's laid them");
            cow.setGravid(true);
            cow.layOnTheGround();
            helper.assertTrue(loose(helper, Alligators.ALLIGATOR_EGG.get()) >= 3 && !cow.isGravid(),
                    "at the last she lays on the ground");
            cleanUp(helper);
            helper.succeed();
        });
    }

    // --- Care

    @GameTest(template = YARD, batch = BATCH)
    public static void aBaskInTheSunCheersAnAlligatorUp(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get()) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        AlligatorEntity gator = alligator(helper, MIDDLE, true);
        helper.assertTrue(AnimalCare.isCaredFor(gator), "alligators are cared for");
        float before = AnimalCare.moodTarget(level, gator);
        gator.setLastBask(level.getGameTime());
        helper.assertTrue(gator.baskedToday() && hasReason(gator, "care.reikosfarming.reason.alligator_basked"), "it basked today");
        helper.assertTrue(AnimalCare.moodTarget(level, gator) > before, "and it's happier for it");
        gator.startBasking(40);
        helper.assertTrue(gator.isBasking(), "it lies out basking");
        gator.hurt(level.damageSources().generic(), 1.0F);
        helper.assertFalse(gator.isBasking(), "until something hurts it");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Alligator leather

    @GameTest(template = YARD, batch = BATCH)
    public static void anAlligatorHideTansIntoTwoLeather(GameTestHelper helper) {
        ItemStack raw = new ItemStack(Alligators.RAW_ALLIGATOR_HIDE.get());
        helper.assertTrue(TanningVatBlockEntity.isHide(raw), "a Raw Alligator Hide goes in the Tanning Vat");
        helper.assertTrue(VatLiquor.TAN.result(raw) == Alligators.TANNED_ALLIGATOR_HIDE.get(), "and tans straight in tan liquor");
        helper.assertTrue(VatLiquor.LIME.result(raw) == null, "lime water does nothing to it");

        helper.setBlock(MIDDLE, Tanning.TANNING_RACK.get());
        TanningRackBlockEntity rack = (TanningRackBlockEntity) helper.getBlockEntity(MIDDLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Alligators.TANNED_ALLIGATOR_HIDE.get()));
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(rack.hide() == RackHide.TANNED_ALLIGATOR, "a Tanned Alligator Hide laces into the rack to dry");
        helper.assertTrue(rack.dry(TanningRackBlockEntity.dryingTime()) && rack.hide() == RackHide.ALLIGATOR_LEATHER,
                "and dries into alligator leather");
        ItemStack leather = TanningRackBlockEntity.itemHandler(rack, Direction.DOWN).extractItem(0, 64, false);
        helper.assertTrue(leather.is(Alligators.ALLIGATOR_LEATHER.get()) && leather.getCount() == 2,
                "two Alligator Leather come off it, took " + leather);
        helper.assertTrue(leather.is(Tags.Items.LEATHERS), "and it's leather");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void alligatorBootsAreQuickInTheWater(GameTestHelper helper) {
        // What the boots give worn on the feet (a mock player isn't ticked, so it never puts on their modifiers itself).
        ItemStack boots = new ItemStack(Alligators.ALLIGATOR_LEATHER_BOOTS.get());
        double[] swim = {0.0};
        double[] armor = {0.0};
        boots.forEachModifier(EquipmentSlot.FEET, (attribute, modifier) -> {
            if (attribute.is(Attributes.WATER_MOVEMENT_EFFICIENCY)) {
                swim[0] += modifier.amount();
            }
            if (attribute.is(Attributes.ARMOR)) {
                armor[0] += modifier.amount();
            }
        });
        helper.assertTrue(swim[0] > 0.0, "the boots speed you through water, " + swim[0]);
        helper.assertTrue(armor[0] >= 2.0, "and protect like iron boots, " + armor[0]);
        helper.assertTrue(boots.is(net.minecraft.tags.ItemTags.FOOT_ARMOR), "they're boots for every boot enchantment");
        helper.succeed();
    }

    // --- Where they live, and their goods

    @GameTest(template = YARD, batch = BATCH)
    public static void alligatorsLiveInWarmSwamps(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var type = Alligators.ENTITY.get();
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.SWAMP), type), "alligators should live in swamps");
        helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(Biomes.MANGROVE_SWAMP), type), "and mangrove swamps");
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.PLAINS), type), "but not on the plains");

        AlligatorEntity gator = alligator(helper, MIDDLE, false);
        gator.setVariant(AlligatorEntity.Variant.ALBINO);
        gator.setGravid(true);
        var tag = new net.minecraft.nbt.CompoundTag();
        gator.saveWithoutId(tag);
        AlligatorEntity copy = Alligators.ENTITY.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.getVariant() == AlligatorEntity.Variant.ALBINO && !copy.isMale() && copy.isGravid(),
                "an alligator keeps its look, sex and eggs through a save");
        helper.assertTrue(gator.isFood(new ItemStack(Items.COD)) && gator.isFood(new ItemStack(Items.CHICKEN))
                && !gator.isFood(new ItemStack(Items.WHEAT)), "alligators breed on fish and meat, not grain");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void alligatorGoodsGoWhereTheyShould(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RatiteTests.assertCooks(helper, Alligators.RAW_ALLIGATOR.get(), Alligators.ALLIGATOR_STEAK.get());
        SingleRecipeInput raw = new SingleRecipeInput(new ItemStack(Alligators.RAW_ALLIGATOR.get()));
        var fried = level.getRecipeManager().byKey(ReikosFarming.id("frying/gator_bites"));
        helper.assertTrue(fried.isPresent() && fried.get().value() instanceof FryingRecipe frying && frying.matches(raw, level)
                && frying.getResultItem(level.registryAccess()).is(Alligators.GATOR_BITES.get()), "raw alligator fries into Gator Bites");
        helper.assertTrue(new ItemStack(Alligators.RAW_ALLIGATOR.get()).is(RatiteTests.itemTag("c", "rawmeats")), "it's raw meat");
        for (String id : List.of("nest_mound", "alligator_leather_boots", "alligator_steak_from_smoking")) {
            helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        // A grown alligator leaves meat and its hide.
        AlligatorEntity gator = alligator(helper, MIDDLE, true);
        gator.kill();
        helper.succeedWhen(() -> {
            helper.assertTrue(loose(helper, Alligators.RAW_ALLIGATOR_HIDE.get()) >= 1, "a grown alligator leaves its hide");
            helper.assertTrue(loose(helper, Alligators.RAW_ALLIGATOR.get()) + loose(helper, Alligators.ALLIGATOR_STEAK.get()) >= 1,
                    "and its meat");
            cleanUp(helper);
        });
    }

    // --- Helpers

    private static int loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2, 4, 2), drop -> drop.getItem().is(item))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    /** Removes the test's alligators and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(4);
        helper.getLevel().getEntitiesOfClass(AlligatorEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
