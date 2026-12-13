package io.github.reiko45.reikosfarming.grainspirits;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Soju and baijiu: two grain spirits for the Copper Still, one from rice and one from sorghum.
 *
 * <ul>
 *   <li>Soju: three Rice Wine from the Fermentation Crock (see the sake brewery) run off a bottle of clear Soju. It's best
 *       cold, from an Ice Box, and rests in a Spirit Cask into a mellow Aged Soju. In an Infusion Jar with sugar and green
 *       grapes, an apple or a melon slice it steeps into the sweet fruit sojus, which are liqueurs.</li>
 *   <li>Sorghum grows like wheat, and turns up now and then in the grass of savannas ({@link WildSorghumModifier}).
 *       HarvestCraft 2 Crops has its own sorghum, which takes the place of this mod's when it's installed; everything here
 *       takes either, through {@code c:crops/sorghum}.</li>
 *   <li>Baijiu: a Koji Rice crumbled into wheat makes Qu, the mold cake baijiu is started with. Sorghum and a Qu Cake ferment
 *       in a crock without water, as baijiu always has, into Sorghum Mash; four of it run off a bottle of fiery Baijiu, which
 *       ages in a Spirit Cask into Aged Baijiu.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no spirits, so the spirits are always this mod's.
 */
public final class GrainSpirits {
    // --- Sorghum

    public static final DeferredBlock<SorghumCropBlock> SORGHUM_CROP = ModRegistries.BLOCKS.register("sorghum_crop",
            () -> new SorghumCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    /** Grains of sorghum: planted again like seeds, and fermented for baijiu. */
    public static final DeferredItem<ItemNameBlockItem> SORGHUM = ModRegistries.ITEMS.register("sorghum",
            () -> new ItemNameBlockItem(SORGHUM_CROP.get(), new Item.Properties()));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildSorghumModifier>> WILD_SORGHUM_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_sorghum", () -> WildSorghumModifier.CODEC);

    // --- What the crock ferments for baijiu

    /** Cracked wheat grown through with koji mold and pressed into a cake: it starts sorghum fermenting for baijiu. */
    public static final DeferredItem<Item> QU_CAKE = ModRegistries.ITEMS.registerSimpleItem("qu_cake");
    /** Sorghum fermented dry with Qu: what baijiu is distilled from. */
    public static final DeferredItem<Item> SORGHUM_MASH = ModRegistries.ITEMS.registerSimpleItem("sorghum_mash");

    // --- The spirits

    /** Clear and clean, run off rice wine: a minute of Health Boost. */
    public static final DeferredItem<DrinkItem> SOJU = Distilling.spirit("soju", MobEffects.HEALTH_BOOST, 1200, null, 0);
    /** Soju rested in a cask: two minutes of Health Boost and a little Regeneration. */
    public static final DeferredItem<DrinkItem> AGED_SOJU = Distilling.spirit("aged_soju", MobEffects.HEALTH_BOOST, 2400,
            MobEffects.REGENERATION, 200);
    /** Fiery, run off sorghum mash: a minute of Fire Resistance. */
    public static final DeferredItem<DrinkItem> BAIJIU = Distilling.spirit("baijiu", MobEffects.FIRE_RESISTANCE, 1200, null, 0);
    /** Baijiu aged in a cask: three minutes of Fire Resistance and one of Resistance. */
    public static final DeferredItem<DrinkItem> AGED_BAIJIU = Distilling.spirit("aged_baijiu", MobEffects.FIRE_RESISTANCE, 3600,
            MobEffects.DAMAGE_RESISTANCE, 1200);

    // --- The fruit sojus: liqueurs from the Infusion Jar

    /** Soju steeped with green grapes and sugar: Health Boost and half a minute of Speed. */
    public static final DeferredItem<DrinkItem> GREEN_GRAPE_SOJU = fruitSoju("green_grape_soju", MobEffects.MOVEMENT_SPEED, 600);
    /** Soju steeped with apples and sugar: Health Boost and half a minute of Absorption. */
    public static final DeferredItem<DrinkItem> APPLE_SOJU = fruitSoju("apple_soju", MobEffects.ABSORPTION, 600);
    /** Soju steeped with melon and sugar: Health Boost and a few seconds of Regeneration. */
    public static final DeferredItem<DrinkItem> MELON_SOJU = fruitSoju("melon_soju", MobEffects.REGENERATION, 100);

    /** The fruit sojus, in the order they go in the creative tab. */
    public static final List<DeferredItem<DrinkItem>> FRUIT_SOJUS = List.of(GREEN_GRAPE_SOJU, APPLE_SOJU, MELON_SOJU);
    /** The mash and the spirits, right after the Tequila Añejo in the creative tab, and the fruit sojus after them. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(QU_CAKE, SORGHUM_MASH, SOJU, AGED_SOJU, BAIJIU, AGED_BAIJIU,
            GREEN_GRAPE_SOJU, APPLE_SOJU, MELON_SOJU);
    /** Sorghum, at the end with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(SORGHUM);

    // --- Tags

    /** HarvestCraft's tag for sorghum. This mod's joins it. */
    public static final TagKey<Item> CROPS_SORGHUM = common("crops/sorghum");
    /** Grain that ferments with Qu into Sorghum Mash: sorghum, {@code c:crops/sorghum}. */
    public static final TagKey<Item> BAIJIU_GRAINS = ItemTags.create(ReikosFarming.id("baijiu_grains"));
    /** What starts sorghum fermenting in the crock: a Qu Cake. */
    public static final TagKey<Item> QU = ItemTags.create(ReikosFarming.id("qu"));
    /** What runs off Soju in the still: rice wine, {@code c:drinks/rice_wine}. */
    public static final TagKey<Item> SOJU_BASES = ItemTags.create(ReikosFarming.id("soju_bases"));
    /** Soju and Aged Soju. */
    public static final TagKey<Item> C_SOJU = common("drinks/soju");
    /** Baijiu and Aged Baijiu. */
    public static final TagKey<Item> C_BAIJIU = common("drinks/baijiu");
    /** The fruit sojus. They're liqueurs too. */
    public static final TagKey<Item> FRUIT_SOJUS_TAG = ItemTags.create(ReikosFarming.id("fruit_sojus"));
    /** What flavours Green Grape Soju: green grapes. */
    public static final TagKey<Item> GREEN_GRAPE_FLAVORS = ItemTags.create(ReikosFarming.id("soju_flavors/green_grape"));
    /** What flavours Apple Soju: apples. */
    public static final TagKey<Item> APPLE_FLAVORS = ItemTags.create(ReikosFarming.id("soju_flavors/apple"));
    /** What flavours Melon Soju: melon slices. */
    public static final TagKey<Item> MELON_FLAVORS = ItemTags.create(ReikosFarming.id("soju_flavors/melon"));

    /** Biomes where grass sometimes drops sorghum: savannas. */
    public static final TagKey<Biome> WILD_SORGHUM_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_sorghum_biomes"));

    private GrainSpirits() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Nothing but the registry entries above: the crop, crock, still, cask and jar do the rest.
    }

    /** Whether HarvestCraft 2 Crops' own sorghum takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What savanna grass gives: HarvestCraft's sorghum seed when it replaces this mod's sorghum, otherwise this mod's Sorghum. */
    public static Item wildSorghum() {
        if (harvestCraftReplaces()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "sorghumseeditem"));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return SORGHUM.get();
    }

    /**
     * A fruit soju: a liqueur, sweeter and lighter than soju, with soju's Health Boost and {@code extra} for {@code extraTicks},
     * the glass bottle back.
     */
    private static DeferredItem<DrinkItem> fruitSoju(String name, Holder<MobEffect> extra, int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties().stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible()
                        .usingConvertsTo(Items.GLASS_BOTTLE)
                        .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 0), 1.0F)
                        .effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F)
                        .build())));
    }
}
