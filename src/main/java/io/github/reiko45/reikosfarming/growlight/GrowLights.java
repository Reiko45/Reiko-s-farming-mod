package io.github.reiko45.reikosfarming.growlight;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Grow Lights: copper lamps that shine full-spectrum light on crops where the sun doesn't reach, run by a Windmill or a Water
 * Wheel.
 *
 * <ul>
 *   <li>A Grow Light shines the way it faces (hang one under a ceiling and it shines down) over a patch
 *       {@code growLightRadius} blocks to each side, up to {@code growLightReach} blocks away. Lights that touch join up and
 *       share their power ({@link GrowLightNetwork}).</li>
 *   <li>It lights up when a Windmill turns it down a column of Mill Shafts, or a Water Wheel along shafts laid on their side,
 *       like a Grain Mill: {@code growLightsPerMill} lights for each one turning at full speed. A redstone signal switches one
 *       off.</li>
 *   <li>Crops it shines on get another chance to grow each time they fail ({@code growLightGrowthChance}), are kept from the
 *       frost in snowy biomes, and grow at full pace underground. Crops shut away from the sky without one grow at
 *       {@code sunlessCropGrowth} of their pace (tag {@link #NEEDS_SUNLIGHT}).</li>
 * </ul>
 */
public final class GrowLights {
    public static final DeferredBlock<GrowLightBlock> GROW_LIGHT = ModRegistries.BLOCKS.register("grow_light",
            () -> new GrowLightBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .lightLevel(state -> state.getValue(GrowLightBlock.LIT) ? 15 : 0)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> GROW_LIGHT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GROW_LIGHT);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrowLightBlockEntity>> GROW_LIGHT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("grow_light",
                    () -> BlockEntityType.Builder.of(GrowLightBlockEntity::new, GROW_LIGHT.get()).build(null));

    /**
     * Crops that want the sun: every crop ({@code #minecraft:crops}) and HarvestCraft's, but not its mushrooms and truffles, by
     * default. Packs can take shade-lovers out.
     */
    public static final TagKey<Block> NEEDS_SUNLIGHT = BlockTags.create(ReikosFarming.id("needs_sunlight"));

    /** The light, in the creative tab right after the Greenhouse Controller. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(GROW_LIGHT_ITEM);

    private GrowLights() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(GrowLights::onCropGrow);
        // Low priority, like the frost: a crop shut away from the sun is held back whatever else decided.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, GrowLights::onSunlessCropGrow);
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> GrowLightNetwork.forget(event.getLevel()));
    }

    /** A crop under a lit Grow Light that failed its own roll gets another chance ({@code growLightGrowthChance}). */
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getResult() != CropGrowEvent.Pre.Result.DEFAULT
                || !event.getState().is(NEEDS_SUNLIGHT)) {
            return;
        }
        if (level.getRandom().nextDouble() < Config.GROW_LIGHT_GROWTH_CHANCE.get() && GrowLightNetwork.isLitOver(level, event.getPos())) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }

    /** A crop shut away from the sky, with no Grow Light over it, grows at {@code sunlessCropGrowth} of its pace. */
    public static void onSunlessCropGrow(CropGrowEvent.Pre event) {
        double pace = Config.SUNLESS_CROP_GROWTH.get();
        if (pace >= 1.0 || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (!state.is(NEEDS_SUNLIGHT) || !isSunless(level, pos) || level.getRandom().nextDouble() < pace
                || GrowLightNetwork.isLitOver(level, pos)) {
            return;
        }
        event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    /**
     * Whether {@code pos} is shut away from the sky: no daylight at all reaches it (underground, or in a room without windows).
     * Never in a world with no sky, like the Nether.
     */
    public static boolean isSunless(Level level, BlockPos pos) {
        return level.dimensionType().hasSkyLight() && level.getBrightness(LightLayer.SKY, pos) == 0;
    }
}
