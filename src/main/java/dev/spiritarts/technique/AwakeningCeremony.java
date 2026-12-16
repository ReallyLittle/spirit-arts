package dev.spiritarts.technique;

import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.alert.Alerts;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.effect.WorldEffect;
import dev.spiritarts.effect.WorldEffectManager;
import dev.spiritarts.progression.ModCriteria;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/**
 * Plays after a technique is chosen: glyphs spiral up into the player for two seconds, then burst; the player gets
 * XP, the "Awakened" advancement and a subtitle naming their technique.
 */
public final class AwakeningCeremony {
    private AwakeningCeremony() {}

    private static final int GLYPHS_PER_TICK = 6;
    private static final int BURST_SHARDS = 60;

    public static void start(ServerPlayerEntity player, ResolvedTechnique technique) {
        // Rewards come first: leaving or dying mid-ceremony must not lose them for good.
        player.addExperience(SpiritServerConfig.current().awakeningXp());
        ModCriteria.AWAKENED.trigger(player);
        dev.spiritarts.progression.Guide.hint(player, "start");
        WorldEffectManager.add(player.getServerWorld(), new Effect(player, technique));
    }

    private static final class Effect implements WorldEffect {
        private final ServerPlayerEntity player;
        private final ResolvedTechnique technique;
        private int tick;

        Effect(ServerPlayerEntity player, ResolvedTechnique technique) {
            this.player = player;
            this.technique = technique;
        }

        @Override
        public boolean tick(ServerWorld world) {
            if (player.isRemoved() || player.getServerWorld() != world) return false;
            Vec3d feet = player.getPos();
            if (tick == 0) {
                world.playSound(null, feet.x, feet.y, feet.z, ModSounds.AWAKENING_RISE, SoundCategory.PLAYERS, 1f, 1f);
            }
            if (tick < AwakeningAnimation.DURATION_TICKS) {
                for (int i = 0; i < GLYPHS_PER_TICK; i++) {
                    Vec3d at = feet.add(AwakeningAnimation.glyphOffset(tick, i, GLYPHS_PER_TICK));
                    world.spawnParticles(ModParticles.AWAKENING_GLYPH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
                tick++;
                return true;
            }
            finish(world, feet);
            return false;
        }

        private void finish(ServerWorld world, Vec3d feet) {
            double chest = feet.y + player.getHeight() * 0.6;
            world.spawnParticles(ModParticles.PIXEL_SHARD, feet.x, chest, feet.z, BURST_SHARDS, 0.2, 0.2, 0.2, 0.35);
            world.playSound(null, feet.x, feet.y, feet.z, ModSounds.AWAKENING_CHIME, SoundCategory.PLAYERS, 1.2f, 1f);
            Alerts.broadcast(player, Alerts.AWAKENS, AbilityText.key("technique", technique.id()));
        }
    }
}
