package dev.spiritarts.ability.spatial;

import dev.spiritarts.config.SpiritServerConfig;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.ability.AbilityBehavior;
import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Ability type {@code spiritarts:repulse}: an omnidirectional shockwave that blasts entities away and shatters weak blocks. */
public class RepulseBehavior implements AbilityBehavior<RepulseParams> {
    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<RepulseParams> ability) {
        RepulseParams cfg = ability.params();
        ServerWorld world = caster.getServerWorld();
        Vec3d center = caster.getPos().add(0, caster.getHeight() * 0.5, 0);

        for (LivingEntity target : Targeting.livingAround(caster, center, cfg.radius())) {
            Vec3d away = target.getPos().subtract(caster.getPos());
            double dist = Math.max(0.5, away.length());
            Vec3d dir = new Vec3d(away.x, 0, away.z).normalize();
            if (dir.lengthSquared() < 1e-4) dir = caster.getRotationVec(1f).multiply(1, 0, 1).normalize();
            double falloff = 1.0 - MathHelper.clamp(dist / cfg.radius(), 0, 0.8);
            target.setVelocity(dir.multiply(cfg.strength() * falloff).add(0, 0.55 * falloff + 0.2, 0));
            target.velocityModified = true;
            target.damage(caster.getDamageSources().indirectMagic(caster, caster), (float) cfg.damage() * (float) falloff);
        }

        // Fling incoming projectiles straight back out.
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, new Box(center, center).expand(cfg.radius()),
                p -> p.getOwner() != caster)) {
            Vec3d dir = p.getPos().subtract(center).normalize();
            p.setVelocity(dir.multiply(1.6));
            p.velocityModified = true;
        }

        if (SpiritServerConfig.current().abilitiesBreakBlocks() && caster.canModifyBlocks()) breakWeakBlocks(caster, world, cfg);

        // Expanding ring + burst.
        for (int ring = 1; ring <= 3; ring++) {
            double r = cfg.radius() * ring / 3.0;
            int points = 24 * ring;
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                world.spawnParticles(ParticleTypes.CLOUD, center.x + Math.cos(a) * r, center.y - 0.6,
                        center.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0.02);
            }
        }
        world.spawnParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 40, 0.3, 0.3, 0.3, 0.45);
        world.playSound(null, center.x, center.y, center.z, SoundEvents.ENTITY_WARDEN_SONIC_BOOM,
                SoundCategory.PLAYERS, 1.0f, 1.4f);
        return true;
    }

    private static void breakWeakBlocks(ServerPlayerEntity caster, ServerWorld world, RepulseParams cfg) {
        BlockPos origin = caster.getBlockPos();
        int broken = 0;
        int r2 = cfg.blockRadius() * cfg.blockRadius();
        for (BlockPos pos : BlockPos.iterateOutwards(origin, cfg.blockRadius(), cfg.blockRadius(), cfg.blockRadius())) {
            if (broken >= cfg.maxBlocks()) break;
            if (pos.getSquaredDistance(origin) > r2) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            float hardness = state.getHardness(world, pos);
            if (hardness < 0f || hardness > cfg.maxBreakHardness()) continue;
            if (!world.canPlayerModifyAt(caster, pos)) continue;
            if (world.breakBlock(pos, true, caster)) broken++;
        }
    }
}
