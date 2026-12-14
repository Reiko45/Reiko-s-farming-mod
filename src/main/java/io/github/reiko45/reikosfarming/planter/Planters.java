package io.github.reiko45.reikosfarming.planter;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Window boxes and planters: boxes of potting soil to grow herbs and flowers (and any crop) on walls, sills, railings,
 * balconies and roofs, far from any field. See {@link PlanterBlock} and {@link WindowBoxBlock}.
 *
 * <p>Both come in every wood (the same woods as the Pantry Shelves), and the Planter in terracotta too.
 */
public final class Planters {
    private static final List<DeferredBlock<WindowBoxBlock>> WINDOW_BOX_BLOCKS = new ArrayList<>();
    private static final List<DeferredBlock<PlanterBlock>> PLANTER_BLOCKS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> WINDOW_BOX_ITEMS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> PLANTER_ITEMS = new ArrayList<>();

    static {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            DeferredBlock<WindowBoxBlock> box = ModRegistries.BLOCKS.register(wood.woodName() + "_window_box",
                    () -> new WindowBoxBlock(woodProperties(wood)));
            WINDOW_BOX_BLOCKS.add(box);
            WINDOW_BOX_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(box));
        }
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            DeferredBlock<PlanterBlock> planter = ModRegistries.BLOCKS.register(wood.woodName() + "_planter",
                    () -> new PlanterBlock(woodProperties(wood)));
            PLANTER_BLOCKS.add(planter);
            PLANTER_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(planter));
        }
    }

    /** Every wooden Window Box, one for each {@link Pantry.Wood}, in that order. */
    public static final List<DeferredBlock<WindowBoxBlock>> WINDOW_BOXES = Collections.unmodifiableList(WINDOW_BOX_BLOCKS);
    /** Every wooden Planter, in the same order. */
    public static final List<DeferredBlock<PlanterBlock>> WOODEN_PLANTERS = Collections.unmodifiableList(PLANTER_BLOCKS);
    public static final DeferredBlock<WindowBoxBlock> OAK_WINDOW_BOX = WINDOW_BOX_BLOCKS.get(Pantry.Wood.OAK.ordinal());
    public static final DeferredBlock<PlanterBlock> OAK_PLANTER = PLANTER_BLOCKS.get(Pantry.Wood.OAK.ordinal());

    /** A Planter of fired clay: an orange terracotta pot, square, for a sunny terrace. */
    public static final DeferredBlock<PlanterBlock> TERRACOTTA_PLANTER = ModRegistries.BLOCKS.register("terracotta_planter",
            () -> new PlanterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(1.25F, 4.2F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> TERRACOTTA_PLANTER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TERRACOTTA_PLANTER);

    /** Every Planter: the wooden ones, then terracotta. */
    public static List<DeferredBlock<PlanterBlock>> planters() {
        List<DeferredBlock<PlanterBlock>> all = new ArrayList<>(PLANTER_BLOCKS);
        all.add(TERRACOTTA_PLANTER);
        return all;
    }

    /** The window boxes, then the planters, in the creative tab after the Florist's things. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS;

    static {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(WINDOW_BOX_ITEMS);
        items.addAll(PLANTER_ITEMS);
        items.add(TERRACOTTA_PLANTER_ITEM);
        BLOCK_ITEMS = List.copyOf(items);
    }

    // --- Tags

    /** Plants that never grow in a window box or planter, though they'd otherwise count as bushes (nether wart, bamboo shoots). */
    public static final TagKey<Block> NOT_FOR_PLANTERS = BlockTags.create(ReikosFarming.id("not_for_planters"));
    /** Plants let into window boxes and planters that aren't bushes: empty to begin with, for data packs. */
    public static final TagKey<Block> PLANTER_PLANTS = BlockTags.create(ReikosFarming.id("planter_plants"));
    /** What a Window Box set on top of hooks over: fences, walls and iron bars. */
    public static final TagKey<Block> PLANTER_RAILINGS = BlockTags.create(ReikosFarming.id("planter_railings"));
    /** Every Window Box and Planter. */
    public static final TagKey<Block> PLANTERS = BlockTags.create(ReikosFarming.id("planters"));

    private Planters() {
    }

    private static BlockBehaviour.Properties woodProperties(Pantry.Wood wood) {
        Block planks = BuiltInRegistries.BLOCK.get(wood.planks());
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .mapColor(planks.defaultMapColor())
                .instrument(NoteBlockInstrument.BASS)
                .strength(1.5F)
                .sound(wood.nether() ? SoundType.NETHER_WOOD : wood == Pantry.Wood.BAMBOO ? SoundType.BAMBOO_WOOD
                        : wood == Pantry.Wood.CHERRY ? SoundType.CHERRY_WOOD : SoundType.WOOD)
                .noOcclusion();
        return wood.nether() ? properties : properties.ignitedByLava();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        KitchenHerbs.register(modEventBus);
    }
}
