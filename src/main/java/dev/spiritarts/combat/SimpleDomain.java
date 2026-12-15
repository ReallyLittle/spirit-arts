package dev.spiritarts.combat;

import dev.spiritarts.data.BasicsDefinition;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.dome.ActiveDome;
import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.dome.SimpleDomainRules;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Simple Domain: crouch and hold Reinforce to raise a small circle that stops a dome's sure-hit. It holds only while
 * you stand still on the ground, drains SE, and a dome wears it down — faster the more refined the dome.
 */
public final class SimpleDomain {
    private static final double MAX_HEIGHT = 2.0;

    private static final class Raised {
        final World world;
        final Vec3d anchor;
        int pressure;

        Raised(World world, Vec3d anchor) { this.world = world; this.anchor = anchor; }
    }

    private static final Map<UUID, Raised> RAISED = new HashMap<>();
    private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();

    private SimpleDomain() {}

    public static void init() {
        DomeManager.setShield(e -> protects(e.getWorld(), e.getPos()));
    }

    /** Is {@code pos} inside a circle of this radius around the anchor (and not far above or below it). */
    public static boolean inside(Vec3d anchor, double radius, Vec3d pos) {
        double dx = pos.x - anchor.x, dz = pos.z - anchor.z;
        return dx * dx + dz * dz <= radius * radius && Math.abs(pos.y - anchor.y) <= MAX_HEIGHT;
    }

    public static boolean protects(World world, Vec3d pos) {
        double r = SpiritDefinitions.current().basics().simpleDomain().radius();
        for (Raised s : RAISED.values()) if (s.world == world && inside(s.anchor, r, pos)) return true;
        return false;
    }

    public static boolean isRaised(ServerPlayerEntity player) { return RAISED.containsKey(player.getUuid()); }

    /** Called every tick for every player. Returns true while Simple Domain is up (Reinforcement is then off). */
    public static boolean tick(ServerPlayerEntity player, SpiritData data) {
        UUID id = player.getUuid();
        BasicsDefinition.SimpleDomain cfg = SpiritDefinitions.current().basics().simpleDomain();
        COOLDOWN.computeIfPresent(id, (k, v) -> v > 1 ? v - 1 : null);
        boolean wants = data.reinforceRequested() && player.isSneaking() && player.isAlive() && !player.isSpectator();
        Raised s = RAISED.get(id);

        if (s == null) {
            if (!wants || !SimpleDomainRules.canRaise(player.isOnGround(), COOLDOWN.containsKey(id),
                    player.isCreative() || data.currentSe() > 0f, player.hasStatusEffect(ModEffects.OVERLOADED))) {
                return false;
            }
            s = new Raised(player.getWorld(), player.getPos());
            RAISED.put(id, s);
            player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SIMPLE_DOMAIN_UP,
                    SoundCategory.PLAYERS, 0.8f, 1.0f);
        } else if (!wants || player.getWorld() != s.world) {
            RAISED.remove(id); // lowered on purpose: no sound, no cooldown
            return false;
        }

        if (!player.isCreative()) data.setCurrentSe(data.currentSe() - cfg.drainPerTick());

        // Pressure: ticks spent inside an enemy dome whose sure-hit is live.
        float strongest = 0f;
        for (ActiveDome d : DomeManager.all()) {
            if (d.owner().equals(id) || d.clashWith() != null || !d.trapped().contains(id)) continue;
            strongest = Math.max(strongest, d.definition().refinement());
        }
        int maxHold = Integer.MAX_VALUE;
        if (strongest > 0f) {
            s.pressure++;
            maxHold = SimpleDomainRules.maxHold(cfg.holdTicks(), strongest);
        }

        Vec3d p = player.getPos();
        double moved = Math.hypot(p.x - s.anchor.x, p.z - s.anchor.z);
        float se = player.isCreative() ? 1f : data.currentSe();
        Optional<SimpleDomainRules.Break> broke = SimpleDomainRules.breaks(moved, player.isOnGround(), se, s.pressure, maxHold);
        if (broke.isPresent()) {
            RAISED.remove(id);
            COOLDOWN.put(id, broke.get() == SimpleDomainRules.Break.WORN_DOWN ? 60 : 20);
            player.getWorld().playSound(null, p.x, p.y, p.z, ModSounds.SIMPLE_DOMAIN_BREAK, SoundCategory.PLAYERS, 0.8f, 1.0f);
            return false;
        }

        if (player.age % 4 == 0) ring(player, s.anchor, cfg.radius());
        return true;
    }

    public static void clear(ServerPlayerEntity player) {
        RAISED.remove(player.getUuid());
        COOLDOWN.remove(player.getUuid());
    }

    private static void ring(ServerPlayerEntity player, Vec3d c, double r) {
        int n = 16;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + player.age * 0.05;
            player.getServerWorld().spawnParticles(ModParticles.PIXEL_SHARD, c.x + Math.cos(a) * r, c.y + 0.1,
                    c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }
}
