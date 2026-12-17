package dev.spiritarts.ability.vessel;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.ability.soul.SoulAbilities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Yuji's abilities. */
public final class VesselAbilities {
    private VesselAbilities() {}

    private record Echo(ServerPlayerEntity caster, LivingEntity target, float damage, int at) {}

    private static final List<Echo> ECHOES = new ArrayList<>();

    /** A punch that lands twice: the hit now, and a second impact of cursed energy a moment later. */
    public static final AbilityType<DivergentFistParams> DIVERGENT_FIST = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("divergent_fist"), DivergentFistParams.CODEC, (caster, data, a) -> {
                DivergentFistParams p = a.params();
                LivingEntity t = SoulAbilities.touched(caster, p.range());
                if (t == null) return false;
                ServerWorld w = caster.getServerWorld();
                caster.swingHand(Hand.MAIN_HAND, true);
                t.damage(w.getDamageSources().playerAttack(caster), p.damage());
                w.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 1f, 1f);
                ECHOES.add(new Echo(caster, t, p.damage() * p.echoFraction(), caster.getServer().getTicks() + p.echoDelayTicks()));
                return true;
            }, DivergentFistParams::placeholders));

    /** A power Sukuna hasn't given you yet: the finger requirement on the ability is what refuses it. */
    public static final AbilityType<net.minecraft.util.Unit> SEALED = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("sealed"), com.mojang.serialization.MapCodec.unit(net.minecraft.util.Unit.INSTANCE),
            (caster, data, a) -> false, p -> java.util.Map.of()));

    /** Dismantle: an invisible slash flying straight out, cutting everything in its line. Sneak: Cleave, a close cut. */
    public static final AbilityType<SliceParams> DISMANTLE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("dismantle"), SliceParams.CODEC, (caster, data, a) -> {
                SliceParams p = a.params();
                if (caster.isSneaking()) return cleave(caster, p);
                dismantle(caster, p);
                return true;
            }, SliceParams::placeholders));

    private record Charge(FlameArrowParams p, int at) {}
    private static final java.util.Map<java.util.UUID, Charge> CHARGING = new java.util.HashMap<>();
    private static final Identifier CHARGE_SLOW = SpiritArts.id("flame_arrow_charge");

    /** Flame Arrow: draw fire into an arrow for a moment, then loose it; it explodes in flame on what it hits. */
    public static final AbilityType<FlameArrowParams> FLAME_ARROW = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("flame_arrow"), FlameArrowParams.CODEC, (caster, data, a) -> {
                if (CHARGING.containsKey(caster.getUuid())) return false;
                CHARGING.put(caster.getUuid(), new Charge(a.params(), caster.getServer().getTicks() + a.params().chargeTicks()));
                var speed = caster.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speed != null && !speed.hasModifier(CHARGE_SLOW)) speed.addTemporaryModifier(new net.minecraft.entity.attribute.EntityAttributeModifier(
                        CHARGE_SLOW, -0.5, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                caster.getServerWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 1f, 0.5f);
                return true;
            }, FlameArrowParams::placeholders));

    private static void dismantle(ServerPlayerEntity caster, SliceParams p) {
        ServerWorld w = caster.getServerWorld();
        Vec3d eye = caster.getEyePos(), look = caster.getRotationVec(1f);
        boolean breaks = dev.spiritarts.config.SpiritServerConfig.current().abilitiesBreakBlocks() && caster.canModifyBlocks();
        java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
        int sliced = 0;
        Vec3d end = eye.add(look.multiply(p.range()));
        for (double d = 1; d <= p.range(); d += 0.5) {
            Vec3d at = eye.add(look.multiply(d));
            net.minecraft.util.math.BlockPos pos = net.minecraft.util.math.BlockPos.ofFloored(at);
            var state = w.getBlockState(pos);
            if (!state.getCollisionShape(w, pos).isEmpty()) {
                if (!breaks || sliced >= p.maxBlocks() || !VesselRules.slices(state.getHardness(w, pos), p.maxHardness())
                        || w.getBlockEntity(pos) != null || !w.canPlayerModifyAt(caster, pos)) { end = at; break; }
                w.breakBlock(pos, false, caster);
                sliced++;
            }
            for (LivingEntity e : w.getEntitiesByClass(LivingEntity.class, new net.minecraft.util.math.Box(at, at).expand(0.6),
                    e -> e != caster && dev.spiritarts.combat.Targeting.isValidTarget(caster, e))) {
                if (hit.add(e)) {
                    e.damage(w.getDamageSources().indirectMagic(caster, caster), p.damage());
                    Vec3d c = e.getBoundingBox().getCenter();
                    w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 6, 0.3, 0.4, 0.3, 0.1);
                }
            }
        }
        // an invisible slash: you only see the cut it leaves
        for (double d = 1.5; d < eye.distanceTo(end); d += 1.5) {
            Vec3d at = eye.add(look.multiply(d));
            w.spawnParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        caster.swingHand(Hand.MAIN_HAND, true);
        w.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.2f, 1.6f);
        w.playSound(null, end.x, end.y, end.z, SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1f, 1.8f);
    }

    private static boolean cleave(ServerPlayerEntity caster, SliceParams p) {
        if (Fingers.get(caster) < p.cleaveFingers()) {
            caster.sendMessage(net.minecraft.text.Text.translatable("message.spiritarts.vessel.locked_cleave", p.cleaveFingers())
                    .formatted(net.minecraft.util.Formatting.DARK_RED), true);
            return false;
        }
        LivingEntity t = SoulAbilities.touched(caster, p.cleaveRange());
        if (t == null) return false;
        ServerWorld w = caster.getServerWorld();
        float dmg = VesselRules.cleaveDamage(t.getMaxHealth(), p.cleaveBase(), p.cleaveFraction(), p.cleaveCap());
        t.damage(w.getDamageSources().indirectMagic(caster, caster), dmg);
        Vec3d c = t.getBoundingBox().getCenter();
        for (int i = 0; i < 5; i++) w.spawnParticles(ParticleTypes.SWEEP_ATTACK, c.x + (i - 2) * 0.15, c.y + (i - 2) * 0.25, c.z, 1, 0, 0, 0, 0);
        w.spawnParticles(ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 14, 0.3, 0.5, 0.3, 0.2);
        caster.swingHand(Hand.MAIN_HAND, true);
        w.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.2f, 0.7f);
        w.playSound(null, c.x, c.y, c.z, SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 1.2f, 0.6f);
        return true;
    }

    private static void tickCharges(net.minecraft.server.MinecraftServer server) {
        for (Iterator<java.util.Map.Entry<java.util.UUID, Charge>> it = CHARGING.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(en.getKey());
            if (p == null || !p.isAlive()) { it.remove(); continue; }
            Vec3d look = p.getRotationVec(1f);
            Vec3d hand = p.getEyePos().add(look.multiply(1.1)).add(0, -0.35, 0);
            ServerWorld w = p.getServerWorld();
            w.spawnParticles(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 6, 0.25, 0.25, 0.25, 0.02);
            if (server.getTicks() < en.getValue().at()) continue;
            it.remove();
            var speed = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(CHARGE_SLOW);
            dev.spiritarts.entity.FlameArrowEntity.fire(p, hand, look, en.getValue().p());
            w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.5f, 0.6f);
        }
    }

    /** Sukuna's reverse cursed technique, from 4 fingers: a pulse of healing each second while hurt, paid in energy. */
    private static final float HEAL_PER_PULSE = 1f, SE_PER_PULSE = 8f;

    private static void tickHealing(net.minecraft.server.MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!Fingers.isVessel(p) || !p.isAlive()) continue;
            var data = dev.spiritarts.energy.SpiritEnergy.get(p);
            if (!VesselRules.heals(Fingers.get(p), p.getHealth(), p.getMaxHealth(), data.currentSe(), SE_PER_PULSE)) continue;
            p.heal(HEAL_PER_PULSE);
            if (!p.isCreative()) data.setCurrentSe(data.currentSe() - SE_PER_PULSE);
            p.getServerWorld().spawnParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 2, 0.3, 0.5, 0.3, 0);
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(VesselAbilities::tickCharges);
        ServerTickEvents.END_SERVER_TICK.register(VesselAbilities::tickHealing);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Iterator<Echo> it = ECHOES.iterator(); it.hasNext(); ) {
                Echo e = it.next();
                if (server.getTicks() < e.at()) continue;
                it.remove();
                LivingEntity t = e.target();
                if (!t.isAlive() || e.caster().isRemoved()) continue;
                ServerWorld w = (ServerWorld) t.getWorld();
                t.timeUntilRegen = 0; // the second impact isn't swallowed by the first hit's invulnerability
                t.damage(w.getDamageSources().indirectMagic(e.caster(), e.caster()), e.damage());
                Vec3d push = t.getPos().subtract(e.caster().getPos()).multiply(1, 0, 1);
                if (push.lengthSquared() > 1e-4) {
                    push = push.normalize().multiply(0.9);
                    t.addVelocity(push.x, 0.25, push.z);
                    t.velocityModified = true;
                }
                Vec3d c = t.getBoundingBox().getCenter();
                w.spawnParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 25, 0.4, 0.5, 0.4, 0.4);
                w.spawnParticles(ParticleTypes.SONIC_BOOM, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                w.playSound(null, c.x, c.y, c.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.5f, 1.8f);
            }
        });
    }
}
