package dev.spiritarts.combat;

import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModEffects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;

/**
 * Critical Soul Strike: a melee hit landed within {@link SpiritConfig#SOUL_STRIKE_WINDOW_TICKS}
 * of the attack cooldown fully recharging (or a rare random roll on a charged hit).
 */
public final class SoulStrike {
    private SoulStrike() {}

    private static final DustParticleEffect BLACK = new DustParticleEffect(new Vector3f(0.02f, 0.0f, 0.02f), 1.7f);
    private static final DustParticleEffect RED = new DustParticleEffect(new Vector3f(0.9f, 0.04f, 0.08f), 1.1f);

    /**
     * Called at the start of PlayerEntity#attack, before the cooldown is reset.
     *
     * @param lastAttackedTicks ticks since the player's last swing (vanilla attack-cooldown counter)
     */
    public static boolean shouldTrigger(PlayerEntity player, Entity target, int lastAttackedTicks) {
        if (!(target instanceof LivingEntity) || !target.isAttackable() || target.handleAttack(player)) return false;

        // Vanilla's charge formula uses (lastAttackedTicks + 0.5) / ticksPerFullCharge.
        float ticksSinceFullCharge = lastAttackedTicks + 0.5f - player.getAttackCooldownProgressPerTick();
        if (ticksSinceFullCharge >= 0f && ticksSinceFullCharge <= SpiritDefinitions.current().basics().soulStrike().windowTicks()) {
            return true;
        }
        return player.getAttackCooldownProgress(0.5f) >= SpiritDefinitions.current().basics().soulStrike().minCharge()
                && player.getRandom().nextFloat() < SpiritDefinitions.current().basics().soulStrike().randomChance();
    }

    /** Applies the strike to a damage value (post-armor) and plays all feedback. Returns the new damage. */
    public static float execute(ServerPlayerEntity attacker, LivingEntity target, float damage) {
        float boosted = Math.max(damage * SpiritDefinitions.current().basics().soulStrike().floorMultiplier(),
                (float) Math.pow(damage, SpiritDefinitions.current().basics().soulStrike().exponent()));

        SpiritEnergy.restore(attacker, SpiritEnergy.get(attacker).maxSe() * SpiritDefinitions.current().basics().soulStrike().seRestoreFraction());
        attacker.addStatusEffect(new StatusEffectInstance(ModEffects.IN_THE_ZONE,
                SpiritDefinitions.current().basics().soulStrike().zoneDurationTicks(), 0, false, true, true));
        attacker.sendMessage(Text.translatable("message.spiritarts.soul_strike")
                .formatted(Formatting.DARK_RED, Formatting.BOLD), true);

        ServerWorld world = attacker.getServerWorld();
        Vec3d center = target.getPos().add(0, target.getHeight() * 0.55, 0);
        spawnLightning(world, center, world.getRandom());
        world.spawnParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 25, 0.4, 0.4, 0.4, 0.6);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
                SoundCategory.PLAYERS, 1.4f, 1.5f);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT,
                SoundCategory.PLAYERS, 1.2f, 0.6f);
        return boosted;
    }

    /** Jagged black arcs with red cores bursting out from the impact point. */
    private static void spawnLightning(ServerWorld world, Vec3d center, Random random) {
        int bolts = 6;
        for (int b = 0; b < bolts; b++) {
            Vec3d dir = new Vec3d(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize();
            Vec3d pos = center;
            for (int seg = 0; seg < 6; seg++) {
                Vec3d jitter = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).multiply(0.3);
                Vec3d next = pos.add(dir.multiply(0.55)).add(jitter);
                Vec3d step = next.subtract(pos);
                int points = 5;
                for (int p = 0; p <= points; p++) {
                    Vec3d at = pos.add(step.multiply(p / (double) points));
                    world.spawnParticles(BLACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    if (p % 2 == 0) world.spawnParticles(RED, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
                }
                pos = next;
            }
        }
    }
}
