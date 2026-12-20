package io.github.reiko45.reikosfarming.crayfish;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Crayfish ponds: live crayfish, raised in a pond with Crayfish Hides and caught in Fish Traps.
 *
 * <ul>
 *   <li>Wild {@link CrayfishEntity crayfish} walk the bottom of swamps and rivers; scoop one up in a bucket of water. A
 *       fisherman (once he's an apprentice) or a wandering trader sells a Bucket of Crayfish too.</li>
 *   <li>Let two into a pond with a {@link CrayfishHideBlock Crayfish Hide} on the bottom. They breed on crayfish food (Fish
 *       Food, Earthworms, grain, rice and kelp), fed by hand or from a Fish Feeder by the pond, but only while there's room
 *       under the hides near them: each shelters {@code crayfishPerHide} crayfish, young ones included. Their young grow up
 *       in a day or so, quicker fed by hand.</li>
 *   <li>A Fish Trap set among them catches the pond's own crayfish (each one Raw Crayfish), and always leaves a breeding
 *       pair. With no crayfish of its own about, a trap catches whatever the water holds, as before.</li>
 *   <li>Crayfish cook like fish, boil with a potato, and go with butter and rice into a Crayfish Étouffée.</li>
 * </ul>
 */
public final class CrayfishPonds {
    public static final DeferredHolder<EntityType<?>, EntityType<CrayfishEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("crayfish", () -> EntityType.Builder.of(CrayfishEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.4F, 0.25F)
                    .eyeHeight(0.18F)
                    .clientTrackingRange(4)
                    .build("crayfish"));

    /** A red swamp crayfish's brick red, with its dark claws. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("crayfish_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x9C2F1F, 0x3E1A14, new Item.Properties()));
    /** A live crayfish in a bucket of water, to stock a pond with. */
    public static final DeferredItem<CrayfishBucketItem> CRAYFISH_BUCKET = ModRegistries.ITEMS.register("crayfish_bucket",
            () -> new CrayfishBucketItem(CrayfishBucketItem.properties()));

    // --- The hide

    public static final DeferredBlock<CrayfishHideBlock> CRAYFISH_HIDE = ModRegistries.BLOCKS.register("crayfish_hide",
            () -> new CrayfishHideBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(1.0F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CRAYFISH_HIDE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CRAYFISH_HIDE);
    /** Lets a crayfish find the hides near it without looking through every block. */
    public static final DeferredHolder<PoiType, PoiType> CRAYFISH_HIDE_POI = ModRegistries.POI_TYPES.register("crayfish_hide",
            () -> new PoiType(ImmutableSet.copyOf(CRAYFISH_HIDE.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- The dish

    /** Crayfish tails smothered in butter and served over rice: a filling bowl. */
    public static final DeferredItem<Item> CRAYFISH_ETOUFFEE = ModRegistries.ITEMS.register("crayfish_etouffee",
            () -> new Item(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.8F)
                    .usingConvertsTo(Items.BOWL).build())));

    /** The hide, after the Fish Trap. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CRAYFISH_HIDE_ITEM);
    /** The Bucket of Crayfish, after the buckets of fish. */
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(CRAYFISH_BUCKET);
    /** The spawn egg, after the trout's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The étouffée, after the Crayfish Boil. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CRAYFISH_ETOUFFEE);

    // --- Tags

    /** What crayfish eat and breed on: Fish Food, Earthworms, grain, rice and kelp. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("crayfish_food"));
    /** Biomes wild crayfish live in: swamps and rivers. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_crayfish"));

    // --- Numbers

    /** How far to each side of a crayfish its hides and its neighbours count, in blocks... */
    public static final int SHELTER_RADIUS = 6;
    /** ...and how far up and down. */
    public static final int SHELTER_HEIGHT = 3;
    /** How far to each side of a Fish Trap it catches the pond's crayfish from, in blocks... */
    public static final int TRAP_RADIUS = 5;
    /** ...and how far up and down. */
    public static final int TRAP_HEIGHT = 2;
    /** The chance a young crayfish (or a wild one) comes out bright blue. */
    public static final double BLUE_CHANCE = 0.02;
    /** Emeralds a fisherman asks for a Bucket of Crayfish (with a bucket); a wandering trader asks one more. */
    public static final int PRICE = 2;

    private CrayfishPonds() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), CrayfishEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ENTITY.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.OCEAN_FLOOR, CrayfishEntity::checkCrayfishSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(CrayfishPonds::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(CrayfishPonds::onWandererTrades);
    }

    /** Fishermen sell Buckets of Crayfish once they're apprentices. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(2).add(new BasicItemListing(new ItemStack(Items.EMERALD, PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(CRAYFISH_BUCKET.get()), 8, 10, 0.05F));
        }
    }

    /** Wandering traders sell them too, bucket and all. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(PRICE + 1, new ItemStack(CRAYFISH_BUCKET.get()), 4, 1));
    }

    // --- Shelter

    /** The Crayfish Hides within {@link #SHELTER_RADIUS} of {@code pos} (and {@link #SHELTER_HEIGHT} up or down). */
    public static List<BlockPos> hidesNear(ServerLevel level, BlockPos pos) {
        return level.getPoiManager()
                .findAll(type -> type.is(CRAYFISH_HIDE_POI.getKey()), hide -> inShelterReach(pos, hide), pos, SHELTER_RADIUS + SHELTER_HEIGHT,
                        PoiManager.Occupancy.ANY)
                .filter(hide -> level.getBlockState(hide).getBlock() instanceof CrayfishHideBlock)
                .toList();
    }

    /** The nearest hide to {@code pos} within reach, or null if there's none. */
    @Nullable
    public static BlockPos nearestHide(ServerLevel level, BlockPos pos) {
        return hidesNear(level, pos).stream().min(Comparator.comparingDouble(hide -> hide.distSqr(pos))).orElse(null);
    }

    private static boolean inShelterReach(BlockPos from, BlockPos hide) {
        return Math.abs(hide.getX() - from.getX()) <= SHELTER_RADIUS && Math.abs(hide.getZ() - from.getZ()) <= SHELTER_RADIUS
                && Math.abs(hide.getY() - from.getY()) <= SHELTER_HEIGHT;
    }

    /** How many crayfish the hides near {@code pos} shelter: {@code crayfishPerHide} each. */
    public static int shelterFor(ServerLevel level, BlockPos pos) {
        return hidesNear(level, pos).size() * perHide();
    }

    /** How many crayfish, young ones too, live near {@code pos} (as near as the hides that would shelter them). */
    public static int crayfishNear(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(CrayfishEntity.class, shelterArea(pos), CrayfishEntity::isAlive).size();
    }

    /** Whether the hides near {@code pos} have room for another crayfish: with none, crayfish don't breed. */
    public static boolean hasShelterRoom(ServerLevel level, BlockPos pos) {
        return crayfishNear(level, pos) < shelterFor(level, pos);
    }

    private static AABB shelterArea(BlockPos pos) {
        return new AABB(pos).inflate(SHELTER_RADIUS, SHELTER_HEIGHT, SHELTER_RADIUS);
    }

    // --- Trapping

    /** The grown crayfish in the water round a Fish Trap at {@code trap}, nearest first. */
    public static List<CrayfishEntity> grownNear(ServerLevel level, BlockPos trap) {
        AABB area = new AABB(trap).inflate(TRAP_RADIUS, TRAP_HEIGHT, TRAP_RADIUS);
        List<CrayfishEntity> found = new ArrayList<>(level.getEntitiesOfClass(CrayfishEntity.class, area,
                crayfish -> crayfish.isAlive() && !crayfish.isBaby() && crayfish.level().getFluidState(crayfish.blockPosition()).is(FluidTags.WATER)));
        Vec3 at = Vec3.atCenterOf(trap);
        found.sort(Comparator.comparingDouble(crayfish -> crayfish.distanceToSqr(at)));
        return found;
    }

    /**
     * What a Fish Trap at {@code trap} catches of the pond's own crayfish: the nearest grown one walks in, if more than a
     * breeding pair live round it, and it's what that crayfish gives (Raw Crayfish). It leaves the pond. Empty, with nothing
     * taken, when there are none to spare: the trap then catches whatever the water holds.
     */
    public static List<ItemStack> trapFromPond(ServerLevel level, BlockPos trap) {
        List<CrayfishEntity> grown = grownNear(level, trap);
        if (grown.size() <= PondFishing.BREEDING_PAIR) {
            return List.of();
        }
        CrayfishEntity crayfish = grown.getFirst();
        LootTable table = level.getServer().reloadableRegistries().getLootTable(crayfish.getLootTable());
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, crayfish)
                .withParameter(LootContextParams.ORIGIN, crayfish.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(LootContextParamSets.ENTITY);
        List<ItemStack> drops = new ArrayList<>(table.getRandomItems(params));
        drops.removeIf(ItemStack::isEmpty);
        if (drops.isEmpty()) {
            return List.of();
        }
        level.sendParticles(ParticleTypes.BUBBLE, crayfish.getX(), crayfish.getY() + 0.2, crayfish.getZ(), 5, 0.15, 0.1, 0.15, 0.05);
        crayfish.discard();
        return drops;
    }

    // --- Config

    /** How many crayfish, young ones included, each Crayfish Hide shelters. */
    public static int perHide() {
        return Config.SPEC.isLoaded() ? Config.CRAYFISH_PER_HIDE.get() : Config.CRAYFISH_PER_HIDE.getDefault();
    }
}
