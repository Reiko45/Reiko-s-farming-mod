package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.leather.Harnesses;
import io.github.reiko45.reikosfarming.leather.LeatherApronItem;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.leather.ToolBeltItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the leather goods: the Harness on a draft animal, the Leather Apron against burns, and the Tool Belt. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LeatherworkTests {
    private LeatherworkTests() {
    }

    @GameTest(template = "empty")
    public static void aHarnessGoesOnTameGrownDraftAnimals(GameTestHelper helper) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(1, 1, 1));
        Horse foal = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(3, 1, 1));
        foal.setBaby(true);
        foal.setTamed(true);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));

        helper.assertFalse(Harnesses.putOn(horse), "an untamed horse won't take a harness");
        helper.assertFalse(Harnesses.putOn(foal), "nor will a foal");
        helper.assertFalse(Harnesses.putOn(cow), "nor a cow");
        helper.assertTrue(Harnesses.sweepFactor(horse) == 1.0F, "without a harness a horse walks a sweep at its own pace");
        horse.setTamed(true);
        helper.assertTrue(Harnesses.putOn(horse) && Harnesses.isHarnessed(horse), "a tame horse takes one");
        helper.assertFalse(Harnesses.putOn(horse), "but only one");
        helper.assertTrue(Math.abs(Harnesses.sweepFactor(horse) - (1.0F + Harnesses.boost())) < 1.0E-4,
                "in harness it walks a sweep " + Harnesses.boost() + " faster, not " + Harnesses.sweepFactor(horse));
        helper.assertTrue(Harnesses.takeOff(horse).is(Leatherwork.HARNESS.get()) && !Harnesses.isHarnessed(horse), "it comes off again");

        Harnesses.putOn(horse);
        horse.kill();
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, horse.getBoundingBox().inflate(3.0),
                item -> item.getItem().is(Leatherwork.HARNESS.get()));
        helper.assertTrue(dropped.size() == 1, "a horse that dies drops its harness, dropped " + dropped.size());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void anApronTakesHalfTheBurnOutOfFire(GameTestHelper helper) {
        Player burned = apron(helper);
        Player pricked = apron(helper);
        helper.assertTrue(LeatherApronItem.isWearing(burned), "the apron should count as worn on the chest");
        burned.hurt(burned.damageSources().inFire(), 6.0F);
        pricked.hurt(pricked.damageSources().cactus(), 6.0F);
        float burn = burned.getMaxHealth() - burned.getHealth();
        float prick = pricked.getMaxHealth() - pricked.getHealth();
        helper.assertTrue(prick > 0.0F && burn > 0.0F, "both should be hurt: " + burn + " and " + prick);
        double expected = prick * (1.0 - LeatherApronItem.protection());
        helper.assertTrue(Math.abs(burn - expected) < 0.51, "fire should hurt " + LeatherApronItem.protection() + " less than a cactus: "
                + burn + " against " + prick);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aToolBeltHandsOverTheRightTool(GameTestHelper helper) {
        ItemStack belt = new ItemStack(Leatherwork.TOOL_BELT.get());
        helper.assertFalse(ToolBeltItem.add(belt, new ItemStack(Items.DIRT)), "dirt isn't a tool");
        helper.assertFalse(ToolBeltItem.add(belt, new ItemStack(Items.IRON_CHESTPLATE)), "nor is armour");
        helper.assertTrue(ToolBeltItem.add(belt, new ItemStack(Items.IRON_PICKAXE)), "a pickaxe hangs on it");
        helper.assertTrue(ToolBeltItem.add(belt, new ItemStack(Items.IRON_AXE)), "and an axe");
        for (int i = 2; i < ToolBeltItem.SLOTS; i++) {
            helper.assertTrue(ToolBeltItem.add(belt, new ItemStack(Items.WOODEN_HOE)), "it has " + ToolBeltItem.SLOTS + " loops");
        }
        helper.assertFalse(ToolBeltItem.add(belt, new ItemStack(Items.SHEARS)), "and no more");
        ToolBeltItem.removeLast(belt);
        ToolBeltItem.removeLast(belt);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(20, belt);
        helper.assertTrue(ToolBeltItem.pickTool(player, Blocks.STONE.defaultBlockState()), "an empty hand at stone takes a tool");
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_PICKAXE), "the pickaxe, not " + player.getMainHandItem());
        helper.assertTrue(ToolBeltItem.pickTool(player, Blocks.OAK_LOG.defaultBlockState()), "at a log it swaps");
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_AXE), "for the axe, not " + player.getMainHandItem());
        helper.assertTrue(ToolBeltItem.tools(belt).stream().anyMatch(tool -> tool.is(Items.IRON_PICKAXE)), "the pickaxe goes back on the belt");
        helper.assertFalse(ToolBeltItem.pickTool(player, Blocks.OAK_PLANKS.defaultBlockState()), "the axe is already best for planks");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
        helper.assertFalse(ToolBeltItem.pickTool(player, Blocks.STONE.defaultBlockState()), "a block in hand is left there");
        helper.succeed();
    }

    private static Player apron(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Leatherwork.LEATHER_APRON.get()));
        player.setHealth(player.getMaxHealth());
        return player;
    }
}
