package io.github.reiko45.reikosfarming.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A pale grey blight spore drifting up off a sick crop and fading. */
public class BlightSporeParticle extends TextureSheetParticle {
    private final float startAlpha;

    protected BlightSporeParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.gravity = -0.05F;
        this.friction = 0.9F;
        this.hasPhysics = false;
        this.lifetime = 30 + random.nextInt(25);
        this.quadSize = 0.07F + random.nextFloat() * 0.06F;
        this.startAlpha = 0.75F + random.nextFloat() * 0.2F;
        this.alpha = startAlpha;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float left = 1.0F - (float) age / lifetime;
        this.alpha = startAlpha * Math.min(1.0F, left * 2.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new BlightSporeParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
