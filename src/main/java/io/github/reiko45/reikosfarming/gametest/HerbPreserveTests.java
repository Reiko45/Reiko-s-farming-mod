package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pepper.Heat;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.preserve.SaltPanBlock;
import io.github.reiko45.reikosfarming.spread.Spreads;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for herb preserves: the Salt Pan, herb oils and vinegars from the Infusion Jar, flavoured salts, seasoning, and pickles. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HerbPreserveTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 1_000_000;

    private HerbPreserveTests() {
    }

    @GameTest(template = "empty")
    public static void saltPanDriesSeawaterIntoSalt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(POS, HerbPreserves.SALT_PAN.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(POS, player);
        helper.assertBlockProperty(POS, SaltPanBlock.STAGE, SaltPanBlock.FULL);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should be emptied into the pan");

        // It dries a step at a time, and only when it's full: three steps and it's salt.
        BlockPos pos = helper.absolutePos(POS);
        for (int i = 0; i < 3; i++) {
            SaltPanBlock.dry(level, pos, level.getBlockState(pos));
        }
        helper.assertBlockProperty(POS, SaltPanBlock.STAGE, SaltPanBlock.SALTED);
        helper.assertTrue(SaltPanBlock.dry(level, pos, level.getBlockState(pos)).getValue(SaltPanBlock.STAGE) == SaltPanBlock.SALTED,
                "salt doesn't dry any further");

        // Raking it up gives the salt and leaves the pan empty.
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(POS, player);
        helper.assertBlockProperty(POS, SaltPanBlock.STAGE, SaltPanBlock.EMPTY);
        int salt = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream()
                .filter(item -> item.getItem().is(HerbPreserves.salt())).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(salt == SaltPanBlock.saltYield(level, pos) && salt >= Config.SALT_PAN_YIELD.get(),
                "the pan should give " + SaltPanBlock.saltYield(level, pos) + " salt, gave " + salt);
        helper.assertTrue(new ItemStack(HerbPreserves.SALT.get()).is(HerbPreserves.C_SALT), "salt is in c:salt");

        // Deserts dry it twice as fast; plains don't.
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(SaltPanBlock.isHotAndDry(biomes.getHolderOrThrow(Biomes.DESERT)), "deserts are hot and dry");
        helper.assertFalse(SaltPanBlock.isHotAndDry(biomes.getHolderOrThrow(Biomes.PLAINS)), "plains aren't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oilAndVinegarSteepWithHerbsInTheJar(GameTestHelper helper) {
        helper.assertTrue(steep(helper, new ItemStack(OilPressing.COOKING_OIL.get()), new ItemStack(KitchenHerbs.BASIL.herb().get()))
                .is(HerbPreserves.BASIL_OIL.get()), "cooking oil and basil make Basil Oil");
        helper.assertTrue(steep(helper, new ItemStack(OilPressing.COOKING_OIL.get()), new ItemStack(Spreads.GARLIC.get()))
                .is(HerbPreserves.GARLIC_OIL.get()), "cooking oil and garlic make Garlic Oil");
        helper.assertTrue(steep(helper, new ItemStack(vinegar()), new ItemStack(KitchenHerbs.MINT.herb().get()))
                .is(HerbPreserves.MINT_VINEGAR.get()), "vinegar and mint make Mint Vinegar");
        helper.assertTrue(steep(helper, new ItemStack(vinegar()), new ItemStack(HotPeppers.JALAPENO.pepper().get()))
                .is(HerbPreserves.CHILI_VINEGAR.get()), "vinegar and a hot pepper make Chili Vinegar");
        helper.assertTrue(HotPeppers.heatOf(new ItemStack(HerbPreserves.CHILI_OIL.get())) == Heat.MEDIUM, "Chili Oil is Medium");
        helper.assertTrue(HotPeppers.heatOf(new ItemStack(HerbPreserves.CHILI_VINEGAR.get())) == Heat.MILD, "Chili Vinegar is Mild");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saltRubbedWithHerbsAndSmoked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item salt = HerbPreserves.SALT.get();
        ItemStack herbSalt = craft(level, List.of(new ItemStack(salt), new ItemStack(salt), new ItemStack(KitchenHerbs.ROSEMARY.herb().get())));
        helper.assertTrue(herbSalt.is(HerbPreserves.HERB_SALT.get()) && herbSalt.getCount() == 2, "two salt and rosemary make two Herb Salt, got "
                + herbSalt);
        ItemStack garlicSalt = craft(level, List.of(new ItemStack(salt), new ItemStack(salt), new ItemStack(Spreads.GARLIC.get())));
        helper.assertTrue(garlicSalt.is(HerbPreserves.GARLIC_SALT.get()), "salt and garlic make Garlic Salt, got " + garlicSalt);
        ItemStack chiliSalt = craft(level, List.of(new ItemStack(salt), new ItemStack(salt), new ItemStack(HotPeppers.HABANERO.pepper().get())));
        helper.assertTrue(chiliSalt.is(HerbPreserves.CHILI_SALT.get()), "salt and a hot pepper make Chili Salt, got " + chiliSalt);
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("smokehouse/smoked_salt")).isPresent(), "salt smokes into Smoked Salt");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seasoningMakesFoodMoreFilling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack oil = new ItemStack(HerbPreserves.BASIL_OIL.get());
        CraftingInput input = CraftingInput.of(2, 2, List.of(oil, new ItemStack(Items.BREAD), new ItemStack(Items.BREAD), new ItemStack(Items.BREAD)));
        RecipeHolder<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
        helper.assertTrue(recipe != null && recipe.id().equals(ReikosFarming.id("seasoning")), "an oil and bread match the seasoning recipe");
        ItemStack seasoned = recipe.value().assemble(input, level.registryAccess());
        helper.assertTrue(seasoned.is(Items.BREAD) && seasoned.getCount() == 3, "three bread seasoned, got " + seasoned);
        FoodProperties plain = new ItemStack(Items.BREAD).get(DataComponents.FOOD);
        FoodProperties food = seasoned.get(DataComponents.FOOD);
        helper.assertTrue(food.nutrition() == plain.nutrition() + Config.SEASONED_NUTRITION.get() && food.saturation() > plain.saturation(),
                "seasoned food fills more: " + plain.nutrition() + " -> " + food.nutrition());
        helper.assertTrue(seasoned.get(HerbPreserves.SEASONED.get()) == HerbPreserves.BASIL_OIL.get(), "it says what it was seasoned with");
        helper.assertTrue(recipe.value().getRemainingItems(input).stream().filter(stack -> stack.is(Items.GLASS_BOTTLE)).count() == 1,
                "the oil's bottle comes back");

        // Salt seasons too; food isn't seasoned twice, nor is a drink.
        helper.assertTrue(craft(level, List.of(new ItemStack(HerbPreserves.SMOKED_SALT.get()), new ItemStack(Items.COOKED_BEEF)))
                .has(HerbPreserves.SEASONED.get()), "Smoked Salt seasons steak");
        helper.assertTrue(craft(level, List.of(oil, seasoned.copyWithCount(1))).isEmpty(), "seasoned food isn't seasoned again");
        helper.assertTrue(craft(level, List.of(oil, new ItemStack(Items.HONEY_BOTTLE))).isEmpty(), "a drink isn't seasoned");

        // The chili ones spice food like a hot sauce.
        CraftingInput chili = CraftingInput.of(2, 1, List.of(new ItemStack(HerbPreserves.CHILI_OIL.get()), new ItemStack(Items.BREAD)));
        RecipeHolder<CraftingRecipe> spicing = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, chili, level).orElse(null);
        helper.assertTrue(spicing != null && spicing.id().equals(ReikosFarming.id("spicing")), "Chili Oil spices food");
        helper.assertTrue(spicing.value().assemble(chili, level.registryAccess()).get(HotPeppers.SPICED.get()) == Heat.MEDIUM,
                "bread spiced with Chili Oil is Medium");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peppersAndGarlicPickleInVinegar(GameTestHelper helper) {
        helper.setBlock(POS, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(POS);
        helper.assertTrue(crock.addIngredient(new ItemStack(HotPeppers.JALAPENO.pepper().get(), 3), false) == 3, "peppers go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_BRINE, "plain peppers want brine, for mash");
        helper.assertTrue(crock.addSeasoning(new ItemStack(vinegar()), false) == 1, "a vinegar goes in beside them");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with a vinegar they pickle, no brine needed");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(HerbPreserves.PICKLED_PEPPERS.get()) && crock.getContents().getCount() == 3,
                "three peppers pickle, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().isEmpty(), "the vinegar is used up");
        crock.takeAll();
        crock.addIngredient(new ItemStack(Spreads.GARLIC.get(), 2), false);
        crock.addSeasoning(new ItemStack(vinegar()), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(HerbPreserves.PICKLED_GARLIC.get()), "garlic pickles, got " + crock.getContents());
        helper.succeed();
    }

    // --- Helpers

    /** HarvestCraft's Vinegar when Food Core is there, otherwise this mod's. */
    private static Item vinegar() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE) ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem")
                : Fermentation.VINEGAR.get();
    }

    /** Steeps one bottle of {@code base} with {@code flavor} in a fresh Infusion Jar, and returns what comes out. */
    private static ItemStack steep(GameTestHelper helper, ItemStack base, ItemStack flavor) {
        helper.setBlock(POS, Liqueurs.INFUSION_JAR.get());
        InfusionJarBlockEntity jar = helper.getBlockEntity(POS);
        jar.takeAll();
        helper.assertTrue(jar.add(base, false) == InfusionJarBlockEntity.Added.SPIRIT, base + " should go in as the base");
        helper.assertTrue(jar.add(flavor, false) == InfusionJarBlockEntity.Added.FLAVOR, flavor + " should go in as the flavor");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.STEEPING, base + " and " + flavor + " should steep");
        jar.steep(LONG_ENOUGH);
        return jar.takeLiqueur();
    }

    private static ItemStack craft(ServerLevel level, List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 4) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(2, 2, grid);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
