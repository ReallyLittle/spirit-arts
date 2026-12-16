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
 * Idle Death Gamble ({@code spiritarts:idle_death_gamble}): the dome is a pachinko machine. Its sure-hit forces the
 * rules into everyone's mind — they all see the reels — and each spin's effect is a real attack. Three of a kind is
 * a jackpot: the dome vanishes and the caster gets 4:11 of endless SE and healing.
 */
public final class IdleDeathGamble implements DomeBehavior<IdleDeathGambleParams> {
    public static final DomeType<IdleDeathGambleParams> TYPE = DomeTypes.register(new DomeType<>(
            SpiritArts.id("idle_death_gamble"), IdleDeathGambleParams.CODEC, new IdleDeathGamble()));
    private static final int FIRST_SPIN = 20;

    private static final class Machine {
        final int interval;
        final boolean oddBonus;
        int nextSpin = FIRST_SPIN, sinceSpin, spins, streak, jackpotIn = -1, jackpotDigit, resolveAt;
        float healthAtSpin = -1;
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
    }

    @Override
    public void tick(ActiveDome dome, IdleDeathGambleParams p) {
        Machine m = MACHINES.get(dome.id());
        ServerPlayerEntity owner = owner(dome);
        if (m == null || owner == null) return;
        m.sinceSpin++;
        if (m.jackpotIn >= 0) {
            if (m.jackpotIn-- == 0) {
                List<ServerPlayerEntity> watchers = watchers(dome, owner);
                List<LivingEntity> trapped = new ArrayList<>();
                for (UUID id : dome.trapped()) {
                    if (owner.getServerWorld().getEntity(id) instanceof LivingEntity v && v != owner) trapped.add(v);
                }
                DomeManager.close(owner.getServer(), dome, CloseReason.JACKPOT);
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

    /** True while this player's Idle Death Gamble is running: they take more damage. */
    public static boolean allIn(ServerPlayerEntity player) {
        return DomeManager.activeOf(player).map(d -> MACHINES.containsKey(d.id())).orElse(false);
    }

    public static int bonusGap(ActiveDome d) {
        return d.dome().params() instanceof IdleDeathGambleParams p ? p.bonusGapTicks() : 40;
    }

    private static void spin(ActiveDome dome, Machine m, ServerPlayerEntity owner) {
        if (dome.clashWith() != null) { m.nextSpin = m.interval; return; } // a clash stalls the machine
        GambleMachine.Spin s = GambleMachine.spin(RANDOM, m.spins, Fever.stacks(owner.getUuid()), m.oddBonus, m.streak);
        m.spins++;
        m.streak = s.consecutiveStreak();
        if (!owner.isCreative()) { // every spin bleeds you
            var data = dev.spiritarts.energy.SpiritEnergy.get(owner);
            GlassCannon.Cost cost = GlassCannon.spinCost(data.currentSe(), data.maxSe());
            data.setCurrentSe(cost.seAfter());
            dev.spiritarts.energy.SpiritEnergy.sync(owner);
            if (cost.healthLoss() > 0) owner.damage(owner.getServerWorld().getDamageSources().magic(), cost.healthLoss());
        }
        m.sinceSpin = 0;
        boolean reach = s.riichi() != GambleMachine.Riichi.NONE;
        m.resolveAt = ReelAnimation.stopTick(reach) + 4;
        m.nextSpin = Math.max(m.interval, m.resolveAt + 8); // a reach finishes before the next spin
        m.pending = s;
        GambleFx.board(owner.getServerWorld(), dome.id(), dome.center(), dome.radius(), GambleFx.spinText(s, false), 400);
        if (m.healthAtSpin < 0) m.healthAtSpin = owner.getHealth();
        GambleSpinPayload payload = new GambleSpinPayload((byte) s.effect().ordinal(), (byte) s.colour().ordinal(),
                (byte) s.a(), (byte) s.b(), (byte) s.c(), (byte) s.riichi().ordinal(), s.jackpot(), m.spins);
        for (ServerPlayerEntity p : watchers(dome, owner)) ServerPlayNetworking.send(p, payload);
        ServerWorld world = owner.getServerWorld();
        world.playSound(null, dome.center().x, dome.center().y, dome.center().z, ModSounds.GAMBLE_SPIN,
                SoundCategory.PLAYERS, 2f, 1f);
        if (s.riichi() != GambleMachine.Riichi.NONE) {
            world.playSound(null, dome.center().x, dome.center().y, dome.center().z, ModSounds.GAMBLE_REACH,
                    SoundCategory.PLAYERS, 2f, 1f);
        }
    }

    /** When the reels stop: the effect lands, and a jackpot is paid out a moment later. */
    private static void resolve(ActiveDome dome, Machine m, GambleMachine.Spin s, ServerPlayerEntity owner,
                                IdleDeathGambleParams p) {
        m.pending = null;
        ServerWorld world = owner.getServerWorld();
        List<LivingEntity> targets = new ArrayList<>();
        for (UUID id : dome.trapped()) {
            if (world.getEntity(id) instanceof LivingEntity v && DomeManager.sureHitReaches(dome, v)) targets.add(v);
        }
        switch (s.effect()) {
            case RESERVE_BALLS -> {
                Vec3d from = owner.getEyePos();
                for (LivingEntity v : targets) {
                    Vec3d to = v.getBoundingBox().getCenter();
                    Shutters.ballTrail(world, from, to);
                    v.damage(world.getDamageSources().playerAttack(owner), p.ballDamage());
                    world.playSound(null, to.x, to.y, to.z, ModSounds.PACHINKO_HIT, SoundCategory.PLAYERS, 1f, 1.2f);
                    from = to;
                }
            }
            case SHUTTER_DOORS -> targets.stream().min(Comparator.comparingDouble(v -> v.squaredDistanceTo(owner)))
                    .ifPresent(v -> Shutters.slam(owner, v, p.doorDamage(), p.doorRootTicks()));
            case CONSECUTIVE -> { // replays the sequence: the damage you took since the last spin is undone
                float lost = m.healthAtSpin - owner.getHealth();
                if (lost > 0) owner.heal(lost);
            }
        }
        m.healthAtSpin = owner.getHealth();
        GambleFx.board(world, dome.id(), dome.center(), dome.radius(), GambleFx.spinText(s, true), 400);
        if (s.jackpot()) {
            m.jackpotIn = 10;
            m.jackpotDigit = s.a();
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
