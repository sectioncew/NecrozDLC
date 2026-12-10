package com.necrozd.client.mixin;

import com.necrozd.client.modules.movement.NoPushModule;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels the vanilla push-away logic when the client player is being pushed by another entity.
 * Only affects the client player; other entities keep their normal interactions.
 */
@Mixin(Entity.class)
public abstract class EntityPushMixin {

    @Inject(method = "pushAwayFrom", at = @At("HEAD"), cancellable = true)
    private void necrozd$cancelEntityPush(Entity other, CallbackInfo ci) {
        if (!NoPushModule.cancelEntityPush) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (self instanceof ClientPlayerEntity) {
            ci.cancel();
        }
    }
}