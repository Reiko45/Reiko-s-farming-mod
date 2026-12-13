package io.github.reiko45.reikosfarming.liqueur;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Liqueurs: spirit steeped with a flavour and a little sugar in an {@link InfusionJarBlock Infusion Jar}.
 *
 * <ul>
 *   <li>Any spirit makes them ({@code reikosfarming:liqueur_spirits}: Brandy, Schnapps, Moonshine, Whiskey and the aged ones,
 *       and every spirit in {@code reikosfarming:spirits}, rum, vodka, gin and tequila too). Cream Liqueur takes whiskey.</li>
 *   <li>Coffee (roasted coffee beans), Chocolate (cocoa powder), Honey (honey), Herb (dried herbs or chamomile), Berry
 *       (berries), Vanilla (vanilla), Maple (maple syrup) and Cream (milk). Honey and maple sweeten themselves; the rest take
 *       sugar ({@code reikosfarming:liqueur_sweeteners}: sugar, Maple Sugar, Molasses).</li>
 * </ul>
 *
 * <p>Each liqueur has its own effects, is 2 units of alcohol, and goes into cocktails at the Bar Counter.
 */
public final class Liqueurs {
    // --- The jar

    public static final DeferredBlock<InfusionJarBlock> INFUSION_JAR = ModRegistries.BLOCKS.register("infusion_jar",
            () -> new InfusionJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.5F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> INFUSION_JAR_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(INFUSION_JAR);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<InfusionJarBlockEntity>> INFUSION_JAR_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("infusion_jar",
                    () -> BlockEntityType.Builder.of(InfusionJarBlockEntity::new, INFUSION_JAR.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<InfusingRecipe>> INFUSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("infusing", () -> RecipeType.simple(ReikosFarming.id("infusing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<InfusingRecipe>> INFUSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("infusing", InfusingRecipe.Serializer::new);

    // --- The liqueurs

    /** Dark and bitter-sweet: a minute of Haste and half a minute of Speed. */
    public static final DeferredItem<DrinkItem> COFFEE_LIQUEUR = liqueur("coffee_liqueur", MobEffects.DIG_SPEED, 1200,
            MobEffects.MOVEMENT_SPEED, 600);
    /** Rich and smooth: a minute of Absorption and a few seconds of Regeneration. */
    public static final DeferredItem<DrinkItem> CHOCOLATE_LIQUEUR = liqueur("chocolate_liqueur", MobEffects.ABSORPTION, 1200,
            MobEffects.REGENERATION, 100);
    /** Golden and warming: a minute of Health Boost and a moment of Regeneration. */
    public static final DeferredItem<DrinkItem> HONEY_LIQUEUR = liqueur("honey_liqueur", MobEffects.HEALTH_BOOST, 1200,
            MobEffects.REGENERATION, 60);
    /** Green and bracing, a monk's cordial: a minute of Resistance. */
    public static final DeferredItem<DrinkItem> HERB_LIQUEUR = liqueur("herb_liqueur", MobEffects.DAMAGE_RESISTANCE, 1200,
            MobEffects.REGENERATION, 60);
    /** Deep red and fruity: a minute of Jump Boost and half a minute of Speed. */
    public static final DeferredItem<DrinkItem> BERRY_LIQUEUR = liqueur("berry_liqueur", MobEffects.JUMP, 1200,
            MobEffects.MOVEMENT_SPEED, 600);
    /** Sweet and fragrant: two minutes of Luck. */
    public static final DeferredItem<DrinkItem> VANILLA_LIQUEUR = liqueur("vanilla_liqueur", MobEffects.LUCK, 2400,
            MobEffects.REGENERATION, 40);
    /** Amber and toasty: a minute of Fire Resistance and a moment of Regeneration. */
    public static final DeferredItem<DrinkItem> MAPLE_LIQUEUR = liqueur("maple_liqueur", MobEffects.FIRE_RESISTANCE, 1200,
            MobEffects.REGENERATION, 60);
    /** Whiskey, milk and sugar: half a minute each of Resistance and Absorption. */
    public static final DeferredItem<DrinkItem> CREAM_LIQUEUR = liqueur("cream_liqueur", MobEffects.DAMAGE_RESISTANCE, 600,
            MobEffects.ABSORPTION, 600);

    public static final List<DeferredItem<DrinkItem>> ALL = List.of(COFFEE_LIQUEUR, CHOCOLATE_LIQUEUR, HONEY_LIQUEUR, HERB_LIQUEUR,
            BERRY_LIQUEUR, VANILLA_LIQUEUR, MAPLE_LIQUEUR, CREAM_LIQUEUR);

    /** The jar, in the creative tab after the Bottle Rack. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(INFUSION_JAR_ITEM);
    /** The liqueurs, after the spirits. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.copyOf(ALL);

    // --- Tags

    /** Every liqueur. */
    public static final TagKey<Item> LIQUEURS = ItemTags.create(ReikosFarming.id("liqueurs"));
    /** What liqueurs are steeped from: every spirit ({@code reikosfarming:spirits}). */
    public static final TagKey<Item> LIQUEUR_SPIRITS = ItemTags.create(ReikosFarming.id("liqueur_spirits"));
    /** What sweetens a liqueur: sugar, and anything in {@code c:sugar} (Maple Sugar, Molasses). */
    public static final TagKey<Item> LIQUEUR_SWEETENERS = ItemTags.create(ReikosFarming.id("liqueur_sweeteners"));
    /** What flavours Coffee Liqueur: roasted coffee beans. */
    public static final TagKey<Item> COFFEE_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/coffee"));
    /** What flavours Chocolate Liqueur: cocoa powder ({@code c:cocoapowder}, HarvestCraft's too) and roasted cocoa beans. */
    public static final TagKey<Item> CHOCOLATE_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/chocolate"));
    /** What flavours Honey Liqueur: honey bottles and {@code c:honey}. */
    public static final TagKey<Item> HONEY_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/honey"));
    /** What flavours Herb Liqueur: Dried Herbs and Dried Chamomile. */
    public static final TagKey<Item> HERB_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/herb"));
    /** What flavours Berry Liqueur: sweet berries, and HarvestCraft's strawberries, raspberries, blueberries and the rest. */
    public static final TagKey<Item> BERRY_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/berry"));
    /** What flavours Vanilla Liqueur: vanilla pods and ground vanilla, HarvestCraft's too. */
    public static final TagKey<Item> VANILLA_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/vanilla"));
    /** What flavours Maple Liqueur: maple syrup. */
    public static final TagKey<Item> MAPLE_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/maple"));
    /** What makes Cream Liqueur creamy: milk bottles. */
    public static final TagKey<Item> CREAM_FLAVORS = ItemTags.create(ReikosFarming.id("liqueur_flavors/cream"));

    private Liqueurs() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Liqueurs::registerCapabilities);
    }

    /** Hoppers fill the jar and take out the liqueur. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INFUSION_JAR_BLOCK_ENTITY.get(), (jar, side) -> jar.getItemHandler());
    }

    /** A bottle of liqueur: a little filling, always drinkable, the glass bottle back, with two effects. */
    private static DeferredItem<DrinkItem> liqueur(String name, Holder<MobEffect> effect, int ticks, Holder<MobEffect> extra,
            int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties().stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible()
                        .usingConvertsTo(Items.GLASS_BOTTLE)
                        .effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F)
                        .effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F)
                        .build())));
    }
}
