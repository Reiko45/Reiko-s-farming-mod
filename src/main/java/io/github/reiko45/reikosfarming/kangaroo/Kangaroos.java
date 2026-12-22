package io.github.reiko45.reikosfarming.kangaroo;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Kangaroos: mobs of them, hopping across the savanna and the red desert, with joeys looking out of their mothers' pouches.
 *
 * <ul>
 *   <li>Red kangaroos live in the badlands and the desert's edge, greys in the savanna, and one in {@value #WHITE_CHANCE} of
 *       either is white. See {@link KangarooEntity} for what they do.</li>
 *   <li>They're wary, but fed by hand they come to trust people. A buck and a doe breed on grass, wheat and vegetables, and the
 *       joey spends {@code joeyPouchTime} in the pouch before it's out in the world.</li>
 *   <li>They leave {@link #RAW Raw Kangaroo}, a lean meat, and leather.</li>
 * </ul>
 */
public final class Kangaroos {
    /** Its coats, in order. */
    public static final List<String> COATS = List.of("red", "grey", "white");
    public static final int RED = 0;
    public static final int GREY = 1;
    public static final int WHITE = 2;
    /** One wild kangaroo in this many is white. */
    public static final int WHITE_CHANCE = 60;
    /** How seldom two bucks at a loose end start boxing: one chance in this many, twice a second. */
    public static final int BOUT_CHANCE = 60;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Soft clucks, and a cough. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.kangaroo.ambient");
    /** Big feet coming down on dry ground. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HOP = sound("entity.kangaroo.hop");
    /** The alarm: a double thump. */
    public static final DeferredHolder<SoundEvent, SoundEvent> THUMP = sound("entity.kangaroo.thump");
    /** Paws on fur. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOX = sound("entity.kangaroo.box");
    /** A two-footed kick. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KICK = sound("entity.kangaroo.kick");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.kangaroo.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.kangaroo.death");

    public static final DeferredHolder<EntityType<?>, EntityType<KangarooEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("kangaroo", () -> EntityType.Builder.of(KangarooEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.7F)
                    .eyeHeight(1.45F)
                    .clientTrackingRange(10)
                    .build("kangaroo"));

    /** Red-brown, with the grey of a doe. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("kangaroo_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xA5562F, 0x8D8B88, new Item.Properties()));

    public static final DeferredItem<Item> RAW = ModRegistries.ITEMS.registerSimpleItem("raw_kangaroo",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> STEAK = ModRegistries.ITEMS.registerSimpleItem("kangaroo_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F).build()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(RAW, STEAK);

    // --- Tags

    /** What kangaroos eat out of your hand, and breed on. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("kangaroo_food"));
    /** Biomes kangaroos live wild in, and those of them where they're red ones: the dry, bare, red ones. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_kangaroos"));
    public static final TagKey<Biome> RED_LIVE_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("red_kangaroos_live_in"));
    /** What they spawn on besides what other animals do: red sand, terracotta and coarse dirt. */
    public static final TagKey<Block> SPAWNABLE_ON = TagKey.create(Registries.BLOCK, ReikosFarming.id("kangaroos_spawnable_on"));

    private Kangaroos() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Whether a buck kicks back at whoever hurts it. */
    public static boolean kick() {
        return Config.SPEC.isLoaded() ? Config.KANGAROOS_KICK.get() : Config.KANGAROOS_KICK.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), KangarooEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Kangaroos::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    /** Where grass grows, and on the bare red sand and clay of the badlands too. */
    private static boolean checkSpawnRules(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random)
                || level.getBlockState(pos.below()).is(SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8;
    }
}
