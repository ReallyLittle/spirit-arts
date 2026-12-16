package dev.spiritarts.dome.gamble;

import dev.spiritarts.alert.Alerts;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Hakari's jackpot bonus and the Fever stacks that lead to it. While the Jackpot effect lasts (4:11), SE stays full,
 * the body heals itself fast and shakes off bad effects, and only one hit of at least your max health can kill you.
 */
public final class Fever {
    public static final String JACKPOT_ALERT = "alert.spiritarts.jackpot";
    private static final float HEAL_PER_TICK = 6f / 20f; // 3 hearts a second

    private static final Map<UUID, FeverRules.Mode> NEXT_MODE = new HashMap<>();
    private static final Map<UUID, Integer> STACKS = new HashMap<>();

    private Fever() {}

    public static void jackpot(ServerPlayerEntity player, int digit) {
        dev.spiritarts.progression.Guide.goal(player, "jackpot");
        player.addStatusEffect(new StatusEffectInstance(ModEffects.JACKPOT, FeverRules.JACKPOT_TICKS, 0, false, true, true));
        NEXT_MODE.put(player.getUuid(), FeverRules.after(digit));
        SpiritData data = SpiritEnergy.get(player);
        data.setBurnoutTicks(0);
        data.clearCooldowns();
        player.removeStatusEffect(dev.spiritarts.registry.ModEffects.EXHAUSTED);
        data.setCurrentSe(data.maxSe());
        SpiritEnergy.sync(player);
        player.getServerWorld().spawnParticles(ParticleTypes.FIREWORK, player.getX(), player.getY() + 1, player.getZ(),
                120, 1.5, 1.5, 1.5, 0.25);
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.JACKPOT,
                SoundCategory.PLAYERS, 3f, 1f);
        Alerts.broadcast(player, JACKPOT_ALERT, null);
    }

    public static boolean active(LivingEntity e) { return e.hasStatusEffect(ModEffects.JACKPOT); }

    /** Every tick for every player. */
    public static void tick(ServerPlayerEntity player, SpiritData data) {
        if (!active(player)) return;
        data.setCurrentSe(data.maxSe());
        data.clearCooldowns();
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(HEAL_PER_TICK);
            if (player.age % 10 == 0) {
                player.getServerWorld().spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(),
                        2, 0.5, 0.5, 0.5, 0);
            }
            if (player.age % 20 == 0) {
                player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.JACKPOT_HEAL,
                        SoundCategory.PLAYERS, 0.5f, 1.4f);
            }
        }
        if (player.age % 20 == 0) {
            player.getStatusEffects().stream()
                    .filter(i -> i.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL)
                    .map(StatusEffectInstance::getEffectType).toList()
                    .forEach(player::removeStatusEffect);
        }
        if (player.age % 6 == 0) { // dancing to the jackpot song
            player.getServerWorld().spawnParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 2.2, player.getZ(),
                    0, player.getRandom().nextDouble(), 0, 0, 1);
        }
        if (player.age % 4 == 0) {
            player.getServerWorld().spawnParticles(ParticleTypes.WAX_OFF, player.getX(), player.getY() + 1, player.getZ(),
                    3, 0.4, 0.7, 0.4, 0.5);
        }
    }

    /** Called before a player would die: true keeps them alive at half a heart. */
    public static boolean savesFromDeath(LivingEntity e, float damage) {
        if (!active(e) || !FeverRules.survives(damage, e.getMaxHealth())) return false;
        e.setHealth(1f);
        if (e.getWorld() instanceof net.minecraft.server.world.ServerWorld w) { // shrugged off
            w.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, e.getX(), e.getY() + 1, e.getZ(), 80, 0.6, 0.9, 0.6, 0.5);
            w.playSound(null, e.getX(), e.getY(), e.getZ(), net.minecraft.sound.SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1f, 1.3f);
        }
        return true;
    }

    /** What the player's next Idle Death Gamble is like (used once). */
    public static FeverRules.Mode takeMode(UUID player) {
        FeverRules.Mode m = NEXT_MODE.remove(player);
        return m == null ? FeverRules.Mode.NORMAL : m;
    }

    public static void addStack(UUID player) {
        STACKS.merge(player, 1, (a, b) -> Math.min(GambleOdds.MAX_STACKS, a + b));
    }

    public static int stacks(UUID player) { return STACKS.getOrDefault(player, 0); }

    public static void clearStacks(UUID player) { STACKS.remove(player); }

    public static void forget(UUID player) {
        NEXT_MODE.remove(player);
        STACKS.remove(player);
    }
}
