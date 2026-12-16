package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.alert.Alerts;
import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.dome.DomeCost;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.network.OpenDollPayload;
import dev.spiritarts.registry.ModComponents;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModItems;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;

/**
 * Resonance: the doll screen opens, you pick a part, and the linked enemy pays there, wherever they are. SE and the
 * cooldown are charged only when a part is picked; a timeout, a cancel or a hit taken lets you off free.
 */
public final class Resonance {
    public static final String RESONATES = "alert.spiritarts.resonates";

    private record Pending(PendingPick pick, boolean mass, ResolvedAbility<?> ability, List<UUID> targets) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private Resonance() {}

    /** The doll screen is open for this player. */
    public static boolean picking(ServerPlayerEntity p) { return PENDING.containsKey(p.getUuid()); }

    /** Opens the doll screen if everything is in place. Always returns false: costs are paid on the pick. */
    public static boolean start(ServerPlayerEntity caster, ResolvedAbility<?> ability, boolean mass) {
        if (PENDING.containsKey(caster.getUuid())) return false;
        MinecraftServer server = caster.getServer();
        long now = caster.getServerWorld().getTime();
        boolean hasNail = caster.isCreative() || caster.getMainHandStack().isOf(ModItems.NAIL);
        List<ModComponents.Blood> pieces = new ArrayList<>();
        if (mass) {
            Set<UUID> seen = new HashSet<>();
            for (ItemStack s : caster.getInventory().main) {
                ModComponents.Blood b = s.get(ModComponents.BLOOD);
                if (b != null && seen.add(b.target())) pieces.add(b);
            }
        } else {
            autoPin(caster, now);
            ModComponents.Blood pinned = caster.getOffHandStack().get(ModComponents.PINNED);
            if (pinned != null) pieces.add(pinned);
        }
        List<ModComponents.Blood> fresh = pieces.stream().filter(b -> DollRules.fresh(b.createdAt(), now)).toList();
        List<UUID> found = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (ModComponents.Blood b : fresh) {
            if (find(server, b.target()) != null) { found.add(b.target()); names.add(b.name()); }
        }
        DollRules.Outcome o = DollRules.check(hasNail, !pieces.isEmpty(), !fresh.isEmpty(), !found.isEmpty());
        if (o != DollRules.Outcome.OK) {
            caster.sendMessage(Text.translatable("message.spiritarts.doll." + o.name().toLowerCase()).formatted(Formatting.RED), true);
            return false;
        }
        PENDING.put(caster.getUuid(), new Pending(new PendingPick(caster.getUuid(), now), mass, ability, found));
        caster.addStatusEffect(new StatusEffectInstance(ModEffects.STUNNED, DollRules.PICK_TICKS + 2, 0, false, false, false));
        caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BLOCK_GRASS_BREAK,
                SoundCategory.PLAYERS, 1f, 0.6f);
        ServerPlayNetworking.send(caster, new OpenDollPayload(String.join(", ", names), mass));
        return false;
    }

    /** Nothing fresh on the doll: pin the freshest blood you're carrying, so there's no extra step. */
    private static void autoPin(ServerPlayerEntity caster, long now) {
        ItemStack doll = caster.getOffHandStack();
        if (!doll.isOf(ModItems.STRAW_DOLL)) return;
        ModComponents.Blood pinned = doll.get(ModComponents.PINNED);
        if (pinned != null && DollRules.fresh(pinned.createdAt(), now)) return;
        ItemStack best = null;
        for (ItemStack s : caster.getInventory().main) {
            ModComponents.Blood b = s.get(ModComponents.BLOOD);
            if (b != null && DollRules.fresh(b.createdAt(), now)
                    && (best == null || b.createdAt() > best.get(ModComponents.BLOOD).createdAt())) best = s;
        }
        if (best == null) return;
        doll.set(ModComponents.PINNED, best.get(ModComponents.BLOOD));
        if (!caster.isCreative()) best.decrement(1);
    }

    /** The client's pick (-1 = cancel). */
    public static void pick(ServerPlayerEntity caster, int part) {
        Pending p = PENDING.get(caster.getUuid());
        if (p == null) return;
        if (part < 0 || part >= DollRules.BodyPart.values().length) { cancel(caster, null); return; }
        if (!p.pick().accept(caster.getUuid(), caster.getServerWorld().getTime())) { cancel(caster, "timeout"); return; }
        PENDING.remove(caster.getUuid());
        caster.removeStatusEffect(ModEffects.STUNNED);
        if (!caster.isCreative()) {
            if (!caster.getMainHandStack().isOf(ModItems.NAIL)) {
                caster.sendMessage(Text.translatable("message.spiritarts.doll.no_nail").formatted(Formatting.RED), true);
                return;
            }
            caster.getMainHandStack().decrement(1);
        }
        SpiritData data = SpiritEnergy.get(caster);
        if (p.mass()) {
            if (!caster.isCreative() && p.ability().params() instanceof DollParams.MassResonance m) {
                DomeCost.Cost cost = DomeCost.of(data.currentSe(), data.maxSe(), m.seCostFraction(), m.backlashPctPerHp());
                data.setCurrentSe(cost.seAfter());
                if (cost.healthLoss() > 0) caster.damage(caster.getServerWorld().getDamageSources().magic(), cost.healthLoss());
            }
            data.setBurnoutTicks(SpiritServerConfig.current().burnoutTicks());
            Set<UUID> used = new HashSet<>(p.targets());
            for (ItemStack s : caster.getInventory().main) {
                ModComponents.Blood b = s.get(ModComponents.BLOOD);
                if (b != null && used.contains(b.target())) s.setCount(0);
            }
            dev.spiritarts.progression.Guide.goal(caster, "expansion");
            Alerts.broadcast(caster, RESONATES, AbilityText.key("ability", p.ability().id()));
        } else if (!caster.isCreative()) {
            data.setCurrentSe(data.currentSe() - p.ability().definition().seCost());
            data.setCooldown(p.ability().id(), p.ability().definition().cooldownTicks());
        }
        SpiritEnergy.sync(caster);
        DollRules.BodyPart bp = DollRules.BodyPart.values()[part];
        DollRules.PartEffect fx = DollRules.effect(bp);
        ServerWorld cw = caster.getServerWorld();
        cw.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7f, 1.7f);
        int landed = 0;
        for (UUID id : p.targets()) {
            if (find(caster.getServer(), id) instanceof LivingEntity t) {
                hit(caster, t, fx);
                landed++;
                if (t.getWorld() != caster.getWorld() || t.distanceTo(caster) >= dev.spiritarts.progression.GuideRules.CURSE_DISTANCE) {
                    dev.spiritarts.progression.Guide.goal(caster, "long_distance_curse");
                }
            }
        }
        if (p.mass() && landed >= dev.spiritarts.progression.GuideRules.MASS_TARGETS) dev.spiritarts.progression.Guide.goal(caster, "mass_resonance");
    }

    private static void hit(ServerPlayerEntity caster, LivingEntity t, DollRules.PartEffect fx) {
        t.damage(t.getWorld().getDamageSources().indirectMagic(caster, caster), fx.damage());
        if (fx.blindTicks() > 0) t.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, fx.blindTicks()));
        if (fx.nauseaTicks() > 0) t.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, fx.nauseaTicks()));
        if (fx.disarmTicks() > 0) t.addStatusEffect(new StatusEffectInstance(ModEffects.DISARMED, fx.disarmTicks()));
        if (fx.stunTicks() > 0) t.addStatusEffect(new StatusEffectInstance(ModEffects.STUNNED, fx.stunTicks()));
        if (fx.seDrainFraction() > 0 && t instanceof ServerPlayerEntity sp) {
            SpiritData d = SpiritEnergy.get(sp);
            d.setCurrentSe(d.currentSe() - d.maxSe() * fx.seDrainFraction());
            SpiritEnergy.sync(sp);
        }
        if (t.getWorld() instanceof ServerWorld w) {
            w.spawnParticles(ParticleTypes.CRIT, t.getX(), t.getBodyY(0.6), t.getZ(), 20, 0.3, 0.5, 0.3, 0.2);
            w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, t.getX(), t.getBodyY(0.6), t.getZ(), 6, 0.3, 0.4, 0.3, 0.1);
            w.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.8f, 1.7f);
        }
    }

    /** Runs every server tick: an open doll screen ends when its window closes. */
    public static void tick(MinecraftServer server) {
        for (UUID id : List.copyOf(PENDING.keySet())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive()) { PENDING.remove(id); continue; }
            if (PENDING.get(id).pick().expired(p.getServerWorld().getTime())) cancel(p, "timeout");
        }
    }

    /** Taking a hit while choosing breaks your focus. */
    public static void onDamaged(Entity e) {
        if (e instanceof ServerPlayerEntity p && PENDING.containsKey(p.getUuid())) cancel(p, "interrupted");
    }

    public static void forget(UUID player) { PENDING.remove(player); }

    private static void cancel(ServerPlayerEntity p, String why) {
        PENDING.remove(p.getUuid());
        p.removeStatusEffect(ModEffects.STUNNED);
        if (why != null) p.sendMessage(Text.translatable("message.spiritarts.doll." + why).formatted(Formatting.GRAY), true);
    }

    private static Entity find(MinecraftServer server, UUID id) {
        PlayerEntity player = server.getPlayerManager().getPlayer(id);
        if (player != null) return player.isAlive() ? player : null;
        for (ServerWorld w : server.getWorlds()) {
            Entity e = w.getEntity(id);
            if (e instanceof LivingEntity l && l.isAlive()) return e;
        }
        return null;
    }
}
