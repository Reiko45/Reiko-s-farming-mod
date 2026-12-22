package io.github.reiko45.reikosfarming.bear;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.fruit.StrawberryPlantBlock;
import io.github.reiko45.reikosfarming.hedge.HedgeBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.silk.MulberryBushBlock;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Black bears and grizzly bears: big, hungry wild neighbours with a sweet tooth.
 *
 * <ul>
 *   <li>Black bears live in the forests, grizzlies in the cold north and the mountain meadows. They're out by day and sleep at
 *       night. A bear eats up to {@code bearAppetite} meals a day: it cleans the honey out of any beehive, bee nest or Apiary it
 *       can get to, strips berry bushes ({@code bearRaids}, see {@link BearRaidGoal}), and fishes in the rivers
 *       ({@link BearFishGoal}). A fence keeps it out, and a Farm Dog barks it off.</li>
 *   <li>Where it snows, a bear that has eaten its fill for a few days digs itself a {@link BearDenBlock Bear Den} and sleeps in
 *       it for {@code bearWinterDays} days. A sow may come out with cubs. Wake it early and it's in no mood for company.</li>
 *   <li>A black bear on its own keeps out of people's way. A grizzly, or any sow with cubs, stands up and huffs at anyone who
 *       comes too close: back off then, or it charges ({@code bearsCharge}).</li>
 *   <li>A {@link BearBellItem Bear Bell} jingling as you walk lets bears hear you coming, so they move off first. If one comes
 *       at you all the same, {@link BearSprayItem Bear Spray} sends it (and any other wild raider) running.</li>
 * </ul>
 */
public final class Bears {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Low, contented grunts as it goes about. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRUNT = sound("entity.bear.grunt");
    /** A blowing huff and a clack of the teeth: its warning. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HUFF = sound("entity.bear.huff");
    /** The roar it charges with. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROAR = sound("entity.bear.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.bear.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.bear.death");
    /** The slow, rumbling breath of a sleeping bear. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNORE = sound("entity.bear.snore");
    /** The hiss of a can of Bear Spray. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRAY = sound("item.bear_spray.spray");
    /** The soft jingle of a Bear Bell on the move. */
    public static final DeferredHolder<SoundEvent, SoundEvent> JINGLE = sound("item.bear_bell.jingle");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<BearEntity>> BLACK_BEAR =
            ModRegistries.ENTITY_TYPES.register("black_bear", () -> EntityType.Builder.of(BearEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.15F)
                    .eyeHeight(0.95F)
                    .clientTrackingRange(10)
                    .build("black_bear"));
    public static final DeferredHolder<EntityType<?>, EntityType<BearEntity>> GRIZZLY_BEAR =
            ModRegistries.ENTITY_TYPES.register("grizzly_bear", () -> EntityType.Builder.of(BearEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 1.4F)
                    .eyeHeight(1.15F)
                    .clientTrackingRange(10)
                    .build("grizzly_bear"));

    /** Black, with a black bear's tan muzzle. */
    public static final DeferredItem<DeferredSpawnEggItem> BLACK_BEAR_SPAWN_EGG = ModRegistries.ITEMS.register("black_bear_spawn_egg",
            () -> new DeferredSpawnEggItem(BLACK_BEAR, 0x201D1E, 0xA97B4F, new Item.Properties()));
    /** A grizzly's brown, and the pale tips to its fur. */
    public static final DeferredItem<DeferredSpawnEggItem> GRIZZLY_BEAR_SPAWN_EGG = ModRegistries.ITEMS.register("grizzly_bear_spawn_egg",
            () -> new DeferredSpawnEggItem(GRIZZLY_BEAR, 0x5E4029, 0xC9A877, new Item.Properties()));

    // --- The den

    public static final DeferredBlock<BearDenBlock> DEN = ModRegistries.BLOCKS.register("bear_den",
            () -> new BearDenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(1.5F)
                    .sound(SoundType.ROOTED_DIRT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> DEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DEN);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BearDenBlockEntity>> DEN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bear_den",
                    () -> BlockEntityType.Builder.of(BearDenBlockEntity::new, DEN.get()).build(null));
    /** So bears find the dens round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> DEN_POI = ModRegistries.POI_TYPES.register("bear_den",
            () -> new PoiType(ImmutableSet.copyOf(DEN.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- What they give, and what keeps them off

    public static final DeferredItem<Item> RAW_BEAR = ModRegistries.ITEMS.registerSimpleItem("raw_bear",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_BEAR = ModRegistries.ITEMS.registerSimpleItem("cooked_bear",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F).build()));
    /** A can of hot pepper spray: about a dozen puffs. */
    public static final DeferredItem<BearSprayItem> BEAR_SPRAY = ModRegistries.ITEMS.register("bear_spray",
            () -> new BearSprayItem(new Item.Properties().durability(BearSprayItem.PUFFS)));
    /** A little bell on a strap, to let bears hear you coming. */
    public static final DeferredItem<BearBellItem> BEAR_BELL = ModRegistries.ITEMS.register("bear_bell",
            () -> new BearBellItem(new Item.Properties().stacksTo(1)));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(BLACK_BEAR_SPAWN_EGG, GRIZZLY_BEAR_SPAWN_EGG);
    /** What goes in the creative tab besides the spawn eggs, in order. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_BEAR, COOKED_BEAR, BEAR_SPRAY, BEAR_BELL, DEN_ITEM);

    // --- Tags

    /**
     * Berry plants a bear strips when they're ripe: sweet berries, strawberries, mulberries, hedges, vines (not hops or gourds), and
     * HarvestCraft's berry crops. (One that isn't a crop or a bush this mod knows how to pick is left be.)
     */
    public static final TagKey<Block> BERRIES = BlockTags.create(ReikosFarming.id("bear_berries"));
    /** Ground a bear can dig a den in: earth, gravel and snow. */
    public static final TagKey<Block> DEN_DIGGABLE = BlockTags.create(ReikosFarming.id("bear_den_diggable"));
    /** What a face full of Bear Spray sends running: bears, and the farm's other wild raiders. */
    public static final TagKey<EntityType<?>> SPRAY_REPELS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("bear_spray_repels"));
    /** Biomes each lives wild in. */
    public static final TagKey<Biome> BLACK_BEARS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_black_bears"));
    public static final TagKey<Biome> GRIZZLY_BEARS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_grizzly_bears"));

    /** How much honey there has to be in a hive before a bear bothers with it. */
    public static final int HONEY_WORTH_TAKING = 3;

    private Bears() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean raids() {
        return Config.SPEC.isLoaded() ? Config.BEAR_RAIDS.get() : Config.BEAR_RAIDS.getDefault();
    }

    public static int raidRadius() {
        return Config.SPEC.isLoaded() ? Config.BEAR_RAID_RADIUS.get() : Config.BEAR_RAID_RADIUS.getDefault();
    }

    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.BEAR_APPETITE.get() : Config.BEAR_APPETITE.getDefault();
    }

    public static double catchChance() {
        return Config.SPEC.isLoaded() ? Config.BEAR_CATCH_CHANCE.get() : Config.BEAR_CATCH_CHANCE.getDefault();
    }

    public static boolean charge() {
        return Config.SPEC.isLoaded() ? Config.BEARS_CHARGE.get() : Config.BEARS_CHARGE.getDefault();
    }

    /** How many days a bear sleeps in its den for, 0 for never. */
    public static int winterDays() {
        return Config.SPEC.isLoaded() ? Config.BEAR_WINTER_DAYS.get() : Config.BEAR_WINTER_DAYS.getDefault();
    }

    public static double cubChance() {
        return Config.SPEC.isLoaded() ? Config.BEAR_CUB_CHANCE.get() : Config.BEAR_CUB_CHANCE.getDefault();
    }

    // --- Days

    /** Which day it is, counting from the world's first; it moves on at each dawn. */
    public static long dayOf(Level level) {
        return Math.floorDiv(level.getDayTime(), 24000L);
    }

    /** Whether it's winter all year round at {@code pos}: cold enough for the rain to fall as snow. */
    public static boolean isWintry(Level level, BlockPos pos) {
        return Frost.isCold(level, pos);
    }

    // --- What a bear raids

    /** Whether there's honey worth having in the hive at {@code state}: a beehive, a bee nest or an Apiary. */
    public static boolean isHoneyed(BlockState state) {
        return state.is(BlockTags.BEEHIVES) && state.hasProperty(BeehiveBlock.HONEY_LEVEL)
                && state.getValue(BeehiveBlock.HONEY_LEVEL) >= HONEY_WORTH_TAKING;
    }

    /** Whether {@code state} is a berry plant with ripe berries on it. */
    public static boolean isBerried(BlockState state) {
        if (!state.is(BERRIES)) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) >= 2;
        }
        if (block instanceof StrawberryPlantBlock) {
            return StrawberryPlantBlock.isRipe(state);
        }
        if (block instanceof MulberryBushBlock) {
            return MulberryBushBlock.isRipe(state);
        }
        if (block instanceof HedgeBlock) {
            return HedgeBlock.isRipe(state);
        }
        if (block instanceof GrapeTrellisBlock) {
            VineKind vine = state.getValue(GrapeTrellisBlock.VINE);
            return GrapeTrellisBlock.isRipe(state) && vine != VineKind.HOPS && vine != VineKind.GOURD;
        }
        return block instanceof CropBlock crop && crop.isMaxAge(state);
    }

    /** Whether there's something at {@code state} for a bear to raid. */
    public static boolean isRaidable(BlockState state) {
        return isHoneyed(state) || isBerried(state);
    }

    /**
     * {@code bear} eats what's at {@code pos}: licks a hive clean of its honey (the hive and its bees are left as they were), or
     * strips a plant of its berries (the plant grows more). Returns whether there was anything to eat.
     */
    public static boolean eat(ServerLevel level, BlockPos pos, BearEntity bear) {
        BlockState state = level.getBlockState(pos);
        if (isHoneyed(state)) {
            BlockState emptied = state.setValue(BeehiveBlock.HONEY_LEVEL, 0);
            level.setBlockAndUpdate(pos, emptied);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(bear, emptied));
            level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.NEUTRAL, 1.0F, 0.7F);
            level.playSound(null, pos, SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.NEUTRAL, 0.8F, 1.0F);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_HONEY, pos.getX() + 0.5, pos.getY() + 0.4,
                    pos.getZ() + 0.5, 12, 0.4, 0.2, 0.4, 0.0);
            return true;
        }
        if (!isBerried(state)) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof StrawberryPlantBlock) {
            return StrawberryPlantBlock.pick(level, pos, state, null, Bears::swallow);
        }
        if (block instanceof MulberryBushBlock) {
            return MulberryBushBlock.pick(level, pos, state, null, Bears::swallow);
        }
        if (block instanceof HedgeBlock) {
            return HedgeBlock.pick(level, pos, state, null, Bears::swallow);
        }
        if (block instanceof GrapeTrellisBlock) {
            return GrapeTrellisBlock.harvest(level, pos, state, null, Bears::swallow);
        }
        BlockState stripped = block instanceof CropBlock crop ? crop.getStateForAge(0) : state.setValue(SweetBerryBushBlock.AGE, 1);
        level.setBlock(pos, stripped, Block.UPDATE_CLIENTS);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(bear, stripped));
        return true;
    }

    /** Down the hatch: what a bear picks, it eats on the spot. */
    private static void swallow(ItemStack stack) {
    }

    // --- Dens

    /** The dens within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BearDenBlockEntity> densNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(DEN_POI.getKey()), denPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(denPos -> level.getBlockEntity(denPos) instanceof BearDenBlockEntity den ? den : null)
                .filter(den -> den != null)
                .toList();
    }

    /** Where a bear goes in and comes out of the den at {@code den}: in front of its mouth. */
    public static Vec3 doorOf(BlockPos den, Direction facing) {
        return Vec3.atBottomCenterOf(den).add(facing.getStepX() * 1.4, 0.0, facing.getStepZ() * 1.4);
    }

    /**
     * Whether a bear can dig a den at {@code pos}, its mouth facing {@code facing}: open air (or a little snow, grass and the
     * like) over diggable ground, with room in front for the bear.
     */
    public static boolean canDigDenAt(Level level, BlockPos pos, Direction facing) {
        BlockState at = level.getBlockState(pos);
        if (!level.getBlockState(pos.below()).is(DEN_DIGGABLE) || !level.getFluidState(pos).isEmpty() || !at.canBeReplaced()
                || at.hasBlockEntity()) {
            return false;
        }
        BlockPos front = pos.relative(facing);
        return isOpen(level, front) && isOpen(level, front.above());
    }

    /** Whether there's nothing much in the way at {@code pos}: air, plants or a little snow. */
    static boolean isOpen(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return level.getFluidState(pos).isEmpty() && (state.getCollisionShape(level, pos).isEmpty() || state.canBeReplaced());
    }

    // --- Bells

    /** Whether bears can hear {@code player} coming: carrying a Bear Bell, and not creeping about to keep it quiet. */
    public static boolean canBeHeard(Player player) {
        return !player.isCrouching() && player.getInventory().hasAnyMatching(stack -> stack.is(BEAR_BELL.get()));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BLACK_BEAR.get(), BearEntity.blackBearAttributes().build());
            event.put(GRIZZLY_BEAR.get(), BearEntity.grizzlyBearAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<BearEntity> type : List.of(BLACK_BEAR.get(), GRIZZLY_BEAR.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Bears::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }

    /** Bears spawn where other animals do, and on snowy ground, where grass is hard to come by. */
    private static boolean canSpawn(EntityType<BearEntity> type, net.minecraft.world.level.LevelAccessor level,
            net.minecraft.world.entity.MobSpawnType spawnType, BlockPos pos, net.minecraft.util.RandomSource random) {
        return Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random)
                || level.getBlockState(pos.below()).is(DEN_DIGGABLE) && level.getRawBrightness(pos, 0) > 8;
    }
}
