package io.github.reiko45.reikosfarming.smallhunter;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.BearEntity;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Small animals with a big opinion of themselves: weasels, wolverines and red pandas.
 *
 * <ul>
 *   <li>A {@link WeaselEntity weasel} lives by a pile of Firewood, keeps the mice down round it, and takes an egg now and then. Stack
 *       some near a food store and one may move in ({@code weaselArrivalChance} a minute).</li>
 *   <li>A {@link WolverineEntity wolverine} sees off animals ten times its size, and helps itself to racks of meat. Fed, it does the first
 *       and not the second, round your farm, for a few days.</li>
 *   <li>A {@link RedPandaEntity red panda} eats bamboo leaves, and shoots come up where it's been. It can be tamed.</li>
 * </ul>
 */
public final class SmallHunters {
    /** How often weasels look for a new woodpile, in ticks, and how close to a store it has to be. */
    public static final int ARRIVAL_INTERVAL = 1200;
    public static final int PILE_SEARCH = 10;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A weasel's chitter: a quick, dry trill. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WEASEL_CHITTER = sound("entity.weasel.chitter");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEASEL_HURT = sound("entity.weasel.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WEASEL_DEATH = sound("entity.weasel.death");
    /** A wolverine going about its business: snuffles and grunts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WOLVERINE_GRUNT = sound("entity.wolverine.grunt");
    /** A wolverine that means it: a deep, rasping growl. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WOLVERINE_GROWL = sound("entity.wolverine.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> WOLVERINE_HURT = sound("entity.wolverine.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WOLVERINE_DEATH = sound("entity.wolverine.death");
    /** A red panda's twitter: a soft, high "huh-quack". */
    public static final DeferredHolder<SoundEvent, SoundEvent> RED_PANDA_TWITTER = sound("entity.red_panda.twitter");
    /** A red panda trying to be frightening: a huff through the nose. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RED_PANDA_HUFF = sound("entity.red_panda.huff");
    public static final DeferredHolder<SoundEvent, SoundEvent> RED_PANDA_HURT = sound("entity.red_panda.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RED_PANDA_DEATH = sound("entity.red_panda.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<WeaselEntity>> WEASEL =
            ModRegistries.ENTITY_TYPES.register("weasel", () -> EntityType.Builder.of(WeaselEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.35F)
                    .eyeHeight(0.28F)
                    .clientTrackingRange(10)
                    .build("weasel"));
    public static final DeferredHolder<EntityType<?>, EntityType<WolverineEntity>> WOLVERINE =
            ModRegistries.ENTITY_TYPES.register("wolverine", () -> EntityType.Builder.of(WolverineEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 0.7F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("wolverine"));
    public static final DeferredHolder<EntityType<?>, EntityType<RedPandaEntity>> RED_PANDA =
            ModRegistries.ENTITY_TYPES.register("red_panda", () -> EntityType.Builder.of(RedPandaEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.65F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("red_panda"));

    /** A weasel's chestnut back and cream belly. */
    public static final DeferredItem<DeferredSpawnEggItem> WEASEL_SPAWN_EGG = ModRegistries.ITEMS.register("weasel_spawn_egg",
            () -> new DeferredSpawnEggItem(WEASEL, 0x8A5530, 0xF3E9D2, new Item.Properties()));
    /** A wolverine's dark coat and pale stripe. */
    public static final DeferredItem<DeferredSpawnEggItem> WOLVERINE_SPAWN_EGG = ModRegistries.ITEMS.register("wolverine_spawn_egg",
            () -> new DeferredSpawnEggItem(WOLVERINE, 0x3E2A1E, 0xC79E69, new Item.Properties()));
    /** A red panda's rusty coat and black legs. */
    public static final DeferredItem<DeferredSpawnEggItem> RED_PANDA_SPAWN_EGG = ModRegistries.ITEMS.register("red_panda_spawn_egg",
            () -> new DeferredSpawnEggItem(RED_PANDA, 0xB4501F, 0x241612, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(WEASEL_SPAWN_EGG, WOLVERINE_SPAWN_EGG, RED_PANDA_SPAWN_EGG);

    /** So weasels find the woodpiles round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> WOODPILE_POI = ModRegistries.POI_TYPES.register("woodpile",
            () -> new PoiType(ImmutableSet.copyOf(Woodlot.FIREWOOD_PILE.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Tags

    /** What a weasel lives by: a pile of Firewood. */
    public static final TagKey<Block> WEASEL_HOMES = BlockTags.create(ReikosFarming.id("weasel_homes"));
    /** What a weasel hunts: mice and rabbits. */
    public static final TagKey<EntityType<?>> WEASEL_PREY = entityTag("weasel_prey");
    /** What a weasel eats from your hand, breeds on and goes into a Live Trap for: eggs, raw chicken and rabbit. */
    public static final TagKey<Item> WEASEL_FOOD = ItemTags.create(ReikosFarming.id("weasel_food"));
    /** What a wolverine sees off: coyotes, bobcats, wolves, foxes, bears and the like. */
    public static final TagKey<EntityType<?>> WOLVERINE_SEES_OFF = entityTag("wolverine_sees_off");
    /** What a wolverine eats, from your hand or your racks: raw, cooked and dried meat. */
    public static final TagKey<Item> WOLVERINE_FOOD = ItemTags.create(ReikosFarming.id("wolverine_food"));
    /** The stores a wolverine takes meat from: drying and curing racks. */
    public static final TagKey<Block> WOLVERINE_RAIDS = BlockTags.create(ReikosFarming.id("wolverine_raids"));
    /** What a red panda eats: bamboo. */
    public static final TagKey<Item> RED_PANDA_FOOD = ItemTags.create(ReikosFarming.id("red_panda_food"));
    /** What a red panda's afraid of. */
    public static final TagKey<EntityType<?>> RED_PANDA_THREATS = entityTag("red_panda_threats");
    /** Biomes each lives wild in. */
    public static final TagKey<Biome> WEASELS_SPAWN_IN = biomeTag("spawns_weasels");
    public static final TagKey<Biome> WOLVERINES_SPAWN_IN = biomeTag("spawns_wolverines");
    public static final TagKey<Biome> RED_PANDAS_SPAWN_IN = biomeTag("spawns_red_pandas");

    /** What a wolverine digs up for somebody it's staying with. */
    public static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/wolverine_finds"));

    private SmallHunters() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entityTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomeTag(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    /** How far round its woodpile a weasel keeps the mice down, 0 for not at all. */
    public static int weaselRadius() {
        return Config.SPEC.isLoaded() ? Config.WEASEL_RADIUS.get() : Config.WEASEL_RADIUS.getDefault();
    }

    public static double weaselArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.WEASEL_ARRIVAL_CHANCE.get() : Config.WEASEL_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean weaselsTakeEggs() {
        return Config.SPEC.isLoaded() ? Config.WEASELS_TAKE_EGGS.get() : Config.WEASELS_TAKE_EGGS.getDefault();
    }

    public static boolean wolverinesRaidMeat() {
        return Config.SPEC.isLoaded() ? Config.WOLVERINES_RAID_MEAT.get() : Config.WOLVERINES_RAID_MEAT.getDefault();
    }

    public static int wolverineTrustDays() {
        return Config.SPEC.isLoaded() ? Config.WOLVERINE_TRUST_DAYS.get() : Config.WOLVERINE_TRUST_DAYS.getDefault();
    }

    public static double redPandaShootChance() {
        return Config.SPEC.isLoaded() ? Config.RED_PANDA_SHOOT_CHANCE.get() : Config.RED_PANDA_SHOOT_CHANCE.getDefault();
    }

    // --- Stores

    /** The stores (block entities) {@code wanted} within {@code radius} blocks across, and 4 up or down, of {@code at}, nearest first. */
    public static List<BlockPos> storesNear(ServerLevel level, BlockPos at, int radius, Predicate<BlockEntity> wanted) {
        List<BlockPos> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(at.getX() - radius); x <= SectionPos.blockToSectionCoord(at.getX() + radius); x++) {
            for (int z = SectionPos.blockToSectionCoord(at.getZ() - radius); z <= SectionPos.blockToSectionCoord(at.getZ() + radius); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity store : chunk.getBlockEntities().values()) {
                    BlockPos pos = store.getBlockPos();
                    int dx = pos.getX() - at.getX();
                    int dz = pos.getZ() - at.getZ();
                    if (dx * dx + dz * dz <= radius * radius && Math.abs(pos.getY() - at.getY()) <= 4 && wanted.test(store)) {
                        found.add(pos.immutable());
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        return found;
    }

    /**
     * One piece of meat out of the store at {@code pos}, as a hopper would get it, or nothing if there's none to be had. With
     * {@code simulate} it stays where it is.
     */
    public static ItemStack takeMeat(ServerLevel level, BlockPos pos, boolean simulate) {
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        if (items == null) {
            return ItemStack.EMPTY;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (items.extractItem(slot, 1, true).is(WOLVERINE_FOOD)) {
                return items.extractItem(slot, 1, simulate);
            }
        }
        return ItemStack.EMPTY;
    }

    // --- Weasels

    /** Whether a weasel would hunt {@code entity}: a mouse, or (unless {@code predatorsHunt} is off) a rabbit, that isn't named or a pet. */
    public static boolean isWeaselPrey(LivingEntity entity) {
        if (!entity.isAlive() || !entity.getType().is(WEASEL_PREY) || entity.isInvulnerable() || entity.isInWater() || entity.isPassenger()
                || Predators.spareNamed() && entity.hasCustomName() || entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return false;
        }
        return Predators.hunt() || entity.getType() == Mice.ENTITY.get();
    }

    /** The woodpiles a weasel could live by within {@code radius} blocks of {@code pos}. */
    public static List<BlockPos> weaselHomesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager().findAll(type -> type.is(WOODPILE_POI.getKey()), found -> true, pos, radius, PoiManager.Occupancy.ANY)
                .filter(found -> level.getBlockState(found).is(WEASEL_HOMES)).toList();
    }

    /** The weasels living within {@code weaselRadius} blocks of {@code pos}. */
    public static List<WeaselEntity> weaselsWatching(Level level, BlockPos pos) {
        int radius = weaselRadius();
        return radius <= 0 ? List.of() : level.getEntitiesOfClass(WeaselEntity.class, new AABB(pos).inflate(radius * 2.0, 12.0, radius * 2.0),
                weasel -> weasel.isAlive() && !weasel.isBaby() && weasel.home() != null && weasel.home().distSqr(pos) <= (double) radius * radius);
    }

    /** Whether a weasel's scent keeps mice from moving in at {@code pos}. */
    public static boolean weaselWatches(ServerLevel level, BlockPos pos) {
        return !weaselsWatching(level, pos).isEmpty();
    }

    /** Once a minute: with {@code weaselArrivalChance}, a weasel moves into a woodpile near a food store near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || weaselRadius() <= 0) {
            return;
        }
        double chance = weaselArrivalChance();
        if (chance <= 0.0) {
            return;
        }
        RandomSource random = level.getRandom();
        for (BlockPos store : Mice.storesNearPlayers(level)) {
            if (random.nextDouble() < chance && !weaselWatches(level, store)) {
                weaselHomesNear(level, store, PILE_SEARCH).stream().findFirst().ifPresent(pile -> moveIn(level, pile, random));
            }
        }
    }

    /** A weasel comes to live by the woodpile at {@code pile}. Returns it, or null if there's no room for one there. */
    @Nullable
    public static WeaselEntity moveIn(ServerLevel level, BlockPos pile, RandomSource random) {
        for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            BlockPos spot = pile.relative(side);
            if (!level.getFluidState(spot).isEmpty() || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)
                    || !level.noCollision(WEASEL.get().getSpawnAABB(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5))) {
                continue;
            }
            WeaselEntity weasel = WEASEL.get().create(level);
            if (weasel == null) {
                return null;
            }
            weasel.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            weasel.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            weasel.setBaby(false);
            weasel.setHome(pile);
            level.addFreshEntity(weasel);
            return weasel;
        }
        return null;
    }

    // --- Wolverines

    /** Whether a wolverine won't have {@code mob} about: one of {@link #WOLVERINE_SEES_OFF} that isn't somebody's pet. */
    public static boolean isSeenOffByWolverines(Mob mob) {
        return mob.isAlive() && mob.getType().is(WOLVERINE_SEES_OFF) && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null);
    }

    /** Whether {@code mob}'s running from something already, or lying low after it. */
    public static boolean isOnTheRun(Mob mob) {
        if (mob instanceof PredatorEntity predator) {
            return predator.isFleeing();
        }
        if (mob instanceof BearEntity bear) {
            return bear.isFleeing();
        }
        if (mob instanceof NightCritter critter) {
            return critter.isFleeing();
        }
        long scared = Herding.lastScared(mob);
        return scared != Long.MIN_VALUE && mob.level().getGameTime() - scared < 200;
    }

    /** {@code mob} thinks better of it, and runs from {@code from}. */
    public static void seeOff(Mob mob, Vec3 from) {
        mob.setTarget(null);
        if (mob instanceof PredatorEntity predator) {
            predator.seeOff(from);
        } else if (mob instanceof BearEntity bear) {
            bear.spray(from); // as good as a face full of Bear Spray
        } else if (mob instanceof NightCritter critter) {
            critter.startle(from, NightCritter.FLEE_TIME * 2);
        } else if (mob instanceof PathfinderMob other) {
            Herding.scare(other, from);
        }
    }

    /** What {@code wolverine} digs up: a roll of {@link #FINDS}. */
    public static List<ItemStack> finds(ServerLevel level, WolverineEntity wolverine) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(FINDS);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, wolverine.position())
                .withParameter(LootContextParams.THIS_ENTITY, wolverine)
                .create(LootContextParamSets.GIFT);
        return table.getRandomItems(params);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(WEASEL.get(), WeaselEntity.createAttributes().build());
            event.put(WOLVERINE.get(), WolverineEntity.createAttributes().build());
            event.put(RED_PANDA.get(), RedPandaEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(WEASEL.get(), WOLVERINE.get(), RED_PANDA.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(SmallHunters::onLevelTick);
    }
}
