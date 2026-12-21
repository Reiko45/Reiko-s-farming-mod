package io.github.reiko45.reikosfarming.boar;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.CareItem;
import io.github.reiko45.reikosfarming.deer.AntlerMountBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Wild boar: the pigs of the deep woods, bristly, high-shouldered and quick, that come out of the trees at night to root up the
 * fields.
 *
 * <ul>
 *   <li>Wild boar ({@link WildBoarEntity}) roam the forests and the taiga in sounders: a few sows and their striped piglets
 *       ("humbugs"), with now and then a young boar. Grown boars go about alone, with curving tusks. Most are brown-grey, some
 *       darker, and one in thirty is a pale, tawny blond.</li>
 *   <li>They root about in the grass and the leaf litter ({@code wildBoarRooting}), turning it over to dirt and now and then
 *       digging something up: mushrooms, roots and seeds, a worm, a flint or a bone.</li>
 *   <li>At night they come out to the fields ({@code wildBoarRaids}): a wild boar eats the ripe crops it can get at, up to
 *       {@code wildBoarAppetite} a night, roots and all. A fence keeps them out, a Farm Dog chases them off, and a tame one
 *       leaves the crops be.</li>
 *   <li>Leave a wild one be ({@code wildBoarCharge}): hurt one and it charges, tusks first, and a sow charges anyone who comes
 *       too close to her piglets.</li>
 *   <li>A wild piglet fed from your hand may be won over ({@code wildBoarTameChance}) and grow up tame: a tame boar never
 *       charges or raids, and tame boar breed on root crops and apples, their piglets tame too. Wild boar give Raw Wild Boar,
 *       a rich, dark meat, and Boar Bristles, the stiffest for a Bristle Brush; a grown boar its tusks, for a Tusk Mount.</li>
 * </ul>
 */
public final class WildBoars {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Deep, gruff grunts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRUNT = sound("entity.wild_boar.grunt");
    /** A sharp, blowing snort of alarm or anger: then it charges. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNORT = sound("entity.wild_boar.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> SQUEAL = sound("entity.wild_boar.squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.wild_boar.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<WildBoarEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("wild_boar", () -> EntityType.Builder.of(WildBoarEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.9F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(10)
                    .build("wild_boar"));

    /** A wild boar's brown-grey bristles, and its pale snout. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("wild_boar_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x4A3D31, 0x9C8B74, new Item.Properties()));

    // --- What it gives

    public static final DeferredItem<Item> RAW_WILD_BOAR = ModRegistries.ITEMS.registerSimpleItem("raw_wild_boar",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_WILD_BOAR = ModRegistries.ITEMS.registerSimpleItem("cooked_wild_boar",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.9F).build()));
    /** The long, stiff bristles of its back. */
    public static final DeferredItem<Item> BOAR_BRISTLES = ModRegistries.ITEMS.registerSimpleItem("boar_bristles");
    /** A grown boar's curving tusk. */
    public static final DeferredItem<Item> BOAR_TUSK = ModRegistries.ITEMS.registerSimpleItem("boar_tusk");
    /** A grooming brush with a boar-bristle head: stiffer than straw, and it lasts three times as long. */
    public static final DeferredItem<Item> BRISTLE_BRUSH = ModRegistries.ITEMS.register("bristle_brush",
            () -> new CareItem(new Item.Properties().durability(384), "bristle_brush"));

    /** A pair of boar's tusks on a carved oak shield, for the wall. */
    public static final DeferredBlock<AntlerMountBlock> TUSK_MOUNT = ModRegistries.BLOCKS.register("boar_tusk_mount",
            () -> new AntlerMountBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> TUSK_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TUSK_MOUNT);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** Its meat, bristles and tusks, the brush and the mount, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_WILD_BOAR, COOKED_WILD_BOAR, BOAR_BRISTLES, BOAR_TUSK,
            BRISTLE_BRUSH, TUSK_MOUNT_ITEM);

    // --- Tags and tables

    /** What wild boar eat, are won over with and (tame) breed on: root crops, acorn-like nuts and apples. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("wild_boar_food"));
    /** Biomes wild boar roam. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_wild_boar"));
    /** What a wild boar's rooting turns up: {@code reikosfarming:gameplay/wild_boar_rooting}. */
    public static final ResourceKey<LootTable> ROOTING_FINDS = ResourceKey.create(Registries.LOOT_TABLE,
            ReikosFarming.id("gameplay/wild_boar_rooting"));

    private WildBoars() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean raids() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_RAIDS.get() : Config.WILD_BOAR_RAIDS.getDefault();
    }

    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_APPETITE.get() : Config.WILD_BOAR_APPETITE.getDefault();
    }

    public static boolean charges() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_CHARGE.get() : Config.WILD_BOAR_CHARGE.getDefault();
    }

    public static boolean rooting() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_ROOTING.get() : Config.WILD_BOAR_ROOTING.getDefault();
    }

    public static int rootTime() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_ROOT_TIME.get() : Config.WILD_BOAR_ROOT_TIME.getDefault();
    }

    public static double tameChance() {
        return Config.SPEC.isLoaded() ? Config.WILD_BOAR_TAME_CHANCE.get() : Config.WILD_BOAR_TAME_CHANCE.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), WildBoarEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
