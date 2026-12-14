package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlock;
import io.github.reiko45.reikosfarming.cocktail.BarCounterBlockEntity;
import io.github.reiko45.reikosfarming.cocktail.CocktailRecipe;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Bar Counter, its ice, garnishes and the cocktails mixed on it. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CocktailTests {
    private static final BlockPos COUNTER = new BlockPos(2, 1, 2);
    private static final BlockPos BESIDE = new BlockPos(3, 1, 2);

    private CocktailTests() {
    }

    @GameTest(template = "empty")
    public static void counterMixesAnOldFashionedOnIce(GameTestHelper helper) {
        BarCounterBlockEntity counter = placeCounter(helper);
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.EMPTY, "nothing to mix yet");
        helper.assertTrue(counter.add(new ItemStack(Items.DIRT), false) == BarCounterBlockEntity.Added.NOT_USED, "dirt isn't a mixer");
        helper.assertTrue(counter.add(new ItemStack(Distilling.WHISKEY.get()), false) == BarCounterBlockEntity.Added.INGREDIENT, "whiskey");
        helper.assertTrue(counter.add(new ItemStack(Items.SUGAR), false) == BarCounterBlockEntity.Added.INGREDIENT, "sugar");
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.NO_RECIPE, "whiskey and sugar alone make nothing");
        counter.add(new ItemStack(Drying.DRIED_HERBS.get()), false);
        helper.assertTrue(counter.currentRecipe().map(recipe -> recipe.result().is(Cocktails.OLD_FASHIONED.get())).orElse(false),
                "whiskey, sugar and herbs make an Old Fashioned");
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.NEEDS_ICE, "an Old Fashioned is served on ice");

        helper.assertTrue(counter.add(new ItemStack(Items.ICE, 3), false) == BarCounterBlockEntity.Added.ICE, "ice goes in the bucket");
        helper.assertTrue(counter.getIce() == 3 * BarCounterBlockEntity.iceWorth(new ItemStack(Items.ICE)), "the three blocks go in");
        int ice = counter.getIce();
        BarCounterBlockEntity.Mixed mixed = counter.mix();
        helper.assertTrue(mixed.mix() == BarCounterBlockEntity.Mix.MIXED, "now it mixes");
        helper.assertTrue(mixed.empties().size() == 1 && mixed.empties().get(0).is(Items.GLASS_BOTTLE), "the whiskey's bottle comes back");
        helper.assertTrue(counter.getIce() == ice - 1 && counter.ingredients().isEmpty(), "a drink's worth of ice and the ingredients are used");
        helper.assertTrue(counter.getMixed().is(Cocktails.OLD_FASHIONED.get()) && counter.getMixed().getCount() == 2, "two servings");
        helper.assertTrue(counter.add(new ItemStack(Distilling.WHISKEY.get()), false) == BarCounterBlockEntity.Added.POUR_FIRST, "pour first");

        // Pouring takes Cocktail Glasses, one a serving, and the drink comes chilled.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Cocktails.COCKTAIL_GLASS.get(), 3));
        helper.useBlock(COUNTER, player);
        helper.useBlock(COUNTER, player);
        helper.useBlock(COUNTER, player);
        helper.assertTrue(player.getInventory().countItem(Cocktails.OLD_FASHIONED.get()) == 2 && player.getMainHandItem().getCount() == 1,
                "two glasses should be filled, and the third left empty");
        ItemStack poured = player.getInventory().items.stream().filter(stack -> stack.is(Cocktails.OLD_FASHIONED.get())).findFirst()
                .orElseThrow();
        helper.assertTrue(poured.has(IceHouse.CHILLED.get()), "a drink shaken on ice comes chilled");
        helper.assertTrue(counter.getMixed().isEmpty(), "the counter is clear again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iceComesFromAnIceBoxBesideTheCounter(GameTestHelper helper) {
        BarCounterBlockEntity counter = placeCounter(helper);
        helper.setBlock(BESIDE, IceHouse.ICE_BOX.get());
        IceBoxBlockEntity box = helper.getBlockEntity(BESIDE);
        box.setIce(2);
        counter.add(new ItemStack(Liqueurs.CREAM_LIQUEUR.get()), false);
        counter.add(new ItemStack(Liqueurs.CHOCOLATE_LIQUEUR.get()), false);
        counter.add(new ItemStack(Liqueurs.COFFEE_LIQUEUR.get()), false);
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.MIXED, "a Mudslide mixes with ice from the box");
        helper.assertTrue(box.ice() == 1, "the box should give up a block of ice");
        helper.assertTrue(counter.getIce() == BarCounterBlockEntity.iceWorth(new ItemStack(Items.ICE)) - 1, "the rest waits in the bucket");
        helper.assertTrue(counter.getMixed().is(Cocktails.MUDSLIDE.get()) && counter.getMixed().getCount() == 3, "three Mudslides");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aGarnishMakesACocktailAStarBetter(GameTestHelper helper) {
        BarCounterBlockEntity counter = placeCounter(helper);
        counter.add(new ItemStack(Fermentation.WHITE_WINE.get()), false);
        counter.add(new ItemStack(Liqueurs.BERRY_LIQUEUR.get()), false);
        helper.assertTrue(counter.add(new ItemStack(Items.APPLE), false) == BarCounterBlockEntity.Added.GARNISH,
                "with a Kir on the board, an apple is the garnish");
        helper.assertTrue(counter.add(new ItemStack(Items.SWEET_BERRIES), false) == BarCounterBlockEntity.Added.FULL, "one garnish");
        helper.assertTrue(counter.mix().mix() == BarCounterBlockEntity.Mix.MIXED, "a Kir needs no ice");
        ItemStack kir = counter.pour();
        helper.assertTrue(kir.is(Cocktails.KIR.get()) && CropQuality.get(kir) == Quality.SILVER, "a garnished Kir is silver, got " + kir);
        helper.assertTrue(kir.get(Cocktails.GARNISH.get()) == Items.APPLE, "it remembers its garnish");
        helper.assertFalse(kir.has(IceHouse.CHILLED.get()), "a Kir isn't iced");

        // Gold wine and a plain liqueur average out at silver; the garnish takes it to gold.
        counter.pour();
        counter.add(CropQuality.withQuality(new ItemStack(Fermentation.WHITE_WINE.get()), Quality.GOLD), false);
        counter.add(new ItemStack(Liqueurs.BERRY_LIQUEUR.get()), false);
        counter.mix();
        helper.assertTrue(CropQuality.get(counter.getMixed()) == Quality.SILVER, "gold and plain make silver");
        counter.pour();
        counter.pour();
        counter.add(CropQuality.withQuality(new ItemStack(Fermentation.WHITE_WINE.get()), Quality.GOLD), false);
        counter.add(new ItemStack(Liqueurs.BERRY_LIQUEUR.get()), false);
        counter.add(new ItemStack(Items.MELON_SLICE), false);
        counter.mix();
        helper.assertTrue(CropQuality.get(counter.getMixed()) == Quality.GOLD, "and a garnish on top makes gold");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sneakingTakesThingsBack(GameTestHelper helper) {
        BarCounterBlockEntity counter = placeCounter(helper);
        counter.add(new ItemStack(Distilling.BRANDY.get()), false);
        counter.add(new ItemStack(Liqueurs.CHOCOLATE_LIQUEUR.get()), false);
        counter.add(new ItemStack(Items.SWEET_BERRIES), false);
        helper.assertTrue(counter.ingredients().size() == 3, "berries go on the board while they could still be an ingredient");
        helper.assertTrue(counter.takeBack().is(Items.SWEET_BERRIES), "the last thing on comes back first");
        helper.assertTrue(counter.takeBack().is(Liqueurs.CHOCOLATE_LIQUEUR.get()), "then the one before");
        for (int i = 0; i < 3; i++) {
            counter.add(new ItemStack(Items.SUGAR), false);
        }
        helper.assertTrue(counter.add(new ItemStack(Items.SUGAR), false) == BarCounterBlockEntity.Added.FULL,
                "four ingredients fill the counter");
        helper.assertTrue(counter.contents().size() == 4, "a broken counter drops what's on it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyCocktailHasARecipeOnceItsDrinksExist(GameTestHelper helper) {
        List<CocktailRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Cocktails.COCKTAIL_TYPE.get()).stream()
                .map(holder -> holder.value()).toList();
        for (var cocktail : Cocktails.FROM_THE_FARM) {
            helper.assertTrue(count(recipes, cocktail.get()) == 1, "one recipe should make " + cocktail.getId());
        }
        // Those made from drinks this mod doesn't make load only once something fills their tags.
        Map<Item, List<TagKey<Item>>> needs = Map.ofEntries(
                Map.entry(Cocktails.RUM_PUNCH.get(), List.of(common("drinks/rum"))),
                Map.entry(Cocktails.HOT_BUTTERED_RUM.get(), List.of(common("drinks/rum"))),
                Map.entry(Cocktails.ESPRESSO_MARTINI.get(), List.of(common("drinks/vodka"))),
                Map.entry(Cocktails.WHITE_RUSSIAN.get(), List.of(common("drinks/vodka"))),
                Map.entry(Cocktails.BRAMBLE.get(), List.of(common("drinks/gin"))),
                Map.entry(Cocktails.GIN_SMASH.get(), List.of(common("drinks/gin"))),
                Map.entry(Cocktails.TEQUILA_SUNRISE.get(), List.of(common("drinks/tequila"))),
                Map.entry(Cocktails.BLACK_VELVET.get(), List.of(common("drinks/stout"), common("drinks/sparkling_wine"))),
                Map.entry(Cocktails.MIMOSA.get(), List.of(common("drinks/sparkling_wine"))),
                Map.entry(Cocktails.SNAKEBITE.get(), List.of(common("drinks/lager"), common("drinks/cider"))),
                Map.entry(Cocktails.SPICED_CIDER.get(), List.of(common("drinks/cider"))),
                Map.entry(Cocktails.SAKE_TODDY.get(), List.of(common("drinks/sake"))),
                Map.entry(Cocktails.WHISKEY_SOUR.get(), List.of(Cocktails.CITRUS)),
                Map.entry(Cocktails.MOJITO.get(), List.of(common("drinks/rum"), Cocktails.CITRUS)));
        helper.assertTrue(needs.size() == Cocktails.NEEDING_OTHER_DRINKS.size(), "every other cocktail should be listed here");
        for (var entry : needs.entrySet()) {
            boolean drinksExist = entry.getValue().stream().allMatch(tag -> BuiltInRegistries.ITEM.getTag(tag).map(set -> set.size() > 0)
                    .orElse(false));
            long found = count(recipes, entry.getKey());
            helper.assertTrue(found == (drinksExist ? 1 : 0), entry.getKey() + " should " + (drinksExist ? "" : "not ")
                    + "have a recipe, found " + found);
        }
        helper.assertTrue(recipes.stream().allMatch(recipe -> recipe.ingredients().size() <= CocktailRecipe.MAX_INGREDIENTS),
                "no more than four ingredients fit on the counter");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cocktailsLeaveTheirGlass(GameTestHelper helper) {
        for (var cocktail : Cocktails.ALL) {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack left = new ItemStack(cocktail.get()).finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(left.is(Cocktails.COCKTAIL_GLASS.get()), cocktail.getId() + " should leave its glass, got " + left);
            helper.assertTrue(player.getActiveEffects().size() == 2, cocktail.getId() + " should give two effects");
        }
        helper.succeed();
    }

    // --- Helpers

    private static BarCounterBlockEntity placeCounter(GameTestHelper helper) {
        helper.setBlock(COUNTER, Cocktails.BAR_COUNTER.get().defaultBlockState().setValue(BarCounterBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(COUNTER);
    }

    private static long count(List<CocktailRecipe> recipes, Item cocktail) {
        return recipes.stream().filter(recipe -> recipe.result().is(cocktail)).count();
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
