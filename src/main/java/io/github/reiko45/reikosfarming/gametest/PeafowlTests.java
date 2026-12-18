package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.guinea.GuineaRoostGoal;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.peafowl.HatPlumeRecipe;
import io.github.reiko45.reikosfarming.peafowl.HatPlumes;
import io.github.reiko45.reikosfarming.peafowl.PeacockFanItem;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.peafowl.PeafowlEntity;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for peafowl: peacocks and peahens and their feathers, a peacock showing off his train (and only a grown peacock), who
 * breeds with whom, roosting, hat plumes going in and coming out, and a Peacock Fan driving an oven's fire hotter.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PeafowlTests {
    private static final BlockPos BIRD = new BlockPos(1, 1, 1);

    private PeafowlTests() {
    }

    private static PeafowlEntity peafowl(GameTestHelper helper, BlockPos pos, boolean male, PeafowlEntity.Variant variant) {
        PeafowlEntity bird = helper.spawnWithNoFreeWill(Peafowl.ENTITY.get(), pos);
        bird.setMale(male);
        bird.setVariant(variant);
        return bird;
    }

    @GameTest(template = "empty")
    public static void aPeacockDropsTrainFeathersAndAPeahenPlainOnes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PeafowlEntity peacock = peafowl(helper, BIRD, true, PeafowlEntity.Variant.BLUE);
        PeafowlEntity white = peafowl(helper, new BlockPos(3, 1, 1), true, PeafowlEntity.Variant.WHITE);
        PeafowlEntity peahen = peafowl(helper, new BlockPos(1, 1, 3), false, PeafowlEntity.Variant.GREEN);
        helper.assertTrue(peacock.featherItem() == Peafowl.PEACOCK_FEATHER.get(), "a peacock drops Peacock Feathers");
        helper.assertTrue(white.featherItem() == Peafowl.WHITE_PEACOCK_FEATHER.get(), "a white one White Peacock Feathers");
        helper.assertTrue(peahen.featherItem() == Items.FEATHER, "and a peahen plain feathers");
        helper.assertTrue(peacock.isPeacock() && !peahen.isPeacock(), "he's a peacock and she isn't");
        helper.assertTrue(peacock.getBbHeight() > peahen.getBbHeight(), "a peacock stands taller than a peahen");

        int dropped = peacock.dropFeathers();
        List<ItemEntity> feathers = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2),
                item -> item.getItem().is(Peafowl.PEACOCK_FEATHER.get()));
        helper.assertTrue(dropped >= 1 && feathers.stream().mapToInt(item -> item.getItem().getCount()).sum() == dropped,
                "he drops a feather or two, dropped " + dropped + ", found " + feathers);
        helper.assertTrue(peacock.getName().getString().equals(Peafowl.ENTITY.get().getDescription().getString()) == false,
                "he's called a peacock, not just a peafowl");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.JUNGLE).is(Peafowl.SPAWNS_IN),
                "they live in the jungle");
        helper.assertTrue(peacock.isFood(new ItemStack(Items.WHEAT_SEEDS)) && !peacock.isFood(new ItemStack(Items.WHEAT)), "they eat seeds");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void onlyAGrownPeacockShowsOffHisTrain(GameTestHelper helper) {
        PeafowlEntity peacock = peafowl(helper, BIRD, true, PeafowlEntity.Variant.BLUE);
        PeafowlEntity peahen = peafowl(helper, new BlockPos(3, 1, 1), false, PeafowlEntity.Variant.BLUE);
        PeafowlEntity chick = peafowl(helper, new BlockPos(1, 1, 3), true, PeafowlEntity.Variant.BLUE);
        chick.setAge(-24000);
        helper.assertFalse(peahen.startDisplay(100), "a peahen has no train to show");
        helper.assertFalse(chick.startDisplay(100), "nor has a chick");
        helper.assertTrue(peacock.nearestPeahen() == peahen, "he sees the peahen");

        helper.assertTrue(peacock.startDisplay(40) && peacock.isDisplaying(), "a peacock raises his train");
        for (int i = 0; i < 20; i++) {
            peacock.aiStep();
        }
        helper.assertTrue(peacock.fanAmount(1.0F) >= 1.0F, "in a second it's a full fan, is " + peacock.fanAmount(1.0F));
        for (int i = 0; i < 20; i++) {
            peacock.aiStep();
        }
        helper.assertFalse(peacock.isDisplaying(), "after the display's time he lowers it");
        for (int i = 0; i < 20; i++) {
            peacock.aiStep();
        }
        helper.assertTrue(peacock.fanAmount(1.0F) == 0.0F, "and it's folded behind him again");

        peacock.setRoosting(true);
        helper.assertFalse(peacock.startDisplay(100), "not up on his roost");
        peacock.setRoosting(false);
        peacock.startDisplay(100);
        peacock.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertFalse(peacock.isDisplaying(), "a scare cuts it short");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPeacockBreedsWithAPeahenAndTheyRoostOnFences(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PeafowlEntity peacock = peafowl(helper, BIRD, true, PeafowlEntity.Variant.WHITE);
        PeafowlEntity peahen = peafowl(helper, new BlockPos(3, 1, 1), false, PeafowlEntity.Variant.WHITE);
        PeafowlEntity rival = peafowl(helper, new BlockPos(1, 1, 3), true, PeafowlEntity.Variant.BLUE);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        for (PeafowlEntity bird : List.of(peacock, peahen, rival)) {
            bird.setInLove(player);
        }
        helper.assertTrue(peacock.canMate(peahen), "a peacock and a peahen in love can mate");
        helper.assertFalse(peacock.canMate(rival), "two peacocks can't");
        for (int i = 0; i < 8; i++) {
            PeafowlEntity chick = (PeafowlEntity) peacock.getBreedOffspring(level, peahen);
            helper.assertTrue(chick != null && chick.getVariant() == PeafowlEntity.Variant.WHITE, "two white peafowl have white chicks");
        }

        // At dusk they fly up onto a fence to roost.
        BlockPos fence = new BlockPos(3, 1, 3);
        helper.setBlock(fence, Blocks.OAK_FENCE);
        GuineaRoostGoal.Perch perch = new GuineaRoostGoal(peacock, Peafowl.PERCHES).findPerch(level, peacock.blockPosition());
        helper.assertTrue(perch != null && perch.perch().equals(helper.absolutePos(fence)), "a peafowl finds the fence to roost on, got " + perch);
        helper.setBlock(fence, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aHatTakesAPlumeAndGivesItBack(GameTestHelper helper) {
        ItemStack hat = new ItemStack(Felting.FELT_HAT.get());
        ItemStack feather = new ItemStack(Peafowl.PEACOCK_FEATHER.get());
        CraftingInput adding = CraftingInput.of(2, 1, List.of(hat, feather));
        RecipeHolder<CraftingRecipe> recipe = recipe(helper, adding);
        helper.assertTrue(recipe != null && recipe.value() instanceof HatPlumeRecipe, "a hat and a feather make a plumed hat");
        ItemStack plumed = recipe.value().assemble(adding, helper.getLevel().registryAccess());
        helper.assertTrue(plumed.is(Felting.FELT_HAT.get()) && HatPlumes.plume(plumed) == Peafowl.PEACOCK_FEATHER.get(),
                "the felt hat with a peacock feather in its band, got " + plumed.getComponents());
        helper.assertTrue(recipe(helper, CraftingInput.of(2, 1, List.of(plumed, new ItemStack(Items.FEATHER)))) == null,
                "a hat with a plume takes no second one");
        helper.assertTrue(recipe(helper, CraftingInput.of(1, 1, List.of(hat))) == null, "a plain hat alone makes nothing");
        helper.assertTrue(recipe(helper, CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER_BOOTS), feather))) == null,
                "boots take no plume");
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        CraftingInput helmeted = CraftingInput.of(2, 1, List.of(new ItemStack(Items.FEATHER), helmet));
        RecipeHolder<CraftingRecipe> helmetRecipe = recipe(helper, helmeted);
        helper.assertTrue(helmetRecipe != null && HatPlumes.plume(helmetRecipe.value().assemble(helmeted, helper.getLevel().registryAccess()))
                == Items.FEATHER, "an iron helmet takes a plain feather");

        // Crafting the plumed hat alone takes the feather out: the hat comes out plain and the feather is left in the grid.
        CraftingInput removing = CraftingInput.of(1, 1, List.of(plumed));
        RecipeHolder<CraftingRecipe> removal = recipe(helper, removing);
        helper.assertTrue(removal != null, "a plumed hat alone takes its plume out");
        ItemStack plain = removal.value().assemble(removing, helper.getLevel().registryAccess());
        helper.assertTrue(plain.is(Felting.FELT_HAT.get()) && HatPlumes.plume(plain) == null, "the hat comes back plain");
        NonNullList<ItemStack> left = removal.value().getRemainingItems(removing);
        helper.assertTrue(left.get(0).is(Peafowl.PEACOCK_FEATHER.get()), "and the feather is left behind, got " + left);
        helper.succeed();
    }

    private static RecipeHolder<CraftingRecipe> recipe(GameTestHelper helper, CraftingInput input) {
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
    }

    @GameTest(template = "empty")
    public static void aPeacockFanDrivesAnOvensFireHotter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos hearthPos = new BlockPos(1, 1, 1);
        BlockPos bakeryPos = new BlockPos(3, 1, 1);
        helper.setBlock(hearthPos, Hearth.HEARTH_OVEN.get());
        helper.setBlock(bakeryPos, Bakery.BAKERY_OVEN.get());
        HearthOvenBlockEntity hearth = helper.getBlockEntity(hearthPos);
        BakeryOvenBlockEntity bakery = helper.getBlockEntity(bakeryPos);

        helper.assertFalse(PeacockFanItem.fan(level, helper.absolutePos(hearthPos)), "fanning a cold oven does nothing");
        helper.assertTrue(hearth.getHeat() == 0, "it stays cold");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        hearth.addFuel(new ItemStack(Woodlot.FIREWOOD.get(), 2), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(hearthPos, player);
        // The fire catches on the oven's next tick.
        hearth.tick();
        helper.assertTrue(hearth.isLit(), "the hearth is lit");
        int before = hearth.getHeat();
        helper.assertTrue(PeacockFanItem.fan(level, helper.absolutePos(hearthPos)), "a lit hearth can be fanned");
        int gained = hearth.getHeat() - before;
        helper.assertTrue(gained == Math.round(HeatLevel.MAX * Peafowl.fanHeat()) && gained == 40, "a wave adds 4% of its heat, added " + gained);

        bakery.getItems().insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL), false);
        helper.assertTrue(bakery.lightByHand(), "the bakery oven lights");
        int bakeryBefore = bakery.getHeat();
        // With the fan in hand, right-clicking the oven fans it (before its screen would open), then it needs a moment.
        ItemStack fan = new ItemStack(Peafowl.PEACOCK_FAN.get());
        FakePlayer fanner = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "peacock-fan-test"));
        BlockPos bakeryAt = helper.absolutePos(bakeryPos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(bakeryAt).add(0, 0.5, 0), Direction.UP, bakeryAt, false);
        fanner.setItemInHand(InteractionHand.MAIN_HAND, fan);
        fanner.gameMode.useItemOn(fanner, level, fan, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(bakery.getHeat() - bakeryBefore == Math.round(BakeryOvenBlockEntity.maxHeat() * Peafowl.fanHeat()),
                "fanning the bakery oven adds 4% of its heat, added " + (bakery.getHeat() - bakeryBefore));
        helper.assertTrue(fanner.getCooldowns().isOnCooldown(fan.getItem()), "and the fan needs a moment before the next wave");
        int after = bakery.getHeat();
        helper.assertTrue(fanner.gameMode.useItemOn(fanner, level, fan, InteractionHand.MAIN_HAND, hit) == InteractionResult.FAIL,
                "a second click straight away is refused, without opening the oven");
        helper.assertTrue(bakery.getHeat() == after, "a second click straight away adds nothing");
        helper.succeed();
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
