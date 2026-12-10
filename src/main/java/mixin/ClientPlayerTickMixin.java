package com.necrozd.client.mixin;

import com.necrozd.client.modules.movement.AirStuckModule;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels the vanilla movement tick for the client player when Air Stuck is enabled.
 * Only affects the client player entity itself.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerTickMixin {

    @Inject(method = "tickMovement", at = @At("HEAD"), cancellable = true)
    private void necrozd$cancelMovement(CallbackInfo ci) {
        if (AirStuckModule.freezeMovement) {
            ci.cancel();
        }
    }
}