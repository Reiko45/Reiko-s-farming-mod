package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlock;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for the Auto-Harvester. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AutoHarvesterTests {
    private static final BlockPos HARVESTER = new BlockPos(2, 1, 2);
    private static final BlockPos RIPE_WHEAT = new BlockPos(0, 1, 0);
    private static final BlockPos RIPE_CARROTS = new BlockPos(4, 1, 4);
    private static final BlockPos YOUNG_WHEAT = new BlockPos(4, 1, 0);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final CropBlock CARROTS = (CropBlock) Blocks.CARROTS;

    private AutoHarvesterTests() {
    }

    @GameTest(template = "empty")
    public static void autoHarvesterPicksAndReplantsRipeCrops(GameTestHelper helper) {
        AutoHarvesterBlockEntity harvester = setUp(helper);

        // It sweeps on its own as soon as it is placed.
        helper.succeedWhen(() -> {
            helper.assertBlockState(RIPE_WHEAT, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0,
                    () -> "ripe wheat should be harvested and replanted");
            helper.assertBlockState(RIPE_CARROTS, state -> state.is(Blocks.CARROTS) && CARROTS.getAge(state) == 0,
                    () -> "ripe carrots should be harvested and replanted");
            helper.assertBlockState(YOUNG_WHEAT, state -> WHEAT.getAge(state) == 3, () -> "young wheat should be left alone");
            helper.assertTrue(count(harvester.getInventory(), Items.WHEAT) == 1, "the harvester should keep the wheat");
            helper.assertTrue(count(harvester.getInventory(), Items.CARROT) >= 1, "the harvester should keep the carrots");
            helper.assertItemEntityNotPresent(Items.WHEAT, RIPE_WHEAT, 3.0);
        });
    }

    @GameTest(template = "empty")
    public static void redstonePausesTheAutoHarvester(GameTestHelper helper) {
        setUp(helper);
        helper.setBlock(HARVESTER.above(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockState(HARVESTER, state -> state.getValue(AutoHarvesterBlock.POWERED), () -> "it should be powered");

        helper.runAfterDelay(60, () -> {
            helper.assertBlockState(RIPE_WHEAT, state -> WHEAT.isMaxAge(state), () -> "a powered harvester should not harvest");
            helper.setBlock(HARVESTER.above(), Blocks.AIR);
            helper.succeedWhen(() -> helper.assertBlockState(RIPE_WHEAT, state -> WHEAT.getAge(state) == 0,
                    () -> "once the signal stops, it should harvest again"));
        });
    }

    @GameTest(template = "empty")
    public static void fullAutoHarvesterWaits(GameTestHelper helper) {
        AutoHarvesterBlockEntity harvester = setUp(helper);
        for (int slot = 0; slot < AutoHarvesterBlockEntity.SLOTS; slot++) {
            harvester.getInventory().setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, 64));
        }

        int harvested = harvester.harvestAround(helper.getLevel(), 4);

        helper.assertTrue(harvested == 0, "a full harvester should not harvest, but harvested " + harvested);
        helper.assertBlockState(RIPE_WHEAT, state -> WHEAT.isMaxAge(state), () -> "the wheat should wait");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersAndPlayersEmptyTheAutoHarvester(GameTestHelper helper) {
        AutoHarvesterBlockEntity harvester = setUp(helper);
        harvester.harvestAround(helper.getLevel(), 4);

        IItemHandler below = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(HARVESTER), Direction.DOWN);
        helper.assertTrue(below != null, "hoppers should be able to reach the harvester");
        helper.assertTrue(below.insertItem(0, new ItemStack(Items.WHEAT_SEEDS), false).getCount() == 1, "nothing goes in");
        int slot = slotOf(harvester.getInventory(), Items.WHEAT);
        ItemStack pulled = below.extractItem(slot, 64, false);
        helper.assertTrue(pulled.is(Items.WHEAT), "a hopper should pull the wheat out, got " + pulled);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(HARVESTER);
        helper.getBlockState(HARVESTER).useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(player.getInventory().countItem(Items.CARROT) >= 1, "right-click should hand over the carrots");
        helper.assertTrue(isEmpty(harvester.getInventory()), "the harvester should be empty after right-click");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autoHarvesterPicksHarvestCraftCrops(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        AutoHarvesterBlockEntity harvester = setUp(helper);
        CropBlock tomato = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
        Item tomatoItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoitem"));
        BlockPos crop = new BlockPos(0, 1, 4);
        helper.setBlock(crop, tomato.getStateForAge(tomato.getMaxAge()));

        harvester.harvestAround(helper.getLevel(), 4);

        helper.assertBlockState(crop, state -> state.is(tomato) && tomato.getAge(state) == 0, () -> "the tomato should be replanted");
        helper.assertTrue(count(harvester.getInventory(), tomatoItem) >= 1, "the harvester should keep the tomatoes");
        helper.succeed();
    }

    /** A harvester in the middle of a 5×5 field with ripe wheat, ripe carrots and young wheat. */
    private static AutoHarvesterBlockEntity setUp(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        helper.setBlock(HARVESTER.below(), Blocks.DIRT);
        helper.setBlock(RIPE_WHEAT, WHEAT.getStateForAge(WHEAT.getMaxAge()));
        helper.setBlock(RIPE_CARROTS, CARROTS.getStateForAge(CARROTS.getMaxAge()));
        helper.setBlock(YOUNG_WHEAT, WHEAT.getStateForAge(3));
        helper.setBlock(HARVESTER, ModRegistries.AUTO_HARVESTER.get());
        return helper.getBlockEntity(HARVESTER);
    }

    private static int count(ItemStackHandler inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).is(item)) {
                total += inventory.getStackInSlot(slot).getCount();
            }
        }
        return total;
    }

    private static int slotOf(ItemStackHandler inventory, Item item) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).is(item)) {
                return slot;
            }
        }
        return 0;
    }

    private static boolean isEmpty(ItemStackHandler inventory) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
