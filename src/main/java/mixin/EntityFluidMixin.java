package com.necrozd.client.mixin;

import com.necrozd.client.modules.movement.NoPushModule;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.Fluid;
import net.minecraft.registry.tag.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cancels fluid-induced velocity updates for the client player when NoPush fluids is enabled.
 *
 * Note: In Yarn 1.21.4, Entity.updateMovementInFluid returns boolean, so we must use
 * CallbackInfoReturnable<Boolean> instead of CallbackInfo.
 */
@Mixin(Entity.class)
public abstract class EntityFluidMixin {

    @Inject(method = "updateMovementInFluid", at = @At("HEAD"), cancellable = true)
    private void necrozd$cancelFluidPush(TagKey<Fluid> fluid, double speed, CallbackInfoReturnable<Boolean> cir) {
        if (!NoPushModule.cancelFluidPush) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (!(self instanceof ClientPlayerEntity)) {
            return;
        }
        // Return false to indicate no movement was applied in fluid.
        cir.setReturnValue(false);
        cir.cancel();
    }
}