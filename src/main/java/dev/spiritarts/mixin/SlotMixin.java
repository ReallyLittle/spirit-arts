package dev.spiritarts.mixin;

import dev.spiritarts.registry.ModItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Straw Doll and the hammer can't be taken out of their slot (Straw Doll's off-hand lock). */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow public abstract net.minecraft.item.ItemStack getStack();

    @Inject(method = "canTakeItems", at = @At("HEAD"), cancellable = true)
    private void spiritarts$lockDoll(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (getStack().isOf(ModItems.STRAW_DOLL) || getStack().isOf(ModItems.HAMMER)) cir.setReturnValue(false);
    }
}
