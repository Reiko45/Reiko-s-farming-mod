package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushroom;
import io.github.reiko45.reikosfarming.peanut.PeanutCropBlock;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.grainspirits.SorghumCropBlock;
import io.github.reiko45.reikosfarming.grain.GrainCropBlock;
import io.github.reiko45.reikosfarming.grain.Grains;
import io.github.reiko45.reikosfarming.tea.BushKind;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.textiles.FiberCropBlock;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.soy.SoybeanCropBlock;
import io.github.reiko45.reikosfarming.corn.CornCropBlock;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.sake.RiceCropBlock;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;

/**
 * The list of crops the Farmer's Almanac describes, worked out from the game's registries so it
 * covers vanilla, HarvestCraft and any other mod's crops without a hand-kept list.
 *
 * <p>Every {@link CropBlock} becomes an entry, except the hybrids' shiny forms. HarvestCraft Trees' fruit blocks are listed as tree
 * fruit. A few vanilla plants that grow differently (melons, nether wart, sugar cane and so on)
 * get hand-written entries.
 */
public final class Almanac {
    private Almanac() {
    }

    public enum Kind {
        /** Planted from a seed on farmland. */
        FIELD,
        /** Grows on a tree. */
        TREE,
        /** A vanilla plant with its own rules, described by a lang key. */
        SPECIAL,
        /** A mushroom or truffle, planted on a Mushroom Bed in the dark. */
        CELLAR
    }

    /**
     * One crop.
     *
     * @param name     what it is called in the book: the produce, or the seed if there is no produce
     * @param kind     how it grows
     * @param modId    the mod that adds it
     * @param seed     what you plant (for tree fruit, the fruit, or the sapling if the fruit is not known)
     * @param produce  what a ripe plant gives, or null when unknown
     * @param stages   growth stages, or 0 for special plants
     * @param sapling  for tree fruit, the sapling that grows the tree, or null
     * @param key      for special plants, the lang key prefix for its text
     */
    public record Entry(Component name, Kind kind, String modId, Item seed, @Nullable Item produce, int stages,
            @Nullable Item sapling, String key) {
        public String sortKey() {
            return name.getString().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Vanilla plants that are not CropBlocks: item shown, lang key suffix. */
    private static final List<Special> SPECIALS = List.of(
            new Special(Items.MELON_SEEDS, Items.MELON_SLICE, "melon"),
            new Special(Items.PUMPKIN_SEEDS, Items.PUMPKIN, "pumpkin"),
            new Special(Items.PITCHER_POD, Items.PITCHER_PLANT, "pitcher_plant"),
            new Special(Items.NETHER_WART, Items.NETHER_WART, "nether_wart"),
            new Special(Items.SUGAR_CANE, Items.SUGAR_CANE, "sugar_cane"),
            new Special(Items.COCOA_BEANS, Items.COCOA_BEANS, "cocoa_beans"),
            new Special(Items.SWEET_BERRIES, Items.SWEET_BERRIES, "sweet_berries"));

    private record Special(Item seed, Item produce, String key) {
    }

    /** Every crop, sorted by name. */
    public static List<Entry> entries(Level level) {
        List<Entry> entries = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof CropBlock crop) || block instanceof HybridCropBlock hybrid && hybrid.isShiny()) {
                continue; // a shiny hybrid is told about on its plain form's page
            }
            if (block instanceof FiberCropBlock && FiberKind.harvestCraftReplaces()) {
                continue; // HarvestCraft's own flax and cotton have the pages, so there's one of each to find
            }
            if (block instanceof SoybeanCropBlock && SoyFoods.harvestCraftReplaces()) {
                continue; // and its own soybean
            }
            if (block instanceof CornCropBlock && CornDrying.harvestCraftReplaces()) {
                continue; // and its own corn
            }
            if (block instanceof RiceCropBlock && SakeBrewing.harvestCraftReplaces()) {
                continue; // and its own rice
            }
            if (block instanceof SorghumCropBlock && GrainSpirits.harvestCraftReplaces()) {
                continue; // and its own sorghum
            }
            if (block instanceof PeanutCropBlock && Peanuts.harvestCraftReplaces()) {
                continue; // and its own peanut
            }
            if (block instanceof GrainCropBlock grain && Grains.harvestCraftReplaces(grain.kind())) {
                continue; // and its own rye, barley and oats (it has no spelt)
            }
            if (block instanceof io.github.reiko45.reikosfarming.spread.SpreadCropBlock
                    && io.github.reiko45.reikosfarming.spread.Spreads.harvestCraftReplaces()) {
                continue; // and its own chickpeas and garlic
            }
            if (block instanceof io.github.reiko45.reikosfarming.rootcrop.RootCropBlock root && root.kind().harvestCraftReplaces()) {
                continue; // and its own ginger
            }
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            int stages = crop.getMaxAge() + 1;
            if (id.getNamespace().equals(HarvestCraftCompat.TREES)) {
                // HarvestCraft's fruit blocks all report wheat seeds as their item, so go by name:
                // block pamcherry, fruit cherryitem, sapling cherry_sapling.
                String name = id.getPath().startsWith("pam") ? id.getPath().substring(3) : id.getPath();
                Item fruit = item(id.getNamespace(), name + "item");
                Item sapling = item(id.getNamespace(), name + "_sapling");
                if (fruit == null && sapling == null) {
                    continue;
                }
                Item shown = fruit != null ? fruit : sapling;
                entries.add(new Entry(new ItemStack(shown).getHoverName(), Kind.TREE, id.getNamespace(), shown, fruit, stages,
                        sapling, ""));
                continue;
            }
            if (crop instanceof MushroomCropBlock mushroom) {
                // Planted and picked as itself, on a Mushroom Bed.
                Item spawn = mushroom.spawn().asItem();
                entries.add(new Entry(new ItemStack(spawn).getHoverName(), Kind.CELLAR, id.getNamespace(), spawn, spawn, stages, null, ""));
                continue;
            }
            ItemStack clone = crop.getCloneItemStack(level, BlockPos.ZERO, crop.defaultBlockState());
            if (clone.isEmpty()) {
                continue;
            }
            Item seed = clone.getItem();
            Item produce = produceFor(seed);
            Component name = (produce != null ? new ItemStack(produce) : clone).getHoverName();
            entries.add(new Entry(name, Kind.FIELD, id.getNamespace(), seed, produce, stages, null, ""));
        }
        for (Special special : SPECIALS) {
            entries.add(new Entry(new ItemStack(special.produce()).getHoverName(), Kind.SPECIAL, "minecraft",
                    special.seed(), special.produce(), 0, null, special.key()));
        }
        // Grapes and hops grow on a Trellis, which isn't a crop block.
        Item grapes = Vineyard.GRAPES.get();
        entries.add(new Entry(new ItemStack(grapes).getHoverName(), Kind.SPECIAL, ReikosFarming.MOD_ID, grapes, grapes, 0, null, "grapes"));
        // Tea and coffee grow on bushes planted from cuttings, which aren't crop blocks either. They go by the bush's name,
        // as with HarvestCraft their leaves and beans are HarvestCraft's, which has its own tea and coffee crops too.
        for (BushKind bush : BushKind.values()) {
            String key = bush.getSerializedName() + "_bush";
            entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + "." + key), Kind.SPECIAL, ReikosFarming.MOD_ID,
                    bush.cutting(), bush.produce(), 0, null, key));
        }
        // The spice garden's plants are bushes planted from cuttings too, named by the plant: with HarvestCraft their spices are
        // HarvestCraft Trees', whose own peppercorn, cinnamon and vanilla trees have pages of their own.
        for (SpiceKind spice : SpiceKind.values()) {
            String key = spice.blockName();
            entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + "." + key), Kind.SPECIAL, ReikosFarming.MOD_ID,
                    spice.cutting(), spice.produce(), 0, null, key));
        }
        // The mulberry bush too, named by the bush: with HarvestCraft its berries are HarvestCraft's, whose own mulberry crop has
        // a page of its own. The bush is grown for the leaves silkworms eat.
        entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + ".mulberry_bush"), Kind.SPECIAL,
                ReikosFarming.MOD_ID, Sericulture.MULBERRY_CUTTING.get(), Sericulture.MULBERRY_LEAVES.get(), 0, null, "mulberry_bush"));
        // The juniper bush and the agave are planted from cuttings and pups too, named by the plant: with HarvestCraft its juniper
        // berries are HarvestCraft's, whose own juniper and agave crops have pages of their own.
        entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + ".juniper_bush"), Kind.SPECIAL,
                ReikosFarming.MOD_ID, Spirits.JUNIPER_CUTTING.get(), Spirits.juniperBerries(), 0, null, "juniper_bush"));
        entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + ".agave"), Kind.SPECIAL,
                ReikosFarming.MOD_ID, Spirits.AGAVE_PUP.get(), Spirits.AGAVE_HEART.get(), 0, null, "agave"));
        // Wormwood is planted from cuttings too, and cut like a juniper bush is picked.
        entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + ".wormwood_plant"), Kind.SPECIAL,
                ReikosFarming.MOD_ID, FortifiedWines.WORMWOOD_CUTTING.get(), FortifiedWines.WORMWOOD.get(), 0, null, "wormwood_plant"));
        Item hops = Brewing.HOPS.get();
        entries.add(new Entry(new ItemStack(hops).getHoverName(), Kind.SPECIAL, ReikosFarming.MOD_ID, hops, hops, 0, null, "hops"));
        // Shiitake and oyster mushrooms grow on logs in the shade, started by pushing a mushroom into a log: named by the log.
        for (LogMushroom mushroom : LogMushroom.values()) {
            String key = mushroom.getSerializedName() + "_log";
            entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + "." + key), Kind.SPECIAL, ReikosFarming.MOD_ID,
                    mushroom.mushroom(), mushroom.mushroom(), 0, null, key));
        }
        // Bamboo shoots come up round a bamboo grove, and a shoot planted starts one.
        Item shoot = BambooGrove.BAMBOO_SHOOT.get();
        entries.add(new Entry(new ItemStack(shoot).getHoverName(), Kind.SPECIAL, ReikosFarming.MOD_ID, shoot, shoot, 0, null, "bamboo_shoot"));
        // The saffron crocus grows from a corm and is picked by hand, strand by strand: named by the plant.
        entries.add(new Entry(Component.translatable("block." + ReikosFarming.MOD_ID + ".saffron_crocus"), Kind.SPECIAL, ReikosFarming.MOD_ID,
                io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON_CORM.get(),
                io.github.reiko45.reikosfarming.rootcrop.RootSpices.SAFFRON.get(), 0, null, "saffron_crocus"));
        entries.sort(Comparator.comparing(Entry::sortKey));
        return entries;
    }

    /** The mod's display name, e.g. "Pam's HarvestCraft 2 - Crops". */
    public static String modName(String modId) {
        return ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    /**
     * What a seed grows into, by pairing {@code c:seeds/<name>} with {@code c:crops/<name>}. Crops
     * that are their own seed (carrots, potatoes) return themselves.
     */
    @Nullable
    public static Item produceFor(Item seed) {
        ItemStack stack = new ItemStack(seed);
        if (stack.is(Tags.Items.CROPS)) {
            return seed;
        }
        return stack.getTags()
                .filter(tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().startsWith("seeds/"))
                .map(tag -> cropInTag(seed, tag.location().getPath().substring("seeds/".length())))
                .flatMap(Optional::stream)
                .findFirst()
                .orElse(null);
    }

    private static Optional<Item> cropInTag(Item seed, String name) {
        TagKey<Item> cropTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/" + name));
        Optional<HolderSet.Named<Item>> crops = BuiltInRegistries.ITEM.getTag(cropTag);
        // Two mods can share a tag (this mod's flax and HarvestCraft's are both in c:crops/flax): the seed's own mod's crop first.
        String mod = BuiltInRegistries.ITEM.getKey(seed).getNamespace();
        return crops.flatMap(set -> set.stream().map(Holder::value).filter(item -> item != seed)
                .min(Comparator.comparing((Item item) -> !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(mod))));
    }

    @Nullable
    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }
}
