package com.inf1nlty.carpet.mixin;

import com.inf1nlty.carpet.util.FakePlayerController;
import net.minecraft.Damage;
import net.minecraft.EntityDamageResult;
import net.minecraft.EntityPlayer;
import net.minecraft.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPlayer.class)
public abstract class EntityPlayerInvincibleMixin {

    @Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
    private void carpet$cancelDamageIfFakeInvincible(Damage damage, CallbackInfoReturnable<EntityDamageResult> cir) {
        EntityPlayer self = (EntityPlayer) (Object) this;
        if (!(self instanceof ServerPlayer)) return;
        if (FakePlayerController.isInvincible(self.getCommandSenderName())) {
            cir.setReturnValue(null);
        }
    }
}
