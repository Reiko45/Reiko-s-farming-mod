package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Six pet breeds of cat. None of them lives in the wild: they're born to tame cats, sold as kittens by the wandering trader, and breed
 * true (see {@link PetBreeding}). All of them are cats, and do whatever cats do; and each has something of its own:
 *
 * <ul>
 *   <li>{@link MaineCoonEntity Maine Coon}: keeps mice away from twice as far.</li>
 *   <li>{@link SiameseEntity Siamese}: its points darken in the cold; yowls when monsters come for you, and they glow.</li>
 *   <li>{@link PersianEntity Persian}: brushed for its Cat Fluff, that stuffs quilts and pillows.</li>
 *   <li>{@link SphynxEntity Sphynx}: curls up by the fire, wears a Cat Sweater, and keeps you warm.</li>
 *   <li>{@link BengalEntity Bengal}: catches you fish.</li>
 *   <li>{@link ScottishFoldEntity Scottish Fold}: sits like a little Buddha, and has presents for you in the morning.</li>
 * </ul>
 */
public final class PetCats {
    /** The colour of a Cat Sweater that hasn't any: undyed wool. */
    public static final int SWEATER_COLOR = 0xFFE9E4D8;

    // --- The cats

    public static final DeferredHolder<EntityType<?>, EntityType<MaineCoonEntity>> MAINE_COON = cat("maine_coon", MaineCoonEntity::new, 0.7F, 0.85F, 0.7F);
    public static final DeferredHolder<EntityType<?>, EntityType<SiameseEntity>> SIAMESE = cat("siamese", SiameseEntity::new, 0.55F, 0.7F, 0.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<PersianEntity>> PERSIAN = cat("persian", PersianEntity::new, 0.6F, 0.65F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<SphynxEntity>> SPHYNX = cat("sphynx", SphynxEntity::new, 0.55F, 0.7F, 0.6F);
    public static final DeferredHolder<EntityType<?>, EntityType<BengalEntity>> BENGAL = cat("bengal", BengalEntity::new, 0.6F, 0.75F, 0.62F);
    public static final DeferredHolder<EntityType<?>, EntityType<ScottishFoldEntity>> SCOTTISH_FOLD =
            cat("scottish_fold", ScottishFoldEntity::new, 0.6F, 0.7F, 0.55F);

    public static final DeferredItem<DeferredSpawnEggItem> MAINE_COON_SPAWN_EGG = egg("maine_coon", MAINE_COON, 0x7A5636, 0x2E211A);
    public static final DeferredItem<DeferredSpawnEggItem> SIAMESE_SPAWN_EGG = egg("siamese", SIAMESE, 0xEFE3CE, 0x4A3228);
    public static final DeferredItem<DeferredSpawnEggItem> PERSIAN_SPAWN_EGG = egg("persian", PERSIAN, 0xF7F4EE, 0xE08A3A);
    public static final DeferredItem<DeferredSpawnEggItem> SPHYNX_SPAWN_EGG = egg("sphynx", SPHYNX, 0xE3B3A2, 0x7FB9A0);
    public static final DeferredItem<DeferredSpawnEggItem> BENGAL_SPAWN_EGG = egg("bengal", BENGAL, 0xC98B4A, 0x35211A);
    public static final DeferredItem<DeferredSpawnEggItem> SCOTTISH_FOLD_SPAWN_EGG = egg("scottish_fold", SCOTTISH_FOLD, 0x8B95A3, 0xE0A23C);

    // --- What goes with them

    public static final DeferredItem<Item> CAT_FLUFF = ModRegistries.ITEMS.registerSimpleItem("cat_fluff");
    public static final DeferredItem<CatSweaterItem> CAT_SWEATER = ModRegistries.ITEMS.register("cat_sweater",
            () -> new CatSweaterItem(new Item.Properties().stacksTo(16)));
    /** What a Scottish Fold finds you in the night. */
    public static final ResourceKey<LootTable> FOLD_GIFTS = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/scottish_fold_present"));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MAINE_COON_SPAWN_EGG, SIAMESE_SPAWN_EGG, PERSIAN_SPAWN_EGG,
            SPHYNX_SPAWN_EGG, BENGAL_SPAWN_EGG, SCOTTISH_FOLD_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CAT_FLUFF, CAT_SWEATER);
    /** Every breed of them. */
    public static final List<DeferredHolder<EntityType<?>, ? extends EntityType<? extends PetCatEntity>>> BREEDS = List.of(MAINE_COON, SIAMESE,
            PERSIAN, SPHYNX, BENGAL, SCOTTISH_FOLD);

    private PetCats() {
    }

    private static <T extends PetCatEntity> DeferredHolder<EntityType<?>, EntityType<T>> cat(String name, EntityType.EntityFactory<T> factory,
            float width, float height, float eyes) {
        return ModRegistries.ENTITY_TYPES.register(name,
                () -> EntityType.Builder.of(factory, MobCategory.CREATURE).sized(width, height).eyeHeight(eyes).clientTrackingRange(8).build(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, DeferredHolder<EntityType<?>, ? extends EntityType<? extends PetCatEntity>> type,
            int shell, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    // --- Settings

    public static int maineCoonGuardRadius() {
        return Config.SPEC.isLoaded() ? Config.MAINE_COON_GUARD_RADIUS.get() : Config.MAINE_COON_GUARD_RADIUS.getDefault();
    }

    public static int siameseWarningRadius() {
        return Config.SPEC.isLoaded() ? Config.SIAMESE_WARNING_RADIUS.get() : Config.SIAMESE_WARNING_RADIUS.getDefault();
    }

    public static int catFluffTime() {
        return Config.SPEC.isLoaded() ? Config.CAT_FLUFF_TIME.get() : Config.CAT_FLUFF_TIME.getDefault();
    }

    public static int bengalFishTime() {
        return Config.SPEC.isLoaded() ? Config.BENGAL_FISH_TIME.get() : Config.BENGAL_FISH_TIME.getDefault();
    }

    public static double foldGiftChance() {
        return Config.SPEC.isLoaded() ? Config.FOLD_GIFT_CHANCE.get() : Config.FOLD_GIFT_CHANCE.getDefault();
    }

    // --- The morning after

    /** {@code player} wakes from a whole night's sleep: one Scottish Fold of theirs near the bed may have a present for them. */
    public static boolean wakeWithFolds(ServerLevel level, Player player) {
        for (ScottishFoldEntity fold : level.getEntitiesOfClass(ScottishFoldEntity.class, player.getBoundingBox().inflate(ScottishFoldEntity.GIFT_RANGE),
                fold -> fold.isTame() && !fold.isBaby() && player.getUUID().equals(fold.getOwnerUUID()))) {
            if (level.getRandom().nextDouble() < foldGiftChance()) {
                fold.givePresent(level, player);
                return true; // one's enough: a houseful of them doesn't bury you
            }
        }
        return false;
    }

    /** A night slept through ends for everyone at once, and not with leaving the bed ({@code wakeImmediately} and {@code updateLevel} both false). */
    private static void onWakeUp(PlayerWakeUpEvent event) {
        if (!event.wakeImmediately() && !event.updateLevel() && event.getEntity().level() instanceof ServerLevel level) {
            wakeWithFolds(level, event.getEntity());
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MAINE_COON.get(), MaineCoonEntity.createAttributes().build());
            event.put(SIAMESE.get(), SiameseEntity.createAttributes().build());
            event.put(PERSIAN.get(), PersianEntity.createAttributes().build());
            event.put(SPHYNX.get(), SphynxEntity.createAttributes().build());
            event.put(BENGAL.get(), BengalEntity.createAttributes().build());
            event.put(SCOTTISH_FOLD.get(), ScottishFoldEntity.createAttributes().build());
        });
        NeoForge.EVENT_BUS.addListener(PlayerWakeUpEvent.class, PetCats::onWakeUp);
        PetBreeding.register();
    }
}
