package dev.spiritarts.dome;

import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.alert.Alerts;
import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import dev.spiritarts.technique.TechniqueManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Pressing the dome key: the hand sign (a hit cancels it), then the cost, the alert, and the dome. */
public final class DomeCasting {
    public static final String EXPANDS = "alert.spiritarts.expands";
    /** Ticks left in each caster's hand sign. */
    private static final Map<UUID, Integer> WINDUP = new HashMap<>();

    private DomeCasting() {}

    public static boolean isWindingUp(PlayerEntity player) { return WINDUP.containsKey(player.getUuid()); }

    public static void press(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (dev.spiritarts.dome.gamble.Standoff.frozen(player)) { deny(player); return; } // nothing until it ends
        Optional<ActiveDome> own = DomeManager.activeOf(player);
        if (own.isPresent()) {
            DomeManager.close(server, own.get(), CloseReason.CLOSED_EARLY);
            return;
        }
        SpiritData data = SpiritEnergy.get(player);
        ResolvedTechnique t = TechniqueManager.techniqueOf(player);
        if (t == null || t.dome() == null || !data.domeUnlocked() || data.burnoutTicks() > 0 || isWindingUp(player)) {
            deny(player);
            return;
        }
        WINDUP.put(player.getUuid(), t.dome().windupTicks());
        player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.DOME_WINDUP,
                SoundCategory.PLAYERS, 1.0f, 1.0f);
        if (t.dome().windupTicks() == 0) finish(player);
        SpiritEnergy.sync(player);
    }

    public static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Integer> e : List.copyOf(WINDUP.entrySet())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null || !p.isAlive()) { WINDUP.remove(e.getKey()); continue; }
            int left = e.getValue() - 1;
            spiral(p, left);
            if (left <= 0) finish(p);
            else WINDUP.put(e.getKey(), left);
        }
    }

    /** Any damage during the hand sign breaks it. Nothing is spent. */
    public static void onDamaged(LivingEntity entity) {
        if (entity instanceof ServerPlayerEntity p && WINDUP.remove(p.getUuid()) != null) {
            deny(p);
            SpiritEnergy.sync(p);
        }
    }

    public static void clear(PlayerEntity player) { WINDUP.remove(player.getUuid()); }

    private static void finish(ServerPlayerEntity p) {
        WINDUP.remove(p.getUuid());
        if (dev.spiritarts.dome.gamble.Standoff.frozen(p)) { deny(p); return; }
        ResolvedTechnique t = TechniqueManager.techniqueOf(p);
        ResolvedDome<?> dome = t == null || t.dome() == null ? null : DomeTypes.resolve(t.domeId(), t.dome());
        if (dome == null || DomeManager.activeOf(p).isPresent() || !DomeManager.canOpen(p, dome.definition().radius())) {
            deny(p);
            return;
        }

        if (dome.type() == dev.spiritarts.dome.gamble.IdleDeathGamble.TYPE) { // a standoff needs one enemy and open ground
            String why = DomeManager.findClashPartner(p, dome.definition().radius()).isPresent() ? "no_clash"
                    : dev.spiritarts.dome.gamble.Standoff.findTarget(p, dome.definition().radius()) == null ? "no_target" : null;
            if (why != null) {
                p.sendMessage(net.minecraft.text.Text.translatable("message.spiritarts.gamble." + why), true);
                deny(p);
                return;
            }
        }
        SpiritData data = SpiritEnergy.get(p);
        if (!p.isCreative()) {
            DomeCost.Cost cost = DomeCost.of(data.currentSe(), data.maxSe(),
                    dev.spiritarts.dome.gamble.GlassCannon.domeCost(t.dome().seCostFraction(), dev.spiritarts.dome.gamble.Fever.active(p)),
                    t.dome().backlashPctPerHp());
            data.setCurrentSe(cost.seAfter());
            if (dev.spiritarts.ability.spatial.InfinityField.TECHNIQUE.equals(data.techniqueId())) {
                dev.spiritarts.ability.spatial.Strain.add(p, dev.spiritarts.ability.spatial.StrainRules.DOME);
            }
            if (cost.healthLoss() > 0) {
                // Backlash: the missing energy is torn out of the body.
                p.damage(p.getServerWorld().getDamageSources().magic(), cost.healthLoss());
                if (!p.isAlive()) return;
            }
        }
        DomeManager.open(p, dome);
        dev.spiritarts.progression.Guide.goal(p, "expansion");
        if (t.domeId().getPath().equals("idle_death_gamble")) dev.spiritarts.progression.Guide.hint(p, "gamble");
        Alerts.broadcast(p, EXPANDS, AbilityText.key("dome", t.domeId()));
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.DOME_EXPAND,
                SoundCategory.PLAYERS, 4.0f, 1.0f);
        SpiritEnergy.sync(p);
    }

    private static void spiral(ServerPlayerEntity p, int left) {
        ServerWorld world = p.getServerWorld();
        double r = 0.6 + left * 0.08;
        for (int i = 0; i < 3; i++) {
            double a = (p.age * 0.5) + i * (Math.PI * 2 / 3);
            world.spawnParticles(ModParticles.PIXEL_SHARD, p.getX() + Math.cos(a) * r, p.getY() + 1.0,
                    p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    private static void deny(ServerPlayerEntity player) {
        player.playSoundToPlayer(SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.4f, 1.6f);
    }
}
