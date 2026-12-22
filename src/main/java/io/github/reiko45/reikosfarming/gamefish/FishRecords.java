package io.github.reiko45.reikosfarming.gamefish;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The fishing records of a world: the biggest of each kind of fish anybody has caught on a rod, and each player's own best and how many
 * they've had. Every {@link RecordBoardBlock Fishing Record Board} shows the same ones.
 */
public final class FishRecords extends SavedData {
    private static final String NAME = "reikosfarming_fish_records";

    /** How a fish stands next to the ones before it. */
    public enum Standing {
        ORDINARY,
        /** The biggest this player has caught, of the few they have. */
        PERSONAL_BEST,
        /** The first of its kind in this world. */
        FIRST,
        /** The biggest in this world. */
        RECORD
    }

    /** A player's own biggest of a kind, and how many of them they've caught. */
    public record Own(FishCatch best, int count) {
    }

    private final Map<Item, FishCatch> records = new HashMap<>();
    private final Map<UUID, Map<Item, Own>> own = new HashMap<>();

    public static FishRecords get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(FishRecords::new, FishRecords::load, null), NAME);
    }

    /** The biggest {@code fish} there has been, or null if nobody has caught one. */
    @Nullable
    public FishCatch record(Item fish) {
        return records.get(fish);
    }

    @Nullable
    public Own own(UUID player, Item fish) {
        return own.getOrDefault(player, Map.of()).get(fish);
    }

    /** Puts a fish down, and says how it stands. */
    public Standing put(UUID player, Item fish, FishCatch landed) {
        Map<Item, Own> theirs = own.computeIfAbsent(player, id -> new HashMap<>());
        Own before = theirs.get(fish);
        boolean best = before == null || landed.weight() > before.best().weight();
        theirs.put(fish, new Own(best ? landed : before.best(), before == null ? 1 : before.count() + 1));
        setDirty();
        FishCatch record = records.get(fish);
        if (record == null || landed.weight() > record.weight()) {
            records.put(fish, landed);
            return record == null ? Standing.FIRST : Standing.RECORD;
        }
        return best && before != null ? Standing.PERSONAL_BEST : Standing.ORDINARY;
    }

    // --- A fish comes in

    /** Enters what {@code player} has landed, and tells them, and everybody else if it's something to talk about, how big it is. */
    public static Standing enter(ServerLevel level, Player player, Item fish, FishCatch landed) {
        FishSize size = FishSize.of(fish);
        if (size == null || player instanceof FakePlayer) {
            return Standing.ORDINARY;
        }
        boolean kept = fish.builtInRegistryHolder().is(GameFish.RECORD_FISH);
        FishRecords book = get(level.getServer());
        FishCatch before = book.record(fish);
        Standing standing = kept ? book.put(player.getUUID(), fish, landed) : Standing.ORDINARY;
        boolean trophy = size.isTrophy(landed.weight());

        MutableComponent line = Component.translatable("message.reikosfarming.fish.caught", FishSize.name(fish), FishSize.both(landed.weight()), size.length(landed.weight()));
        if (standing != Standing.ORDINARY) {
            line = Component.translatable("message.reikosfarming.fish." + standing.name().toLowerCase(Locale.ROOT), line);
        } else if (trophy) {
            line = Component.translatable("message.reikosfarming.fish.trophy", line);
        }
        player.displayClientMessage(line.withStyle(trophy || standing == Standing.RECORD ? ChatFormatting.GOLD : ChatFormatting.WHITE), true);
        if (trophy) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.3F);
        }
        if (standing == Standing.RECORD && GameFish.announces() && (trophy || !before.angler().equals(landed.angler()))) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.reikosfarming.fish.new_record", player.getDisplayName(),
                    FishSize.name(fish).copy().withStyle(ChatFormatting.YELLOW), FishSize.both(landed.weight()), before.angler(), FishSize.both(before.weight())), false);
        }
        if (standing == Standing.RECORD || standing == Standing.FIRST) {
            level.getServer().getPlayerList().getPlayers().forEach(FishRecords::sync);
        } else if (kept && player instanceof ServerPlayer angler) {
            sync(angler);
        }
        return standing;
    }

    // --- Telling the boards

    /** The records as {@code player} sees them: every fish that has any. */
    public List<FishRecordsPayload.Row> rows(UUID player) {
        List<FishRecordsPayload.Row> rows = new ArrayList<>();
        records.forEach((fish, best) -> {
            Own theirs = own(player, fish);
            rows.add(new FishRecordsPayload.Row(fish, best, Optional.ofNullable(theirs == null ? null : theirs.best()), theirs == null ? 0 : theirs.count()));
        });
        return rows;
    }

    public static void sync(ServerPlayer player) {
        if (!(player instanceof FakePlayer) && player.connection != null && player.connection.hasChannel(FishRecordsPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new FishRecordsPayload(get(player.server).rows(player.getUUID())));
        }
    }

    static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    // --- Saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag best = new ListTag();
        records.forEach((fish, record) -> best.add(write(fish, record)));
        tag.put("records", best);
        ListTag players = new ListTag();
        own.forEach((player, theirs) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", player);
            ListTag fish = new ListTag();
            theirs.forEach((kind, mark) -> {
                CompoundTag one = write(kind, mark.best());
                one.putInt("count", mark.count());
                fish.add(one);
            });
            entry.put("fish", fish);
            players.add(entry);
        });
        tag.put("players", players);
        return tag;
    }

    private static CompoundTag write(Item fish, FishCatch landed) {
        CompoundTag tag = new CompoundTag();
        tag.putString("fish", BuiltInRegistries.ITEM.getKey(fish).toString());
        FishCatch.CODEC.encodeStart(NbtOps.INSTANCE, landed).ifSuccess(made -> tag.put("catch", made));
        return tag;
    }

    public static FishRecords load(CompoundTag tag, HolderLookup.Provider registries) {
        FishRecords book = new FishRecords();
        for (Tag one : tag.getList("records", Tag.TAG_COMPOUND)) {
            read((CompoundTag) one, book.records::put);
        }
        for (Tag one : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) one;
            if (entry.hasUUID("player")) {
                Map<Item, Own> theirs = book.own.computeIfAbsent(entry.getUUID("player"), id -> new HashMap<>());
                for (Tag kind : entry.getList("fish", Tag.TAG_COMPOUND)) {
                    int count = ((CompoundTag) kind).getInt("count");
                    read((CompoundTag) kind, (fish, best) -> theirs.put(fish, new Own(best, Math.max(1, count))));
                }
            }
        }
        return book;
    }

    /** A fish that isn't there any more, from a mod that's gone, is left out. */
    private static void read(CompoundTag tag, BiConsumer<Item, FishCatch> to) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("fish"));
        if (id != null) {
            BuiltInRegistries.ITEM.getOptional(id).ifPresent(fish -> FishCatch.CODEC.parse(NbtOps.INSTANCE, tag.get("catch")).ifSuccess(landed -> to.accept(fish, landed)));
        }
    }

    /** The fish the records are kept of, in order. */
    public static List<Item> kinds() {
        List<Item> kinds = new ArrayList<>();
        for (Holder<Item> fish : BuiltInRegistries.ITEM.getTagOrEmpty(GameFish.RECORD_FISH)) {
            kinds.add(fish.value());
        }
        return kinds;
    }
}
