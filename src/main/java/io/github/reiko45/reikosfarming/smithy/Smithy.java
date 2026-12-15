package io.github.reiko45.reikosfarming.smithy;

import com.reiko.cars.car.CarCondition;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The blacksmith: a brick Blacksmith's Forge with a coal fire and a bellows, and what comes off its anvil.
 *
 * <ul>
 *   <li>It forges iron and coal into Steel Ingots, and iron, steel or gold into sets of horseshoes ({@link Horseshoes}):
 *       shod horses, donkeys and mules run faster until the shoes wear through.</li>
 *   <li>It mends worn tools and armour with the metal they're made of, a quarter at a time, without the experience an anvil
 *       costs and without making the next anvil repair any dearer.</li>
 *   <li>It hardens Reiko's Car Mod's own spare parts with steel into heavy-duty ones for the Farm Tractor
 *       ({@link ForgedParts}): fitted, its tires, engine or brakes wear half as fast, or its body dents half as much.</li>
 * </ul>
 */
public final class Smithy {
    // --- The forge

    public static final DeferredBlock<ForgeBlock> FORGE = ModRegistries.BLOCKS.register("blacksmith_forge",
            () -> new ForgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(ForgeBlock.LIT) ? 13 : 0)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> FORGE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FORGE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeBlockEntity>> FORGE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("blacksmith_forge",
                    () -> BlockEntityType.Builder.of(ForgeBlockEntity::new, FORGE.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<ForgeMenu>> FORGE_MENU =
            ModRegistries.MENU_TYPES.register("blacksmith_forge", () -> IMenuTypeExtension.create(ForgeMenu::new));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ForgingRecipe>> FORGING_TYPE =
            ModRegistries.RECIPE_TYPES.register("forging", () -> RecipeType.simple(ReikosFarming.id("forging")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ForgingRecipe>> FORGING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("forging", ForgingRecipe.Serializer::new);

    // --- What it makes

    /** Iron forged with coal or charcoal: harder and tougher. In {@code c:ingots/steel}, so other mods' steel does as well. */
    public static final DeferredItem<Item> STEEL_INGOT = ModRegistries.ITEMS.registerSimpleItem("steel_ingot");

    public static final DeferredItem<HorseshoeItem> IRON_HORSESHOES = horseshoes("iron_horseshoes", Horseshoes.Kind.IRON);
    public static final DeferredItem<HorseshoeItem> STEEL_HORSESHOES = horseshoes("steel_horseshoes", Horseshoes.Kind.STEEL);
    public static final DeferredItem<HorseshoeItem> GOLDEN_HORSESHOES = horseshoes("golden_horseshoes", Horseshoes.Kind.GOLDEN);

    public static final DeferredItem<ForgedPartItem> STEEL_BELTED_TIRES = part(ForgedPart.TIRES);
    public static final DeferredItem<ForgedPartItem> FORGED_CRANKSHAFT = part(ForgedPart.ENGINE);
    public static final DeferredItem<ForgedPartItem> HARDENED_BRAKE_DRUMS = part(ForgedPart.BRAKES);
    public static final DeferredItem<ForgedPartItem> STEEL_GRILLE_GUARD = part(ForgedPart.BODY);

    /** The forge, in the creative tab right after the Horse Stall. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(FORGE_ITEM);
    /** Steel and the horseshoes, right after the forge. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(STEEL_INGOT, IRON_HORSESHOES, STEEL_HORSESHOES, GOLDEN_HORSESHOES);
    /** The heavy-duty tractor parts, right after the tractor's other upgrades. */
    public static final List<DeferredItem<? extends Item>> TRACTOR_PARTS = List.of(STEEL_BELTED_TIRES, FORGED_CRANKSHAFT,
            HARDENED_BRAKE_DRUMS, STEEL_GRILLE_GUARD);

    // --- Saved on horses and tractors

    /** The shoes on a horse, donkey or mule, and how far they've carried it. Only there while it's shod. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Horseshoes.Shoes>> SHOES =
            ModRegistries.ATTACHMENT_TYPES.register("horseshoes",
                    () -> AttachmentType.builder(() -> new Horseshoes.Shoes(Horseshoes.Kind.IRON, 0.0)).serialize(Horseshoes.Shoes.CODEC).build());
    /** The heavy-duty parts fitted to a Farm Tractor, one bit for each {@link ForgedPart}. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> FORGED_PARTS =
            ModRegistries.ATTACHMENT_TYPES.register("forged_parts",
                    () -> AttachmentType.builder(() -> 0).serialize(com.mojang.serialization.Codec.INT, parts -> parts != 0).build());
    /** A tractor's wear as it was last tick, to see how much it has worn since. Not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CarCondition>> LAST_CONDITION =
            ModRegistries.ATTACHMENT_TYPES.register("last_condition", () -> AttachmentType.builder(() -> CarCondition.NEW).build());

    // --- Tags

    /** What the forge burns: coal, charcoal and coal blocks (and coke, where a mod has it). Wood doesn't burn hot enough. */
    public static final TagKey<Item> FORGE_FUELS = ItemTags.create(ReikosFarming.id("forge_fuels"));
    /** What the forge mends tools and armour with, when it's what they're made of: ingots of any metal, and diamonds. */
    public static final TagKey<Item> REPAIR_MATERIALS = ItemTags.create(ReikosFarming.id("forge_repair_materials"));
    /** Iron tools with no repair material of their own (shears, flint and steel, the Ice Saw), which the forge mends with iron. */
    public static final TagKey<Item> MENDS_WITH_IRON = ItemTags.create(ReikosFarming.id("forge_mends_with_iron"));
    /** Steel ingots, this mod's and any other mod's. */
    public static final TagKey<Item> STEEL_INGOTS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "ingots/steel"));
    /** Animals that can be shod: horses, donkeys and mules. */
    public static final TagKey<EntityType<?>> SHOEABLE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("shoeable"));

    private Smithy() {
    }

    private static DeferredItem<HorseshoeItem> horseshoes(String name, Horseshoes.Kind kind) {
        return ModRegistries.ITEMS.register(name, () -> new HorseshoeItem(new Item.Properties().stacksTo(16), kind));
    }

    private static DeferredItem<ForgedPartItem> part(ForgedPart part) {
        return ModRegistries.ITEMS.register(part.itemName(), () -> new ForgedPartItem(new Item.Properties().stacksTo(16), part));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Smithy::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Horseshoes::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Horseshoes::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Horseshoes::onEntityMount);
        NeoForge.EVENT_BUS.addListener(ForgedParts::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(ForgedParts::onEntityTick);
        NeoForge.EVENT_BUS.addListener(ForgedParts::onEntityLeaveLevel);
    }

    /** Hoppers put metal in from above and fuel from the sides, and take what's forged out from below. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FORGE_BLOCK_ENTITY.get(), ForgeBlockEntity::getItemHandler);
    }
}
