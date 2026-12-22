package io.github.reiko45.reikosfarming.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** One of the J-shaped marks a sidewinder leaves in the sand: it lies flat where it was made, and the wind slowly fills it in. */
public class SnakeTrackParticle extends TextureSheetParticle {
    /** How long a mark lasts, in ticks, and how dark it is while it's fresh. */
    private static final int LASTS = 500;
    private static final float DARK = 0.6F;

    private final Quaternionf flat;

    protected SnakeTrackParticle(ClientLevel level, double x, double y, double z, double wayX, double wayZ, SpriteSet sprites) {
        super(level, x, y, z);
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.lifetime = LASTS + random.nextInt(100);
        this.quadSize = 0.3F;
        this.alpha = DARK;
        this.flat = new Quaternionf().rotateY((float) Mth.atan2(wayX, wayZ)).rotateX(-Mth.HALF_PI);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        }
        alpha = DARK * Math.min(1.0F, 2.0F * (1.0F - (float) age / lifetime));
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return (rotation, camera, partialTick) -> rotation.set(flat);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** The way the snake was going comes in as its speed. */
    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double wayX, double wayY, double wayZ) {
            return new SnakeTrackParticle(level, x, y, z, wayX, wayZ, sprites);
        }
    }
}
