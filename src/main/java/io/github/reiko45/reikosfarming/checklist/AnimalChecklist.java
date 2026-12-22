package io.github.reiko45.reikosfarming.checklist;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crossbreeding.Discoveries;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The Animal Checklist, a part of the Farmer's Almanac that ticks off every kind of animal a player has found. An animal
 * counts as found once the player has had a good look at it: in front of them, in plain sight and within
 * {@code animalChecklistRange} blocks, or through a spyglass from much farther off.
 *
 * <p>Nobody writes the list: it's every kind of animal the game knows, vanilla's, this mod's and other mods' (see
 * {@link #isAnimal}), so a new one is on it from the start. Its section, and the biomes named when you point at it, come from
 * the biomes that spawn it (see {@link #habitatOf}). For an animal that no biome spawns, the language key
 * {@code animal_checklist.reikosfarming.hint.<namespace>.<path>} can say where to look. The entity type tag
 * {@code reikosfarming:animal_checklist_ignored} leaves an animal out, and {@code animal_checklist_extra} puts one on.
 */
public final class AnimalChecklist {
    /** How often what each player sees is checked for new animals, in ticks. */
    public static final int LOOK_EVERY = 20;
    /** An animal that lives in this many kinds of country or more goes in the {@link Habitat#WIDESPREAD} section. */
    public static final int WIDESPREAD_FROM = 5;

    /** How near the middle of the view an animal has to be (the cosine of the angle): about what's on the screen. */
    private static final double IN_VIEW = 0.6;
    /** The same through a spyglass, which shows far less. */
    private static final double IN_SPYGLASS = 0.9976;

    /** Creatures left off the list: ones that aren't animals, or that there's no way to find. */
    public static final TagKey<EntityType<?>> IGNORED =
            TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("animal_checklist_ignored"));

    /** Animals {@link #isAnimal} wouldn't know for one: they aren't living things to the game, or aren't friendly ones. */
    public static final TagKey<EntityType<?>> EXTRA =
            TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("animal_checklist_extra"));

    /** The kinds of animal each player has found, by entity type ID. Saved on the player and kept when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<ResourceLocation>>> FOUND =
            ModRegistries.ATTACHMENT_TYPES.register("found_animals",
                    () -> AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>())
                            .serialize(Discoveries.CODEC, found -> !found.isEmpty())
                            .copyOnDeath()
                            .build());

    /** The server's checklist, worked out from its biomes the first time it's needed. */
    @Nullable
    private static volatile Checklist serverChecklist;

    private AnimalChecklist() {
    }

    /** Called from {@link ModRegistries#register}, so the entry above is added in time. */
    public static void bootstrap() {
    }

    /** An animal on the list: its section, and the biomes that spawn it (none for an animal that isn't found wild). */
    public record Entry(EntityType<?> type, Habitat habitat, List<Holder<Biome>> biomes) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.ENTITY_TYPE), Entry::type,
                Habitat.STREAM_CODEC, Entry::habitat,
                ByteBufCodecs.holderRegistry(Registries.BIOME).apply(ByteBufCodecs.list()), Entry::biomes,
                Entry::new);

        public ResourceLocation key() {
            return BuiltInRegistries.ENTITY_TYPE.getKey(type);
        }
    }

    /** Every animal on the list, and the same animals by section (sections with no animals are left out). */
    public record Checklist(List<Entry> entries, Map<Habitat, List<Entry>> sections, Map<EntityType<?>, Entry> byType) {
        public static final Checklist EMPTY = of(List.of());

        public static Checklist of(Collection<Entry> entries) {
            Map<Habitat, List<Entry>> sections = new EnumMap<>(Habitat.class);
            Map<EntityType<?>, Entry> byType = new HashMap<>();
            for (Entry entry : entries) {
                sections.computeIfAbsent(entry.habitat(), habitat -> new ArrayList<>()).add(entry);
                byType.put(entry.type(), entry);
            }
            return new Checklist(List.copyOf(entries), sections, byType);
        }

        public int size() {
            return entries.size();
        }

        public int found(Set<ResourceLocation> found) {
            return count(entries, found);
        }

        public boolean complete(Set<ResourceLocation> found) {
            return !entries.isEmpty() && found(found) == entries.size();
        }

        public boolean complete(Habitat habitat, Set<ResourceLocation> found) {
            List<Entry> section = sections.getOrDefault(habitat, List.of());
            return !section.isEmpty() && count(section, found) == section.size();
        }

        public static int count(List<Entry> entries, Set<ResourceLocation> found) {
            return (int) entries.stream().filter(entry -> found.contains(entry.key())).count();
        }
    }

    /** Whether the checklist is on (the {@code animalChecklist} setting). */
    public static boolean enabled() {
        return Config.ANIMAL_CHECKLIST.get();
    }

    // ---- the list

    /**
     * Whether a kind of entity goes on the list: any living thing the game counts as a friendly creature, on land, in the
     * water or in the air. This mod's insects count as miscellaneous instead (so they don't take up room meant for bigger
     * animals), so its living things of that kind are on the list too.
     */
    public static boolean isAnimal(EntityType<?> type) {
        if (type.is(IGNORED)) {
            return false;
        }
        if (type.is(EXTRA)) {
            return true;
        }
        if (!DefaultAttributes.hasSupplier(type)) {
            return false; // not a living thing
        }
        MobCategory category = type.getCategory();
        return category != MobCategory.MISC ? category.isFriendly()
                : BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(ReikosFarming.MOD_ID);
    }

    /** The checklist of a server: every kind of animal, by the biomes that spawn it with every mod's changes made to them. */
    public static Checklist current(MinecraftServer server) {
        Checklist checklist = serverChecklist;
        if (checklist == null) {
            checklist = of(server.registryAccess().registryOrThrow(Registries.BIOME).holders()
                    .sorted(Comparator.comparing(biome -> biome.key().location())).toList());
            serverChecklist = checklist;
        }
        return checklist;
    }

    /** Makes the checklist for a world with these biomes. */
    public static Checklist of(List<? extends Holder<Biome>> biomes) {
        Map<EntityType<?>, List<Holder<Biome>>> homes = new HashMap<>();
        Map<Habitat, Integer> sizes = new EnumMap<>(Habitat.class);
        for (Holder<Biome> biome : biomes) {
            sizes.merge(Habitat.of(biome), 1, Integer::sum);
            Set<EntityType<?>> spawned = new HashSet<>();
            MobSpawnSettings settings = biome.value().getMobSettings();
            for (MobCategory category : MobCategory.values()) {
                settings.getMobs(category).unwrap().forEach(spawner -> spawned.add(spawner.type));
            }
            spawned.forEach(type -> homes.computeIfAbsent(type, t -> new ArrayList<>()).add(biome));
        }
        List<Entry> entries = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (isAnimal(type)) {
                List<Holder<Biome>> home = homes.getOrDefault(type, List.of());
                entries.add(new Entry(type, habitatOf(type.getCategory(), home, sizes), List.copyOf(home)));
            }
        }
        return Checklist.of(entries);
    }

    /**
     * The section for an animal with these home biomes: the kind of country it has settled the most of, going by the share of
     * that country's biomes it lives in. Animals of the dark (bats, glow squid, olms) that live in caves go with the caves,
     * though they live under every biome; animals at home nearly everywhere have a section of their own.
     *
     * @param sizes how many biomes there are of each kind of country
     */
    static Habitat habitatOf(MobCategory category, List<Holder<Biome>> biomes, Map<Habitat, Integer> sizes) {
        if (biomes.isEmpty()) {
            return Habitat.FARM;
        }
        Map<Habitat, Integer> lived = new EnumMap<>(Habitat.class);
        for (Holder<Biome> biome : biomes) {
            lived.merge(Habitat.of(biome), 1, Integer::sum);
        }
        boolean ofTheDark = category == MobCategory.AMBIENT || category == MobCategory.UNDERGROUND_WATER_CREATURE;
        if (ofTheDark && lived.containsKey(Habitat.CAVES)) {
            return Habitat.CAVES;
        }
        if (lived.size() >= WIDESPREAD_FROM) {
            return Habitat.WIDESPREAD;
        }
        return lived.entrySet().stream()
                .max(Comparator.comparingDouble((Map.Entry<Habitat, Integer> home) -> home.getValue() / (double) sizes.get(home.getKey()))
                        // The same share of two kinds of country: the bigger one, then the one listed last.
                        .thenComparing(Map.Entry::getValue).thenComparing(Map.Entry::getKey))
                .orElseThrow().getKey();
    }

    // ---- finding animals

    public static Set<ResourceLocation> found(Player player) {
        return player.getData(FOUND);
    }

    /** Looks for animals {@code player} can see and hasn't found yet, and ticks them off. Returns how many were new. */
    public static int look(Player player) {
        if (player.level().getServer() == null || !enabled() || player.isSpectator()) {
            return 0;
        }
        Checklist checklist = current(player.level().getServer());
        Set<ResourceLocation> known = found(player);
        boolean spyglass = player.isScoping();
        double range = (spyglass ? Config.ANIMAL_CHECKLIST_SPYGLASS_RANGE : Config.ANIMAL_CHECKLIST_RANGE).get();
        Set<EntityType<?>> seen = new LinkedHashSet<>();
        AABB around = new AABB(player.getEyePosition(), player.getEyePosition()).inflate(range);
        for (Entity entity : player.level().getEntities(player, around)) {
            Entry entry = checklist.byType().get(entity.getType());
            if (entry != null && !seen.contains(entity.getType()) && !known.contains(entry.key())
                    && sees(player, entity, range, spyglass ? IN_SPYGLASS : IN_VIEW)) {
                seen.add(entity.getType());
            }
        }
        return find(player, seen);
    }

    /** Whether {@code animal} is within {@code range} blocks of {@code player}, in their view, and not hidden behind anything. */
    private static boolean sees(Player player, Entity animal, double range, double inView) {
        if (animal.isInvisibleTo(player)) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        AABB box = animal.getBoundingBox();
        // The part of it straight ahead is what counts with something as big as a whale.
        double ahead = eye.distanceTo(box.getCenter());
        Vec3 middle = eye.add(player.getViewVector(1.0F).scale(ahead));
        Vec3 nearest = new Vec3(Math.clamp(middle.x, box.minX, box.maxX), Math.clamp(middle.y, box.minY, box.maxY),
                Math.clamp(middle.z, box.minZ, box.maxZ));
        for (Vec3 point : List.of(nearest, animal.getEyePosition())) {
            Vec3 way = point.subtract(eye);
            if (way.length() <= range && way.normalize().dot(player.getViewVector(1.0F)) >= inView
                    // Glass doesn't hide what's behind it.
                    && player.level().clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player))
                            .getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    /** Ticks {@code animals} off {@code player}'s list and tells them. Returns how many were new. */
    public static int find(Player player, Collection<EntityType<?>> animals) {
        Checklist checklist = current(player.level().getServer());
        Set<ResourceLocation> before = found(player);
        Set<ResourceLocation> after = new HashSet<>(before);
        List<Entry> added = new ArrayList<>();
        for (EntityType<?> type : animals) {
            Entry entry = checklist.byType().get(type);
            if (entry != null && after.add(entry.key())) {
                added.add(entry);
            }
        }
        if (added.isEmpty()) {
            return 0;
        }
        player.setData(FOUND, after);

        Object what = added.size() == 1 ? added.getFirst().type().getDescription().copy().withStyle(ChatFormatting.GREEN) : added.size();
        player.displayClientMessage(Component.translatable(added.size() == 1 ? "animal_checklist.reikosfarming.found"
                : "animal_checklist.reikosfarming.found_many", what, checklist.found(after), checklist.size()), true);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
        for (Map.Entry<Habitat, List<Entry>> section : checklist.sections().entrySet()) {
            if (checklist.complete(section.getKey(), after) && !checklist.complete(section.getKey(), before)) {
                int size = section.getValue().size();
                player.sendSystemMessage(Component.translatable("animal_checklist.reikosfarming.section_done",
                        section.getKey().title().copy().withStyle(ChatFormatting.DARK_GREEN), size, size).withStyle(ChatFormatting.GREEN));
                player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.75F, 1.0F);
            }
        }
        if (checklist.complete(after)) {
            player.sendSystemMessage(Component.translatable("animal_checklist.reikosfarming.complete", checklist.size())
                    .withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (hasClient(player, AnimalsFoundPayload.TYPE)) {
            PacketDistributor.sendToPlayer((ServerPlayer) player, new AnimalsFoundPayload(added.stream().map(Entry::key).toList()));
        }
        return added.size();
    }

    /** Sends {@code player} the whole list and what they've found, for their almanac. */
    public static void sync(ServerPlayer player) {
        if (hasClient(player, AnimalChecklistPayload.TYPE)) {
            boolean on = enabled();
            PacketDistributor.sendToPlayer(player, new AnimalChecklistPayload(on, on ? current(player.server).entries() : List.of(),
                    List.copyOf(found(player))));
        }
    }

    private static boolean hasClient(Player player, CustomPacketPayload.Type<?> payload) {
        return player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer) && serverPlayer.connection != null
                && serverPlayer.connection.hasChannel(payload);
    }

    // ---- events

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer && !(player instanceof FakePlayer) && player.tickCount % LOOK_EVERY == 0) {
            look(player);
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /** The server's tags (and so which animals are left out) changed: the list is worked out again when next needed. */
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            serverChecklist = null;
        }
    }

    /** After a reload everyone gets the new list. (A player who is just joining gets it on logging in.) */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            event.getRelevantPlayers().forEach(AnimalChecklist::sync);
        }
    }

    /** Forgets the list when a world closes, so the next one (with other biomes, perhaps) works it out afresh. */
    public static void forget() {
        serverChecklist = null;
    }
}
