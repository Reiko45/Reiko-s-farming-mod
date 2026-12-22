package io.github.reiko45.reikosfarming.nocturnal;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.jungle.FruitPicking;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Who's up when everybody else has gone to bed. They all sleep by day, and see to the farm at night.
 *
 * <ul>
 *   <li>{@link AardvarkEntity Aardvarks} dig burrows, and plant {@linkplain CucumberVineBlock the one fruit that only they can}.</li>
 *   <li>{@link PangolinEntity Pangolins} roll up into a ball, and clean the bugs out of crops and stone.</li>
 *   <li>{@link SugarGliderEntity Sugar gliders} sail from tree to tree and on people's shoulders, pollinate, and bark at monsters.</li>
 *   <li>{@link BushbabyEntity Bushbabies} leap about after Acacia Gum.</li>
 *   <li>{@link FruitBatEntity Fruit bats} carry the seeds of the fruit they eat for miles.</li>
 * </ul>
 */
public final class Nocturnals {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> AARDVARK_SNUFFLE = sound("entity.aardvark.snuffle");
    public static final DeferredHolder<SoundEvent, SoundEvent> AARDVARK_GRUNT = sound("entity.aardvark.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AARDVARK_HURT = sound("entity.aardvark.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AARDVARK_DEATH = sound("entity.aardvark.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PANGOLIN_HUFF = sound("entity.pangolin.huff");
    /** Its scales rattling shut as it rolls up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PANGOLIN_ROLL = sound("entity.pangolin.roll");
    public static final DeferredHolder<SoundEvent, SoundEvent> PANGOLIN_HURT = sound("entity.pangolin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PANGOLIN_DEATH = sound("entity.pangolin.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_CHATTER = sound("entity.sugar_glider.chatter");
    /** A sugar glider's bark, like a very small dog's: it has seen something. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_BARK = sound("entity.sugar_glider.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_HURT = sound("entity.sugar_glider.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_DEATH = sound("entity.sugar_glider.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSHBABY_CLICK = sound("entity.bushbaby.click");
    /** What it's named after. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSHBABY_CRY = sound("entity.bushbaby.cry");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSHBABY_HURT = sound("entity.bushbaby.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSHBABY_DEATH = sound("entity.bushbaby.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRUIT_BAT_CHATTER = sound("entity.fruit_bat.chatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRUIT_BAT_HURT = sound("entity.fruit_bat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRUIT_BAT_DEATH = sound("entity.fruit_bat.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<AardvarkEntity>> AARDVARK =
            ModRegistries.ENTITY_TYPES.register("aardvark", () -> EntityType.Builder.of(AardvarkEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.95F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(10)
                    .build("aardvark"));
    public static final DeferredHolder<EntityType<?>, EntityType<PangolinEntity>> PANGOLIN =
            ModRegistries.ENTITY_TYPES.register("pangolin", () -> EntityType.Builder.of(PangolinEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.7F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("pangolin"));
    public static final DeferredHolder<EntityType<?>, EntityType<SugarGliderEntity>> SUGAR_GLIDER =
            ModRegistries.ENTITY_TYPES.register("sugar_glider", () -> EntityType.Builder.of(SugarGliderEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.35F)
                    .eyeHeight(0.22F)
                    .clientTrackingRange(10)
                    .build("sugar_glider"));
    public static final DeferredHolder<EntityType<?>, EntityType<BushbabyEntity>> BUSHBABY =
            ModRegistries.ENTITY_TYPES.register("bushbaby", () -> EntityType.Builder.of(BushbabyEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.6F)
                    .eyeHeight(0.48F)
                    .clientTrackingRange(10)
                    .build("bushbaby"));
    public static final DeferredHolder<EntityType<?>, EntityType<FruitBatEntity>> FRUIT_BAT =
            ModRegistries.ENTITY_TYPES.register("fruit_bat", () -> EntityType.Builder.of(FruitBatEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.82F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(10)
                    .build("fruit_bat"));

    /** An aardvark's pinkish sand and the brown of its legs. */
    public static final DeferredItem<DeferredSpawnEggItem> AARDVARK_SPAWN_EGG = ModRegistries.ITEMS.register("aardvark_spawn_egg",
            () -> new DeferredSpawnEggItem(AARDVARK, 0xC6A086, 0x6B4A3A, new Item.Properties()));
    /** A pangolin's scales and the edges of them. */
    public static final DeferredItem<DeferredSpawnEggItem> PANGOLIN_SPAWN_EGG = ModRegistries.ITEMS.register("pangolin_spawn_egg",
            () -> new DeferredSpawnEggItem(PANGOLIN, 0x8A6238, 0xD8B47A, new Item.Properties()));
    /** A sugar glider's grey and the black of its stripe. */
    public static final DeferredItem<DeferredSpawnEggItem> SUGAR_GLIDER_SPAWN_EGG = ModRegistries.ITEMS.register("sugar_glider_spawn_egg",
            () -> new DeferredSpawnEggItem(SUGAR_GLIDER, 0x9A9CA2, 0x26242A, new Item.Properties()));
    /** A bushbaby's fur and its eyes. */
    public static final DeferredItem<DeferredSpawnEggItem> BUSHBABY_SPAWN_EGG = ModRegistries.ITEMS.register("bushbaby_spawn_egg",
            () -> new DeferredSpawnEggItem(BUSHBABY, 0x8E7F6E, 0xE88A1C, new Item.Properties()));
    /** A fruit bat's cloak and its golden crown. */
    public static final DeferredItem<DeferredSpawnEggItem> FRUIT_BAT_SPAWN_EGG = ModRegistries.ITEMS.register("fruit_bat_spawn_egg",
            () -> new DeferredSpawnEggItem(FRUIT_BAT, 0x2A2220, 0xD98A2E, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(AARDVARK_SPAWN_EGG, PANGOLIN_SPAWN_EGG, SUGAR_GLIDER_SPAWN_EGG, BUSHBABY_SPAWN_EGG, FRUIT_BAT_SPAWN_EGG);

    // --- What they dig, plant and leave

    public static final DeferredBlock<AardvarkBurrowBlock> AARDVARK_BURROW = ModRegistries.BLOCKS.register("aardvark_burrow",
            () -> new AardvarkBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> AARDVARK_BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(AARDVARK_BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AardvarkBurrowBlockEntity>> AARDVARK_BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("aardvark_burrow",
                    () -> BlockEntityType.Builder.of(AardvarkBurrowBlockEntity::new, AARDVARK_BURROW.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> AARDVARK_BURROW_POI = ModRegistries.POI_TYPES.register("aardvark_burrow",
            () -> new PoiType(ImmutableSet.copyOf(AARDVARK_BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));
    /** There's no item for it: only an aardvark can plant one. */
    public static final DeferredBlock<CucumberVineBlock> CUCUMBER_VINE = ModRegistries.BLOCKS.register("aardvark_cucumber_vine",
            () -> new CucumberVineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.CROP)
                    .pushReaction(PushReaction.DESTROY)));
    /** A golden, warty cucumber that grows under the ground, and is mostly water. */
    public static final DeferredItem<Item> AARDVARK_CUCUMBER = ModRegistries.ITEMS.register("aardvark_cucumber",
            () -> new Good(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build())));
    public static final DeferredItem<Item> ACACIA_GUM = ModRegistries.ITEMS.register("acacia_gum", () -> new Good(new Item.Properties()));
    /** What the gum was good for all along. */
    public static final DeferredItem<Item> GUMDROPS = ModRegistries.ITEMS.register("gumdrops",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).fast().alwaysEdible().build())));
    /** Things to put with the farm goods in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(AARDVARK_BURROW_ITEM, AARDVARK_CUCUMBER, ACACIA_GUM, GUMDROPS);

    // --- Tags

    /** What each eats, is won over with and breeds on. */
    public static final TagKey<Item> AARDVARK_FOOD = ItemTags.create(ReikosFarming.id("aardvark_food"));
    public static final TagKey<Item> PANGOLIN_FOOD = ItemTags.create(ReikosFarming.id("pangolin_food"));
    public static final TagKey<Item> SUGAR_GLIDER_FOOD = ItemTags.create(ReikosFarming.id("sugar_glider_food"));
    public static final TagKey<Item> BUSHBABY_FOOD = ItemTags.create(ReikosFarming.id("bushbaby_food"));
    /** Ground an aardvark can dig its burrow in. */
    public static final TagKey<Block> AARDVARK_DIGGABLE = BlockTags.create(ReikosFarming.id("aardvark_diggable"));
    /** Trees a bushbaby gets gum from. */
    public static final TagKey<Block> GUM_TREES = BlockTags.create(ReikosFarming.id("gum_trees"));
    /** What sends an aardvark down its burrow and rolls a pangolin up. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("aardvark_threats"));
    /** Biomes they live wild in, and aardvark cucumbers are found in. */
    public static final TagKey<Biome> AARDVARKS_SPAWN_IN = biomes("spawns_aardvarks");
    public static final TagKey<Biome> PANGOLINS_SPAWN_IN = biomes("spawns_pangolins");
    public static final TagKey<Biome> SUGAR_GLIDERS_SPAWN_IN = biomes("spawns_sugar_gliders");
    public static final TagKey<Biome> BUSHBABIES_SPAWN_IN = biomes("spawns_bushbabies");
    public static final TagKey<Biome> FRUIT_BATS_SPAWN_IN = biomes("spawns_fruit_bats");
    public static final TagKey<Biome> HAS_AARDVARK_CUCUMBERS = biomes("has_aardvark_cucumbers");

    /** With this many fruit bats about a Fruit Table already, no more come. */
    public static final int CAMP = 3;
    private static final double CAMP_RANGE = 32.0;

    private Nocturnals() {
    }

    /** Something with a line about it in its tooltip. */
    private static final class Good extends Item {
        Good(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        }
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    public static boolean aardvarksDig() {
        return Config.SPEC.isLoaded() ? Config.AARDVARKS_DIG.get() : Config.AARDVARKS_DIG.getDefault();
    }

    public static int aardvarkSeedTime() {
        return Config.SPEC.isLoaded() ? Config.AARDVARK_SEED_TIME.get() : Config.AARDVARK_SEED_TIME.getDefault();
    }

    public static int pangolinPestRadius() {
        return Config.SPEC.isLoaded() ? Config.PANGOLIN_PEST_RADIUS.get() : Config.PANGOLIN_PEST_RADIUS.getDefault();
    }

    public static boolean pangolinsCleanStone() {
        return Config.SPEC.isLoaded() ? Config.PANGOLINS_CLEAN_STONE.get() : Config.PANGOLINS_CLEAN_STONE.getDefault();
    }

    public static boolean pangolinsRollDownhill() {
        return Config.SPEC.isLoaded() ? Config.PANGOLINS_ROLL_DOWNHILL.get() : Config.PANGOLINS_ROLL_DOWNHILL.getDefault();
    }

    public static int gliderPollinationRadius() {
        return Config.SPEC.isLoaded() ? Config.SUGAR_GLIDER_POLLINATION_RADIUS.get() : Config.SUGAR_GLIDER_POLLINATION_RADIUS.getDefault();
    }

    public static int gliderWatchRadius() {
        return Config.SPEC.isLoaded() ? Config.SUGAR_GLIDER_WATCH_RADIUS.get() : Config.SUGAR_GLIDER_WATCH_RADIUS.getDefault();
    }

    public static double bushbabyGumChance() {
        return Config.SPEC.isLoaded() ? Config.BUSHBABY_GUM_CHANCE.get() : Config.BUSHBABY_GUM_CHANCE.getDefault();
    }

    public static double fruitBatArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.FRUIT_BAT_ARRIVAL_CHANCE.get() : Config.FRUIT_BAT_ARRIVAL_CHANCE.getDefault();
    }

    public static double fruitBatSproutChance() {
        return Config.SPEC.isLoaded() ? Config.FRUIT_BAT_SPROUT_CHANCE.get() : Config.FRUIT_BAT_SPROUT_CHANCE.getDefault();
    }

    public static int fruitBatSeedRadius() {
        return Config.SPEC.isLoaded() ? Config.FRUIT_BAT_SEED_RADIUS.get() : Config.FRUIT_BAT_SEED_RADIUS.getDefault();
    }

    public static double fruitBatGuanoChance() {
        return Config.SPEC.isLoaded() ? Config.FRUIT_BAT_GUANO_CHANCE.get() : Config.FRUIT_BAT_GUANO_CHANCE.getDefault();
    }

    // --- What they do

    /** The Aardvark Burrows within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> burrowsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, AARDVARK_BURROW_POI.getKey(), pos, radius);
    }

    /** Whether there's a sugar glider at the flowers of the crop at {@code pos}: at night, with one that's awake near. */
    public static boolean isPollinated(ServerLevel level, BlockPos pos) {
        int radius = gliderPollinationRadius();
        return radius > 0 && level.isNight()
                && !level.getEntitiesOfClass(SugarGliderEntity.class, new AABB(pos).inflate(radius), SugarGliderEntity::isPollinating).isEmpty();
    }

    /** Fruit bats turn up at Fruit Tables, as the toucans do, but at night, and wherever the table is so long as it isn't cold there. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % WildBirds.ARRIVAL_INTERVAL != 0 || !level.isNight()) {
            return;
        }
        double chance = fruitBatArrivalChance();
        if (chance <= 0.0) {
            return;
        }
        RandomSource random = level.getRandom();
        for (FruitTableBlockEntity table : WildBirds.homesNearPlayers(level, Jungles.FRUIT_TABLE_POI.getKey(), FruitTableBlockEntity.class)) {
            if (table.has(FruitPicking::isFruit) && random.nextDouble() < chance) {
                arrive(level, table, random);
            }
        }
    }

    /** A fruit bat comes to {@code table} out of the dark. Null if it's too cold for one there, or there are enough about already. */
    @Nullable
    public static FruitBatEntity arrive(ServerLevel level, FruitTableBlockEntity table, RandomSource random) {
        BlockPos pos = table.getBlockPos();
        if (level.getBiome(pos).value().coldEnoughToSnow(pos)
                || level.getEntitiesOfClass(FruitBatEntity.class, new AABB(pos).inflate(CAMP_RANGE), FruitBatEntity::isAlive).size() >= CAMP) {
            return null;
        }
        return WildBirds.flyIn(level, FRUIT_BAT.get(), pos, 10, 20, 8, random, bat -> bat.setHome(pos));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(AARDVARK.get(), AardvarkEntity.createAttributes().build());
            event.put(PANGOLIN.get(), PangolinEntity.createAttributes().build());
            event.put(SUGAR_GLIDER.get(), SugarGliderEntity.createAttributes().build());
            event.put(BUSHBABY.get(), BushbabyEntity.createAttributes().build());
            event.put(FRUIT_BAT.get(), FruitBatEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(AARDVARK.get(), PANGOLIN.get(), SUGAR_GLIDER.get(), BUSHBABY.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
            event.register(FRUIT_BAT.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, WildBirds::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(Nocturnals::onLevelTick);
        NeoForge.EVENT_BUS.addListener(GliderWatch::onPlayerTick);
    }
}
