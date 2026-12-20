package io.github.reiko45.reikosfarming.ranch;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.AntlerMountBlock;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Game ranching for the dry plains: mule deer and pronghorn, and the Salt Lick that draws game (and stock) to it.
 *
 * <ul>
 *   <li>Mule deer ({@link MuleDeerEntity}) live on the savanna plateaus and the wooded badlands, grey-brown with a white rump, a
 *       black-tipped tail and huge ears. A wild one keeps away from anyone without food for it in hand, leaps ordinary fences
 *       (it takes a Game Fence to keep one) and, when its herd takes fright, bounds away on all four feet at once, stotting.
 *       Bucks grow forked antlers and shed them every year: two Mule Deer Antlers.</li>
 *   <li>Pronghorn ({@link PronghornEntity}) graze the open savanna in bands: tan and white, the fastest runners there are. They
 *       don't leap fences, but they're the shyest game of all, and the first one to see you flares the white hair of its rump,
 *       which sends the whole band flying. Bucks shed the black sheaths of their pronged horns every year: two Pronghorn Horns.</li>
 *   <li>Both are won over by hand like the other deer ({@code deerTameChance}); only trusting ones breed. Both are happiest in
 *       the heat, give venison and a hide, and are farm stock like elk: fed, herded, cared for, grazing paddocks.</li>
 *   <li>The {@link SaltLickBlock Salt Lick}: a block of salt on a post. Deer, elk, moose, reindeer, pronghorn, bison, yaks,
 *       cattle, sheep, horses and ponies within {@code saltLickReach} walk over for a lick once a day. A lick cheers a kept animal
 *       ({@code care.reikosfarming.reason.salt_lick}); a deer that's had one is twice as easily won over and grows its velvet
 *       antlers twice as fast; and a wild one that's had its salt lets you come twice as close. The salt wears away as they lick
 *       it; a handful of salt builds it back up.</li>
 * </ul>
 */
public final class RangeGame {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> MULE_DEER_AMBIENT = sound("entity.mule_deer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MULE_DEER_HURT = sound("entity.mule_deer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MULE_DEER_DEATH = sound("entity.mule_deer.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRONGHORN_AMBIENT = sound("entity.pronghorn.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRONGHORN_SNORT = sound("entity.pronghorn.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRONGHORN_HURT = sound("entity.pronghorn.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRONGHORN_DEATH = sound("entity.pronghorn.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SALT_LICK_LICK = sound("block.salt_lick.lick");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<MuleDeerEntity>> MULE_DEER =
            ModRegistries.ENTITY_TYPES.register("mule_deer", () -> EntityType.Builder.of(MuleDeerEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.5F)
                    .eyeHeight(1.4F)
                    .clientTrackingRange(10)
                    .build("mule_deer"));
    public static final DeferredHolder<EntityType<?>, EntityType<PronghornEntity>> PRONGHORN =
            ModRegistries.ENTITY_TYPES.register("pronghorn", () -> EntityType.Builder.of(PronghornEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.3F)
                    .eyeHeight(1.2F)
                    .clientTrackingRange(10)
                    .build("pronghorn"));

    /** A mule deer's grey-brown coat and white rump. */
    public static final DeferredItem<DeferredSpawnEggItem> MULE_DEER_SPAWN_EGG = ModRegistries.ITEMS.register("mule_deer_spawn_egg",
            () -> new DeferredSpawnEggItem(MULE_DEER, 0x8C7B6B, 0xEFE9DF, new Item.Properties()));
    /** A pronghorn's tan back and white belly. */
    public static final DeferredItem<DeferredSpawnEggItem> PRONGHORN_SPAWN_EGG = ModRegistries.ITEMS.register("pronghorn_spawn_egg",
            () -> new DeferredSpawnEggItem(PRONGHORN, 0xC08A4E, 0xF4EFE6, new Item.Properties()));

    // --- Antlers and horns

    /** One of a mule deer buck's antlers, shed at the end of his year: a beam that forks, and forks again. */
    public static final DeferredItem<Item> MULE_DEER_ANTLER = ModRegistries.ITEMS.registerSimpleItem("mule_deer_antler", new Item.Properties());
    /** One of a pronghorn buck's horn sheaths, shed at the end of his year: black, curved back at the tip, with one prong forward. */
    public static final DeferredItem<Item> PRONGHORN_HORN = ModRegistries.ITEMS.registerSimpleItem("pronghorn_horn", new Item.Properties());

    /** A pair of mule deer antlers on a carved shield, for the wall. */
    public static final DeferredBlock<AntlerMountBlock> MULE_DEER_ANTLER_MOUNT = ModRegistries.BLOCKS.register("mule_deer_antler_mount",
            () -> new AntlerMountBlock(mountProperties()));
    public static final DeferredItem<BlockItem> MULE_DEER_ANTLER_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MULE_DEER_ANTLER_MOUNT);
    /** A pair of pronghorn horns on a carved shield, for the wall. */
    public static final DeferredBlock<AntlerMountBlock> PRONGHORN_HORN_MOUNT = ModRegistries.BLOCKS.register("pronghorn_horn_mount",
            () -> new AntlerMountBlock(mountProperties()));
    public static final DeferredItem<BlockItem> PRONGHORN_HORN_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PRONGHORN_HORN_MOUNT);

    // --- The Salt Lick

    public static final DeferredBlock<SaltLickBlock> SALT_LICK = ModRegistries.BLOCKS.register("salt_lick",
            () -> new SaltLickBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(1.0F)
                    .sound(SoundType.CALCITE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SALT_LICK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SALT_LICK);
    /** Lets animals find the nearest Salt Lick without searching every block round them. */
    public static final DeferredHolder<PoiType, PoiType> SALT_LICK_POI = ModRegistries.POI_TYPES.register("salt_lick",
            () -> new PoiType(ImmutableSet.copyOf(SALT_LICK.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** When (game time) an animal last licked a Salt Lick; 0 for never. Saved on the animal. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LAST_LICK =
            ModRegistries.ATTACHMENT_TYPES.register("last_salt_lick",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    /** The spawn eggs, after the elk's and moose's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MULE_DEER_SPAWN_EGG, PRONGHORN_SPAWN_EGG);
    /** The antler and horn, after the moose's. */
    public static final List<DeferredItem<? extends Item>> ANTLERS = List.of(MULE_DEER_ANTLER, PRONGHORN_HORN);
    /** The mounts and the Salt Lick, after the moose's mount. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(MULE_DEER_ANTLER_MOUNT_ITEM, PRONGHORN_HORN_MOUNT_ITEM, SALT_LICK_ITEM);

    // --- Tags

    /** What mule deer eat, breed on, follow and are won over with: what fallow deer eat, and dead bush (sagebrush). */
    public static final TagKey<Item> MULE_DEER_FOOD = ItemTags.create(ReikosFarming.id("mule_deer_food"));
    /** What pronghorn eat, breed on, follow and are won over with: wheat, carrots, berries and wildflowers. */
    public static final TagKey<Item> PRONGHORN_FOOD = ItemTags.create(ReikosFarming.id("pronghorn_food"));
    /** Animals that walk to a Salt Lick for a lick once a day. Only animals that move by goals (not goats or camels). */
    public static final TagKey<EntityType<?>> SALT_LICK_VISITORS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("salt_lick_visitors"));
    /** Biomes mule deer live wild in: savanna plateaus, windswept savanna and wooded badlands. */
    public static final TagKey<Biome> MULE_DEER_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_mule_deer"));
    /** Biomes pronghorn live wild in: the savanna, savanna plateaus and windswept savanna. */
    public static final TagKey<Biome> PRONGHORN_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_pronghorn"));

    // --- Numbers

    /** How long a lick lasts an animal, in ticks: a day. */
    public static final long SALT_DAY = 24000L;
    /** How much happier a kept animal is the day it's had a lick. */
    public static final float MOOD_SALT = 8.0F;
    /** How much happier a mule deer or pronghorn is in the heat of the plains. */
    public static final float MOOD_DRY_HEAT = 10.0F;
    /** How much likelier a deer that's had its salt today is to be won over by hand. */
    public static final double SALTED_TAME_BOOST = 2.0;
    /** How much faster a salted buck's velvet grows. */
    public static final int SALTED_VELVET_GROWTH = 2;
    /** How much closer a salted wild one lets you come, as a share of how shy it usually is. */
    public static final float SALTED_SHYNESS = 0.5F;

    private RangeGame() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static BlockBehaviour.Properties mountProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.0F)
                .sound(SoundType.WOOD)
                .noCollission()
                .noOcclusion();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MULE_DEER.get(), MuleDeerEntity.createAttributes().build());
            event.put(PRONGHORN.get(), PronghornEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(MULE_DEER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(PRONGHORN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(RangeGame::onEntityJoinLevel);
    }

    /** Animals that visit Salt Licks go looking for one now and then. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && mob.getType().is(SALT_LICK_VISITORS)) {
            mob.goalSelector.addGoal(LickSaltGoal.PRIORITY, new LickSaltGoal(mob));
        }
    }

    // ---- licks

    /** Whether {@code entity} has had a lick at a Salt Lick in the last day. */
    public static boolean saltedToday(@Nullable Entity entity) {
        if (entity == null || !entity.hasData(LAST_LICK)) {
            return false;
        }
        long last = entity.getData(LAST_LICK);
        return last != 0L && entity.level().getGameTime() - last < SALT_DAY;
    }

    /** The nearest Salt Lick with salt on it within {@code reach} blocks of {@code pos}, if there's one. */
    public static Optional<BlockPos> nearestLick(ServerLevel level, BlockPos pos, int reach) {
        return level.getPoiManager().findClosest(type -> type.is(SALT_LICK_POI.getKey()),
                at -> SaltLickBlock.hasSalt(level.getBlockState(at)), pos, reach, PoiManager.Occupancy.ANY);
    }

    /**
     * {@code animal} has a lick at the Salt Lick at {@code pos}: it's salted for the day, and the salt may wear a little. Returns
     * false if there's no salt there to lick.
     */
    public static boolean lick(Animal animal, BlockPos pos) {
        Level level = animal.level();
        if (!SaltLickBlock.hasSalt(level.getBlockState(pos))) {
            return false;
        }
        animal.setData(LAST_LICK, Math.max(1L, level.getGameTime()));
        SaltLickBlock.wear(level, pos, animal.getRandom());
        level.playSound(null, pos, SALT_LICK_LICK.get(), SoundSource.NEUTRAL, 0.8F, animal.isBaby() ? 1.4F : 1.0F);
        return true;
    }

    // ---- what a lick does

    /**
     * How a day's salt and the weather shift {@code animal}'s mood: a lick cheers anything that's had one, and a mule deer or
     * pronghorn loves the heat of the plains. Added to the mood animal care works out.
     */
    public static float moodShift(Level level, Animal animal) {
        float shift = saltedToday(animal) ? MOOD_SALT : 0.0F;
        if (animal instanceof RangeGameEntity && Yaks.climate(level, animal.blockPosition()) == Yaks.Climate.HOT) {
            shift += MOOD_DRY_HEAT;
        }
        return shift;
    }

    /** The reasons {@link #moodShift} gives, for the care report. */
    public static void addReasons(Level level, Animal animal, List<Component> reasons) {
        if (saltedToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.salt_lick"));
        }
        if (animal instanceof RangeGameEntity && Yaks.climate(level, animal.blockPosition()) == Yaks.Climate.HOT) {
            reasons.add(Component.translatable("care.reikosfarming.reason.warm_air"));
        }
    }

    /** The chance food from your hand wins {@code deer} over: {@code deerTameChance}, twice that the day it's had its salt. */
    public static double tameChance(BigDeerEntity deer) {
        double chance = Deer.tameChance();
        return saltedToday(deer) ? Math.min(1.0, chance * SALTED_TAME_BOOST) : chance;
    }

    /** How many ticks of growth {@code deer}'s antlers get each tick: twice as many for velvet the day it's had its salt. */
    public static int antlerGrowth(BigDeerEntity deer) {
        return deer.getAntlers() == BigDeerEntity.Antlers.VELVET && saltedToday(deer) ? SALTED_VELVET_GROWTH : 1;
    }

    // --- Config

    /** How far a Salt Lick draws animals from, in blocks. */
    public static int saltLickReach() {
        return Config.SPEC.isLoaded() ? Config.SALT_LICK_REACH.get() : Config.SALT_LICK_REACH.getDefault();
    }
}
