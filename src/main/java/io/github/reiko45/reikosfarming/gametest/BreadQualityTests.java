package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlock;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.sourdough.SourdoughStarterBlockEntity;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for bread quality: proofing, ingredients and oven heat, lighting the oven to heat it, and strong starters' levain. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BreadQualityTests {
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);
    private static final BlockPos STARTER = new BlockPos(2, 2, 2);

    private BreadQualityTests() {
    }

    private static ItemStack proofed(Item item, int count, Proof proof) {
        ItemStack stack = new ItemStack(item, count);
        stack.set(Proofing.PROOF.get(), proof);
        return stack;
    }

    private static Quality judge(float heat, ItemStack... ingredients) {
        return BreadQuality.judge(List.of(ingredients), heat).quality();
    }

    @GameTest(template = "empty")
    public static void proofingIngredientsAndHeatAddUp(GameTestHelper helper) {
        Item dough = BakeryOvenTests.dough();
        Item flour = MillTests.flour();
        helper.assertTrue(judge(0.0F, new ItemStack(dough)) == null, "plain dough in a cold oven bakes plain bread");
        helper.assertTrue(judge(0.0F, proofed(dough, 1, Proof.PROOFED)) == Quality.BRONZE, "proofed dough bakes bronze");
        helper.assertTrue(judge(0.5F, new ItemStack(dough)) == Quality.BRONZE, "so does plain dough in a hot oven");
        helper.assertTrue(judge(0.6F, proofed(dough, 1, Proof.WARM)) == Quality.SILVER, "proofed in warmth, in a hot oven: silver");
        helper.assertTrue(judge(1.0F, proofed(dough, 1, Proof.WARM)) == Quality.GOLD, "proofed in warmth, in a roaring oven: gold");
        helper.assertTrue(judge(1.0F, proofed(dough, 1, Proof.PROOFED)) == Quality.SILVER, "proofed, in a roaring oven: silver");
        helper.assertTrue(judge(0.5F, proofed(dough, 1, Proof.OVER)) == null, "over-proofed dough loses what the heat gave");
        helper.assertTrue(BreadQuality.Heat.of(0.3F) == BreadQuality.Heat.WARM && BreadQuality.Heat.of(0.9F) == BreadQuality.Heat.ROARING,
                "a third hot is warm, nine tenths roaring");

        // Sourdough: levain from a strong starter counts; flour doesn't, either way.
        ItemStack goldLevain = CropQuality.withQuality(new ItemStack(Sourdough.LEVAIN.get()), Quality.GOLD);
        ItemStack bronzeLevain = CropQuality.withQuality(new ItemStack(Sourdough.LEVAIN.get()), Quality.BRONZE);
        helper.assertTrue(judge(0.0F, goldLevain, new ItemStack(flour, 2)) == Quality.SILVER, "gold levain alone bakes silver");
        helper.assertTrue(judge(0.5F, goldLevain, new ItemStack(flour, 2)) == Quality.GOLD, "and gold in a hot oven");
        helper.assertTrue(judge(0.0F, bronzeLevain, new ItemStack(flour, 2)) == Quality.BRONZE, "bronze levain bakes bronze");
        ItemStack plainCheese = new ItemStack(Dairy.AGED_CHEESE.get());
        BreadQuality.Judgement cheese = BreadQuality.judge(List.of(goldLevain, new ItemStack(flour, 2), plainCheese), 0.0F);
        helper.assertTrue(cheese.ingredients() == 2, "gold levain and a plain cheese average out at 1.5, rounded up to 2: "
                + cheese.ingredients());

        // Cakes aren't bread.
        BreadQuality.Judgement cake = BreadQuality.judge(List.of(new ItemStack(BakeryOvenTests.batter(), 2), new ItemStack(Items.SUGAR)), 1.0F);
        helper.assertTrue(!cake.bread() && cake.quality() == null, "a cake from batter comes out plain, however hot the oven");
        helper.succeed();
    }

    private static BakeryOvenBlockEntity oven(GameTestHelper helper) {
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        return helper.getBlockEntity(OVEN);
    }

    private static Quality qualityOnShelves(BakeryOvenBlockEntity oven, Item item) {
        for (int slot = BakeryOvenBlockEntity.FIRST_OUTPUT; slot < BakeryOvenBlockEntity.SLOTS; slot++) {
            ItemStack stack = oven.getItems().getStackInSlot(slot);
            if (stack.is(item)) {
                return CropQuality.get(stack);
            }
        }
        return null;
    }

    @GameTest(template = "empty")
    public static void aHotOvenBakesGoldBreadFromWarmProofedDough(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        oven.setHeat(BakeryOvenBlockEntity.maxHeat());
        items.insertItem(0, proofed(BakeryOvenTests.dough(), 8, Proof.WARM), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL), false);
        oven.tick();
        ItemStack baking = oven.bakingResult();
        helper.assertTrue(baking.is(Items.BREAD) && baking.getCount() == 8 && CropQuality.get(baking) == Quality.GOLD,
                "eight gold loaves should be baking, is " + baking);
        for (int i = 0; i < 2000 && oven.isBaking(); i++) {
            oven.tick();
        }
        helper.assertTrue(qualityOnShelves(oven, Items.BREAD) == Quality.GOLD, "gold bread comes out");
        ItemStack loaf = oven.takeBaked().getFirst();
        helper.assertTrue(loaf.getCount() == 8 && loaf.get(DataComponents.FOOD).nutrition() > new ItemStack(Items.BREAD).get(DataComponents.FOOD).nutrition(),
                "eight of them, more filling than plain bread: " + loaf);

        // Plain dough in the same oven, still roaring hot, is bronze.
        items.insertItem(0, new ItemStack(BakeryOvenTests.dough(), 2), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL), false);
        oven.tick();
        helper.assertTrue(CropQuality.get(oven.bakingResult()) == Quality.BRONZE,
                "plain dough in a roaring oven gets the heat's two points, bronze: " + oven.bakingResult());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aColdOvenBakesPlainBreadAndHeatsAsItBakes(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        ItemStackHandler items = oven.getItems();
        items.insertItem(0, new ItemStack(BakeryOvenTests.dough(), 4), false);
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 2), false);
        oven.tick();
        helper.assertTrue(oven.isBaking() && CropQuality.get(oven.bakingResult()) == null, "a cold oven bakes plain bread");
        int before = oven.getHeat();
        for (int i = 0; i < 100; i++) {
            oven.tick();
        }
        helper.assertTrue(oven.getHeat() == before + 100, "it heats a step a tick while its coal burns: " + before + " to " + oven.getHeat());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void flintAndSteelLightsTheOvenToHeatIt(GameTestHelper helper) {
        BakeryOvenBlockEntity oven = oven(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        helper.useBlock(OVEN, player);
        helper.assertFalse(oven.isLit(), "with no fuel it won't light");
        helper.assertTrue(flint.getDamageValue() == 0, "and the flint and steel isn't worn");
        for (BlockPos beside : List.of(OVEN.north(), OVEN.south(), OVEN.east(), OVEN.west(), OVEN.above())) {
            helper.assertTrue(helper.getBlockState(beside).isAir(), "no fire is set beside it");
        }

        oven.getItems().insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 3), false);
        helper.useBlock(OVEN, player);
        helper.assertTrue(oven.isLit() && oven.isPreheating(), "with coal in, flint and steel lights it to heat up");
        helper.assertBlockProperty(OVEN, BakeryOvenBlock.LIT, true);
        helper.assertTrue(flint.getDamageValue() == 1, "lighting it wears the flint and steel");
        helper.assertTrue(oven.getItems().getStackInSlot(BakeryOvenBlockEntity.FUEL).getCount() == 2, "it burns one coal");
        for (BlockPos beside : List.of(OVEN.north(), OVEN.south(), OVEN.east(), OVEN.west(), OVEN.above())) {
            helper.assertTrue(helper.getBlockState(beside).isAir(), "no fire is set beside it");
        }

        int max = BakeryOvenBlockEntity.maxHeat();
        for (int i = 0; i < max; i++) {
            oven.tick();
        }
        helper.assertTrue(oven.getHeat() == max && !oven.isPreheating(), "it burns until it's hot right through, then stops: " + oven.getHeat());
        helper.assertTrue(BreadQuality.Heat.of(oven.heatFraction()) == BreadQuality.Heat.ROARING, "roaring hot");
        // Coal burns 1600 ticks: the rest of this one burns away, then the oven cools a step every four ticks.
        for (int i = 0; i < 1600; i++) {
            oven.tick();
        }
        helper.assertTrue(!oven.isLit() && oven.getItems().getStackInSlot(BakeryOvenBlockEntity.FUEL).getCount() == 2,
                "hot through, it lets the fire go out and keeps its coal");
        int hot = oven.getHeat();
        for (int i = 0; i < 40; i++) {
            oven.tick();
        }
        helper.assertTrue(oven.getHeat() == hot - 10, "out of fire it cools slowly: " + hot + " to " + oven.getHeat());
        helper.succeed();
    }

    // --- Strong starters

    @GameTest(template = "empty")
    public static void aStrongStarterGivesBetterLevain(GameTestHelper helper) {
        helper.assertTrue(new StarterState(4000, 3, 0, false).levainQuality() == null, "a starter just woken gives plain levain");
        helper.assertTrue(new StarterState(4000, 6, 0, false).levainQuality() == Quality.BRONZE, "fed six times, bronze");
        helper.assertTrue(new StarterState(4000, 12, 0, false).levainQuality() == Quality.SILVER, "twelve, silver");
        helper.assertTrue(new StarterState(4000, 24, 0, false).levainQuality() == Quality.GOLD, "twenty-four, gold");

        StarterState strong = new StarterState(StarterState.riseTime(), 30, 0, false, 20);
        helper.assertTrue(strong.fed().vigor() == 21, "a feed on time makes it stronger");
        StarterState hungry = strong.aged(StarterState.hungryTime());
        helper.assertTrue(hungry.hungry() && hungry.fed().vigor() == 10, "fed after going hungry, it has lost half its vigor: "
                + hungry.fed().vigor());

        // Starters kept before vigor was counted are as strong as their feeds.
        CompoundTag old = new CompoundTag();
        old.putInt("feedings", 14);
        StarterState loaded = StarterState.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        helper.assertTrue(loaded.vigor() == 14 && loaded.levainQuality() == Quality.SILVER, "an old starter fed 14 times has vigor 14");

        helper.setBlock(STARTER.below(), Blocks.STONE);
        helper.setBlock(STARTER, Sourdough.STARTER.get());
        SourdoughStarterBlockEntity starter = helper.getBlockEntity(STARTER);
        starter.setState(new StarterState(StarterState.riseTime(), 24, 0, false));
        ItemStack levain = starter.scoop();
        helper.assertTrue(levain.is(Sourdough.LEVAIN.get()) && CropQuality.get(levain) == Quality.GOLD, "it gives gold levain, got " + levain);
        helper.assertTrue(CropQuality.get(starter.getItemHandler().getStackInSlot(1)) == Quality.GOLD, "and hoppers see gold levain too");
        helper.succeed();
    }

    // --- Bronze

    @GameTest(template = "empty")
    public static void bronzeFillsMoreButCountsAsPlainForDrinks(GameTestHelper helper) {
        ItemStack bread = CropQuality.withQuality(new ItemStack(Items.BREAD), Quality.BRONZE);
        int plain = new ItemStack(Items.BREAD).get(DataComponents.FOOD).nutrition();
        int bronze = bread.get(DataComponents.FOOD).nutrition();
        int silver = CropQuality.withQuality(new ItemStack(Items.BREAD), Quality.SILVER).get(DataComponents.FOOD).nutrition();
        helper.assertTrue(plain < bronze && bronze < silver, "bronze bread fills more than plain, less than silver: " + plain + ", "
                + bronze + ", " + silver);
        helper.assertTrue(CropQuality.isPlainOrQuality(bread), "crates take bronze bread");
        helper.assertTrue(DrinkQuality.level(Quality.BRONZE) == 0 && DrinkQuality.level(Quality.SILVER) == 1
                && DrinkQuality.level(Quality.GOLD) == 2, "drinks count bronze as plain, silver 1, gold 2");
        helper.assertTrue(DrinkQuality.ofLevel(1) == Quality.SILVER && DrinkQuality.ofLevel(2) == Quality.GOLD
                && DrinkQuality.ofLevel(5) == Quality.GOLD, "and back");
        helper.assertTrue(DrinkQuality.blend(List.of(bread)) == null, "a bronze loaf ferments into a plain drink");
        helper.assertTrue(DrinkQuality.raise(Quality.BRONZE) == Quality.SILVER, "a step up from bronze is silver");
        MobEffectInstance base = new MobEffectInstance(MobEffects.REGENERATION, 200, 0);
        helper.assertTrue(DrinkQuality.boosted(base, Quality.BRONZE) == base, "a bronze drink is no stronger");
        helper.assertTrue(DrinkQuality.byName("bronze") == Quality.BRONZE, "bronze is saved by name");
        helper.succeed();
    }

    // --- Stone Hearth Oven

    @GameTest(template = "empty")
    public static void hearthLoavesFromProofedDoughHaveQuality(GameTestHelper helper) {
        helper.setBlock(OVEN, Hearth.HEARTH_OVEN.get().defaultBlockState().setValue(HearthOvenBlock.FACING, Direction.NORTH));
        HearthOvenBlockEntity hearth = helper.getBlockEntity(OVEN);
        helper.assertTrue(proofed(Hearth.BOULE_DOUGH.get(), 1, Proof.WARM).is(Proofing.PROOFABLE)
                && new ItemStack(Hearth.HERB_DOUGH.get()).is(Proofing.PROOFABLE), "the hearth's doughs rise in a basket");

        // Dough proofed in warmth in a searing hearth: 2 + 2 points, gold. Plain dough: only the heat's 2, bronze.
        hearth.putOnHearth(proofed(Bakery.DOUGH.get(), 1, Proof.WARM), false);
        hearth.putOnHearth(new ItemStack(Bakery.DOUGH.get()), false);
        hearth.setHeat(HeatLevel.MAX);
        for (int i = 0; i < 600 && !hearth.isDone(1); i++) {
            hearth.tick();
        }
        ItemStack gold = hearth.spot(0);
        ItemStack bronze = hearth.spot(1);
        helper.assertTrue(gold.is(Hearth.COUNTRY_LOAF.get()) && CropQuality.get(gold) == Quality.GOLD, "a gold country loaf, got " + gold);
        helper.assertTrue(bronze.is(Hearth.COUNTRY_LOAF.get()) && CropQuality.get(bronze) == Quality.BRONZE,
                "a bronze one from plain dough, got " + bronze);

        // Just hot, not searing: proofed dough (1) and the heat (1) make bronze.
        hearth.takeBaked();
        hearth.putOnHearth(proofed(Bakery.DOUGH.get(), 1, Proof.PROOFED), false);
        hearth.setHeat(HeatLevel.HOT.min() + 150);
        for (int i = 0; i < 600 && !hearth.isDone(0); i++) {
            hearth.tick();
        }
        ItemStack hot = hearth.spot(0);
        helper.assertTrue(hearth.isDone(0) && CropQuality.get(hot) == Quality.BRONZE, "bronze from a hot hearth, got " + hot);
        helper.succeed();
    }
}
