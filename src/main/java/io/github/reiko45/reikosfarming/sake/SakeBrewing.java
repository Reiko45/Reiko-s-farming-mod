package io.github.reiko45.reikosfarming.sake;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Rice, koji and sake.
 *
 * <ul>
 *   <li>Rice grows like wheat, and turns up now and then in the grass of swamps, jungles and riversides
 *       ({@link WildRiceModifier}). HarvestCraft 2 Crops has its own rice, which takes the place of this mod's when it's
 *       installed; everything here takes either, through {@code c:crops/rice}.</li>
 *   <li>Rice cooked in a furnace, a smoker or over a campfire is Steamed Rice, good to eat.</li>
 *   <li>Steamed Rice and a brown mushroom make a Koji Starter. In a {@link KojiTrayBlock} in the dark, the starter's mold grows
 *       through up to eight Steamed Rice and turns them into Koji Rice; a Koji Rice starts the next tray.</li>
 *   <li>In a Fermentation Crock with a bucket of water, Steamed Rice and a Koji Rice ferment into Rice Wine, cloudy and sweet.
 *       Poured into an Ale Cask by the bottle, it settles into clear Sake, which then ages into Aged Sake.</li>
 *   <li>Rice Wine left in a crock sours into rice vinegar (HarvestCraft's Vinegar, with Food Core).</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no koji or sake, so those are always this mod's.
 */
public final class SakeBrewing {
    // --- Rice

    public static final DeferredBlock<RiceCropBlock> RICE_CROP = ModRegistries.BLOCKS.register("rice_crop",
            () -> new RiceCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    /** Grains of rice: planted again like seeds, and steamed to eat or to brew. */
    public static final DeferredItem<ItemNameBlockItem> RICE = ModRegistries.ITEMS.register("rice",
            () -> new ItemNameBlockItem(RICE_CROP.get(), new Item.Properties()));
    /** Rice cooked in a furnace, a smoker or over a campfire: a filling bowlful, and what koji grows on. */
    public static final DeferredItem<Item> STEAMED_RICE = ModRegistries.ITEMS.register("steamed_rice",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));

    // --- Koji

    /** Steamed Rice with a brown mushroom's spores on it: it starts the mold growing in a Koji Tray. */
    public static final DeferredItem<Item> KOJI_STARTER = ModRegistries.ITEMS.registerSimpleItem("koji_starter");
    /** Steamed Rice grown through with koji mold in a Koji Tray: it turns rice into rice wine in the crock, and starts the next tray. */
    public static final DeferredItem<Item> KOJI_RICE = ModRegistries.ITEMS.registerSimpleItem("koji_rice");

    public static final DeferredBlock<KojiTrayBlock> KOJI_TRAY = ModRegistries.BLOCKS.register("koji_tray",
            () -> new KojiTrayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> KOJI_TRAY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(KOJI_TRAY);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KojiTrayBlockEntity>> KOJI_TRAY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("koji_tray",
                    () -> BlockEntityType.Builder.of(KojiTrayBlockEntity::new, KOJI_TRAY.get()).build(null));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildRiceModifier>> WILD_RICE_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_rice", () -> WildRiceModifier.CODEC);

    // --- Rice wine and sake

    /** Steamed Rice and koji fermented in a crock: cloudy, sweet and filling, with a little Regeneration. */
    public static final DeferredItem<DrinkItem> RICE_WINE = ModRegistries.ITEMS.register("rice_wine", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F)
                    .build())));
    /** Rice Wine settled clear in an Ale Cask: two minutes of Luck. */
    public static final DeferredItem<DrinkItem> SAKE = ModRegistries.ITEMS.register("sake", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.LUCK, 2400, 0), 1.0F)
                    .build())));
    /** Sake left to age in the cask, golden and mellow: five minutes of Luck and a little Regeneration. */
    public static final DeferredItem<DrinkItem> AGED_SAKE = ModRegistries.ITEMS.register("aged_sake", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.LUCK, 6000, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1.0F)
                    .build())));

    /** The Koji Tray, in the creative tab right after the Ale Cask, where its rice wine settles into sake. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(KOJI_TRAY_ITEM);
    /** The rice, koji, rice wine and sake, right after the Aged Mead. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RICE, STEAMED_RICE, KOJI_STARTER, KOJI_RICE, RICE_WINE, SAKE,
            AGED_SAKE);

    // --- Tags

    /** Rice that steams: this mod's and HarvestCraft's, {@code c:crops/rice}. */
    public static final TagKey<Item> STEAMING_RICE = ItemTags.create(ReikosFarming.id("steaming_rice"));
    /** What starts koji growing in a Koji Tray: a Koji Starter, or a Koji Rice from the last batch. */
    public static final TagKey<Item> KOJI_STARTERS = ItemTags.create(ReikosFarming.id("koji_starters"));
    /** Rice Wine, Sake and Aged Sake, in {@code c:drinks/rice_wine} and {@code c:drinks/sake}. Not wines: they don't distil into brandy. */
    public static final TagKey<Item> SAKES = ItemTags.create(ReikosFarming.id("sakes"));
    /** Biomes where grass and ferns sometimes drop rice: swamps, jungles and rivers. */
    public static final TagKey<Biome> WILD_RICE_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_rice_biomes"));

    private SakeBrewing() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(SakeBrewing::registerCapabilities);
    }

    /** Hoppers put Steamed Rice and starters into a Koji Tray and take out the Koji Rice. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, KOJI_TRAY_BLOCK_ENTITY.get(), (tray, side) -> tray.getItemHandler());
    }

    /** Whether HarvestCraft 2 Crops' own rice takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What wet grass gives: HarvestCraft's rice seed when it replaces this mod's rice, otherwise this mod's Rice. */
    public static Item wildRice() {
        if (harvestCraftReplaces()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "riceseeditem"));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return RICE.get();
    }
}
