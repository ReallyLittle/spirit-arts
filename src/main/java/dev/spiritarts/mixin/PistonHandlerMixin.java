package dev.spiritarts.mixin;

import dev.spiritarts.dome.DomeProtection;
import net.minecraft.block.piston.PistonHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Pistons can't push or break a live dome's shell. */
@Mixin(PistonHandler.class)
public abstract class PistonHandlerMixin {
    @Shadow @Final private World world;
    @Shadow @Final private List<BlockPos> movedBlocks;
    @Shadow @Final private List<BlockPos> brokenBlocks;

    @Inject(method = "calculatePush", at = @At("RETURN"), cancellable = true)
    private void spiritarts$keepDomeShell(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        for (BlockPos pos : movedBlocks) if (DomeProtection.isProtected(world, pos)) { cir.setReturnValue(false); return; }
        for (BlockPos pos : brokenBlocks) if (DomeProtection.isProtected(world, pos)) { cir.setReturnValue(false); return; }
    }
}
