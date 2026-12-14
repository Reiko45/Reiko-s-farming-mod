package io.github.reiko45.reikosfarming.preserve;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Preserving herbs: herb oils, flavoured vinegars and flavoured salts from the kitchen garden and the hot peppers, and pickles from
 * the crock.
 *
 * <ul>
 *   <li>A Salt Pan set out under the open sky and filled with a bucket of water dries in the sun into a crust of Salt to rake up,
 *       two at a time (three by the sea), faster in hot, dry country. It stops in the rain and at night. With HarvestCraft's Food
 *       Core, the pan gives its salt.</li>
 *   <li>Bottles of cooking oil or vinegar steep with a herb in the Infusion Jar, one herb to a bottle: Basil, Rosemary, Garlic and
 *       Chili Oil; Mint, Thyme, Garlic and Chili Vinegar. Salt rubbed with herbs, garlic or a hot pepper makes Herb, Garlic and Chili
 *       Salt; salt in the Smokehouse turns to Smoked Salt.</li>
 *   <li>Each is a seasoning ({@link SeasoningRecipe}): crafted with up to eight of one food, it seasons them all, so each fills a
 *       little more. The chili ones are hot instead, and spice food like a hot sauce.</li>
 *   <li>Hot peppers or garlic in a Fermentation Crock with a vinegar pickle into Pickled Peppers and Pickled Garlic.</li>
 * </ul>
 */
public final class HerbPreserves {
    // --- The Salt Pan

    public static final DeferredBlock<SaltPanBlock> SALT_PAN = ModRegistries.BLOCKS.register("salt_pan",
            () -> new SaltPanBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.0F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SALT_PAN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SALT_PAN);

    /** Salt dried from water in a Salt Pan. In {@code c:salt}, so HarvestCraft's recipes take it too. */
    public static final DeferredItem<Item> SALT = ModRegistries.ITEMS.registerSimpleItem("salt");

    // --- Herb oils and flavoured vinegars, steeped in the Infusion Jar

    public static final DeferredItem<SeasoningItem> BASIL_OIL = bottled("basil_oil");
    public static final DeferredItem<SeasoningItem> ROSEMARY_OIL = bottled("rosemary_oil");
    public static final DeferredItem<SeasoningItem> GARLIC_OIL = bottled("garlic_oil");
    public static final DeferredItem<SeasoningItem> CHILI_OIL = bottled("chili_oil");
    public static final DeferredItem<SeasoningItem> MINT_VINEGAR = bottled("mint_vinegar");
    public static final DeferredItem<SeasoningItem> THYME_VINEGAR = bottled("thyme_vinegar");
    public static final DeferredItem<SeasoningItem> GARLIC_VINEGAR = bottled("garlic_vinegar");
    public static final DeferredItem<SeasoningItem> CHILI_VINEGAR = bottled("chili_vinegar");

    // --- Flavoured salts

    public static final DeferredItem<SeasoningItem> HERB_SALT = seasoning("herb_salt");
    public static final DeferredItem<SeasoningItem> GARLIC_SALT = seasoning("garlic_salt");
    public static final DeferredItem<SeasoningItem> CHILI_SALT = seasoning("chili_salt");
    public static final DeferredItem<SeasoningItem> SMOKED_SALT = seasoning("smoked_salt");

    // --- Pickles from the crock

    /** Hot peppers pickled in vinegar: Mild, and good with anything. */
    public static final DeferredItem<Item> PICKLED_PEPPERS = ModRegistries.ITEMS.registerSimpleItem("pickled_peppers",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build()));
    /** Whole cloves of garlic pickled mellow in vinegar. */
    public static final DeferredItem<Item> PICKLED_GARLIC = ModRegistries.ITEMS.registerSimpleItem("pickled_garlic",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build()));

    /** The herb oils, then the vinegars. */
    public static final List<DeferredItem<SeasoningItem>> INFUSIONS = List.of(BASIL_OIL, ROSEMARY_OIL, GARLIC_OIL, CHILI_OIL,
            MINT_VINEGAR, THYME_VINEGAR, GARLIC_VINEGAR, CHILI_VINEGAR);
    /** The flavoured salts. */
    public static final List<DeferredItem<SeasoningItem>> SALTS = List.of(HERB_SALT, GARLIC_SALT, CHILI_SALT, SMOKED_SALT);

    // --- Seasoned food

    /** What a food was seasoned with, by {@link SeasoningRecipe}: its name shows in the food's tooltip. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> SEASONED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("seasoned",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.byNameCodec()).networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SeasoningRecipe>> SEASONING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("seasoning", () -> new SimpleCraftingRecipeSerializer<>(SeasoningRecipe::new));

    // --- Tags

    /** Seasonings that season food: the herb oils, vinegars and salts that aren't hot (the chili ones spice food instead). */
    public static final TagKey<Item> SEASONINGS = ItemTags.create(ReikosFarming.id("seasonings"));
    /** What a herb oil steeps from in the Infusion Jar: cooking oil ({@code c:cookingoil}: olive and sunflower oil too). */
    public static final TagKey<Item> INFUSING_OILS = ItemTags.create(ReikosFarming.id("infusing_oils"));
    /** What a flavoured vinegar steeps from: vinegar ({@code c:vinegar}, HarvestCraft's too). */
    public static final TagKey<Item> INFUSING_VINEGARS = ItemTags.create(ReikosFarming.id("infusing_vinegars"));
    /** What flavours Herb Salt: fresh rosemary, thyme, basil, mint or parsley, or Dried Herbs. */
    public static final TagKey<Item> SALT_HERBS = ItemTags.create(ReikosFarming.id("salt_herbs"));
    /** Salt: {@code c:salt}, this mod's and HarvestCraft's. */
    public static final TagKey<Item> C_SALT = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "salt"));

    /** The Salt Pan, in the creative tab after the Infusion Jar. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SALT_PAN_ITEM);
    /** Salt, the oils, vinegars and salts, and the pickles, in the creative tab after the kitchen herbs' goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SALT, BASIL_OIL, ROSEMARY_OIL, GARLIC_OIL, CHILI_OIL,
            MINT_VINEGAR, THYME_VINEGAR, GARLIC_VINEGAR, CHILI_VINEGAR, HERB_SALT, GARLIC_SALT, CHILI_SALT, SMOKED_SALT,
            PICKLED_PEPPERS, PICKLED_GARLIC);

    private HerbPreserves() {
    }

    private static DeferredItem<SeasoningItem> seasoning(String name) {
        return ModRegistries.ITEMS.register(name, () -> new SeasoningItem(new Item.Properties()));
    }

    /** A bottled oil or vinegar: the bottle comes back when it seasons or spices food, as a hot sauce's does. */
    private static DeferredItem<SeasoningItem> bottled(String name) {
        return ModRegistries.ITEMS.register(name, () -> new SeasoningItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    }

    /** Whether HarvestCraft's Food Core salt takes the place of this mod's in a Salt Pan. */
    public static boolean harvestCraftSalt() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** The salt a Salt Pan gives: HarvestCraft's when its Food Core is there, otherwise this mod's. */
    public static Item salt() {
        if (harvestCraftSalt()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_CORE, "saltitem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return SALT.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
