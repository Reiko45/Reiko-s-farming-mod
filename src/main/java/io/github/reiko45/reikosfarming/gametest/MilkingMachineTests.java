package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.CheesePressBlockEntity;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.parlor.MilkingMachineBlock;
import io.github.reiko45.reikosfarming.parlor.MilkingMachineBlockEntity;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the milking parlor: the Milking Machine milking cows and goats into buckets and bottles, resting them, passing
 * the milk down into a Cheese Press, animal care and the Farm Ledger, and Milk Bottles.
 *
 * <p>Like the Shearing Station's tests, these milk with the test's own bounds and clean up in the same tick, so a machine
 * never milks the animals of a neighbouring test.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MilkingMachineTests {
    /** One up, so a Cheese Press fits under it; it reaches a block down to the animals. */
    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);
    private static final BlockPos COW = new BlockPos(1, 1, 1);

    private MilkingMachineTests() {
    }

    @GameTest(template = "empty")
    public static void machineMilksACowIntoABucket(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 2));
        Cow cow = helper.spawn(EntityType.COW, COW);

        Animal milked = machine.milkOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(milked == cow, "the machine should milk the cow");
        List<ItemStack> milk = machine.milk();
        helper.assertTrue(milk.size() == 1 && milk.getFirst().is(Items.MILK_BUCKET), "a bucket of milk should wait in it, got " + milk);
        helper.assertValueEqual(machine.buckets(), 1, "empty buckets left");
        helper.assertValueEqual(helper.getBlockState(MACHINE).getValue(MilkingMachineBlock.MILK), 1, "a milk can should stand beside it");
        helper.assertValueEqual(MilkingParlor.ticksUntilMilk(cow), (long) Config.COW_MILK_REST_TIME.get(),
                "a cow the machine milked should rest for cowMilkRestTime");
        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == null, "a resting cow isn't milked again");
        helper.assertTrue(machine.hoseTarget() == cow, "the hose should be on the cow");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void handMilkingCowsIsAsBefore(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 1));
        Cow cow = helper.spawn(EntityType.COW, COW);
        machine.milkOne(helper.getLevel(), helper.getBounds());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));

        player.interactOn(cow, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET), "a resting cow still gives milk by hand, as in vanilla");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void bottlesFillFourAtATime(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.GLASS_BOTTLE, 6));
        helper.spawn(EntityType.COW, COW);
        helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));

        machine.milkOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(countOf(machine.milk(), MilkingParlor.MILK_BOTTLE.get()) == 4 && machine.bottles() == 2,
                "a milking should fill four bottles, got " + machine.milk() + " with " + machine.bottles() + " bottles left");
        machine.milkOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(countOf(machine.milk(), MilkingParlor.MILK_BOTTLE.get()) == 6 && machine.bottles() == 0,
                "the last two bottles fill from the second cow, got " + machine.milk());
        helper.assertFalse(machine.hasContainers(), "every bottle is used");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void bucketsGoFirstThenBottles(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET));
        machine.putContainers(new ItemStack(Items.GLASS_BOTTLE, 4));
        helper.spawn(EntityType.COW, COW);
        helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));

        machine.milkOne(helper.getLevel(), helper.getBounds());
        machine.milkOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(countOf(machine.milk(), Items.MILK_BUCKET) == 1 && countOf(machine.milk(), MilkingParlor.MILK_BOTTLE.get()) == 4,
                "the bucket should fill first, then the bottles, got " + machine.milk());
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void goatsGiveGoatMilkAndTheMachineRespectsTheirDryTime(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 2));
        machine.putContainers(new ItemStack(Items.GLASS_BOTTLE, 4));
        Goat goat = helper.spawn(EntityType.GOAT, COW);

        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == goat, "the machine should milk the goat");
        helper.assertTrue(machine.milk().getFirst().is(Dairy.GOAT_MILK_BUCKET.get()), "a goat gives Goat Milk, got " + machine.milk());
        helper.assertFalse(GoatMilking.hasMilk(goat), "the goat has no milk left, by hand either");
        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == null, "the machine waits for its milk to come back");

        GoatMilking.refill(goat);
        machine.takeContainers();
        machine.putContainers(new ItemStack(Items.GLASS_BOTTLE, 4));
        machine.milkOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(countOf(machine.milk(), MilkingParlor.GOAT_MILK_BOTTLE.get()) == 4, "goat milk fills Goat Milk Bottles too");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void calvesSickCowsAndOtherAnimalsAreLeftAlone(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 4));
        Cow calf = helper.spawn(EntityType.COW, COW);
        calf.setAge(AgeableMob.BABY_START_AGE);
        helper.spawn(EntityType.SHEEP, new BlockPos(3, 1, 1));
        helper.spawn(EntityType.PIG, new BlockPos(1, 1, 3));
        Cow sick = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));
        AnimalCare.setSick(sick, true);

        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == null, "no calf, sheep, pig or sick cow is milked");
        helper.assertValueEqual(machine.buckets(), 4, "no bucket used");

        AnimalCare.cure(sick);
        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == sick, "once it's well, the cow is milked");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void happyCowsGiveQualityMilk(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 1));
        Cow cow = helper.spawn(EntityType.COW, COW);
        AnimalCare.setFullness(cow, 100.0F);
        AnimalCare.setMood(cow, 100.0F);

        machine.milkOne(helper.getLevel(), helper.getBounds());

        ItemStack milk = machine.milk().getFirst();
        helper.assertTrue(CropQuality.get(milk) == Quality.GOLD, "a very happy cow gives gold quality milk, got " + milk);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void grazingAtATroughEndsACowsRest(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 2));
        BlockPos troughPos = new BlockPos(3, 1, 1);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setFeed(10);
        Cow cow = helper.spawn(EntityType.COW, COW);
        AnimalCare.setFullness(cow, 100.0F);

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null, "a full cow with milk needs nothing");
        machine.milkOne(helper.getLevel(), helper.getBounds());
        helper.assertFalse(MilkingParlor.hasMilk(cow), "the milked cow rests");
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == cow, "the trough lets the resting cow graze");
        helper.assertTrue(MilkingParlor.hasMilk(cow), "grazing ends her rest");
        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) == cow, "and the machine milks her again");
        trough.setFeed(0);
        helper.setBlock(troughPos, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void milkGoesIntoACheesePressBelowAndTheEmptiesComeBack(GameTestHelper helper) {
        BlockPos pressPos = MACHINE.below();
        helper.setBlock(pressPos, Dairy.CHEESE_PRESS.get());
        CheesePressBlockEntity press = helper.getBlockEntity(pressPos);
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 1));
        helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));

        machine.milkOne(helper.getLevel(), helper.getBounds());
        helper.assertValueEqual(press.milkCount(), 1, "the milk should pour into the press");
        helper.assertTrue(machine.milk().isEmpty() && !machine.hasContainers(), "nothing waits in the machine, and its bucket is used");

        helper.assertTrue(machine.milkOne(helper.getLevel(), helper.getBounds()) != null,
                "with no bucket of its own it takes the press's empty bucket back");
        helper.assertValueEqual(press.milkCount(), 2, "and pours a second bucket in");
        // The first bucket came back to the machine; the one left in the press is the second pour's.
        helper.assertValueEqual(press.empties().getCount(), 1, "empty buckets in the press");
        helper.setBlock(pressPos, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void machineMilksByItselfAndAnEmptyHandTakesTheMilk(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 1));
        Cow cow = helper.spawn(EntityType.COW, COW);
        BlockPos pos = helper.absolutePos(MACHINE);
        // A whole interval on the machine's own clock, run here so it can't reach a neighbouring test's cows later.
        for (int tick = 0; tick < Config.MILKING_MACHINE_INTERVAL.get() + 1; tick++) {
            MilkingMachineBlockEntity.serverTick(helper.getLevel(), pos, helper.getBlockState(MACHINE), machine);
        }
        helper.assertFalse(MilkingParlor.hasMilk(cow), "within one interval the machine should milk the cow");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(MACHINE, player);
        helper.assertTrue(player.getInventory().countItem(Items.MILK_BUCKET) == 1 && machine.milk().isEmpty(),
                "an empty hand should take the bucket of milk");
        helper.assertValueEqual(helper.getBlockState(MACHINE).getValue(MilkingMachineBlock.MILK), 0, "and the milk can goes");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void rightClickLoadsEmptiesAndSneakingTakesThemBack(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, ItemStack.EMPTY);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 20));

        helper.useBlock(MACHINE, player);
        helper.assertValueEqual(machine.buckets(), MilkingMachineBlockEntity.BUCKET_LIMIT, "it takes as many buckets as fit");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 20 - MilkingMachineBlockEntity.BUCKET_LIMIT, "the rest stay in hand");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 8));
        helper.useBlock(MACHINE, player);
        helper.assertValueEqual(machine.bottles(), 8, "it takes glass bottles too");

        player.getInventory().selected = 8;
        player.setShiftKeyDown(true);
        helper.useBlock(MACHINE, player);
        helper.assertFalse(machine.hasContainers(), "sneaking with an empty hand takes the empties back");
        helper.assertValueEqual(player.getInventory().countItem(Items.GLASS_BOTTLE), 8, "the bottles come back");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void machineMilkGoesInTheNearestFarmersLedger(GameTestHelper helper) {
        MilkingMachineBlockEntity machine = placeMachine(helper, new ItemStack(Items.BUCKET, 1));
        helper.spawn(EntityType.COW, COW);
        ServerLevel level = helper.getLevel();
        FakePlayer farmer = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "parlor-farmer"));
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 1.0, 3.5));
        farmer.moveTo(at.x, at.y, at.z);
        FarmLedger.of(farmer).clear();
        level.players().add(farmer);
        try {
            machine.milkOne(level, helper.getBounds());
        } finally {
            level.players().remove(farmer); // out again before anything's checked, so it's never left there
        }
        helper.assertValueEqual(FarmLedger.of(farmer).total(Kind.GOODS, BuiltInRegistries.ITEM.getKey(Items.MILK_BUCKET)), 1L,
                "the machine's milk goes in the nearest farmer's Farm Ledger");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void milkBottlesDrinkLikeMilk(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        ItemStack bottle = new ItemStack(MilkingParlor.MILK_BOTTLE.get());

        ItemStack left = bottle.finishUsingItem(helper.getLevel(), player);

        helper.assertFalse(player.hasEffect(MobEffects.POISON), "a Milk Bottle should cure poison like milk does");
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking it should leave the bottle, got " + left);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bottlesPourIntoBucketsAndBack(GameTestHelper helper) {
        List<ItemStack> fill = new ArrayList<>(List.of(new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.GLASS_BOTTLE),
                new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE)));
        ItemStack bottles = craft(helper, fill);
        helper.assertTrue(bottles.is(MilkingParlor.MILK_BOTTLE.get()) && bottles.getCount() == 4,
                "a milk bucket and four glass bottles make four Milk Bottles, got " + bottles);

        List<ItemStack> pour = new ArrayList<>(Collections.nCopies(4, new ItemStack(MilkingParlor.GOAT_MILK_BOTTLE.get())));
        pour.add(new ItemStack(Items.BUCKET));
        ItemStack bucket = craft(helper, pour);
        helper.assertTrue(bucket.is(Dairy.GOAT_MILK_BUCKET.get()), "four Goat Milk Bottles and a bucket make a Goat Milk Bucket, got " + bucket);
        helper.assertTrue(new ItemStack(MilkingParlor.MILK_BOTTLE.get()).getCraftingRemainingItem().is(Items.GLASS_BOTTLE),
                "the bottles come back when they're poured");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void milkBottlesAreMilkToHarvestCraft(GameTestHelper helper) {
        ItemStack milk = new ItemStack(MilkingParlor.MILK_BOTTLE.get());
        ItemStack goat = new ItemStack(MilkingParlor.GOAT_MILK_BOTTLE.get());
        helper.assertTrue(milk.is(ModTags.Items.MILK) && goat.is(ModTags.Items.MILK), "both bottles should be in c:milk, which HarvestCraft's dishes take");
        var recipe = helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("fresh_milk_from_milk_bottle"));
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            helper.assertTrue(recipe.isEmpty(), "without HarvestCraft 2 Food Core there's no Fresh Milk recipe");
            helper.succeed();
            return;
        }
        helper.assertTrue(recipe.isPresent(), "with HarvestCraft 2 Food Core a bottle pours into Fresh Milk");
        ItemStack fresh = craft(helper, new ArrayList<>(List.of(milk)));
        helper.assertTrue(BuiltInRegistries.ITEM.getKey(fresh.getItem()).equals(
                        ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "freshmilkitem")) && fresh.getCount() == 2,
                "a Milk Bottle should pour into two Fresh Milk, got " + fresh);
        helper.succeed();
    }

    // --- helpers

    private static MilkingMachineBlockEntity placeMachine(GameTestHelper helper, ItemStack empties) {
        helper.setBlock(MACHINE, MilkingParlor.MILKING_MACHINE.get());
        MilkingMachineBlockEntity machine = helper.getBlockEntity(MACHINE);
        if (!empties.isEmpty()) {
            machine.putContainers(empties);
        }
        return machine;
    }

    private static int countOf(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** What the crafting grid makes of {@code items} laid out in a 3x3 grid, or empty. */
    private static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        while (items.size() < 9) {
            items.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, items);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** Removes the machine (without spilling it), the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE)) instanceof MilkingMachineBlockEntity machine) {
            machine.takeContainers();
            machine.takeMilk();
        }
        helper.setBlock(MACHINE, Blocks.AIR);
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
