package dev.spiritarts.mixin;

import dev.spiritarts.dome.DomeManager;
import dev.spiritarts.dome.WallDamage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arrows, tridents and the like chip at a dome's wall when they hit it from outside. */
@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {
    @Inject(method = "onBlockHit", at = @At("HEAD"))
    private void spiritarts$hitDomeWall(BlockHitResult hit, CallbackInfo ci) {
        ProjectileEntity self = (ProjectileEntity) (Object) this;
        if (!(self.getWorld() instanceof ServerWorld world)) return;
        Entity attacker = self.getOwner() != null ? self.getOwner() : self;
        DomeManager.damageWall(world, hit.getBlockPos(), attacker, WallDamage.amount(true, 0f));
    }
}
