package io.github.reiko45.reikosfarming.sandwich;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Sandwiches, built a layer at a time on a Sandwich Board (see {@link SandwichBoardBlock}) from the farm's cheeses, meats, fish
 * and vegetables, and named after what's in them (see {@link SandwichContents}). Toasted on a Toaster Rack, they get a little
 * better, and a cheese one becomes a Grilled Cheese.
 */
public final class Sandwiches {
    public static final DeferredBlock<SandwichBoardBlock> SANDWICH_BOARD = ModRegistries.BLOCKS.register("sandwich_board",
            () -> new SandwichBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.6F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> SANDWICH_BOARD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SANDWICH_BOARD);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SandwichBoardBlockEntity>> SANDWICH_BOARD_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("sandwich_board",
                    () -> BlockEntityType.Builder.of(SandwichBoardBlockEntity::new, SANDWICH_BOARD.get()).build(null));

    /** What a sandwich is made of. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SandwichContents>> CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("sandwich",
                    builder -> builder.persistent(SandwichContents.CODEC).networkSynchronized(SandwichContents.STREAM_CODEC));

    /** A sandwich. How filling it is comes from what's in it; this is a plain cheese sandwich's worth, for one with no contents. */
    public static final DeferredItem<SandwichItem> SANDWICH = ModRegistries.ITEMS.register("sandwich",
            () -> new SandwichItem(new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.6F).build())));

    /** The board, in the creative tab right after the Toaster Rack. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SANDWICH_BOARD_ITEM);

    // --- Tags

    /** What a sandwich is made on, one making both slices: bread and loaves ({@code c:bread}), toast, bagels and croissants. */
    public static final TagKey<Item> BREADS = ItemTags.create(ReikosFarming.id("sandwich_breads"));
    /**
     * What goes in a sandwich: cheese, cooked meat and fish, vegetables and mushrooms, pickles, herbs and tofu, this mod's and
     * HarvestCraft's.
     */
    public static final TagKey<Item> FILLINGS = ItemTags.create(ReikosFarming.id("sandwich_fillings"));
    /** Meats, for a Club Sandwich: cooked meat, any mod's. */
    public static final TagKey<Item> MEATS = ItemTags.create(ReikosFarming.id("sandwich_meats"));
    /** The B of a BLT: cooked or smoked bacon. */
    public static final TagKey<Item> BACON = ItemTags.create(ReikosFarming.id("sandwich_bacon"));
    /** The L of a BLT: lettuce (HarvestCraft's). */
    public static final TagKey<Item> LETTUCE = ItemTags.create(ReikosFarming.id("sandwich_lettuce"));
    /** The T of a BLT: tomatoes (HarvestCraft's). */
    public static final TagKey<Item> TOMATOES = ItemTags.create(ReikosFarming.id("sandwich_tomatoes"));

    private Sandwiches() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
