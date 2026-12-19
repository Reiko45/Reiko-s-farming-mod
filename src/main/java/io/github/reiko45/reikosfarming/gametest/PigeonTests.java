package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.pigeon.DovecoteBlock;
import io.github.reiko45.reikosfarming.pigeon.DovecoteBlockEntity;
import io.github.reiko45.reikosfarming.pigeon.PigeonEntity;
import io.github.reiko45.reikosfarming.pigeon.Pigeons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Tests for pigeons and the Dovecote: moving in, room for so many, roosting and coming out, guano and eggs after a night in,
 * squabs hatching and staying in, flying and landing, homing from afar, taking eggs and guano out (by hand, shovel and hopper),
 * breaking a dovecote, breeding, and Pigeon Guano fertilizing farmland.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PigeonTests {
    private static final BlockPos DOVECOTE = new BlockPos(2, 2, 2);
    private static final BlockPos BIRD = new BlockPos(1, 1, 1);

    private PigeonTests() {
    }

    private static DovecoteBlockEntity dovecote(GameTestHelper helper) {
        helper.setBlock(DOVECOTE, Pigeons.DOVECOTE.get());
        return (DovecoteBlockEntity) helper.getBlockEntity(DOVECOTE);
    }

    private static PigeonEntity pigeon(GameTestHelper helper, BlockPos pos, PigeonEntity.Variant variant) {
        PigeonEntity pigeon = helper.spawnWithNoFreeWill(Pigeons.ENTITY.get(), pos);
        pigeon.setVariant(variant);
        return pigeon;
    }

    @GameTest(template = "empty")
    public static void aHomelessPigeonMovesIntoADovecoteWithRoom(GameTestHelper helper) {
        DovecoteBlockEntity dovecote = dovecote(helper);
        PigeonEntity pigeon = pigeon(helper, BIRD, PigeonEntity.Variant.BLUE_BAR);
        helper.assertTrue(pigeon.checkHome(), "a pigeon with no home moves into the dovecote nearby");
        helper.assertTrue(helper.absolutePos(DOVECOTE).equals(pigeon.getHome()) && dovecote.isHomeOf(pigeon),
                "it lives there now, home " + pigeon.getHome());
        helper.assertTrue(pigeon.hasRestriction() && pigeon.getRestrictRadius() == Pigeons.radius(),
                "and keeps within " + Pigeons.radius() + " blocks of it by day");
        helper.assertTrue(dovecote.pigeonCount() == 1, "the dovecote counts one pigeon, counts " + dovecote.pigeonCount());

        List<PigeonEntity> more = new ArrayList<>();
        for (int i = 1; i < Pigeons.capacity(); i++) {
            PigeonEntity other = pigeon(helper, new BlockPos(1 + i % 3, 1, 3), PigeonEntity.Variant.CHECKER);
            helper.assertTrue(dovecote.takeIn(other), "room for pigeon " + (i + 1));
            more.add(other);
        }
        PigeonEntity extra = pigeon(helper, new BlockPos(3, 1, 1), PigeonEntity.Variant.RED);
        helper.assertFalse(dovecote.hasRoom() || dovecote.takeIn(extra), "with " + Pigeons.capacity() + " it's full");

        // A dovecote broken under it is no home.
        helper.setBlock(DOVECOTE, Blocks.AIR);
        pigeon.setHome(helper.absolutePos(DOVECOTE));
        helper.assertTrue(pigeon.homeDovecote() == null, "a dovecote that's gone is no home");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void pigeonsGoInToRoostAndComeOutWithGuanoAndEggs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DovecoteBlockEntity dovecote = dovecote(helper);
        PigeonEntity pigeon = pigeon(helper, BIRD, PigeonEntity.Variant.WHITE);
        helper.assertTrue(dovecote.admit(pigeon), "a pigeon goes in");
        helper.assertTrue(pigeon.isRemoved() && dovecote.insideCount() == 1, "and is inside, not out in the world");
        helper.assertBlockProperty(DOVECOTE, DovecoteBlock.OCCUPIED, true);

        // Night falls with it inside, and in the morning it comes out.
        dovecote.tick(level, true, true);
        helper.assertTrue(dovecote.insideCount() == 1, "it stays in through the night");
        dovecote.tick(level, false, false);
        helper.assertTrue(dovecote.insideCount() == 0, "by day it comes out");
        List<PigeonEntity> out = level.getEntitiesOfClass(PigeonEntity.class, new AABB(helper.absolutePos(DOVECOTE)).inflate(2));
        helper.assertTrue(out.size() == 1 && out.get(0).getVariant() == PigeonEntity.Variant.WHITE
                && helper.absolutePos(DOVECOTE).equals(out.get(0).getHome()), "the same pigeon is out by the dovecote, " + out);
        helper.assertTrue(dovecote.guanoCount() >= 1, "it left its guano after a night in, " + dovecote.guanoCount());
        helper.assertBlockProperty(DOVECOTE, DovecoteBlock.OCCUPIED, false);

        // Nights in: now and then an egg too. (That first night may have laid one already, so start from empty nests.)
        PigeonEntity again = out.get(0);
        dovecote.setEggs(0);
        int eggs = 0;
        for (int night = 0; night < 40; night++) {
            eggs += dovecote.roosted(again, level.random);
        }
        helper.assertTrue(eggs > 0 && dovecote.eggCount() == eggs, "a pigeon roosting night after night lays, laid " + eggs);
        helper.assertTrue(dovecote.guanoCount() == DovecoteBlockEntity.MAX_GUANO, "and the guano heaps up to "
                + DovecoteBlockEntity.MAX_GUANO + ", is " + dovecote.guanoCount());

        // Out on its own: no doors open, no way out.
        dovecote.admit(again);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(DOVECOTE.relative(side), Blocks.STONE);
        }
        helper.assertTrue(dovecote.release(level) == null && dovecote.insideCount() == 1, "with every hole blocked it stays in");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void eggsLeftInADovecoteHatchIntoSquabsThatStayIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DovecoteBlockEntity dovecote = dovecote(helper);
        PigeonEntity parent = pigeon(helper, BIRD, PigeonEntity.Variant.RED);
        dovecote.admit(parent);
        dovecote.setEggs(6);
        int hatched = 0;
        for (int morning = 0; morning < 40 && hatched == 0; morning++) {
            hatched = dovecote.hatchEggs(level, level.random);
        }
        helper.assertTrue(hatched > 0 && dovecote.squabCount() == hatched && dovecote.eggCount() == 6 - hatched,
                "eggs hatch into squabs in the nest, hatched " + hatched + ", squabs " + dovecote.squabCount());
        helper.assertTrue(dovecote.pigeonCount() == 1 + hatched, "and they count as its pigeons, " + dovecote.pigeonCount());

        // The parent goes out; the squabs stay in until they're grown.
        PigeonEntity out = dovecote.release(level);
        helper.assertTrue(out != null && out.getVariant() == PigeonEntity.Variant.RED, "the grown pigeon comes out");
        helper.assertTrue(dovecote.release(level) == null && dovecote.insideCount() == hatched, "the squabs don't");
        for (int second = 0; second < 1200; second++) {
            dovecote.tick(level, true, false);
        }
        PigeonEntity grown = dovecote.release(level);
        helper.assertTrue(grown != null && !grown.isBaby() && grown.getVariant() == PigeonEntity.Variant.RED,
                "grown, a squab comes out like its parent, " + grown);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPigeonFliesAndLandsAgain(GameTestHelper helper) {
        PigeonEntity pigeon = pigeon(helper, BIRD, PigeonEntity.Variant.CHECKER);
        helper.assertFalse(pigeon.isFlying(), "a pigeon starts out walking");
        helper.assertTrue(pigeon.getNavigation() instanceof GroundPathNavigation, "on a walking path");
        pigeon.takeOff();
        helper.assertTrue(pigeon.isFlying() && pigeon.getNavigation() instanceof FlyingPathNavigation, "takes off and flies");
        pigeon.land();
        helper.assertTrue(!pigeon.isFlying() && pigeon.getNavigation() instanceof GroundPathNavigation && !pigeon.isNoGravity(),
                "and lands to walk again");
        helper.assertFalse(pigeon.causeFallDamage(20.0F, 1.0F, helper.getLevel().damageSources().fall()), "it never hurts itself falling");

        // What it is and where it lives is kept.
        pigeon.setHome(helper.absolutePos(DOVECOTE));
        CompoundTag saved = new CompoundTag();
        pigeon.saveWithoutId(saved);
        PigeonEntity copy = Pigeons.ENTITY.get().create(helper.getLevel());
        copy.load(saved);
        helper.assertTrue(copy.getVariant() == PigeonEntity.Variant.CHECKER && helper.absolutePos(DOVECOTE).equals(copy.getHome()),
                "its colour and home are saved, " + copy.getVariant() + " " + copy.getHome());
        copy.discard();
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPigeonCarriedFarOffFliesHome(GameTestHelper helper) {
        DovecoteBlockEntity dovecote = dovecote(helper);
        PigeonEntity pigeon = pigeon(helper, BIRD, PigeonEntity.Variant.BLUE_BAR);
        dovecote.takeIn(pigeon);
        helper.assertTrue(pigeon.homeFromAfar(), "out of sight a long way off, it's home");
        helper.assertTrue(pigeon.isRemoved() && dovecote.insideCount() == 1, "and in its dovecote");

        PigeonEntity stray = pigeon(helper, new BlockPos(3, 1, 3), PigeonEntity.Variant.RED);
        dovecote.takeIn(stray);
        helper.setBlock(DOVECOTE, Blocks.AIR);
        helper.assertFalse(stray.homeFromAfar(), "with its dovecote gone it has nowhere to get to");
        helper.assertTrue(stray.getHome() == null && !stray.isRemoved(), "and no home");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void eggsAndGuanoComeOutByHandShovelAndHopper(GameTestHelper helper) {
        DovecoteBlockEntity dovecote = dovecote(helper);
        dovecote.setEggs(3);
        dovecote.addGuano(5);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(DOVECOTE, player);
        helper.assertTrue(player.getInventory().countItem(Pigeons.PIGEON_EGG.get()) == 3 && dovecote.eggCount() == 0,
                "an empty hand takes the eggs");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        helper.useBlock(DOVECOTE, player);
        helper.assertTrue(player.getInventory().countItem(Pigeons.PIGEON_GUANO.get()) == 5 && dovecote.guanoCount() == 0,
                "a shovel scrapes out the guano");

        dovecote.setEggs(2);
        dovecote.addGuano(4);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(DOVECOTE), Direction.DOWN);
        helper.assertTrue(handler != null, "a hopper can reach into it");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT_SEEDS), false).getCount() == 1, "nothing goes in");
        ItemStack eggs = handler.extractItem(0, 64, false);
        ItemStack guano = handler.extractItem(1, 64, false);
        helper.assertTrue(eggs.is(Pigeons.PIGEON_EGG.get()) && eggs.getCount() == 2 && guano.is(Pigeons.PIGEON_GUANO.get())
                && guano.getCount() == 4, "a hopper takes the eggs and guano, took " + eggs + " and " + guano);

        // Broken, it lets its pigeons out and drops what's in it.
        PigeonEntity pigeon = pigeon(helper, BIRD, PigeonEntity.Variant.WHITE);
        dovecote.admit(pigeon);
        dovecote.setEggs(1);
        helper.getLevel().destroyBlock(helper.absolutePos(DOVECOTE), true);
        List<PigeonEntity> out = helper.getLevel().getEntitiesOfClass(PigeonEntity.class, helper.getBounds().inflate(2));
        helper.assertTrue(out.size() == 1 && out.get(0).getHome() == null, "the pigeon is out, homeless, " + out);
        helper.assertTrue(!drops(helper, Pigeons.PIGEON_EGG.get()).isEmpty() && !drops(helper, Pigeons.DOVECOTE_ITEM.get()).isEmpty(),
                "and the egg and the dovecote drop");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void pigeonsBreedAndTheirSquabsTakeAfterThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PigeonEntity a = pigeon(helper, BIRD, PigeonEntity.Variant.WHITE);
        PigeonEntity b = pigeon(helper, new BlockPos(3, 1, 1), PigeonEntity.Variant.WHITE);
        helper.assertTrue(a.isFood(new ItemStack(Items.WHEAT_SEEDS)) && !a.isFood(new ItemStack(Items.WHEAT)), "they eat seeds");
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        a.setInLove(player);
        b.setInLove(player);
        helper.assertTrue(a.canMate(b), "two pigeons in love mate");
        int white = 0;
        for (int i = 0; i < 40; i++) {
            PigeonEntity squab = (PigeonEntity) a.getBreedOffspring(level, b);
            if (squab != null && squab.getVariant() == PigeonEntity.Variant.WHITE) {
                white++;
            }
            if (squab != null) {
                squab.discard();
            }
        }
        helper.assertTrue(white >= 30, "two white pigeons have white squabs, mostly: " + white + " of 40");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.STONY_SHORE).is(Pigeons.SPAWNS_IN),
                "pigeons live on stony shores");
        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(Pigeons.PIGEON_EGG.get())) == Pigeons.ENTITY.get(),
                "a Pigeon Egg hatches into a pigeon in an Incubator");
        helper.assertTrue(new ItemStack(Pigeons.PIGEON_EGG.get()).is(net.neoforged.neoforge.common.Tags.Items.EGGS), "it's an egg");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void pigeonGuanoFertilizesTheFarmlandRoundIt(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Pigeons.PIGEON_GUANO.get(), 2));
        helper.useBlock(new BlockPos(2, 0, 2), player);
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.assertBlockState(new BlockPos(x, 0, z), state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                        && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.GROWTH,
                        () -> "guano works Growth fertilizer into the 3x3 round it");
            }
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "using one");
        helper.assertTrue(Pigeons.PIGEON_GUANO.get() instanceof SoilFertilizerItem, "the Rotary Tiller takes it like fertilizer");
        helper.assertTrue(Pigeons.PIGEON_GUANO.get().builtInRegistryHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null,
                "and it composts");
        helper.succeed();
    }

    private static List<ItemEntity> drops(GameTestHelper helper, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), drop -> drop.getItem().is(item));
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
