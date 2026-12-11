package io.github.reiko45.reikosfarming.catalog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Seed Catalog, a part of the Farmer's Almanac that ticks off every crop a player has found. A crop counts as found
 * the first time the player carries its seed or its produce (or, for tree fruit, its sapling), however they came by it.
 * The catalog lists the same crops as the almanac, in one section for each mod that adds them, less any whose seed or
 * produce is in the {@code reikosfarming:seed_catalog_ignored} item tag (for a crop nobody can get).
 *
 * <p>Filling a section earns a gift (the loot table {@link #SECTION_GIFT}: fertilizer), and filling the whole catalog
 * earns the {@link CornucopiaItem Cornucopia} ({@link #COMPLETE_GIFT}). Each is given once.
 */
public final class SeedCatalog {
    /** How often each player's inventory is checked for new crops, in ticks. */
    public static final int SCAN_EVERY = 20;
    /** The gift key for the whole catalog. Not a valid mod ID, so it can't be mistaken for a section's. */
    public static final String WHOLE = "*";

    public static final ResourceKey<LootTable> SECTION_GIFT =
            ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/seed_catalog/section"));
    public static final ResourceKey<LootTable> COMPLETE_GIFT =
            ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/seed_catalog/complete"));

    /** Each player's progress. Saved on the player and kept when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CatalogProgress>> PROGRESS =
            ModRegistries.ATTACHMENT_TYPES.register("seed_catalog",
                    () -> AttachmentType.builder(() -> CatalogProgress.EMPTY)
                            .serialize(CatalogProgress.CODEC, progress -> !progress.isEmpty())
                            .copyOnDeath()
                            .build());

    public static final DeferredItem<CornucopiaItem> CORNUCOPIA = ModRegistries.ITEMS.register("cornucopia",
            () -> new CornucopiaItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** The server's catalog, worked out from the almanac once the tags are loaded. */
    @Nullable
    private static volatile Catalog serverCatalog;

    private SeedCatalog() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }

    /** A section: the crops one mod adds, in the almanac's order. */
    public record Section(String modId, List<Almanac.Entry> entries) {
        public int found(Set<ResourceLocation> found) {
            return (int) entries.stream().filter(entry -> found.contains(key(entry))).count();
        }

        public boolean complete(Set<ResourceLocation> found) {
            return !entries.isEmpty() && found(found) == entries.size();
        }

        public Component name() {
            return Component.literal(Almanac.modName(modId));
        }
    }

    /**
     * The catalog: every crop in it, sorted by name, the same crops by section, and which crops each item counts for.
     */
    public record Catalog(List<Almanac.Entry> entries, List<Section> sections, Map<Item, List<ResourceLocation>> byItem) {
        public int size() {
            return entries.size();
        }

        public int found(Set<ResourceLocation> found) {
            return (int) entries.stream().filter(entry -> found.contains(key(entry))).count();
        }

        public boolean complete(Set<ResourceLocation> found) {
            return !entries.isEmpty() && found(found) == entries.size();
        }

        public int sectionsComplete(Set<ResourceLocation> found) {
            return (int) sections.stream().filter(section -> section.complete(found)).count();
        }

        /** The crops carrying {@code stack} finds. */
        public List<ResourceLocation> keysFor(ItemStack stack) {
            return stack.isEmpty() ? List.of() : byItem.getOrDefault(stack.getItem(), List.of());
        }

        @Nullable
        public Almanac.Entry entry(ResourceLocation key) {
            for (Almanac.Entry entry : entries) {
                if (key(entry).equals(key)) {
                    return entry;
                }
            }
            return null;
        }
    }

    /** What a crop is known by in the catalog: the ID of what plants it. */
    public static ResourceLocation key(Almanac.Entry entry) {
        return BuiltInRegistries.ITEM.getKey(entry.seed());
    }

    /**
     * The catalog made from the almanac's crops: those that aren't ignored, by section (vanilla's first, then this mod's,
     * then the rest by mod name).
     */
    public static Catalog of(List<Almanac.Entry> almanac) {
        List<Almanac.Entry> entries = new ArrayList<>();
        Set<ResourceLocation> keys = new HashSet<>();
        for (Almanac.Entry entry : almanac) {
            if (ignored(entry.seed()) || entry.produce() != null && ignored(entry.produce()) || !keys.add(key(entry))) {
                continue;
            }
            entries.add(entry);
        }
        Map<String, List<Almanac.Entry>> byMod = new LinkedHashMap<>();
        for (Almanac.Entry entry : entries) {
            byMod.computeIfAbsent(entry.modId(), mod -> new ArrayList<>()).add(entry);
        }
        List<Section> sections = new ArrayList<>();
        byMod.forEach((mod, list) -> sections.add(new Section(mod, List.copyOf(list))));
        sections.sort(Comparator.comparingInt((Section section) -> sectionRank(section.modId()))
                .thenComparing(section -> Almanac.modName(section.modId()).toLowerCase(java.util.Locale.ROOT)));

        Map<Item, List<ResourceLocation>> byItem = new HashMap<>();
        for (Almanac.Entry entry : entries) {
            ResourceLocation key = key(entry);
            addItem(byItem, entry.seed(), key);
            if (entry.produce() != null) {
                addItem(byItem, entry.produce(), key);
            }
            if (entry.sapling() != null) {
                addItem(byItem, entry.sapling(), key);
            }
        }
        // A hybrid's shiny seeds find the hybrid too.
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(hybrid.seeds().get());
            if (keys.contains(key)) {
                addItem(byItem, hybrid.shinySeeds().get(), key);
            }
        }
        byItem.replaceAll((item, list) -> List.copyOf(list));
        return new Catalog(List.copyOf(entries), List.copyOf(sections), Map.copyOf(byItem));
    }

    private static int sectionRank(String modId) {
        return modId.equals("minecraft") ? 0 : modId.equals(ReikosFarming.MOD_ID) ? 1 : 2;
    }

    private static boolean ignored(Item item) {
        return new ItemStack(item).is(ModTags.Items.SEED_CATALOG_IGNORED);
    }

    private static void addItem(Map<Item, List<ResourceLocation>> byItem, Item item, ResourceLocation key) {
        List<ResourceLocation> list = byItem.computeIfAbsent(item, i -> new ArrayList<>());
        if (!list.contains(key)) {
            list.add(key);
        }
    }

    /** The server's catalog, made the first time it's needed after the tags load. */
    public static Catalog current(ServerLevel level) {
        Catalog catalog = serverCatalog;
        if (catalog == null) {
            catalog = of(Almanac.entries(level.getServer().overworld()));
            serverCatalog = catalog;
        }
        return catalog;
    }

    /** Whether the catalog is on (the {@code seedCatalog} setting). */
    public static boolean enabled() {
        return Config.SEED_CATALOG.get();
    }

    public static CatalogProgress progress(Player player) {
        return player.getData(PROGRESS);
    }

    // ---- finding crops

    /**
     * Looks through {@code player}'s inventory for crops they haven't found yet, and adds them to their catalog. Then
     * hands out any gifts they've earned. Returns how many crops were new.
     */
    public static int scan(Player player) {
        if (!(player.level() instanceof ServerLevel level) || !enabled()) {
            return 0;
        }
        Catalog catalog = current(level);
        CatalogProgress progress = progress(player);
        Set<ResourceLocation> added = new LinkedHashSet<>();
        Inventory inventory = player.getInventory();
        for (List<ItemStack> stacks : List.of(inventory.items, inventory.offhand)) {
            for (ItemStack stack : stacks) {
                for (ResourceLocation key : catalog.keysFor(stack)) {
                    if (!progress.found().contains(key)) {
                        added.add(key);
                    }
                }
            }
        }
        if (added.isEmpty()) {
            return 0;
        }
        Set<ResourceLocation> found = new HashSet<>(progress.found());
        found.addAll(added);
        progress = new CatalogProgress(found, progress.rewarded());
        player.setData(PROGRESS, progress);

        int count = catalog.found(found);
        Almanac.Entry first = catalog.entry(added.iterator().next());
        Component message = added.size() == 1 && first != null
                ? Component.translatable("catalog.reikosfarming.added", first.name().copy().withStyle(ChatFormatting.GREEN), count, catalog.size())
                : Component.translatable("catalog.reikosfarming.added_many", added.size(), count, catalog.size());
        player.displayClientMessage(message, true);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
        reward(player, catalog);
        sync(player);
        return added.size();
    }

    /** Gives {@code player} the gifts for every section (and the whole catalog) they have filled and not had a gift for. */
    public static void reward(Player player, Catalog catalog) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        CatalogProgress progress = progress(player);
        Set<String> rewarded = new HashSet<>(progress.rewarded());
        for (Section section : catalog.sections()) {
            if (!rewarded.contains(section.modId()) && section.complete(progress.found())) {
                rewarded.add(section.modId());
                List<ItemStack> gift = give(level, player, SECTION_GIFT);
                player.sendSystemMessage(Component.translatable("catalog.reikosfarming.section_done",
                        section.name().copy().withStyle(ChatFormatting.DARK_GREEN), section.entries().size(), list(gift))
                        .withStyle(ChatFormatting.GREEN));
                player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
            }
        }
        if (!rewarded.contains(WHOLE) && catalog.complete(progress.found())) {
            rewarded.add(WHOLE);
            List<ItemStack> gift = give(level, player, COMPLETE_GIFT);
            player.sendSystemMessage(Component.translatable("catalog.reikosfarming.complete", catalog.size(), list(gift))
                    .withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (!rewarded.equals(progress.rewarded())) {
            player.setData(PROGRESS, new CatalogProgress(progress.found(), rewarded));
        }
    }

    /** Rolls a gift's loot table and puts what it gives in {@code player}'s inventory, or at their feet if it's full. */
    private static List<ItemStack> give(ServerLevel level, Player player, ResourceKey<LootTable> table) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.GIFT);
        List<ItemStack> gift = level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
        List<ItemStack> given = new ArrayList<>();
        for (ItemStack stack : gift) {
            given.add(stack.copy());
            if (!player.getInventory().add(stack) && !stack.isEmpty()) {
                player.drop(stack, false);
            }
        }
        return given;
    }

    /** "4 Growth Fertilizer, 4 Yield Fertilizer". */
    private static Component list(List<ItemStack> stacks) {
        MutableComponent list = Component.empty();
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (i > 0) {
                list.append(", ");
            }
            list.append(stack.getCount() > 1 ? Component.literal(stack.getCount() + " ").append(stack.getHoverName()) : stack.getHoverName());
        }
        return list.withStyle(ChatFormatting.YELLOW);
    }

    /** Sends {@code player}'s catalog to their client, for the almanac. */
    public static void sync(Player player) {
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer) && serverPlayer.connection != null
                && serverPlayer.connection.hasChannel(CatalogPayload.TYPE)) {
            PacketDistributor.sendToPlayer(serverPlayer, new CatalogPayload(enabled(), List.copyOf(progress(player).found())));
        }
    }

    // ---- events

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer && !(player instanceof FakePlayer) && player.tickCount % SCAN_EVERY == 0) {
            scan(player);
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        sync(player);
        if (enabled() && player.level() instanceof ServerLevel level) {
            reward(player, current(level)); // in case the crops a section lacked went with a mod that was taken out
        }
    }

    /** The server's tags (and so its crops) changed: the catalog is worked out again when next needed. */
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            serverCatalog = null;
        }
    }

    /** Forgets the catalog when a world closes, so the next one (with other mods, perhaps) works it out afresh. */
    public static void forget() {
        serverCatalog = null;
    }
}
