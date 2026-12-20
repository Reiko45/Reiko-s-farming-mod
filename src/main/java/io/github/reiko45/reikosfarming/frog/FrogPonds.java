package io.github.reiko45.reikosfarming.frog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Frog ponds: vanilla's frogs, kept by a pond for their legs and for the bugs they eat.
 *
 * <ul>
 *   <li>Frogs breed, and tadpoles grow, on Earthworms as well as slime balls (worms are in {@code minecraft:frog_food}), so a
 *       Worm Composter keeps a frog pond going.</li>
 *   <li>A frog drops a pair of Raw Frog Legs: cooked, fried in the Fryer, or done with garlic butter and parsley as Frog Legs
 *       Provençale.</li>
 *   <li>Frogs eat the bugs off crops near them (see {@link FrogHunting}), and leave the crop alone.</li>
 *   <li>A {@link PondLampBlock Pond Lamp} hung out over the pond lights at dusk and draws moths in for the frogs: tadpoles
 *       under it grow, and frogs come into breeding condition by themselves, until the pond is full.</li>
 * </ul>
 */
public final class FrogPonds {
    // --- Frog legs

    public static final DeferredItem<Item> RAW_FROG_LEGS = food("raw_frog_legs", 2, 0.3F);
    /** Frog legs cooked over a fire or in a furnace: tender, rather like chicken. */
    public static final DeferredItem<Item> COOKED_FROG_LEGS = food("cooked_frog_legs", 6, 0.7F);
    /** Frog legs fried crisp in the Fryer. */
    public static final DeferredItem<Item> FRIED_FROG_LEGS = food("fried_frog_legs", 7, 0.8F);
    /** Frog legs sautéed in garlic butter and scattered with parsley. */
    public static final DeferredItem<Item> FROG_LEGS_PROVENCALE = food("frog_legs_provencale", 10, 0.9F);

    /** What a frog drops: {@code reikosfarming:entities/frog_legs}, added to vanilla's frog loot. */
    public static final ResourceKey<LootTable> FROG_LEGS = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("entities/frog_legs"));

    // --- The lamp

    public static final DeferredBlock<PondLampBlock> POND_LAMP = ModRegistries.BLOCKS.register("pond_lamp",
            () -> new PondLampBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.LANTERN)
                    .lightLevel(state -> state.getValue(PondLampBlock.LIT) ? 15 : 0)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> POND_LAMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(POND_LAMP);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PondLampBlockEntity>> POND_LAMP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pond_lamp",
                    () -> BlockEntityType.Builder.of(PondLampBlockEntity::new, POND_LAMP.get()).build(null));

    /** The lamp, after the Crayfish Hide. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(POND_LAMP_ITEM);
    /** Frog legs and what's made of them, after the shellfish. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RAW_FROG_LEGS, COOKED_FROG_LEGS, FRIED_FROG_LEGS,
            FROG_LEGS_PROVENCALE);

    private FrogPonds() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(FrogHunting::onEntityTick);
    }

    // --- Config

    /** How far to each side a frog looks for bugs on crops; 0 and frogs leave them be. */
    public static int pestRadius() {
        return Config.SPEC.isLoaded() ? Config.FROG_PEST_RADIUS.get() : Config.FROG_PEST_RADIUS.getDefault();
    }

    /** How far to each side of a Pond Lamp its bugs come down. */
    public static int lampRadius() {
        return Config.SPEC.isLoaded() ? Config.POND_LAMP_RADIUS.get() : Config.POND_LAMP_RADIUS.getDefault();
    }

    /** Ticks of darkness between a Pond Lamp's feedings. */
    public static int lampFeedTime() {
        return Config.SPEC.isLoaded() ? Config.POND_LAMP_FEED_TIME.get() : Config.POND_LAMP_FEED_TIME.getDefault();
    }

    /** How many frogs and tadpoles a Pond Lamp's pond holds before its frogs stop breeding. */
    public static int lampMaxFrogs() {
        return Config.SPEC.isLoaded() ? Config.POND_LAMP_MAX_FROGS.get() : Config.POND_LAMP_MAX_FROGS.getDefault();
    }

    /** The chance each feeding that a frog under a Pond Lamp comes into breeding condition. */
    public static double lampBreedChance() {
        return Config.SPEC.isLoaded() ? Config.POND_LAMP_BREED_CHANCE.get() : Config.POND_LAMP_BREED_CHANCE.getDefault();
    }
}
