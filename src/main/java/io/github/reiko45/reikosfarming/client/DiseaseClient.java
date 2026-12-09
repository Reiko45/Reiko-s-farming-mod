package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.client.particle.BlightSporeParticle;
import io.github.reiko45.reikosfarming.client.particle.PestParticle;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.ClientCropHealth;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Shows blight and pests on sick crops near the player, from what the server has told the client. */
public final class DiseaseClient {
    /** How far away sick crops still show spores and bugs. */
    private static final double RANGE = 32.0;
    private static final double SPORE_CHANCE = 0.25;
    private static final double BUG_CHANCE = 0.12;

    private DiseaseClient() {
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModRegistries.BLIGHT_SPORE.get(), BlightSporeParticle.Provider::new);
        event.registerSpriteSet(ModRegistries.PEST.get(), PestParticle.Provider::new);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || !CropDiseases.enabled()) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition();
        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        ClientCropHealth.forEach((packed, affliction) -> {
            pos.set(packed);
            if (pos.distToCenterSqr(eye) > RANGE * RANGE) {
                return;
            }
            double top = Math.max(0.3, level.getBlockState(pos).getShape(level, pos).max(net.minecraft.core.Direction.Axis.Y));
            if (affliction == Affliction.BLIGHT && random.nextDouble() < SPORE_CHANCE) {
                level.addParticle(ModRegistries.BLIGHT_SPORE.get(),
                        pos.getX() + 0.15 + random.nextDouble() * 0.7, pos.getY() + random.nextDouble() * top,
                        pos.getZ() + 0.15 + random.nextDouble() * 0.7,
                        (random.nextDouble() - 0.5) * 0.01, 0.01, (random.nextDouble() - 0.5) * 0.01);
            } else if (affliction == Affliction.PESTS && random.nextDouble() < BUG_CHANCE) {
                level.addParticle(ModRegistries.PEST.get(),
                        pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + top * (0.4 + random.nextDouble() * 0.6),
                        pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0, 0);
            }
        });
    }

    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ClientCropHealth.forgetChunk(event.getChunk().getPos());
        }
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientCropHealth.clear();
    }
}
