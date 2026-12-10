package io.github.reiko45.reikosfarming.bees;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Bees: the Apiary, and what it takes for vanilla bees to treat it as a beehive.
 *
 * <p>The Apiary is a real beehive to the game: it uses the vanilla beehive block entity (added to
 * its valid blocks below), it is in {@code #minecraft:beehives}, and its point of interest is in
 * {@code #minecraft:bee_home}, so bees find it, live in it and fill it with honey on their own.
 * How bees help crops grow is in {@link Pollination}.
 */
public final class Bees {
    public static final DeferredBlock<ApiaryBlock> APIARY = ModRegistries.BLOCKS.register("apiary",
            () -> new ApiaryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(0.6F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    /** Like the vanilla beehive item, it carries a list of bees (empty when crafted). */
    public static final DeferredItem<BlockItem> APIARY_ITEM = ModRegistries.ITEMS.register("apiary",
            () -> new BlockItem(APIARY.get(), new Item.Properties().component(DataComponents.BEES, List.of())));

    /** Lets bees looking for a home find Apiaries, like they find beehives. In {@code #minecraft:bee_home}. */
    public static final DeferredHolder<PoiType, PoiType> APIARY_POI = ModRegistries.POI_TYPES.register("apiary",
            () -> new PoiType(ImmutableSet.copyOf(APIARY.get().getStateDefinition().getPossibleStates()), 0, 1));

    private Bees() {
    }

    /** Called while the mod loads, so the Apiary is registered with everything else. */
    public static void bootstrap() {
    }

    /** Lets the vanilla beehive block entity live in an Apiary. */
    public static void addApiaryToBeehives(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.BEEHIVE, APIARY.get());
    }
}
