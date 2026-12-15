package dev.spiritarts.technique.spatial;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.SpiritConfig;
import dev.spiritarts.combat.Targeting;
import dev.spiritarts.energy.SpiritData;
import dev.spiritarts.technique.Ability;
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

/** Ability 1: an omnidirectional shockwave that blasts entities away and shatters weak blocks. */
public class RepulseAbility extends Ability {
    public static final double RADIUS = 7.0;
    public static final float DAMAGE = 5.0f;
    public static final double STRENGTH = 2.2;
    public static final int BLOCK_RADIUS = 4;
    /** Glass (0.3), leaves (0.2), plants/torches (0) break; dirt/sand (0.5) and up do not. */
    public static final float MAX_BREAK_HARDNESS = 0.35f;
    public static final int MAX_BLOCKS = 48;

    public RepulseAbility() {
        super(SpiritArts.id("spatial/repulse"), 120f, 20 * 8);
    }

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data) {
        ServerWorld world = caster.getServerWorld();
        Vec3d center = caster.getPos().add(0, caster.getHeight() * 0.5, 0);

        for (LivingEntity target : Targeting.livingAround(caster, center, RADIUS)) {
            Vec3d away = target.getPos().subtract(caster.getPos());
            double dist = Math.max(0.5, away.length());
            Vec3d dir = new Vec3d(away.x, 0, away.z).normalize();
            if (dir.lengthSquared() < 1e-4) dir = caster.getRotationVec(1f).multiply(1, 0, 1).normalize();
            double falloff = 1.0 - MathHelper.clamp(dist / RADIUS, 0, 0.8);
            target.setVelocity(dir.multiply(STRENGTH * falloff).add(0, 0.55 * falloff + 0.2, 0));
            target.velocityModified = true;
            target.damage(caster.getDamageSources().indirectMagic(caster, caster), DAMAGE * (float) falloff);
        }

        // Fling incoming projectiles straight back out.
        for (ProjectileEntity p : world.getEntitiesByClass(ProjectileEntity.class, new Box(center, center).expand(RADIUS),
                p -> p.getOwner() != caster)) {
            Vec3d dir = p.getPos().subtract(center).normalize();
            p.setVelocity(dir.multiply(1.6));
            p.velocityModified = true;
        }

        if (SpiritConfig.ABILITIES_BREAK_BLOCKS && caster.canModifyBlocks()) breakWeakBlocks(caster, world);

        // Expanding ring + burst.
        for (int ring = 1; ring <= 3; ring++) {
            double r = RADIUS * ring / 3.0;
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

    private static void breakWeakBlocks(ServerPlayerEntity caster, ServerWorld world) {
        BlockPos origin = caster.getBlockPos();
        int broken = 0;
        int r2 = BLOCK_RADIUS * BLOCK_RADIUS;
        for (BlockPos pos : BlockPos.iterateOutwards(origin, BLOCK_RADIUS, BLOCK_RADIUS, BLOCK_RADIUS)) {
            if (broken >= MAX_BLOCKS) break;
            if (pos.getSquaredDistance(origin) > r2) continue;
            BlockState state = world.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            float hardness = state.getHardness(world, pos);
            if (hardness < 0f || hardness > MAX_BREAK_HARDNESS) continue;
            if (!world.canPlayerModifyAt(caster, pos)) continue;
            if (world.breakBlock(pos, true, caster)) broken++;
        }
    }
}
