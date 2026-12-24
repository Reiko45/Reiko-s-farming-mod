package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.LobsterEntity;
import io.github.reiko45.reikosfarming.deepsea.LobsterPotBlock;
import io.github.reiko45.reikosfarming.deepsea.MorayDenBlock;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fryer.FryingRecipe;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.river.Caviar;
import io.github.reiko45.reikosfarming.river.EelTankBlock;
import io.github.reiko45.reikosfarming.river.RiverLife;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseRecipe;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.worldbread.GriddleRecipe;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipes, tags, loot, spawns and models for the river animals ({@link RiverLife}: manatees, river dolphins, piranhas, electric eels and
 * sturgeon) and the deep sea ({@link DeepSea}: anglerfish, giant squid, morays and lobsters). Kept apart from the providers so they stay
 * readable; they call its methods. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class RiverDeepData extends RecipeProvider {
    /** What leaves nothing behind. (A lobster leaves itself, in its own colour: LobsterEntity sees to that.) */
    static final List<Supplier<? extends EntityType<?>>> EMPTY_HANDED = List.of(RiverLife.MANATEE, RiverLife.RIVER_DOLPHIN, RiverLife.ELECTRIC_EEL, DeepSea.MORAY,
            DeepSea.LOBSTER);

    private RiverDeepData() {
        super(null, null);
    }

    /** Every one of them, for the loot tables. */
    static Stream<EntityType<?>> types() {
        return Stream.concat(EMPTY_HANDED.stream(), Stream.of(RiverLife.PIRANHA, RiverLife.STURGEON, DeepSea.ANGLERFISH, DeepSea.GIANT_SQUID)).map(Supplier::get);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // An Eel Tank: glass in a copper frame, with wires into it.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, RiverLife.EEL_TANK_ITEM.get())
                .pattern("CGC")
                .pattern("GRG")
                .pattern("CCC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS_CHEAP)
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .unlockedBy("has_electric_eel_bucket", has(RiverLife.EEL_BUCKET.get()))
                .unlockedBy("has_copper_ingot", has(Tags.Items.INGOTS_COPPER))
                .save(output);
        cook(output, RiverLife.RAW_PIRANHA.get(), RiverLife.COOKED_PIRANHA.get());
        cook(output, RiverLife.RAW_STURGEON.get(), RiverLife.COOKED_STURGEON.get());
        output.accept(ReikosFarming.id("smokehouse/smoked_sturgeon"), new SmokehouseRecipe("", CookingBookCategory.FOOD,
                Ingredient.of(RiverLife.RAW_STURGEON.get()), new ItemStack(RiverLife.SMOKED_STURGEON.get()), 0.0F, 2400), null);
        // Caviar is roe with salt on it, and nothing else. It goes on blini, off the griddle, over sour cream.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RiverLife.CAVIAR.get())
                .requires(RiverLife.STURGEON_ROE.get())
                .requires(HerbPreserves.C_SALT)
                .unlockedBy("has_sturgeon_roe", has(RiverLife.STURGEON_ROE.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RiverLife.BLINI_BATTER.get(), 2)
                .requires(common("flour"))
                .requires(Tags.Items.EGGS)
                .requires(Tags.Items.BUCKETS_MILK)
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_flour", has(common("flour")))
                .unlockedBy("has_caviar", has(RiverLife.CAVIAR.get()))
                .save(output);
        output.accept(ReikosFarming.id("griddle_cooking/blini"), new GriddleRecipe("", CookingBookCategory.FOOD, Ingredient.of(RiverLife.BLINI_BATTER.get()),
                new ItemStack(RiverLife.BLINI.get(), 3), 0.1F, 200), null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, RiverLife.CAVIAR_BLINI.get(), 2)
                .requires(RiverLife.BLINI.get(), 2)
                .requires(RiverLife.CAVIAR.get())
                .requires(CulturedDairy.SOUR_CREAM.get())
                .unlockedBy("has_caviar", has(RiverLife.CAVIAR.get()))
                .save(output);

        // A Lobster Pot: laths and net, a stone to sink it, and its buoy, with a bell on it, coiled up in it on its rope.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, DeepSea.LOBSTER_POT_ITEM.get())
                .pattern("TST")
                .pattern("SPS")
                .pattern("TCT")
                .define('T', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.COBBLESTONES_NORMAL)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .unlockedBy("has_lobster", has(DeepSea.LOBSTER_ITEM.get()))
                .save(output);
        // A Moray Den: a lump of rock with a hole through it and weed on it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, DeepSea.MORAY_DEN_ITEM.get())
                .pattern("CWC")
                .pattern("C C")
                .pattern("CCC")
                .define('C', Ingredient.of(Items.STONE, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF))
                .define('W', Ingredient.of(Items.SEAGRASS, Items.KELP))
                .unlockedBy("has_seagrass", has(Items.SEAGRASS))
                .unlockedBy("has_kelp", has(Items.KELP))
                .save(output);
        // An Angler Cap: a leather cap with a lure hung in front of it on a copper wire.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.COMBAT, DeepSea.ANGLER_CAP.get())
                .requires(Items.LEATHER_HELMET)
                .requires(DeepSea.GLOWING_LURE.get())
                .requires(Tags.Items.INGOTS_COPPER)
                .unlockedBy("has_glowing_lure", has(DeepSea.GLOWING_LURE.get()))
                .save(output);
        cook(output, DeepSea.LOBSTER_ITEM.get(), DeepSea.COOKED_LOBSTER.get());
        cook(output, DeepSea.RAW_CALAMARI.get(), DeepSea.GRILLED_CALAMARI.get());
        output.accept(ReikosFarming.id("frying/fried_calamari"), new FryingRecipe("", CookingBookCategory.FOOD, Ingredient.of(DeepSea.RAW_CALAMARI.get()),
                new ItemStack(DeepSea.FRIED_CALAMARI.get()), 0.1F, 100), null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, DeepSea.LOBSTER_ROLL.get())
                .requires(DeepSea.COOKED_LOBSTER.get())
                .requires(Sandwiches.BREADS)
                .requires(ModTags.Items.BUTTER)
                .unlockedBy("has_cooked_lobster", has(DeepSea.COOKED_LOBSTER.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, DeepSea.LOBSTER_BISQUE.get())
                .requires(DeepSea.COOKED_LOBSTER.get())
                .requires(Tags.Items.BUCKETS_MILK)
                .requires(Items.CARROT)
                .requires(Items.BOWL)
                .unlockedBy("has_cooked_lobster", has(DeepSea.COOKED_LOBSTER.get()))
                .save(output);
    }

    private static void cook(RecipeOutput output, Item raw, Item cooked) {
        Ingredient ingredient = Ingredient.of(raw);
        String name = BuiltInRegistries.ITEM.getKey(cooked).getPath();
        String unlock = "has_" + BuiltInRegistries.ITEM.getKey(raw).getPath();
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 200)
                .unlockedBy(unlock, has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 100)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, cooked, 0.35F, 600)
                .unlockedBy(unlock, has(raw))
                .save(output, ReikosFarming.id(name + "_from_campfire_cooking"));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Manatees eat greens: what grows in the water, and what's thrown in from the garden.
        tag.apply(RiverLife.MANATEE_FOOD).add(Items.SEAGRASS, Items.KELP, Items.LILY_PAD, Items.CARROT, Items.APPLE, Items.MELON_SLICE, Items.SWEET_BERRIES)
                .addTag(Sandwiches.LETTUCE).addOptionalTag(common("crops/cabbage")).addOptionalTag(common("crops/kale")).addOptionalTag(common("crops/spinach"));
        // Piranhas take meat, and other fish.
        tag.apply(RiverLife.PIRANHA_FOOD).addTag(Tags.Items.FOODS_RAW_MEAT).add(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT, Items.ROTTEN_FLESH)
                .addTag(Shores.FISH);
        // Leather, felt and wool keep a shock out. (Metal boots don't.)
        tag.apply(RiverLife.INSULATES).add(Items.LEATHER_BOOTS, Felting.FELT_BOOTS.get(), Felting.FELT_SLIPPERS.get(), Knitting.SOCKS.get());
        tag.apply(Caviar.KEEPS_ROE_QUALITY).add(RiverLife.STURGEON_ROE.get(), RiverLife.CAVIAR.get(), RiverLife.CAVIAR_BLINI.get());
        // Lobsters aren't particular: any fish or shellfish does for bait, the riper the better.
        tag.apply(DeepSea.LOBSTER_FOOD).addTag(Shores.FISH).addTag(Shellfish.SHELLFISH).add(FishTraps.RAW_CRAYFISH.get(), DeepSea.RAW_CALAMARI.get());

        // Piranhas and sturgeon are fish to everything that eats fish, and to HarvestCraft's recipes.
        Item piranha = RiverLife.RAW_PIRANHA.get();
        Item sturgeon = RiverLife.RAW_STURGEON.get();
        Item cookedPiranha = RiverLife.COOKED_PIRANHA.get();
        Item cookedSturgeon = RiverLife.COOKED_STURGEON.get();
        Item smokedSturgeon = RiverLife.SMOKED_STURGEON.get();
        tag.apply(ItemTags.FISHES).add(piranha, sturgeon, cookedPiranha, cookedSturgeon);
        tag.apply(ItemTags.CAT_FOOD).add(piranha, sturgeon);
        tag.apply(ItemTags.OCELOT_FOOD).add(piranha, sturgeon);
        tag.apply(Tags.Items.FOODS_RAW_FISH).add(piranha, sturgeon);
        tag.apply(Tags.Items.FOODS_COOKED_FISH).add(cookedPiranha, cookedSturgeon, smokedSturgeon);
        tag.apply(common("rawfish")).add(piranha, sturgeon);
        tag.apply(common("fishes")).add(piranha, sturgeon);
        tag.apply(common("cookedfish")).add(cookedPiranha, cookedSturgeon, smokedSturgeon);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(piranha, sturgeon, cookedPiranha, cookedSturgeon, smokedSturgeon, RiverLife.STURGEON_ROE.get(), RiverLife.CAVIAR.get(),
                RiverLife.BLINI.get(), RiverLife.CAVIAR_BLINI.get(), DeepSea.RAW_CALAMARI.get(), DeepSea.GRILLED_CALAMARI.get(), DeepSea.FRIED_CALAMARI.get(),
                DeepSea.LOBSTER_ITEM.get(), DeepSea.COOKED_LOBSTER.get(), DeepSea.LOBSTER_ROLL.get());
        // It cuts like shears: that's what people carried them for.
        tag.apply(Tags.Items.TOOLS_SHEAR).add(RiverLife.PIRANHA_JAW.get());
        tag.apply(ItemTags.HEAD_ARMOR).add(DeepSea.ANGLER_CAP.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(RiverLife.MANATEES_GRAZE).add(Blocks.SEAGRASS, Blocks.TALL_SEAGRASS, Blocks.KELP, Blocks.KELP_PLANT, Blocks.LILY_PAD);
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(RiverLife.EEL_TANK.get(), DeepSea.MORAY_DEN.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(DeepSea.LOBSTER_POT.get(), DeepSea.LOBSTER_BUOY.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // The manatee and the river dolphin come up to breathe on their own time, never because they're drowning.
        for (Supplier<? extends EntityType<?>> swimmer : List.of(RiverLife.MANATEE, RiverLife.RIVER_DOLPHIN, RiverLife.PIRANHA, RiverLife.ELECTRIC_EEL, RiverLife.STURGEON,
                DeepSea.ANGLERFISH, DeepSea.GIANT_SQUID, DeepSea.MORAY)) {
            tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(swimmer.get());
            tag.apply(EntityTypeTags.AQUATIC).add(swimmer.get());
        }
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(DeepSea.LOBSTER.get());
        tag.apply(EntityTypeTags.ARTHROPOD).add(DeepSea.LOBSTER.get());
        // Fish that a Fish Feeder feeds, and that herons and the like catch. Not a grown sturgeon: nothing could swallow one.
        tag.apply(FishPonds.POND_FISH).add(RiverLife.PIRANHA.get(), RiverLife.STURGEON.get());
        tag.apply(Shores.PREY).add(RiverLife.PIRANHA.get());
        // Nothing with a hide, a shell or a current through it, and nothing without meat on it.
        tag.apply(RiverLife.PIRANHAS_LEAVE).add(EntityType.TURTLE, EntityType.AXOLOTL, EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN, EntityType.IRON_GOLEM,
                EntityType.SNOW_GOLEM, FarmGolems.ENTITY.get(), Alligators.ENTITY.get(), Plains.CROCODILE.get(), RiverLife.MANATEE.get(), RiverLife.RIVER_DOLPHIN.get(),
                RiverLife.ELECTRIC_EEL.get(), RiverLife.PIRANHA.get(), RiverLife.STURGEON.get(), DeepSea.LOBSTER.get(), ReefLife.HERMIT_CRAB.get())
                .addTag(EntityTypeTags.SKELETONS);
        tag.apply(RiverLife.EELS_FEAR).add(Alligators.ENTITY.get(), Plains.CROCODILE.get());
        // A lobster's shell, and the slime on a moray, keep a jellyfish's stings out. A giant squid doesn't notice.
        tag.apply(ReefLife.STING_PROOF).add(DeepSea.LOBSTER.get(), DeepSea.MORAY.get(), DeepSea.GIANT_SQUID.get(), DeepSea.ANGLERFISH.get());
    }

    static void biomes(Function<TagKey<Biome>, TagsProvider.TagAppender<Biome>> tag) {
        // Warm slow water: the swamps, the jungle's rivers and the warm shallows for manatees; piranhas and eels in the first two.
        tag.apply(RiverLife.MANATEES_SPAWN_IN).add(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.RIVER);
        tag.apply(RiverLife.RIVER_DOLPHINS_SPAWN_IN).add(Biomes.RIVER, Biomes.MANGROVE_SWAMP, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(RiverLife.PIRANHAS_SPAWN_IN).add(Biomes.MANGROVE_SWAMP, Biomes.SWAMP, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        tag.apply(RiverLife.ELECTRIC_EELS_SPAWN_IN).add(Biomes.MANGROVE_SWAMP, Biomes.SWAMP, Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE);
        // Sturgeon keep to big cold rivers and the cold seas they run to.
        tag.apply(RiverLife.STURGEON_SPAWN_IN).add(Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN);
        tag.apply(DeepSea.ANGLERFISH_SPAWN_IN).addTag(BiomeTags.IS_DEEP_OCEAN);
        tag.apply(DeepSea.GIANT_SQUID_SPAWN_IN).addTag(BiomeTags.IS_DEEP_OCEAN);
        tag.apply(DeepSea.LOBSTER_WATERS).addTag(BiomeTags.IS_OCEAN).addTag(BiomeTags.IS_BEACH).add(Biomes.STONY_SHORE);
        tag.apply(DeepSea.SPINY_WATERS).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN);
        tag.apply(DeepSea.MORAYS.biomes()).add(Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.OCEAN);
    }

    static void damageTypes(BootstrapContext<DamageType> context) {
        context.register(RiverLife.SHOCK, new DamageType("reikosfarming.electricShock", 0.1F));
    }

    // --- The wild

    /** How often each of them turns up in the wild, and how many together. */
    static void spawns(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes) {
        spawn(context, biomes, RiverLife.MANATEES_SPAWN_IN, RiverLife.MANATEE, 2, 1, 3);
        spawn(context, biomes, RiverLife.RIVER_DOLPHINS_SPAWN_IN, RiverLife.RIVER_DOLPHIN, 2, 1, 3);
        spawn(context, biomes, RiverLife.PIRANHAS_SPAWN_IN, RiverLife.PIRANHA, 4, 4, 7);
        spawn(context, biomes, RiverLife.ELECTRIC_EELS_SPAWN_IN, RiverLife.ELECTRIC_EEL, 2, 1, 1);
        spawn(context, biomes, RiverLife.STURGEON_SPAWN_IN, RiverLife.STURGEON, 2, 1, 2);
        // These two have to share the dark with glow squid and everything that lives in flooded caves.
        spawn(context, biomes, DeepSea.ANGLERFISH_SPAWN_IN, DeepSea.ANGLERFISH, 10, 1, 1);
        spawn(context, biomes, DeepSea.GIANT_SQUID_SPAWN_IN, DeepSea.GIANT_SQUID, 2, 1, 1);
        spawn(context, biomes, DeepSea.LOBSTER_WATERS, DeepSea.LOBSTER, 3, 1, 2);
        spawn(context, biomes, DeepSea.MORAYS.biomes(), DeepSea.MORAY, 2, 1, 1);
    }

    private static void spawn(BootstrapContext<BiomeModifier> context, HolderGetter<Biome> biomes, TagKey<Biome> where,
            DeferredHolder<EntityType<?>, ? extends EntityType<?>> type, int weight, int fewest, int most) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ReikosFarming.id(type.getId().getPath() + "_spawns")),
                BiomeModifiers.AddSpawnsBiomeModifier.singleSpawn(biomes.getOrThrow(where), new MobSpawnSettings.SpawnerData(type.get(), weight, fewest, most)));
    }

    // --- Loot and values

    /** A squid, or a glow squid: what gives {@link io.github.reiko45.reikosfarming.deepsea.SquidMeatModifier calamari}. */
    static LootItemCondition[] squid() {
        return new LootItemCondition[] {AnyOfCondition.anyOf(
                LootTableIdCondition.builder(EntityType.SQUID.getDefaultLootTable().location()),
                LootTableIdCondition.builder(EntityType.GLOW_SQUID.getDefaultLootTable().location())).build()};
    }

    private static LootPool.Builder one(LootPool.Builder pool, int weight, ItemLike item, int most) {
        return pool.add(LootItem.lootTableItem(item).setWeight(weight).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, most))));
    }

    /** What river dolphins bring up off the bottom. */
    record GiftLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder pool = LootPool.lootPool();
            one(pool, 16, Items.CLAY_BALL, 4);
            one(pool, 12, Items.STICK, 3);
            one(pool, 10, Shellfish.MUSSEL.get(), 2);
            one(pool, 10, FishTraps.RAW_CRAYFISH.get(), 2);
            one(pool, 8, Items.LILY_PAD, 2);
            one(pool, 8, Items.FLINT, 2);
            one(pool, 8, Items.GLASS_BOTTLE, 1);
            one(pool, 7, Items.GOLD_NUGGET, 5);
            one(pool, 5, Items.RAW_GOLD, 1);
            one(pool, 4, Items.LEATHER_BOOTS, 1);
            one(pool, 3, Items.EMERALD, 1);
            one(pool, 2, Items.NAUTILUS_SHELL, 1);
            output.accept(RiverLife.GIFT_LOOT, LootTable.lootTable().withPool(pool));
        }
    }

    /** What walks into a Lobster Pot besides lobsters. */
    record PotLoot(HolderLookup.Provider registries) implements LootTableSubProvider {
        @Override
        public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
            LootPool.Builder pool = LootPool.lootPool();
            one(pool, 24, FishTraps.RAW_CRAYFISH.get(), 2);
            one(pool, 14, Shellfish.MUSSEL.get(), 3);
            one(pool, 12, ReefLife.WHELK_SHELL.get(), 1);
            one(pool, 10, ReefLife.MOON_SHELL.get(), 1);
            one(pool, 10, Items.KELP, 3);
            one(pool, 8, Items.INK_SAC, 1);
            one(pool, 8, Items.COD, 1);
            one(pool, 4, Items.PRISMARINE_SHARD, 2);
            one(pool, 2, Items.NAUTILUS_SHELL, 1);
            ReefLife.STARFISH_ITEMS.forEach(starfish -> one(pool, 2, starfish.get(), 1));
            output.accept(DeepSea.BY_CATCH_LOOT, LootTable.lootTable().withPool(pool));
        }
    }

    /** What they fetch at the market, in hundredths of an emerald. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(RiverLife.RAW_PIRANHA.get(), 8);
        item.accept(RiverLife.COOKED_PIRANHA.get(), 14);
        item.accept(RiverLife.PIRANHA_JAW.get(), 40);
        item.accept(RiverLife.RAW_STURGEON.get(), 25);
        item.accept(RiverLife.COOKED_STURGEON.get(), 36);
        item.accept(RiverLife.SMOKED_STURGEON.get(), 60);
        item.accept(RiverLife.STURGEON_ROE.get(), 150);
        item.accept(RiverLife.CAVIAR.get(), 260);
        item.accept(RiverLife.BLINI.get(), 6);
        item.accept(RiverLife.CAVIAR_BLINI.get(), 150);
        item.accept(DeepSea.LOBSTER_ITEM.get(), 45);
        item.accept(DeepSea.COOKED_LOBSTER.get(), 55);
        item.accept(DeepSea.LOBSTER_ROLL.get(), 80);
        item.accept(DeepSea.LOBSTER_BISQUE.get(), 85);
        item.accept(DeepSea.RAW_CALAMARI.get(), 10);
        item.accept(DeepSea.GRILLED_CALAMARI.get(), 18);
        item.accept(DeepSea.FRIED_CALAMARI.get(), 22);
        item.accept(DeepSea.GLOWING_LURE.get(), 120);
        item.accept(DeepSea.ANGLER_CAP.get(), 200);
        item.accept(DeepSea.SQUID_BEAK.get(), 250);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            eelTank();
            lobsterPot();
            morayDen();
            // The buoy is drawn bobbing, with its rope; this is only for the bits that fly when it breaks.
            provider.simpleBlock(DeepSea.LOBSTER_BUOY.get(), provider.models().getBuilder("lobster_buoy").texture("particle", provider.mcLoc("block/spruce_planks")));
            var items = provider.itemModels();
            Stream.concat(RiverLife.GOODS.stream(), DeepSea.GOODS.stream()).map(Supplier::get)
                    .filter(item -> item != RiverLife.EEL_TANK_ITEM.get() && item != DeepSea.LOBSTER_POT_ITEM.get() && item != DeepSea.MORAY_DEN_ITEM.get()).forEach(items::basicItem);
            Stream.concat(RiverLife.SPAWN_EGGS.stream(), DeepSea.SPAWN_EGGS.stream()).forEach(egg ->
                    items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg")));
            lobsters();
        }

        private ResourceLocation block(String name) {
            return provider.modLoc("block/" + name);
        }

        private BlockModelBuilder start(String name, String particle) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block"))).texture("particle", block(particle));
        }

        /** A box with each face cut from {@code texture} where it lies in the block, and hidden where it's against a neighbouring block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            box(model, x1, y1, z1, x2, y2, z2, texture, texture);
        }

        /** The same, with {@code top} on top. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture, String top) {
            faces(model.element().from(x1, y1, z1).to(x2, y2, z2), x1, y1, z1, x2, y2, z2, texture, top, true).end();
        }

        private static BlockModelBuilder.ElementBuilder faces(BlockModelBuilder.ElementBuilder element, float x1, float y1, float z1, float x2, float y2, float z2,
                String texture, String top, boolean culls) {
            return element.allFaces((side, face) -> {
                switch (side) {
                    case UP -> cut(face.texture(top), x1, z1, x2, z2);
                    case DOWN -> cut(face.texture(texture), x1, z1, x2, z2);
                    case NORTH, SOUTH -> cut(face.texture(texture), x1, 16 - y2, x2, 16 - y1);
                    default -> cut(face.texture(texture), z1, 16 - y2, z2, 16 - y1);
                }
                boolean edge = switch (side) {
                    case UP -> y2 == 16;
                    case DOWN -> y1 == 0;
                    case NORTH -> z1 == 0;
                    case SOUTH -> z2 == 16;
                    case WEST -> x1 == 0;
                    case EAST -> x2 == 16;
                };
                if (culls && edge) {
                    face.cullface(side);
                }
            });
        }

        /** That much of the texture. What sticks out of the block gets the piece nearest to it, whole. */
        private static void cut(ModelBuilder<BlockModelBuilder>.ElementBuilder.FaceBuilder face, float u1, float v1, float u2, float v2) {
            float u = Math.max(0.0F, -u1) - Math.max(0.0F, u2 - 16.0F);
            float v = Math.max(0.0F, -v1) - Math.max(0.0F, v2 - 16.0F);
            face.uvs(in(u1 + u), in(v1 + v), in(u2 + u), in(v2 + v));
        }

        private static float in(float at) {
            return Math.max(0.0F, Math.min(16.0F, at));
        }

        /** The Eel Tank: glass in a copper frame on a copper foot, weed and gravel, and two terminals on top that a spark jumps between. */
        private void eelTank() {
            BlockModelBuilder flat = eelTank("eel_tank", false);
            BlockModelBuilder charged = eelTank("eel_tank_charged", true);
            provider.getVariantBuilder(RiverLife.EEL_TANK.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(EelTankBlock.CHARGED) ? charged : flat).rotationY(turn(state.getValue(EelTankBlock.FACING))).build());
            provider.simpleBlockItem(RiverLife.EEL_TANK.get(), flat);
        }

        private BlockModelBuilder eelTank(String name, boolean charged) {
            BlockModelBuilder model = start(name, "eel_tank_copper").renderType("translucent")
                    .texture("copper", block("eel_tank_copper"))
                    .texture("glass", block("eel_tank_glass"))
                    .texture("water", block("eel_tank_water"))
                    .texture("gravel", block("eel_tank_gravel"))
                    .texture("weed", block("eel_tank_weed"))
                    .texture("gauge", block("eel_tank_gauge"))
                    .texture("bulb", block(charged ? "eel_tank_bulb_lit" : "eel_tank_bulb"));
            box(model, 0, 0, 0, 16, 2, 16, "#copper");
            box(model, 1, 2, 1, 15, 3, 15, "#gravel");
            // The corner posts, and the rim.
            for (int corner = 0; corner < 4; corner++) {
                float x = corner % 2 == 0 ? 0 : 15;
                float z = corner < 2 ? 0 : 15;
                box(model, x, 2, z, x + 1, 12, z + 1, "#copper");
            }
            box(model, 0, 12, 0, 16, 13.5F, 1, "#copper");
            box(model, 0, 12, 15, 16, 13.5F, 16, "#copper");
            box(model, 0, 12, 1, 1, 13.5F, 15, "#copper");
            box(model, 15, 12, 1, 16, 13.5F, 15, "#copper");
            // Weed at the back.
            for (float x : new float[] {3.5F, 12.5F}) {
                for (float angle : new float[] {45.0F, -45.0F}) {
                    model.element().from(x - 2, 3, 12.5F).to(x + 2, 10.5F, 12.5F).rotation().origin(x, 3, 12.5F).axis(Direction.Axis.Y).angle(angle).end().shade(false)
                            .face(Direction.NORTH).texture("#weed").uvs(0, 1, 8, 16).end().face(Direction.SOUTH).texture("#weed").uvs(0, 1, 8, 16).end().end();
                }
            }
            model.element().from(1, 11.4F, 1).to(15, 11.4F, 15).face(Direction.UP).texture("#water").uvs(1, 1, 15, 15).end()
                    .face(Direction.DOWN).texture("#water").uvs(1, 1, 15, 15).end().end();
            for (Direction out : Direction.Plane.HORIZONTAL) {
                float x = 8 + 7.6F * out.getStepX();
                float z = 8 + 7.6F * out.getStepZ();
                float wide = out.getAxis() == Direction.Axis.Z ? 7 : 0;
                float deep = out.getAxis() == Direction.Axis.X ? 7 : 0;
                model.element().from(x - wide, 2, z - deep).to(x + wide, 12, z + deep)
                        .face(out).texture("#glass").uvs(1, 3, 15, 13).end().face(out.getOpposite()).texture("#glass").uvs(1, 3, 15, 13).end().end();
            }
            // The gauge, on the front.
            model.element().from(6, 11.6F, -0.3F).to(10, 15.6F, 0.4F).allFaces((side, face) -> {
                if (side == Direction.NORTH) {
                    face.texture("#gauge").uvs(0, 0, 8, 8);
                } else {
                    face.texture("#copper").uvs(2, 2, 6, 6);
                }
            }).end();
            // The terminals.
            for (float x : new float[] {2, 11.5F}) {
                box(model, x + 0.5F, 13.5F, 14, x + 2, 14.6F, 15.5F, "#copper");
                model.element().from(x, 14.6F, 13.5F).to(x + 2.5F, 17.1F, 16).allFaces((side, face) -> {
                    face.texture("#bulb").uvs(3, 3, 13, 13);
                    if (charged) {
                        face.emissivity(15, 15);
                    }
                }).end();
            }
            if (charged) {
                model.texture("spark", block("eel_tank_spark"));
                model.element().from(4.5F, 13.4F, 14.75F).to(11.5F, 18.4F, 14.75F).shade(false)
                        .face(Direction.NORTH).texture("#spark").uvs(0, 0, 16, 16).emissivity(15, 15).end()
                        .face(Direction.SOUTH).texture("#spark").uvs(0, 0, 16, 16).emissivity(15, 15).end().end();
            }
            return model;
        }

        /** The Lobster Pot: three hoops on a floor of laths, more laths along them, net over it all and a way in at each end. */
        private void lobsterPot() {
            BlockModelBuilder model = start("lobster_pot", "lobster_pot_lath").renderType("cutout")
                    .texture("lath", block("lobster_pot_lath"))
                    .texture("net", block("lobster_pot_net"))
                    .texture("end", block("lobster_pot_end"))
                    .texture("weight", block("lobster_pot_weight"))
                    .texture("rope", block("lobster_pot_rope"));
            for (float z : new float[] {2, 5, 9, 12}) {
                box(model, 0, 0.6F, z, 16, 1.4F, z + 2, "#lath");
            }
            box(model, 6.5F, 1.4F, 6, 9.5F, 2.6F, 10, "#weight");
            for (float x : new float[] {0.4F, 7.4F, 14.4F}) {
                box(model, x, 0, 2, x + 1.2F, 0.6F, 14, "#lath");
                box(model, x, 1.4F, 2, x + 1.2F, 5.4F, 3, "#lath");
                box(model, x, 1.4F, 13, x + 1.2F, 5.4F, 14, "#lath");
                slanted(model, x, 2, x + 1.2F, 3, "#lath", 45.0F);
                slanted(model, x, 13, x + 1.2F, 14, "#lath", -45.0F);
                box(model, x, 8.6F, 5.6F, x + 1.2F, 9.6F, 10.4F, "#lath");
            }
            // The laths along it, on the outside of the hoops.
            box(model, 0, 4.7F, 1.4F, 16, 5.7F, 2, "#lath");
            box(model, 0, 4.7F, 14, 16, 5.7F, 14.6F, "#lath");
            box(model, 0, 9.6F, 5.4F, 16, 10.1F, 6.6F, "#lath");
            box(model, 0, 9.6F, 9.4F, 16, 10.1F, 10.6F, "#lath");
            for (float angle : new float[] {45.0F, -45.0F}) {
                float z = angle > 0 ? 2 : 14;
                model.element().from(0, 7.6F, z - (angle > 0 ? 0.5F : 0)).to(16, 8.8F, z + (angle > 0 ? 0 : 0.5F))
                        .rotation().origin(8, 5.2F, angle > 0 ? 2.5F : 13.5F).axis(Direction.Axis.X).angle(angle).end()
                        .allFaces((side, face) -> face.texture("#lath").uvs(0, 7, side.getAxis() == Direction.Axis.X ? 1 : 16, 8)).end();
                // The net on that slope.
                net(model.element().from(0.6F, 5.2F, z + (angle > 0 ? 0.6F : -0.6F)).to(15.4F, 10.4F, z + (angle > 0 ? 0.6F : -0.6F))
                        .rotation().origin(8, 5.2F, angle > 0 ? 2.5F : 13.5F).axis(Direction.Axis.X).angle(angle).end(), Direction.NORTH, "#net", 0.6F, 5, 15.4F, 10);
                net(model.element().from(0.6F, 1.4F, z + (angle > 0 ? 0.6F : -0.6F)).to(15.4F, 5.4F, z + (angle > 0 ? 0.6F : -0.6F)), Direction.NORTH, "#net", 0.6F, 10, 15.4F, 14);
            }
            net(model.element().from(0.6F, 9.1F, 5.6F).to(15.4F, 9.1F, 10.4F), Direction.UP, "#net", 0.6F, 5.6F, 15.4F, 10.4F);
            for (float x : new float[] {1, 15}) {
                net(model.element().from(x, 0.6F, 2.4F).to(x, 9.6F, 13.6F), Direction.WEST, "#end", 0, 6.4F, 16, 16);
            }
            // The bridle it hangs from, and the toggles that keep the door in front shut.
            box(model, 7.4F, 10.1F, 7.4F, 8.6F, 11.2F, 8.6F, "#rope");
            box(model, 4, 9.7F, 7.6F, 7.4F, 10.3F, 8.4F, "#rope");
            box(model, 8.6F, 9.7F, 7.6F, 12, 10.3F, 8.4F, "#rope");
            box(model, 3.6F, 4.2F, 1.1F, 4.6F, 6.2F, 1.4F, "#rope");
            box(model, 11.4F, 4.2F, 1.1F, 12.4F, 6.2F, 1.4F, "#rope");
            provider.getVariantBuilder(DeepSea.LOBSTER_POT.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(model).rotationY(turn(state.getValue(LobsterPotBlock.FACING))).build(), LobsterPotBlock.WATERLOGGED);
            provider.simpleBlockItem(DeepSea.LOBSTER_POT.get(), model);
        }

        /** Part of a hoop that leans in from the top of its upright. */
        private static void slanted(BlockModelBuilder model, float x1, float z1, float x2, float z2, String texture, float angle) {
            faces(model.element().from(x1, 5.2F, z1).to(x2, 10.2F, z2).rotation().origin(8, 5.2F, (z1 + z2) / 2).axis(Direction.Axis.X).angle(angle).end(),
                    x1, 5.2F, z1, x2, 10.2F, z2, texture, texture, false).end();
        }

        /** Something thin that's seen from both sides. */
        private static void net(BlockModelBuilder.ElementBuilder element, Direction side, String texture, float u1, float v1, float u2, float v2) {
            element.face(side).texture(texture).uvs(u1, v1, u2, v2).end().face(side.getOpposite()).texture(texture).uvs(u1, v1, u2, v2).end().end();
        }

        /** The Moray Den: a lump of reef with a round hole in the front, dark inside, a sea fan and a sponge on it. */
        private void morayDen() {
            BlockModelBuilder model = start("moray_den", "moray_den").renderType("cutout")
                    .texture("rock", block("moray_den"))
                    .texture("inside", block("moray_den_inside"))
                    .texture("fan", block("moray_den_fan"))
                    .texture("sponge", block("moray_den_sponge"));
            box(model, 0, 0, 0, 16, 3, 16, "#rock");
            box(model, 0, 12, 0, 16, 16, 16, "#rock");
            box(model, 0, 3, 0, 3, 12, 16, "#rock");
            box(model, 13, 3, 0, 16, 12, 16, "#rock");
            box(model, 3, 3, 13, 13, 12, 16, "#rock");
            // The corners of the hole, so it's round.
            for (float x : new float[] {3, 11}) {
                box(model, x, 3, 0, x + 2, 4.5F, 13, "#rock");
                box(model, x, 10.5F, 0, x + 2, 12, 13, "#rock");
            }
            box(model, 3, 4.5F, 0, 3.8F, 6, 13, "#rock");
            box(model, 12.2F, 4.5F, 0, 13, 6, 13, "#rock");
            box(model, 3, 9, 0, 3.8F, 10.5F, 13, "#rock");
            box(model, 12.2F, 9, 0, 13, 10.5F, 13, "#rock");
            // The dark, a little way in.
            net(model.element().from(3, 3, 12.95F).to(13, 12, 12.95F), Direction.NORTH, "#inside", 3, 4, 13, 13);
            model.element().from(3, 3.03F, 2.5F).to(13, 3.03F, 13).face(Direction.UP).texture("#inside").uvs(3, 2, 13, 13).end().end();
            model.element().from(3, 11.97F, 2.5F).to(13, 11.97F, 13).face(Direction.DOWN).texture("#inside").uvs(3, 2, 13, 13).end().end();
            model.element().from(3.83F, 3, 2.5F).to(3.83F, 12, 13).face(Direction.EAST).texture("#inside").uvs(2, 4, 13, 13).end().end();
            model.element().from(12.17F, 3, 2.5F).to(12.17F, 12, 13).face(Direction.WEST).texture("#inside").uvs(2, 4, 13, 13).end().end();
            // Knobs of rock round the way in.
            box(model, 1, 1, -1, 5, 4, 0, "#rock");
            box(model, 9.5F, 0.5F, -0.7F, 13.5F, 2.5F, 0, "#rock");
            box(model, 0.5F, 6, -0.8F, 2.5F, 11, 0, "#rock");
            box(model, 12.5F, 9.5F, -1.1F, 15.5F, 14, 0, "#rock");
            box(model, 4, 12.6F, -0.8F, 9, 15, 0, "#rock");
            box(model, 2, 16, 5, 9, 17.2F, 13, "#rock");
            box(model, 10, 16, 2, 14, 16.8F, 7, "#rock");
            // What grows on it.
            box(model, 10.5F, 16, 9.5F, 12.5F, 20, 11.5F, "#sponge");
            box(model, 12.5F, 16, 11, 14, 18.5F, 12.5F, "#sponge");
            box(model, 9.2F, 16, 11.5F, 10.6F, 17.8F, 12.9F, "#sponge");
            for (float angle : new float[] {22.5F, -45.0F}) {
                net(model.element().from(0.5F, 17.2F, 8.5F).to(9.5F, 25.2F, 8.5F).rotation().origin(5, 17.2F, 8.5F).axis(Direction.Axis.Y).angle(angle).end().shade(false),
                        Direction.NORTH, "#fan", 0, 0, 16, 16);
            }
            provider.getVariantBuilder(DeepSea.MORAY_DEN.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                    .modelFile(model).rotationY(turn(state.getValue(MorayDenBlock.FACING))).build(), MorayDenBlock.WATERLOGGED);
            provider.simpleBlockItem(DeepSea.MORAY_DEN.get(), model);
        }

        /** How far to turn a model made to face north. */
        private static int turn(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }

        /** A lobster in the hand, with a picture for each colour. */
        private void lobsters() {
            var items = provider.itemModels();
            ItemModelBuilder lobster = items.withExistingParent("lobster", provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/lobster"));
            for (LobsterEntity.Variant variant : LobsterEntity.Variant.values()) {
                if (variant.ordinal() > 0) {
                    String name = "lobster_" + variant.getSerializedName();
                    lobster.override().predicate(provider.modLoc("lobster"), variant.ordinal() / 10.0F)
                            .model(items.withExistingParent(name, provider.mcLoc("item/generated")).texture("layer0", provider.modLoc("item/" + name))).end();
                }
            }
        }
    }
}
