package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.herbs.ChamomileTeaItem;
import io.github.reiko45.reikosfarming.herbs.DryingHookBlockEntity;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.herbs.HerbalRemedyItem;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for herb drying: the Drying Hook hanging from a ceiling, the herbs and flowers that dry on it, and what they make:
 * Chamomile Tea and the Herbal Remedy for farm animals.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HerbDryingTests {
    private static final BlockPos HOOK = new BlockPos(2, 2, 2);
    private static final BlockPos CEILING = HOOK.above();

    private HerbDryingTests() {
    }

    // --- The hook

    @GameTest(template = "empty")
    public static void hookHangsOnlyFromACeiling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos hook = helper.absolutePos(HOOK);
        helper.assertFalse(HerbDrying.DRYING_HOOK.get().defaultBlockState().canSurvive(level, hook), "a hook needs something to hang from");
        helper.setBlock(CEILING, Blocks.OAK_FENCE);
        helper.assertTrue(HerbDrying.DRYING_HOOK.get().defaultBlockState().canSurvive(level, hook), "a fence post holds a hook up");
        helper.setBlock(CEILING, Blocks.OAK_PLANKS);
        helper.assertTrue(HerbDrying.DRYING_HOOK.get().defaultBlockState().canSurvive(level, hook), "so does a plank ceiling");

        // Taking the ceiling away drops the hook and everything tied to it.
        DryingHookBlockEntity hookEntity = placeHook(helper);
        hookEntity.place(new ItemStack(Items.OXEYE_DAISY));
        hookEntity.place(new ItemStack(Items.DANDELION));
        helper.setBlock(CEILING, Blocks.AIR);
        helper.assertBlockNotPresent(HerbDrying.DRYING_HOOK.get(), HOOK);
        helper.assertItemEntityPresent(Items.OXEYE_DAISY, HOOK, 2.0);
        helper.assertItemEntityPresent(Items.DANDELION, HOOK, 2.0);
        helper.assertItemEntityPresent(HerbDrying.DRYING_HOOK_ITEM.get(), HOOK, 2.0);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herbsAndFlowersDryOnTheHook(GameTestHelper helper) {
        DryingHookBlockEntity hook = placeHook(helper);
        assertHangsInto(helper, hook, new ItemStack(Items.OXEYE_DAISY), HerbDrying.DRIED_CHAMOMILE.get());
        assertHangsInto(helper, hook, new ItemStack(Items.DANDELION), Drying.DRIED_HERBS.get());
        assertHangsInto(helper, hook, new ItemStack(Items.CORNFLOWER), Drying.DRIED_HERBS.get());
        assertHangsInto(helper, hook, new ItemStack(Items.AZURE_BLUET), Drying.DRIED_HERBS.get());
        assertHangsInto(helper, hook, SpiceGardenTests.firstIn(ModTags.Items.crop("tealeaf")), TeaAndCoffee.DRIED_TEA_LEAVES.get());
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            assertHangsInto(helper, hook, SpiceGardenTests.firstIn(ModTags.Items.crop("spiceleaf")), Drying.DRIED_HERBS.get());
            assertHangsInto(helper, hook, SpiceGardenTests.firstIn(ModTags.Items.crop("nettles")), Drying.DRIED_HERBS.get());
        }
        // A hook is for bunches of herbs: fruit and grain go on a Drying Rack.
        helper.assertFalse(hook.canDry(new ItemStack(Items.WHEAT)), "wheat doesn't hang on a hook");
        helper.assertFalse(hook.canDry(new ItemStack(Items.APPLE)), "nor do apples");
        helper.assertFalse(hook.place(new ItemStack(Items.KELP)), "nor kelp");
        helper.assertFalse(hook.canDry(new ItemStack(HerbDrying.DRIED_CHAMOMILE.get())), "dried chamomile doesn't dry again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hungHerbsDryAtOneSteadyPace(GameTestHelper helper) {
        DryingHookBlockEntity hook = placeHook(helper);
        helper.assertTrue(hook.currentSpeed() == 1, "a hook dries at a steady pace, got " + hook.currentSpeed());
        // No fire below hurries it along, unlike on a rack.
        helper.setBlock(HOOK.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.assertTrue(hook.currentSpeed() == 1, "a campfire below shouldn't speed up a hook, got " + hook.currentSpeed());
        helper.setBlock(HOOK.below(), Blocks.AIR);

        for (int i = 0; i < DryingRackBlockEntity.SLOTS; i++) {
            helper.assertTrue(hook.place(new ItemStack(Items.OXEYE_DAISY)), "bunch " + i + " should go on the hook");
        }
        helper.assertFalse(hook.place(new ItemStack(Items.OXEYE_DAISY)), "a fifth bunch shouldn't fit");
        int time = hangingTime(helper, hook, new ItemStack(Items.OXEYE_DAISY));
        helper.assertTrue(time == 1800, "herbs hang for a minute and a half, got " + time);
        hook.dry(time - DryingRackBlockEntity.STEP);
        helper.assertTrue(hook.dryingCount() == 4 && hook.takeDried().isEmpty(), "nothing should be dry yet");
        hook.dry(DryingRackBlockEntity.STEP);
        helper.assertTrue(hook.driedCount() == 4, "all four bunches should be dry now, " + hook.driedCount());
        List<ItemStack> dried = hook.takeDried();
        helper.assertTrue(dried.size() == 4 && dried.stream().allMatch(stack -> stack.is(HerbDrying.DRIED_CHAMOMILE.get())),
                "four Dried Chamomile should come down, got " + dried);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickTiesBunchesOnAndTakesThemDown(GameTestHelper helper) {
        DryingHookBlockEntity hook = placeHook(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OXEYE_DAISY, 3));
        helper.useBlock(HOOK, player);
        helper.useBlock(HOOK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "two clicks should tie two daisies on the hook");
        helper.assertTrue(hook.dryingCount() == 2, "two should be drying, " + hook.dryingCount());

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        helper.useBlock(HOOK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && hook.dryingCount() == 2, "wheat shouldn't go on a hook");

        hook.dry(hangingTime(helper, hook, new ItemStack(Items.OXEYE_DAISY)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(HOOK, player);
        helper.assertTrue(player.getInventory().countItem(HerbDrying.DRIED_CHAMOMILE.get()) == 2,
                "an empty hand should take the Dried Chamomile down");
        helper.assertTrue(hook.freeSlot() == 0, "the hook should be bare again");

        player.getInventory().clearContent();
        helper.assertTrue(hook.place(new ItemStack(Items.DANDELION)), "a dandelion should go on the hook");
        player.setShiftKeyDown(true);
        helper.useBlock(HOOK, player);
        helper.assertTrue(hook.dryingCount() == 0 && player.getInventory().countItem(Items.DANDELION) == 1,
                "sneaking should take down what is still drying too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersTieBunchesOnAndTakeDriedOnesDown(GameTestHelper helper) {
        DryingHookBlockEntity hook = placeHook(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HOOK), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the hook");
        ItemStack rest = handler.insertItem(0, new ItemStack(Items.CORNFLOWER, 3), false);
        helper.assertTrue(rest.getCount() == 2 && hook.items().get(0).is(Items.CORNFLOWER), "one bunch per spot should go on");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT), false).getCount() == 1, "wheat shouldn't go on");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper shouldn't take a bunch before it's dry");
        hook.dry(hangingTime(helper, hook, new ItemStack(Items.CORNFLOWER)));
        ItemStack out = handler.extractItem(0, 1, false);
        helper.assertTrue(out.is(Drying.DRIED_HERBS.get()), "a hopper should take the Dried Herbs down, got " + out);
        helper.succeed();
    }

    // --- What dried herbs make

    @GameTest(template = "empty")
    public static void herbalRemedyHealsHurtFarmAnimals(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HerbDrying.HERBAL_REMEDY.get()));

        // A healthy cow doesn't need it, and the remedy isn't used up.
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND) == InteractionResult.PASS, "a healthy cow shouldn't take it");
        helper.assertTrue(player.getMainHandItem().is(HerbDrying.HERBAL_REMEDY.get()), "the remedy should stay in hand");

        cow.setHealth(cow.getMaxHealth() / 2);
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(), "a hurt cow should take the remedy");
        MobEffectInstance regeneration = cow.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regeneration != null && regeneration.getAmplifier() == 1
                && regeneration.getDuration() == HerbalRemedyItem.REGENERATION_TICKS, "the cow should get Regeneration II, got " + regeneration);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle should come back, got " + player.getMainHandItem());

        // One dose at a time, and only for animals.
        helper.assertFalse(HerbalRemedyItem.heal(cow), "a cow that's already getting better doesn't need a second dose");
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(3, 1, 3));
        villager.setHealth(villager.getMaxHealth() / 2);
        helper.assertFalse(HerbalRemedyItem.heal(villager), "the remedy is for animals, not villagers");
        cow.discard();
        villager.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void herbalRemedyCuresSickFarmAnimals(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(HerbDrying.HERBAL_REMEDY.get()).is(AnimalCare.MEDICINE), "the Herbal Remedy is animal medicine");
        helper.assertTrue(new ItemStack(AnimalCare.ANIMAL_TONIC.get()).is(AnimalCare.MEDICINE), "alongside the Animal Tonic");
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        AnimalCare.setSick(cow, true);
        cow.setHealth(cow.getMaxHealth() / 2);
        helper.assertTrue(AnimalCare.isSick(cow), "the cow should be sick");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HerbDrying.HERBAL_REMEDY.get(), 2));
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(), "a sick cow should take the remedy");
        helper.assertFalse(AnimalCare.isSick(cow), "the remedy should cure the cow");
        helper.assertTrue(player.getMainHandItem().is(HerbDrying.HERBAL_REMEDY.get()) && player.getMainHandItem().getCount() == 1,
                "one remedy should be used, " + player.getMainHandItem());
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "and its bottle should come back");
        // Curing comes first: the cure takes the dose, so the cow isn't healed by the same one.
        helper.assertFalse(cow.hasEffect(MobEffects.REGENERATION), "one dose cures; a second one heals");
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(), "the cured cow is still hurt, so it takes another");
        helper.assertTrue(cow.hasEffect(MobEffects.REGENERATION), "the second dose should start healing it");
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the last bottle should come back in hand");
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chamomileTeaSoothesOnlyHarmfulEffects(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600));
        ItemStack tea = new ItemStack(HerbDrying.CHAMOMILE_TEA.get());
        tea.finishUsingItem(helper.getLevel(), player);
        helper.assertFalse(player.hasEffect(MobEffects.POISON), "Chamomile Tea should soothe away poison");
        helper.assertFalse(player.hasEffect(MobEffects.CONFUSION), "and nausea");
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "but leave Speed alone, unlike milk");
        helper.assertTrue(ChamomileTeaItem.soothe(player) == 0, "nothing harmful should be left");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void driedHerbsBrewTeaAndRemedies(GameTestHelper helper) {
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        SpiceGardenTests.assertCrafts(helper, List.of(water, new ItemStack(HerbDrying.DRIED_CHAMOMILE.get()),
                new ItemStack(Drying.DRIED_HERBS.get())), HerbDrying.HERBAL_REMEDY.get(), 1);

        ItemStack chamomile = new ItemStack(HerbDrying.DRIED_CHAMOMILE.get());
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        if (foodCore) {
            SpiceGardenTests.assertCrafts(helper, List.of(SpiceGardenTests.firstIn(ModTags.Items.TOOL_POT), chamomile, chamomile.copy(),
                    new ItemStack(Items.HONEY_BOTTLE), SpiceGardenTests.firstIn(ModTags.Items.WATER)), HerbDrying.CHAMOMILE_TEA.get(), 2);
        } else {
            SpiceGardenTests.assertCrafts(helper, List.of(chamomile, chamomile.copy(), new ItemStack(Items.HONEY_BOTTLE),
                    new ItemStack(Items.WATER_BUCKET)), HerbDrying.CHAMOMILE_TEA.get(), 2);
        }
        var recipes = helper.getLevel().getRecipeManager();
        helper.assertFalse(recipes.byKey(ReikosFarming.id(foodCore ? "cooking/chamomile_tea" : "cooking/chamomile_tea_harvestcraft")).isPresent(),
                "only one Chamomile Tea recipe should load");
        helper.assertTrue(recipes.byKey(ReikosFarming.id("drying_hook")).isPresent(), "the Drying Hook recipe should load");
        helper.assertTrue(recipes.getAllRecipesFor(HerbDrying.HANGING_TYPE.get()).size() >= 3
                && recipes.getAllRecipesFor(HerbDrying.HANGING_TYPE.get()).stream().allMatch(holder -> holder.value().isSpecial()),
                "the hanging recipes should load and stay out of the recipe book");
        helper.succeed();
    }

    // --- Helpers

    private static DryingHookBlockEntity placeHook(GameTestHelper helper) {
        helper.setBlock(CEILING, Blocks.OAK_PLANKS);
        helper.setBlock(HOOK, HerbDrying.DRYING_HOOK.get());
        return helper.getBlockEntity(HOOK);
    }

    private static int hangingTime(GameTestHelper helper, DryingHookBlockEntity hook, ItemStack stack) {
        var recipe = hook.recipeFor(stack);
        helper.assertTrue(recipe.isPresent(), stack + " should have a hanging recipe");
        return recipe.get().value().getCookingTime();
    }

    /** Ties {@code input} on a bare hook, dries it all the way and checks what it became, then clears the hook. */
    private static void assertHangsInto(GameTestHelper helper, DryingHookBlockEntity hook, ItemStack input, Item expected) {
        hook.takeAll();
        helper.assertFalse(input.isEmpty(), "there should be something to hang that dries into " + BuiltInRegistries.ITEM.getKey(expected));
        String name = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
        helper.assertTrue(hook.place(input.copy()), name + " should hang on the hook");
        hook.dry(hangingTime(helper, hook, input));
        ItemStack dried = hook.items().get(0);
        helper.assertTrue(dried.is(expected), name + " should dry into " + BuiltInRegistries.ITEM.getKey(expected) + ", got " + dried);
        hook.takeAll();
    }
}
