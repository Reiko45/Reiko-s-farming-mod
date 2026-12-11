package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.golem.FarmGolemEntity;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Golem. They run on a 15 by 15 field of dirt, with the golem's home in the middle unless a test says
 * otherwise, and give the golem time to walk.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmGolemTests {
    static final String FIELD = "golem_field";
    private static final int SIZE = 15;
    private static final BlockPos HOME = new BlockPos(7, 1, 7);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final CropBlock CARROTS = (CropBlock) Blocks.CARROTS;

    private FarmGolemTests() {
    }

    @GameTest(template = FIELD, timeoutTicks = 600)
    public static void golemHarvestsAndReplantsRipeCrops(GameTestHelper helper) {
        ground(helper);
        BlockPos wheat = new BlockPos(3, 1, 3);
        BlockPos carrots = new BlockPos(11, 1, 3);
        BlockPos young = new BlockPos(7, 1, 3);
        plant(helper, wheat, ripe(WHEAT));
        plant(helper, carrots, ripe(CARROTS));
        plant(helper, young, WHEAT.getStateForAge(1));
        FarmGolemEntity golem = golem(helper, HOME);

        helper.succeedWhen(() -> {
            helper.assertBlockState(wheat, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0,
                    () -> "the golem should harvest and replant the ripe wheat");
            helper.assertBlockState(carrots, state -> state.is(Blocks.CARROTS) && CARROTS.getAge(state) == 0,
                    () -> "the golem should harvest and replant the ripe carrots");
            helper.assertBlockState(young, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) >= 1,
                    () -> "the golem should leave young wheat alone");
            helper.assertTrue(count(golem.basket(), Items.WHEAT) == 1, "the wheat should be in its basket");
            helper.assertTrue(count(golem.basket(), Items.CARROT) >= 1, "the carrots should be in its basket");
            helper.assertItemEntityNotPresent(Items.WHEAT, wheat, 3.0);
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 600)
    public static void golemUnloadsIntoTheChestByItsHome(GameTestHelper helper) {
        ground(helper);
        BlockPos chest = HOME.east(2);
        helper.setBlock(chest, Blocks.CHEST);
        BlockPos wheat = new BlockPos(7, 1, 2);
        plant(helper, wheat, ripe(WHEAT));
        FarmGolemEntity golem = golem(helper, HOME);

        helper.succeedWhen(() -> {
            helper.assertBlockState(wheat, state -> WHEAT.getAge(state) == 0, () -> "the wheat should be harvested");
            ChestBlockEntity box = helper.getBlockEntity(chest);
            helper.assertTrue(count(box, Items.WHEAT) == 1, "the wheat should end up in the chest");
            helper.assertTrue(golem.basket().isEmpty(), "its basket should be empty once it has unloaded");
        });
    }

    @GameTest(template = FIELD)
    public static void golemOnlyUnloadsIntoStorage(GameTestHelper helper) {
        ground(helper);
        for (Block block : List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.HOPPER, ModRegistries.PRODUCE_CRATE.get(),
                SeedVaults.BLOCK.get())) {
            helper.assertTrue(block.defaultBlockState().is(ModTags.Blocks.FARM_GOLEM_STORAGE),
                    BuiltInRegistries.BLOCK.getKey(block) + " should take a golem's harvest");
        }
        for (Block block : List.of(Blocks.COMPOSTER, ModRegistries.COMPOST_BIN.get(), ModRegistries.SEED_MAKER.get(), Blocks.FURNACE)) {
            helper.assertFalse(block.defaultBlockState().is(ModTags.Blocks.FARM_GOLEM_STORAGE),
                    BuiltInRegistries.BLOCK.getKey(block) + " would turn the harvest into something else");
        }

        // With only a composter by its home, the wheat stays in its basket.
        BlockPos composter = HOME.east(2);
        helper.setBlock(composter, Blocks.COMPOSTER);
        FarmGolemEntity golem = golem(helper, HOME);
        golem.basket().setItem(0, new ItemStack(Items.WHEAT, 10));
        helper.assertTrue(golem.storage().isEmpty(), "a composter is not storage");
        helper.runAfterDelay(80, () -> {
            helper.assertBlockState(composter, state -> state.getValue(ComposterBlock.LEVEL) == 0, () -> "the composter should be left empty");
            helper.assertTrue(count(golem.basket(), Items.WHEAT) == 10, "the wheat should stay in its basket");
            helper.succeed();
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 400)
    public static void golemStaysInItsField(GameTestHelper helper) {
        int radius = FarmGolemEntity.fieldRadius();
        ground(helper);
        BlockPos home = new BlockPos(1, 1, 1);
        BlockPos inside = new BlockPos(4, 1, 1);
        BlockPos outside = new BlockPos(Math.min(SIZE - 1, home.getX() + radius + 1), 1, Math.min(SIZE - 1, home.getZ() + radius + 1));
        plant(helper, inside, ripe(WHEAT));
        plant(helper, outside, ripe(WHEAT));
        FarmGolemEntity golem = golem(helper, home);
        boolean outsideIsOut = !golem.isInField(helper.absolutePos(outside));
        helper.assertTrue(golem.isInField(helper.absolutePos(inside)), "a crop 3 blocks from home is in its field");
        helper.assertTrue(golem.isInField(helper.absolutePos(home.offset(radius, FarmGolemEntity.FIELD_HEIGHT, -radius))),
                "the field reaches farmGolemRadius to each side");

        helper.succeedWhen(() -> {
            helper.assertBlockState(inside, state -> WHEAT.getAge(state) == 0, () -> "the wheat in its field should be harvested");
            if (outsideIsOut) {
                helper.assertBlockState(outside, WHEAT::isMaxAge, () -> "the wheat outside its field should be left");
            }
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 600)
    public static void golemKeepsHybridsAndShinyCropsAsTheyAre(GameTestHelper helper) {
        ground(helper);
        BlockPos shiny = new BlockPos(5, 1, 3);
        BlockPos sunroot = new BlockPos(9, 1, 3);
        CropBlock shinyMoonberry = (CropBlock) HybridCrops.MOONBERRY.shinyCrop().get();
        CropBlock plainSunroot = (CropBlock) HybridCrops.SUNROOT.crop().get();
        plant(helper, shiny, ripe(shinyMoonberry));
        plant(helper, sunroot, ripe(plainSunroot));
        FarmGolemEntity golem = golem(helper, HOME);

        helper.succeedWhen(() -> {
            helper.assertBlockState(shiny, state -> state == shinyMoonberry.getStateForAge(0),
                    () -> "a shiny Moonberry should be replanted shiny, from one of its shiny seeds");
            helper.assertBlockState(sunroot, state -> state == plainSunroot.getStateForAge(0), () -> "a Sunroot should be replanted");
            helper.assertTrue(count(golem.basket(), HybridCrops.MOONBERRY.produce().get()) >= 2,
                    "a shiny Moonberry gives at least two moonberries");
            helper.assertTrue(count(golem.basket(), HybridCrops.MOONBERRY.seeds().get()) == 0, "its spare seeds are all shiny");
            helper.assertTrue(count(golem.basket(), HybridCrops.SUNROOT.produce().get()) >= 1, "the Sunroot's produce is kept");
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 600)
    public static void golemHarvestUsesTheSoilsFertilizer(GameTestHelper helper) {
        // A golem's harvest is a real harvest: the Quality Fertilizer in the soil (which raises the odds of silver and
        // gold produce) is used, the same as when a player picks the crop.
        ground(helper);
        BlockPos crop = new BlockPos(7, 1, 3);
        int harvests = Config.FERTILIZER_HARVESTS.get();
        helper.setBlock(crop.below(), Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.QUALITY)
                .setValue(FertilizedFarmlandBlock.HARVESTS, harvests)
                .setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(crop, ripe(CARROTS));
        golem(helper, HOME);

        helper.succeedWhen(() -> {
            helper.assertBlockState(crop, state -> CARROTS.getAge(state) == 0, () -> "the carrots should be harvested");
            BlockState soil = helper.getBlockState(crop.below());
            helper.assertTrue(harvests == 1 ? !soil.is(Fertilizers.FERTILIZED_FARMLAND.get())
                            : soil.getValue(FertilizedFarmlandBlock.HARVESTS) == harvests - 1,
                    "the harvest should use one harvest of the Quality Fertilizer");
        });
    }

    @GameTest(template = FIELD)
    public static void fullGolemWithNowhereToUnloadWaits(GameTestHelper helper) {
        ground(helper);
        BlockPos wheat = new BlockPos(7, 1, 5);
        plant(helper, wheat, ripe(WHEAT));
        FarmGolemEntity golem = golem(helper, HOME);
        for (int slot = 0; slot < FarmGolemEntity.SLOTS; slot++) {
            golem.basket().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.assertFalse(golem.hasRoom(), "its basket should be full");
        helper.assertTrue(key(golem.status()).equals("golem.reikosfarming.status"), "it should say how it's doing");
        Component harvest = (Component) ((TranslatableContents) golem.status().getContents()).getArgs()[1];
        helper.assertTrue(key(harvest).equals("golem.reikosfarming.status.full_no_storage"),
                "it should ask for a chest, but said " + key(harvest));

        helper.runAfterDelay(100, () -> {
            helper.assertBlockState(wheat, WHEAT::isMaxAge, () -> "a full golem should not harvest");
            helper.assertItemEntityNotPresent(Items.WHEAT, wheat, 3.0);
            helper.succeed();
        });
    }

    @GameTest(template = FIELD)
    public static void pickedUpGolemKeepsItsBasketAndName(GameTestHelper helper) {
        ground(helper);
        FarmGolemEntity golem = golem(helper, HOME);
        golem.basket().setItem(0, new ItemStack(Items.CARROT, 12));
        golem.setCustomName(Component.literal("Hayden"));
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);

        golem.interact(player, InteractionHand.MAIN_HAND);

        helper.assertTrue(golem.isRemoved(), "sneak and right-click with an empty hand should pick it up");
        ItemStack item = findGolemItem(player.getInventory().items);
        helper.assertTrue(item.is(FarmGolems.ITEM.get()), "the player should get the golem's item");
        helper.assertTrue(item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().next()
                .getCount() == 12, "the item should keep the carrots in its basket");
        helper.assertTrue("Hayden".equals(item.getHoverName().getString()), "the item should keep its name");

        // Set down again somewhere else, it makes that its home and has its carrots and name back.
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos ground = new BlockPos(3, 0, 11);
        BlockPos at = helper.absolutePos(ground);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        List<FarmGolemEntity> golems = helper.getLevel().getEntitiesOfClass(FarmGolemEntity.class,
                new AABB(at).inflate(2.0), entity -> !entity.isRemoved());
        helper.assertTrue(golems.size() == 1, "setting it down should stand it up again");
        FarmGolemEntity again = golems.getFirst();
        helper.assertTrue(at.above().equals(again.getHome()), "where it's set down should be its home");
        helper.assertTrue(count(again.basket(), Items.CARROT) == 12, "it should have its carrots back");
        helper.assertTrue("Hayden".equals(again.getName().getString()), "and its name");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the item should be used up");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void hayBaleMendsAGolem(GameTestHelper helper) {
        ground(helper);
        FarmGolemEntity golem = golem(helper, HOME);
        golem.setHealth(golem.getMaxHealth() - 15.0F);
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HAY_BLOCK, 2));

        golem.interact(player, InteractionHand.MAIN_HAND);

        helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 15.0F + FarmGolemEntity.HAY_HEALS, "a hay bale should mend it");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "and be used up");
        golem.setHealth(golem.getMaxHealth());
        golem.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a golem that isn't hurt doesn't eat hay");
        helper.assertFalse(golem.canTrample(Blocks.FARMLAND.defaultBlockState(), helper.absolutePos(HOME.below()), 3.0F),
                "a golem should never trample farmland");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void takingTheLeadOffMovesItsHome(GameTestHelper helper) {
        ground(helper);
        FarmGolemEntity golem = golem(helper, HOME);
        FakePlayer player = player(helper);
        golem.setLeashedTo(player, true);
        helper.assertTrue(golem.isLeashed(), "it should be on the lead");
        helper.assertTrue(key(golem.status()).equals("golem.reikosfarming.status.leashed"), "on a lead it says it doesn't work");
        BlockPos newHome = helper.absolutePos(new BlockPos(2, 1, 12));
        golem.moveTo(Vec3.atBottomCenterOf(newHome));

        golem.dropLeash(true, false);

        helper.assertTrue(newHome.equals(golem.getHome()), "where the lead comes off should be its new home, not " + golem.getHome());
        helper.assertTrue(golem.getRestrictCenter().equals(newHome), "it should potter about its new home");
        helper.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 600)
    public static void golemPicksHarvestCraftCrops(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        ground(helper);
        CropBlock tomato = (CropBlock) BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop"));
        Item tomatoItem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoitem"));
        BlockPos crop = new BlockPos(10, 1, 10);
        plant(helper, crop, ripe(tomato));
        FarmGolemEntity golem = golem(helper, HOME);

        helper.succeedWhen(() -> {
            helper.assertBlockState(crop, state -> state.is(tomato) && tomato.getAge(state) == 0,
                    () -> "the golem should harvest and replant HarvestCraft tomatoes");
            helper.assertTrue(count(golem.basket(), tomatoItem) >= 1, "the tomatoes should be in its basket");
        });
    }

    // --- helpers

    /** Dirt across the whole field, at the bottom of the template. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static void plant(GameTestHelper helper, BlockPos pos, BlockState crop) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, crop);
    }

    private static FarmGolemEntity golem(GameTestHelper helper, BlockPos home) {
        FarmGolemEntity golem = helper.spawn(FarmGolems.ENTITY.get(), home);
        golem.setHome(helper.absolutePos(home));
        return golem;
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "golem-test"));
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(HOME.south(2))));
        return player;
    }

    private static BlockState ripe(CropBlock crop) {
        return crop.getStateForAge(crop.getMaxAge());
    }

    private static int count(Container container, Item item) {
        int count = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack stack = container.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static ItemStack findGolemItem(List<ItemStack> items) {
        return items.stream().filter(stack -> stack.is(FarmGolems.ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }
}
