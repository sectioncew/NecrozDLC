package com.necrozd.client.mixin;

import com.necrozd.client.modules.movement.VelocityModule;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reduces or cancels velocity updates for the client player when Velocity is enabled.
 * Scales both horizontal and vertical components based on module settings.
 */
@Mixin(Entity.class)
public abstract class PlayerVelocityMixin {

    @Inject(method = "setVelocity(Lnet/minecraft/util/math/Vec3d;)V",
            at = @At("HEAD"), cancellable = true)
    private void necrozd$scaleVelocity(net.minecraft.util.math.Vec3d velocity, CallbackInfo ci) {
        if (!VelocityModule.velocityEnabled) return;
        Entity self = (Entity) (Object) this;
        if (!(self instanceof ClientPlayerEntity)) return;

        // Replace velocity with scaled version.
        double horizontal = VelocityModule.horizontalPercent;
        double vertical = VelocityModule.verticalPercent;

        double vx = velocity.x * horizontal;
        double vy = velocity.y * vertical;
        double vz = velocity.z * horizontal;

        // If both are essentially zero, cancel completely.
        if (Math.abs(vx) < 0.0001D && Math.abs(vy) < 0.0001D && Math.abs(vz) < 0.0001D) {
            ci.cancel();
            return;
        }

        self.setVelocityClient(vx, vy, vz);
        ci.cancel();
    }
}