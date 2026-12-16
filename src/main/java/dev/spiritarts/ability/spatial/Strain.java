package dev.spiritarts.ability.spatial;

import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import org.joml.Vector3f;

/** Applies {@link StrainRules} to a player: gains, decay, and cracking into Strained. */
public final class Strain {
    private Strain() {}

    private static final DustParticleEffect HAZE = new DustParticleEffect(new Vector3f(0.55f, 0.2f, 0.85f), 1.4f);

    public static void add(ServerPlayerEntity player, float amount) {
        if (player.isCreative() || amount <= 0) return;
        SpiritData data = SpiritEnergy.get(player);
        boolean was = data.strained();
        data.setStrain(StrainRules.add(data.strain(), amount));
        if (!was && data.strained()) {
            crack(player);
            dev.spiritarts.progression.Guide.hint(player, "strained");
        } else if (!data.strained() && data.strain().strain() >= 50) {
            dev.spiritarts.progression.Guide.hint(player, "strain");
        }
    }

    public static boolean strained(SpiritData data) { return data.strained(); }

    public static void tick(ServerPlayerEntity player, SpiritData data) {
        StrainRules.State s = data.strain();
        if (s.strain() <= 0f && s.strainedTicks() <= 0) return;
        data.setStrain(StrainRules.tick(s));
        if (data.strained() && player.age % 5 == 0) {
            player.getServerWorld().spawnParticles(HAZE, player.getX(), player.getEyeY(), player.getZ(), 2, 0.3, 0.2, 0.3, 0);
        }
    }

    private static void crack(ServerPlayerEntity player) {
        InfinityField.releaseAll(player);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, StrainRules.STRAINED_TICKS, 0, false, false, true));
        ServerWorld w = player.getServerWorld();
        w.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STRAIN_CRACK, SoundCategory.PLAYERS, 1f, 0.7f);
        w.spawnParticles(HAZE, player.getX(), player.getEyeY(), player.getZ(), 30, 0.5, 0.4, 0.5, 0.02);
    }
}
