package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.planter.HerbCropBlock;
import io.github.reiko45.reikosfarming.planter.HerbKind;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.planter.Planters;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for kitchen herbs: they grow from seeds like any crop, faster in a planter, mint creeps into the planter beside it,
 * their seeds turn up in wild grass where each grows, and what they make (Mint Tea, Pesto, Pesto Pasta, Herb Butter, Mint Julep
 * and the Mojito).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KitchenHerbTests {
    private static final BlockPos FIELD = new BlockPos(1, 1, 1);
    private static final BlockPos POTTED = new BlockPos(3, 1, 1);

    private KitchenHerbTests() {
    }

    @GameTest(template = "empty")
    public static void herbsGrowFromSeedsLikeAnyCrop(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        for (KitchenHerbs.Herb herb : KitchenHerbs.HERBS) {
            HerbKind kind = herb.kind();
            helper.setBlock(FIELD, Blocks.AIR);
            helper.setBlock(FIELD.below(), Blocks.FARMLAND);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack seeds = new ItemStack(herb.seeds().get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
            BlockPos farmland = helper.absolutePos(FIELD.below());
            seeds.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
            helper.assertBlockPresent(herb.crop().get(), FIELD);

            CropBlock crop = herb.crop().get();
            List<ItemStack> young = Block.getDrops(crop.getStateForAge(2), level, pos, null);
            helper.assertTrue(count(young, herb.herb().get()) == 0 && count(young, herb.seeds().get()) == 1,
                    "an unripe " + kind + " gives its seed back, gave " + young);
            List<ItemStack> ripe = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, pos, null);
            helper.assertTrue(count(ripe, herb.herb().get()) >= 1 && count(ripe, herb.seeds().get()) >= 1,
                    "a ripe " + kind + " gives sprigs and seeds, gave " + ripe);
            helper.assertTrue(HerbCropBlock.stage(0) == 0 && HerbCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages in four stages");
            helper.assertTrue(crop.defaultBlockState().is(net.minecraft.tags.BlockTags.CROPS), kind + " is a crop");
            helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == herb.seeds().get()),
                    "the Almanac should list " + kind);

            ItemStack sprig = new ItemStack(herb.herb().get());
            helper.assertTrue(sprig.is(kind.cropTag()) && sprig.is(kind.herbTag()) && sprig.is(KitchenHerbs.FRESH_HERBS)
                    && sprig.is(Drying.DRYABLE_HERBS) && sprig.is(Tags.Items.CROPS), kind + " should be in its tags and dry on a rack");
            ItemStack back = HotPepperTests.craft(level, List.of(sprig));
            helper.assertTrue(back.is(herb.seeds().get()), "a sprig of " + kind + " gives its seeds, gave " + back);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herbsGrowFasterInAPlanter(GameTestHelper helper) {
        if (Config.PLANTER_HERB_BONUS.get() < 1.0) {
            helper.succeed(); // the bonus is turned down in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        helper.setBlock(FIELD.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(POTTED.below(), Planters.OAK_PLANTER.get());
        CropBlock basil = KitchenHerbs.BASIL.crop().get();
        int inField = grow(helper, FIELD, basil, RandomSource.create(7));
        int inPot = grow(helper, POTTED, basil, RandomSource.create(7));
        helper.assertTrue(inPot > inField * 1.4, "basil in a planter should grow about twice as fast: " + inPot + " stages to " + inField);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeMintCreepsIntoThePlanterBeside(GameTestHelper helper) {
        if (!Config.MINT_SPREADS.get()) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        HerbCropBlock mint = KitchenHerbs.MINT.crop().get();
        helper.setBlock(FIELD.below(), Planters.OAK_PLANTER.get());
        helper.setBlock(FIELD.below().east(), Planters.OAK_PLANTER.get());
        helper.setBlock(FIELD, mint.getStateForAge(CropBlock.MAX_AGE));
        RandomSource random = RandomSource.create(3);
        for (int i = 0; i < 200 && !helper.getBlockState(FIELD.east()).is(mint); i++) {
            mint.spread(level, helper.absolutePos(FIELD), random);
        }
        helper.assertTrue(helper.getBlockState(FIELD.east()).is(mint) && helper.getBlockState(FIELD.east()).getValue(CropBlock.AGE) == 0,
                "ripe mint should creep into the empty planter next to it");
        // Not onto plain ground, though: it only spreads from planter to planter.
        helper.setBlock(FIELD.below().south(), Blocks.FARMLAND);
        for (int i = 0; i < 200; i++) {
            mint.spread(level, helper.absolutePos(FIELD), random);
        }
        helper.assertFalse(helper.getBlockState(FIELD.south()).is(mint), "mint doesn't creep onto farmland");
        // Basil doesn't spread at all.
        helper.assertTrue(mint.getStateForAge(CropBlock.MAX_AGE).isRandomlyTicking(), "ripe mint keeps ticking, to spread");
        helper.assertFalse(KitchenHerbs.BASIL.crop().get().getStateForAge(CropBlock.MAX_AGE).isRandomlyTicking(), "ripe basil just sits there");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildGrassDropsHerbSeedsWhereTheyGrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item mint = KitchenHerbs.MINT.seeds().get();
        Item basil = KitchenHerbs.BASIL.seeds().get();
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, mint, null, 400) == 0
                        && SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, basil, null, 400) == 0,
                "desert grass shouldn't drop herb seeds"));
        ColdFrameTests.withBiome(helper, Biomes.RIVER, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, mint, null, 2000);
            helper.assertTrue(found > 0 && found < 150, "2000 grass by a river should give some mint seeds, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, mint, new ItemStack(Items.SHEARS), 1000) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, basil, null, 2000) > 0, "savanna grass gives basil seeds"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herbsMakeTeaPestoButterAndCocktails(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack mint = new ItemStack(KitchenHerbs.MINT.herb().get());
        ItemStack basil = new ItemStack(KitchenHerbs.BASIL.herb().get());
        // Mint Tea: in HarvestCraft's pot with its water when Food Core is there, else with a water bucket.
        boolean foodCore = io.github.reiko45.reikosfarming.compat.HarvestCraftCompat.isLoaded(
                io.github.reiko45.reikosfarming.compat.HarvestCraftCompat.FOOD_CORE);
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id(foodCore ? "cooking/mint_tea_harvestcraft" : "cooking/mint_tea"))
                .isPresent(), "Mint Tea has its recipe");
        if (!foodCore) {
            ItemStack tea = HotPepperTests.craft(level, List.of(mint.copy(), mint.copy(), new ItemStack(Items.SUGAR),
                    new ItemStack(Items.WATER_BUCKET)));
            helper.assertTrue(tea.is(KitchenHerbs.MINT_TEA.get()) && tea.getCount() == 2, "two Mint Teas, got " + tea);
        }
        ItemStack tea = new ItemStack(KitchenHerbs.MINT_TEA.get());
        helper.assertTrue(tea.is(Drinks.HANGOVER_CURES) && tea.is(Tags.Items.DRINKS), "Mint Tea is a drink that settles a hangover");

        // Pesto: basil, oil and cheese; pasta tossed in it.
        ItemStack pesto = HotPepperTests.craft(level, List.of(basil.copy(), basil.copy(), new ItemStack(OilPressing.COOKING_OIL.get()),
                new ItemStack(Dairy.AGED_CHEESE.get())));
        helper.assertTrue(pesto.is(KitchenHerbs.PESTO.get()) && pesto.getCount() == 2, "two Pesto, got " + pesto);
        ItemStack pasta = new ItemStack(PastaMaking.PASTAS.getFirst().get());
        ItemStack pestoPasta = HotPepperTests.craft(level, List.of(pesto.copyWithCount(1), pasta, new ItemStack(Items.BOWL)));
        helper.assertTrue(pestoPasta.is(KitchenHerbs.PESTO_PASTA.get()), "Pesto Pasta, got " + pestoPasta);

        // Herb Butter: any butter but itself, and any two herbs. It's butter.
        ItemStack herbButter = HotPepperTests.craft(level, List.of(new ItemStack(Dairy.BUTTER.get()),
                new ItemStack(KitchenHerbs.PARSLEY.herb().get()), new ItemStack(KitchenHerbs.THYME.herb().get())));
        helper.assertTrue(herbButter.is(KitchenHerbs.HERB_BUTTER.get()), "Herb Butter, got " + herbButter);
        helper.assertTrue(herbButter.is(ModTags.Items.BUTTER), "Herb Butter is butter");
        helper.assertTrue(HotPepperTests.craft(level, List.of(herbButter.copy(), mint.copy(), basil.copy())).isEmpty(),
                "Herb Butter doesn't make more Herb Butter");

        // The Mint Julep always mixes; the Mojito once there's rum and citrus.
        var cocktails = level.getRecipeManager().getAllRecipesFor(Cocktails.COCKTAIL_TYPE.get()).stream()
                .map(holder -> holder.value()).toList();
        helper.assertTrue(cocktails.stream().anyMatch(recipe -> recipe.result().is(Cocktails.MINT_JULEP.get())
                        && recipe.ingredients().stream().anyMatch(ingredient -> ingredient.test(mint))),
                "the Mint Julep should mix with mint");
        helper.succeed();
    }

    // --- Helpers

    /** Ticks a fresh herb at {@code pos} 700 times, sowing it again whenever it's ripe. Returns how many stages it grew. */
    private static int grow(GameTestHelper helper, BlockPos pos, CropBlock herb, RandomSource random) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(pos);
        level.setBlockAndUpdate(at, herb.getStateForAge(0));
        int grown = 0;
        for (int i = 0; i < 700; i++) {
            BlockState state = level.getBlockState(at);
            int before = state.getValue(CropBlock.AGE);
            state.randomTick(level, at, random);
            int after = level.getBlockState(at).getValue(CropBlock.AGE);
            grown += after - before;
            if (after >= CropBlock.MAX_AGE) {
                level.setBlockAndUpdate(at, herb.getStateForAge(0));
            }
        }
        return grown;
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
