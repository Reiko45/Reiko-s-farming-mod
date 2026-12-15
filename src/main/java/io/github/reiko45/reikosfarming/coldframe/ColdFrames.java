package io.github.reiko45.reikosfarming.coldframe;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Cold Frames, little glass boxes over a bed of soil that start seedlings early and keep frost off them, and the frost they
 * keep off: in snowy biomes, crops out in the open grow slower, stop while snow falls on them, and can be set back by it
 * (see {@link Frost}).
 */
public final class ColdFrames {
    public static final DeferredBlock<ColdFrameBlock> COLD_FRAME = ModRegistries.BLOCKS.register("cold_frame",
            () -> new ColdFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> COLD_FRAME_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(COLD_FRAME);

    /** The frame, in the creative tab right after the Greenhouse Glass, the other glass that shelters crops. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(COLD_FRAME_ITEM);

    /**
     * Plants that grow in a Cold Frame: every crop ({@code #minecraft:crops}) and HarvestCraft's crops, by default (the same
     * as a Hydroponic Tray's); packs can add more. Each plant still checks its own light and so on.
     */
    public static final TagKey<Block> COLD_FRAME_PLANTS = BlockTags.create(ReikosFarming.id("cold_frame_plants"));
    /**
     * Plants that frost slows, stops and sets back in snowy biomes: every crop ({@code #minecraft:crops}) and HarvestCraft's
     * crops, by default. Packs can take hardy ones out.
     */
    public static final TagKey<Block> FROST_TENDER = BlockTags.create(ReikosFarming.id("frost_tender"));
    /** Crops the frost leaves alone though they're in {@link #FROST_TENDER}: sugar beets, a cool-country crop. */
    public static final TagKey<Block> FROST_HARDY = BlockTags.create(ReikosFarming.id("frost_hardy"));

    private ColdFrames() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Low priority, like a dry Hydroponic Tray: a frame too hot or a crop out in the frost stops growing whatever the
        // greenhouse, bees or fertilizer decided.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ColdFrames::onCropGrow);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Frost::onCropGrow);
    }

    /**
     * Each time a crop in a shut Cold Frame tries to grow: if the frame is too hot, it doesn't; otherwise a seedling gets an
     * extra chance ({@code coldFrameSeedlingChance}) if its own roll failed.
     */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        LevelAccessor accessor = event.getLevel();
        if (accessor.isClientSide() || !(accessor instanceof Level level)) {
            return;
        }
        BlockPos frame = event.getPos().below();
        if (!ColdFrameBlock.isShut(level.getBlockState(frame))) {
            return;
        }
        if (ColdFrameBlock.isOverheating(level, frame)) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
            return;
        }
        if (event.getResult() == CropGrowEvent.Pre.Result.DEFAULT && isSeedling(event.getState())
                && level.getRandom().nextDouble() < Config.COLD_FRAME_SEEDLING_CHANCE.get()) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    /** Whether {@code state} is a crop in the first half of its growing: a seedling, which a Cold Frame brings on early. */
    public static boolean isSeedling(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.getAge(state) < (crop.getMaxAge() + 1) / 2;
    }
}
