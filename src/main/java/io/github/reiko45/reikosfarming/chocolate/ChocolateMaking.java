package io.github.reiko45.reikosfarming.chocolate;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The chocolate workshop: cocoa beans roasted over a fire, and a Chocolate Grinder whose stone wheels grind them into Cocoa
 * Powder and Cocoa Butter, or with sugar (and milk) into chocolate bars ({@link ChocolateGrindingRecipe}s). It turns by hand,
 * or by a Windmill on Mill Shafts above or a Water Wheel beside, like the Grain Mill and the presses.
 *
 * <ul>
 *   <li>Roasting: cocoa beans roast in a furnace, a smoker or over a campfire into Roasted Cocoa Beans.</li>
 *   <li>Cocoa: with the cocoa sieve fitted, two roasted beans grind into two Cocoa Powder, and a Cocoa Butter runs off.</li>
 *   <li>Chocolate: with the bar mold fitted, two roasted beans and a sugar make two Dark Chocolate; with milk in the grinder
 *       too, three Milk Chocolate. Two Cocoa Butter, a sugar and milk make two White Chocolate.</li>
 *   <li>Hot Cocoa: Cocoa Powder, sugar and a bucket of milk warm into three bottles of it.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 Food Core's desserts ask for {@code c:cocoapowder} and {@code c:chocolatebar}: this mod's cocoa and dark
 * and milk chocolate are in those tags. With Food Core, the grinder makes its own Cocoa Powder and Chocolate Bar (for milk
 * chocolate), and the cocoa recipe its Hot Chocolate, so they go straight into its recipes. HarvestCraft has no dark or white
 * chocolate and no cocoa butter, so those are always this mod's.
 */
public final class ChocolateMaking {
    // --- The grinder

    public static final DeferredBlock<ChocolateGrinderBlock> CHOCOLATE_GRINDER = ModRegistries.BLOCKS.register("chocolate_grinder",
            () -> new ChocolateGrinderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CHOCOLATE_GRINDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHOCOLATE_GRINDER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChocolateGrinderBlockEntity>> CHOCOLATE_GRINDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("chocolate_grinder",
                    () -> BlockEntityType.Builder.of(ChocolateGrinderBlockEntity::new, CHOCOLATE_GRINDER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ChocolateGrindingRecipe>> CHOCOLATE_GRINDING_TYPE =
            ModRegistries.RECIPE_TYPES.register("chocolate_grinding", () -> RecipeType.simple(ReikosFarming.id("chocolate_grinding")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ChocolateGrindingRecipe>> CHOCOLATE_GRINDING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("chocolate_grinding", ChocolateGrindingRecipe.Serializer::new);

    // --- What it makes

    /** Cocoa beans roasted dark and fragrant, ready for the grinder. */
    public static final DeferredItem<Item> ROASTED_COCOA_BEANS = ModRegistries.ITEMS.registerSimpleItem("roasted_cocoa_beans");
    /** Ground roasted beans with the butter pressed out: for baking and Hot Cocoa. In {@code c:cocoapowder}. */
    public static final DeferredItem<Item> COCOA_POWDER = ModRegistries.ITEMS.registerSimpleItem("cocoa_powder");
    /** The pale fat that runs off when cocoa is pressed: it makes White Chocolate. */
    public static final DeferredItem<Item> COCOA_BUTTER = ModRegistries.ITEMS.registerSimpleItem("cocoa_butter");
    /** Roasted beans and sugar: bitter-sweet. In {@code c:chocolatebar}. */
    public static final DeferredItem<Item> DARK_CHOCOLATE = food("dark_chocolate", 4, 0.5F);
    /** Roasted beans, sugar and milk: sweet and creamy. In {@code c:chocolatebar}. */
    public static final DeferredItem<Item> MILK_CHOCOLATE = food("milk_chocolate", 5, 0.4F);
    /** Cocoa butter, sugar and milk, with no cocoa at all. */
    public static final DeferredItem<Item> WHITE_CHOCOLATE = food("white_chocolate", 4, 0.3F);
    /** Cocoa, sugar and milk, warmed and bottled: filling, and it thaws the chill of powder snow. */
    public static final DeferredItem<HotCocoaItem> HOT_COCOA = ModRegistries.ITEMS.register("hot_cocoa", () -> new HotCocoaItem(
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F)
                    .build())));

    /** The grinder, in the creative tab right after the Tofu Press (a windmill turns it the same way). */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CHOCOLATE_GRINDER_ITEM);
    /** What it makes, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ROASTED_COCOA_BEANS, COCOA_POWDER, COCOA_BUTTER, DARK_CHOCOLATE,
            MILK_CHOCOLATE, WHITE_CHOCOLATE, HOT_COCOA);

    // --- Tags

    /** What roasts into Roasted Cocoa Beans: cocoa beans, and any other mod's in {@code c:crops/cocoabeans}. */
    public static final TagKey<Item> ROASTABLE_COCOA = ItemTags.create(ReikosFarming.id("roastable_cocoa"));
    /** Roasted cocoa beans, which the grinder grinds into cocoa and dark and milk chocolate. */
    public static final TagKey<Item> ROASTED_COCOA = ItemTags.create(ReikosFarming.id("roasted_cocoa"));
    /** What sweetens chocolate: sugar, and anything in {@code c:sugar} (Maple Sugar, Molasses). */
    public static final TagKey<Item> CHOCOLATE_SWEETENERS = ItemTags.create(ReikosFarming.id("chocolate_sweeteners"));
    /** Every chocolate bar this mod makes: dark, milk and white. */
    public static final TagKey<Item> CHOCOLATES = ItemTags.create(ReikosFarming.id("chocolates"));
    /** Cocoa powder, of any mod: HarvestCraft's {@code c:cocoapowder}, which its chocolate milk, cocoa and cakes ask for. */
    public static final TagKey<Item> C_COCOA_POWDER = common("cocoapowder");
    /** Chocolate bars, of any mod: HarvestCraft's {@code c:chocolatebar}, which its chocolate desserts ask for. */
    public static final TagKey<Item> C_CHOCOLATE_BAR = common("chocolatebar");

    private ChocolateMaking() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ChocolateMaking::registerCapabilities);
    }

    /** Hoppers feed the grinder with beans and sugar and take out what it made and the cocoa butter. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHOCOLATE_GRINDER_BLOCK_ENTITY.get(), (grinder, side) -> grinder.getItemHandler());
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
