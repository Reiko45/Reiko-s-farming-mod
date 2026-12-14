package io.github.reiko45.reikosfarming.chute;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Loading Chute: a wooden chute set in a pen's fence, through which a whole pen of animals walks up into the car mod's
 * Livestock Trailer (or a semi's), or down out of it into the pen. See {@link LoadingChuteBlock} and
 * {@link LoadingChuteBlockEntity}.
 *
 * <p>The trailer itself is Reiko's Car Mod's: the Farm Tractor already tows it on its tow ball. This mod adds its own farm
 * animals to the car mod's {@code reikocars:livestock} tag (ducks, turkeys, geese, quail and rabbits), so they ride in it
 * too.
 */
public final class LoadingChutes {
    public static final DeferredBlock<LoadingChuteBlock> LOADING_CHUTE = ModRegistries.BLOCKS.register("loading_chute",
            () -> new LoadingChuteBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LOADING_CHUTE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LoadingChuteBlockEntity>> BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("loading_chute",
                    () -> BlockEntityType.Builder.of(LoadingChuteBlockEntity::new, LOADING_CHUTE.get()).build(null));

    /**
     * Blocks that close off a pen as a fence does, though they aren't fences: the Loading Chute, which animals can't walk
     * through or jump. A Farm Dog's pens, and a chute's, stop at them.
     */
    public static final TagKey<Block> PEN_BARRIERS = BlockTags.create(ReikosFarming.id("pen_barriers"));

    /** What goes in the creative tab, in order. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(ITEM);

    private LoadingChutes() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Everything is in the deferred registers above.
    }
}
