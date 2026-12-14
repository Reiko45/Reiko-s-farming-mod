package io.github.reiko45.reikosfarming.butchery;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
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
 * The Butchery Block, the Cleaver, and the cuts of meat they make.
 *
 * <p>Lay raw pork, beef or mutton on a Butchery Block and chop it with a Cleaver (or an axe, more slowly): a porkchop
 * cuts into Raw Bacon and Raw Ribs, beef into a Raw Ribeye, Raw Ribs and Ground Meat, mutton into Raw Lamb Chops, and
 * pork and mutton now and then give a Sausage Casing. A casing stuffed with ground meat makes Raw Sausages. The cuts cook
 * in a furnace, a smoker or over a campfire, and bacon, ribs and sausages smoke in the Smokehouse. What cuts into what is
 * set by {@link ButcheringRecipe}s. With HarvestCraft 2, the ground meat is its own ground pork, beef or mutton, and
 * cooked sausages are its Sausage.
 */
public final class Butchery {
    public static final DeferredBlock<ButcheryBlock> BUTCHERY_BLOCK = ModRegistries.BLOCKS.register("butchery_block",
            () -> new ButcheryBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> BUTCHERY_BLOCK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BUTCHERY_BLOCK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ButcheryBlockEntity>> BUTCHERY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("butchery_block",
                    () -> BlockEntityType.Builder.of(ButcheryBlockEntity::new, BUTCHERY_BLOCK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ButcheringRecipe>> BUTCHERING_TYPE =
            ModRegistries.RECIPE_TYPES.register("butchering", () -> RecipeType.simple(ReikosFarming.id("butchering")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ButcheringRecipe>> BUTCHERING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("butchering", ButcheringRecipe.Serializer::new);

    /** A heavy iron blade for the Butchery Block, which does for a weapon at a pinch. */
    public static final DeferredItem<CleaverItem> CLEAVER = ModRegistries.ITEMS.register("cleaver",
            () -> new CleaverItem(Tiers.IRON, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON, 4, -3.0F))));

    // --- The cuts. Each cooks into something a little more filling than the piece it came from, and smoked keeps you
    // full about half as long again, like the Smokehouse's other food.

    public static final DeferredItem<Item> RAW_BACON = food("raw_bacon", 2, 0.3F);
    public static final DeferredItem<Item> COOKED_BACON = food("cooked_bacon", 4, 0.8F);
    public static final DeferredItem<Item> SMOKED_BACON = food("smoked_bacon", 4, 1.2F);
    public static final DeferredItem<Item> RAW_RIBS = food("raw_ribs", 3, 0.3F);
    public static final DeferredItem<Item> ROAST_RIBS = food("roast_ribs", 7, 0.8F);
    public static final DeferredItem<Item> SMOKED_RIBS = food("smoked_ribs", 7, 1.2F);
    public static final DeferredItem<Item> RAW_RIBEYE = food("raw_ribeye", 3, 0.3F);
    public static final DeferredItem<Item> RIBEYE_STEAK = food("ribeye_steak", 9, 0.9F);
    public static final DeferredItem<Item> RAW_LAMB_CHOP = food("raw_lamb_chop", 2, 0.3F);
    public static final DeferredItem<Item> COOKED_LAMB_CHOP = food("cooked_lamb_chop", 4, 0.8F);
    public static final DeferredItem<Item> GROUND_MEAT = food("ground_meat", 2, 0.2F);
    /** The skin a sausage is stuffed into, from the butchering of pork and mutton. */
    public static final DeferredItem<Item> SAUSAGE_CASING = ModRegistries.ITEMS.registerSimpleItem("sausage_casing");
    public static final DeferredItem<Item> RAW_SAUSAGE = food("raw_sausage", 2, 0.3F);
    public static final DeferredItem<Item> COOKED_SAUSAGE = food("cooked_sausage", 5, 0.7F);
    public static final DeferredItem<Item> SMOKED_SAUSAGE = food("smoked_sausage", 5, 1.2F);

    /** The raw cuts and what's made from them before cooking. */
    public static final List<DeferredItem<Item>> RAW = List.of(RAW_BACON, RAW_RIBS, RAW_RIBEYE, RAW_LAMB_CHOP, GROUND_MEAT, RAW_SAUSAGE);
    /** The cuts cooked in a furnace, a smoker or over a campfire. */
    public static final List<DeferredItem<Item>> COOKED = List.of(COOKED_BACON, ROAST_RIBS, RIBEYE_STEAK, COOKED_LAMB_CHOP, COOKED_SAUSAGE);
    /** The cuts smoked in the Smokehouse. */
    public static final List<DeferredItem<Item>> SMOKED = List.of(SMOKED_BACON, SMOKED_RIBS, SMOKED_SAUSAGE);
    /** All the meat, in the order it goes in the creative tab, with the casing before the sausages it makes. */
    public static final List<DeferredItem<Item>> GOODS = List.of(RAW_BACON, COOKED_BACON, SMOKED_BACON, RAW_RIBS, ROAST_RIBS, SMOKED_RIBS,
            RAW_RIBEYE, RIBEYE_STEAK, RAW_LAMB_CHOP, COOKED_LAMB_CHOP, GROUND_MEAT, SAUSAGE_CASING, RAW_SAUSAGE, COOKED_SAUSAGE,
            SMOKED_SAUSAGE);

    // --- Tags

    /** What chops meat on a Butchery Block: cleavers, axes, and knives from other mods. */
    public static final TagKey<Item> BUTCHERING_TOOLS = ItemTags.create(ReikosFarming.id("butchering_tools"));
    /** Butchering tools that chop twice as fast: the Cleaver. */
    public static final TagKey<Item> CLEAVERS = ItemTags.create(ReikosFarming.id("cleavers"));
    /** What a sausage is stuffed with: Ground Meat, and HarvestCraft's ground meats. */
    public static final TagKey<Item> SAUSAGE_MEATS = ItemTags.create(ReikosFarming.id("sausage_meats"));

    private Butchery() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Butchery::registerCapabilities);
    }

    /** Hoppers and pipes can lay meat on the block (not take it off: the cuts pop out on top when it's chopped). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BUTCHERY_BLOCK_ENTITY.get(), (block, side) -> block.getItemHandler());
    }
}
