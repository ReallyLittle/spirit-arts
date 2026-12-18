package dev.spiritarts.ability.wheel;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.adapt.Adaptation;
import dev.spiritarts.adapt.AdaptationRules;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.dome.DomeCost;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Mahoraga's Wheel: Force a Turn, Mahoraga's Strength, Sword of Extermination, Full Manifestation. */
public final class WheelAbilities {
    private WheelAbilities() {}

    public static final AbilityType<WheelParams.ForceTurn> FORCE_TURN = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("force_turn"), WheelParams.ForceTurn.CODEC, (caster, data, a) -> {
                if (Adaptation.force(caster)) return true;
                caster.sendMessage(Text.translatable("message.spiritarts.wheel.nothing_to_adapt").formatted(Formatting.GRAY), true);
                return false;
            }, WheelParams.ForceTurn::placeholders));

    public static final AbilityType<WheelParams.Strength> STRENGTH = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("mahoraga_strength"), WheelParams.Strength.CODEC, (caster, data, a) -> {
                WheelParams.Strength p = a.params();
                int m = Adaptation.mastery(caster);
                float g = AdaptationRules.growth(m);
                int ticks = Math.round(AdaptationRules.scaled(p.durationTicks(), 1f / 3, m));
                int haste = 1 + Math.round((p.haste() - 1) * g), strength = 1 + Math.round((p.strength() - 1) * g);
                caster.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, ticks, haste - 1, false, true, true));
                caster.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, ticks, strength - 1, false, true, true));
                Adaptation.startStrength(caster, ticks, p.reach() * g);
                caster.getServerWorld().playSound(null, caster.getBlockPos(), ModSounds.WHEEL_TURN, SoundCategory.PLAYERS, 1f, 0.7f);
                return true;
            }, WheelParams.Strength::placeholders));

    public static final AbilityType<WheelParams.Sword> SWORD = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("sword_of_extermination"), WheelParams.Sword.CODEC, (caster, data, a) -> {
                slash(caster, a.params());
                return true;
            }, WheelParams.Sword::placeholders));

    public static final AbilityType<WheelParams.Manifestation> MANIFESTATION = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("full_manifestation"), WheelParams.Manifestation.CODEC, (caster, data, a) -> {
                WheelParams.Manifestation p = a.params();
                if (!caster.isCreative()) {
                    DomeCost.Cost cost = DomeCost.of(data.currentSe(), data.maxSe(), p.seCostFraction(), p.backlashPctPerHp());
                    data.setCurrentSe(cost.seAfter());
                    if (cost.healthLoss() > 0) caster.damage(caster.getServerWorld().getDamageSources().magic(), cost.healthLoss());
                }
                int m = Adaptation.mastery(caster);
                dev.spiritarts.progression.Guide.goal(caster, "expansion");
                Adaptation.startManifestation(caster, Math.round(AdaptationRules.scaled(p.durationTicks(), 1f / 3, m)),
                        AdaptationRules.scaled(1f - p.damageTaken(), 0.25f, m));
                ServerWorld w = caster.getServerWorld();
                w.playSound(null, caster.getBlockPos(), ModSounds.MANIFEST, SoundCategory.PLAYERS, 1.5f, 1f);
                w.spawnParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + caster.getHeight() + 0.6, caster.getZ(), 40, 0.6, 0.6, 0.6, 0.08);
                return true;
            }, WheelParams.Manifestation::placeholders));

    private static boolean inArc(Vec3d look, Vec3d from, Vec3d to, float range, double cosHalf) {
        Vec3d d = new Vec3d(to.x - from.x, 0, to.z - from.z);
        double len = d.length();
        if (len > range) return false;
        if (len < 0.8) return true;
        return d.multiply(1 / len).dotProduct(look) >= cosHalf;
    }

    static void slash(ServerPlayerEntity caster, WheelParams.Sword p) {
        ServerWorld w = caster.getServerWorld();
        int mastery = Adaptation.mastery(caster);
        float damage = AdaptationRules.scaled(p.damage(), 0.25f, mastery);
        int maxBlocks = Math.round(AdaptationRules.scaled(p.maxBlocks(), 0.1f, mastery));
        Vec3d eye = caster.getPos();
        Vec3d look = caster.getRotationVector().multiply(1, 0, 1);
        look = look.lengthSquared() < 1e-6 ? new Vec3d(0, 0, 1) : look.normalize();
        double cosHalf = Math.cos(Math.toRadians(p.arcDegrees() / 2));
        w.playSound(null, caster.getBlockPos(), ModSounds.SWORD_SLASH, SoundCategory.PLAYERS, 1.2f, 1f);
        for (int i = -4; i <= 4; i++) { // a sweep of light along the arc
            double ang = Math.toRadians(p.arcDegrees() / 2 * i / 4.0);
            Vec3d dir = new Vec3d(look.x * Math.cos(ang) - look.z * Math.sin(ang), 0, look.x * Math.sin(ang) + look.z * Math.cos(ang));
            Vec3d at = eye.add(dir.multiply(p.range() * 0.7)).add(0, 1.1, 0);
            w.spawnParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        Box box = caster.getBoundingBox().expand(p.range(), 1.5, p.range());
        for (Entity e : w.getOtherEntities(caster, box, e -> Targeting.isValidTarget(caster, e))) {
            if (!(e instanceof LivingEntity le) || !inArc(look, eye, e.getPos(), p.range() + e.getWidth() / 2, cosHalf)) continue;
            float dmg = le.getType().isIn(EntityTypeTags.UNDEAD) ? damage * p.undeadMultiplier() : damage;
            le.damage(w.getDamageSources().playerAttack(caster), dmg);
        }
        if (!SpiritServerConfig.current().abilitiesBreakBlocks() || !caster.canModifyBlocks()) return;
        int r = (int) Math.ceil(p.range()), broken = 0;
        BlockPos base = caster.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(base.add(-r, 0, -r), base.add(r, 3, r))) {
            if (broken >= maxBlocks) break;
            if (!inArc(look, eye, Vec3d.ofBottomCenter(pos), p.range(), cosHalf)) continue;
            BlockState s = w.getBlockState(pos);
            if (s.isAir() || !cuttable(s) || !w.canPlayerModifyAt(caster, pos)) continue;   // spawn protection, world border
            if (w.breakBlock(pos.toImmutable(), true, caster)) broken++;
        }
    }

    /** What the blade clears: trees, leaves and plants. */
    static boolean cuttable(BlockState s) {
        return s.isIn(BlockTags.LOGS) || s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.FLOWERS) || s.isIn(BlockTags.SAPLINGS)
                || s.isIn(BlockTags.REPLACEABLE_BY_TREES) || s.isIn(BlockTags.CROPS) || s.isIn(BlockTags.BAMBOO_BLOCKS)
                || s.isIn(BlockTags.CAVE_VINES);
    }

    public static void init() {}
}
