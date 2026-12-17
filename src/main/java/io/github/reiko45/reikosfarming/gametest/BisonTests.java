package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.bison.BisonEntity;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for bison: shearing their winter wool, the coat growing back fast in the cold and not at all in the heat (where
 * it's moulted), Bison Yarn and the hard-wearing knitwear, the Bison Robe, two Raw Hides from a bison, the meat and its
 * dishes, standing their ground as a herd, and keeping all that through a save.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BisonTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);

    private BisonTests() {
    }

    private static BisonEntity bison(GameTestHelper helper, BlockPos pos, BisonEntity.Variant variant) {
        BisonEntity bison = helper.spawnWithNoFreeWill(Bison.ENTITY.get(), pos);
        bison.setVariant(variant);
        return bison;
    }

    // ---- wool

    @GameTest(template = "empty")
    public static void shearingABisonCombsOutItsWinterWool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BisonEntity brown = bison(helper, ANIMAL, BisonEntity.Variant.BROWN);
        helper.assertTrue(brown.readyForShearing(), "a grown bison in its winter coat can be shorn");
        List<ItemStack> wool = brown.onSheared(null, new ItemStack(Items.SHEARS), level, brown.blockPosition());
        int count = wool.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(wool.stream().allMatch(stack -> stack.is(Bison.BISON_WOOL.get()) && Dyeing.colorOf(stack) == null)
                && count >= BisonEntity.MIN_WOOL && count <= BisonEntity.MIN_WOOL + BisonEntity.EXTRA_WOOL,
                "a brown bison gives two to four natural Bison Wool, got " + wool);
        helper.assertTrue(brown.isShorn() && !brown.readyForShearing() && brown.ticksUntilWool() == Bison.woolRegrowTime(),
                "and is shorn until its coat grows back");
        helper.assertTrue(brown.onSheared(null, new ItemStack(Items.SHEARS), level, brown.blockPosition()).isEmpty(),
                "a shorn bison has no more to give");

        BisonEntity white = bison(helper, new BlockPos(0, 1, 0), BisonEntity.Variant.WHITE);
        List<ItemStack> whiteWool = white.onSheared(null, new ItemStack(Items.SHEARS), level, white.blockPosition());
        helper.assertTrue(!whiteWool.isEmpty() && Dyeing.colorOf(whiteWool.get(0)) == DyeColor.WHITE,
                "a white bison's wool comes out white, got " + whiteWool);
        BisonEntity calf = bison(helper, new BlockPos(4, 1, 4), BisonEntity.Variant.BROWN);
        calf.setAge(-24000);
        helper.assertFalse(calf.readyForShearing(), "a calf has no winter coat to shear yet");

        // Shears on a shorn bison say when its coat is back, and shear nothing.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(brown, InteractionHand.MAIN_HAND);
        helper.assertTrue(brown.isShorn() && player.getMainHandItem().getDamageValue() == 0, "shears do nothing to a shorn bison");
        helper.assertTrue(Bison.ENTITY.get().is(Shearing.SHEARS), "the Shearing Station shears bison too");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void itsCoatGrowsBackFasterInTheColdAndNotAtAllInTheHeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BisonEntity bison = bison(helper, ANIMAL, BisonEntity.Variant.BROWN);
        bison.onSheared(null, new ItemStack(Items.SHEARS), level, bison.blockPosition());
        for (int i = 0; i < 100; i++) {
            bison.growCoat(Yaks.Climate.HOT);
        }
        helper.assertTrue(bison.isShorn() && bison.woolGrowth() == 0, "a shorn bison grows no coat where it's hot");
        bison.growCoat(Yaks.Climate.MILD);
        int mild = bison.woolGrowth();
        bison.growCoat(Yaks.Climate.COLD);
        int cold = bison.woolGrowth() - mild;
        helper.assertTrue(mild > 0 && cold == mild * 2, "its coat grows twice as fast in the cold, grew " + mild + " then " + cold);
        int seconds = 0;
        while (bison.isShorn() && seconds < 100000) {
            bison.growCoat(Yaks.Climate.COLD);
            seconds++;
        }
        helper.assertTrue(!bison.isShorn() && seconds * 20 <= Bison.woolRegrowTime() / 2 + 40,
                "in the cold its coat is back in half the time, took " + seconds + " seconds");

        // Somewhere hot, a bison in its full coat moults it: tufts of wool fall where it stands.
        ItemStack moulted = bison.moult();
        helper.assertTrue(moulted.is(Bison.BISON_WOOL.get()) && moulted.getCount() >= 1 && bison.isShorn(),
                "a moulting bison sheds its coat as wool, got " + moulted);
        BisonEntity other = bison(helper, new BlockPos(0, 1, 0), BisonEntity.Variant.BROWN);
        ItemStack shed = ItemStack.EMPTY;
        for (int i = 0; i < 20000 && shed.isEmpty(); i++) {
            shed = other.growCoat(Yaks.Climate.HOT);
        }
        helper.assertTrue(!shed.isEmpty() && other.isShorn(), "left in the heat, a bison moults its winter coat by itself");
        helper.assertTrue(other.growCoat(Yaks.Climate.MILD).isEmpty(), "a shorn bison has nothing to moult");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void bisonWoolSpinsIntoHardWearingYarnAndMakesARobe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack wool = new ItemStack(Bison.BISON_WOOL.get(), 2);
        var spun = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), new SingleRecipeInput(wool), level);
        helper.assertTrue(spun.isPresent(), "Bison Wool spins on the Spinning Wheel");
        ItemStack yarn = spun.get().value().assemble(new SingleRecipeInput(wool), level.registryAccess());
        helper.assertTrue(yarn.is(Knitting.BISON_YARN.get()) && yarn.getCount() == 2 && yarn.is(Knitting.YARN),
                "two Bison Wool spin into two Bison Yarn, got " + yarn);
        helper.assertTrue(YarnKind.of(yarn) == YarnKind.BISON, "it's bison yarn");

        // A bison sweater: warm like a yak one (2 + 2), and it lasts twice as long as a wool one.
        ItemStack b = new ItemStack(Knitting.BISON_YARN.get());
        ItemStack w = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack bisonSweater = craft(helper, Arrays.asList(b, n, b, b, b, b, b, b, b));
        ItemStack woolSweater = craft(helper, Arrays.asList(w, n, w, w, w, w, w, w, w));
        helper.assertTrue(bisonSweater.is(Knitting.SWEATER.get()) && bisonSweater.get(Knitting.KNIT_YARN.get()) == YarnKind.BISON,
                "bison yarn knits a bison sweater, got " + bisonSweater);
        helper.assertTrue(ColdWeather.warmthOf(bisonSweater) == 4, "a bison sweater has warmth 4, not " + ColdWeather.warmthOf(bisonSweater));
        helper.assertTrue(bisonSweater.getMaxDamage() == woolSweater.getMaxDamage() * 2,
                "a bison sweater lasts twice as long: " + bisonSweater.getMaxDamage() + " against " + woolSweater.getMaxDamage());

        // Four wool make a block of brown wool (or the colour they were dyed); two weave a Woolen Cloth.
        ItemStack brown = craft(helper, new ArrayList<>(Collections.nCopies(4, new ItemStack(Bison.BISON_WOOL.get()))));
        helper.assertTrue(brown.is(Items.BROWN_WOOL), "four natural Bison Wool make brown wool, got " + brown);
        ItemStack red = craft(helper, new ArrayList<>(Collections.nCopies(4, Dyeing.dyed(new ItemStack(Bison.BISON_WOOL.get()), DyeColor.RED))));
        helper.assertTrue(red.is(Items.RED_WOOL), "four red Bison Wool make red wool, got " + red);
        var woven = level.getRecipeManager().getRecipeFor(Textiles.WEAVING_TYPE.get(), new SingleRecipeInput(wool), level);
        helper.assertTrue(woven.isPresent() && woven.get().value().assemble(new SingleRecipeInput(wool), level.registryAccess())
                .is(Textiles.WOOLEN_CLOTH.get()), "Bison Wool weaves into Woolen Cloth");

        // The Bison Robe: two tanned pelts and three Bison Wool; as warm as anything, and powder snow can't freeze you in it.
        ItemStack bw = new ItemStack(Bison.BISON_WOOL.get());
        ItemStack pelt = new ItemStack(Tanning.TANNED_PELT.get());
        ItemStack robe = craft(helper, Arrays.asList(bw, ItemStack.EMPTY, bw, pelt, bw, pelt));
        helper.assertTrue(robe.is(Bison.BISON_ROBE.get()), "two pelts and three Bison Wool make a Bison Robe, got " + robe);
        helper.assertTrue(ColdWeather.warmthOf(robe) == 4 && robe.is(ItemTags.FREEZE_IMMUNE_WEARABLES) && robe.is(ItemTags.CHEST_ARMOR),
                "the robe is warm chest armour that keeps powder snow off");
        helper.succeed();
    }

    // ---- hides and meat

    @GameTest(template = "empty")
    public static void aBisonGivesTwoRawHidesAndPlentyOfMeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!Config.RAW_HIDES.get() || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            helper.succeed(); // raw hides (or mob loot) are off in this world
            return;
        }
        BisonEntity bison = bison(helper, ANIMAL, BisonEntity.Variant.BROWN);
        bison.kill();
        AABB around = new AABB(helper.absolutePos(ANIMAL)).inflate(3);
        helper.assertTrue(count(helper, around, Tanning.RAW_HIDE.get()) == Bison.HIDES, "a grown bison leaves two Raw Hides, left "
                + count(helper, around, Tanning.RAW_HIDE.get()));
        helper.assertTrue(count(helper, around, Items.LEATHER) == 0, "and no leather");
        int meat = count(helper, around, Bison.RAW_BISON.get());
        helper.assertTrue(meat >= 2, "and at least two Raw Bison, left " + meat);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void bisonMeatCooksDriesAndCutsLikeBeef(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SingleRecipeInput raw = new SingleRecipeInput(new ItemStack(Bison.RAW_BISON.get()));
        var cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, raw, level);
        helper.assertTrue(cooked.isPresent() && cooked.get().value().assemble(raw, level.registryAccess()).is(Bison.BISON_STEAK.get()),
                "raw bison cooks into Bison Steak");
        var dried = level.getRecipeManager().getRecipeFor(Drying.DRYING_TYPE.get(), raw, level);
        helper.assertTrue(dried.isPresent() && dried.get().value().assemble(raw, level.registryAccess()).is(Bison.BISON_JERKY.get()),
                "raw bison dries into Bison Jerky on a Drying Rack");
        var cut = level.getRecipeManager().getRecipeFor(Butchery.BUTCHERING_TYPE.get(), raw, level);
        helper.assertTrue(cut.isPresent() && cut.get().value().cuts().stream().anyMatch(c -> c.item().is(Butchery.RAW_RIBEYE.get())),
                "raw bison cuts on the Butchery Block into a ribeye and more");

        ItemStack steak = new ItemStack(Bison.BISON_STEAK.get());
        ItemStack burger = craft(helper, Arrays.asList(new ItemStack(Items.BREAD), steak));
        helper.assertTrue(burger.is(Bison.BISON_BURGER.get()), "bread and a Bison Steak make a Bison Burger, got " + burger);
        ItemStack chili = craft(helper, Arrays.asList(steak, new ItemStack(HotPeppers.JALAPENO.pepper().get()),
                new ItemStack(Items.CARROT), new ItemStack(Items.BOWL)));
        helper.assertTrue(chili.is(Bison.BISON_CHILI.get()), "a steak, a hot pepper, a vegetable and a bowl make Bison Chili, got " + chili);
        helper.assertTrue(chili.is(Knitting.WARMING_FOODS), "a bowl of chili warms you through in the cold");
        helper.succeed();
    }

    // ---- standing their ground

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aHurtBisonChargesAndTheHerdJoinsIn(GameTestHelper helper) {
        BisonEntity bull = helper.spawn(Bison.ENTITY.get(), new BlockPos(1, 1, 1));
        BisonEntity cow = helper.spawn(Bison.ENTITY.get(), new BlockPos(3, 1, 1));
        BisonEntity calf = helper.spawn(Bison.ENTITY.get(), new BlockPos(1, 1, 3));
        calf.setAge(-24000);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        helper.assertTrue(bull.charges() && !calf.charges(), "grown bison stand their ground, calves don't");
        boolean before = Config.BISON_CHARGE.get();
        try {
            Config.BISON_CHARGE.set(false);
            helper.assertFalse(bull.charges(), "with bisonCharge off they run like cows");
        } finally {
            Config.BISON_CHARGE.set(before);
        }
        if (!before) {
            cleanUp(helper);
            return;
        }
        // Hurt a little after they're spawned (a hurt in a mob's first tick has the same timestamp its goals start from).
        helper.runAfterDelay(10, () -> bull.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F));
        helper.succeedWhen(() -> {
            helper.assertTrue(bull.getTarget() == golem, "the hurt bison turns on whoever hurt it");
            helper.assertTrue(cow.getTarget() == golem, "and the herd round it joins in");
            helper.assertTrue(calf.getTarget() == null, "but not a calf");
            helper.getLevel().getEntitiesOfClass(IronGolem.class, helper.getBounds()).forEach(IronGolem::discard);
            helper.getLevel().getEntitiesOfClass(Animal.class, helper.getBounds()).forEach(Animal::discard);
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
        });
    }

    // ---- saving, breeding, food

    @GameTest(template = "empty")
    public static void aBisonKeepsItsCoatThroughASaveAndWhiteCalvesComeFromWhiteBison(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BisonEntity bison = bison(helper, ANIMAL, BisonEntity.Variant.WHITE);
        bison.onSheared(null, new ItemStack(Items.SHEARS), level, bison.blockPosition());
        bison.growCoat(Yaks.Climate.MILD);
        int wait = bison.ticksUntilWool();
        CompoundTag saved = bison.saveWithoutId(new CompoundTag());
        BisonEntity loaded = Bison.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "a bison can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getVariant() == BisonEntity.Variant.WHITE && loaded.isShorn() && loaded.ticksUntilWool() == wait,
                "the coat's colour, the shearing and how far it's grown back are kept");

        BisonEntity white = bison(helper, new BlockPos(0, 1, 0), BisonEntity.Variant.WHITE);
        BisonEntity otherWhite = bison(helper, new BlockPos(4, 1, 0), BisonEntity.Variant.WHITE);
        BisonEntity brown = bison(helper, new BlockPos(4, 1, 4), BisonEntity.Variant.BROWN);
        for (int i = 0; i < 8; i++) {
            BisonEntity calf = white.getBreedOffspring(level, brown);
            helper.assertTrue(calf != null && calf.getVariant() == BisonEntity.Variant.BROWN, "a white and a brown bison have brown calves");
        }
        int whiteCalves = 0;
        for (int i = 0; i < 64; i++) {
            BisonEntity calf = white.getBreedOffspring(level, otherWhite);
            whiteCalves += calf != null && calf.getVariant() == BisonEntity.Variant.WHITE ? 1 : 0;
        }
        helper.assertTrue(whiteCalves > 0 && whiteCalves < 64, "two white bison have white calves half the time, " + whiteCalves + " of 64");
        helper.assertTrue(brown.isFood(new ItemStack(Items.WHEAT)) && !brown.isFood(new ItemStack(Items.CARROT)), "bison eat wheat");
        helper.assertFalse(brown.canFreeze(), "a bison's thick coat keeps out powder snow");
        cleanUp(helper);
    }

    // --- Helpers

    static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    private static int count(GameTestHelper helper, AABB around, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, entity -> entity.getItem().is(item)).stream()
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
