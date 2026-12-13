package io.github.reiko45.reikosfarming.herbs;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Herb drying: bunches of herbs and flowers tied to a Drying Hook under a ceiling, drying in the shade into teas and medicine.
 *
 * <ul>
 *   <li>Oxeye Daisies dry into Dried Chamomile, which brews with honey into Chamomile Tea, a cup that soothes away harmful
 *       effects. Dandelions, cornflowers, azure bluets (and HarvestCraft's spice leaf and nettles) dry into Dried Herbs, for
 *       Herbal Tea. Tea leaves dry too.</li>
 *   <li>Dried Chamomile and Dried Herbs steeped in a water bottle make a Herbal Remedy, the medicine for sick farm animals. It
 *       heals a hurt one too.</li>
 * </ul>
 *
 * <p>Hung in the shade, herbs never get rained on and need no fire, unlike on a Drying Rack.
 */
public final class HerbDrying {
    public static final DeferredBlock<DryingHookBlock> DRYING_HOOK = ModRegistries.BLOCKS.register("drying_hook",
            () -> new DryingHookBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DRYING_HOOK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DRYING_HOOK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DryingHookBlockEntity>> DRYING_HOOK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("drying_hook",
                    () -> BlockEntityType.Builder.of(DryingHookBlockEntity::new, DRYING_HOOK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<HangingRecipe>> HANGING_TYPE =
            ModRegistries.RECIPE_TYPES.register("hanging", () -> RecipeType.simple(ReikosFarming.id("hanging")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HangingRecipe>> HANGING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("hanging",
                    () -> new SimpleCookingSerializer<>(HangingRecipe::new, HangingRecipe.DEFAULT_TIME));

    // --- What the bunches dry into, and what they make

    /** Oxeye Daisy flower heads dried on a Drying Hook: chamomile, for tea and remedies. */
    public static final DeferredItem<Item> DRIED_CHAMOMILE = ModRegistries.ITEMS.registerSimpleItem("dried_chamomile");

    /** A cup of chamomile and honey that soothes away harmful effects (see {@link ChamomileTeaItem}). */
    public static final DeferredItem<ChamomileTeaItem> CHAMOMILE_TEA = ModRegistries.ITEMS.register("chamomile_tea",
            () -> new ChamomileTeaItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible().build())));

    /** Medicine for farm animals: cures a sick one, heals a hurt one (see {@link HerbalRemedyItem}). The bottle comes back. */
    public static final DeferredItem<HerbalRemedyItem> HERBAL_REMEDY = ModRegistries.ITEMS.register("herbal_remedy",
            () -> new HerbalRemedyItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    /** The Drying Hook, in the creative tab after the Drying Rack. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(DRYING_HOOK_ITEM);
    /** What hung herbs make, in the order they go in the creative tab, after Herbal Tea. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DRIED_CHAMOMILE, CHAMOMILE_TEA, HERBAL_REMEDY);

    // --- Tags

    /** Herbs and flowers that dry into Dried Herbs on a Drying Hook: everything that does on a rack, and a few more flowers. */
    public static final TagKey<Item> HANGING_HERBS = ItemTags.create(ReikosFarming.id("hanging_herbs"));
    /**
     * Medicine that cures a sick farm animal when it's given one. Animal care looks for this tag; the Herbal Remedy is in it,
     * and a data pack can add more.
     */
    public static final TagKey<Item> ANIMAL_MEDICINE = ItemTags.create(ReikosFarming.id("animal_medicine"));

    private HerbDrying() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(HerbDrying::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HerbalRemedyItem::onEntityInteract);
    }

    /** Lets hoppers and pipes tie bunches on a hook and take the dried ones off, as on a Drying Rack. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DRYING_HOOK_BLOCK_ENTITY.get(), (hook, side) -> hook.getItemHandler());
    }
}
