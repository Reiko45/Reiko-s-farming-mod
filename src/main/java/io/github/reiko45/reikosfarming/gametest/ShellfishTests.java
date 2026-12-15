package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.shellfish.RaftKind;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock;
import io.github.reiko45.reikosfarming.shellfish.ShuckingKnifeItem;
import io.github.reiko45.reikosfarming.shellfish.WildShellfishModifier;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for shellfish farming: Shellfish Rafts float on the sea, are seeded with an oyster or a mussel and grow them in salt
 * water deep enough, faster in a sea they like; ripe rafts are harvested empty-handed; the Shucking Knife opens oysters;
 * and oysters and mussels turn up on the sea floor and in Fish Traps.
 *
 * <p>Each test digs a pool three blocks deep in the middle of the floor, with its surface at y 3.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShellfishTests {
    private static final BlockPos RAFT = new BlockPos(2, 3, 2);

    private ShellfishTests() {
    }

    // ---- floating and growing

    @GameTest(template = "empty")
    public static void aRaftFloatsOnlyOnTheSurfaceOfStillWater(GameTestHelper helper) {
        pool(helper, 3);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ShellfishRaftBlock.isSurface(level, helper.absolutePos(RAFT)), "the top of the pool is its surface");
        helper.assertFalse(ShellfishRaftBlock.isSurface(level, helper.absolutePos(RAFT.below())), "water with water over it isn't");
        helper.assertFalse(ShellfishRaftBlock.isSurface(level, helper.absolutePos(RAFT.above())), "the air over it isn't");
        helper.assertFalse(ShellfishRaftBlock.isSurface(level, helper.absolutePos(new BlockPos(0, 1, 0))), "the stone round it isn't");

        BlockState raft = raft(helper, RaftKind.EMPTY, 0);
        helper.assertTrue(raft.getValue(ShellfishRaftBlock.WATERLOGGED) && level.getFluidState(helper.absolutePos(RAFT)).isSource(),
                "a raft floats in the water, not in a hole in it");
        helper.assertTrue(ShellfishRaftBlock.depth(level, helper.absolutePos(RAFT)) == 2, "two blocks of water hang under it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void seededShellfishGrowInTheSeaTheyLike(GameTestHelper helper) {
        pool(helper, 3);
        raft(helper, RaftKind.EMPTY, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Shellfish.OYSTER.get(), 2));
        helper.useBlock(RAFT, player);
        BlockState seeded = helper.getBlockState(RAFT);
        helper.assertTrue(seeded.getValue(ShellfishRaftBlock.KIND) == RaftKind.OYSTER && seeded.getValue(ShellfishRaftBlock.STAGE) == 0,
                "an oyster seeds the lines, got " + seeded);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "seeding uses up the oyster");
        helper.useBlock(RAFT, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a seeded raft takes no more");

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(RAFT);
        double base = Shellfish.growthChance();
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.OYSTER, biome(helper, Biomes.WARM_OCEAN)), base * 1.5,
                "oysters grow half again as fast in a warm sea");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.OYSTER, biome(helper, Biomes.OCEAN)), base,
                "oysters grow at the usual pace in an ordinary sea");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.OYSTER, biome(helper, Biomes.COLD_OCEAN)), base * 0.5,
                "oysters grow half as fast in a cold sea");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.MUSSEL, biome(helper, Biomes.FROZEN_OCEAN)), base * 1.5,
                "mussels like it cold");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.OYSTER, biome(helper, Biomes.RIVER)), 0.0,
                "nothing grows in fresh water");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.EMPTY, biome(helper, Biomes.OCEAN)), 0.0,
                "an empty raft grows nothing");

        // Grown sure to grow, it ripens in three stages and stops.
        double was = Config.SHELLFISH_GROWTH_CHANCE.get();
        Config.SHELLFISH_GROWTH_CHANCE.set(1.0);
        try {
            Holder<Biome> warm = biome(helper, Biomes.WARM_OCEAN);
            for (int stage = 1; stage <= ShellfishRaftBlock.RIPE; stage++) {
                helper.assertTrue(ShellfishRaftBlock.tryGrow(level, pos, level.getBlockState(pos), RandomSource.create(stage), warm),
                        "the oysters should grow to stage " + stage);
            }
            helper.assertTrue(helper.getBlockState(RAFT).getValue(ShellfishRaftBlock.STAGE) == ShellfishRaftBlock.RIPE, "they're ripe");
            helper.assertFalse(ShellfishRaftBlock.tryGrow(level, pos, level.getBlockState(pos), RandomSource.create(9), warm),
                    "ripe oysters grow no more");
        } finally {
            Config.SHELLFISH_GROWTH_CHANCE.set(was);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shallowWaterAndCrowdedRaftsHoldThemBack(GameTestHelper helper) {
        pool(helper, 2);
        raft(helper, RaftKind.MUSSEL, 0);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(RAFT);
        Holder<Biome> sea = biome(helper, Biomes.OCEAN);
        helper.assertTrue(ShellfishRaftBlock.depth(level, pos) == 1, "one block of water under it");
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.MUSSEL, sea), 0.0, "too shallow for the lines to hang free");

        pool(helper, 3);
        raft(helper, RaftKind.MUSSEL, 0);
        double alone = ShellfishRaftBlock.growthChance(level, pos, RaftKind.MUSSEL, sea);
        helper.assertTrue(alone > 0.0, "deep enough now");
        // Four other rafts close by is all right; a fifth crowds them.
        List<BlockPos> others = List.of(new BlockPos(1, 3, 1), new BlockPos(3, 3, 1), new BlockPos(1, 3, 3), new BlockPos(3, 3, 3),
                new BlockPos(2, 3, 1));
        for (int i = 0; i < others.size(); i++) {
            helper.setBlock(others.get(i), Shellfish.SHELLFISH_RAFT.get());
            boolean crowded = i + 1 > Shellfish.crowdLimit();
            helper.assertTrue(ShellfishRaftBlock.isCrowded(level, pos) == crowded, (i + 1) + " other rafts, crowded should be " + crowded);
        }
        assertChance(helper, ShellfishRaftBlock.growthChance(level, pos, RaftKind.MUSSEL, sea), alone * 0.5,
                "crowded rafts grow at half pace");
        helper.succeed();
    }

    // ---- harvesting

    @GameTest(template = "empty")
    public static void aRipeRaftIsHarvestedEmptyHandedAndStaysSeeded(GameTestHelper helper) {
        pool(helper, 3);
        raft(helper, RaftKind.MUSSEL, 2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(RAFT, player);
        helper.assertTrue(count(player, Shellfish.MUSSEL.get()) == 0, "an unripe raft gives nothing");

        raft(helper, RaftKind.MUSSEL, ShellfishRaftBlock.RIPE);
        helper.useBlock(RAFT, player);
        int mussels = count(player, Shellfish.MUSSEL.get());
        helper.assertTrue(mussels >= Shellfish.MIN_HARVEST + 1 && mussels <= Shellfish.MAX_HARVEST + 1,
                "a ripe raft gives 4 to 6 mussels, gave " + mussels);
        BlockState after = helper.getBlockState(RAFT);
        helper.assertTrue(after.getValue(ShellfishRaftBlock.KIND) == RaftKind.MUSSEL && after.getValue(ShellfishRaftBlock.STAGE) == 0,
                "the lines stay seeded to grow again, got " + after);

        raft(helper, RaftKind.OYSTER, ShellfishRaftBlock.RIPE);
        ItemStack oysters = ShellfishRaftBlock.harvest(helper.getLevel(), helper.absolutePos(RAFT), helper.getBlockState(RAFT), null);
        helper.assertTrue(oysters.is(Shellfish.OYSTER.get()) && oysters.getCount() >= Shellfish.MIN_HARVEST
                && oysters.getCount() <= Shellfish.MAX_HARVEST, "a ripe raft gives 3 to 5 oysters, gave " + oysters);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrokenRaftDropsItselfAndWhatsOnItsLines(GameTestHelper helper) {
        pool(helper, 3);
        assertDrops(helper, raft(helper, RaftKind.EMPTY, 0), 0, 0, "an empty raft");
        assertDrops(helper, raft(helper, RaftKind.OYSTER, 1), 1, 1, "a raft growing oysters gives back its seed");
        assertDrops(helper, raft(helper, RaftKind.OYSTER, ShellfishRaftBlock.RIPE), Shellfish.MIN_HARVEST, Shellfish.MAX_HARVEST,
                "a ripe raft drops its crop");
        helper.succeed();
    }

    // ---- shucking

    @GameTest(template = "empty")
    public static void theShuckingKnifeOpensOystersForMeatShellAndPearls(GameTestHelper helper) {
        double was = Config.PEARL_CHANCE.get();
        try {
            Config.PEARL_CHANCE.set(1.0);
            List<ItemStack> lucky = ShuckingKnifeItem.shucked(RandomSource.create(1));
            helper.assertTrue(lucky.stream().anyMatch(stack -> stack.is(Shellfish.SHUCKED_OYSTER.get()))
                    && lucky.stream().anyMatch(stack -> stack.is(Shellfish.OYSTER_SHELL.get()))
                    && lucky.stream().anyMatch(stack -> stack.is(Shellfish.PEARL.get())), "an oyster with a pearl in it, got " + lucky);
            Config.PEARL_CHANCE.set(0.0);
            List<ItemStack> plain = ShuckingKnifeItem.shucked(RandomSource.create(1));
            helper.assertTrue(plain.stream().noneMatch(stack -> stack.is(Shellfish.PEARL.get())), "no pearl at no chance, got " + plain);
        } finally {
            Config.PEARL_CHANCE.set(was);
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Shellfish.SHUCKING_KNIFE.get()));
        helper.assertFalse(ShuckingKnifeItem.shuck(helper.getLevel(), player, InteractionHand.MAIN_HAND), "no oysters, nothing to shuck");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Shellfish.OYSTER.get(), 2));
        helper.assertTrue(ShuckingKnifeItem.shuck(helper.getLevel(), player, InteractionHand.MAIN_HAND), "an oyster in the other hand opens");
        helper.assertTrue(player.getOffhandItem().getCount() == 1, "one oyster is used");
        helper.assertTrue(count(player, Shellfish.SHUCKED_OYSTER.get()) == 1 && count(player, Shellfish.OYSTER_SHELL.get()) == 1,
                "it gives a shucked oyster and its shell");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the knife wears a little");
        helper.succeed();
    }

    // ---- the wild, and the kitchen

    @GameTest(template = "empty")
    public static void oystersLikeWarmSeasAndMusselsColdOnes(GameTestHelper helper) {
        helper.assertTrue(Shellfish.isSaltWater(biome(helper, Biomes.OCEAN)) && Shellfish.isSaltWater(biome(helper, Biomes.BEACH))
                && Shellfish.isSaltWater(biome(helper, Biomes.MANGROVE_SWAMP)), "the sea, beaches and mangroves are salt water");
        helper.assertFalse(Shellfish.isSaltWater(biome(helper, Biomes.RIVER)) || Shellfish.isSaltWater(biome(helper, Biomes.SWAMP)),
                "rivers and swamps are fresh");
        helper.assertTrue(Shellfish.wildShellfish(biome(helper, Biomes.WARM_OCEAN)) == Shellfish.OYSTER.get()
                && Shellfish.wildShellfish(biome(helper, Biomes.MANGROVE_SWAMP)) == Shellfish.OYSTER.get(), "wild oysters in warm water");
        helper.assertTrue(Shellfish.wildShellfish(biome(helper, Biomes.OCEAN)) == Shellfish.MUSSEL.get()
                && Shellfish.wildShellfish(biome(helper, Biomes.COLD_OCEAN)) == Shellfish.MUSSEL.get(), "wild mussels elsewhere");

        // The sea floor: sand under water, in the sea.
        ServerLevel level = helper.getLevel();
        BlockPos sand = new BlockPos(2, 1, 2);
        helper.setBlock(sand, Blocks.SAND);
        helper.setBlock(sand.above(), Blocks.WATER);
        helper.assertTrue(WildShellfishModifier.isSeaFloor(level, helper.absolutePos(sand), biome(helper, Biomes.OCEAN)),
                "sand under the sea is sea floor");
        helper.assertFalse(WildShellfishModifier.isSeaFloor(level, helper.absolutePos(sand), biome(helper, Biomes.RIVER)),
                "a riverbed isn't");
        helper.setBlock(sand.above(), Blocks.AIR);
        helper.assertFalse(WildShellfishModifier.isSeaFloor(level, helper.absolutePos(sand), biome(helper, Biomes.OCEAN)),
                "a beach out of the water isn't");

        // Fish Traps in the sea catch mussels, in warm seas oysters.
        helper.assertTrue(catches(helper, FishTraps.WaterKind.OCEAN).contains(Shellfish.MUSSEL.get()), "sea traps catch mussels");
        helper.assertTrue(catches(helper, FishTraps.WaterKind.WARM_OCEAN).contains(Shellfish.OYSTER.get()), "warm sea traps catch oysters");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shellfishCookAndTheirShellsMakeLime(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("smokehouse/smoked_oyster", "frying/fried_oysters", "cooked_mussels", "cooked_mussels_from_smoking",
                "cooked_mussels_from_campfire_cooking", "oyster_stew", "moules_frites", "garden_lime_from_oyster_shell",
                "milling/garden_lime_from_oyster_shell", "shellfish_raft", "shucking_knife")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "there should be a recipe " + id);
        }
        var lime = recipes.byKey(ReikosFarming.id("garden_lime_from_oyster_shell")).orElseThrow();
        helper.assertTrue(lime.value().getResultItem(helper.getLevel().registryAccess()).is(SoilAcidity.GARDEN_LIME.get()),
                "oyster shells crush into Garden Lime");
        helper.assertTrue(new ItemStack(Frying.FRIES.get()).is(Shellfish.FRIES), "our fries go with mussels");
        helper.succeed();
    }

    // ---- helpers

    /** Fills the middle of the floor with water {@code depth} blocks deep, its surface at y 3, walled with stone. */
    private static void pool(GameTestHelper helper, int depth) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 3; y++) {
                    boolean water = !wall && y > 3 - depth;
                    helper.setBlock(new BlockPos(x, y, z), water ? Blocks.WATER : Blocks.STONE);
                }
                helper.setBlock(new BlockPos(x, 4, z), Blocks.AIR);
            }
        }
    }

    /** Floats a raft at {@link #RAFT}, seeded with {@code kind} at {@code stage}. */
    private static BlockState raft(GameTestHelper helper, RaftKind kind, int stage) {
        BlockState state = Shellfish.SHELLFISH_RAFT.get().defaultBlockState()
                .setValue(ShellfishRaftBlock.KIND, kind)
                .setValue(ShellfishRaftBlock.STAGE, stage);
        helper.setBlock(RAFT, state);
        return helper.getBlockState(RAFT);
    }

    private static Holder<Biome> biome(GameTestHelper helper, ResourceKey<Biome> key) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static void assertChance(GameTestHelper helper, double chance, double expected, String what) {
        helper.assertTrue(Math.abs(chance - expected) < 1.0E-6, what + ": expected " + expected + ", got " + chance);
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        if (player.getOffhandItem().is(item)) {
            count += player.getOffhandItem().getCount();
        }
        return count;
    }

    /** What the raft drops when broken: itself, and between {@code min} and {@code max} of its shellfish. */
    private static void assertDrops(GameTestHelper helper, BlockState state, int min, int max, String what) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(RAFT), null);
        int rafts = 0;
        int shellfish = 0;
        for (ItemStack drop : drops) {
            if (drop.is(Shellfish.SHELLFISH_RAFT_ITEM.get())) {
                rafts += drop.getCount();
            } else if (drop.is(Shellfish.SHELLFISH)) {
                shellfish += drop.getCount();
            }
        }
        helper.assertTrue(rafts == 1 && shellfish >= min && shellfish <= max,
                what + " should drop the raft and " + min + "-" + max + " shellfish, dropped " + drops);
    }

    private static Set<Item> catches(GameTestHelper helper, FishTraps.WaterKind kind) {
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(kind.lootTable());
        LootParams params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(helper.absolutePos(RAFT)))
                .create(LootContextParamSets.CHEST);
        Set<Item> items = new HashSet<>();
        for (int roll = 0; roll < 300; roll++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                items.add(stack.getItem());
            }
        }
        return items;
    }
}
