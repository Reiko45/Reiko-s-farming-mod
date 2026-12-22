package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.traps.FishTrapBlock;
import io.github.reiko45.reikosfarming.traps.FishTrapBlockEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.gamefish.GameFish;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for Fish Traps: they catch fish and crayfish by themselves in open water, faster with bait. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FishTrapTests {
    /** On the floor of the pond {@link #buildPond} digs. */
    private static final BlockPos TRAP = new BlockPos(2, 1, 2);
    private static final int ROLLS = 600;

    private FishTrapTests() {
    }

    @GameTest(template = "empty")
    public static void fishTrapNeedsToSitInOpenWater(GameTestHelper helper) {
        // On dry land it waits for nothing.
        helper.setBlock(TRAP.below(), Blocks.STONE);
        helper.setBlock(TRAP, FishTraps.FISH_TRAP.get());
        FishTrapBlockEntity trap = helper.getBlockEntity(TRAP);
        helper.assertFalse(trap.inWater(), "a trap on land isn't in water");
        trap.step(trap.averageWait() * 4);
        helper.assertTrue(trap.catchCount() == 0, "a trap on land shouldn't catch anything");

        // In a puddle there's water but no fish.
        helper.setBlock(TRAP, FishTraps.FISH_TRAP.get().defaultBlockState().setValue(FishTrapBlock.WATERLOGGED, true));
        trap = helper.getBlockEntity(TRAP);
        helper.assertTrue(trap.inWater() && !trap.enoughWater(), "a waterlogged trap alone is in a puddle, with " + trap.waterAround() + " water");
        trap.step(trap.averageWait() * 4);
        helper.assertTrue(trap.catchCount() == 0, "a trap in a puddle shouldn't catch anything");

        // In a pond, fish swim in.
        trap = buildPond(helper);
        helper.assertTrue(trap.waterAround() == 17 && trap.enoughWater(), "the pond should have 17 water around the trap, has " + trap.waterAround());
        helper.assertTrue(trap.averageWait() == Config.FISH_TRAP_TIME.get(), "a lone trap should wait the usual time");
        trap.step(trap.averageWait() * 2);
        helper.assertTrue(trap.catchCount() >= 1, "a trap in a pond should catch something");
        Set<Item> pond = catchable(helper, trap.waterKind());
        for (ItemStack caught : trap.catches()) {
            helper.assertTrue(caught.isEmpty() || pond.contains(caught.getItem()), caught + " isn't caught in " + trap.waterKind().getSerializedName());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fishTrapFillsUpAndBaitSpeedsItUp(GameTestHelper helper) {
        FishTrapBlockEntity trap = buildPond(helper);
        int capacity = FishTrapBlockEntity.capacity();
        for (int i = 0; i < capacity + 3; i++) {
            trap.catchSomething();
        }
        helper.assertTrue(trap.catchCount() == capacity && trap.isFull(), "the trap should hold " + capacity + ", has " + trap.catchCount());
        helper.assertTrue(trap.catchSomething().isEmpty(), "a full trap catches nothing more");
        helper.assertTrue(signal(helper, TRAP) == 15, "comparators should read a full trap as 15");

        // Bait: worms, rotten flesh, bread or raw meat. One kind at a time, used one per catch, and it halves the wait.
        int plainWait = trap.ticksToNextCatch();
        helper.assertTrue(trap.addBait(new ItemStack(Items.STONE), false) == 0, "stone isn't bait");
        helper.assertTrue(trap.addBait(new ItemStack(Soils.EARTHWORM.get(), 4), false) == 4, "earthworms should go in as bait");
        helper.assertTrue(trap.addBait(new ItemStack(Items.ROTTEN_FLESH), false) == 0, "one bait at a time");
        helper.assertTrue(new ItemStack(Items.BEEF).is(FishTraps.BAIT) && new ItemStack(Items.BREAD).is(FishTraps.BAIT), "meat and bread are bait");
        helper.assertTrue(trap.ticksToNextCatch() == plainWait / 2, "bait should halve the wait");

        // Taking the catch by hand empties the cage; the next catch uses a bait.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TRAP, player);
        helper.assertTrue(trap.catchCount() == 0, "right-clicking should take the catch");
        int inHand = 0;
        for (ItemStack stack : player.getInventory().items) {
            inHand += stack.getCount();
        }
        helper.assertTrue(inHand == capacity, "the player should get all " + capacity + " fish, got " + inHand);
        helper.assertFalse(trap.catchSomething().isEmpty(), "the empty trap should catch again");
        helper.assertTrue(trap.bait().getCount() == 3, "the catch should use one earthworm");

        // Right-clicking with bait adds it; sneaking with an empty hand takes it back.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.EARTHWORM.get(), 2));
        helper.useBlock(TRAP, player);
        helper.assertTrue(trap.bait().getCount() == 5 && player.getMainHandItem().isEmpty(), "right-clicking with worms should bait the trap");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(TRAP, player);
        helper.assertTrue(trap.bait().isEmpty() && player.getInventory().countItem(Soils.EARTHWORM.get()) == 5, "sneaking should take the bait back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trapsCloseTogetherShareTheFish(GameTestHelper helper) {
        FishTrapBlockEntity trap = buildPond(helper);
        int alone = trap.averageWait();
        helper.setBlock(TRAP.east(), FishTraps.FISH_TRAP.get().defaultBlockState().setValue(FishTrapBlock.WATERLOGGED, true));
        helper.assertTrue(trap.trapsNearby() == 1, "the trap should see its neighbour");
        helper.assertTrue(trap.averageWait() == Math.round(alone * (1 + FishTrapBlockEntity.CROWD_SLOWDOWN)),
                "a neighbour should make it wait longer, " + trap.averageWait() + " vs " + alone);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fishTrapWorksWithHoppersAndDropsItsCatch(GameTestHelper helper) {
        FishTrapBlockEntity trap = buildPond(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TRAP), null);
        helper.assertTrue(handler != null && handler.getSlots() == 1 + FishTrapBlockEntity.SLOTS, "the trap should have a bait slot and catch slots");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.ROTTEN_FLESH, 8), false).isEmpty(), "a hopper should put bait in");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.COD), false).getCount() == 1, "hoppers can't put fish in");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "hoppers can't take the bait out");
        List<ItemStack> caught = trap.catchSomething();
        helper.assertFalse(caught.isEmpty(), "the trap should catch something");
        ItemStack out = handler.extractItem(1, 64, false);
        helper.assertTrue(ItemStack.isSameItem(out, caught.getFirst()), "a hopper should take out the catch, got " + out);

        // Broken, it lets out the catch and the bait.
        caught = trap.catchSomething();
        helper.getLevel().destroyBlock(helper.absolutePos(TRAP), true);
        helper.assertItemEntityPresent(caught.getFirst().getItem(), TRAP, 3.0);
        helper.assertItemEntityPresent(Items.ROTTEN_FLESH, TRAP, 3.0);
        helper.assertItemEntityPresent(FishTraps.FISH_TRAP_ITEM.get(), TRAP, 3.0);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatATrapCatchesDependsOnTheWater(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.RIVER), FishTraps.WaterKind.RIVER);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.FROZEN_RIVER), FishTraps.WaterKind.RIVER);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.SWAMP), FishTraps.WaterKind.SWAMP);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.MANGROVE_SWAMP), FishTraps.WaterKind.SWAMP);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.OCEAN), FishTraps.WaterKind.OCEAN);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.DEEP_COLD_OCEAN), FishTraps.WaterKind.OCEAN);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.BEACH), FishTraps.WaterKind.OCEAN);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.WARM_OCEAN), FishTraps.WaterKind.WARM_OCEAN);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.LUKEWARM_OCEAN), FishTraps.WaterKind.WARM_OCEAN);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.PLAINS), FishTraps.WaterKind.POND);
        assertKind(helper, biomes.getHolderOrThrow(Biomes.FOREST), FishTraps.WaterKind.POND);

        Item crayfish = FishTraps.RAW_CRAYFISH.get();
        Item carp = FishFarming.RAW_CARP.get();
        Item trout = FishFarming.RAW_TROUT.get();
        helper.assertTrue(catchable(helper, FishTraps.WaterKind.POND).equals(Set.of(crayfish, carp, GameFish.RAW_PERCH.get(), GameFish.RAW_BASS.get(), Items.COD, Items.SALMON)),
                "ponds should give crayfish, carp, perch, bass, cod and salmon");
        helper.assertTrue(catchable(helper, FishTraps.WaterKind.RIVER).equals(Set.of(crayfish, trout, GameFish.RAW_PERCH.get(), GameFish.RAW_WALLEYE.get(), GameFish.RAW_PIKE.get(), Items.COD, Items.SALMON)),
                "rivers should give salmon, crayfish, trout, perch, walleye, pike and cod");
        Set<Item> swamp = catchable(helper, FishTraps.WaterKind.SWAMP);
        helper.assertTrue(swamp.contains(crayfish) && swamp.contains(carp), "swamps should give crayfish and carp");
        Set<Item> ocean = catchable(helper, FishTraps.WaterKind.OCEAN);
        helper.assertTrue(ocean.contains(Items.COD) && ocean.contains(Items.PUFFERFISH) && !ocean.contains(crayfish),
                "the sea gives cod and pufferfish, but no crayfish");
        helper.assertTrue(catchable(helper, FishTraps.WaterKind.WARM_OCEAN).contains(Items.TROPICAL_FISH), "warm seas give tropical fish");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crayfishCookLikeFish(GameTestHelper helper) {
        ItemStack raw = new ItemStack(FishTraps.RAW_CRAYFISH.get());
        helper.assertTrue(raw.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/raw_fish"))),
                "crayfish should count as raw fish, for the smokehouse and drying rack");
        helper.assertTrue(new ItemStack(FishTraps.COOKED_CRAYFISH.get()).is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "foods/cooked_fish"))),
                "cooked crayfish should count as cooked fish");
        for (RecipeType<?> type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            @SuppressWarnings("unchecked")
            var recipe = helper.getLevel().getRecipeManager().getRecipeFor(
                    (RecipeType<net.minecraft.world.item.crafting.AbstractCookingRecipe>) type, new SingleRecipeInput(raw), helper.getLevel());
            helper.assertTrue(recipe.isPresent() && recipe.get().value().getResultItem(helper.getLevel().registryAccess()).is(FishTraps.COOKED_CRAYFISH.get()),
                    "crayfish should cook by " + type);
        }
        helper.assertFalse(raw.is(FishTraps.BAIT), "crayfish aren't bait");
        helper.succeed();
    }

    // --- Helpers

    /**
     * Lays a stone floor, walls a 3x3 pond two deep in stone on it, fills it with water, and sets a waterlogged trap on the
     * bottom in the middle.
     */
    private static FishTrapBlockEntity buildPond(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
        helper.setBlock(TRAP, FishTraps.FISH_TRAP.get().defaultBlockState().setValue(FishTrapBlock.WATERLOGGED, true));
        return helper.getBlockEntity(TRAP);
    }

    private static void assertKind(GameTestHelper helper, net.minecraft.core.Holder<Biome> biome, FishTraps.WaterKind expected) {
        FishTraps.WaterKind kind = FishTraps.WaterKind.of(biome);
        helper.assertTrue(kind == expected, biome.getRegisteredName() + " should be " + expected + " water, is " + kind);
    }

    /** Everything the trap's loot table for {@code kind} gave over many rolls. */
    private static Set<Item> catchable(GameTestHelper helper, FishTraps.WaterKind kind) {
        ResourceKey<LootTable> key = kind.lootTable();
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        helper.assertTrue(table != LootTable.EMPTY, key.location() + " should load");
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(TRAP)))
                .create(LootContextParamSets.CHEST);
        Set<Item> items = new HashSet<>();
        for (int roll = 0; roll < ROLLS; roll++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                items.add(stack.getItem());
            }
        }
        return items;
    }

    private static int signal(GameTestHelper helper, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        return helper.getLevel().getBlockState(at).getAnalogOutputSignal(helper.getLevel(), at);
    }
}
