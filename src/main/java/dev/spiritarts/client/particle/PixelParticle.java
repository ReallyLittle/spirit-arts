package dev.spiritarts.client.particle;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;

/** A flat pixel-art particle: fixed size, optional gravity, linear fade, optional sprite animation. */
public class PixelParticle extends SpriteBillboardParticle {

    /** Per-type behaviour. */
    public record Settings(int lifetime, float gravity, float scale, boolean fade, boolean animate, boolean fullBright) {
        public static final Settings DEFAULT = new Settings(20, 0f, 0.15f, true, false, true);
    }

    private final SpriteProvider sprites;
    private final Settings settings;

    public PixelParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz,
                         SpriteProvider sprites, Settings settings) {
        super(world, x, y, z, vx, vy, vz);
        this.sprites = sprites;
        this.settings = settings;
        this.velocityX = vx;
        this.velocityY = vy;
        this.velocityZ = vz;
        this.maxAge = settings.lifetime();
        this.gravityStrength = settings.gravity();
        this.scale = settings.scale();
        this.velocityMultiplier = 0.9f;
        if (settings.animate()) setSpriteForAge(sprites);
        else setSprite(sprites.getSprite(world.random));
    }

    @Override
    public void tick() {
        super.tick();
        if (settings.animate()) setSpriteForAge(sprites);
        if (settings.fade()) alpha = 1f - (float) age / maxAge;
    }

    @Override
    protected int getBrightness(float tint) {
        return settings.fullBright() ? 0xF000F0 : super.getBrightness(tint);
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }
}
