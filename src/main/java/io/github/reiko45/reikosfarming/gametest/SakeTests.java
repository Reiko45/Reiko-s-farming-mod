package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brew;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.sake.KojiTrayBlock;
import io.github.reiko45.reikosfarming.sake.KojiTrayBlockEntity;
import io.github.reiko45.reikosfarming.sake.RiceCropBlock;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for sake: rice, Steamed Rice, the Koji Tray, rice wine in the crock, and sake settling and ageing in the Ale Cask. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SakeTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos TRAY = new BlockPos(2, 1, 2);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos CASK = new BlockPos(3, 1, 2);
    private static final int LONG_ENOUGH = 20_000;

    private SakeTests() {
    }

    // --- Rice

    @GameTest(template = "empty")
    public static void riceGrowsAndHarvestCraftsTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = SakeBrewing.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's rice should replace this mod's exactly when HarvestCraft Crops is there");
        Item wild = SakeBrewing.wildRice();
        helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "riceseeditem") : SakeBrewing.RICE.get()),
                "wet grass should drop " + (replaced ? "HarvestCraft's rice seeds" : "Rice") + ", drops " + wild);
        ItemStack rice = new ItemStack(SakeBrewing.RICE.get());
        helper.assertTrue(rice.is(ModTags.Items.crop("rice")) && rice.is(SakeBrewing.STEAMING_RICE), "Rice is in c:crops/rice and steams");

        // Rice plants a crop on farmland, which grows like wheat and drops rice.
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seed = new ItemStack(SakeBrewing.RICE.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, seed);
        BlockPos farmland = helper.absolutePos(FIELD.below());
        seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
        helper.assertBlockPresent(SakeBrewing.RICE_CROP.get(), FIELD);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use one rice");
        helper.setBlock(FIELD, SakeBrewing.RICE_CROP.get().getStateForAge(CropBlock.MAX_AGE));
        BlockPos pos = helper.absolutePos(FIELD);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        int grains = drops.stream().filter(stack -> stack.is(SakeBrewing.RICE.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(grains >= 1, "a ripe rice plant should drop rice, dropped " + drops);
        helper.assertTrue(RiceCropBlock.stage(0) == 0 && RiceCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == SakeBrewing.RICE.get());
        helper.assertTrue(listed != replaced, "the Almanac should list this mod's rice " + (replaced ? "only without HarvestCraft" : ""));

        // Either rice steams.
        helper.assertTrue(smelt(level, rice).is(SakeBrewing.STEAMED_RICE.get()), "Rice should steam into Steamed Rice");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Item theirs = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "riceitem");
            helper.assertTrue(smelt(level, new ItemStack(theirs)).is(SakeBrewing.STEAMED_RICE.get()), "HarvestCraft's rice should steam too");
        }
        helper.assertTrue(new ItemStack(SakeBrewing.STEAMED_RICE.get()).getFoodProperties(player) != null, "Steamed Rice is food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wetGrassSometimesDropsRice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item wild = SakeBrewing.wildRice();
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> {
            helper.assertTrue(countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 400) == 0, "grass in the plains shouldn't drop rice");
        });
        ColdFrameTests.withBiome(helper, Biomes.SWAMP, () -> {
            int found = countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 1000);
            // About 50 times in 1000 at the default 5%.
            helper.assertTrue(found > 0 && found < 150, "1000 swamp grass should give some rice, gave " + found);
            helper.assertTrue(countDrops(level, pos, Blocks.FERN, wild, null, 400) > 0, "swamp ferns should give rice too");
            helper.assertTrue(countDrops(level, pos, Blocks.SHORT_GRASS, wild, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        helper.succeed();
    }

    // --- Koji

    @GameTest(template = "empty")
    public static void kojiStarterAndTheTrayAreMadeFromRice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(2, 1, List.of(new ItemStack(SakeBrewing.STEAMED_RICE.get()), new ItemStack(Items.BROWN_MUSHROOM)));
        ItemStack starter = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(starter.is(SakeBrewing.KOJI_STARTER.get()), "Steamed Rice and a brown mushroom should make a Koji Starter, got " + starter);
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("koji_tray")).isPresent(), "there should be a Koji Tray recipe");
        helper.assertTrue(starter.is(SakeBrewing.KOJI_STARTERS), "the starter is tagged");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void kojiGrowsThroughSteamedRiceInTheDark(GameTestHelper helper) {
        helper.setBlock(TRAY.below(), Blocks.STONE);
        helper.setBlock(TRAY, SakeBrewing.KOJI_TRAY.get());
        KojiTrayBlockEntity tray = helper.getBlockEntity(TRAY);
        helper.assertTrue(tray.grow(20) == KojiTrayBlockEntity.Grow.EMPTY, "an empty tray grows nothing");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SakeBrewing.STEAMED_RICE.get(), 4));
        helper.useBlock(TRAY, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && tray.getRice().getCount() == 4, "the steamed rice should go on the tray");
        helper.assertBlockProperty(TRAY, KojiTrayBlock.LOOK, KojiTrayBlock.Look.RICE);
        helper.assertTrue(tray.grow(20) == KojiTrayBlockEntity.Grow.NEEDS_STARTER, "rice alone grows no koji");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SakeBrewing.KOJI_STARTER.get(), 2));
        helper.useBlock(TRAY, player);
        helper.useBlock(TRAY, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && tray.getStarter().getCount() == 1, "one starter goes on a tray");
        helper.assertBlockProperty(TRAY, KojiTrayBlock.LOOK, KojiTrayBlock.Look.COVERED);
        helper.assertTrue(tray.grow(20) == KojiTrayBlockEntity.Grow.TOO_BRIGHT, "the mold won't grow under the open sky");

        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) {
                helper.setBlock(TRAY.relative(side), Blocks.STONE);
            }
        }
        int time = KojiTrayBlockEntity.growTime();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tray.isDark(), "waiting for the box to go dark"))
                .thenExecute(() -> {
                    helper.assertTrue(tray.grow(time / 2) == KojiTrayBlockEntity.Grow.GROWING, "it should be growing in the dark");
                    float before = tray.progressFraction();
                    helper.assertTrue(tray.addRice(new ItemStack(SakeBrewing.STEAMED_RICE.get(), 10), false) == 4, "only 8 fit on a tray");
                    helper.assertTrue(Math.abs(tray.progressFraction() - before / 2) < 0.001, "new rice should halve how far it has grown: "
                            + before + " -> " + tray.progressFraction());
                    helper.assertTrue(tray.grow(time) == KojiTrayBlockEntity.Grow.GROWN, "the koji should grow through");
                    helper.assertTrue(tray.isReady() && tray.getRice().is(SakeBrewing.KOJI_RICE.get()) && tray.getRice().getCount() == 8,
                            "all 8 should be Koji Rice, got " + tray.getRice());
                    helper.assertTrue(tray.getStarter().isEmpty(), "the starter is used up");
                    helper.assertBlockProperty(TRAY, KojiTrayBlock.LOOK, KojiTrayBlock.Look.KOJI);
                    BlockPos pos = helper.absolutePos(TRAY);
                    helper.assertTrue(helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos) == 15,
                            "comparators read 15 while koji waits");
                    helper.assertTrue(tray.addRice(new ItemStack(SakeBrewing.STEAMED_RICE.get()), false) == 0, "no rice on top of the koji");

                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    helper.useBlock(TRAY, player);
                    helper.assertTrue(player.getInventory().countItem(SakeBrewing.KOJI_RICE.get()) == 8, "an empty hand takes the koji");
                    helper.assertBlockProperty(TRAY, KojiTrayBlock.LOOK, KojiTrayBlock.Look.EMPTY);

                    // Hoppers fill the tray and take the koji.
                    IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
                    helper.assertTrue(items != null, "hoppers should reach the tray");
                    helper.assertTrue(items.insertItem(KojiTrayBlockEntity.RICE, new ItemStack(SakeBrewing.STEAMED_RICE.get(), 9), false)
                            .getCount() == 1, "a hopper should spread 8 rice");
                    helper.assertTrue(items.insertItem(KojiTrayBlockEntity.RICE, new ItemStack(Items.WHEAT), false).getCount() == 1,
                            "wheat isn't rice");
                    helper.assertTrue(items.insertItem(KojiTrayBlockEntity.STARTER, new ItemStack(SakeBrewing.KOJI_STARTER.get(), 3), false)
                            .getCount() == 2, "a hopper should add one starter");
                    helper.assertTrue(items.extractItem(KojiTrayBlockEntity.RICE, 64, false).isEmpty(), "steamed rice stays till it's koji");
                    tray.grow(time + 20);
                    helper.assertTrue(items.extractItem(KojiTrayBlockEntity.RICE, 64, false).is(SakeBrewing.KOJI_RICE.get()),
                            "a hopper should take the koji");
                })
                .thenSucceed();
    }

    // --- Rice wine and sake

    @GameTest(template = "empty")
    public static void steamedRiceAndKojiFermentIntoRiceWine(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(SakeBrewing.STEAMED_RICE.get(), 8), false) == 8, "steamed rice should go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.WAITING, "steamed rice needs koji, got " + crock.status());
        helper.assertTrue(crock.addSeasoning(new ItemStack(SakeBrewing.KOJI_RICE.get(), 2), false) == 2, "koji should go in as seasoning");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with koji and water it should ferment");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(SakeBrewing.RICE_WINE.get()) && crock.getContents().getCount() == 8,
                "8 steamed rice should make 8 Rice Wine, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "a batch uses one Koji Rice");
        crock.takeResults();

        // Left in the crock again, rice wine sours into rice vinegar.
        crock.addIngredient(new ItemStack(SakeBrewing.RICE_WINE.get(), 2), false);
        crock.ferment(LONG_ENOUGH);
        Item vinegar = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem")
                : Fermentation.VINEGAR.get();
        helper.assertTrue(crock.getContents().is(vinegar) && crock.getContents().getCount() == 2, "rice wine should sour into vinegar, got "
                + crock.getContents());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void riceWineSettlesIntoSakeAndAgesInTheCask(GameTestHelper helper) {
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SakeBrewing.RICE_WINE.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "pouring the rice wine should give the bottle back");
        helper.assertTrue(cask.getBrew() == Brew.SAKE && cask.getStage() == AleCaskBlock.Stage.FERMENTING && cask.getBottles() == 1,
                "the rice wine should settle in the cask");
        helper.assertBlockProperty(CASK, AleCaskBlock.BREW, Brew.SAKE);
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "settling rice wine isn't sake yet");
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(cask.addRiceWine(), "more rice wine goes in while it settles");
        }
        helper.assertFalse(cask.addWort(), "no wort on top of rice wine");
        helper.assertFalse(cask.addMead(), "nor mead");
        helper.assertTrue(cask.pitch(false) == AleCaskBlockEntity.Pitch.NOT_WORT, "rice wine takes no yeast");

        cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.ALE, "the rice wine should have settled into sake");
        helper.assertTrue(cask.getBrewersYeast() == 0 && cask.getLagerYeast() == 0, "sake leaves no yeast");
        helper.assertFalse(cask.addRiceWine(), "no fresh rice wine on top of sake");
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(SakeBrewing.SAKE.get()), "a bottle should fill with Sake");
        cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.AGED, "the sake should have aged");
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(cask.drawOff().is(SakeBrewing.AGED_SAKE.get()), "the rest should be Aged Sake");
        }
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.EMPTY && cask.getBrew() == Brew.ALE, "the last bottle empties the cask");

        // A cask of ale takes no rice wine.
        cask.addWort();
        helper.assertFalse(cask.addRiceWine(), "no rice wine on top of wort");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sakeBringsLuckAndIsntAWine(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack left = new ItemStack(SakeBrewing.SAKE.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking sake should leave the bottle, got " + left);
        helper.assertTrue(player.hasEffect(MobEffects.LUCK), "sake should bring Luck");
        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        new ItemStack(SakeBrewing.AGED_SAKE.get()).finishUsingItem(helper.getLevel(), other);
        helper.assertTrue(other.hasEffect(MobEffects.LUCK) && other.hasEffect(MobEffects.REGENERATION), "aged sake brings Luck and Regeneration");
        helper.assertTrue(other.getEffect(MobEffects.LUCK).getDuration() > player.getEffect(MobEffects.LUCK).getDuration(),
                "aged sake's Luck should last longer");
        Player third = helper.makeMockPlayer(GameType.SURVIVAL);
        new ItemStack(SakeBrewing.RICE_WINE.get()).finishUsingItem(helper.getLevel(), third);
        helper.assertTrue(third.hasEffect(MobEffects.REGENERATION), "rice wine gives a little Regeneration");

        for (Item drink : List.of(SakeBrewing.RICE_WINE.get(), SakeBrewing.SAKE.get(), SakeBrewing.AGED_SAKE.get())) {
            ItemStack stack = new ItemStack(drink);
            helper.assertTrue(stack.is(SakeBrewing.SAKES) && stack.is(IceHouse.CHILLABLE_DRINKS), drink + " should be a chillable sake");
            helper.assertFalse(stack.is(Fermentation.WINES), drink + " isn't a grape wine, so it doesn't distill into brandy");
        }
        helper.assertTrue(new ItemStack(SakeBrewing.SAKE.get()).is(drinks("sake")) && new ItemStack(SakeBrewing.RICE_WINE.get()).is(drinks("rice_wine")),
                "sake and rice wine are in their c:drinks tags");
        helper.succeed();
    }

    // --- Helpers

    /** Ticks that make {@code time} at the cask's speed where it stands. */
    private static int ticksFor(AleCaskBlockEntity cask, int time) {
        return (int) Math.ceil(time / cask.speed()) + 1;
    }

    private static ItemStack smelt(ServerLevel level, ItemStack input) {
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level)
                .map(holder -> holder.value().getResultItem(level.registryAccess()).copy())
                .orElse(ItemStack.EMPTY);
    }

    /** How many of {@code wanted} {@code tries} of {@code block} drop, broken with {@code tool} (or by hand). */
    private static int countDrops(ServerLevel level, BlockPos pos, Block block, Item wanted, ItemStack tool, int tries) {
        int found = 0;
        for (int i = 0; i < tries; i++) {
            List<ItemStack> drops = tool == null ? Block.getDrops(block.defaultBlockState(), level, pos, null)
                    : Block.getDrops(block.defaultBlockState(), level, pos, null, null, tool);
            for (ItemStack stack : drops) {
                if (stack.is(wanted)) {
                    found += stack.getCount();
                }
            }
        }
        return found;
    }

    private static net.minecraft.tags.TagKey<Item> drinks(String name) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/" + name));
    }
}
