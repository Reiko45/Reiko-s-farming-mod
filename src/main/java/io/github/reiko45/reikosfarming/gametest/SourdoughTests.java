package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.sourdough.SourdoughStarterBlock;
import io.github.reiko45.reikosfarming.sourdough.SourdoughStarterBlockEntity;
import io.github.reiko45.reikosfarming.sourdough.StarterState;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Sourdough Starter (feeding it, its levain, keeping it alive) and what its levain bakes into. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SourdoughTests {
    private static final BlockPos STARTER = new BlockPos(2, 2, 2);

    private SourdoughTests() {
    }

    private static SourdoughStarterBlockEntity starter(GameTestHelper helper) {
        helper.setBlock(STARTER.below(), Blocks.STONE);
        helper.setBlock(STARTER, Sourdough.STARTER.get());
        return helper.getBlockEntity(STARTER);
    }

    /** Lets a rise pass (a little over one, in the warm). */
    private static void rise(SourdoughStarterBlockEntity starter) {
        starter.age(StarterState.riseTime() + 20, false);
    }

    /** A starter that has woken and been fed, and has just risen. */
    private static SourdoughStarterBlockEntity risenStarter(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = starter(helper);
        starter.setState(new StarterState(StarterState.riseTime(), StarterState.wakeFeedings(), 0, false));
        return starter;
    }

    @GameTest(template = "empty")
    public static void aNewStarterWakesAfterThreeFeeds(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = starter(helper);
        helper.assertTrue(starter.state().equals(StarterState.NEW), "a starter set down from the creative tab is newly mixed");
        helper.assertFalse(starter.feed(), "newly mixed, it can't be fed until it has risen");
        helper.assertTrue(starter.scoop().isEmpty(), "and gives no levain");
        rise(starter);
        helper.assertTrue(starter.feed(), "risen, it can be fed (second feed)");
        helper.assertTrue(starter.state().look() == StarterState.Look.NEW, "it's still waking");
        rise(starter);
        helper.assertTrue(starter.scoop().isEmpty(), "a waking starter gives no levain even once it has risen");
        helper.assertTrue(starter.feed(), "third feed");
        helper.assertTrue(starter.state().awake() && starter.state().look() == StarterState.Look.RISING, "now it's awake and rising, is "
                + starter.state().look());
        helper.assertBlockProperty(STARTER, SourdoughStarterBlock.LOOK, StarterState.Look.RISING);
        rise(starter);
        helper.assertBlockProperty(STARTER, SourdoughStarterBlock.LOOK, StarterState.Look.RISEN);
        ItemStack levain = starter.scoop();
        helper.assertTrue(levain.is(Sourdough.LEVAIN.get()), "risen, it gives a scoop of Levain");
        helper.assertTrue(starter.scoop().isEmpty() && starter.state().look() == StarterState.Look.SPENT, "just the one, until it's fed again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void feedingAndScoopingByHand(GameTestHelper helper) {
        risenStarter(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(STARTER, player);
        helper.assertTrue(player.getInventory().countItem(Sourdough.LEVAIN.get()) == 1, "an empty hand takes the Levain");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MillTests.flour(), 3));
        helper.useBlock(STARTER, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "feeding it takes a flour");
        helper.useBlock(STARTER, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "it won't eat again while it's rising");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS));
        helper.useBlock(STARTER, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "seeds don't feed it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anEstablishedStarterGivesTwoScoops(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = starter(helper);
        starter.setState(new StarterState(StarterState.riseTime(), 10, 0, false));
        helper.assertTrue(starter.state().established(), "fed ten times, it's established");
        helper.assertFalse(starter.scoop().isEmpty() || starter.scoop().isEmpty(), "it gives two scoops a rise");
        helper.assertTrue(starter.scoop().isEmpty(), "but not three");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void leftUnfedItGoesHungryThenDies(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = risenStarter(helper);
        starter.age(StarterState.hungryTime(), false);
        helper.assertTrue(starter.state().look() == StarterState.Look.HUNGRY, "a day unfed, it's hungry, is " + starter.state().look());
        helper.assertTrue(starter.scoop().isEmpty(), "a hungry starter gives no levain");
        helper.assertTrue(starter.feed(), "a feed brings it back");
        rise(starter);
        helper.assertTrue(starter.state().canScoop(), "and it rises again");

        starter.age((int) StarterState.deathTime(), false);
        helper.assertTrue(starter.state().dead() && starter.state().look() == StarterState.Look.DEAD, "left too long, it dies");
        helper.assertFalse(starter.feed(), "a dead starter can't be fed");
        helper.assertBlockProperty(STARTER, SourdoughStarterBlock.LOOK, StarterState.Look.DEAD);
        // Broken, a dead starter leaves just its glass jar.
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(STARTER);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, starter);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Canning.GLASS_JAR.get()), "a dead starter leaves its jar, got " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theColdSlowsItDown(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = risenStarter(helper);
        starter.age(StarterState.hungryTime(), true);
        helper.assertTrue(starter.state().look() == StarterState.Look.RISEN, "somewhere cold, a day is only a quarter of one");
        starter.age(StarterState.hungryTime() * 3, true);
        helper.assertTrue(starter.state().hungry(), "four days in the cold make it hungry");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void itKeepsItsNameAndHowItsDoingWhenPickedUp(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = starter(helper);
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(STARTER);
        ItemStack named = new ItemStack(Sourdough.STARTER_ITEM.get());
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Clint Yeastwood"));
        named.set(Sourdough.STARTER_STATE.get(), new StarterState(StarterState.riseTime(), 12, 0, false));
        level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(abs, Sourdough.STARTER.get().defaultBlockState(), Block.UPDATE_ALL);
        starter = helper.getBlockEntity(STARTER);
        starter.applyComponentsFromItemStack(named);
        helper.assertTrue(starter.state().feedings() == 12 && "Clint Yeastwood".equals(starter.displayName().getString()),
                "set down, it should be Clint Yeastwood, fed 12 times, is " + starter.displayName().getString() + " " + starter.state());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, starter);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Sourdough.STARTER_ITEM.get()), "a living starter drops itself, got " + drops);
        ItemStack dropped = drops.get(0);
        helper.assertTrue(dropped.getOrDefault(Sourdough.STARTER_STATE.get(), StarterState.NEW).feedings() == 12,
                "and keeps how it's doing, got " + dropped.get(Sourdough.STARTER_STATE.get()));
        helper.assertTrue("Clint Yeastwood".equals(dropped.getHoverName().getString()), "and its name, got " + dropped.getHoverName().getString());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedItAndTakeItsLevain(GameTestHelper helper) {
        SourdoughStarterBlockEntity starter = risenStarter(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STARTER), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the starter");
        helper.assertTrue(handler.insertItem(0, new ItemStack(MillTests.flour()), false).getCount() == 1,
                "a hopper doesn't feed a risen starter with levain waiting");
        ItemStack levain = handler.extractItem(1, 1, false);
        helper.assertTrue(levain.is(Sourdough.LEVAIN.get()), "a hopper takes the Levain, got " + levain);
        helper.assertTrue(handler.insertItem(0, new ItemStack(MillTests.flour(), 4), false).getCount() == 3, "then feeds it one flour");
        helper.assertTrue(starter.state().rising(), "and it rises again");
        helper.assertTrue(handler.extractItem(1, 1, false).isEmpty(), "with nothing to take while it rises");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aStarterIsMixedInAGlassJar(GameTestHelper helper) {
        ItemStack mixed = CulturedDairyTests.craft(helper.getLevel(), new ItemStack(Canning.GLASS_JAR.get()), new ItemStack(MillTests.flour()),
                new ItemStack(Items.WATER_BUCKET));
        helper.assertTrue(mixed.is(Sourdough.STARTER_ITEM.get()), "a glass jar, flour and water make a Sourdough Starter, got " + mixed);
        helper.succeed();
    }

    // --- Baking

    @GameTest(template = "empty")
    public static void levainBakesLoavesBagelsAndPretzels(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack levain = new ItemStack(Sourdough.LEVAIN.get());
        ItemStack flour = new ItemStack(MillTests.flour());
        assertBakes(helper, level, Sourdough.SOURDOUGH_LOAF.get(), 2, levain, flour, flour);
        assertBakes(helper, level, Sourdough.SEEDED_SOURDOUGH.get(), 2, levain, flour, flour, new ItemStack(Items.PUMPKIN_SEEDS));
        assertBakes(helper, level, Sourdough.CHEESE_SOURDOUGH.get(), 2, levain, flour, flour, new ItemStack(Dairy.AGED_CHEESE.get()));
        assertBakes(helper, level, Sourdough.BAGEL.get(), 3, levain, flour, new ItemStack(Items.SUGAR));
        Item pretzel = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "softpretzelitem") : Sourdough.SOFT_PRETZEL.get();
        assertBakes(helper, level, pretzel, 3, levain, flour, new ItemStack(CulturedDairyTests.butterItem()));

        ItemStack bagel = CulturedDairyTests.craft(level, new ItemStack(Sourdough.BAGEL.get()), new ItemStack(Smokehouse.SMOKED_SALMON.get()),
                new ItemStack(CulturedDairy.SOUR_CREAM.get()));
        helper.assertTrue(bagel.is(Sourdough.SMOKED_SALMON_BAGEL.get()), "a bagel, smoked salmon and sour cream make a Smoked Salmon Bagel");
        helper.succeed();
    }

    private static void assertBakes(GameTestHelper helper, ServerLevel level, Item result, int count, ItemStack... ingredients) {
        ItemStack baked = OvenRecipes.find(level, CulturedDairyTests.ovenSlots(ingredients), 1).map(match -> match.bake().result())
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(baked.is(result) && baked.getCount() == count, "should bake " + count + " " + result + ", got " + baked);
    }

    private static final TagKey<Item> C_BREAD = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "bread"));

    @GameTest(template = "empty")
    public static void sourdoughIsBreadForKvassAndSandwiches(GameTestHelper helper) {
        for (var loaf : Sourdough.LOAVES) {
            ItemStack stack = new ItemStack(loaf.get());
            helper.assertTrue(stack.is(Tags.Items.FOODS_BREAD) && stack.is(C_BREAD),
                    loaf.getId() + " should be bread");
            helper.assertTrue(stack.is(KombuchaAndKvass.KVASS_BREADS), loaf.getId() + " should ferment into kvass");
        }
        helper.assertTrue(new ItemStack(Sourdough.BAGEL.get()).is(Tags.Items.FOODS_BREAD), "bagels are bread too");
        helper.succeed();
    }
}
