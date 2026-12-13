package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.datagen.ModBiomeModifierProvider;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlockEntity;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.silk.MulberryBushBlock;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.silk.SilkwormTrayBlock;
import io.github.reiko45.reikosfarming.silk.SilkwormTrayBlockEntity;
import io.github.reiko45.reikosfarming.silk.TrayStage;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.LoomCloth;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlock;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Tests for mulberry bushes, the Silkworm Tray, and the silk its cocoons reel into. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SilkwormTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos BUSH = new BlockPos(2, 1, 2);
    private static final BlockPos TRAY = new BlockPos(2, 1, 2);
    private static final BlockPos LOOM = new BlockPos(0, 1, 0);
    private static final BlockPos VAT = new BlockPos(4, 1, 0);

    private SilkwormTests() {
    }

    // --- Mulberry bushes

    @GameTest(template = "empty")
    public static void cuttingsGrowIntoMulberryBushesThatArePickedForLeaves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BUSH);
        helper.setBlock(SOIL, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Sericulture.MULBERRY_CUTTING.get(), 2));
        plantOn(helper, player);
        helper.assertBlockPresent(Blocks.AIR, BUSH);
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        plantOn(helper, player);
        helper.assertBlockPresent(Sericulture.MULBERRY_BUSH.get(), BUSH);
        helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, 0);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use the cutting");

        MulberryBushBlock bush = Sericulture.MULBERRY_BUSH.get();
        for (int age = 1; age <= MulberryBushBlock.MAX_AGE; age++) {
            helper.assertTrue(bush.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "an unripe bush takes bone meal");
            bush.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
            helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, age);
        }
        helper.assertTrue(MulberryBushBlock.isRipe(level.getBlockState(pos)), "it should be ripe");
        helper.assertFalse(level.getBlockState(pos).isRandomlyTicking(), "a ripe bush has nothing left to grow");

        // By hand: two or three leaves and a mulberry or two, and the bush grows more.
        clearItems(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(BUSH, player);
        int leaves = droppedCount(helper, Sericulture.MULBERRY_LEAVES.get());
        int berries = droppedCount(helper, Sericulture.mulberries());
        helper.assertTrue(leaves >= 2 && leaves <= 3, "picking should give 2 or 3 Mulberry Leaves, got " + leaves);
        helper.assertTrue(berries >= 1 && berries <= 2, "and 1 or 2 mulberries, got " + berries);
        helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, MulberryBushBlock.PICKED_AGE);
        clearItems(helper);
        helper.useBlock(BUSH, player);
        helper.assertTrue(droppedCount(helper, Sericulture.MULBERRY_LEAVES.get()) == 0, "a picked bush has nothing more to pick");

        // The harvesters pick it the same way.
        helper.setBlock(BUSH, ripeBush());
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a ripe bush is a ripe crop to the harvesters");
        List<ItemStack> drops = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                "the harvesters should pick a ripe bush");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(Sericulture.MULBERRY_LEAVES.get())), "the harvesters should get leaves");
        helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, MulberryBushBlock.PICKED_AGE);

        // Shears snip a cutting off a grown bush; broken, a bush gives its cutting back.
        clearItems(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        helper.useBlock(BUSH, player);
        helper.assertTrue(droppedCount(helper, Sericulture.MULBERRY_CUTTING.get()) == 1, "shears should snip a cutting");
        helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, MulberryBushBlock.SNIPPED_AGE);
        helper.setBlock(BUSH, ripeBush());
        clearItems(helper);
        level.destroyBlock(pos, true);
        helper.assertTrue(droppedCount(helper, Sericulture.MULBERRY_CUTTING.get()) == 1, "a broken bush should drop its cutting");
        helper.assertTrue(droppedCount(helper, Sericulture.MULBERRY_LEAVES.get()) >= 1, "and a ripe one some leaves");
        clearItems(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pickingSometimesFindsSilkwormEggs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BUSH);
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        int eggs = 0;
        int picks = 400;
        for (int i = 0; i < picks; i++) {
            helper.setBlock(BUSH, ripeBush());
            List<ItemStack> drops = new ArrayList<>();
            MulberryBushBlock.pick(level, pos, level.getBlockState(pos), null, drops::add);
            eggs += drops.stream().filter(stack -> stack.is(Sericulture.SILKWORM_EGGS.get())).mapToInt(ItemStack::getCount).sum();
        }
        // About 20 in 400 at the default 5%.
        helper.assertTrue(eggs > 0 && eggs < 60, picks + " picks should find a few eggs, found " + eggs);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mulberriesFollowHarvestCraftAndGrowWild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
        Item mulberry = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "mulberryitem");
        helper.assertTrue(Sericulture.mulberries() == (crops ? mulberry : Sericulture.MULBERRIES.get()),
                "a bush should give " + (crops ? "HarvestCraft's mulberries" : "Mulberries") + ", gives " + Sericulture.mulberries());
        ItemStack ours = new ItemStack(Sericulture.MULBERRIES.get());
        helper.assertTrue(ours.is(ModTags.Items.crop("mulberry")) && ours.is(ModTags.Items.fruit("mulberry")),
                "Mulberries should share HarvestCraft's tags, for its dishes");
        helper.assertTrue(new ItemStack(Sericulture.MULBERRY_LEAVES.get()).is(Sericulture.SILKWORM_FOOD), "the leaves are silkworm food");

        List<Almanac.Entry> entries = Almanac.entries(level);
        helper.assertTrue(entries.stream().anyMatch(entry -> entry.seed() == Sericulture.MULBERRY_CUTTING.get()),
                "the Almanac should list the mulberry bush");

        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.FOREST).is(Sericulture.HAS_WILD_MULBERRY_BUSHES), "mulberries grow wild in forests");
        helper.assertFalse(biomes.getHolderOrThrow(Biomes.DESERT).is(Sericulture.HAS_WILD_MULBERRY_BUSHES), "but not in deserts");
        helper.assertTrue(level.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ModBiomeModifierProvider.WILD_MULBERRY_BUSHES_MODIFIER), "the wild mulberry biome modifier should load");
        var patch = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(ModBiomeModifierProvider.WILD_MULBERRY_BUSHES);
        var single = ((RandomPatchConfiguration) patch.config()).feature().value();
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        helper.assertTrue(single.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(BUSH)),
                "a wild bush should grow on grass");
        helper.assertBlockProperty(BUSH, MulberryBushBlock.AGE, MulberryBushBlock.MAX_AGE);

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        for (Item sold : List.of(Sericulture.MULBERRY_CUTTING.get(), Sericulture.SILKWORM_EGGS.get())) {
            helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                    .anyMatch(offer -> offer != null && offer.getResult().is(sold)), "wandering traders should sell " + sold);
        }
        helper.succeed();
    }

    // --- The Silkworm Tray

    @GameTest(template = "empty")
    public static void silkwormsHatchEatLeavesAndSpinCocoons(GameTestHelper helper) {
        SilkwormTrayBlockEntity tray = placeTray(helper);
        int need = SilkwormTrayBlockEntity.leavesToSpin();
        int eatTime = Config.SILKWORM_EAT_TIME.get();
        helper.assertTrue(tray.getStage() == TrayStage.EMPTY, "a new tray is empty");
        tray.advance(Config.SILKWORM_HATCH_TIME.get());
        helper.assertTrue(tray.getStage() == TrayStage.EMPTY, "with no eggs, nothing happens");

        // Eggs start a batch at once, using one of them.
        helper.assertTrue(tray.add(new ItemStack(Sericulture.SILKWORM_EGGS.get(), 3)) == 3, "eggs should go on the tray");
        helper.assertTrue(tray.getStage() == TrayStage.EGGS && tray.getEggs().getCount() == 2, "a batch should start from one egg");
        helper.assertBlockProperty(TRAY, SilkwormTrayBlock.STAGE, TrayStage.EGGS);
        tray.advance(Config.SILKWORM_HATCH_TIME.get() - 1);
        helper.assertTrue(tray.getStage() == TrayStage.EGGS, "the eggs take their time to hatch");
        tray.advance(1);
        helper.assertTrue(tray.getStage() == TrayStage.SMALL, "then hatch into small silkworms");

        // Without leaves they wait.
        tray.advance(eatTime * 5);
        helper.assertTrue(tray.getStage() == TrayStage.SMALL && tray.getEaten() == 0, "hungry silkworms wait for leaves");
        helper.assertFalse(tray.add(new ItemStack(Items.OAK_LEAVES)) > 0, "oak leaves aren't silkworm food");
        helper.assertTrue(tray.add(new ItemStack(Sericulture.MULBERRY_LEAVES.get(), need + 2)) == need + 2, "mulberry leaves should go on");
        helper.assertBlockProperty(TRAY, SilkwormTrayBlock.LEAVES, true);
        tray.advance(eatTime * (need / 2));
        helper.assertTrue(tray.getEaten() == need / 2 && tray.getStage() == TrayStage.LARGE,
                "after eating half their leaves they should be big, ate " + tray.getEaten() + " and are " + tray.getStage());
        helper.assertTrue(tray.getLeaves().getCount() == need + 2 - need / 2, "each leaf eaten is used up");
        tray.advance(eatTime * (need - need / 2));
        helper.assertTrue(tray.getStage() == TrayStage.SPINNING, "with " + need + " leaves eaten they spin, are " + tray.getStage());
        helper.assertTrue(tray.getLeaves().getCount() == 2, "and stop eating, " + tray.getLeaves());
        tray.advance(Config.SILKWORM_SPIN_TIME.get());

        // Cocoons, and the eggs their moths laid.
        helper.assertTrue(tray.getStage() == TrayStage.COCOONS, "after spinning there are cocoons");
        helper.assertBlockProperty(TRAY, SilkwormTrayBlock.STAGE, TrayStage.COCOONS);
        helper.assertTrue(tray.getCocoons().is(Sericulture.SILK_COCOON.get()) && tray.getCocoons().getCount() == Config.SILKWORM_COCOONS.get(),
                "the batch should spin " + Config.SILKWORM_COCOONS.get() + " cocoons, has " + tray.getCocoons());
        int eggs = tray.getEggs().getCount();
        helper.assertTrue(eggs == 3 || eggs == 4, "the moths should leave one or two eggs for the next batch, has " + eggs);
        tray.advance(Config.SILKWORM_HATCH_TIME.get());
        helper.assertTrue(tray.getStage() == TrayStage.COCOONS, "the next batch waits until the cocoons are taken");

        ItemStack taken = tray.takeCocoons();
        helper.assertTrue(taken.getCount() == Config.SILKWORM_COCOONS.get(), "the cocoons should come off");
        helper.assertTrue(tray.getStage() == TrayStage.EGGS && tray.getEggs().getCount() == eggs - 1,
                "taking them should start the next batch, " + tray.getStage());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClicksFeedTheTrayAndTakeTheCocoons(GameTestHelper helper) {
        SilkwormTrayBlockEntity tray = placeTray(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Sericulture.SILKWORM_EGGS.get(), 2));
        helper.useBlock(TRAY, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && tray.getStage() == TrayStage.EGGS, "eggs should go on and start a batch");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Sericulture.MULBERRY_LEAVES.get(), 40));
        helper.useBlock(TRAY, player);
        helper.assertTrue(tray.getLeaves().getCount() == SilkwormTrayBlockEntity.MAX_LEAVES
                && player.getMainHandItem().getCount() == 40 - SilkwormTrayBlockEntity.MAX_LEAVES, "the tray holds a stack of leaves");

        // Sneaking with an empty hand takes the spare eggs back, then the leaves.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(TRAY, player);
        helper.assertTrue(tray.getEggs().isEmpty() && player.getInventory().countItem(Sericulture.SILKWORM_EGGS.get()) == 1,
                "sneaking should take the spare egg");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TRAY, player);
        helper.assertTrue(tray.getLeaves().isEmpty(), "and then the leaves");
        helper.assertTrue(tray.getStage() == TrayStage.EGGS, "the batch stays");
        player.setShiftKeyDown(false);

        tray.add(new ItemStack(Sericulture.MULBERRY_LEAVES.get(), SilkwormTrayBlockEntity.leavesToSpin()));
        finishBatch(tray);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TRAY, player);
        helper.assertTrue(tray.getCocoons().isEmpty()
                && player.getInventory().countItem(Sericulture.SILK_COCOON.get()) == Config.SILKWORM_COCOONS.get(),
                "an empty hand should take the cocoons");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedTheTrayAndTakeOnlyCocoons(GameTestHelper helper) {
        SilkwormTrayBlockEntity tray = placeTray(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TRAY), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the tray");
        helper.assertTrue(handler.insertItem(SilkwormTrayBlockEntity.LEAVES, new ItemStack(Sericulture.MULBERRY_LEAVES.get(), 8), false).isEmpty(),
                "leaves should go in");
        helper.assertTrue(handler.insertItem(SilkwormTrayBlockEntity.LEAVES, new ItemStack(Items.WHEAT), false).getCount() == 1,
                "wheat shouldn't");
        helper.assertTrue(handler.insertItem(SilkwormTrayBlockEntity.EGGS, new ItemStack(Sericulture.SILKWORM_EGGS.get()), false).isEmpty(),
                "eggs should go in");
        helper.assertTrue(handler.insertItem(SilkwormTrayBlockEntity.COCOONS, new ItemStack(Sericulture.SILK_COCOON.get()), false).getCount() == 1,
                "nothing goes in where the cocoons are");
        helper.assertTrue(handler.extractItem(SilkwormTrayBlockEntity.LEAVES, 64, false).isEmpty(), "hoppers don't take the leaves");
        helper.assertTrue(handler.extractItem(SilkwormTrayBlockEntity.EGGS, 64, false).isEmpty(), "or the eggs");
        finishBatch(tray);
        helper.assertTrue(handler.extractItem(SilkwormTrayBlockEntity.COCOONS, 64, false).is(Sericulture.SILK_COCOON.get()),
                "a hopper should take the cocoons");
        helper.succeed();
    }

    // --- Silk

    @GameTest(template = "empty")
    public static void cocoonsReelIntoThreadThatWeavesIntoSilkCloth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        grid.set(0, new ItemStack(Sericulture.SILK_COCOON.get()));
        grid.set(1, new ItemStack(Sericulture.SILK_COCOON.get()));
        grid.set(2, new ItemStack(Items.WATER_BUCKET));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var reel = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(reel.isPresent(), "two cocoons and a bucket of water should reel into thread");
        ItemStack thread = reel.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(thread.is(Sericulture.SILK_THREAD.get()) && thread.getCount() == 4, "four Silk Thread, got " + thread);
        helper.assertTrue(reel.get().value().getRemainingItems(input).stream().anyMatch(stack -> stack.is(Items.BUCKET)), "the bucket comes back");
        helper.assertTrue(thread.is(Tags.Items.STRINGS), "silk thread is string");

        // Three thread weave into one Silk Cloth, shown as silk on the loom, in six passes.
        helper.setBlock(LOOM, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = helper.getBlockEntity(LOOM);
        helper.assertTrue(loom.addFiber(new ItemStack(Sericulture.SILK_THREAD.get(), 3)) == 3, "silk thread should go on the loom");
        helper.assertBlockProperty(LOOM, WeavingLoomBlock.CLOTH, LoomCloth.SILK);
        helper.assertTrue(loom.passesNeeded() == 6, "silk takes six passes, takes " + loom.passesNeeded());
        for (int i = 1; i < 6; i++) {
            helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.PASSED, "pass " + i);
        }
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.WOVEN, "the sixth pass should finish it");
        ItemStack cloth = loom.getCloth();
        helper.assertTrue(cloth.is(Sericulture.SILK_CLOTH.get()) && cloth.getCount() == 1, "three thread weave one Silk Cloth, got " + cloth);
        helper.assertTrue(cloth.is(Textiles.CLOTH_TAG), "Silk Cloth is cloth");

        // The Dye Vat dyes it, and dyed silk makes banners.
        helper.setBlock(VAT, Dyeing.DYE_VAT.get());
        DyeVatBlockEntity vat = helper.getBlockEntity(VAT);
        vat.fillWithWater();
        vat.addDye(new ItemStack(Items.PURPLE_DYE), false);
        helper.assertTrue(vat.addCloth(cloth.copyWithCount(6), false) >= 1, "silk should go in the vat");
        vat.soak(DyeVatBlockEntity.soakTime());
        ItemStack purple = vat.takeResults();
        helper.assertTrue(purple.is(Sericulture.SILK_CLOTH.get()) && Dyeing.colorOf(purple) == DyeColor.PURPLE, "the silk should come out purple");
        NonNullList<ItemStack> banner = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < 6; i++) {
            banner.set(i, purple.copyWithCount(1));
        }
        banner.set(7, new ItemStack(Items.STICK));
        CraftingInput bannerInput = CraftingInput.of(3, 3, banner);
        var bannerRecipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, bannerInput, level);
        helper.assertTrue(bannerRecipe.isPresent() && bannerRecipe.get().value().assemble(bannerInput, level.registryAccess()).is(Items.PURPLE_BANNER),
                "six purple silk and a stick should make a purple banner");
        helper.succeed();
    }

    // --- Helpers

    private static BlockState ripeBush() {
        return Sericulture.MULBERRY_BUSH.get().defaultBlockState().setValue(MulberryBushBlock.AGE, MulberryBushBlock.MAX_AGE);
    }

    private static SilkwormTrayBlockEntity placeTray(GameTestHelper helper) {
        helper.setBlock(TRAY, Sericulture.SILKWORM_TRAY.get());
        if (!(helper.getBlockEntity(TRAY) instanceof SilkwormTrayBlockEntity tray)) {
            throw new IllegalStateException("no silkworm tray block entity");
        }
        return tray;
    }

    /** Moves a batch on through hatching, eating and spinning, to cocoons. */
    private static void finishBatch(SilkwormTrayBlockEntity tray) {
        for (int i = 0; i < 100 && tray.getStage() != TrayStage.COCOONS; i++) {
            tray.advance(Math.max(Config.SILKWORM_HATCH_TIME.get(), Math.max(Config.SILKWORM_EAT_TIME.get(), Config.SILKWORM_SPIN_TIME.get())));
        }
    }

    /** Right-clicks the top of the soil with what the player holds, as planting a seed does. */
    private static void plantOn(GameTestHelper helper, Player player) {
        BlockPos soil = helper.absolutePos(SOIL);
        helper.useBlock(SOIL, player, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BUSH)).inflate(2)).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BUSH)).inflate(3)).forEach(ItemEntity::discard);
    }
}
