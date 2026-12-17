package dev.spiritarts.dome.gamble;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.dome.*;
import dev.spiritarts.network.GambleSpinPayload;
import dev.spiritarts.registry.ModSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/**
 * Idle Death Gamble ({@code spiritarts:idle_death_gamble}): a standoff. The caster and one enemy are frozen in a
 * white arena ({@link Standoff}) and watch at most five spins; nobody takes damage. Three of a kind is a jackpot: the
 * dome vanishes and the caster gets 4:11 of endless SE and healing. No jackpot is a bust and leaves them open.
 */
public final class IdleDeathGamble implements DomeBehavior<IdleDeathGambleParams> {
    public static final DomeType<IdleDeathGambleParams> TYPE = DomeTypes.register(new DomeType<>(
            SpiritArts.id("idle_death_gamble"), IdleDeathGambleParams.CODEC, new IdleDeathGamble()));
    private static final int FIRST_SPIN = 20;

    private static final class Machine {
        final int interval;
        final boolean oddBonus;
        int nextSpin = FIRST_SPIN, sinceSpin, spins, streak, jackpotIn = -1, jackpotDigit, resolveAt, bustIn = -1;
        GambleMachine.Spin pending;

        Machine(int interval, boolean oddBonus) { this.interval = interval; this.oddBonus = oddBonus; }
    }

    private static final Map<UUID, Machine> MACHINES = new HashMap<>();
    private static final Random RANDOM = new Random();

    public static void init() {}

    @Override
    public void applySureHit(ActiveDome dome, LivingEntity victim, IdleDeathGambleParams p) {
        // The sure-hit is the rules themselves: everyone trapped sees the reels. Damage comes from each spin's effect.
    }

    @Override
    public void onOpen(ActiveDome dome, IdleDeathGambleParams p) {
        FeverRules.Mode mode = Fever.takeMode(dome.owner());
        MACHINES.put(dome.id(), new Machine(FeverRules.spinInterval(p.spinIntervalTicks(), mode),
                mode == FeverRules.Mode.HIGHER_ODDS));
        ServerPlayerEntity owner = owner(dome);
        if (owner != null) Standoff.open(dome, owner);
    }

    @Override
    public boolean ownerAway(ActiveDome dome, IdleDeathGambleParams p) { return Standoff.isStandoff(dome.id()); }

    @Override
    public void tick(ActiveDome dome, IdleDeathGambleParams p) {
        Machine m = MACHINES.get(dome.id());
        ServerPlayerEntity owner = owner(dome);
        if (m == null || owner == null) return;
        if (!Standoff.tick(dome)) { // the enemy is gone: the gamble just ends, no penalty
            DomeManager.close(owner.getServer(), dome, CloseReason.OPPONENT_GONE);
            return;
        }
        m.sinceSpin++;
        if (m.bustIn >= 0) {
            if (m.bustIn-- == 0) DomeManager.close(owner.getServer(), dome, CloseReason.TIMEOUT);
            return;
        }
        if (m.jackpotIn >= 0) {
            if (m.jackpotIn-- == 0) {
                List<ServerPlayerEntity> watchers = watchers(dome, owner);
                Set<UUID> ids = Set.copyOf(dome.trapped());
                DomeManager.close(owner.getServer(), dome, CloseReason.JACKPOT); // sends both back first
                List<LivingEntity> trapped = new ArrayList<>();
                for (UUID id : ids) {
                    if (owner.getServerWorld().getEntity(id) instanceof LivingEntity v && v != owner) trapped.add(v);
                }
                Fever.jackpot(owner, m.jackpotDigit);
                GambleFx.jackpot(owner, dome.id(), dome.center(), dome.radius(), m.jackpotDigit, watchers, trapped);
            }
            return;
        }
        if (m.pending != null && m.sinceSpin == m.resolveAt) resolve(dome, m, m.pending, owner, p);
        if (--m.nextSpin <= 0) spin(dome, m, owner);
    }

    @Override
    public void onClose(ActiveDome dome, CloseReason reason, IdleDeathGambleParams p) {
        MACHINES.remove(dome.id());
        if (owner(dome) instanceof ServerPlayerEntity o) Standoff.close(o.getServer(), dome.id());
        else if (dome.serverWorld() != null) Standoff.close(dome.serverWorld().getServer(), dome.id());
        if (reason.startsBurnout() && owner(dome) instanceof ServerPlayerEntity owner) {
            // Bust: the machine took everything and paid nothing.
            owner.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(dev.spiritarts.registry.ModEffects.EXHAUSTED,
                    GlassCannon.EXHAUSTED_TICKS, 0, false, true, true));
            owner.getServerWorld().playSound(null, owner.getX(), owner.getY(), owner.getZ(), ModSounds.GAMBLE_BUST,
                    SoundCategory.PLAYERS, 2f, 1f);
            dev.spiritarts.alert.Alerts.broadcast(owner, "alert.spiritarts.bust", null);
            dev.spiritarts.progression.Guide.goal(owner, "goes_bust");
        }
        Fever.clearStacks(dome.owner());
        GambleFx.forgetBoard(dome.id(), 20);
    }

    /** Using Shutter Strike or Pachinko Ricochet inside your own dome spins the machine again (at most every 2 s). */
    public static void bonusSpin(ServerPlayerEntity caster, int minGapTicks) {
        DomeManager.activeOf(caster).ifPresent(d -> {
            Machine m = MACHINES.get(d.id());
            if (m != null && m.jackpotIn < 0 && m.sinceSpin >= minGapTicks && d.clashWith() == null) spin(d, m, caster);
        });
    }

    @Override
    public int burnoutTicks(CloseReason reason, int base) { return GlassCannon.bustBurnout(base); }

    public static int bonusGap(ActiveDome d) {
        return d.dome().params() instanceof IdleDeathGambleParams p ? p.bonusGapTicks() : 40;
    }

    private static void spin(ActiveDome dome, Machine m, ServerPlayerEntity owner) {
        if (dome.clashWith() != null) { m.nextSpin = m.interval; return; } // a clash stalls the machine
        GambleMachine.Spin s = GambleMachine.spin(RANDOM, m.spins, Fever.stacks(owner.getUuid()), m.oddBonus, m.streak);
        m.spins++;
        m.streak = s.consecutiveStreak();
        m.sinceSpin = 0;
        boolean reach = s.riichi() != GambleMachine.Riichi.NONE;
        m.resolveAt = ReelAnimation.stopTick(reach) + 4;
        m.nextSpin = Math.max(m.interval, m.resolveAt + 8); // a reach finishes before the next spin
        m.pending = s;
        GambleSpinPayload payload = new GambleSpinPayload((byte) s.effect().ordinal(), (byte) s.colour().ordinal(),
                (byte) s.a(), (byte) s.b(), (byte) s.c(), (byte) s.riichi().ordinal(), s.jackpot(), m.spins);
        for (ServerPlayerEntity p : watchers(dome, owner)) {
            ServerPlayNetworking.send(p, payload);
            p.playSoundToPlayer(ModSounds.GAMBLE_SPIN, SoundCategory.PLAYERS, 1f, 1f);
            if (reach) p.playSoundToPlayer(ModSounds.GAMBLE_REACH, SoundCategory.PLAYERS, 1f, 1f);
        }
    }

    /** When the reels stop: nothing is hurt — a jackpot is paid out a moment later, the fifth miss is a bust. */
    private static void resolve(ActiveDome dome, Machine m, GambleMachine.Spin s, ServerPlayerEntity owner,
                                IdleDeathGambleParams p) {
        m.pending = null;
        if (s.jackpot()) {
            m.jackpotIn = 10;
            m.jackpotDigit = s.a();
        } else if (StandoffRules.bustAfter(m.spins, false)) {
            m.bustIn = 30;
        }
    }

    private static List<ServerPlayerEntity> watchers(ActiveDome dome, ServerPlayerEntity owner) {
        List<ServerPlayerEntity> list = new ArrayList<>();
        list.add(owner);
        for (UUID id : dome.trapped()) {
            ServerPlayerEntity p = owner.getServer().getPlayerManager().getPlayer(id);
            if (p != null && p != owner) list.add(p);
        }
        return list;
    }

    private static ServerPlayerEntity owner(ActiveDome d) {
        ServerWorld w = d.serverWorld();
        return w == null ? null : w.getServer().getPlayerManager().getPlayer(d.owner());
    }
}
