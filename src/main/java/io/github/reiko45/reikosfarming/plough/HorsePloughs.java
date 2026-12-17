package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Horse Plough (see {@link HorsePloughEntity}): a walking plough a horse, donkey, mule or camel pulls on its traces, to break
 * ground into farmland before there's a Farm Tractor. Its item and entity, and the config. What it shares with the Horse Harrow
 * and Horse Seeder is in {@link HorseImplements}; this registers those too.
 */
public final class HorsePloughs {
    /** The animals that can pull a Horse Plough (and the other horse-drawn tools): by default the ones that pull a Farm Wagon. */
    public static final TagKey<EntityType<?>> PULLERS = HorseImplements.PULLERS;
    /** The slower pace of an animal leaning into the traces while the share's in the ground. */
    public static final ResourceLocation DRAG = HorseImplements.DRAG;
    /** How many blocks of ground a new share ploughs before it's worn blunt (unless {@code horsePloughWear} is below 1). */
    public static final int SHARE_LIFE = 1024;

    public static final DeferredItem<HorsePloughItem> ITEM = ModRegistries.ITEMS.register("horse_plough",
            () -> new HorsePloughItem(new Item.Properties().durability(SHARE_LIFE)));

    public static final DeferredHolder<EntityType<?>, EntityType<HorsePloughEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("horse_plough", () -> EntityType.Builder.<HorsePloughEntity>of(HorsePloughEntity::new, MobCategory.MISC)
                    .sized(1.2F, 0.9F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("horse_plough"));

    private HorsePloughs() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above (and the harrow's and seeder's) are added in time. */
    public static void register(IEventBus modEventBus) {
        HorseImplements.register();
        HorseHarrows.register(modEventBus);
        HorseSeeders.register(modEventBus);
    }

    // ---- config

    /** How many rows wide the strip it ploughs is: the row it's in, then the next to its right, then the next to its left. */
    public static int width() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_WIDTH.get() : Config.HORSE_PLOUGH_WIDTH.getDefault();
    }

    /** How much slower an animal walks with the share in the ground: 0.3 is three tenths slower. */
    public static double drag() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_DRAG.get() : Config.HORSE_PLOUGH_DRAG.getDefault();
    }

    /** The chance that ploughing a block wears the share: 1 wears it every block, 0 never. */
    public static double wear() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_WEAR.get() : Config.HORSE_PLOUGH_WEAR.getDefault();
    }

    // ---- animals at the plough

    /** Whether {@code animal} is pulling a Horse Plough with its share in the ground: hard work, that makes it hungry. */
    public static boolean isPloughing(Entity animal) {
        if (!animal.getType().is(PULLERS)) {
            return false;
        }
        HorsePloughEntity plough = HorsePloughEntity.of(animal);
        return plough != null && plough.isLowered();
    }

    /** Hitches the plough in {@code stack} to {@code animal}, if it can pull one and isn't pulling anything already. */
    public static boolean hitch(Mob animal, Player player, ItemStack stack) {
        return HorseImplements.hitch(animal, player, stack);
    }
}
