package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.woodlot.CoppiceStoolBlock;
import io.github.reiko45.reikosfarming.woodlot.CoppiceWood;
import io.github.reiko45.reikosfarming.woodlot.FirewoodPileBlock;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the woodlot: saplings cut back to coppice stools, poles regrowing and cut for firewood, and firewood piles. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WoodlotTests {
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private WoodlotTests() {
    }

    @GameTest(template = "empty")
    public static void anAxeCutsASaplingBackToACoppiceStool(GameTestHelper helper) {
        ground(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(MIDDLE);
        for (CoppiceWood wood : CoppiceWood.values()) {
            helper.assertTrue(CoppiceWood.ofSapling(wood.sapling()) == wood, wood + "'s sapling should be known");
            helper.setBlock(MIDDLE, wood.sapling());
            ItemStack axe = new ItemStack(Items.IRON_AXE);
            player.setItemInHand(InteractionHand.MAIN_HAND, axe);
            axe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
            BlockState state = helper.getBlockState(MIDDLE);
            helper.assertTrue(state.is(Woodlot.stool(wood).get()), "an axe should cut a " + wood + " sapling back to a stool, got " + state);
            helper.assertTrue(state.getValue(CoppiceStoolBlock.GROWTH) == 0, "a new stool is bare");
            helper.assertTrue(axe.getDamageValue() == 1, "cutting it back wears the axe");
            helper.assertTrue(state.is(Woodlot.COPPICE_STOOLS), "stools are tagged");
        }
        helper.assertTrue(Config.COPPICING.get(), "coppicing is on by default");
        helper.assertTrue(Woodlot.stools().size() == CoppiceWood.values().length, "a stool for every wood");
        // An axe on a log still strips it.
        helper.setBlock(MIDDLE, Blocks.OAK_LOG);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        axe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false)));
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, MIDDLE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stoolsRegrowPolesThatAnAxeCutsForFirewood(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        helper.setBlock(MIDDLE, Woodlot.stool(CoppiceWood.OAK).get());
        BlockPos pos = helper.absolutePos(MIDDLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);

        // A bare stool has nothing to cut yet.
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(axe.getDamageValue() == 0, "nothing to cut on a bare stool");
        helper.assertTrue(CoppiceStoolBlock.cut(level, pos, helper.getBlockState(MIDDLE), player, axe).isEmpty(), "cutting a bare stool gives nothing");
        helper.assertBlockPresent(Woodlot.stool(CoppiceWood.OAK).get(), MIDDLE);

        // The shoots grow up into poles in the light.
        for (int i = 0; i < 2000 && !CoppiceStoolBlock.isGrown(helper.getBlockState(MIDDLE)); i++) {
            helper.getBlockState(MIDDLE).randomTick(level, pos, level.getRandom());
        }
        helper.assertTrue(CoppiceStoolBlock.isGrown(helper.getBlockState(MIDDLE)), "the poles should grow back");
        helper.assertFalse(helper.getBlockState(MIDDLE).isRandomlyTicking(), "grown poles wait to be cut");

        // Cutting them gives firewood, a log and maybe sticks, and leaves the stool to grow again.
        List<ItemStack> drops = CoppiceStoolBlock.cut(level, pos, helper.getBlockState(MIDDLE), player, axe);
        int firewood = count(drops, Woodlot.FIREWOOD.get().asItem().getDefaultInstance());
        int logs = count(drops, new ItemStack(Blocks.OAK_LOG));
        int sticks = count(drops, new ItemStack(Items.STICK));
        helper.assertTrue(firewood >= 3 && firewood <= 5, "three to five firewood, got " + drops);
        helper.assertTrue(logs == 1, "one log, got " + drops);
        helper.assertTrue(sticks <= 2, "up to two sticks, got " + drops);
        helper.assertBlockProperty(MIDDLE, CoppiceStoolBlock.GROWTH, 0);

        // By hand with an axe: the poles drop on top and the axe wears.
        CoppiceStoolBlock.grow(level, pos, helper.getBlockState(MIDDLE));
        CoppiceStoolBlock.grow(level, pos, helper.getBlockState(MIDDLE));
        CoppiceStoolBlock.grow(level, pos, helper.getBlockState(MIDDLE));
        helper.assertTrue(CoppiceStoolBlock.isGrown(helper.getBlockState(MIDDLE)), "grown again");
        helper.useBlock(MIDDLE, player);
        helper.assertBlockProperty(MIDDLE, CoppiceStoolBlock.GROWTH, 0);
        helper.assertTrue(axe.getDamageValue() == 1, "cutting the poles wears the axe");
        helper.assertItemEntityPresent(Woodlot.FIREWOOD.get(), MIDDLE.above(), 2.0);
        helper.assertItemEntityPresent(Items.OAK_LOG, MIDDLE.above(), 2.0);

        // Only an axe cuts them: a bare hand does nothing.
        for (int i = 0; i < CoppiceStoolBlock.GROWN; i++) {
            CoppiceStoolBlock.grow(level, pos, helper.getBlockState(MIDDLE));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(MIDDLE, player);
        helper.assertTrue(CoppiceStoolBlock.isGrown(helper.getBlockState(MIDDLE)), "a bare hand doesn't cut the poles");
        helper.assertTrue(CoppiceStoolBlock.isAxe(new ItemStack(Items.WOODEN_AXE)) && !CoppiceStoolBlock.isAxe(new ItemStack(Items.SHEARS)),
                "axes cut poles, shears don't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenStoolsGiveThemselvesAndTheirPoles(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MIDDLE);
        CoppiceStoolBlock stool = Woodlot.stool(CoppiceWood.BIRCH).get();
        List<ItemStack> bare = Block.getDrops(stool.defaultBlockState(), level, pos, null);
        helper.assertTrue(bare.size() == 1 && bare.getFirst().is(Woodlot.stoolItem(CoppiceWood.BIRCH).get()), "a bare stool gives itself, gave " + bare);
        List<ItemStack> grown = Block.getDrops(stool.defaultBlockState().setValue(CoppiceStoolBlock.GROWTH, CoppiceStoolBlock.GROWN), level, pos, null);
        helper.assertTrue(count(grown, new ItemStack(Woodlot.stoolItem(CoppiceWood.BIRCH).get())) == 1, "a grown stool gives itself");
        helper.assertTrue(count(grown, new ItemStack(Blocks.BIRCH_LOG)) == 1 && count(grown, new ItemStack(Woodlot.FIREWOOD.get())) >= 3,
                "and its poles, gave " + grown);

        // Stools are planted back on dirt like saplings.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack item = new ItemStack(Woodlot.stoolItem(CoppiceWood.SPRUCE).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos grass = helper.absolutePos(new BlockPos(1, 0, 1));
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(grass).add(0, 0.5, 0), Direction.UP, grass, false)));
        helper.assertBlockPresent(Woodlot.stool(CoppiceWood.SPRUCE).get(), new BlockPos(1, 1, 1));
        helper.assertTrue(new ItemStack(Woodlot.stoolItem(CoppiceWood.OAK).get()).getBurnTime(RecipeType.SMELTING) == 300, "stools burn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void firewoodStacksIntoPilesAndBurns(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(-90); // facing east: the pieces lie along the way you look
        ItemStack firewood = new ItemStack(Woodlot.FIREWOOD.get(), 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, firewood);
        BlockPos grass = helper.absolutePos(MIDDLE.below());
        firewood.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(grass).add(0, 0.5, 0), Direction.UP, grass, false)));
        helper.assertBlockPresent(Woodlot.FIREWOOD_PILE.get(), MIDDLE);
        helper.assertBlockProperty(MIDDLE, FirewoodPileBlock.PIECES, 1);
        helper.assertBlockProperty(MIDDLE, FirewoodPileBlock.AXIS, Direction.Axis.X);

        // Each piece placed on the pile adds to it, up to a full stack of sixteen.
        BlockPos pile = helper.absolutePos(MIDDLE);
        for (int i = 2; i <= FirewoodPileBlock.MAX_PIECES; i++) {
            firewood.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pile), Direction.UP, pile, false)));
            helper.assertBlockProperty(MIDDLE, FirewoodPileBlock.PIECES, i);
        }
        helper.assertTrue(firewood.getCount() == 64 - FirewoodPileBlock.MAX_PIECES, "each piece comes from the stack");
        helper.assertTrue(FirewoodPileBlock.rows(FirewoodPileBlock.MAX_PIECES) == 4 && FirewoodPileBlock.rows(5) == 2, "four to a row");
        // A full pile takes no more: the next piece starts a pile on top.
        firewood.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pile).add(0, 0.5, 0), Direction.UP, pile, false)));
        helper.assertBlockPresent(Woodlot.FIREWOOD_PILE.get(), MIDDLE.above());
        helper.assertBlockProperty(MIDDLE.above(), FirewoodPileBlock.PIECES, 1);

        List<ItemStack> drops = Block.getDrops(helper.getBlockState(MIDDLE), level, pile, null);
        helper.assertTrue(count(drops, new ItemStack(Woodlot.FIREWOOD.get())) == FirewoodPileBlock.MAX_PIECES, "a pile gives back its pieces, gave " + drops);
        helper.assertTrue(helper.getBlockState(MIDDLE).isFlammable(level, pile, Direction.UP), "a woodpile burns");
        helper.assertTrue(new ItemStack(Woodlot.FIREWOOD.get()).getBurnTime(RecipeType.SMELTING) == 400, "firewood burns for two items");

        // Taking the ground away brings the pile down.
        helper.setBlock(MIDDLE.above(), Blocks.AIR);
        helper.setBlock(MIDDLE.below(), Blocks.AIR);
        helper.assertBlockNotPresent(Woodlot.FIREWOOD_PILE.get(), MIDDLE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void woodlotRecipesAndWordsAreThere(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : List.of("charcoal_kiln", "charcoal_brazier", "campfire_from_firewood", "yield_fertilizer_from_wood_ash",
                "charring/logs", "charring/firewood", "charring/bamboo_blocks")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should be there");
        }
        helper.assertTrue(recipes.byKey(ResourceLocation.withDefaultNamespace("campfire")).isPresent(), "the vanilla campfire stays");
        Language language = Language.getInstance();
        for (String key : List.of("almanac.reikosfarming.tools.coppicing", "almanac.reikosfarming.tools.charcoal",
                "block.reikosfarming.coppice_stool.growing", "block.reikosfarming.charcoal_kiln.cannot_light.too_little",
                "block.reikosfarming.charcoal_kiln.cannot_light.full", "block.reikosfarming.charcoal_kiln.cannot_light.empty",
                "block.reikosfarming.charcoal_brazier.no_fuel", "item.reikosfarming.wood_ash.blighted")) {
            helper.assertTrue(language.has(key), key + " should be translated");
        }
        for (CoppiceWood wood : CoppiceWood.values()) {
            helper.assertTrue(language.has(Woodlot.stool(wood).get().getDescriptionId()), wood + " stool should have a name");
        }
        helper.succeed();
    }

    private static int count(List<ItemStack> stacks, ItemStack item) {
        int count = 0;
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItem(stack, item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }
}
