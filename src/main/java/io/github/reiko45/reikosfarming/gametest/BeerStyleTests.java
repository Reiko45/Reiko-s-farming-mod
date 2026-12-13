package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brew;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlock;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.brewing.CaskContents;
import io.github.reiko45.reikosfarming.brewing.Wort;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the beer styles: roasted, black and wheat malts, their worts, Brewer's and Lager Yeast, and the beers they make. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeerStyleTests {
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos KETTLE = new BlockPos(2, 2, 2);
    private static final BlockPos CASK = new BlockPos(3, 2, 2);

    private BeerStyleTests() {
    }

    // --- Malts and yeast

    @GameTest(template = "empty")
    public static void maltRoastsDarkerAndWheatAndColdMakeTheirOwn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(smelt(level, new ItemStack(Brewing.MALT.get())).is(Brewing.ROASTED_MALT.get()), "Malt should roast into Roasted Malt");
        helper.assertTrue(smelt(level, new ItemStack(Brewing.ROASTED_MALT.get())).is(Brewing.BLACK_MALT.get()),
                "Roasted Malt should roast again into Black Malt");

        ItemStack wheatMalt = craft(level, List.of(new ItemStack(Brewing.MALT.get()), new ItemStack(Items.WHEAT)));
        helper.assertTrue(wheatMalt.is(Brewing.WHEAT_MALT.get()) && wheatMalt.getCount() == 2, "Malt and wheat should make 2 Wheat Malt, got "
                + wheatMalt);
        for (Item cold : List.of(Items.SNOWBALL, Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE)) {
            ItemStack lager = craft(level, List.of(new ItemStack(Brewing.BREWERS_YEAST.get()), new ItemStack(cold)));
            helper.assertTrue(lager.is(Brewing.LAGER_YEAST.get()), "Brewer's Yeast kept cold with " + cold + " should become Lager Yeast");
        }

        for (Item malt : List.of(Brewing.MALT.get(), Brewing.ROASTED_MALT.get(), Brewing.BLACK_MALT.get(), Brewing.WHEAT_MALT.get())) {
            helper.assertTrue(new ItemStack(malt).is(Brewing.BREWING_MALTS), malt + " should go in the Brew Kettle");
        }
        helper.assertTrue(Wort.ofMalt(new ItemStack(Brewing.MALT.get())) == Wort.PALE
                && Wort.ofMalt(new ItemStack(Brewing.WHEAT_MALT.get())) == Wort.WHEAT
                && Wort.ofMalt(new ItemStack(Brewing.ROASTED_MALT.get())) == Wort.DARK
                && Wort.ofMalt(new ItemStack(Brewing.BLACK_MALT.get())) == Wort.BLACK, "each malt should boil its own wort");
        helper.assertTrue(new ItemStack(Brewing.LAGER_YEAST.get()).is(Brewing.YEASTS_TAG), "yeasts are tagged");
        helper.succeed();
    }

    // --- The kettle

    @GameTest(template = "empty")
    public static void eachMaltBoilsItsOwnWort(GameTestHelper helper) {
        Map<Item, Wort> malts = Map.of(Brewing.MALT.get(), Wort.PALE, Brewing.WHEAT_MALT.get(), Wort.WHEAT,
                Brewing.ROASTED_MALT.get(), Wort.DARK, Brewing.BLACK_MALT.get(), Wort.BLACK);
        BrewKettleBlockEntity kettle = placeKettle(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Map.Entry<Item, Wort> entry : malts.entrySet()) {
            Wort wort = entry.getValue();
            brew(kettle, entry.getKey());
            helper.assertTrue(kettle.hasWort() && kettle.getWortKind() == wort, entry.getKey() + " should boil " + wort + " wort, got "
                    + kettle.getWortKind());
            helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.of(wort));
            helper.assertTrue(signal(helper, KETTLE) == 15, "comparators read 15 while any wort waits");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            helper.useBlock(KETTLE, player);
            helper.assertTrue(player.getMainHandItem().is(wort.bucket()) && Wort.ofBucket(player.getMainHandItem()) == wort,
                    "the bucket should come out full of " + wort + " wort, got " + player.getMainHandItem());
            helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.EMPTY);
            kettle.takeSpentGrain();
        }

        // One malt at a time: a different malt waits till the first is used up.
        kettle.addIngredient(new ItemStack(Brewing.MALT.get()), false);
        helper.assertTrue(kettle.addIngredient(new ItemStack(Brewing.BLACK_MALT.get()), false) == 0, "malts shouldn't mix in the kettle");

        // Dark wort runs into a cask beside it and makes a porter there.
        kettle.takeAll();
        brew(kettle, Brewing.ROASTED_MALT.get());
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.assertTrue(kettle.pourIntoCask(), "the dark wort should run into the cask");
        helper.assertTrue(cask.getBrew() == Brew.PORTER && cask.getStage() == AleCaskBlock.Stage.FERMENTING, "it should ferment into a porter");
        helper.assertBlockProperty(CASK, AleCaskBlock.BREW, Brew.PORTER);
        brew(kettle, Brewing.MALT.get());
        helper.assertFalse(kettle.pourIntoCask(), "pale wort mustn't run into a cask of porter");
        helper.assertTrue(kettle.hasWort(), "it should wait in the kettle");
        helper.succeed();
    }

    // --- The cask

    @GameTest(template = "empty")
    public static void eachWortFermentsIntoItsAleAndAges(GameTestHelper helper) {
        Map<Wort, Brew> ales = Map.of(Wort.PALE, Brew.ALE, Wort.WHEAT, Brew.WHEAT_BEER, Wort.DARK, Brew.PORTER, Wort.BLACK, Brew.STOUT);
        Map<Brew, Item[]> bottles = Map.of(
                Brew.ALE, new Item[] {Brewing.ALE.get(), Brewing.AGED_ALE.get()},
                Brew.WHEAT_BEER, new Item[] {Brewing.WHEAT_BEER.get(), Brewing.AGED_WHEAT_BEER.get()},
                Brew.PORTER, new Item[] {Brewing.PORTER.get(), Brewing.AGED_PORTER.get()},
                Brew.STOUT, new Item[] {Brewing.STOUT.get(), Brewing.AGED_STOUT.get()});
        AleCaskBlockEntity cask = placeCask(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Map.Entry<Wort, Brew> entry : ales.entrySet()) {
            Brew brew = entry.getValue();
            Item[] drinks = bottles.get(brew);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(entry.getKey().bucket()));
            helper.useBlock(CASK, player);
            helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "pouring " + entry.getKey() + " wort should give the bucket back");
            helper.assertTrue(cask.getBrew() == brew && brew.young() == drinks[0] && brew.aged() == drinks[1], "it should be " + brew
                    + ", is " + cask.getBrew());
            cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
            helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.ALE, brew + " should have fermented");
            helper.assertBlockProperty(CASK, AleCaskBlock.BREW, brew);
            helper.assertTrue(cask.drawOff().is(drinks[0]), "the first bottle should be young " + brew);
            cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
            helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.AGED, brew + " should have aged");
            for (int i = 1; i < AleCaskBlockEntity.BOTTLES_PER_BUCKET; i++) {
                helper.assertTrue(cask.drawOff().is(drinks[1]), "the rest should be aged " + brew);
            }
            helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.EMPTY, "the cask should be empty again");
            helper.assertTrue(cask.getBrewersYeast() == 1, "a bucket of " + brew + " should leave a Brewer's Yeast, left " + cask.getBrewersYeast());
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            int before = player.getInventory().countItem(Brewing.BREWERS_YEAST.get());
            helper.useBlock(CASK, player);
            helper.assertTrue(player.getInventory().countItem(Brewing.BREWERS_YEAST.get()) == before + 1 && cask.getBrewersYeast() == 0,
                    "an empty hand should skim the yeast off");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wortsDontMixAndMeadOrSakeKeepWortOut(GameTestHelper helper) {
        AleCaskBlockEntity cask = placeCask(helper);
        cask.addWort(Wort.WHEAT);
        helper.assertTrue(cask.addWort(Wort.WHEAT), "more of the same wort goes in while it ferments");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.BLACK_WORT_BUCKET.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Brewing.BLACK_WORT_BUCKET.get()), "black wort mustn't go into wheat wort");
        helper.assertTrue(cask.getBottles() == 2 * AleCaskBlockEntity.BOTTLES_PER_BUCKET, "the cask should still hold just the wheat wort");

        AleCaskBlockEntity other = placeCask(helper, CASK.north());
        other.addMead();
        helper.assertFalse(other.addWort(Wort.DARK), "no wort on top of mead");
        helper.assertTrue(other.pitch(false) == AleCaskBlockEntity.Pitch.NOT_FERMENTING, "mead isn't fermenting, it's ageing");
        AleCaskBlockEntity sake = placeCask(helper, CASK.south());
        sake.addRiceWine();
        helper.assertFalse(sake.addWort(Wort.PALE), "no wort on top of rice wine");
        helper.assertTrue(sake.pitch(true) == AleCaskBlockEntity.Pitch.NOT_WORT, "settling rice wine takes no yeast");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brewersYeastSpeedsUpAnAle(GameTestHelper helper) {
        AleCaskBlockEntity plain = placeCask(helper, CASK);
        AleCaskBlockEntity pitched = placeCask(helper, CASK.north());
        helper.assertTrue(pitched.pitch(false) == AleCaskBlockEntity.Pitch.NOT_FERMENTING, "there's no wort to pitch into yet");
        plain.addWort(Wort.DARK);
        pitched.addWort(Wort.DARK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.BREWERS_YEAST.get(), 2));
        helper.useBlock(CASK.north(), player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && pitched.isPitched(), "a Brewer's Yeast should go in");
        helper.assertTrue(pitched.getBrew() == Brew.PORTER, "Brewer's Yeast keeps it a porter");
        helper.useBlock(CASK.north(), player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "yeast goes in only once a batch");
        helper.assertTrue(pitched.pitch(true) == AleCaskBlockEntity.Pitch.ALREADY, "nor Lager Yeast after it");

        plain.ferment(200);
        pitched.ferment(200);
        double speed = Config.BREWERS_YEAST_SPEED.get();
        helper.assertTrue(Math.abs(pitched.getProgress() - speed * plain.getProgress()) < 0.01 && plain.getProgress() > 0,
                "the pitched wort should be " + speed + " times as far: " + pitched.getProgress() + " vs " + plain.getProgress());

        // Two buckets leave two yeasts; pitched or not, an ale leaves Brewer's Yeast.
        pitched.addWort(Wort.DARK);
        pitched.ferment(ticksFor(pitched, AleCaskBlockEntity.fermentTime()));
        helper.assertTrue(pitched.getStage() == AleCaskBlock.Stage.ALE && pitched.getBrewersYeast() == 2 && pitched.getLagerYeast() == 0,
                "two buckets of porter should leave two Brewer's Yeast, left " + pitched.getBrewersYeast());
        helper.assertTrue(pitched.yeastSpeed() == 1.0, "the yeast is done once the wort has turned");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lagerYeastMakesLagersThatNeedTheCold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> {
            AleCaskBlockEntity cask = placeCask(helper);
            cask.addWort(Wort.PALE);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.LAGER_YEAST.get()));
            helper.useBlock(CASK, player);
            helper.assertTrue(player.getMainHandItem().isEmpty() && cask.getBrew() == Brew.LAGER, "Lager Yeast should make the wort a lager");
            helper.assertBlockProperty(CASK, AleCaskBlock.BREW, Brew.LAGER);
            helper.assertTrue(cask.addWort(Wort.PALE), "more pale wort can join the lager");
            helper.assertTrue(cask.getBrew() == Brew.LAGER, "and it stays a lager");

            helper.assertFalse(cask.isCold(), "a cask in the plains with nothing cold by it isn't cold");
            if (Config.LAGER_NEEDS_COLD.get()) {
                helper.assertTrue(cask.tooWarm(), "a lager in the warm should wait");
                cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
                helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.FERMENTING && cask.getProgress() == 0, "it shouldn't ferment in the warm");
            }
            helper.setBlock(CASK.above(), Blocks.PACKED_ICE);
            helper.assertTrue(cask.isCold() && !cask.tooWarm(), "packed ice on the cask keeps it cold");
            helper.assertTrue(cask.yeastSpeed() == 1.0, "Lager Yeast doesn't hurry it");
            cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
            helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.ALE, "kept cold, it should turn to lager");
            helper.assertTrue(cask.getLagerYeast() == 2 && cask.getBrewersYeast() == 0, "two buckets of lager leave two Lager Yeast");
            helper.assertTrue(cask.drawOff().is(Brewing.LAGER.get()), "a bottle should fill with Lager");
            cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
            helper.assertTrue(cask.drawOff().is(Brewing.AGED_LAGER.get()), "it should age into Aged Lager");

            // Without the cold, an ageing lager waits too.
            if (Config.LAGER_NEEDS_COLD.get()) {
                AleCaskBlockEntity warm = placeCask(helper, CASK.north());
                warm.addWort(Wort.DARK);
                warm.pitch(true);
                helper.setBlock(CASK.north().above(), Blocks.SNOW_BLOCK);
                warm.ferment(ticksFor(warm, AleCaskBlockEntity.fermentTime()));
                helper.assertTrue(warm.getStage() == AleCaskBlock.Stage.ALE && warm.getBrew() == Brew.DARK_LAGER, "dark wort lagers too");
                helper.setBlock(CASK.north().above(), Blocks.AIR);
                float before = warm.getProgress();
                warm.ferment(400);
                helper.assertTrue(warm.getProgress() == before, "a lager left in the warm stops ageing");
            }
        });

        // Every lager by its wort, and none from wheat.
        helper.assertTrue(Brew.ale(Wort.PALE).lagered() == Brew.LAGER && Brew.ale(Wort.DARK).lagered() == Brew.DARK_LAGER
                && Brew.ale(Wort.BLACK).lagered() == Brew.BLACK_LAGER, "each wort has its lager");
        AleCaskBlockEntity wheat = placeCask(helper, CASK.south());
        wheat.addWort(Wort.WHEAT);
        helper.assertTrue(wheat.pitch(true) == AleCaskBlockEntity.Pitch.NO_LAGER, "there's no wheat lager");
        helper.assertTrue(wheat.getBrew() == Brew.WHEAT_BEER && !wheat.isPitched(), "the wheat wort stays a wheat beer");
        helper.assertTrue(level.getBlockState(helper.absolutePos(CASK)).is(Brewing.ALE_CASK.get()), "the cask should still stand");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrokenCaskKeepsItsBeerAndYeast(GameTestHelper helper) {
        AleCaskBlockEntity cask = placeCask(helper);
        cask.addWort(Wort.BLACK);
        cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
        cask.addWort(Wort.BLACK);
        helper.assertFalse(cask.canTakeWort(Wort.BLACK), "no wort on top of stout");
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CASK);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, cask);
        CaskContents kept = drops.get(0).get(Brewing.CASK_CONTENTS.get());
        helper.assertTrue(kept != null && kept.brew() == Brew.STOUT && kept.bottles() == 4 && kept.brewersYeast() == 1,
                "the cask should keep its stout and yeast, got " + kept);

        BlockPos ground = new BlockPos(0, 1, 0);
        helper.setBlock(ground, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack carried = drops.get(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
        BlockPos groundAbs = helper.absolutePos(ground);
        carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(groundAbs).add(0, 0.5, 0), Direction.UP, groundAbs, false)));
        BlockPos placed = ground.above();
        helper.assertBlockProperty(placed, AleCaskBlock.BREW, Brew.STOUT);
        helper.assertBlockProperty(placed, AleCaskBlock.STAGE, AleCaskBlock.Stage.ALE);
        AleCaskBlockEntity moved = helper.getBlockEntity(placed);
        helper.assertTrue(moved.getBrewersYeast() == 1 && moved.drawOff().is(Brewing.STOUT.get()), "the placed cask should still hold stout");

        // An emptied cask with yeast left in it still keeps the yeast.
        for (int i = 0; i < 3; i++) {
            moved.drawOff();
        }
        BlockPos at = helper.absolutePos(placed);
        List<ItemStack> again = Block.getDrops(level.getBlockState(at), level, at, moved);
        CaskContents yeast = again.get(0).get(Brewing.CASK_CONTENTS.get());
        helper.assertTrue(yeast != null && yeast.isDry() && yeast.brewersYeast() == 1, "an empty cask should keep its yeast, got " + yeast);

        // Casks saved before there were brews say only whether they hold mead.
        CompoundTag old = new CompoundTag();
        old.putString("stage", "ale");
        old.putInt("bottles", 3);
        old.putBoolean("mead", true);
        CaskContents oldMead = CaskContents.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
        helper.assertTrue(oldMead.brew() == Brew.MEAD && oldMead.bottles() == 3, "an old mead cask should load as mead, got " + oldMead);
        old.putBoolean("mead", false);
        helper.assertTrue(CaskContents.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().brew() == Brew.ALE, "an old ale cask loads as ale");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyBeerHasItsEffectsAndTags(GameTestHelper helper) {
        Map<Item, List<Holder<MobEffect>>> beers = Map.ofEntries(
                Map.entry(Brewing.LAGER.get(), List.of(MobEffects.MOVEMENT_SPEED)),
                Map.entry(Brewing.AGED_LAGER.get(), List.of(MobEffects.MOVEMENT_SPEED, MobEffects.FIRE_RESISTANCE)),
                Map.entry(Brewing.WHEAT_BEER.get(), List.of(MobEffects.JUMP)),
                Map.entry(Brewing.AGED_WHEAT_BEER.get(), List.of(MobEffects.JUMP, MobEffects.REGENERATION)),
                Map.entry(Brewing.PORTER.get(), List.of(MobEffects.DAMAGE_BOOST)),
                Map.entry(Brewing.AGED_PORTER.get(), List.of(MobEffects.DAMAGE_BOOST, MobEffects.DIG_SPEED)),
                Map.entry(Brewing.STOUT.get(), List.of(MobEffects.DAMAGE_RESISTANCE)),
                Map.entry(Brewing.AGED_STOUT.get(), List.of(MobEffects.DAMAGE_RESISTANCE, MobEffects.ABSORPTION)),
                Map.entry(Brewing.DARK_LAGER.get(), List.of(MobEffects.NIGHT_VISION)),
                Map.entry(Brewing.AGED_DARK_LAGER.get(), List.of(MobEffects.NIGHT_VISION, MobEffects.MOVEMENT_SPEED)),
                Map.entry(Brewing.BLACK_LAGER.get(), List.of(MobEffects.WATER_BREATHING)),
                Map.entry(Brewing.AGED_BLACK_LAGER.get(), List.of(MobEffects.WATER_BREATHING, MobEffects.NIGHT_VISION)));
        helper.assertTrue(beers.size() == Brewing.BEERS.size(), "every new beer should be checked");
        List<String> problems = new ArrayList<>();
        for (Map.Entry<Item, List<Holder<MobEffect>>> entry : beers.entrySet()) {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack beer = new ItemStack(entry.getKey());
            ItemStack left = beer.copy().finishUsingItem(helper.getLevel(), player);
            if (!left.is(Items.GLASS_BOTTLE)) {
                problems.add(entry.getKey() + " leaves " + left);
            }
            for (Holder<MobEffect> effect : entry.getValue()) {
                if (!player.hasEffect(effect)) {
                    problems.add(entry.getKey() + " should give " + effect.getRegisteredName());
                }
            }
            if (!beer.is(Brewing.ALES) || !beer.is(Brewing.BEERS_TAG) || !beer.is(drinks("beer")) || !beer.is(IceHouse.CHILLABLE_DRINKS)) {
                problems.add(entry.getKey() + " is missing a beer tag");
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.assertTrue(new ItemStack(Brewing.ALE.get()).is(drinks("ale")) && new ItemStack(Brewing.ALE.get()).is(Brewing.BEERS_TAG),
                "ale is a beer too");
        helper.assertTrue(new ItemStack(Brewing.AGED_LAGER.get()).is(drinks("lager")) && new ItemStack(Brewing.BLACK_LAGER.get()).is(drinks("lager"))
                && new ItemStack(Brewing.STOUT.get()).is(drinks("stout")) && new ItemStack(Brewing.PORTER.get()).is(drinks("porter"))
                && new ItemStack(Brewing.WHEAT_BEER.get()).is(drinks("wheat_beer")), "each style is in its c:drinks tag");
        helper.assertFalse(new ItemStack(Brewing.MEAD.get()).is(Brewing.BEERS_TAG), "mead isn't a beer");
        helper.assertFalse(new ItemStack(SakeBrewing.SAKE.get()).is(Brewing.BEERS_TAG), "nor is sake");
        helper.succeed();
    }

    // --- Helpers

    private static BrewKettleBlockEntity placeKettle(GameTestHelper helper) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(KETTLE, Brewing.BREW_KETTLE.get().defaultBlockState().setValue(BrewKettleBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(KETTLE);
    }

    /** Fills the kettle with water, {@code malt} and hops and boils a batch of wort. */
    private static void brew(BrewKettleBlockEntity kettle, Item malt) {
        kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH);
        kettle.addIngredient(new ItemStack(malt, BrewKettleBlockEntity.MALT_PER_BATCH), false);
        kettle.addIngredient(new ItemStack(Brewing.HOPS.get(), BrewKettleBlockEntity.HOPS_PER_BATCH), false);
        kettle.boil(BrewKettleBlockEntity.boilTime());
    }

    private static AleCaskBlockEntity placeCask(GameTestHelper helper) {
        return placeCask(helper, CASK);
    }

    private static AleCaskBlockEntity placeCask(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Brewing.ALE_CASK.get());
        return helper.getBlockEntity(pos);
    }

    /** Ticks that make {@code time} at the cask's speed where it stands. */
    private static int ticksFor(AleCaskBlockEntity cask, int time) {
        return (int) Math.ceil(time / (cask.speed() * cask.yeastSpeed())) + 1;
    }

    private static int signal(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        return helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos);
    }

    private static ItemStack smelt(ServerLevel level, ItemStack input) {
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level)
                .map(holder -> holder.value().getResultItem(level.registryAccess()).copy())
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack craft(ServerLevel level, List<ItemStack> items) {
        CraftingInput input = CraftingInput.of(items.size(), 1, items);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    private static net.minecraft.tags.TagKey<Item> drinks(String name) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/" + name));
    }
}
