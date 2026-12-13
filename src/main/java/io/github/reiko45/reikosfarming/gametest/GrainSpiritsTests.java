package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlock;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlockEntity;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.grainspirits.SorghumCropBlock;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tavern.BarkeepTrades;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for sorghum, Qu Cakes, sorghum mash, soju and baijiu from the Copper Still, the fruit sojus and Somaek. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrainSpiritsTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 2);
    private static final BlockPos JAR = new BlockPos(2, 1, 2);
    private static final BlockPos COUNTER = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 1_000_000;

    private GrainSpiritsTests() {
    }

    // --- Sorghum

    @GameTest(template = "empty")
    public static void sorghumGrowsAndHarvestCraftTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = GrainSpirits.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's sorghum should replace this mod's exactly when HarvestCraft Crops is there");
        Item wild = GrainSpirits.wildSorghum();
        helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "sorghumseeditem") : GrainSpirits.SORGHUM.get()),
                "savanna grass should drop " + (replaced ? "HarvestCraft's sorghum seeds" : "Sorghum") + ", drops " + wild);
        ItemStack sorghum = new ItemStack(GrainSpirits.SORGHUM.get());
        helper.assertTrue(sorghum.is(GrainSpirits.CROPS_SORGHUM) && sorghum.is(GrainSpirits.BAIJIU_GRAINS), "Sorghum is in c:crops/sorghum");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Item theirs = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "sorghumitem");
            helper.assertTrue(new ItemStack(theirs).is(GrainSpirits.BAIJIU_GRAINS), "HarvestCraft's sorghum makes baijiu too");
        }

        // Sorghum plants a crop on farmland, which grows like wheat and drops sorghum.
        helper.setBlock(FIELD.below(), Blocks.FARMLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seed = new ItemStack(GrainSpirits.SORGHUM.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, seed);
        BlockPos farmland = helper.absolutePos(FIELD.below());
        seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
        helper.assertBlockPresent(GrainSpirits.SORGHUM_CROP.get(), FIELD);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use one sorghum");
        helper.setBlock(FIELD, GrainSpirits.SORGHUM_CROP.get().getStateForAge(CropBlock.MAX_AGE));
        BlockPos pos = helper.absolutePos(FIELD);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        int grains = drops.stream().filter(stack -> stack.is(GrainSpirits.SORGHUM.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(grains >= 1, "a ripe sorghum plant should drop sorghum, dropped " + drops);
        helper.assertTrue(SorghumCropBlock.stage(0) == 0 && SorghumCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == GrainSpirits.SORGHUM.get());
        helper.assertTrue(listed != replaced, "the Almanac should list this mod's sorghum " + (replaced ? "only without HarvestCraft" : ""));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savannaGrassSometimesDropsSorghum(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item wild = GrainSpirits.wildSorghum();
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 400) == 0, "grass in the plains shouldn't drop sorghum"));
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, null, 1000);
            // About 50 times in 1000 at the default 5%.
            helper.assertTrue(found > 0 && found < 150, "1000 savanna grass should give some sorghum, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.TALL_GRASS, wild, null, 400) > 0, "tall grass gives sorghum too");
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, wild, new ItemStack(Items.SHEARS), 400) == 0,
                    "grass cut with shears drops only the grass");
        });
        helper.succeed();
    }

    // --- Baijiu

    @GameTest(template = "empty")
    public static void quCakeFermentsSorghumDryIntoMash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(2, 2, List.of(new ItemStack(SakeBrewing.KOJI_RICE.get()), new ItemStack(Items.WHEAT),
                new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)));
        ItemStack qu = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(qu.is(GrainSpirits.QU_CAKE.get()) && qu.getCount() == 3, "Koji Rice and three wheat make three Qu Cakes, got " + qu);
        helper.assertTrue(qu.is(GrainSpirits.QU), "Qu Cakes are in reikosfarming:qu");

        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        helper.assertTrue(crock.addIngredient(CropQuality.withQuality(new ItemStack(GrainSpirits.SORGHUM.get(), 8), Quality.SILVER), false) == 8,
                "sorghum goes in the crock");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.WAITING, "sorghum waits for qu, got " + crock.status());
        helper.assertTrue(crock.addSeasoning(new ItemStack(GrainSpirits.QU_CAKE.get(), 2), false) == 2, "a Qu Cake goes in as seasoning");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with qu it ferments dry, with no water");
        crock.ferment(LONG_ENOUGH);
        ItemStack mash = crock.getContents();
        helper.assertTrue(mash.is(GrainSpirits.SORGHUM_MASH.get()) && mash.getCount() == 8, "8 sorghum make 8 Sorghum Mash, got " + mash);
        helper.assertTrue(CropQuality.get(mash) == Quality.SILVER && DrinkQuality.carriesQuality(GrainSpirits.SORGHUM_MASH.get()),
                "silver sorghum makes silver mash, got " + CropQuality.get(mash));
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "a batch uses one Qu Cake");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stillRunsRiceWineIntoSojuAndSorghumMashIntoBaijiu(GameTestHelper helper) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get().defaultBlockState().setValue(CopperStillBlock.FACING, Direction.NORTH));
        CopperStillBlockEntity still = helper.getBlockEntity(STILL);
        helper.assertTrue(still.addWash(new ItemStack(SakeBrewing.RICE_WINE.get(), 3), false) == 3, "Rice Wine goes in the pot");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(still.getSpirit() == GrainSpirits.SOJU.get() && still.getSpiritBottles() == 1,
                "three Rice Wine should run into a Soju, got " + still.getSpiritBottles() + " " + still.getSpirit());
        still.drawOff();

        helper.assertTrue(still.addWash(new ItemStack(GrainSpirits.SORGHUM_MASH.get(), 4), false) == 4, "Sorghum Mash goes in the pot");
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertTrue(still.getSpirit() == GrainSpirits.BAIJIU.get() && still.getSpiritBottles() == 1,
                "four Sorghum Mash should run into a Baijiu, got " + still.getSpiritBottles() + " " + still.getSpirit());

        helper.assertTrue(Distilling.agesInto(GrainSpirits.SOJU.get()) == GrainSpirits.AGED_SOJU.get(), "Soju ages in a Spirit Cask");
        helper.assertTrue(Distilling.agesInto(GrainSpirits.BAIJIU.get()) == GrainSpirits.AGED_BAIJIU.get(), "Baijiu ages in a Spirit Cask");
        helper.succeed();
    }

    // --- Fruit soju and Somaek

    @GameTest(template = "empty")
    public static void jarSteepsSojuWithFruitAndSugar(GameTestHelper helper) {
        helper.setBlock(JAR, Liqueurs.INFUSION_JAR.get());
        InfusionJarBlockEntity jar = helper.getBlockEntity(JAR);
        steep(helper, jar, new ItemStack(Vineyard.GREEN_GRAPES.get()), GrainSpirits.GREEN_GRAPE_SOJU.get());
        steep(helper, jar, new ItemStack(Items.APPLE), GrainSpirits.APPLE_SOJU.get());
        steep(helper, jar, new ItemStack(Items.MELON_SLICE), GrainSpirits.MELON_SOJU.get());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterMixesSojuAndBeerIntoSomaek(GameTestHelper helper) {
        helper.setBlock(COUNTER, Cocktails.BAR_COUNTER.get().defaultBlockState().setValue(BarCounterBlock.FACING, Direction.NORTH));
        BarCounterBlockEntity counter = helper.getBlockEntity(COUNTER);
        counter.add(new ItemStack(GrainSpirits.SOJU.get()), false);
        counter.add(new ItemStack(Brewing.ALE.get()), false);
        BarCounterBlockEntity.Mixed mixed = counter.mix();
        helper.assertTrue(mixed.mix() == BarCounterBlockEntity.Mix.MIXED && counter.getMixed().is(Cocktails.SOMAEK.get())
                && counter.getMixed().getCount() == 2, "Soju and Ale make two Somaek, with no ice, got " + counter.getMixed());
        helper.assertTrue(new ItemStack(Cocktails.SOMAEK.get()).is(Cocktails.COCKTAILS), "Somaek is a cocktail");
        helper.succeed();
    }

    // --- The drinks

    @GameTest(template = "empty")
    public static void sojuAndBaijiuGiveTheirEffectsAndShareTheDrinkTags(GameTestHelper helper) {
        drink(helper, GrainSpirits.SOJU.get(), MobEffects.HEALTH_BOOST);
        drink(helper, GrainSpirits.AGED_SOJU.get(), MobEffects.HEALTH_BOOST, MobEffects.REGENERATION);
        drink(helper, GrainSpirits.BAIJIU.get(), MobEffects.FIRE_RESISTANCE);
        drink(helper, GrainSpirits.AGED_BAIJIU.get(), MobEffects.FIRE_RESISTANCE, MobEffects.DAMAGE_RESISTANCE);
        drink(helper, GrainSpirits.GREEN_GRAPE_SOJU.get(), MobEffects.HEALTH_BOOST, MobEffects.MOVEMENT_SPEED);
        drink(helper, GrainSpirits.APPLE_SOJU.get(), MobEffects.HEALTH_BOOST, MobEffects.ABSORPTION);
        drink(helper, GrainSpirits.MELON_SOJU.get(), MobEffects.HEALTH_BOOST, MobEffects.REGENERATION);

        for (var item : List.of(GrainSpirits.SOJU, GrainSpirits.AGED_SOJU, GrainSpirits.BAIJIU, GrainSpirits.AGED_BAIJIU)) {
            ItemStack stack = new ItemStack(item.get());
            helper.assertTrue(stack.is(Distilling.SPIRITS) && stack.is(Drinks.ALCOHOLIC_DRINKS) && stack.is(Drinks.RACK_DRINKS)
                    && stack.is(Drinkware.SHOT_GLASS_DRINKS), item.getId() + " should be a spirit that racks and pours into a Shot Glass");
            helper.assertTrue(Tipsiness.units(stack) == 3, item.getId() + " should be three units, got " + Tipsiness.units(stack));
        }
        helper.assertTrue(new ItemStack(GrainSpirits.AGED_SOJU.get()).is(GrainSpirits.C_SOJU)
                && new ItemStack(GrainSpirits.AGED_BAIJIU.get()).is(GrainSpirits.C_BAIJIU), "the c:drinks tags");
        for (var item : GrainSpirits.FRUIT_SOJUS) {
            ItemStack stack = new ItemStack(item.get());
            helper.assertTrue(stack.is(Liqueurs.LIQUEURS) && stack.is(GrainSpirits.FRUIT_SOJUS_TAG) && !stack.is(Distilling.SPIRITS),
                    item.getId() + " should be a liqueur, not a spirit (so it doesn't steep again)");
            helper.assertTrue(Tipsiness.units(stack) == 2, item.getId() + " should be two units, got " + Tipsiness.units(stack));
        }
        helper.assertTrue(Drinkware.colorOf(GrainSpirits.BAIJIU.get()) != Drinkware.colorOf(GrainSpirits.AGED_BAIJIU.get()),
                "aged baijiu has a colour of its own in a glass");

        // The Barkeep buys gold ones.
        List<Item> spirits = BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(Distilling.SPIRITS));
        helper.assertTrue(spirits.contains(GrainSpirits.SOJU.get()) && spirits.contains(GrainSpirits.AGED_BAIJIU.get()),
                "the Barkeep should ask for soju and baijiu");
        helper.succeed();
    }

    // --- Helpers

    /** Steeps a Soju with {@code fruit} and sugar in {@code jar}: it should make {@code wanted}. */
    private static void steep(GameTestHelper helper, InfusionJarBlockEntity jar, ItemStack fruit, Item wanted) {
        helper.assertTrue(jar.add(new ItemStack(GrainSpirits.SOJU.get()), false) == InfusionJarBlockEntity.Added.SPIRIT, "Soju goes in the jar");
        helper.assertTrue(jar.add(fruit, false) == InfusionJarBlockEntity.Added.FLAVOR, fruit + " flavours it");
        helper.assertTrue(jar.status() != InfusionJarBlockEntity.Status.STEEPING, "fruit soju wants sugar too");
        helper.assertTrue(jar.add(new ItemStack(Items.SUGAR), false) == InfusionJarBlockEntity.Added.SWEETENER, "sugar sweetens it");
        jar.steep(LONG_ENOUGH);
        ItemStack made = jar.takeLiqueur();
        helper.assertTrue(made.is(wanted) && made.getCount() == 1, "Soju, " + fruit + " and sugar should make " + wanted + ", got " + made);
    }

    /** Drinks {@code drink}: it should leave its bottle and give exactly {@code effects}. */
    @SafeVarargs
    private static void drink(GameTestHelper helper, Item drink, Holder<MobEffect>... effects) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack left = new ItemStack(drink).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking " + drink + " should leave the bottle, got " + left);
        for (var effect : effects) {
            helper.assertTrue(player.hasEffect(effect), drink + " should give " + effect.getRegisteredName());
        }
        helper.assertTrue(player.getActiveEffects().size() == effects.length, drink + " should give only " + effects.length + " effects");
    }
}
