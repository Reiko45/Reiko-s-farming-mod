package io.github.reiko45.reikosfarming.compost;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The compost heap's upgrades: Manure, which farm animals leave round a Feeding Trough, and the
 * Turning Bin, a wooden drum on a stand that turns crops, scraps and Manure into twice the
 * Fertilizer a Compost Bin makes (see {@link TurningBinBlockEntity}).
 *
 * <p>Manure composts in a Compost Bin, a Worm Composter and the vanilla composter too, like a cake.
 * In a Turning Bin it also heats the batch it's in, which then rots three times as fast.
 */
public final class Composting {
    /** What farm animals leave round a Feeding Trough. It composts, and makes a Turning Bin's batch hot. */
    public static final DeferredItem<Item> MANURE = ModRegistries.ITEMS.register("manure", () -> new Item(new Item.Properties()));

    public static final DeferredBlock<TurningBinBlock> TURNING_BIN = ModRegistries.BLOCKS.register("turning_bin",
            () -> new TurningBinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> TURNING_BIN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TURNING_BIN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TurningBinBlockEntity>> TURNING_BIN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("turning_bin",
                    () -> BlockEntityType.Builder.of(TurningBinBlockEntity::new, TURNING_BIN.get()).build(null));

    /** Grown farm animals that leave Manure round a Feeding Trough: cows, pigs, sheep, goats, horses, chickens and so on. */
    public static final TagKey<EntityType<?>> MAKES_MANURE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("makes_manure"));

    /**
     * What a Turning Bin counts as Manure, making its batch hot: Manure, and Guinea Pig Manure from a Guinea Pig Hutch. Tag
     * {@code reikosfarming:manures}.
     */
    public static final TagKey<Item> MANURES = ItemTags.create(ReikosFarming.id("manures"));

    /** The Turning Bin and Manure, in the order they go in the creative tab (after the Compost Bin). */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(TURNING_BIN_ITEM, MANURE);

    private Composting() {
    }

    /** Chance that each grown farm animal by a Feeding Trough leaves Manure, once a minute. */
    public static double manureChance() {
        return Config.SPEC.isLoaded() ? Config.MANURE_CHANCE.get() : Config.MANURE_CHANCE.getDefault();
    }

    /** Ticks a Turning Bin takes to rot one batch while it's freshly turned and has no Manure in it. */
    public static int turningBinTime() {
        return Math.max(1, Config.SPEC.isLoaded() ? Config.TURNING_BIN_TIME.get() : Config.TURNING_BIN_TIME.getDefault());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Composting::registerCapabilities);
    }

    /** Hoppers and pipes fill a Turning Bin with scraps and Manure and take the Fertilizer out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TURNING_BIN_BLOCK_ENTITY.get(), (bin, side) -> bin.getItemHandler());
    }
}
