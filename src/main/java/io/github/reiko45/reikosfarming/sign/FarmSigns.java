package io.github.reiko45.reikosfarming.sign;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Sign: a board at the head of a row, or hung over it, that shows what's planted there and how ripe it is.
 */
public final class FarmSigns {
    /** No collision, like a vanilla sign, so it never gets in the way along a row. */
    public static final DeferredBlock<FarmSignBlock> FARM_SIGN = ModRegistries.BLOCKS.register("farm_sign",
            () -> new FarmSignBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> FARM_SIGN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FARM_SIGN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FarmSignBlockEntity>> BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("farm_sign",
                    () -> BlockEntityType.Builder.of(FarmSignBlockEntity::new, FARM_SIGN.get()).build(null));

    private FarmSigns() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
