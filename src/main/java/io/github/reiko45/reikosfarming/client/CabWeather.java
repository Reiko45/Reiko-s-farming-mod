package io.github.reiko45.reikosfarming.client;

import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.tractor.CabEntity;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the rain out of tractor cabs, on the client. Each frame, before the rain and snow are drawn, it notes the block
 * columns under each cab's roof near the camera; the rain in those columns then stops at the roof (see
 * {@code LevelRendererMixin}), so none falls inside the cab, and the rain outside still shows through its windows. It
 * also muffles the sound of the rain for a player sitting in a cab.
 */
public final class CabWeather {
    /** How far from the camera to look for cabs: past the furthest rain Fancy graphics draws. */
    private static final double REACH = 16.0;
    /** How far past a cab's walls the rain stops too, so no column of rain cuts through its glass. */
    private static final double MARGIN = 0.4;
    /** How loud the rain is inside a cab. */
    private static final float MUFFLED = 0.35F;
    private static final int NO_ROOF = Integer.MIN_VALUE;

    /** For each column under a cab's roof, the lowest block the rain may fall to: just over the roof. */
    private static final Long2IntOpenHashMap ROOFS = new Long2IntOpenHashMap();

    static {
        ROOFS.defaultReturnValue(NO_ROOF);
    }

    private CabWeather() {
    }

    /** Before the rain and snow are drawn: finds the cabs near the camera, and the columns under their roofs. */
    public static void prepare(float partialTick, double camX, double camY, double camZ) {
        ROOFS.clear();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        AABB around = new AABB(camX - REACH, camY - REACH, camZ - REACH, camX + REACH, camY + REACH, camZ + REACH);
        for (CabEntity cab : level.getEntitiesOfClass(CabEntity.class, around)) {
            CarEntity tractor = cab.tractor();
            if (tractor == null) {
                continue;
            }
            Vec3 at = tractor.getPosition(partialTick);
            float yaw = Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
            int roof = Mth.ceil(at.y + CabEntity.ROOF_TOP);
            int x0 = Mth.floor(at.x);
            int z0 = Mth.floor(at.z);
            for (int x = x0 - 2; x <= x0 + 2; x++) {
                for (int z = z0 - 2; z <= z0 + 2; z++) {
                    if (CabEntity.covers(at, yaw, x + 0.5, z + 0.5, MARGIN)) {
                        long column = ColumnPos.asLong(x, z);
                        ROOFS.put(column, Math.max(roof, ROOFS.get(column)));
                    }
                }
            }
        }
    }

    /** The lowest block the rain falls to in column {@code x}, {@code z}: the ground's {@code height}, or a cab's roof over it. */
    public static int rainFloor(int height, int x, int z) {
        if (ROOFS.isEmpty()) {
            return height;
        }
        return Math.max(height, ROOFS.get(ColumnPos.asLong(x, z)));
    }

    /** Rain sounds quieter from inside a cab. */
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || sound.getSource() != SoundSource.WEATHER) {
            return;
        }
        ResourceLocation id = sound.getLocation();
        if (!id.equals(SoundEvents.WEATHER_RAIN.getLocation()) && !id.equals(SoundEvents.WEATHER_RAIN_ABOVE.getLocation())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && CabEntity.shelters(mc.player)) {
            event.setSound(new Muffled(sound, MUFFLED));
        }
    }

    /** A sound played quieter than it would be. */
    private record Muffled(SoundInstance sound, float factor) implements SoundInstance {
        @Override
        public ResourceLocation getLocation() {
            return sound.getLocation();
        }

        @Override
        @Nullable
        public WeighedSoundEvents resolve(SoundManager manager) {
            return sound.resolve(manager);
        }

        @Override
        public Sound getSound() {
            return sound.getSound();
        }

        @Override
        public SoundSource getSource() {
            return sound.getSource();
        }

        @Override
        public boolean isLooping() {
            return sound.isLooping();
        }

        @Override
        public boolean isRelative() {
            return sound.isRelative();
        }

        @Override
        public int getDelay() {
            return sound.getDelay();
        }

        @Override
        public float getVolume() {
            return sound.getVolume() * factor;
        }

        @Override
        public float getPitch() {
            return sound.getPitch();
        }

        @Override
        public double getX() {
            return sound.getX();
        }

        @Override
        public double getY() {
            return sound.getY();
        }

        @Override
        public double getZ() {
            return sound.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return sound.getAttenuation();
        }
    }
}
