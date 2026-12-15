package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.CheeseKettleBlockEntity;
import io.github.reiko45.reikosfarming.buffalo.PaddyFieldBlock;
import io.github.reiko45.reikosfarming.buffalo.WallowGoal;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for water buffalo: their rich milk, the Buffalo Plough that turns ground into farmland and mud into Paddy Fields, rice
 * in the paddies, wallowing, and the Cheese Kettle's mozzarella and the burrata made from it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WaterBuffaloTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);
    private static final BlockPos KETTLE = new BlockPos(2, 2, 2);

    private WaterBuffaloTests() {
    }

    // ---- milk

    @GameTest(template = "empty")
    public static void aBuffaloGivesRichBuffaloMilk(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), ANIMAL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(buffalo, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(WaterBuffaloes.BUFFALO_MILK_BUCKET.get()),
                "a bucket on a buffalo fills with buffalo milk, got " + player.getMainHandItem());
        helper.assertTrue(MilkingParlor.milkFrom(buffalo, 0).is(WaterBuffaloes.BUFFALO_MILK_BUCKET.get())
                && MilkingParlor.milkFrom(buffalo, 2).is(WaterBuffaloes.BUFFALO_MILK_BOTTLE.get()),
                "the Milking Machine milks buffalo milk too");
        helper.assertTrue(WaterBuffaloes.milkBucketFor(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1))).is(Items.MILK_BUCKET),
                "a cow still gives milk");

        ItemStack bucket = new ItemStack(WaterBuffaloes.BUFFALO_MILK_BUCKET.get());
        helper.assertTrue(bucket.is(Tags.Items.BUCKETS_MILK) && bucket.is(ModTags.Items.MILK) && bucket.is(WaterBuffaloes.KETTLE_MILK),
                "buffalo milk works wherever milk does");
        // Rich: three butter to a bucket against cow's two, and two balls of mozzarella against one.
        ServerLevel level = helper.getLevel();
        var buffaloButter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(bucket), level);
        var cowButter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(new ItemStack(Items.MILK_BUCKET)), level);
        helper.assertTrue(buffaloButter.isPresent() && buffaloButter.get().value().result().getCount() == 3,
                "a bucket of buffalo milk churns into 3 butter, got " + buffaloButter.map(r -> r.value().result()));
        helper.assertTrue(cowButter.isPresent() && cowButter.get().value().result().getCount() == 2,
                "a bucket of milk still churns into 2, got " + cowButter.map(r -> r.value().result()));
        helper.assertTrue(CheeseKettleBlockEntity.ballsFrom(bucket) == 2 && CheeseKettleBlockEntity.ballsFrom(new ItemStack(Items.MILK_BUCKET)) == 1,
                "buffalo milk makes twice the mozzarella");
        helper.assertTrue(CheeseKettleBlockEntity.ballsFrom(CropQuality.withQuality(new ItemStack(Items.MILK_BUCKET), Quality.GOLD)) == 2,
                "creamy milk makes a ball more");
        helper.succeed();
    }

    // ---- the plough

    @GameTest(template = "empty")
    public static void aBuffaloWearsItsPloughAndPloughsAStripBehindIt(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        WaterBuffaloEntity calf = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), new BlockPos(0, 1, 4));
        calf.setAge(-24000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterBuffaloes.BUFFALO_PLOUGH.get()));
        calf.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(calf.hasPlough(), "a calf is too small for the plough");

        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), new BlockPos(2, 1, 3));
        buffalo.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(buffalo.hasPlough() && player.getMainHandItem().isEmpty(), "a grown buffalo wears the plough");

        // Facing south, its plough's share is a block and a half behind it: a strip three wide, one block north.
        buffalo.setYRot(0.0F);
        buffalo.yBodyRot = 0.0F;
        buffalo.setPos(helper.absoluteVec(new Vec3(2.5, 1.0, 3.5)));
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.MUD);
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.SHORT_GRASS);
        int turned = buffalo.plough(helper.getLevel());
        helper.assertTrue(turned == 3, "it should plough three blocks, ploughed " + turned);
        helper.assertBlockPresent(WaterBuffaloes.PADDY_FIELD.get(), new BlockPos(1, 0, 1));
        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(2, 0, 1));
        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, 1));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 1));

        // Sneaking with shears takes it off again.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.setShiftKeyDown(true);
        buffalo.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(buffalo.hasPlough(), "shears take the plough off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ploughingFloodsGroundBesideWaterAndLeavesCropsBe(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(4, 0, 4), Blocks.WATER);
        helper.assertTrue(WaterBuffaloEntity.till(level, helper.absolutePos(new BlockPos(3, 0, 4)), null, null), "grass beside water ploughs");
        helper.assertBlockPresent(WaterBuffaloes.PADDY_FIELD.get(), new BlockPos(3, 0, 4));
        helper.assertFalse(WaterBuffaloEntity.till(level, helper.absolutePos(new BlockPos(3, 0, 4)), null, null), "a paddy is ploughed already");

        helper.setBlock(new BlockPos(4, 0, 3), Blocks.FARMLAND);
        helper.assertTrue(WaterBuffaloEntity.till(level, helper.absolutePos(new BlockPos(4, 0, 3)), null, null), "farmland by water floods");
        helper.assertBlockPresent(WaterBuffaloes.PADDY_FIELD.get(), new BlockPos(4, 0, 3));

        helper.setBlock(new BlockPos(1, 0, 1), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WHEAT);
        helper.assertFalse(WaterBuffaloEntity.till(level, helper.absolutePos(new BlockPos(1, 0, 1)), null, null), "a crop stops the plough");
        helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        helper.assertFalse(WaterBuffaloEntity.till(level, helper.absolutePos(new BlockPos(0, 0, 0)), null, null), "stone doesn't plough");
        helper.succeed();
    }

    // ---- paddies

    @GameTest(template = "empty")
    public static void onlyRiceGrowsInAPaddyAndFaster(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        BlockPos paddy = new BlockPos(2, 0, 2);
        helper.setBlock(paddy, WaterBuffaloes.PADDY_FIELD.get());
        ServerLevel level = helper.getLevel();
        BlockPos above = helper.absolutePos(paddy.above());
        helper.assertTrue(SakeBrewing.RICE_CROP.get().defaultBlockState().canSurvive(level, above), "rice grows in a paddy");
        helper.assertFalse(Blocks.WHEAT.defaultBlockState().canSurvive(level, above), "wheat doesn't");
        BlockState state = helper.getBlockState(paddy);
        helper.assertTrue(state.getValue(PaddyFieldBlock.MOISTURE) == PaddyFieldBlock.MAX_MOISTURE, "a paddy is always wet");

        helper.setBlock(paddy.above(), SakeBrewing.RICE_CROP.get());
        BlockState rice = helper.getBlockState(paddy.above());
        double was = Config.PADDY_GROWTH_CHANCE.get();
        try {
            Config.PADDY_GROWTH_CHANCE.set(1.0);
            helper.assertTrue(CommonHooks.canCropGrow(level, above, rice, false), "rice in a paddy grows when it otherwise wouldn't");
            Config.PADDY_GROWTH_CHANCE.set(0.0);
            helper.assertFalse(CommonHooks.canCropGrow(level, above, rice, false), "without the boost it's up to its own roll");
        } finally {
            Config.PADDY_GROWTH_CHANCE.set(was);
        }

        // Trampling does it no harm.
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), new BlockPos(0, 1, 0));
        state.getBlock().fallOn(level, state, helper.absolutePos(paddy), buffalo, 4.0F);
        helper.assertBlockPresent(WaterBuffaloes.PADDY_FIELD.get(), paddy);
        helper.succeed();
    }

    // ---- wallowing

    @GameTest(template = "empty")
    public static void aBuffaloIsHappierForADailyWallow(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), ANIMAL);
        long now = level.getGameTime();
        buffalo.setLastWallow(now);
        float wallowed = AnimalCare.moodTarget(level, buffalo);
        buffalo.setLastWallow(now - AnimalCare.DAY - 1);
        helper.assertFalse(buffalo.hadAWallowToday(), "a day since its last wallow");
        helper.assertTrue(buffalo.wantsAWallow(), "it wants a wallow");
        float dry = AnimalCare.moodTarget(level, buffalo);
        helper.assertTrue(wallowed - dry == 20.0F, "a wallow should lift its mood by 20, got " + wallowed + " and " + dry);

        // It finds mud to wallow in.
        BlockPos mud = new BlockPos(4, 0, 4);
        helper.setBlock(mud, Blocks.MUD);
        BlockPos found = WallowGoal.findWallow(level, buffalo.blockPosition());
        helper.assertTrue(helper.absolutePos(mud.above()).equals(found), "it should head for the mud, found " + found);

        // Standing in mud, it wallows.
        helper.setBlock(ANIMAL.below(), Blocks.MUD);
        helper.succeedWhen(() -> helper.assertTrue(buffalo.hadAWallowToday(), "standing in mud, it should wallow"));
    }

    // ---- cheese

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theCheeseKettleSetsMilkIntoCurdsAndStretchesThemIntoMozzarella(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        helper.setBlock(KETTLE.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(KETTLE, WaterBuffaloes.CHEESE_KETTLE.get());
        CheeseKettleBlockEntity kettle = helper.getBlockEntity(KETTLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterBuffaloes.BUFFALO_MILK_BUCKET.get()));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(kettle.buckets() == 1 && player.getMainHandItem().is(Items.BUCKET), "the milk pours in and the bucket comes back");
        helper.assertTrue(kettle.pour(new ItemStack(Items.MILK_BUCKET)), "cow's milk goes in too");
        helper.assertTrue(kettle.balls() == 3, "a bucket of each makes 3 Mozzarella, makes " + kettle.balls());
        helper.assertFalse(kettle.sour(new ItemStack(Items.SUGAR)), "sugar doesn't sour milk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Fermentation.VINEGAR.get()));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(kettle.isSoured() && player.getMainHandItem().isEmpty(), "vinegar sours it");

        int curdTime = Config.CHEESE_KETTLE_CURD_TIME.get();
        Config.CHEESE_KETTLE_CURD_TIME.set(20);
        helper.succeedWhen(() -> {
            helper.assertTrue(kettle.hasCurds(), "over the fire the curds should set, " + kettle.setPercent() + "%");
            Config.CHEESE_KETTLE_CURD_TIME.set(curdTime);
            helper.assertFalse(kettle.pour(new ItemStack(Items.MILK_BUCKET)), "no more milk once it's curds");
            ItemStack mozzarella = ItemStack.EMPTY;
            for (int pull = 1; pull <= WaterBuffaloes.stretches(); pull++) {
                mozzarella = kettle.stretch();
                helper.assertTrue(pull == WaterBuffaloes.stretches() || mozzarella.isEmpty(), "it takes every pull to stretch");
            }
            helper.assertTrue(mozzarella.is(WaterBuffaloes.MOZZARELLA.get()) && mozzarella.getCount() == 3,
                    "the curds stretch into 3 Mozzarella, got " + mozzarella);
            helper.assertTrue(kettle.buckets() == 0 && !kettle.hasCurds(), "the kettle is empty again");
            helper.assertTrue(mozzarella.is(ModTags.Items.CHEESE), "Mozzarella is cheese");
        });
    }

    @GameTest(template = "empty")
    public static void mozzarellaMakesBurrataAndAMargherita(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack mozzarella = new ItemStack(WaterBuffaloes.MOZZARELLA.get());
        CraftingInput input = CraftingInput.of(2, 2, List.of(mozzarella.copy(), mozzarella.copy(),
                new ItemStack(WaterBuffaloes.BUFFALO_MILK_BUCKET.get()), ItemStack.EMPTY));
        var burrata = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(burrata.isPresent(), "two Mozzarella and buffalo milk make burrata");
        ItemStack made = burrata.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(made.is(WaterBuffaloes.BURRATA.get()) && made.getCount() == 2, "two Burrata, got " + made);
        helper.assertTrue(burrata.get().value().getRemainingItems(input).stream().anyMatch(stack -> stack.is(Items.BUCKET)),
                "the bucket comes back");
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("raw_margherita_pizza")).isPresent(), "a Margherita pizza recipe");
        helper.assertTrue(Hearth.Pizza.MARGHERITA.block().get() != null && Hearth.Pizza.MARGHERITA.raw().get() != null, "a Margherita pizza");
        helper.succeed();
    }

    // ---- breeding

    @GameTest(template = "empty")
    public static void buffaloBreedOnTheirOwnFood(GameTestHelper helper) {
        floor(helper, Blocks.GRASS_BLOCK);
        WaterBuffaloEntity buffalo = helper.spawnWithNoFreeWill(WaterBuffaloes.ENTITY.get(), ANIMAL);
        helper.assertTrue(buffalo.isFood(new ItemStack(Items.WHEAT)) && buffalo.isFood(new ItemStack(Items.SUGAR_CANE)),
                "buffalo eat wheat and sugar cane");
        helper.assertTrue(buffalo.isFood(new ItemStack(SakeBrewing.RICE.get())), "and rice");
        helper.assertFalse(buffalo.isFood(new ItemStack(Items.CARROT)), "not carrots");
        WaterBuffaloEntity calf = buffalo.getBreedOffspring(helper.getLevel(), buffalo);
        helper.assertTrue(calf != null && calf.getType() == WaterBuffaloes.ENTITY.get(), "two buffalo have a calf");
        helper.succeed();
    }

    // ---- helpers

    private static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), block);
            }
        }
    }
}
