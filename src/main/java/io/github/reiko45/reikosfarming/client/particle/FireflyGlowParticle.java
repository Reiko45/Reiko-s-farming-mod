package io.github.reiko45.reikosfarming.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * The glow of a firefly in a Firefly Jar: a soft yellow-green dot that drifts a little, swells into light and fades out
 * again, at full brightness whatever the light round it.
 */
public class FireflyGlowParticle extends TextureSheetParticle {
    private final float fullSize;

    protected FireflyGlowParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.gravity = 0.0F;
        this.friction = 0.9F;
        this.hasPhysics = false;
        this.lifetime = 20 + random.nextInt(25);
        this.fullSize = 0.035F + random.nextFloat() * 0.02F;
        this.quadSize = 0.0F;
        this.xd = (random.nextDouble() - 0.5) * 0.004;
        this.yd = (random.nextDouble() - 0.5) * 0.004;
        this.zd = (random.nextDouble() - 0.5) * 0.004;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        // Up into light and out again.
        float t = (float) age / lifetime;
        float bright = Mth.sin(t * Mth.PI);
        quadSize = fullSize * (0.5F + 0.5F * bright);
        alpha = bright;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new FireflyGlowParticle(level, x, y, z, sprites);
        }
    }
}
