package io.github.reiko45.reikosfarming.drying;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.Block;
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
 * The Drying Rack and the dried goods it makes.
 *
 * <p>Fruit, herbs and grain laid on a rack dry over a couple of minutes into Dried Fruit, Dried
 * Herbs and Dried Grain, which go into Granola Bars and Herbal Tea. What dries into what is set by
 * {@link DryingRecipe}s, so with HarvestCraft 2 its fruit, berries, grain and herbs dry too, its
 * grapes dry into its own Raisins, and raw meat and fish dry into its Jerky.
 */
public final class Drying {
    public static final DeferredBlock<DryingRackBlock> DRYING_RACK = ModRegistries.BLOCKS.register("drying_rack",
            () -> new DryingRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> DRYING_RACK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DRYING_RACK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DryingRackBlockEntity>> DRYING_RACK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("drying_rack",
                    () -> BlockEntityType.Builder.of(DryingRackBlockEntity::new, DRYING_RACK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<DryingRecipe>> DRYING_TYPE =
            ModRegistries.RECIPE_TYPES.register("drying", () -> RecipeType.simple(ReikosFarming.id("drying")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DryingRecipe>> DRYING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("drying",
                    () -> new SimpleCookingSerializer<>(DryingRecipe::new, DryingRecipe.DEFAULT_TIME));

    // --- Dried goods

    /** Chewy and sweet: a little more filling than fresh fruit, and quick to eat, like Dried Kelp. */
    public static final DeferredItem<Item> DRIED_FRUIT = ModRegistries.ITEMS.register("dried_fruit",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).fast().build())));
    /** For Herbal Tea. */
    public static final DeferredItem<Item> DRIED_HERBS = ModRegistries.ITEMS.register("dried_herbs",
            () -> new Item(new Item.Properties()));
    /** For Granola Bars. */
    public static final DeferredItem<Item> DRIED_GRAIN = ModRegistries.ITEMS.register("dried_grain",
            () -> new Item(new Item.Properties()));
    /** Dried grain and fruit pressed together with honey. */
    public static final DeferredItem<Item> GRANOLA_BAR = ModRegistries.ITEMS.register("granola_bar",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build())));

    /** Regeneration from a cup of Herbal Tea, in ticks: ten seconds, about two hearts. */
    public static final int HERBAL_TEA_REGENERATION = 200;
    /** A soothing cup that heals a little. */
    public static final DeferredItem<DrinkItem> HERBAL_TEA = ModRegistries.ITEMS.register("herbal_tea",
            () -> new DrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, HERBAL_TEA_REGENERATION), 1.0F)
                    .build())));

    /** The dried goods and what they make, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DRIED_FRUIT, DRIED_HERBS, DRIED_GRAIN, GRANOLA_BAR, HERBAL_TEA);

    // --- Tags

    /** Fruit and berries that dry into Dried Fruit. */
    public static final TagKey<Item> DRYABLE_FRUITS = ItemTags.create(ReikosFarming.id("dryable_fruits"));
    /** Herbs that dry into Dried Herbs. */
    public static final TagKey<Item> DRYABLE_HERBS = ItemTags.create(ReikosFarming.id("dryable_herbs"));
    /** Grain that dries into Dried Grain. */
    public static final TagKey<Item> DRYABLE_GRAINS = ItemTags.create(ReikosFarming.id("dryable_grains"));
    /** Grapes, which dry into HarvestCraft's Raisins instead of Dried Fruit when HarvestCraft 2 Food Extended is installed. */
    public static final TagKey<Item> RAISIN_GRAPES = ItemTags.create(ReikosFarming.id("raisin_grapes"));
    /** Blocks that warm a Drying Rack one or two blocks above them, so it dries faster. Campfires only count while lit. */
    public static final TagKey<Block> HEAT_SOURCES = BlockTags.create(ReikosFarming.id("drying_heat_sources"));

    private Drying() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Drying::registerCapabilities);
    }

    /** Lets hoppers put things on racks and take the dried goods off. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DRYING_RACK_BLOCK_ENTITY.get(), (rack, side) -> rack.getItemHandler());
    }
}
