package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.MillTests.harvestCraftItem;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlock;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlockEntity;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.datagen.ModBiomeModifierProvider;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.fortified.WormwoodBlock;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for wormwood and what it makes (Absinthe, vermouth), the fortified wines from the crock (port, sherry, Madeira), and
 * the cocktails mixed from them.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FortifiedWineTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos PLANT = new BlockPos(2, 1, 2);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 2);
    private static final BlockPos JAR = new BlockPos(2, 1, 2);
    private static final BlockPos COUNTER = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 1_000_000;

    private FortifiedWineTests() {
    }

    // --- Wormwood

    @GameTest(template = "empty")
    public static void wormwoodIsPickedForSprigsAndSnippedForCuttings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FortifiedWines.WORMWOOD_CUTTING.get()));
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        BlockPos soil = helper.absolutePos(SOIL);
        helper.useBlock(SOIL, player, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
        helper.assertBlockPresent(FortifiedWines.WORMWOOD_PLANT.get(), PLANT);
        WormwoodBlock wormwood = FortifiedWines.WORMWOOD_PLANT.get();
        for (int age = 1; age <= JuniperBushBlock.MAX_AGE; age++) {
            wormwood.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        }
        helper.assertTrue(JuniperBushBlock.isRipe(level.getBlockState(pos)), "it should be ripe");

        clearItems(helper, PLANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(PLANT, player);
        int sprigs = dropped(helper, PLANT, FortifiedWines.WORMWOOD.get());
        helper.assertTrue(sprigs >= 2 && sprigs <= 3, "picking should give 2 or 3 Wormwood Sprigs, got " + sprigs);
        helper.assertTrue(dropped(helper, PLANT, Spirits.juniperBerries()) == 0, "and no juniper berries");
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.PICKED_AGE);

        helper.setBlock(PLANT, wormwood.defaultBlockState().setValue(JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE));
        List<ItemStack> drops = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                "the harvesters should pick ripe wormwood");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(FortifiedWines.WORMWOOD.get())), "and get sprigs, got " + drops);

        clearItems(helper, PLANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        helper.useBlock(PLANT, player);
        helper.assertTrue(dropped(helper, PLANT, FortifiedWines.WORMWOOD_CUTTING.get()) == 1, "shears should snip a Wormwood Cutting");
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.SNIPPED_AGE);
        clearItems(helper, PLANT);

        // Sprigs dry on a Drying Hook.
        var dried = level.getRecipeManager().getRecipeFor(HerbDrying.HANGING_TYPE.get(),
                new SingleRecipeInput(new ItemStack(FortifiedWines.WORMWOOD.get())), level);
        helper.assertTrue(dried.isPresent() && dried.get().value().getResultItem(level.registryAccess()).is(FortifiedWines.DRIED_WORMWOOD.get()),
                "Wormwood Sprigs should hang into Dried Wormwood");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wormwoodGrowsWildAndTradersSellCuttings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.PLAINS).is(FortifiedWines.HAS_WILD_WORMWOOD)
                && biomes.getHolderOrThrow(Biomes.SAVANNA).is(FortifiedWines.HAS_WILD_WORMWOOD), "wormwood grows wild on plains and savannas");
        helper.assertFalse(biomes.getHolderOrThrow(Biomes.DESERT).is(FortifiedWines.HAS_WILD_WORMWOOD), "but not in deserts");
        var modifiers = level.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        helper.assertTrue(modifiers.containsKey(ModBiomeModifierProvider.WILD_WORMWOOD_MODIFIER), "the wild wormwood biome modifier loads");
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var patch = ((RandomPatchConfiguration) features.getOrThrow(ModBiomeModifierProvider.WILD_WORMWOOD).config()).feature().value();
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        helper.assertTrue(patch.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(PLANT)),
                "a wild wormwood should grow on grass");
        helper.assertBlockPresent(FortifiedWines.WORMWOOD_PLANT.get(), PLANT);
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE);

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                .anyMatch(offer -> offer != null && offer.getResult().is(FortifiedWines.WORMWOOD_CUTTING.get())),
                "wandering traders should sell Wormwood Cuttings");
        helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == FortifiedWines.WORMWOOD_CUTTING.get()),
                "the Almanac should list wormwood");
        helper.succeed();
    }

    // --- Absinthe

    @GameTest(template = "empty")
    public static void stillRunsBrandyOverWormwoodIntoAbsinthe(GameTestHelper helper) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get().defaultBlockState().setValue(CopperStillBlock.FACING, Direction.NORTH));
        CopperStillBlockEntity still = helper.getBlockEntity(STILL);
        helper.assertTrue(still.isBotanical(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get())), "Dried Wormwood goes in the basket");
        helper.assertTrue(still.addWash(new ItemStack(Distilling.BRANDY.get(), 4), false) == 4, "Brandy goes in the pot to run again");
        helper.assertTrue(still.missing() == CopperStillBlockEntity.Distil.NEEDS_BOTANICAL, "Brandy needs wormwood to run again");
        still.addBotanical(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get()), false);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(still.getSpirit() == FortifiedWines.ABSINTHE.get() && still.getSpiritBottles() == 2,
                "two Brandy over Dried Wormwood should run into two Absinthe, got " + still.getSpiritBottles() + " " + still.getSpirit());
        helper.assertTrue(still.getWash().getCount() == 2 && still.getBotanicals().isEmpty(), "using two Brandy and the wormwood");
        still.drawOff();
        still.drawOff();
        still.takeWash();

        // Vodka works too.
        still.addWash(new ItemStack(Spirits.VODKA.get(), 2), false);
        still.addBotanical(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get()), false);
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertTrue(still.getSpirit() == FortifiedWines.ABSINTHE.get(), "Vodka over wormwood makes Absinthe too, got " + still.getSpirit());

        ItemStack absinthe = new ItemStack(FortifiedWines.ABSINTHE.get());
        helper.assertTrue(absinthe.is(Distilling.SPIRITS) && absinthe.is(FortifiedWines.C_ABSINTHE), "Absinthe is a spirit, in c:drinks/absinthe");
        helper.assertTrue(Tipsiness.units(absinthe) == 4, "Absinthe is strong: four units, got " + Tipsiness.units(absinthe));
        helper.assertTrue(Distilling.agesInto(FortifiedWines.ABSINTHE.get()) == null, "it doesn't age");
        drink(helper, FortifiedWines.ABSINTHE.get(), MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY);
        helper.succeed();
    }

    // --- Port, sherry and Madeira

    @GameTest(template = "empty")
    public static void brandyFortifiesWineInTheCrock(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(grapeJuice(), 4));
        helper.useBlock(CROCK, player);
        // With juice in, a Brandy goes in as the seasoning.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Distilling.BRANDY.get(), 2));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getSeasoning().is(Distilling.BRANDY.get()) && crock.getSeasoning().getCount() == 2,
                "the Brandy should go in as the seasoning, got " + crock.getSeasoning());
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(FortifiedWines.RUBY_PORT.get()) && crock.getContents().getCount() == 4,
                "four grape juices and a Brandy should make four Ruby Port, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "one Brandy is used up");
        crock.takeResults();

        crock.addIngredient(new ItemStack(greenGrapeJuice(), 3), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(FortifiedWines.MADEIRA.get()) && crock.getContents().getCount() == 3,
                "green grape juice and a Brandy should make Madeira, got " + crock.getContents());
        crock.takeResults();

        crock.addIngredient(new ItemStack(Fermentation.WHITE_WINE.get(), 2), false);
        crock.addSeasoning(new ItemStack(Distilling.BRANDY.get()), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(FortifiedWines.FINO_SHERRY.get()) && crock.getContents().getCount() == 2,
                "White Wine and a Brandy should make Fino Sherry, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().isEmpty(), "using the Brandy");
        crock.takeResults();

        // Without Brandy, juice still makes plain wine.
        crock.addIngredient(new ItemStack(grapeJuice()), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Fermentation.RED_WINE.get()), "juice without Brandy is still Red Wine");

        helper.assertTrue(Distilling.agesInto(FortifiedWines.RUBY_PORT.get()) == FortifiedWines.TAWNY_PORT.get(), "Ruby Port ages into Tawny");
        helper.assertTrue(Distilling.agesInto(FortifiedWines.FINO_SHERRY.get()) == FortifiedWines.AMONTILLADO.get(), "Fino into Amontillado");
        helper.assertTrue(Distilling.agesInto(FortifiedWines.MADEIRA.get()) == FortifiedWines.VINTAGE_MADEIRA.get(), "Madeira into Vintage");
        helper.succeed();
    }

    // --- Vermouth

    @GameTest(template = "empty")
    public static void jarSteepsSherryAndWormwoodIntoVermouth(GameTestHelper helper) {
        helper.setBlock(JAR, Liqueurs.INFUSION_JAR.get());
        InfusionJarBlockEntity jar = helper.getBlockEntity(JAR);
        helper.assertTrue(jar.add(new ItemStack(FortifiedWines.FINO_SHERRY.get()), false) == InfusionJarBlockEntity.Added.SPIRIT,
                "Fino Sherry goes in the jar");
        helper.assertTrue(jar.add(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get()), false) == InfusionJarBlockEntity.Added.FLAVOR,
                "Dried Wormwood flavours it");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.STEEPING, "dry vermouth needs no sugar");
        helper.assertTrue(jar.currentRecipe().map(recipe -> recipe.result().is(FortifiedWines.DRY_VERMOUTH.get())).orElse(false),
                "without sugar it steeps into Dry Vermouth");
        jar.add(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(jar.currentRecipe().map(recipe -> recipe.result().is(FortifiedWines.SWEET_VERMOUTH.get())).orElse(false),
                "with sugar into Sweet Vermouth");
        jar.steep(LONG_ENOUGH);
        ItemStack sweet = jar.takeLiqueur();
        helper.assertTrue(sweet.is(FortifiedWines.SWEET_VERMOUTH.get()) && sweet.getCount() == 1, "one Sweet Vermouth, got " + sweet);

        jar.add(new ItemStack(FortifiedWines.AMONTILLADO.get()), false);
        jar.add(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get()), false);
        jar.steep(LONG_ENOUGH);
        ItemStack dry = jar.takeLiqueur();
        helper.assertTrue(dry.is(FortifiedWines.DRY_VERMOUTH.get()), "Amontillado makes vermouth too, got " + dry);
        helper.succeed();
    }

    // --- The drinks

    @GameTest(template = "empty")
    public static void fortifiedWinesGiveTheirEffectsAndShareTheDrinkTags(GameTestHelper helper) {
        drink(helper, FortifiedWines.RUBY_PORT.get(), MobEffects.HEALTH_BOOST, MobEffects.REGENERATION);
        drink(helper, FortifiedWines.TAWNY_PORT.get(), MobEffects.HEALTH_BOOST, MobEffects.REGENERATION);
        drink(helper, FortifiedWines.FINO_SHERRY.get(), MobEffects.DIG_SPEED);
        drink(helper, FortifiedWines.AMONTILLADO.get(), MobEffects.DIG_SPEED, MobEffects.NIGHT_VISION);
        drink(helper, FortifiedWines.MADEIRA.get(), MobEffects.FIRE_RESISTANCE);
        drink(helper, FortifiedWines.VINTAGE_MADEIRA.get(), MobEffects.FIRE_RESISTANCE, MobEffects.DAMAGE_RESISTANCE);
        drink(helper, FortifiedWines.DRY_VERMOUTH.get(), MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_RESISTANCE);
        drink(helper, FortifiedWines.SWEET_VERMOUTH.get(), MobEffects.ABSORPTION, MobEffects.REGENERATION);

        for (var item : List.of(FortifiedWines.RUBY_PORT, FortifiedWines.TAWNY_PORT, FortifiedWines.FINO_SHERRY, FortifiedWines.AMONTILLADO,
                FortifiedWines.MADEIRA, FortifiedWines.VINTAGE_MADEIRA)) {
            ItemStack stack = new ItemStack(item.get());
            helper.assertTrue(stack.is(FortifiedWines.FORTIFIED_WINES) && stack.is(FortifiedWines.C_FORTIFIED_WINE)
                    && stack.is(Drinks.RACK_DRINKS) && stack.is(Drinks.ALCOHOLIC_DRINKS) && stack.is(IceHouse.CHILLABLE_DRINKS),
                    item.getId() + " should be a fortified wine that racks, chills and counts as alcohol");
            helper.assertFalse(stack.is(Fermentation.WINES), item.getId() + " isn't a plain wine, so it doesn't still into Brandy");
            helper.assertTrue(Tipsiness.units(stack) == 3, item.getId() + " should be three units, got " + Tipsiness.units(stack));
        }
        helper.assertTrue(new ItemStack(FortifiedWines.RUBY_PORT.get()).is(FortifiedWines.C_PORT)
                && new ItemStack(FortifiedWines.AMONTILLADO.get()).is(FortifiedWines.C_SHERRY)
                && new ItemStack(FortifiedWines.VINTAGE_MADEIRA.get()).is(FortifiedWines.C_MADEIRA), "the c:drinks tags");
        for (var item : List.of(FortifiedWines.DRY_VERMOUTH, FortifiedWines.SWEET_VERMOUTH)) {
            ItemStack stack = new ItemStack(item.get());
            helper.assertTrue(stack.is(FortifiedWines.VERMOUTHS) && stack.is(FortifiedWines.C_VERMOUTH) && stack.is(Drinks.RACK_DRINKS),
                    item.getId() + " should be a vermouth that racks");
            helper.assertTrue(Tipsiness.units(stack) == 2, item.getId() + " should be two units, got " + Tipsiness.units(stack));
        }

        // They pour into glasses in their own colours: wine glasses for port, sherry, Madeira and vermouth, a shot glass for Absinthe.
        for (var item : List.of(FortifiedWines.RUBY_PORT, FortifiedWines.AMONTILLADO, FortifiedWines.MADEIRA, FortifiedWines.SWEET_VERMOUTH)) {
            helper.assertTrue(new ItemStack(item.get()).is(Drinkware.WINE_GLASS_DRINKS), item.getId() + " should pour into a Wine Glass");
        }
        helper.assertTrue(new ItemStack(FortifiedWines.ABSINTHE.get()).is(Drinkware.SHOT_GLASS_DRINKS), "Absinthe goes in a Shot Glass");
        helper.assertTrue(Drinkware.colorOf(FortifiedWines.ABSINTHE.get()) == 0x6AB84A, "Absinthe is green in a glass");
        helper.assertTrue(Drinkware.colorOf(FortifiedWines.FINO_SHERRY.get()) != Drinkware.colorOf(FortifiedWines.RUBY_PORT.get()),
                "sherry and port have colours of their own");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterMixesMartinisAndDeathInTheAfternoon(GameTestHelper helper) {
        helper.setBlock(COUNTER, Cocktails.BAR_COUNTER.get().defaultBlockState().setValue(BarCounterBlock.FACING, Direction.NORTH));
        BarCounterBlockEntity counter = helper.getBlockEntity(COUNTER);
        counter.add(new ItemStack(Spirits.GIN.get()), false);
        counter.add(new ItemStack(FortifiedWines.DRY_VERMOUTH.get()), false);
        helper.assertTrue(counter.currentRecipe().map(recipe -> recipe.result().is(Cocktails.MARTINI.get())).orElse(false),
                "gin and dry vermouth make a Martini");
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.NEEDS_ICE, "stirred on ice");
        counter.add(new ItemStack(Items.ICE), false);
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.MIXED, "now it mixes");
        helper.assertTrue(counter.getMixed().is(Cocktails.MARTINI.get()) && counter.getMixed().getCount() == 2, "two Martinis");
        counter.pour();
        counter.pour();

        counter.add(new ItemStack(Distilling.WHISKEY.get()), false);
        counter.add(new ItemStack(FortifiedWines.SWEET_VERMOUTH.get()), false);
        helper.assertTrue(counter.currentRecipe().isEmpty(), "whiskey and sweet vermouth want bitters");
        counter.add(new ItemStack(FortifiedWines.DRIED_WORMWOOD.get()), false);
        helper.assertTrue(counter.currentRecipe().map(recipe -> recipe.result().is(Cocktails.MANHATTAN.get())).orElse(false),
                "with Dried Wormwood as bitters they make a Manhattan");
        counter.mix();
        counter.pour();
        counter.pour();

        counter.add(new ItemStack(FortifiedWines.ABSINTHE.get()), false);
        counter.add(new ItemStack(Winery.SPARKLING_WINE.get()), false);
        BarCounterBlockEntity.Mixed mixed = counter.mix();
        helper.assertTrue(mixed.mix() == BarCounterBlockEntity.Mix.MIXED && counter.getMixed().is(Cocktails.DEATH_IN_THE_AFTERNOON.get()),
                "Absinthe and Sparkling Wine make Death in the Afternoon, with no ice, got " + counter.getMixed());
        helper.succeed();
    }

    // --- Helpers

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

    private static Item grapeJuice() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "grapejuiceitem")
                : Vineyard.GRAPE_JUICE.get();
    }

    private static Item greenGrapeJuice() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejuiceitem")
                : Vineyard.GREEN_GRAPE_JUICE.get();
    }

    private static int dropped(GameTestHelper helper, BlockPos relative, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(2)).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void clearItems(GameTestHelper helper, BlockPos relative) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(3)).forEach(ItemEntity::discard);
    }
}
