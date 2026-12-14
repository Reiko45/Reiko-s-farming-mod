package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakingRecipe;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.cake.BirthdayCakeBlock;
import io.github.reiko45.reikosfarming.cake.CakeDecor;
import io.github.reiko45.reikosfarming.cake.CakeItem;
import io.github.reiko45.reikosfarming.cake.CakeSlice;
import io.github.reiko45.reikosfarming.cake.CakeSliceItem;
import io.github.reiko45.reikosfarming.cake.CakeStandBlockEntity;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.FrostingItem;
import io.github.reiko45.reikosfarming.cake.LayerCakeBlock;
import io.github.reiko45.reikosfarming.cake.LayerCakeBlockEntity;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.cake.WeddingCakeBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for sponges, frosting and the layer, birthday and wedding cakes, eaten a slice at a time or cut on a Cake Stand. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CakeTests {
    private static final BlockPos CAKE = new BlockPos(2, 2, 2);

    private CakeTests() {
    }

    private static boolean named(Component name, String key) {
        return name.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key);
    }

    private static CakeDecor decorAt(GameTestHelper helper) {
        return LayerCakeBlockEntity.decorAt(helper.getLevel(), helper.absolutePos(CAKE));
    }

    private static ItemStack layerCake(CakeDecor decor) {
        ItemStack cake = new ItemStack(Cakes.LAYER_CAKE_ITEM.get());
        cake.set(Cakes.CAKE.get(), decor);
        return cake;
    }

    /** {@code player} sets {@code stack} (a block) down at {@link #CAKE}, on stone. */
    private static void place(GameTestHelper helper, Player player, ItemStack stack) {
        helper.setBlock(CAKE.below(), Blocks.STONE);
        BlockPos at = helper.absolutePos(CAKE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at.below()), Direction.UP, at.below(), false);
        ((BlockItem) stack.getItem()).place(new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
    }

    @GameTest(template = "empty")
    public static void spongesBakeAndAreFrostedIntoLayerAndBirthdayCakes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Each flavour of sponge bakes two in the Bakery Oven from its own ingredients.
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            ResourceLocation id = ReikosFarming.id("baking/" + flavor.id() + "_sponges");
            Optional<RecipeHolder<BakingRecipe>> recipe = level.getRecipeManager().getAllRecipesFor(Bakery.BAKING_TYPE.get()).stream()
                    .filter(holder -> holder.id().equals(id)).findFirst();
            helper.assertTrue(recipe.isPresent(), "there should be a recipe " + id);
            List<ItemStack> ingredients = new ArrayList<>();
            for (Ingredient ingredient : recipe.get().value().ingredients()) {
                ingredients.add(ingredient.getItems()[0].copyWithCount(1));
            }
            ItemStack baked = OvenRecipes.find(level, CulturedDairyTests.ovenSlots(ingredients.toArray(ItemStack[]::new)), 1)
                    .map(match -> match.bake().result()).orElse(ItemStack.EMPTY);
            helper.assertTrue(baked.is(flavor.sponge().get()) && baked.getCount() == 2,
                    "should bake two " + flavor.id() + " sponges from " + ingredients + ", got " + baked);
        }

        // Butter and two sugars whip into two white Frostings; a dye colours one.
        ItemStack butter = new ItemStack(CulturedDairyTests.butterItem());
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack frosting = CulturedDairyTests.craft(level, butter, sugar, sugar);
        helper.assertTrue(frosting.is(Cakes.FROSTING.get()) && frosting.getCount() == 2 && FrostingItem.colorOf(frosting) == DyeColor.WHITE,
                "butter and two sugars make two white Frostings, got " + frosting);
        ItemStack pink = CulturedDairyTests.craft(level, frosting.copyWithCount(1), new ItemStack(Items.PINK_DYE));
        helper.assertTrue(pink.is(Cakes.FROSTING.get()) && FrostingItem.colorOf(pink) == DyeColor.PINK
                        && named(pink.getHoverName(), "item.reikosfarming.frosting.colored"),
                "pink dye makes Pink Frosting, got " + pink + " " + pink.getHoverName().getString());

        // Two sponges of a flavour and a frosting make a layer cake of both; sponges of two flavours make nothing.
        ItemStack chocolate = new ItemStack(SpongeFlavor.CHOCOLATE.sponge().get());
        ItemStack cake = CulturedDairyTests.craft(level, chocolate, chocolate, pink);
        CakeDecor decor = CakeItem.decorOf(cake);
        helper.assertTrue(cake.is(Cakes.LAYER_CAKE_ITEM.get()) && decor.equals(CakeDecor.of(SpongeFlavor.CHOCOLATE).withFrosting(DyeColor.PINK)),
                "a pink chocolate layer cake, got " + cake + " " + decor);
        helper.assertTrue(named(cake.getHoverName(), "block.reikosfarming.layer_cake.flavored"), "named by its flavour: " + cake.getHoverName().getString());
        ItemStack mixed = CulturedDairyTests.craft(level, chocolate, new ItemStack(SpongeFlavor.LEMON.sponge().get()), pink);
        helper.assertTrue(mixed.isEmpty(), "a lemon and a chocolate sponge don't make a cake, got " + mixed);

        // With three candles and sprinkles it's a Birthday Cake, frosted as it was.
        ItemStack candle = new ItemStack(Items.CANDLE);
        ItemStack birthday = CulturedDairyTests.craft(level, cake, candle, candle, candle, new ItemStack(Cakes.SPRINKLES.get()));
        helper.assertTrue(birthday.is(Cakes.BIRTHDAY_CAKE_ITEM.get()) && CakeItem.decorOf(birthday).equals(decor.withSprinkles()),
                "a birthday cake keeps its cake's flavour and frosting, got " + birthday + " " + CakeItem.decorOf(birthday));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aLayerCakeIsSetDownPipedSprinkledAndEatenASliceAtATime(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        CakeDecor decor = CakeDecor.of(SpongeFlavor.LEMON).withFrosting(DyeColor.YELLOW);
        place(helper, player, layerCake(decor));
        helper.assertBlockPresent(Cakes.LAYER_CAKE.get(), CAKE);
        helper.assertTrue(decorAt(helper).equals(decor), "the cake set down keeps its decoration, got " + decorAt(helper));
        helper.assertBlockProperty(CAKE, LayerCakeBlock.TRIM, false);

        // Frosting pipes a border round it in its colour, once.
        player.setItemInHand(InteractionHand.MAIN_HAND, FrostingItem.of(DyeColor.BLUE, 2));
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, LayerCakeBlock.TRIM, true);
        helper.assertTrue(decorAt(helper).trim().equals(Optional.of(DyeColor.BLUE)) && player.getMainHandItem().getCount() == 1,
                "blue frosting pipes a blue border, got " + decorAt(helper) + " with " + player.getMainHandItem() + " left");
        player.setItemInHand(InteractionHand.MAIN_HAND, FrostingItem.of(DyeColor.RED, 1));
        helper.useBlock(CAKE, player);
        helper.assertTrue(decorAt(helper).trim().equals(Optional.of(DyeColor.BLUE)) && player.getMainHandItem().getCount() == 1,
                "a piped cake isn't piped again, got " + decorAt(helper));

        // Sprinkles go over its top.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Cakes.SPRINKLES.get()));
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, LayerCakeBlock.SPRINKLES, true);
        CakeDecor done = decor.withTrim(DyeColor.BLUE).withSprinkles();
        helper.assertTrue(decorAt(helper).equals(done) && player.getMainHandItem().isEmpty(), "sprinkled, got " + decorAt(helper));
        ItemStack picked = Cakes.LAYER_CAKE.get().getCloneItemStack(helper.getLevel(), helper.absolutePos(CAKE), helper.getBlockState(CAKE));
        helper.assertTrue(CakeItem.decorOf(picked).equals(done), "picking the cake keeps how it's decorated, got " + CakeItem.decorOf(picked));

        // It's eaten a slice at a time.
        player.getFoodData().setFoodLevel(6);
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 6 + LayerCakeBlock.NUTRITION,
                "a slice fills " + LayerCakeBlock.NUTRITION + ", food is " + player.getFoodData().getFoodLevel());
        helper.assertTrue(decorAt(helper).equals(done), "the rest of the cake is as it was, got " + decorAt(helper));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void birthdayCandlesAreLitBlownOutForAWishAndComeOutWhenItsCut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CAKE.below(), Blocks.STONE);
        CakeDecor decor = CakeDecor.of(SpongeFlavor.RED_VELVET).withFrosting(DyeColor.PINK).withSprinkles();
        helper.setBlock(CAKE, Cakes.LAYER_CAKE.get().defaultBlockState().setValue(LayerCakeBlock.SPRINKLES, true));
        ((LayerCakeBlockEntity) helper.getBlockEntity(CAKE)).setDecor(decor);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // A candle on a whole layer cake makes it a birthday cake; up to three go on.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CANDLE, 5));
        helper.useBlock(CAKE, player);
        helper.assertBlockPresent(Cakes.BIRTHDAY_CAKE.get(), CAKE);
        helper.assertBlockProperty(CAKE, BirthdayCakeBlock.CANDLES, 1);
        helper.assertBlockProperty(CAKE, BirthdayCakeBlock.SPRINKLES, true);
        helper.assertTrue(decorAt(helper).equals(decor), "the birthday cake is still the red velvet cake, got " + decorAt(helper));
        helper.useBlock(CAKE, player);
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, BirthdayCakeBlock.CANDLES, BirthdayCakeBlock.MAX_CANDLES);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "three candles went on, " + player.getMainHandItem() + " left");

        // Lit, it glows; blown out, it grants a wish, once.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, BirthdayCakeBlock.LIT, true);
        int light = helper.getBlockState(CAKE).getLightEmission(level, helper.absolutePos(CAKE));
        helper.assertTrue(light == 9, "three lit candles give light 9, got " + light);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CAKE, player);
        helper.assertBlockProperty(CAKE, BirthdayCakeBlock.LIT, false);
        boolean wishes = Config.BIRTHDAY_WISH_TICKS.get() > 0;
        helper.assertTrue(player.hasEffect(MobEffects.LUCK) == wishes, "blowing the candles out makes a wish (good luck)");
        player.removeEffect(MobEffects.LUCK);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(CAKE, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CAKE, player);
        helper.assertFalse(player.hasEffect(MobEffects.LUCK), "a cake grants one wish");

        // Cutting it takes the candles out: what's left is the layer cake, a slice gone.
        player.getFoodData().setFoodLevel(6);
        helper.useBlock(CAKE, player);
        helper.assertBlockPresent(Cakes.LAYER_CAKE.get(), CAKE);
        helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
        helper.assertTrue(decorAt(helper).equals(decor), "the cut cake keeps its decoration, got " + decorAt(helper));
        int candles = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CAKE)).inflate(2)).stream()
                .filter(item -> item.getItem().is(Items.CANDLE)).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(candles == 3, "the three candles come out, got " + candles);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 6 + LayerCakeBlock.NUTRITION, "and the slice is eaten");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aWeddingCakeServesTwelveSlicesTierByTier(GameTestHelper helper) {
        helper.setBlock(CAKE.below(), Blocks.STONE);
        helper.setBlock(CAKE, Cakes.WEDDING_CAKE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int[] tiers = new int[WeddingCakeBlock.SLICES];
        for (int served = 0; served < WeddingCakeBlock.SLICES; served++) {
            helper.assertBlockPresent(Cakes.WEDDING_CAKE.get(), CAKE);
            tiers[served] = WeddingCakeBlock.tiers(helper.getBlockState(CAKE).getValue(WeddingCakeBlock.SERVED));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.useBlock(CAKE, player);
            ItemStack slice = player.getMainHandItem();
            CakeSlice of = slice.is(Cakes.CAKE_SLICE.get()) ? CakeSliceItem.sliceOf(slice) : null;
            helper.assertTrue(of != null && of.cake() == Cakes.WEDDING_CAKE_ITEM.get(), "serving hands a slice of wedding cake, got " + slice);
            var food = slice.get(net.minecraft.core.component.DataComponents.FOOD);
            helper.assertTrue(food != null && food.nutrition() == WeddingCakeBlock.NUTRITION, "a slice of wedding cake fills 4, got " + food);
        }
        helper.assertBlockNotPresent(Cakes.WEDDING_CAKE.get(), CAKE);
        helper.assertTrue(tiers[0] == 3 && tiers[2] == 2 && tiers[6] == 1 && tiers[11] == 1,
                "the tiers go top first, got " + java.util.Arrays.toString(tiers));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCakeStandCutsSlicesAndGivesTheRestBack(GameTestHelper helper) {
        helper.setBlock(CAKE.below(), Blocks.STONE);
        helper.setBlock(CAKE, Cakes.CAKE_STAND.get());
        CakeStandBlockEntity stand = helper.getBlockEntity(CAKE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Only cakes go on it.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        helper.useBlock(CAKE, player);
        helper.assertTrue(stand.cake().isEmpty() && player.getMainHandItem().getCount() == 1, "bread doesn't go on a cake stand");

        CakeDecor decor = CakeDecor.of(SpongeFlavor.CARROT).withFrosting(DyeColor.ORANGE).withTrim(DyeColor.WHITE);
        player.setItemInHand(InteractionHand.MAIN_HAND, layerCake(decor));
        helper.useBlock(CAKE, player);
        helper.assertTrue(stand.cake().is(Cakes.LAYER_CAKE_ITEM.get()) && stand.slices() == LayerCakeBlock.SLICES && player.getMainHandItem().isEmpty(),
                "the layer cake goes on whole, got " + stand.cake() + " with " + stand.slices() + " slices");

        // A slice into an empty hand, of the cake as it's decorated.
        helper.useBlock(CAKE, player);
        ItemStack slice = player.getMainHandItem();
        CakeSlice of = slice.is(Cakes.CAKE_SLICE.get()) ? CakeSliceItem.sliceOf(slice) : null;
        helper.assertTrue(of != null && of.cake() == Cakes.LAYER_CAKE_ITEM.get() && of.decor().equals(Optional.of(decor)),
                "a slice of the carrot cake, got " + slice + " of " + of);
        helper.assertTrue(named(slice.getHoverName(), "item.reikosfarming.cake_slice.of"), "named after its cake: " + slice.getHoverName().getString());
        helper.assertTrue(stand.slices() == LayerCakeBlock.SLICES - 1 && stand.bites() == 1, "one slice gone, " + stand.slices() + " left");

        // Taken off (sneaking, empty-handed), it keeps its gap and its decoration, and is set down that way.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(CAKE, player);
        player.setShiftKeyDown(false);
        ItemStack taken = player.getMainHandItem();
        helper.assertTrue(taken.is(Cakes.LAYER_CAKE_ITEM.get()) && stand.cake().isEmpty() && CakeItem.decorOf(taken).equals(decor),
                "the cake comes off the stand as it is, got " + taken);
        helper.setBlock(CAKE, Blocks.AIR);
        place(helper, player, taken);
        helper.assertBlockPresent(Cakes.LAYER_CAKE.get(), CAKE);
        helper.assertBlockProperty(CAKE, CakeBlock.BITES, 1);
        helper.assertTrue(decorAt(helper).equals(decor), "and is set down decorated, got " + decorAt(helper));

        // Vanilla's cake goes on too, cut into its seven slices; the last leaves the stand empty.
        helper.setBlock(CAKE, Cakes.CAKE_STAND.get());
        stand = helper.getBlockEntity(CAKE);
        helper.assertTrue(stand.put(new ItemStack(Items.CAKE)) && stand.slices() == CakeBlock.MAX_BITES + 1, "a cake has seven slices");
        for (int i = 0; i <= CakeBlock.MAX_BITES; i++) {
            ItemStack piece = stand.cutSlice();
            helper.assertTrue(piece.is(Cakes.CAKE_SLICE.get()) && CakeSliceItem.sliceOf(piece).cake() == Items.CAKE, "a slice of cake, got " + piece);
        }
        helper.assertTrue(stand.cake().isEmpty() && stand.cutSlice().isEmpty(), "the last slice leaves the stand empty");
        helper.succeed();
    }
}
