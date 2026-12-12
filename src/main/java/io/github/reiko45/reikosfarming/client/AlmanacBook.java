package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.crossbreeding.ClientDiscoveries;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Builds the Farmer's Almanac pages and opens them in the vanilla book screen. Client only.
 *
 * <p>Pages: a title page, the basics, this mod's tools, crossbreeding and the crosses this player
 * has found, shiny mutations and the shiny hybrids this player has seen, a clickable index, then
 * one page for each crop (more if the text runs long).
 */
public final class AlmanacBook {
    /** The book screen's text area: 114 pixels wide, 14 lines tall. */
    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_LINES = 14;
    private static final int INDEX_LINES_PER_PAGE = 12;
    private static final String KEY = "almanac.reikosfarming.";

    private AlmanacBook() {
    }

    public static void open(Level level) {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess(pages(level))));
    }

    public static List<Component> pages(Level level) {
        Font font = Minecraft.getInstance().font;
        List<Almanac.Entry> entries = Almanac.entries(level);

        List<Component> front = new ArrayList<>();
        front.add(join(List.of(
                Component.translatable(KEY + "title").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD),
                Component.translatable(KEY + "subtitle", entries.size()),
                Component.translatable(KEY + "how_to_use").withStyle(ChatFormatting.DARK_GRAY))));
        front.addAll(paginate(font, List.of(
                heading("basics"),
                Component.translatable(KEY + "basics.1"),
                Component.translatable(KEY + "basics.2"),
                Component.translatable(KEY + "basics.3"),
                Component.translatable(KEY + "basics.4"),
                Component.translatable(KEY + "basics.5"),
                Component.translatable(KEY + "basics.6")), true));
        List<Component> tools = new ArrayList<>();
        tools.add(heading("tools"));
        for (String tool : List.of("sickles", "watering_can", "sprinkler", "sprayer", "seed_bag", "produce_crate", "seed_maker",
                "rain_collector", "irrigation_pipe", "compost_bin", "scarecrow", "greenhouse_glass", "auto_harvester", "animal_feed", "plow",
                "seeder", "crop_sticks", "hybrid_dishes")) {
            tools.add(Component.translatable(KEY + "tools." + tool));
        }
        // Soil fertilizers go with the Compost Bin's Fertilizer, and the Apiary with the other farm blocks.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.compost_bin")) + 1, Component.translatable(KEY + "tools.fertilizers"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.scarecrow")) + 1, Component.translatable(KEY + "tools.apiary"));
        // The Mushroom Bed after the greenhouse: the other place things grow indoors. The Hydroponic Tray and the
        // Greenhouse Controller come between them.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.greenhouse_glass")) + 1, Component.translatable(KEY + "tools.mushroom_bed"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.greenhouse_glass")) + 1,
                List.of(Component.translatable(KEY + "tools.hydroponic_tray"), Component.translatable(KEY + "tools.greenhouse_controller")));
        // Spreading mushrooms with spores right after the bed, and the scarecrow's outfits right after it.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.mushroom_bed")) + 1, Component.translatable(KEY + "tools.mushroom_spores"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.scarecrow")) + 1, Component.translatable(KEY + "tools.scarecrow_outfits"));
        // The tractor's upgrades after its attachments.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seeder")) + 1, Component.translatable(KEY + "tools.tractor_upgrades"));
        // The Farm Trailer after the tractor's upgrades, and the Farm Sign after the Produce Crate.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.tractor_upgrades")) + 1, Component.translatable(KEY + "tools.farm_trailer"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.produce_crate")) + 1, Component.translatable(KEY + "tools.farm_sign"));
        // The Feeding Trough and Silo go with the Animal Feed they hand out and make.
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.animal_feed")) + 1,
                List.of(Component.translatable(KEY + "tools.feeding_trough"), Component.translatable(KEY + "tools.silo")));
        // The Drying Rack after the Seed Maker, the other block that turns crops into something else,
        // and the Fish Feeder after the Silo, with the other ways to feed animals.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.seed_maker")) + 1, Component.translatable(KEY + "tools.drying_rack"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.silo")) + 1, Component.translatable(KEY + "tools.fish_feeder"));
        // Compost Tea after the pipes that carry it, and the vineyard after the Drying Rack.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.irrigation_pipe")) + 1, Component.translatable(KEY + "tools.compost_tea"));
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1, Component.translatable(KEY + "tools.vineyard"));
        // The Farm Golem after the Auto-Harvester: both pick and replant ripe crops by themselves.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.auto_harvester")) + 1, Component.translatable(KEY + "tools.farm_golem"));
        // Beeswax right after the Apiary it comes from, and the Butter Churn and Cheese Press after
        // the Drying Rack, with the other blocks that turn what the farm makes into food.
        tools.add(tools.indexOf(Component.translatable(KEY + "tools.apiary")) + 1, Component.translatable(KEY + "tools.beeswax"));
        tools.addAll(tools.indexOf(Component.translatable(KEY + "tools.drying_rack")) + 1,
                List.of(Component.translatable(KEY + "tools.butter_churn"), Component.translatable(KEY + "tools.cheese_press")));
        front.addAll(paginate(font, tools, true));

        List<RecipeHolder<CrossbreedingRecipe>> crosses = crosses(level);
        front.addAll(paginate(font, crossbreedingParagraphs(), true));
        front.addAll(paginate(font, foundCrossLines(crosses), false));
        front.addAll(paginate(font, mutationParagraphs(), true));
        front.addAll(paginate(font, seenShinyLines(), false));
        Map<Block, List<RecipeHolder<CrossbreedingRecipe>>> crossesByHybrid = new HashMap<>();
        for (RecipeHolder<CrossbreedingRecipe> cross : crosses) {
            crossesByHybrid.computeIfAbsent(cross.value().result(), block -> new ArrayList<>()).add(cross);
        }

        // Crop pages first, so the index knows which page each crop starts on.
        int indexPages = Math.max(1, (entries.size() + INDEX_LINES_PER_PAGE - 1) / INDEX_LINES_PER_PAGE);
        int firstCropPage = front.size() + indexPages + 1; // page numbers start at 1
        List<Component> cropPages = new ArrayList<>();
        List<Integer> startPages = new ArrayList<>();
        for (Almanac.Entry entry : entries) {
            startPages.add(firstCropPage + cropPages.size());
            cropPages.addAll(paginate(font, cropParagraphs(entry, crossesByHybrid), false));
        }

        List<Component> pages = new ArrayList<>(front);
        for (int page = 0; page < indexPages; page++) {
            List<Component> lines = new ArrayList<>();
            lines.add(heading("index"));
            for (int i = page * INDEX_LINES_PER_PAGE; i < Math.min(entries.size(), (page + 1) * INDEX_LINES_PER_PAGE); i++) {
                lines.add(Component.literal("• ").append(entries.get(i).name()).withStyle(Style.EMPTY
                        .withColor(ChatFormatting.DARK_BLUE)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.CHANGE_PAGE, String.valueOf(startPages.get(i))))));
            }
            pages.add(joinLines(lines));
        }
        pages.addAll(cropPages);
        return pages;
    }

    /** Every cross in the game, sorted by the hybrid's name. */
    private static List<RecipeHolder<CrossbreedingRecipe>> crosses(Level level) {
        List<RecipeHolder<CrossbreedingRecipe>> crosses =
                new ArrayList<>(level.getRecipeManager().getAllRecipesFor(ModRegistries.CROSSBREEDING_TYPE.get()));
        crosses.sort(Comparator.comparing((RecipeHolder<CrossbreedingRecipe> cross) ->
                Crossbreeding.cropName(cross.value().result()).getString()).thenComparing(cross -> cross.id().toString()));
        return crosses;
    }

    /** How crossbreeding works. */
    private static List<Component> crossbreedingParagraphs() {
        return List.of(
                heading("crossbreeding"),
                Component.translatable(KEY + "crossbreeding.1"),
                Component.translatable(KEY + "crossbreeding.2"),
                Component.translatable(KEY + "crossbreeding.3"));
    }

    /** The crosses this player has found, one per line, under a count of how many there are in all. */
    private static List<Component> foundCrossLines(List<RecipeHolder<CrossbreedingRecipe>> crosses) {
        List<RecipeHolder<CrossbreedingRecipe>> found = crosses.stream().filter(cross -> ClientDiscoveries.has(cross.id())).toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "crossbreeding.found", found.size(), crosses.size())
                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (found.isEmpty()) {
            lines.add(Component.translatable(KEY + "crossbreeding.none").withStyle(ChatFormatting.DARK_GRAY));
        }
        for (RecipeHolder<CrossbreedingRecipe> cross : found) {
            lines.add(Component.translatable(KEY + "crossbreeding.cross", Crossbreeding.parentNames(cross.value()),
                    Crossbreeding.cropName(cross.value().result()).copy().withStyle(ChatFormatting.DARK_BLUE)));
        }
        return lines;
    }

    /** How shiny mutations work. */
    private static List<Component> mutationParagraphs() {
        return List.of(
                heading("mutations"),
                Component.translatable(KEY + "mutations.1"),
                Component.translatable(KEY + "mutations.2"));
    }

    /** The last word on mutations, then the shiny hybrids this player has seen sprout, under a count of how many there are. */
    private static List<Component> seenShinyLines() {
        List<HybridCrops.Hybrid> seen = HybridCrops.ALL.stream().filter(AlmanacBook::hasSeenShiny).toList();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "mutations.3"));
        lines.add(Component.empty());
        lines.add(Component.translatable(KEY + "mutations.found", seen.size(), HybridCrops.ALL.size())
                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (seen.isEmpty()) {
            lines.add(Component.translatable(KEY + "mutations.none").withStyle(ChatFormatting.DARK_GRAY));
        }
        for (HybridCrops.Hybrid hybrid : seen) {
            lines.add(Component.literal("✦ ").append(Mutations.shinyName(hybrid.shinyCrop().get())).withStyle(ChatFormatting.DARK_AQUA));
        }
        return lines;
    }

    private static boolean hasSeenShiny(HybridCrops.Hybrid hybrid) {
        return ClientDiscoveries.hasShiny(BuiltInRegistries.BLOCK.getKey(hybrid.shinyCrop().get()));
    }

    private static List<Component> cropParagraphs(Almanac.Entry entry, Map<Block, List<RecipeHolder<CrossbreedingRecipe>>> crossesByHybrid) {
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(entry.name().copy().withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        if (!entry.modId().equals("minecraft")) {
            paragraphs.add(Component.literal(Almanac.modName(entry.modId())).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        List<RecipeHolder<CrossbreedingRecipe>> parents = entry.seed() instanceof BlockItem blockItem
                ? crossesByHybrid.getOrDefault(blockItem.getBlock(), List.of()) : List.of();
        if (!parents.isEmpty()) {
            List<Component> known = parents.stream().filter(cross -> ClientDiscoveries.has(cross.id()))
                    .map(cross -> Crossbreeding.parentNames(cross.value())).toList();
            MutableComponent from = Component.empty();
            for (int i = 0; i < known.size(); i++) {
                from.append(i == 0 ? Component.empty() : Component.translatable(KEY + "hybrid.or")).append(known.get(i));
            }
            paragraphs.add(known.isEmpty()
                    ? Component.translatable(KEY + "hybrid.unknown")
                    : Component.translatable(KEY + "hybrid.from", from.withStyle(ChatFormatting.DARK_BLUE)));
        }
        if (entry.seed() instanceof BlockItem blockItem) {
            HybridCrops.of(blockItem.getBlock()).ifPresent(hybrid -> paragraphs.add(hasSeenShiny(hybrid)
                    ? Component.translatable(KEY + "hybrid.shiny_seen",
                            Mutations.shinyName(hybrid.shinyCrop().get()).copy().withStyle(ChatFormatting.DARK_AQUA))
                    : Component.translatable(KEY + "hybrid.shiny_unseen").withStyle(ChatFormatting.DARK_GRAY)));
        }
        switch (entry.kind()) {
            case FIELD -> {
                Component seed = name(entry.seed());
                paragraphs.add(entry.produce() == entry.seed()
                        ? Component.translatable(KEY + "field.plant_itself", seed)
                        : Component.translatable(KEY + "field.plant", seed));
                paragraphs.add(Component.translatable(KEY + "field.grow", entry.stages()));
                if (entry.produce() != null) {
                    paragraphs.add(Component.translatable(KEY + "gives", name(entry.produce())));
                    if (entry.produce() != entry.seed() && SeedMaking.seedFor(new ItemStack(entry.produce())) == entry.seed()) {
                        paragraphs.add(Component.translatable(KEY + "field.more_seeds", name(entry.produce())));
                    }
                }
            }
            case TREE -> {
                paragraphs.add(entry.sapling() != null
                        ? Component.translatable(KEY + "tree.plant", name(entry.sapling()))
                        : Component.translatable(KEY + "tree.plant_unknown"));
                paragraphs.add(Component.translatable(KEY + "tree.grow", entry.stages()));
                if (entry.produce() != null) {
                    paragraphs.add(Component.translatable(KEY + "gives", name(entry.produce())));
                }
            }
            case SPECIAL -> paragraphs.add(Component.translatable(KEY + "special." + entry.key()));
            case CELLAR -> {
                MushroomCropBlock crop = MushroomFarm.cropFor(new ItemStack(entry.seed()));
                paragraphs.add(Component.translatable(KEY + "cellar.plant", name(entry.seed())));
                if (crop != null) {
                    paragraphs.add(Component.translatable(KEY + "cellar.grow", entry.stages(), crop.maxLight()));
                    if (!crop.isTruffle()) {
                        paragraphs.add(Component.translatable(KEY + "cellar.truffle", name(MushroomFarm.BLACK_TRUFFLE.get())));
                    }
                }
            }
        }
        List<Component> fits = new ArrayList<>();
        if (entry.produce() != null && ProduceCrateBlockEntity.isStorable(new ItemStack(entry.produce()))) {
            fits.add(blueText("block.reikosfarming.produce_crate"));
        }
        if (SeedBagItem.canHold(new ItemStack(entry.seed()))) {
            fits.add(blueText("item.reikosfarming.seed_bag"));
        }
        if (!fits.isEmpty()) {
            MutableComponent list = Component.empty();
            for (int i = 0; i < fits.size(); i++) {
                list.append(i == 0 ? Component.empty() : Component.literal(", ")).append(fits.get(i));
            }
            paragraphs.add(Component.translatable(KEY + "fits", list).withStyle(ChatFormatting.DARK_GRAY));
        }
        return paragraphs;
    }

    private static Component name(net.minecraft.world.item.Item item) {
        return new ItemStack(item).getHoverName().copy().withStyle(ChatFormatting.DARK_BLUE);
    }

    private static Component blueText(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.DARK_BLUE);
    }

    private static Component heading(String key) {
        return Component.translatable(KEY + key).withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD);
    }

    /**
     * Fits paragraphs onto as few pages as possible. With {@code gaps}, paragraphs are separated
     * by a blank line; without, each starts on the next line (used for the crop pages, so each
     * crop fits on one page).
     */
    private static List<Component> paginate(Font font, List<Component> paragraphs, boolean gaps) {
        List<Component> pages = new ArrayList<>();
        List<Component> current = new ArrayList<>();
        int lines = 0;
        for (Component paragraph : paragraphs) {
            int height = font.split(paragraph, PAGE_WIDTH).size();
            int needed = height + (current.isEmpty() || !gaps ? 0 : 1);
            if (!current.isEmpty() && lines + needed > PAGE_LINES) {
                pages.add(gaps ? join(current) : joinLines(current));
                current = new ArrayList<>();
                lines = 0;
                needed = height;
            }
            current.add(paragraph);
            lines += needed;
        }
        if (!current.isEmpty()) {
            pages.add(gaps ? join(current) : joinLines(current));
        }
        return pages;
    }

    /** Paragraphs separated by a blank line. */
    private static Component join(List<Component> paragraphs) {
        MutableComponent page = Component.empty();
        for (int i = 0; i < paragraphs.size(); i++) {
            if (i > 0) {
                page.append("\n\n");
            }
            page.append(paragraphs.get(i));
        }
        return page;
    }

    /** Lines with no gap between them. */
    private static Component joinLines(List<Component> lines) {
        MutableComponent page = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                page.append("\n");
            }
            page.append(lines.get(i));
        }
        return page;
    }
}
