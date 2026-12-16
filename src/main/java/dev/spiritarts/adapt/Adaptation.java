package dev.spiritarts.adapt;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.adapt.AdaptationRules.Wheel;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.energy.SpiritEnergy;
import dev.spiritarts.entity.GravityOrbEntity;
import dev.spiritarts.entity.HollowPurpleEntity;
import dev.spiritarts.entity.NailEntity;
import dev.spiritarts.entity.RedShotEntity;
import dev.spiritarts.network.WheelPayload;
import dev.spiritarts.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;

/** Mahoraga's wheel on the server: what you're exposed to, what you're immune to, and turning the wheel. */
public final class Adaptation {
    private Adaptation() {}

    public static final Identifier TECHNIQUE = SpiritArts.id("mahoragas_wheel");
    /** Server tick at which Full Manifestation ends, per player. */
    private static final Map<UUID, Integer> MANIFEST_UNTIL = new HashMap<>();
    private static final Map<UUID, Integer> SENT_TURNS = new HashMap<>();
    /** Share of damage Full Manifestation takes off, fixed when it starts. */
    private static final Map<UUID, Float> MANIFEST_SHIELD = new HashMap<>();

    public static boolean has(ServerPlayerEntity p) { return TECHNIQUE.equals(SpiritEnergy.get(p).techniqueId()); }

    private static Wheel wheel(ServerPlayerEntity p) { return SpiritEnergy.get(p).wheel(); }

    public static boolean adapted(ServerPlayerEntity p, String key) {
        return has(p) && wheel(p).notches(key) >= AdaptationRules.FULL;
    }

    public static void expose(ServerPlayerEntity p, String key) {
        if (has(p) && p.isAlive()) wheel(p).expose(key, p.getServer().getTicks());
    }

    public static String keyOf(DamageSource s) {
        Entity src = s.getSource();
        if (src instanceof RedShotEntity) return AdaptationRules.abilityKey("spiritarts:spatial/red");
        if (src instanceof HollowPurpleEntity) return AdaptationRules.abilityKey("spiritarts:spatial/hollow_purple");
        if (src instanceof GravityOrbEntity) return AdaptationRules.abilityKey("spiritarts:spatial/blue");
        if (src instanceof NailEntity) return AdaptationRules.abilityKey("spiritarts:doll/hammer_flick");
        String type = s.getTypeRegistryEntry().getKey().map(k -> k.getValue().toString()).orElse("unknown");
        boolean melee = s.isOf(DamageTypes.MOB_ATTACK) || s.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO) || s.isOf(DamageTypes.PLAYER_ATTACK);
        Entity attacker = s.getAttacker();
        String attackerType = attacker == null ? null : Registries.ENTITY_TYPE.getId(attacker.getType()).toString();
        return AdaptationRules.damageKey(type, attackerType, melee);
    }

    public static boolean manifesting(ServerPlayerEntity p) {
        Integer until = MANIFEST_UNTIL.get(p.getUuid());
        return until != null && p.getServer().getTicks() < until;
    }

    public static void startManifestation(ServerPlayerEntity p, int ticks, float shield) {
        MANIFEST_UNTIL.put(p.getUuid(), p.getServer().getTicks() + ticks);
        MANIFEST_SHIELD.put(p.getUuid(), shield);
    }

    /** CombatHooks: less damage per notch, and less during Full Manifestation. */
    public static float modifyIncoming(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayerEntity p) || !has(p)) return amount;
        Wheel w = wheel(p);
        float m = AdaptationRules.multiplier(w.notches(keyOf(source)), w.mastery());
        Float shield = MANIFEST_SHIELD.get(p.getUuid());
        if (shield != null && manifesting(p)) m *= 1f - shield;
        return amount * m;
    }

    /** ALLOW_DAMAGE: fully adapted means it can't hurt you at all. */
    public static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayerEntity p) || !has(p)) return true;
        String key = keyOf(source);
        if (wheel(p).notches(key) < AdaptationRules.FULL) return true;
        if (key.equals("fire")) p.extinguish();
        return false;
    }

    /** AFTER_DAMAGE: being hurt by something exposes you to it. */
    public static void afterDamage(LivingEntity victim, DamageSource source, float taken) {
        if (victim instanceof ServerPlayerEntity p && taken > 0f) expose(p, keyOf(source));
    }

    /** Mixin hook: harmful effects you're fully adapted to can't be applied; trying still exposes you. */
    public static boolean canHaveEffect(LivingEntity e, StatusEffectInstance inst) {
        if (!(e instanceof ServerPlayerEntity p) || !has(p)) return true;
        RegistryEntry<StatusEffect> effect = inst.getEffectType();
        if (effect.value().getCategory() != StatusEffectCategory.HARMFUL) return true;
        String key = effectKey(effect);
        if (wheel(p).notches(key) >= AdaptationRules.FULL) return false;
        expose(p, key);
        return true;
    }

    private static String effectKey(RegistryEntry<StatusEffect> e) {
        return AdaptationRules.effectKey(e.getKey().map(k -> k.getValue().toString()).orElse("unknown"));
    }

    public static void tick(MinecraftServer server) {
        int now = server.getTicks();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            Integer strengthUntil = STRENGTH_UNTIL.get(p.getUuid());
            if (strengthUntil != null && (now >= strengthUntil || !p.isAlive())) endStrength(p);
            if (!has(p) || !p.isAlive()) {
                MANIFEST_UNTIL.remove(p.getUuid());
                if (SENT_TURNS.remove(p.getUuid()) != null) sync(p, false);
                continue;
            }
            Wheel w = wheel(p);
            for (StatusEffectInstance inst : p.getStatusEffects().toArray(new StatusEffectInstance[0])) {
                RegistryEntry<StatusEffect> type = inst.getEffectType();
                if (type.value().getCategory() != StatusEffectCategory.HARMFUL) continue;
                String key = effectKey(type);
                if (w.notches(key) >= AdaptationRules.FULL) p.removeStatusEffect(type);
                else w.expose(key, now);
            }
            perks(p, w);
            Integer until = MANIFEST_UNTIL.get(p.getUuid());
            if (until != null && now >= until) { // Full Manifestation is over: the technique burns out
                MANIFEST_UNTIL.remove(p.getUuid());
                SpiritData d = SpiritEnergy.get(p);
                d.setBurnoutTicks(SpiritServerConfig.current().burnoutTicks());
                SpiritEnergy.sync(p);
            }
            int masteryBefore = w.mastery();
            if (w.tick(now, manifesting(p))) turned(p);
            if (w.mastery() > masteryBefore) mastered(p, w.mastery());
            if (now % 20 == 0 || !Integer.valueOf(w.turns()).equals(SENT_TURNS.get(p.getUuid()))) sync(p, true);
        }
    }

    private static void perks(ServerPlayerEntity p, Wheel w) {
        if (w.notches("damage:minecraft:drown") >= AdaptationRules.FULL) p.setAir(p.getMaxAir());
        if (w.notches("fire") >= AdaptationRules.FULL && p.isOnFire()) p.extinguish();
        if (w.notches("fire") >= AdaptationRules.FULL && p.isInLava()) dev.spiritarts.progression.Guide.goal(p, "lava_swimmer");
        if (w.notches("damage:minecraft:freeze") >= AdaptationRules.FULL) p.setFrozenTicks(0);
        boolean seesInDark = w.notches(effectKey(StatusEffects.DARKNESS)) >= AdaptationRules.FULL
                || w.notches(effectKey(StatusEffects.BLINDNESS)) >= AdaptationRules.FULL;
        if (seesInDark && p.age % 20 == 0 && p.getWorld().getLightLevel(p.getBlockPos().up()) < 4) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
    }

    /** Force a Turn. */
    public static boolean force(ServerPlayerEntity p) {
        Wheel w = wheel(p);
        int masteryBefore = w.mastery();
        if (!w.force(p.getServer().getTicks())) return false;
        turned(p);
        if (w.mastery() > masteryBefore) mastered(p, w.mastery());
        return true;
    }

    /** The wheel's mastery: different things ever fully adapted to. */
    public static int mastery(ServerPlayerEntity p) { return wheel(p).mastery(); }

    /** A brand-new full adaptation: the wheel itself gets better. */
    private static void mastered(ServerPlayerEntity p, int mastery) {
        dev.spiritarts.progression.Guide.hint(p, "wheel_full");
        if (mastery >= AdaptationRules.MASTERY_MAX) dev.spiritarts.progression.Guide.goal(p, "full_mastery");
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundCategory.PLAYERS, 0.6f, 0.8f);
        p.sendMessage(net.minecraft.text.Text.translatable(mastery >= AdaptationRules.MASTERY_MAX
                ? "message.spiritarts.wheel.mastered_max" : "message.spiritarts.wheel.mastered",
                mastery, AdaptationRules.MASTERY_MAX).formatted(net.minecraft.util.Formatting.GOLD), false);
    }

    private static void turned(ServerPlayerEntity p) {
        dev.spiritarts.progression.Guide.hint(p, "wheel_turn");
        dev.spiritarts.progression.Guide.goal(p, "the_wheel_turns");
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.WHEEL_TURN, SoundCategory.PLAYERS, 1.2f, 1f);
        p.getServerWorld().spawnParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + p.getHeight() + 0.6, p.getZ(), 8, 0.35, 0.35, 0.1, 0.02);
        sync(p, true);
    }

    public static void onDeath(ServerPlayerEntity p) {
        wheel(p).onDeath();
        endStrength(p);
        MANIFEST_UNTIL.remove(p.getUuid());
    }

    /** Sends the adaptation list; lockMode lets the player pick one to seal. */
    public static void sendList(ServerPlayerEntity p, boolean lockMode) {
        Wheel w = wheel(p);
        java.util.List<dev.spiritarts.network.AdaptationListPayload.Row> rows = new java.util.ArrayList<>();
        for (String k : w.recent()) rows.add(new dev.spiritarts.network.AdaptationListPayload.Row(k, w.notches(k), w.locked(k)));
        String cur = w.current() == null ? "" : w.current();
        ServerPlayNetworking.send(p, new dev.spiritarts.network.AdaptationListPayload(rows, cur, lockMode, w.mastery()));
    }

    /** From the list: open it, or lock a key with a Wheel Seal held in either hand. */
    public static void request(ServerPlayerEntity p, String lockKey) {
        if (!has(p)) {
            p.sendMessage(net.minecraft.text.Text.translatable("message.spiritarts.wheel.not_yours").formatted(net.minecraft.util.Formatting.RED), true);
            return;
        }
        if (lockKey.isEmpty()) { sendList(p, false); return; }
        net.minecraft.util.Hand hand = p.getMainHandStack().isOf(dev.spiritarts.registry.ModItems.WHEEL_SEAL) ? net.minecraft.util.Hand.MAIN_HAND
                : p.getOffHandStack().isOf(dev.spiritarts.registry.ModItems.WHEEL_SEAL) ? net.minecraft.util.Hand.OFF_HAND : null;
        if (hand == null) return;
        if (!wheel(p).lock(lockKey)) {
            p.sendMessage(net.minecraft.text.Text.translatable("message.spiritarts.wheel.not_full").formatted(net.minecraft.util.Formatting.RED), true);
            return;
        }
        if (!p.isCreative()) p.getStackInHand(hand).decrement(1);
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sound.SoundEvents.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, SoundCategory.PLAYERS, 1f, 0.8f);
        p.sendMessage(net.minecraft.text.Text.translatable("message.spiritarts.wheel.locked"), true);
        sendList(p, false);
    }

    // ---- Mahoraga's Strength ----
    private static final Map<UUID, Integer> STRENGTH_UNTIL = new HashMap<>();
    private static final Identifier REACH_ID = SpiritArts.id("mahoraga_reach");

    public static void startStrength(ServerPlayerEntity p, int ticks, float reach) {
        STRENGTH_UNTIL.put(p.getUuid(), p.getServer().getTicks() + ticks);
        for (var attr : java.util.List.of(net.minecraft.entity.attribute.EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE,
                net.minecraft.entity.attribute.EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE)) {
            var inst = p.getAttributeInstance(attr);
            if (inst == null) continue;
            inst.removeModifier(REACH_ID);
            inst.addTemporaryModifier(new net.minecraft.entity.attribute.EntityAttributeModifier(REACH_ID, reach,
                    net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void endStrength(ServerPlayerEntity p) {
        STRENGTH_UNTIL.remove(p.getUuid());
        for (var attr : java.util.List.of(net.minecraft.entity.attribute.EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE,
                net.minecraft.entity.attribute.EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE)) {
            var inst = p.getAttributeInstance(attr);
            if (inst != null) inst.removeModifier(REACH_ID);
        }
    }

    public static void forget(ServerPlayerEntity p) {
        endStrength(p);
        MANIFEST_UNTIL.remove(p.getUuid());
        SENT_TURNS.remove(p.getUuid());
    }

    private static void sync(ServerPlayerEntity p, boolean active) {
        Wheel w = wheel(p);
        boolean adapting = w.current() != null && w.notches(w.current()) < AdaptationRules.FULL;
        WheelPayload payload = new WheelPayload(p.getId(), active, w.turns(), adapting && active);
        if (active) SENT_TURNS.put(p.getUuid(), w.turns());
        ServerPlayNetworking.send(p, payload);
        for (ServerPlayerEntity other : PlayerLookup.tracking(p)) if (other != p) ServerPlayNetworking.send(other, payload);
    }
}
