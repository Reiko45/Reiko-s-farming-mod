package io.github.reiko45.reikosfarming.insect;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Butterflies and fireflies: garden insects drawn to flower beds.
 *
 * <ul>
 *   <li>Butterflies (see {@link ButterflyEntity}) come to flower beds on fine days in warm biomes, in five kinds, and flit from
 *       flower to flower. They pollinate the crops round them as bees do ({@code butterflyPollination}), which also helps
 *       heirloom seed grown there gain Flavor.</li>
 *   <li>Fireflies (see {@link FireflyEntity}) come out on warm, clear nights over flowers and long grass, blinking soft
 *       yellow-green, and are gone by morning.</li>
 *   <li>A Bug Net catches either, whole and well; let them go again where you like (in a greenhouse, say), and they stay.
 *       Three fireflies in a glass bottle make a Firefly Jar, a little lantern that stands or hangs.</li>
 * </ul>
 *
 * <p>They're "misc" mobs, so they never take room from bats or other mobs that spawn by the game's own rules.
 */
public final class GardenInsects {
    public static final DeferredHolder<EntityType<?>, EntityType<ButterflyEntity>> BUTTERFLY =
            ModRegistries.ENTITY_TYPES.register("butterfly", () -> EntityType.Builder.of(ButterflyEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.25F)
                    .eyeHeight(0.12F)
                    .clientTrackingRange(8)
                    .build("butterfly"));
    public static final DeferredHolder<EntityType<?>, EntityType<FireflyEntity>> FIREFLY_ENTITY =
            ModRegistries.ENTITY_TYPES.register("firefly", () -> EntityType.Builder.of(FireflyEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .eyeHeight(0.1F)
                    .clientTrackingRange(8)
                    .build("firefly"));

    /** A monarch's orange and black. */
    public static final DeferredItem<DeferredSpawnEggItem> BUTTERFLY_SPAWN_EGG = ModRegistries.ITEMS.register("butterfly_spawn_egg",
            () -> new DeferredSpawnEggItem(BUTTERFLY, 0xE8821E, 0x231E1A, new Item.Properties()));
    /** A dark little beetle with a glowing tail. */
    public static final DeferredItem<DeferredSpawnEggItem> FIREFLY_SPAWN_EGG = ModRegistries.ITEMS.register("firefly_spawn_egg",
            () -> new DeferredSpawnEggItem(FIREFLY_ENTITY, 0x3B3328, 0xE4F06A, new Item.Properties()));

    // --- Items

    /** Catches butterflies and fireflies. */
    public static final DeferredItem<BugNetItem> BUG_NET = ModRegistries.ITEMS.register("bug_net",
            () -> new BugNetItem(new Item.Properties().durability(128)));

    /** A caught butterfly of each kind. */
    private static final Map<ButterflyKind, DeferredItem<CaughtInsectItem>> BUTTERFLY_ITEMS = new EnumMap<>(ButterflyKind.class);

    static {
        for (ButterflyKind kind : ButterflyKind.values()) {
            BUTTERFLY_ITEMS.put(kind, ModRegistries.ITEMS.register(kind.getSerializedName() + "_butterfly",
                    () -> new CaughtInsectItem(BUTTERFLY, kind, new Item.Properties().stacksTo(16))));
        }
    }

    /** A caught firefly. */
    public static final DeferredItem<CaughtInsectItem> FIREFLY = ModRegistries.ITEMS.register("firefly",
            () -> new CaughtInsectItem(FIREFLY_ENTITY, null, new Item.Properties().stacksTo(16)));

    // --- The Firefly Jar

    public static final DeferredBlock<FireflyJarBlock> FIREFLY_JAR = ModRegistries.BLOCKS.register("firefly_jar",
            () -> new FireflyJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> FireflyJarBlock.LIGHT)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FIREFLY_JAR_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FIREFLY_JAR);

    /** The glow of a firefly in a jar. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREFLY_GLOW =
            ModRegistries.PARTICLE_TYPES.register("firefly_glow", () -> new SimpleParticleType(false));

    // --- Tags

    /** Flowers butterflies come to, feed on and settle on. */
    public static final TagKey<Block> BUTTERFLY_FLOWERS = BlockTags.create(ReikosFarming.id("butterfly_flowers"));
    /** Flowers and long grass fireflies come out over. */
    public static final TagKey<Block> FIREFLY_PLANTS = BlockTags.create(ReikosFarming.id("firefly_plants"));

    private GardenInsects() {
    }

    public static CaughtInsectItem butterflyItem(ButterflyKind kind) {
        return BUTTERFLY_ITEMS.get(kind).get();
    }

    /** The Bug Net, then the butterflies, the firefly and the jar, in the order they go in the creative tab. */
    public static List<DeferredItem<? extends Item>> tabItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        items.add(BUG_NET);
        for (ButterflyKind kind : ButterflyKind.values()) {
            items.add(BUTTERFLY_ITEMS.get(kind));
        }
        items.add(FIREFLY);
        items.add(FIREFLY_JAR_ITEM);
        return items;
    }

    /** The spawn eggs, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(BUTTERFLY_SPAWN_EGG, FIREFLY_SPAWN_EGG);

    /**
     * Whether a butterfly is within {@code radius} blocks of {@code pos}, to pollinate the plant there (when
     * {@code butterflyPollination} is on).
     */
    public static boolean butterflyNear(ServerLevel level, BlockPos pos, int radius) {
        return Config.BUTTERFLY_POLLINATION.get()
                && !level.getEntitiesOfClass(ButterflyEntity.class, new AABB(pos).inflate(radius), ButterflyEntity::isAlive).isEmpty();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BUTTERFLY.get(), GardenInsect.createAttributes().build());
            event.put(FIREFLY_ENTITY.get(), GardenInsect.createAttributes().build());
        });
        NeoForge.EVENT_BUS.addListener(InsectSpawning::onLevelTick);
    }
}
