package io.github.reiko45.reikosfarming.silk;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.CuttingItem;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Silk farming: Mulberry Bushes, the silkworms that eat their leaves on a Silkworm Tray, and the silk they spin.
 *
 * <ul>
 *   <li>Mulberry Bushes grow wild in forests, flower forests and birch forests, and wandering traders sell cuttings. A ripe
 *       bush is picked for Mulberry Leaves and a few Mulberries (HarvestCraft's own, with HarvestCraft 2 Crops). Now and then
 *       the leaves carry Silkworm Eggs, laid by wild silk moths; traders sell those too.</li>
 *   <li>Eggs on a Silkworm Tray hatch, eat Mulberry Leaves laid on the tray, and spin Silk Cocoons (see
 *       {@link SilkwormTrayBlockEntity}). The moths of each batch leave the eggs for the next.</li>
 *   <li>Cocoons soaked in water unwind into Silk Thread, which is string to any recipe that takes string by tag, and
 *       weaves on the Weaving Loom into Silk Cloth: cloth like Linen, which the Dye Vat colours.</li>
 * </ul>
 */
public final class Sericulture {
    // --- The bush, planted from cuttings

    public static final DeferredBlock<MulberryBushBlock> MULBERRY_BUSH = ModRegistries.BLOCKS.register("mulberry_bush",
            () -> new MulberryBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredItem<CuttingItem> MULBERRY_CUTTING = ModRegistries.ITEMS.register("mulberry_cutting",
            () -> new CuttingItem(MULBERRY_BUSH.get(), new Item.Properties()));

    /** Broad green leaves picked from a Mulberry Bush: what silkworms eat. */
    public static final DeferredItem<Item> MULBERRY_LEAVES = ModRegistries.ITEMS.registerSimpleItem("mulberry_leaves");
    /** Dark, sweet berries picked with the leaves. With HarvestCraft 2 Crops, a bush gives its Mulberries instead. */
    public static final DeferredItem<Item> MULBERRIES = ModRegistries.ITEMS.register("mulberries",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build())));

    // --- The silkworms and their tray

    public static final DeferredItem<SilkwormEggsItem> SILKWORM_EGGS = ModRegistries.ITEMS.register("silkworm_eggs",
            () -> new SilkwormEggsItem(new Item.Properties()));

    public static final DeferredBlock<SilkwormTrayBlock> SILKWORM_TRAY = ModRegistries.BLOCKS.register("silkworm_tray",
            () -> new SilkwormTrayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.8F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SILKWORM_TRAY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SILKWORM_TRAY);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SilkwormTrayBlockEntity>> SILKWORM_TRAY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("silkworm_tray",
                    () -> BlockEntityType.Builder.of(SilkwormTrayBlockEntity::new, SILKWORM_TRAY.get()).build(null));

    // --- Silk

    /** What a silkworm spins around itself: one long thread of silk. */
    public static final DeferredItem<Item> SILK_COCOON = ModRegistries.ITEMS.registerSimpleItem("silk_cocoon");
    /** Unwound from cocoons soaked in water. String to any recipe that takes string by tag, and weaves into Silk Cloth. */
    public static final DeferredItem<Item> SILK_THREAD = ModRegistries.ITEMS.registerSimpleItem("silk_thread");
    /** Woven from Silk Thread on the Weaving Loom: smooth and shiny, and the Dye Vat colours it. */
    public static final DeferredItem<Item> SILK_CLOTH = ModRegistries.ITEMS.registerSimpleItem("silk_cloth");

    /** The tray, in the creative tab right after the Rabbit Hutch, with the other homes for farm animals. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SILKWORM_TRAY_ITEM);
    /** The cutting and what's picked, at the end with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(MULBERRY_CUTTING, MULBERRY_LEAVES, MULBERRIES);
    /** The eggs and the silk, right after the cloth the loom weaves. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SILKWORM_EGGS, SILK_COCOON, SILK_THREAD, SILK_CLOTH);

    // --- Tags

    /** What silkworms eat: Mulberry Leaves. A data pack can add other leaves. */
    public static final TagKey<Item> SILKWORM_FOOD = ItemTags.create(ReikosFarming.id("silkworm_food"));
    /** Biomes where Mulberry Bushes grow wild: forests, flower forests and birch forests. */
    public static final TagKey<Biome> HAS_WILD_MULBERRY_BUSHES = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_mulberry_bushes"));

    /** Emeralds a wandering trader asks for a cutting, and for a batch of Silkworm Eggs. */
    public static final int CUTTING_PRICE = 3;
    public static final int EGGS_PRICE = 4;

    private Sericulture() {
    }

    /** Whether HarvestCraft 2 Crops' own Mulberries take the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** The berries a ripe bush gives: HarvestCraft's Mulberry when it replaces this mod's, otherwise this mod's. */
    public static Item mulberries() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "mulberryitem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return MULBERRIES.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Sericulture::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Sericulture::onWandererTrades);
    }

    /** Hoppers lay leaves and eggs on a tray and take the cocoons off it. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SILKWORM_TRAY_BLOCK_ENTITY.get(), (tray, side) -> tray.getItemHandler());
    }

    /** Wandering traders sell mulberry cuttings and silkworm eggs, for those far from a forest. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(MULBERRY_CUTTING.get()), 8, 1));
        event.getGenericTrades().add(new BasicItemListing(EGGS_PRICE, new ItemStack(SILKWORM_EGGS.get()), 4, 1));
    }
}
