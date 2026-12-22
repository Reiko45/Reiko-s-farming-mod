package io.github.reiko45.reikosfarming.jungle;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What a tame macaw has to say to its owner ({@code macawsTalk}), from their shoulder or near them: it's got sharp eyes, and it can't
 * keep anything to itself. Rain on the way, night coming on, thieves about; and now and then only that it's a pretty bird.
 */
public final class MacawTalk {
    /** How often a macaw thinks of something to say, in ticks. */
    public static final int INTERVAL = 100;
    /** How near its owner it has to be, when it isn't on their shoulder. */
    public static final double EARSHOT = 10.0;
    /** How far off it spots a thief. */
    public static final double THIEF_RANGE = 16.0;
    /** How soon rain has to be coming for it to feel it in its feathers, in ticks. */
    public static final int RAIN_WARNING = 1200;
    /** How many different things it says when it's only chattering. */
    public static final int CHATTER_LINES = 6;

    /** Something to say, and how long before it says it again, in ticks. */
    public enum Topic {
        THIEF("thief", 1200), RAIN("rain", 6000), NIGHT("night", 6000), MORNING("morning", 6000), CHATTER("chatter", 4800);

        private final String key;
        private final int every;

        Topic(String key, int every) {
            this.key = key;
            this.every = every;
        }
    }

    private static final Map<Player, Map<Topic, Long>> SAID = new WeakHashMap<>();

    private MacawTalk() {
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && (player.tickCount + player.getId()) % INTERVAL == 0 && Jungles.macawsTalk()) {
            speak(player);
        }
    }

    /** A macaw of {@code player}'s says the most pressing thing it hasn't said lately, if there is one. Returns what about, or null. */
    @Nullable
    public static Topic speak(ServerPlayer player) {
        Component name = speaker(player);
        if (name == null) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        Map<Topic, Long> said = SAID.computeIfAbsent(player, key -> new EnumMap<>(Topic.class));
        for (Topic topic : Topic.values()) {
            Long last = said.get(topic);
            if (last != null && level.getGameTime() - last < topic.every) {
                continue;
            }
            Component line = line(level, player, topic);
            if (line == null) {
                continue;
            }
            said.put(topic, level.getGameTime());
            player.displayClientMessage(Component.translatable("macaw.reikosfarming.says", name, line)
                    .withStyle(topic == Topic.THIEF ? ChatFormatting.GOLD : ChatFormatting.WHITE), true);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Jungles.MACAW_TALK.get(), SoundSource.NEUTRAL, 0.8F,
                    0.95F + level.random.nextFloat() * 0.1F);
            return topic;
        }
        return null;
    }

    /** The name of the macaw talking to {@code player}: the one on their shoulder, or a tame one of theirs near. Null if there's none. */
    @Nullable
    public static Component speaker(ServerPlayer player) {
        for (CompoundTag shoulder : List.of(player.getShoulderEntityLeft(), player.getShoulderEntityRight())) {
            if (isMacaw(shoulder)) {
                Component name = shoulder.contains("CustomName")
                        ? Component.Serializer.fromJson(shoulder.getString("CustomName"), player.registryAccess()) : null;
                return name != null ? name : Jungles.MACAW.get().getDescription();
            }
        }
        return player.serverLevel().getEntitiesOfClass(MacawEntity.class, player.getBoundingBox().inflate(EARSHOT),
                        macaw -> macaw.isAlive() && macaw.isTame() && !macaw.isBaby() && macaw.isOwnedBy(player))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).map(MacawEntity::getDisplayName).orElse(null);
    }

    /** Whether {@code shoulder}, what's on somebody's shoulder, is a macaw. */
    public static boolean isMacaw(CompoundTag shoulder) {
        return shoulder.getString("id").equals(BuiltInRegistries.ENTITY_TYPE.getKey(Jungles.MACAW.get()).toString());
    }

    @Nullable
    private static Component line(ServerLevel level, ServerPlayer player, Topic topic) {
        long time = level.getDayTime() % 24000L;
        String key = "macaw.reikosfarming." + topic.key;
        if (topic != Topic.THIEF && topic != Topic.CHATTER && !level.dimensionType().hasSkyLight()) {
            return null; // no sky to go by
        }
        return switch (topic) {
            case THIEF -> {
                LivingEntity thief = thiefNear(level, player);
                yield thief == null ? null : Component.translatable(key, thief.getType().getDescription());
            }
            case RAIN -> isRainComing(level) ? Component.translatable(key) : null;
            case NIGHT -> time >= 11500L && time < 12500L ? Component.translatable(key) : null;
            case MORNING -> time < 1000L ? Component.translatable(key) : null;
            case CHATTER -> level.random.nextInt(24) == 0 ? Component.translatable(key + (1 + level.random.nextInt(CHATTER_LINES))) : null;
        };
    }

    /** Something up to no good ({@link Jungles#MACAW_ALARMS}) near {@code player}, nobody's pet, or null. */
    @Nullable
    public static LivingEntity thiefNear(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(THIEF_RANGE, 6.0, THIEF_RANGE),
                        entity -> entity.isAlive() && entity.getType().is(Jungles.MACAW_ALARMS) && !entity.isBaby()
                                && !(entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    /** Whether it'll rain within {@value #RAIN_WARNING} ticks. */
    public static boolean isRainComing(ServerLevel level) {
        return !level.isRaining() && level.getLevelData() instanceof ServerLevelData weather && weather.getClearWeatherTime() <= 0
                && weather.getRainTime() > 0 && weather.getRainTime() <= RAIN_WARNING;
    }

    /** For game tests: {@code player}'s macaw has said nothing yet. */
    public static void forget(Player player) {
        SAID.remove(player);
    }
}
