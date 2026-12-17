package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Soils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Horse Harrow (see {@link HorseHarrowEntity}): a spike-tooth harrow a horse drags over ploughed ground to break up the clods
 * into a fine seedbed. Its item and entity, the config, and what a fine seedbed does: the next crop grown in it comes on faster.
 */
public final class HorseHarrows {
    public static final DeferredItem<HorseImplementItem> ITEM = ModRegistries.ITEMS.register("horse_harrow",
            () -> new HorseImplementItem(new Item.Properties().stacksTo(1), HorseHarrows.ENTITY));

    public static final DeferredHolder<EntityType<?>, EntityType<HorseHarrowEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("horse_harrow", () -> EntityType.Builder.<HorseHarrowEntity>of(HorseHarrowEntity::new, MobCategory.MISC)
                    .sized(2.4F, 0.5F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("horse_harrow"));

    /** How many ripe harvests a fine seedbed lasts: the crop sown in it. */
    public static final int SEEDBED_HARVESTS = 1;

    private HorseHarrows() {
    }

    /** Called from {@link HorsePloughs#register}, so the entries above are added in time. */
    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(HorseHarrows::onCropGrow);
    }

    // ---- config

    /** How many rows wide the strip it harrows is. */
    public static int width() {
        return Config.SPEC.isLoaded() ? Config.HORSE_HARROW_WIDTH.get() : Config.HORSE_HARROW_WIDTH.getDefault();
    }

    /** How much slower an animal walks with the harrow's tines down. */
    public static double drag() {
        return Config.SPEC.isLoaded() ? Config.HORSE_HARROW_DRAG.get() : Config.HORSE_HARROW_DRAG.getDefault();
    }

    /** The chance that a crop on a fine seedbed which fails its growth roll grows anyway. */
    public static double seedbedGrowth() {
        return Config.SPEC.isLoaded() ? Config.SEEDBED_GROWTH_CHANCE.get() : Config.SEEDBED_GROWTH_CHANCE.getDefault();
    }

    // ---- the seedbed

    /** Whether the farmland at {@code soil} is harrowed to a fine seedbed. */
    public static boolean isSeedbed(Level level, BlockPos soil) {
        return Soils.get(level, soil).seedbed() > 0;
    }

    /** Harrows the farmland at {@code soil} to a fine seedbed, for the next crop grown in it. */
    public static void makeSeedbed(Level level, BlockPos soil) {
        Soils.set(level, soil, Soils.get(level, soil).withSeedbed(SEEDBED_HARVESTS));
    }

    /** A crop on a fine seedbed sends its roots down fast: it sometimes grows when it otherwise wouldn't. */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getResult() != CropGrowEvent.Pre.Result.DEFAULT || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos soil = SoilFertilizers.soilUnder(level, event.getPos(), event.getState());
        if (soil != null && isSeedbed(level, soil) && level.getRandom().nextDouble() < seedbedGrowth()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }
}
