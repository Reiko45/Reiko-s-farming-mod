package io.github.reiko45.reikosfarming.alligator;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.item.HintedItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The alligator farm: alligators from the warm swamps, their Nest Mounds, and the leather and meat they give.
 *
 * <ul>
 *   <li>Alligators ({@link AlligatorEntity}) live wild in swamps and mangrove swamps, dark olive (one in fifty white, an albino).
 *       They float with their eyes above the water, bask on sunny banks by day with their jaws open, and go back into the water at
 *       night and in the rain. Leave them be and they leave you be; hurt one (or one of their hatchlings) and they bite.</li>
 *   <li>They eat and breed on raw fish, chicken and rabbit. A male and a female mate, and the female, heavy with eggs, makes for a
 *       {@link NestMoundBlock Nest Mound} nearby and lays three to five Alligator Eggs in it; with none in reach she heaps one up
 *       herself from the mud and plants on a bank. She stays near it and goes for anyone who comes too close while there are eggs in
 *       it ({@code alligatorsGuardNests}).</li>
 *   <li>The eggs hatch only in a Nest Mound, warmed by the rotting plants in it, the sun on it and a warm climate
 *       ({@link MoundWarmth}), after {@code nestMoundHatchTime}. How warm they're kept decides the hatchlings: a hot mound hatches
 *       males, a cool one females, one in between some of each. Feed a mound leaves, grass, ferns or hay to keep it warm
 *       ({@code nestMoundFillTime} for each).</li>
 *   <li>Hatchlings, banded in yellow, take twice as long as other animals to grow up.</li>
 *   <li>A grown alligator leaves a Raw Alligator Hide, which needs no scraping or liming: put it straight into a Tanning Vat of tan
 *       liquor for a Tanned Alligator Hide, and dry that on a Tanning Rack for {@value #LEATHER_PER_HIDE} Alligator Leather. Four of
 *       it make Alligator Leather Boots: tougher than iron boots, and quick through water.</li>
 *   <li>Raw Alligator cooks into an Alligator Steak, or fries into Gator Bites.</li>
 *   <li>A cared-for alligator is happier for a bask in the sun each day, grazes (fishes) as it swims, and is miserable in the
 *       snow.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no alligator, so ours joins its tags: the meat goes in {@code c:rawmeats}.
 */
public final class Alligators {
    /** How much Alligator Leather a Tanned Alligator Hide dries into. */
    public static final int LEATHER_PER_HIDE = 2;
    /** How a cared-for alligator's mood is moved by a bask today, and by the cold. */
    public static final float MOOD_BASKED = 10.0F;
    public static final float MOOD_COLD = -15.0F;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    /** A bull's deep, rumbling bellow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLOW = sound("entity.alligator.bellow");
    /** A long, open-mouthed hiss. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HISS = sound("entity.alligator.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.alligator.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.alligator.death");
    /** A hatchling's high little grunting chirp. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRP = sound("entity.alligator.chirp");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<AlligatorEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("alligator", () -> EntityType.Builder.of(AlligatorEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 0.65F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("alligator"));

    /** A dark olive back and a cream belly. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("alligator_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x34402A, 0xD6CCA0, new Item.Properties()));

    // --- The Nest Mound

    public static final DeferredBlock<NestMoundBlock> NEST_MOUND = ModRegistries.BLOCKS.register("nest_mound",
            () -> new NestMoundBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.6F)
                    .sound(SoundType.MUD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> NEST_MOUND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NEST_MOUND);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NestMoundBlockEntity>> NEST_MOUND_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("nest_mound",
                    () -> BlockEntityType.Builder.of(NestMoundBlockEntity::new, NEST_MOUND.get()).build(null));
    /** So a female heavy with eggs can find a mound nearby. */
    public static final DeferredHolder<PoiType, PoiType> NEST_MOUND_POI = ModRegistries.POI_TYPES.register("nest_mound",
            () -> new PoiType(ImmutableSet.copyOf(NEST_MOUND.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Goods

    /** A long white egg, leathery-shelled. It only hatches in a Nest Mound. */
    public static final DeferredItem<Item> ALLIGATOR_EGG = ModRegistries.ITEMS.register("alligator_egg",
            () -> new HintedItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_ALLIGATOR = ModRegistries.ITEMS.registerSimpleItem("raw_alligator",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ALLIGATOR_STEAK = ModRegistries.ITEMS.registerSimpleItem("alligator_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    /** Battered and fried tail meat, from the Fryer. */
    public static final DeferredItem<Item> GATOR_BITES = ModRegistries.ITEMS.registerSimpleItem("gator_bites",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.9F).build()));
    /** It has no hair to lime off: it goes straight into tan liquor. */
    public static final DeferredItem<Item> RAW_ALLIGATOR_HIDE = ModRegistries.ITEMS.register("raw_alligator_hide",
            () -> new HintedItem(new Item.Properties()));
    public static final DeferredItem<Item> TANNED_ALLIGATOR_HIDE = ModRegistries.ITEMS.register("tanned_alligator_hide",
            () -> new HintedItem(new Item.Properties()));
    public static final DeferredItem<Item> ALLIGATOR_LEATHER = ModRegistries.ITEMS.registerSimpleItem("alligator_leather",
            new Item.Properties());

    /** Tanned alligator: iron boots' protection, a little tougher, mended with Alligator Leather. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ALLIGATOR_LEATHER_MATERIAL = ARMOR_MATERIALS.register("alligator_leather",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 2);
                        defense.put(ArmorItem.Type.LEGGINGS, 5);
                        defense.put(ArmorItem.Type.CHESTPLATE, 6);
                        defense.put(ArmorItem.Type.HELMET, 2);
                        defense.put(ArmorItem.Type.BODY, 5);
                    }),
                    12,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(ALLIGATOR_LEATHER.get()),
                    List.of(new ArmorMaterial.Layer(ReikosFarming.id("alligator_leather"))),
                    1.0F,
                    0.0F));
    public static final DeferredItem<AlligatorBootsItem> ALLIGATOR_LEATHER_BOOTS = ModRegistries.ITEMS.register("alligator_leather_boots",
            () -> new AlligatorBootsItem(ALLIGATOR_LEATHER_MATERIAL, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(18))));

    /** The spawn egg, after the capybara's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Nest Mound, after the frog ponds' blocks. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(NEST_MOUND_ITEM);
    /** The egg and the meat, after the frog legs. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ALLIGATOR_EGG, RAW_ALLIGATOR, ALLIGATOR_STEAK, GATOR_BITES);
    /** The hides and leather, after the tanning goods, and the boots after them. */
    public static final List<DeferredItem<? extends Item>> LEATHER_GOODS = List.of(RAW_ALLIGATOR_HIDE, TANNED_ALLIGATOR_HIDE,
            ALLIGATOR_LEATHER, ALLIGATOR_LEATHER_BOOTS);

    // --- Tags

    /** What alligators eat, breed on and follow: raw fish, chicken and rabbit. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("alligator_food"));
    /** What keeps a Nest Mound warm as it rots: leaves, grass, ferns, vines and hay. */
    public static final TagKey<Item> MOUND_FILLINGS = ItemTags.create(ReikosFarming.id("nest_mound_fillings"));
    /** Biomes alligators live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_alligators"));
    /** What wild alligators spawn on: grass, and the mud, clay and sand of swamp banks. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("alligators_spawnable_on"));
    /** What a female can heap a Nest Mound up on: dirt, grass, mud, clay, sand and moss. */
    public static final TagKey<Block> MOUND_GROUND = BlockTags.create(ReikosFarming.id("nest_mound_ground"));

    private Alligators() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), AlligatorEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Alligators::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    /** Wild alligators spawn on grass, mud, clay or sand, where it's light enough for an animal to spawn. */
    public static boolean checkSpawnRules(EntityType<AlligatorEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNS_ON) && AlligatorEntity.isBrightEnough(level, pos);
    }

    // --- Nest mounds

    /** The Nest Mounds within {@code range} blocks of {@code pos}, nearest first. */
    public static List<BlockPos> moundsNear(ServerLevel level, BlockPos pos, int range) {
        return level.getPoiManager()
                .findAll(type -> type.is(NEST_MOUND_POI.getKey()), mound -> true, pos, range, PoiManager.Occupancy.ANY)
                .filter(mound -> level.getBlockState(mound).getBlock() instanceof NestMoundBlock)
                .sorted(Comparator.comparingDouble(mound -> mound.distSqr(pos)))
                .toList();
    }

    /** The nearest Nest Mound within {@code range} blocks of {@code pos} with room for more eggs, or null. */
    @Nullable
    public static NestMoundBlockEntity moundWithRoom(ServerLevel level, BlockPos pos, int range) {
        for (BlockPos mound : moundsNear(level, pos, range)) {
            if (level.getBlockEntity(mound) instanceof NestMoundBlockEntity nest && nest.room() > 0) {
                return nest;
            }
        }
        return null;
    }

    // --- Care

    /**
     * How an alligator's life moves its mood, for {@link AnimalCare#moodTarget}: happier for a bask in the sun today, and miserable
     * where it's cold enough to snow.
     */
    public static float moodShift(ServerLevel level, Animal animal) {
        if (!(animal instanceof AlligatorEntity alligator)) {
            return 0.0F;
        }
        float shift = alligator.baskedToday() ? MOOD_BASKED : 0.0F;
        if (Yaks.climate(level, alligator.blockPosition()) == Yaks.Climate.COLD) {
            shift += MOOD_COLD;
        }
        return shift;
    }

    /** What an alligator's life does for its mood, for {@link AnimalCare#reasons}. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (!(animal instanceof AlligatorEntity alligator) || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        if (alligator.baskedToday()) {
            reasons.add(Component.translatable("care.reikosfarming.reason.alligator_basked"));
        }
        if (Yaks.climate(level, alligator.blockPosition()) == Yaks.Climate.COLD) {
            reasons.add(Component.translatable("care.reikosfarming.reason.too_cold"));
        }
    }

    // --- Config

    public static int hatchTime() {
        return Config.SPEC.isLoaded() ? Config.NEST_MOUND_HATCH_TIME.get() : Config.NEST_MOUND_HATCH_TIME.getDefault();
    }

    public static int fillTime() {
        return Config.SPEC.isLoaded() ? Config.NEST_MOUND_FILL_TIME.get() : Config.NEST_MOUND_FILL_TIME.getDefault();
    }

    public static boolean guardNests() {
        return Config.SPEC.isLoaded() ? Config.ALLIGATORS_GUARD_NESTS.get() : Config.ALLIGATORS_GUARD_NESTS.getDefault();
    }
}
