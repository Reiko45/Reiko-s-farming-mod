package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.IncubatorBlock;
import io.github.reiko45.reikosfarming.coop.IncubatorBlockEntity;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.quail.LiveQuailItem;
import io.github.reiko45.reikosfarming.quail.QuailCageBlock;
import io.github.reiko45.reikosfarming.quail.QuailCageBlockEntity;
import io.github.reiko45.reikosfarming.quail.QuailEntity;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobCategory;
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
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for quail: shy wild birds tamed with seeds and picked up as Live Quail, the Quail Cage (feeder, egg tray, hoppers,
 * chicks growing up, quail let out when it breaks), loose quail laying into Nesting Boxes, chicks from the Incubator, where
 * they live, and their goods in recipes and tags (HarvestCraft's too: it has no quail of its own).
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class QuailTests {
    private static final BlockPos CAGE = new BlockPos(2, 1, 2);
    private static final BlockPos QUAIL = new BlockPos(1, 1, 1);
    private static final BlockPos BOX = new BlockPos(3, 1, 3);

    private QuailTests() {
    }

    // --- Wild and tame

    @GameTest(template = "empty")
    public static void aWildQuailIsShyUntilFedSeeds(GameTestHelper helper) {
        QuailEntity quail = helper.spawn(Quails.ENTITY.get(), QUAIL);
        quail.setNoAi(true);
        helper.assertFalse(quail.isTame(), "a quail from the wild starts out shy");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        quail.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(quail.isAlive() && player.getMainHandItem().isEmpty(), "a shy quail can't be picked up");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 3));
        quail.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(quail.isTame(), "seeds should tame it");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        quail.setVariant(QuailEntity.Variant.GOLDEN);
        quail.mobInteract(player, InteractionHand.MAIN_HAND);
        ItemStack live = player.getMainHandItem();
        helper.assertTrue(live.is(Quails.LIVE_QUAIL.get()) && quail.isRemoved(), "an empty hand should pick the tame quail up, got " + live);

        // Set down again, it's the same quail: golden, and tame.
        QuailEntity released = LiveQuailItem.release(helper.getLevel(), LiveQuailItem.quailData(live),
                Vec3.atBottomCenterOf(helper.absolutePos(QUAIL)), 0.0F);
        helper.assertTrue(released != null && released.isTame() && released.getVariant() == QuailEntity.Variant.GOLDEN,
                "a Live Quail set down should be the same tame golden quail");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQuailLaysInTheNestingBox(GameTestHelper helper) {
        helper.setBlock(BOX, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(BOX);
        QuailEntity quail = helper.spawn(Quails.ENTITY.get(), QUAIL);
        quail.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() >= 1, "the quail's egg should be in the Nesting Box");
            helper.assertTrue(box.contents().stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> stack.is(Quails.QUAIL_EGG.get())),
                    "it should be a quail egg");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aSickQuailLaysNothing(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        QuailEntity quail = helper.spawn(Quails.ENTITY.get(), QUAIL);
        helper.assertTrue(AnimalCare.isCaredFor(quail), "quail should be farm animals that animal care looks after");
        AnimalCare.setSick(quail, true);
        helper.assertTrue(quail.layEgg() == 0, "a sick quail shouldn't lay");
        cleanUp(helper);
        helper.succeed();
    }

    // --- The Quail Cage

    @GameTest(template = "empty")
    public static void cagedQuailLayOnSeedsFromTheFeeder(GameTestHelper helper) {
        QuailCageBlockEntity cage = placeCage(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, LiveQuailItem.of(new CompoundTag()));
        helper.useBlock(CAGE, player);
        helper.assertTrue(cage.quailCount() == 1 && player.getMainHandItem().isEmpty(), "a Live Quail should go into the cage");

        // No seeds, no eggs.
        ServerLevel level = helper.getLevel();
        cage.readyToLay();
        helper.assertTrue(cage.tend(level, QuailCageBlockEntity.TICK_INTERVAL) == 0, "a quail with an empty feeder doesn't lay");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        helper.useBlock(CAGE, player);
        helper.assertTrue(cage.seedCount() == 0, "dirt isn't quail food");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 3));
        helper.useBlock(CAGE, player);
        helper.assertTrue(cage.seedCount() == 3 && player.getMainHandItem().isEmpty(), "seeds should fill the feeder");

        // With seeds, an egg on the tray for each seed eaten, and the next egg a while off.
        helper.assertTrue(cage.tend(level, QuailCageBlockEntity.TICK_INTERVAL) == 1, "a quail with seeds should lay");
        helper.assertTrue(cage.eggCount() == 1 && cage.seedCount() == 2, "one egg on the tray, one seed eaten");
        helper.assertTrue(cage.tend(level, QuailCageBlockEntity.TICK_INTERVAL) == 0, "and not another straight away");

        // An empty hand collects the eggs.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CAGE, player);
        helper.assertTrue(cage.eggCount() == 0 && player.getInventory().countItem(Quails.QUAIL_EGG.get()) == 1,
                "an empty hand should collect the egg");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCageHoldsSoManyQuail(GameTestHelper helper) {
        QuailCageBlockEntity cage = placeCage(helper);
        int capacity = QuailCageBlockEntity.capacity();
        helper.assertTrue(capacity == Config.QUAIL_CAGE_CAPACITY.get(), "the config says how many fit");
        for (int i = 0; i < capacity; i++) {
            helper.assertTrue(cage.addQuail(new CompoundTag()), "quail " + (i + 1) + " should fit");
        }
        helper.assertTrue(cage.isFull() && !cage.addQuail(new CompoundTag()), "a full cage takes no more");
        // Sneaking with an empty hand takes one back out.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(CAGE, player);
        helper.assertTrue(cage.quailCount() == capacity - 1 && player.getInventory().countItem(Quails.LIVE_QUAIL.get()) == 1,
                "sneaking should take a quail out as a Live Quail");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHopperFeedsTheCageAndTakesTheEggs(GameTestHelper helper) {
        QuailCageBlockEntity cage = placeCage(helper);
        cage.addQuail(new CompoundTag());
        cage.addQuail(new CompoundTag());
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CAGE), Direction.UP);
        helper.assertTrue(handler != null, "the cage should have an item handler for hoppers");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.STONE), false).getCount() == 1, "stone doesn't go in the feeder");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.MELON_SEEDS, 10), false).isEmpty(), "seeds go in the feeder");
        cage.readyToLay();
        helper.assertTrue(cage.tend(helper.getLevel(), QuailCageBlockEntity.TICK_INTERVAL) == 2, "both quail lay");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Quails.QUAIL_EGG.get()), false).getCount() == 1,
                "nothing can be put on the egg tray");
        ItemStack taken = handler.extractItem(1, 64, false);
        helper.assertTrue(taken.is(Quails.QUAIL_EGG.get()) && taken.getCount() == 2, "a hopper should take the eggs, took " + taken);
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "but not the seeds");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chicksGrowUpInTheCage(GameTestHelper helper) {
        QuailCageBlockEntity cage = placeCage(helper);
        CompoundTag chick = new CompoundTag();
        chick.putInt("Age", -100);
        chick.putString("Variant", QuailEntity.Variant.WHITE.getSerializedName());
        cage.addQuail(chick);
        cage.fillFeeder(new ItemStack(Items.WHEAT_SEEDS, 5));
        helper.assertTrue(cage.shown().size() == 1 && cage.shown().getFirst().baby(), "a chick in the cage");
        cage.readyToLay();
        helper.assertTrue(cage.tend(helper.getLevel(), 60) == 0, "a chick doesn't lay");
        cage.tend(helper.getLevel(), 60);
        helper.assertTrue(!cage.shown().getFirst().baby() && cage.shown().getFirst().variant() == QuailEntity.Variant.WHITE,
                "it should grow up, and stay white");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheCageLetsTheQuailOut(GameTestHelper helper) {
        QuailCageBlockEntity cage = placeCage(helper);
        CompoundTag tuxedo = new CompoundTag();
        tuxedo.putString("Variant", QuailEntity.Variant.TUXEDO.getSerializedName());
        cage.addQuail(tuxedo);
        cage.addQuail(new CompoundTag());
        cage.fillFeeder(new ItemStack(Items.WHEAT_SEEDS, 4));
        helper.destroyBlock(CAGE);
        List<QuailEntity> quail = helper.getLevel().getEntitiesOfClass(QuailEntity.class, helper.getBounds().inflate(1));
        helper.assertTrue(quail.size() == 2 && quail.stream().allMatch(QuailEntity::isTame), "both quail should be let out, tame, found " + quail);
        helper.assertTrue(quail.stream().anyMatch(bird -> bird.getVariant() == QuailEntity.Variant.TUXEDO), "the tuxedo quail is one of them");
        helper.assertTrue(loose(helper, Items.WHEAT_SEEDS).stream().mapToInt(drop -> drop.getItem().getCount()).sum() == 4,
                "the feeder's seeds should spill out");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Chicks

    @GameTest(template = "empty")
    public static void aQuailEggHatchesIntoATameChick(GameTestHelper helper) {
        ItemStack egg = new ItemStack(Quails.QUAIL_EGG.get());
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == Quails.ENTITY.get(), "a quail egg should hatch into a quail");
        helper.setBlock(BOX, ChickenCoop.INCUBATOR.get().defaultBlockState().setValue(IncubatorBlock.FACING, Direction.NORTH));
        IncubatorBlockEntity incubator = helper.getBlockEntity(BOX);
        helper.assertTrue(incubator.add(egg), "a quail egg should go in the Incubator");
        helper.assertTrue(incubator.warm(Config.INCUBATOR_HATCH_TIME.get()) == 1, "the egg should hatch once it has been warmed long enough");
        List<QuailEntity> chicks = helper.getLevel().getEntitiesOfClass(QuailEntity.class, helper.getBounds().inflate(1));
        helper.assertTrue(chicks.size() == 1 && chicks.getFirst().isBaby() && chicks.getFirst().isTame(),
                "a tame chick should have hatched, found " + chicks);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bredChicksAreTameAndTakeAfterAParent(GameTestHelper helper) {
        QuailEntity brown = helper.spawn(Quails.ENTITY.get(), QUAIL);
        QuailEntity golden = helper.spawn(Quails.ENTITY.get(), QUAIL.east());
        brown.setVariant(QuailEntity.Variant.BROWN);
        golden.setVariant(QuailEntity.Variant.GOLDEN);
        helper.assertTrue(brown.isFood(new ItemStack(Items.WHEAT_SEEDS)) && brown.isFood(new ItemStack(Items.BEETROOT_SEEDS)),
                "quail eat seeds");
        helper.assertFalse(brown.isFood(new ItemStack(Items.WHEAT)), "quail don't eat wheat");
        boolean sawBrown = false;
        boolean sawGolden = false;
        for (int i = 0; i < 40; i++) {
            QuailEntity chick = (QuailEntity) brown.getBreedOffspring(helper.getLevel(), golden);
            helper.assertTrue(chick != null && chick.isTame(), "a bred chick should be tame");
            sawBrown |= chick.getVariant() == QuailEntity.Variant.BROWN;
            sawGolden |= chick.getVariant() == QuailEntity.Variant.GOLDEN;
            helper.assertTrue(chick.getVariant() != QuailEntity.Variant.TUXEDO, "a chick looks like a parent (or now and then white)");
        }
        helper.assertTrue(sawBrown && sawGolden, "chicks should take after either parent");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void quailLiveInGrassland(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.PLAINS, Biomes.MEADOW, Biomes.SAVANNA, Biomes.SUNFLOWER_PLAINS)) {
            var biome = biomes.getHolderOrThrow(key);
            helper.assertTrue(biome.is(Quails.SPAWNS_IN), key.location() + " should be in the quail biome tag");
            helper.assertTrue(spawnsQuail(biome.value()), "quail should spawn in " + key.location());
        }
        helper.assertFalse(spawnsQuail(biomes.getOrThrow(Biomes.DARK_FOREST)), "quail don't live in dark forests");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ReikosFarming.id("quail_spawns")), "the spawn biome modifier should load");
        var type = Quails.ENTITY.get();
        helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed quail");
        helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd quail back to their pen");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void quailGoodsWorkInRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack egg = new ItemStack(Quails.QUAIL_EGG.get());
        helper.assertTrue(egg.is(Tags.Items.EGGS) && egg.is(itemTag("c", "egg")), "quail eggs should be in c:eggs and HarvestCraft's c:egg");
        ItemStack raw = new ItemStack(Quails.RAW_QUAIL.get());
        helper.assertTrue(raw.is(Tags.Items.FOODS_RAW_MEAT) && raw.is(itemTag("c", "rawmeats")),
                "raw quail should be raw meat, in HarvestCraft's c:rawmeats");
        helper.assertTrue(new ItemStack(Quails.ROAST_QUAIL.get()).is(Tags.Items.FOODS_COOKED_MEAT), "roast quail should be cooked meat");
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            helper.assertTrue(cooked(level, type, raw).is(Quails.ROAST_QUAIL.get()), "raw quail should roast in a " + type);
        }
        ItemStack boiled = cooked(level, RecipeType.SMELTING, egg);
        helper.assertTrue(boiled.is(Quails.BOILED_QUAIL_EGG.get()), "a quail egg should cook into a boiled egg, got " + boiled);

        // Boiled eggs pickle in brine.
        helper.setBlock(BOX, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(BOX);
        helper.assertTrue(crock.addIngredient(new ItemStack(Quails.BOILED_QUAIL_EGG.get(), 4), false) == 4, "boiled eggs go in the crock");
        crock.fillWithWater();
        crock.ferment(10_000);
        helper.assertTrue(crock.isFinished() && crock.getContents().is(Quails.PICKLED_QUAIL_EGGS.get()) && crock.getContents().getCount() == 4,
                "four boiled eggs should pickle, got " + crock.getContents());

        // Three boiled eggs and parsley are devilled; a roast quail with rosemary and thyme is herb-roasted.
        ItemStack devilled = HotPepperTests.craft(level, List.of(new ItemStack(Quails.BOILED_QUAIL_EGG.get()),
                new ItemStack(Quails.BOILED_QUAIL_EGG.get()), new ItemStack(Quails.BOILED_QUAIL_EGG.get()),
                new ItemStack(KitchenHerbs.PARSLEY.herb().get())));
        helper.assertTrue(devilled.is(Quails.DEVILLED_QUAIL_EGGS.get()), "devilled eggs, got " + devilled);
        ItemStack herbRoasted = HotPepperTests.craft(level, List.of(new ItemStack(Quails.ROAST_QUAIL.get()),
                new ItemStack(KitchenHerbs.ROSEMARY.herb().get()), new ItemStack(KitchenHerbs.THYME.herb().get())));
        helper.assertTrue(herbRoasted.is(Quails.HERB_ROASTED_QUAIL.get()), "herb-roasted quail, got " + herbRoasted);
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("quail_cage")).isPresent(), "the cage has a recipe");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Helpers

    private static QuailCageBlockEntity placeCage(GameTestHelper helper) {
        helper.setBlock(CAGE, Quails.QUAIL_CAGE.get().defaultBlockState().setValue(QuailCageBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(CAGE);
    }

    private static ItemStack cooked(ServerLevel level, RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type,
            ItemStack input) {
        @SuppressWarnings("unchecked")
        RecipeType<net.minecraft.world.item.crafting.AbstractCookingRecipe> cast =
                (RecipeType<net.minecraft.world.item.crafting.AbstractCookingRecipe>) type;
        return level.getRecipeManager().getRecipeFor(cast, new SingleRecipeInput(input), level)
                .map(holder -> holder.value().getResultItem(level.registryAccess()).copy()).orElse(ItemStack.EMPTY);
    }

    private static TagKey<Item> itemTag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static boolean spawnsQuail(Biome biome) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == Quails.ENTITY.get()) {
                return true;
            }
        }
        return false;
    }

    private static List<ItemEntity> loose(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(item));
    }

    /** Removes the test's quail and loose items, so they don't wander into tests next to it. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(QuailEntity.class, helper.getBounds().inflate(2)).forEach(QuailEntity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).forEach(ItemEntity::discard);
    }
}
