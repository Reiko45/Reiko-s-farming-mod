package io.github.reiko45.reikosfarming.muskox;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Musk oxen: shaggy, low-slung herd beasts of the frozen north, with a skirt of long guard hair to the ground over the finest,
 * warmest fiber there is.
 *
 * <ul>
 *   <li>Musk oxen ({@link MuskOxEntity}) roam the snowy plains, the ice spikes and the snowy taiga in herds. They eat wheat (and
 *       barley), and they're farm stock: fed at troughs, herded by the Farm Dog, cared for and grazing paddocks. They're happiest
 *       where it snows, and sulk in the heat.</li>
 *   <li>They stand together ({@code muskOxRing}): hurt one, or let a wolf or a polar bear near the herd, and the grown ones form
 *       a ring round their calves, shoulder to shoulder, horns out, and butt whatever comes close, until it's gone or they calm
 *       down.</li>
 *   <li>Under the guard hair grows qiviut, a soft, fine underwool. Comb it out with a {@link #QIVIUT_COMB Qiviut Comb} for one to
 *       three {@link #QIVIUT Qiviut} (more from a happy musk ox); shears would only cut the guard hair. It grows back in a day
 *       ({@code muskOxQiviutRegrowTime}), twice as fast in the snow and not at all in the heat; left uncombed somewhere mild or
 *       warm, a musk ox sheds it now and then in tufts on the ground.</li>
 *   <li>One Qiviut spins into two Qiviut Yarn, and knitwear from it is the warmest of all: three more warmth a piece.</li>
 * </ul>
 */
public final class MuskOxen {
    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<MuskOxEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("musk_ox", () -> EntityType.Builder.of(MuskOxEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 1.4F)
                    .eyeHeight(1.05F)
                    .clientTrackingRange(10)
                    .build("musk_ox"));

    /** Dark brown guard hair, a pale saddle. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("musk_ox_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x34261C, 0xC8B79A, new Item.Properties()));

    // --- Qiviut

    /** The soft underwool combed out from under a musk ox's guard hair. */
    public static final DeferredItem<Item> QIVIUT = ModRegistries.ITEMS.registerSimpleItem("qiviut");
    /** A fine-toothed bone comb, to comb the qiviut out of a musk ox. */
    public static final DeferredItem<QiviutCombItem> QIVIUT_COMB = ModRegistries.ITEMS.register("qiviut_comb",
            () -> new QiviutCombItem(new Item.Properties().durability(128)));

    /** The spawn egg, after the ox's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The qiviut and the comb, after the bison's goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(QIVIUT, QIVIUT_COMB);

    // --- Tags

    /** What musk oxen eat, breed on and follow: wheat, and barley where there is any. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("musk_ox_food"));
    /** What wild musk oxen spawn on: grass, and snow. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("musk_ox_spawnable_on"));
    /** Biomes musk oxen roam wild in: the snowy plains, the ice spikes and the snowy taiga. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_musk_oxen"));
    /** What makes a herd ring up as soon as it comes near: wolves (wild ones) and polar bears. */
    public static final TagKey<EntityType<?>> PREDATORS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("musk_ox_predators"));

    /** The colour of qiviut, and of the yarn and knitwear from it: a soft greyish brown. */
    public static final int NATURAL_QIVIUT_COLOR = 0x8E7C69;
    /** How much Qiviut Yarn one Qiviut spins into. */
    public static final int YARN_PER_QIVIUT = 2;

    private MuskOxen() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), MuskOxEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        MuskOxEntity::checkMuskOxSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    // --- Config

    public static boolean rings() {
        return Config.SPEC.isLoaded() ? Config.MUSK_OX_RING.get() : Config.MUSK_OX_RING.getDefault();
    }

    public static int qiviutRegrowTime() {
        return Config.SPEC.isLoaded() ? Config.MUSK_OX_QIVIUT_REGROW_TIME.get() : Config.MUSK_OX_QIVIUT_REGROW_TIME.getDefault();
    }
}
