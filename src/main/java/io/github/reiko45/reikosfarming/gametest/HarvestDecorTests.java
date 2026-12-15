package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinBlock;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinBlockEntity;
import io.github.reiko45.reikosfarming.harvestdecor.CarvedPumpkinItem;
import io.github.reiko45.reikosfarming.harvestdecor.Carving;
import io.github.reiko45.reikosfarming.harvestdecor.GourdBlock;
import io.github.reiko45.reikosfarming.harvestdecor.GourdKind;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinCarving;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinFace;
import io.github.reiko45.reikosfarming.harvestdecor.PumpkinLight;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for harvest decor: carving pumpkins, lighting them, gourds, corn stalks and corn shocks. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HarvestDecorTests {
    private static final BlockPos PUMPKIN = new BlockPos(2, 2, 2);

    private HarvestDecorTests() {
    }

    /** A survival player standing just north of the pumpkin, with {@code stack} in hand. */
    private static Player carver(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2.0, 0.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** A cut inside the pumpkin's face that {@code carving} doesn't have yet. */
    private static Carving oneMoreCut(Carving carving) {
        for (int y = 0; y < Carving.SIZE; y++) {
            for (int x = 0; x < Carving.SIZE; x++) {
                if (Carving.inside(x, y) && !carving.isCut(x, y)) {
                    return Carving.EMPTY.with(x, y, true);
                }
            }
        }
        throw new IllegalStateException("every cut is made");
    }

    @GameTest(template = "empty")
    public static void aKnifeCarvesAFaceAndAPumpkinGivesItsSeeds(GameTestHelper helper) {
        helper.setBlock(PUMPKIN, Blocks.PUMPKIN);
        BlockPos pos = helper.absolutePos(PUMPKIN);
        Player player = carver(helper, ItemStack.EMPTY);
        Carving happy = PumpkinFace.HAPPY.carving();
        helper.assertFalse(PumpkinCarving.carve(player, pos, Direction.NORTH, happy), "no knife, no carving");
        ItemStack knife = new ItemStack(HarvestDecor.CARVING_KNIFE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, knife);
        helper.assertFalse(PumpkinCarving.carve(player, pos, Direction.UP, happy), "a face doesn't go on top");
        helper.assertTrue(PumpkinCarving.carve(player, pos, Direction.NORTH, happy), "the knife carves it");
        helper.assertBlockPresent(HarvestDecor.CARVED_PUMPKIN.get(), PUMPKIN);
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.FACING, Direction.NORTH);
        CarvedPumpkinBlockEntity pumpkin = helper.getBlockEntity(PUMPKIN);
        helper.assertTrue(pumpkin.carving().equals(happy), "it has the happy face");
        helper.assertTrue(knife.getDamageValue() == 1, "the knife wears a little");
        helper.assertItemEntityPresent(Items.PUMPKIN_SEEDS, PUMPKIN, 2.0);

        // Carving it again keeps the cuts already made; carving nothing new does nothing.
        helper.assertFalse(PumpkinCarving.carve(player, pos, Direction.SOUTH, happy), "the same face again carves nothing");
        Carving more = oneMoreCut(happy);
        helper.assertTrue(PumpkinCarving.carve(player, pos, Direction.SOUTH, more), "one more cut");
        helper.assertTrue(pumpkin.carving().equals(happy.plus(more)), "the face keeps its cuts and gains one");
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.FACING, Direction.NORTH);
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 2.0, 12.5)));
        helper.assertFalse(PumpkinCarving.carve(player, pos, Direction.NORTH, oneMoreCut(pumpkin.carving())), "not from ten blocks off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aJackOLanternCarvesOnFromItsOwnFace(GameTestHelper helper) {
        helper.setBlock(PUMPKIN, Blocks.JACK_O_LANTERN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.EAST));
        Player player = carver(helper, new ItemStack(HarvestDecor.CARVING_KNIFE.get()));
        Carving classic = PumpkinFace.CLASSIC.carving();
        Carving more = oneMoreCut(classic);
        helper.assertTrue(PumpkinCarving.carve(player, helper.absolutePos(PUMPKIN), Direction.NORTH, more), "a jack o'lantern carves");
        helper.assertBlockPresent(HarvestDecor.CARVED_PUMPKIN.get(), PUMPKIN);
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.FACING, Direction.EAST);
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.LIGHT, PumpkinLight.FLAME);
        CarvedPumpkinBlockEntity pumpkin = helper.getBlockEntity(PUMPKIN);
        helper.assertTrue(pumpkin.carving().equals(classic.plus(more)), "its own face stays, with the new cut");
        helper.assertTrue(helper.getBlockState(PUMPKIN).getLightEmission() == 15, "and it still glows");
        helper.assertItemEntityNotPresent(Items.PUMPKIN_SEEDS, PUMPKIN, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTorchLightsItAndItKeepsItsFaceWhenBroken(GameTestHelper helper) {
        helper.setBlock(PUMPKIN, HarvestDecor.CARVED_PUMPKIN.get());
        CarvedPumpkinBlockEntity pumpkin = helper.getBlockEntity(PUMPKIN);
        Carving cat = PumpkinFace.CAT.carving();
        pumpkin.setCarving(cat);
        Player player = carver(helper, new ItemStack(Items.TORCH));
        helper.useBlock(PUMPKIN, player);
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.LIGHT, PumpkinLight.FLAME);
        helper.assertTrue(helper.getBlockState(PUMPKIN).getLightEmission() == 15, "a torch lights it bright");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the torch went in");

        // Sneaking empty-handed takes the torch out; a soul torch lights it blue and dimmer.
        player.setShiftKeyDown(true);
        helper.useBlock(PUMPKIN, player);
        helper.assertBlockProperty(PUMPKIN, CarvedPumpkinBlock.LIGHT, PumpkinLight.NONE);
        helper.assertTrue(player.getInventory().countItem(Items.TORCH) == 1, "the torch comes back");
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SOUL_TORCH));
        helper.useBlock(PUMPKIN, player);
        helper.assertTrue(helper.getBlockState(PUMPKIN).getLightEmission() == 10, "a soul torch lights it dimmer");

        // Broken, it drops itself with its face and its light, and puts them back when placed.
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PUMPKIN);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos));
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(HarvestDecor.CARVED_PUMPKIN_ITEM.get()), "it drops itself, got " + drops);
        ItemStack dropped = drops.get(0);
        helper.assertTrue(cat.equals(dropped.get(HarvestDecor.CARVING.get())), "with its face");
        helper.assertTrue(CarvedPumpkinItem.light(dropped) == PumpkinLight.SOUL, "and its soul flame");
        helper.assertTrue(dropped.getItem().isEnderMask(dropped, player, null), "worn, endermen leave you be");

        BlockPos stone = new BlockPos(0, 1, 4);
        helper.setBlock(stone, Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped.copy());
        BlockPos stoneAt = helper.absolutePos(stone);
        helper.useBlock(stone, player, new BlockHitResult(Vec3.atCenterOf(stoneAt).add(0, 0.5, 0), Direction.UP, stoneAt, false));
        BlockPos placed = stone.above();
        helper.assertBlockPresent(HarvestDecor.CARVED_PUMPKIN.get(), placed);
        helper.assertBlockProperty(placed, CarvedPumpkinBlock.LIGHT, PumpkinLight.SOUL);
        CarvedPumpkinBlockEntity again = helper.getBlockEntity(placed);
        helper.assertTrue(again.carving().equals(cat), "placed again, it has its face");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gourdsStackUpToThreeAndDropAsMany(GameTestHelper helper) {
        BlockPos shelf = new BlockPos(2, 1, 2);
        BlockPos gourd = shelf.above();
        helper.setBlock(shelf, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GourdKind.WARTY.item(), 5));
        BlockPos shelfAt = helper.absolutePos(shelf);
        helper.useBlock(shelf, player, new BlockHitResult(Vec3.atCenterOf(shelfAt).add(0, 0.5, 0), Direction.UP, shelfAt, false));
        helper.assertBlockProperty(gourd, GourdBlock.GOURDS, 1);
        BlockPos gourdAt = helper.absolutePos(gourd);
        for (int i = 0; i < 3; i++) {
            helper.useBlock(gourd, player, new BlockHitResult(Vec3.atCenterOf(gourdAt), Direction.UP, gourdAt, false));
        }
        helper.assertBlockProperty(gourd, GourdBlock.GOURDS, GourdBlock.MAX_GOURDS);
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "three placed, two left, has " + player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GourdKind.STRIPED.item()));
        helper.useBlock(gourd, player, new BlockHitResult(Vec3.atCenterOf(gourdAt), Direction.UP, gourdAt, false));
        helper.assertBlockPresent(GourdKind.WARTY.block().get(), gourd);

        ServerLevel level = helper.getLevel();
        List<ItemStack> drops = Block.getDrops(level.getBlockState(gourdAt), level, gourdAt, null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(GourdKind.WARTY.item()) && drops.get(0).getCount() == 3,
                "a pile of three drops three, got " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gourdsClimbTrellisesAndRipenMixed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bed = new BlockPos(2, 1, 2);
        helper.setBlock(bed.below(), Blocks.DIRT);
        helper.setBlock(bed, Vineyard.GRAPE_TRELLIS.get());
        BlockPos pos = helper.absolutePos(bed);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seeds = new ItemStack(HarvestDecor.GOURD_SEEDS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        helper.getBlockState(bed).useItemOn(seeds, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
        helper.assertBlockProperty(bed, GrapeTrellisBlock.VINE, VineKind.GOURD);
        GrapeTrellisBlock trellis = Vineyard.GRAPE_TRELLIS.get();
        for (int i = 0; i < GrapeTrellisBlock.MAX_AGE; i++) {
            trellis.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        }
        List<ItemStack> picked = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add),
                "ripe gourds should come off");
        int gourds = picked.stream().filter(stack -> stack.is(HarvestDecor.GOURD_ITEMS_TAG)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(gourds >= 2 && gourds <= 3 && gourds == picked.stream().mapToInt(ItemStack::getCount).sum(),
                "two or three gourds and nothing else, got " + picked);

        // Any gourd gives seeds back.
        var recipes = level.getRecipeManager();
        CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(GourdKind.TURBAN.item())));
        ItemStack back = recipes.getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(back.is(HarvestDecor.GOURD_SEEDS.get()) && back.getCount() == 2, "a gourd gives two seeds, got " + back);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeCornGivesStalksForACornShock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corn = new BlockPos(2, 2, 2);
        helper.setBlock(corn.below(), Blocks.FARMLAND);
        CropBlock crop = CornDrying.CORN_CROP.get();
        BlockPos pos = helper.absolutePos(corn);
        int ripeStalks = 0;
        int youngStalks = 0;
        for (int i = 0; i < 60; i++) {
            BlockState ripe = crop.getStateForAge(crop.getMaxAge());
            ripeStalks += count(Block.getDrops(ripe, level, pos, null));
            youngStalks += count(Block.getDrops(crop.getStateForAge(1), level, pos, null));
        }
        helper.assertTrue(ripeStalks >= 10 && ripeStalks <= 50, "ripe corn gives stalks about half the time, gave " + ripeStalks + " in 60");
        helper.assertTrue(youngStalks == 0, "young corn gives none, gave " + youngStalks);

        // Six stalks and a string tie into a Corn Shock, which stands two blocks tall and drops itself once.
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            grid.add(new ItemStack(HarvestDecor.CORN_STALKS.get()));
        }
        grid.add(new ItemStack(Items.STRING));
        grid.add(ItemStack.EMPTY);
        grid.add(ItemStack.EMPTY);
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ItemStack shock = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(shock.is(HarvestDecor.CORN_SHOCK_ITEM.get()), "six stalks and string make a corn shock, got " + shock);
        BlockPos ground = new BlockPos(4, 1, 4);
        helper.setBlock(ground, Blocks.DIRT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, shock);
        BlockPos groundAt = helper.absolutePos(ground);
        helper.useBlock(ground, player, new BlockHitResult(Vec3.atCenterOf(groundAt).add(0, 0.5, 0), Direction.UP, groundAt, false));
        helper.assertBlockPresent(HarvestDecor.CORN_SHOCK.get(), ground.above());
        helper.assertBlockPresent(HarvestDecor.CORN_SHOCK.get(), ground.above(2));
        BlockPos lower = groundAt.above();
        BlockPos upper = groundAt.above(2);
        helper.assertTrue(Block.getDrops(level.getBlockState(upper), level, upper, null).isEmpty(), "the top half drops nothing");
        List<ItemStack> drops = Block.getDrops(level.getBlockState(lower), level, lower, null);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(HarvestDecor.CORN_SHOCK_ITEM.get()), "the bottom drops the shock, got " + drops);
        helper.succeed();
    }

    private static int count(List<ItemStack> drops) {
        return drops.stream().filter(stack -> stack.is(HarvestDecor.CORN_STALKS.get())).mapToInt(ItemStack::getCount).sum();
    }
}
