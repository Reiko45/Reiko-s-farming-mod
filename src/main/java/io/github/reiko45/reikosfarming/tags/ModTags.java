package io.github.reiko45.reikosfarming.tags;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Item tags this mod reads. Using tags instead of item IDs is what lets the mod work with
 * Pam's HarvestCraft 2 without depending on it: HarvestCraft fills these {@code c:} tags in,
 * and so do vanilla (through NeoForge) and many other farming mods.
 *
 * <p>For NeoForge's own convention tags, such as {@code c:foods/fruit}, use
 * {@link net.neoforged.neoforge.common.Tags.Items} instead.
 */
public final class ModTags {
    private ModTags() {
    }

    public static final class Blocks {
        /** Crops that right-click harvesting works on. Must also be a ripe CropBlock. */
        public static final TagKey<Block> RIGHT_CLICK_HARVESTABLE = BlockTags.create(ReikosFarming.id("right_click_harvestable"));
        /** Plants that watering cans and sprinklers help grow. */
        public static final TagKey<Block> WATERABLE = BlockTags.create(ReikosFarming.id("waterable"));
        /** Glass that makes a greenhouse: plants under it need no water and grow faster. */
        public static final TagKey<Block> GREENHOUSE_GLASS = BlockTags.create(ReikosFarming.id("greenhouse_glass"));
        /** Crops whose ripe harvest can come out silver or gold quality. */
        public static final TagKey<Block> QUALITY_CROPS = BlockTags.create(ReikosFarming.id("quality_crops"));
        /** Crops that can catch blight or pests. Must also be a CropBlock. */
        public static final TagKey<Block> DISEASE_PRONE = BlockTags.create(ReikosFarming.id("disease_prone"));
        /** Ground a lowered plow turns into farmland. */
        public static final TagKey<Block> PLOWABLE = BlockTags.create(ReikosFarming.id("plowable"));
        /** Storage a Farm Golem unloads its harvest into, when it's by the golem's home. Must take items from pipes. */
        public static final TagKey<Block> FARM_GOLEM_STORAGE = BlockTags.create(ReikosFarming.id("farm_golem_storage"));

        private Blocks() {
        }
    }

    public static final class EntityTypes {
        /** Animals that Animal Feed works on: farm animals that breed and grow up. */
        public static final TagKey<EntityType<?>> EATS_ANIMAL_FEED =
                TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("eats_animal_feed"));

        private EntityTypes() {
        }
    }

    public static final class Items {
        /** What a Produce Crate holds: crops, fruit, vegetables, berries, nuts and seeds. */
        public static final TagKey<Item> CRATE_STORABLE = ItemTags.create(ReikosFarming.id("crate_storable"));
        /** What a Seed Bag holds and plants. Only items that plant a block are taken. */
        public static final TagKey<Item> SEED_BAG_SEEDS = ItemTags.create(ReikosFarming.id("seed_bag_seeds"));
        /** What a Seed Vault stores. Only plain items (no names or other data) are taken. */
        public static final TagKey<Item> SEED_VAULT_SEEDS = ItemTags.create(ReikosFarming.id("seed_vault_seeds"));
        /**
         * Crops a Grocer villager may ask to buy in silver or gold quality. Only edible produce
         * that can come out with a quality is picked from it.
         */
        public static final TagKey<Item> GROCER_BUYS = ItemTags.create(ReikosFarming.id("grocer_buys"));
        /** Crops left out of the Seed Catalog: a crop whose seed or produce is in it isn't needed to fill it. */
        public static final TagKey<Item> SEED_CATALOG_IGNORED = ItemTags.create(ReikosFarming.id("seed_catalog_ignored"));

        /** Every harvested crop, e.g. HarvestCraft's tomato is in {@code c:crops/tomato}. */
        public static final TagKey<Item> CROPS = common("crops");
        /** Every plantable seed, e.g. {@code c:seeds/tomato}. */
        public static final TagKey<Item> SEEDS = common("seeds");

        // Groupings that HarvestCraft 2 uses (note: these are not NeoForge's c:foods/... tags).
        public static final TagKey<Item> FRUITS = common("fruits");
        public static final TagKey<Item> VEGETABLES = common("vegetables");
        public static final TagKey<Item> BERRIES = common("berries");
        public static final TagKey<Item> NUTS = common("nuts");
        public static final TagKey<Item> GRAIN = common("grain");

        // HarvestCraft 2 Food Core cooking tools. Recipes use these as ingredients that are
        // kept in the crafting grid.
        public static final TagKey<Item> TOOL_CUTTING_BOARD = common("tool_cuttingboard");
        public static final TagKey<Item> TOOL_POT = common("tool_pot");
        public static final TagKey<Item> TOOL_SKILLET = common("tool_skillet");
        public static final TagKey<Item> TOOL_SAUCEPAN = common("tool_saucepan");
        public static final TagKey<Item> TOOL_BAKEWARE = common("tool_bakeware");
        public static final TagKey<Item> TOOL_MIXING_BOWL = common("tool_mixingbowl");
        public static final TagKey<Item> TOOL_JUICER = common("tool_juicer");
        public static final TagKey<Item> TOOL_GRINDER = common("tool_grinder");
        public static final TagKey<Item> TOOL_ROLLER = common("tool_roller");

        // HarvestCraft 2 Food Core pantry items that its recipes (and the hybrid dishes' cookware recipes) use.
        public static final TagKey<Item> BUTTER = common("butter");
        /** Cheese: HarvestCraft's, and Aged Cheese cut from an Aged Cheese Wheel. */
        public static final TagKey<Item> CHEESE = common("cheese");
        /** Milk, HarvestCraft's tag: milk buckets, its Fresh Milk, soy milk, and our Goat Milk. Most of its milk recipes take it. */
        public static final TagKey<Item> MILK = common("milk");
        public static final TagKey<Item> STOCK = common("stock");
        public static final TagKey<Item> COOKING_OIL = common("cookingoil");
        public static final TagKey<Item> COOKED_BEEF = common("cookedbeef");
        public static final TagKey<Item> DOUGH = common("dough");
        public static final TagKey<Item> SUGAR = common("sugar");
        /** Fresh water or a water bucket. */
        public static final TagKey<Item> WATER = common("water");
        /** Truffles, HarvestCraft's and the Black Truffle. HarvestCraft puts this tag in {@code c:mushrooms}. */
        public static final TagKey<Item> TRUFFLES = common("mushrooms/truffle");

        private Items() {
        }

        /** {@code c:crops/<name>}, e.g. {@code crop("tomato")}. */
        public static TagKey<Item> crop(String name) {
            return common("crops/" + name);
        }

        /** {@code c:seeds/<name>}, e.g. {@code seed("tomato")}. */
        public static TagKey<Item> seed(String name) {
            return common("seeds/" + name);
        }

        /** {@code c:fruits/<name>}, e.g. {@code fruit("banana")}. */
        public static TagKey<Item> fruit(String name) {
            return common("fruits/" + name);
        }

        private static TagKey<Item> common(String path) {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
        }
    }
}
