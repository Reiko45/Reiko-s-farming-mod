package io.github.reiko45.reikosfarming.denim;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sewing.FarmOverallsItem;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Cotton from the gin to the jeans.
 *
 * <ul>
 *   <li>A {@link CottonGinBlock Cotton Gin} pulls the fiber of a cotton boll off its seeds, four bolls a batch, by its crank or a
 *       Windmill, Water Wheel or Mill Sweep: Cotton Lint, and cotton seed back for sowing or the Oil Press.</li>
 *   <li>Cotton Lint weaves into Cotton Cloth on the Weaving Loom faster than raw bolls do (two lint in two passes, against three
 *       bolls in four), and spins on the Spinning Wheel into Cotton Thread, which sews like string.</li>
 *   <li>Cotton Thread dyed blue in a Dye Vat (indigo, most likely) weaves into Denim: a twill, so it takes more passes. Denim is
 *       cloth like any other on the Sewing Table, and Farm Overalls sewn from it come out denim blue.</li>
 *   <li>{@link DenimClothingItem Jeans and a Work Jacket}, sewn from Denim: hard-wearing, warm, thorn-proof jeans, and together
 *       they spare your farm tools wear (see {@link WorkClothes}). They fade as they wear in.</li>
 * </ul>
 */
public final class Denim {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    // --- The Cotton Gin

    public static final DeferredBlock<CottonGinBlock> COTTON_GIN = ModRegistries.BLOCKS.register("cotton_gin",
            () -> new CottonGinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> COTTON_GIN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(COTTON_GIN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CottonGinBlockEntity>> COTTON_GIN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cotton_gin",
                    () -> BlockEntityType.Builder.of(CottonGinBlockEntity::new, COTTON_GIN.get()).build(null));

    // --- Lint, thread and denim

    /** Ginned cotton: clean fiber, its seeds pulled out. */
    public static final DeferredItem<Item> COTTON_LINT = ModRegistries.ITEMS.registerSimpleItem("cotton_lint");
    /** Cotton Lint spun on the Spinning Wheel: thread to sew with, and, dyed blue, the warp for denim. */
    public static final DeferredItem<Item> COTTON_THREAD = ModRegistries.ITEMS.registerSimpleItem("cotton_thread");
    /** Indigo twill: a sturdy cloth woven from blue cotton thread. */
    public static final DeferredItem<Item> DENIM = ModRegistries.ITEMS.registerSimpleItem("denim");

    // --- Jeans and the Work Jacket

    /** Denim: leather's protection, a good deal tougher, dyeable, mended with Denim on an anvil. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> DENIM_MATERIAL = ARMOR_MATERIALS.register("denim", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                defense.put(ArmorItem.Type.BOOTS, 1);
                defense.put(ArmorItem.Type.LEGGINGS, 2);
                defense.put(ArmorItem.Type.CHESTPLATE, 3);
                defense.put(ArmorItem.Type.HELMET, 1);
                defense.put(ArmorItem.Type.BODY, 3);
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(DENIM.get()),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("denim"), "", true),
                    new ArmorMaterial.Layer(ReikosFarming.id("denim"), "_overlay", false)),
            0.0F,
            0.0F));

    /** How much harder-wearing than leather Jeans and the Work Jacket are: as long-lasting as iron. */
    public static final int DURABILITY_MULTIPLIER = 15;

    public static final DeferredItem<DenimClothingItem> JEANS = ModRegistries.ITEMS.register("jeans",
            () -> new DenimClothingItem(DENIM_MATERIAL, ArmorItem.Type.LEGGINGS, new Item.Properties()
                    .durability(ArmorItem.Type.LEGGINGS.getDurability(DURABILITY_MULTIPLIER))
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(DenimClothingItem.INDIGO, false))));
    public static final DeferredItem<DenimClothingItem> WORK_JACKET = ModRegistries.ITEMS.register("work_jacket",
            () -> new DenimClothingItem(DENIM_MATERIAL, ArmorItem.Type.CHESTPLATE, new Item.Properties()
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(DURABILITY_MULTIPLIER))
                    .component(DataComponents.DYED_COLOR, new DyedItemColor(DenimClothingItem.INDIGO, false))));

    // --- Tags

    /** What a Cotton Gin cleans: raw cotton bolls, this mod's and HarvestCraft's ({@code c:fiber/cotton}). */
    public static final TagKey<Item> SEED_COTTON = ItemTags.create(ReikosFarming.id("seed_cotton"));
    /** The farm tools Jeans and a Work Jacket worn together spare: hoes, sickles, scythes, shears and the like. */
    public static final TagKey<Item> WORK_CLOTHES_TOOLS = ItemTags.create(ReikosFarming.id("work_clothes_tools"));
    /** {@code c:seeds/cotton}: the seed a Cotton Gin gives back, from the same mod as the boll if it can. */
    public static final TagKey<Item> COTTON_SEEDS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "seeds/cotton"));

    /** The Cotton Gin, in the creative tab right before the Weaving Loom. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(COTTON_GIN_ITEM);
    /** Lint, thread and denim, in the creative tab right after Cotton Cloth. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(COTTON_LINT, COTTON_THREAD, DENIM);
    /** The clothes, in the creative tab right after the Farm Overalls. */
    public static final List<DeferredItem<? extends Item>> CLOTHES = List.of(JEANS, WORK_JACKET);

    private Denim() {
    }

    /** Plain denim's colour on the Sewing Table: the indigo of Farm Overalls. */
    public static int denimColor() {
        return FarmOverallsItem.DENIM;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener(Denim::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(DenimClothingItem::onIncomingDamage);
    }

    /** Hoppers put cotton in and take the lint and seed out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COTTON_GIN_BLOCK_ENTITY.get(), (gin, side) -> gin.getItemHandler());
    }
}
