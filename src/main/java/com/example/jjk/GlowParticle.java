package com.example.jjk;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Яркая светящаяся частица (fullbright), плавно гаснет и уменьшается. */
public class GlowParticle extends TextureSheetParticle {
    private final float baseSize;
    private final float alphaScale;

    protected GlowParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                           SpriteSet sprites, float r, float g, float b, float size, int life, float alphaScale) {
        super(level, x, y, z);
        this.pickSprite(sprites);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.rCol = r;
        this.gCol = g;
        this.bCol = b;
        this.alphaScale = alphaScale;
        this.baseSize = size * (0.85F + level.random.nextFloat() * 0.3F);
        this.quadSize = baseSize;
        this.lifetime = life + level.random.nextInt(4);
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.friction = 0.92F;
        this.alpha = alphaScale;
    }

    @Override
    public void tick() {
        super.tick();
        float f = (float) this.age / (float) this.lifetime;
        this.alpha = alphaScale * Mth.clamp(1.0F - f * f, 0.0F, 1.0F);
        this.quadSize = baseSize * (1.0F - 0.45F * f);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float r, g, b, size, alphaScale;
        private final int life;

        public Provider(SpriteSet sprites, float r, float g, float b, float size, int life, float alphaScale) {
            this.sprites = sprites;
            this.r = r; this.g = g; this.b = b; this.size = size; this.life = life; this.alphaScale = alphaScale;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new GlowParticle(level, x, y, z, vx, vy, vz, sprites, r, g, b, size, life, alphaScale);
        }
    }
}
