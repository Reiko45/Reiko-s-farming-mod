package io.github.reiko45.reikosfarming.sourdough;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Sourdough: a starter of wild yeast kept alive in a jar (see {@link SourdoughStarterBlock}), and what its levain bakes into in
 * the Bakery Oven: Sourdough Loaves (plain, seeded and cheese), Bagels and Soft Pretzels (HarvestCraft's Soft Pretzel when its
 * Food Core is loaded). A bagel with smoked salmon and sour cream makes a Smoked Salmon Bagel.
 *
 * <p>A starter is mixed from a glass jar, flour and water. The loaves are in {@code c:bread} and {@code c:foods/bread}, so
 * HarvestCraft's sandwiches and toast take them, and kvass ferments from them.
 */
public final class Sourdough {
    public static final DeferredBlock<SourdoughStarterBlock> STARTER = ModRegistries.BLOCKS.register("sourdough_starter",
            () -> new SourdoughStarterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<SourdoughStarterItem> STARTER_ITEM = ModRegistries.ITEMS.register("sourdough_starter",
            () -> new SourdoughStarterItem(STARTER.get(), new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SourdoughStarterBlockEntity>> STARTER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("sourdough_starter",
                    () -> BlockEntityType.Builder.of(SourdoughStarterBlockEntity::new, STARTER.get()).build(null));

    /** How a starter is doing, kept on its item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StarterState>> STARTER_STATE =
            ModRegistries.DATA_COMPONENTS.registerComponentType("sourdough_starter",
                    builder -> builder.persistent(StarterState.CODEC).networkSynchronized(StarterState.STREAM_CODEC));

    // --- What it makes

    /** A scoop of risen starter, bubbly and sour: what sourdough is baked from. */
    public static final DeferredItem<Item> LEVAIN = ModRegistries.ITEMS.registerSimpleItem("levain");
    /** A round, crusty loaf with an open, chewy crumb. */
    public static final DeferredItem<Item> SOURDOUGH_LOAF = food("sourdough_loaf", 6, 0.8F);
    /** A sourdough loaf rolled in seeds. */
    public static final DeferredItem<Item> SEEDED_SOURDOUGH = food("seeded_sourdough", 7, 0.8F);
    /** A sourdough loaf with pockets of melted cheese. */
    public static final DeferredItem<Item> CHEESE_SOURDOUGH = food("cheese_sourdough", 8, 0.8F);
    /** A chewy, glossy ring of sourdough. */
    public static final DeferredItem<Item> BAGEL = food("bagel", 5, 0.6F);
    /** A buttery knot of sourdough. HarvestCraft's Food Core bakes its own Soft Pretzel instead. */
    public static final DeferredItem<Item> SOFT_PRETZEL = food("soft_pretzel", 5, 0.6F);
    /** A bagel with smoked salmon and sour cream. */
    public static final DeferredItem<Item> SMOKED_SALMON_BAGEL = food("smoked_salmon_bagel", 11, 0.8F);

    /** The starter, in the creative tab right after the Bakery Oven. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(STARTER_ITEM);
    /** The levain and what it bakes into, right after the oven's own pies. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(LEVAIN, SOURDOUGH_LOAF, SEEDED_SOURDOUGH, CHEESE_SOURDOUGH, BAGEL,
            SOFT_PRETZEL, SMOKED_SALMON_BAGEL);
    /** The loaves. */
    public static final List<DeferredItem<Item>> LOAVES = List.of(SOURDOUGH_LOAF, SEEDED_SOURDOUGH, CHEESE_SOURDOUGH);

    // --- Tags

    /** What feeds a starter: flour, {@code c:flour}. */
    public static final TagKey<Item> STARTER_FOOD = ItemTags.create(ReikosFarming.id("starter_food"));
    /** What a Seeded Sourdough is rolled in: sunflower, pumpkin and flax seeds, and HarvestCraft's sesame. */
    public static final TagKey<Item> BREAD_SEEDS = ItemTags.create(ReikosFarming.id("bread_seeds"));

    private Sourdough() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Sourdough::registerCapabilities);
    }

    /** Hoppers feed a starter flour and take its levain. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, STARTER_BLOCK_ENTITY.get(), (starter, side) -> starter.getItemHandler());
    }
}
