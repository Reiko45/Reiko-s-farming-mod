package io.github.reiko45.reikosfarming.nocturnal;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A tame sugar glider's eyes are made for the dark. On its owner's shoulder at night, or awake beside them, it barks at monsters within
 * {@code sugarGliderWatchRadius} blocks, and they glow for a while.
 */
public final class GliderWatch {
    /** How often it looks round, and how long what it barks at glows, in ticks. */
    public static final int INTERVAL = 40;
    public static final int SHOWN_TIME = 120;
    /** How far from its owner one that isn't on a shoulder can be and still count. */
    private static final double BESIDE = 8.0;

    private GliderWatch() {
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && (player.tickCount + player.getId()) % INTERVAL == 0) {
            keepWatch(player);
        }
    }

    /** {@code player}'s glider, if they have one with them, has a look round. Returns how many monsters it has just given away. */
    public static int keepWatch(ServerPlayer player) {
        int radius = Nocturnals.gliderWatchRadius();
        ServerLevel level = player.serverLevel();
        if (radius <= 0 || player.isSpectator() || !level.isNight() || !hasGlider(player)) {
            return 0;
        }
        List<LivingEntity> monsters = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                one -> one instanceof Enemy && one.isAlive() && !one.hasEffect(MobEffects.GLOWING) && player.distanceToSqr(one) <= radius * radius);
        if (monsters.isEmpty()) {
            return 0;
        }
        monsters.forEach(monster -> monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, SHOWN_TIME, 0, false, false), player));
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Nocturnals.GLIDER_BARK.get(), SoundSource.NEUTRAL, 0.7F,
                0.95F + level.random.nextFloat() * 0.1F);
        return monsters.size();
    }

    /** Whether {@code player} has a sugar glider of theirs with them, wide awake. */
    public static boolean hasGlider(ServerPlayer player) {
        return isGlider(player.getShoulderEntityLeft()) || isGlider(player.getShoulderEntityRight())
                || !player.serverLevel().getEntitiesOfClass(SugarGliderEntity.class, player.getBoundingBox().inflate(BESIDE),
                        glider -> glider.isAlive() && glider.isTame() && glider.isOwnedBy(player) && !glider.isBaby() && !glider.isAsleep()).isEmpty();
    }

    /** Whether {@code shoulder}, what's on somebody's shoulder, is a sugar glider. */
    public static boolean isGlider(CompoundTag shoulder) {
        return shoulder.getString("id").equals(BuiltInRegistries.ENTITY_TYPE.getKey(Nocturnals.SUGAR_GLIDER.get()).toString());
    }
}
