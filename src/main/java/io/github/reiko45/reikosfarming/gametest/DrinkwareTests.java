package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareBlock;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareBlockEntity;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Mugs, Wine Glasses, Shot Glasses and glasses set out on tables. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DrinkwareTests {
    private static final BlockPos TABLE = new BlockPos(2, 1, 2);
    private static final BlockPos ON_TABLE = TABLE.above();

    private DrinkwareTests() {
    }

    /** Right-clicks the top of the table at {@code x}, {@code z} across it (0 to 1). */
    private static void clickTop(GameTestHelper helper, Player player, BlockPos pos, double x, double z) {
        BlockPos abs = helper.absolutePos(pos);
        Vec3 at = new Vec3(abs.getX() + x, abs.getY() + 1.0, abs.getZ() + z);
        helper.useBlock(pos, player, new BlockHitResult(at, Direction.UP, abs, false));
    }

    @GameTest(template = "empty")
    public static void glassesStandFourToATable(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.OAK_PLANKS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.MUG.get(), 6));
        clickTop(helper, player, TABLE, 0.8, 0.8);
        helper.assertBlockPresent(Drinkware.DRINKWARE.get(), ON_TABLE);
        DrinkwareBlockEntity table = helper.getBlockEntity(ON_TABLE);
        helper.assertTrue(table.get(3).is(Drinkware.MUG.get()) && table.count() == 1, "the mug should stand in the corner clicked (south-east)");
        helper.assertBlockProperty(ON_TABLE, DrinkwareBlock.SLOTS[3], true);
        // Clicking the glasses already there sets the next one down in the nearest free corner.
        for (int i = 0; i < 4; i++) {
            clickTop(helper, player, ON_TABLE, 0.8, 0.8);
        }
        helper.assertTrue(table.count() == 4 && player.getMainHandItem().getCount() == 2, "four to a table, and no more");

        // An empty hand picks up the one pointed at.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos abs = helper.absolutePos(ON_TABLE);
        helper.useBlock(ON_TABLE, player, new BlockHitResult(new Vec3(abs.getX() + 0.2, abs.getY() + 0.2, abs.getZ() + 0.2), Direction.UP, abs, false));
        helper.assertTrue(table.get(0).isEmpty() && table.count() == 3 && player.getInventory().countItem(Drinkware.MUG.get()) == 1,
                "the north-west mug should be picked up");

        // Glasses need something to stand on.
        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockNotPresent(Drinkware.DRINKWARE.get(), ON_TABLE);
        BlockPos center = helper.absolutePos(ON_TABLE);
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(2));
        int mugs = dropped.stream().mapToInt(entity -> entity.getItem().is(Drinkware.MUG.get()) ? entity.getItem().getCount() : 0).sum();
        helper.assertTrue(mugs == 3, "the three mugs left should fall off, got " + mugs);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBottlePoursIntoTheGlassOnTheTable(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.OAK_PLANKS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.WINE_GLASS.get()));
        clickTop(helper, player, TABLE, 0.3, 0.3);
        DrinkwareBlockEntity table = helper.getBlockEntity(ON_TABLE);

        // Ale isn't for a wine glass; wine is.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.ALE.get()));
        clickTop(helper, player, ON_TABLE, 0.3, 0.3);
        helper.assertTrue(table.get(0).is(Drinkware.WINE_GLASS.get()) && player.getMainHandItem().is(Brewing.ALE.get()),
                "ale shouldn't be poured into a wine glass");
        player.setItemInHand(InteractionHand.MAIN_HAND, CropQuality.withQuality(new ItemStack(Fermentation.WHITE_WINE.get()), Quality.GOLD));
        clickTop(helper, player, ON_TABLE, 0.3, 0.3);
        ItemStack glass = table.get(0);
        helper.assertTrue(glass.is(Drinkware.FILLED_WINE_GLASS.get()) && Drinkware.poured(glass) == Fermentation.WHITE_WINE.get(),
                "the wine should be poured into the glass where it stands, got " + glass);
        helper.assertTrue(CropQuality.get(glass) == Quality.GOLD, "it keeps its quality");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the wine is all poured out");

        // A drink in a bottle hands the glass bottle back.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.SHOT_GLASS.get()));
        clickTop(helper, player, TABLE, 0.8, 0.8);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Distilling.WHISKEY.get()));
        clickTop(helper, player, ON_TABLE, 0.8, 0.8);
        helper.assertTrue(table.get(3).is(Drinkware.FILLED_SHOT_GLASS.get()) && player.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                "a shot of whiskey leaves the glass bottle, got " + table.get(3));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFullGlassDrinksLikeItsDrink(GameTestHelper helper) {
        ItemStack whiskey = ChilledDrinks.chilled(CropQuality.withQuality(new ItemStack(Distilling.WHISKEY.get()), Quality.GOLD));
        ItemStack shot = Drinkware.fill(DrinkwareKind.SHOT_GLASS, whiskey);
        helper.assertTrue(shot.is(Drinkware.FILLED_SHOT_GLASS.get()), "whiskey goes in a shot glass");
        helper.assertTrue(CropQuality.get(shot) == Quality.GOLD && shot.has(IceHouse.CHILLED.get()), "it keeps its quality and its chill");
        helper.assertTrue(Tipsiness.units(shot) == 3, "a Shot of Whiskey is as strong as the whiskey, got " + Tipsiness.units(shot));
        helper.assertTrue(shot.getHoverName().getContents() instanceof TranslatableContents name && name.getKey().equals("item.reikosfarming.chilled"),
                "a chilled one says so");
        ItemStack plain = Drinkware.fill(DrinkwareKind.SHOT_GLASS, new ItemStack(Distilling.WHISKEY.get()));
        helper.assertTrue(plain.getHoverName().getContents() instanceof TranslatableContents name
                && name.getKey().equals("item.reikosfarming.filled_shot_glass.of"), "a Shot of Whiskey is named for its drink");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack copy = shot.copy();
        ItemStack left = shot.finishUsingItem(helper.getLevel(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
        helper.assertTrue(left.is(Drinkware.SHOT_GLASS.get()), "the shot glass is left, got " + left);
        MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        helper.assertTrue(strength != null && strength.getAmplifier() == 1, "a gold shot gives Strength II, got " + strength);
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "a chilled one cools you down");
        helper.assertTrue(Tipsiness.get(player) == 3, "three units of alcohol, got " + Tipsiness.get(player));

        // Each glass takes its own drinks.
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Brewing.STOUT.get())) == DrinkwareKind.MUG, "stout goes in a mug");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Brewing.MEAD.get())) == DrinkwareKind.MUG, "mead goes in a mug");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Fermentation.RED_WINE.get())) == DrinkwareKind.WINE_GLASS, "wine in a wine glass");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Liqueurs.HONEY_LIQUEUR.get())) == DrinkwareKind.SHOT_GLASS, "liqueur in a shot glass");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(SakeBrewing.SAKE.get())) == DrinkwareKind.SHOT_GLASS, "sake in a shot glass");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Cocktails.OLD_FASHIONED.get())) == null, "a cocktail comes in its own glass");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Items.MILK_BUCKET)) == null, "milk isn't served in any of them");
        helper.assertTrue(Drinkware.fill(DrinkwareKind.MUG, new ItemStack(Fermentation.RED_WINE.get())).isEmpty(), "wine isn't poured into a mug");

        // Full glasses of the same drink stack.
        ItemStack a = Drinkware.fill(DrinkwareKind.MUG, new ItemStack(Brewing.ALE.get()));
        ItemStack b = Drinkware.fill(DrinkwareKind.MUG, new ItemStack(Brewing.ALE.get()));
        helper.assertTrue(ItemStack.isSameItemSameComponents(a, b), "two Mugs of Ale should stack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDrinkPoursIntoItsGlassOnACraftingGrid(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Fermentation.RED_WINE.get()), new ItemStack(Drinkware.WINE_GLASS.get())));
        var recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "a bottle of wine and a wine glass should craft");
        ItemStack poured = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(poured.is(Drinkware.FILLED_WINE_GLASS.get()) && Drinkware.poured(poured) == Fermentation.RED_WINE.get(),
                "into a Glass of Red Wine, got " + poured);
        var left = recipe.get().value().getRemainingItems(input);
        helper.assertTrue(left.get(0).isEmpty() && left.get(1).isEmpty(), "wine comes by the glass, so nothing is left, got " + left);
        CraftingInput shot = CraftingInput.of(2, 1, List.of(new ItemStack(Distilling.WHISKEY.get()), new ItemStack(Drinkware.SHOT_GLASS.get())));
        var shotRecipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, shot, helper.getLevel());
        helper.assertTrue(shotRecipe.isPresent() && shotRecipe.get().value().getRemainingItems(shot).get(0).is(Items.GLASS_BOTTLE),
                "a bottle of whiskey poured into a shot glass leaves its glass bottle");
        CraftingInput wrong = CraftingInput.of(2, 1, List.of(new ItemStack(Brewing.ALE.get()), new ItemStack(Drinkware.WINE_GLASS.get())));
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, wrong, helper.getLevel()).isEmpty(),
                "ale and a wine glass don't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cocktailsAndFullGlassesAreSetDownSneaking(GameTestHelper helper) {
        helper.setBlock(TABLE, Cocktails.BAR_COUNTER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cocktail = new ItemStack(Cocktails.OLD_FASHIONED.get(), 2);
        helper.assertTrue(Drinkware.kindOf(cocktail) == DrinkwareKind.COCKTAIL_GLASS, "an Old Fashioned stands in a Cocktail Glass");
        BlockPos abs = helper.absolutePos(TABLE);
        var result = DrinkwareBlock.place(helper.getLevel(), player, InteractionHand.MAIN_HAND, cocktail, abs, Direction.UP,
                new Vec3(abs.getX() + 0.7, abs.getY() + 1, abs.getZ() + 0.3));
        helper.assertTrue(result.consumesAction() && cocktail.getCount() == 1, "it should be set down on the counter");
        DrinkwareBlockEntity table = helper.getBlockEntity(ON_TABLE);
        helper.assertTrue(table.get(1).is(Cocktails.OLD_FASHIONED.get()) && Drinkware.drinkIn(table.get(1)) == Cocktails.OLD_FASHIONED.get(),
                "the cocktail itself stands there");
        ItemStack mug = Drinkware.fill(DrinkwareKind.MUG, new ItemStack(Brewing.STOUT.get()));
        DrinkwareBlock.place(helper.getLevel(), player, InteractionHand.MAIN_HAND, mug, abs, Direction.UP,
                new Vec3(abs.getX() + 0.2, abs.getY() + 1, abs.getZ() + 0.8));
        helper.assertTrue(Drinkware.poured(table.get(2)) == Brewing.STOUT.get(), "a Mug of Stout goes down beside it");
        // Not on the side of a block.
        helper.assertFalse(DrinkwareBlock.place(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(Drinkware.MUG.get()),
                abs, Direction.NORTH, Vec3.atCenterOf(abs)).consumesAction(), "glasses only go on top");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drinksHaveTheirColours(GameTestHelper helper) {
        helper.assertTrue(Drinkware.colorOf(Fermentation.RED_WINE.get()) == 0x7A1029, "red wine is red");
        helper.assertTrue(Drinkware.colorOf(Brewing.STOUT.get()) == 0x2B1608, "stout is nearly black");
        helper.assertTrue(Drinkware.colorOf(Spirits.GIN.get()) == 0xE8F2F0, "gin is clear");
        helper.assertTrue(Drinkware.colorOf(Items.APPLE) == 0xD8A040, "anything else is a golden amber");
        ItemStack example = Drinkware.example(Drinkware.FILLED_MUG.get());
        helper.assertTrue(Drinkware.poured(example) == Brewing.ALE.get() && example.has(DataComponents.FOOD),
                "the tab shows a Mug of Ale");
        helper.succeed();
    }
}
