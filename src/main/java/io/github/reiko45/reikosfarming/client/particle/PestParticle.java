package io.github.reiko45.reikosfarming.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A tiny bug buzzing around a crop: it darts about but stays near where it started. */
public class PestParticle extends TextureSheetParticle {
    private final double homeX;
    private final double homeY;
    private final double homeZ;
    private final SpriteSet sprites;

    protected PestParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.homeX = x;
        this.homeY = y;
        this.homeZ = z;
        this.sprites = sprites;
        this.gravity = 0.0F;
        this.friction = 0.85F;
        this.hasPhysics = false;
        this.lifetime = 30 + random.nextInt(30);
        this.quadSize = 0.06F + random.nextFloat() * 0.03F;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) {
            return;
        }
        // Dart about, pulled back towards home so the swarm stays on its crop.
        xd += (random.nextDouble() - 0.5) * 0.06 + (homeX - x) * 0.04;
        yd += (random.nextDouble() - 0.5) * 0.04 + (homeY - y) * 0.04;
        zd += (random.nextDouble() - 0.5) * 0.06 + (homeZ - z) * 0.04;
        // Two frames: wings up and wings down.
        setSprite(sprites.get(age % 2, 1));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new PestParticle(level, x, y, z, sprites);
        }
    }
}
