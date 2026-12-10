package com.necrozd.client.mixin;

import com.necrozd.client.gui.StartupEye;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The Mojang reload splash renders before client entrypoints run, so no Fabric API hook
 * exists for it. TAIL injection keeps vanilla logic intact; the opaque scene simply
 * covers its output, which avoids any risk to reload completion.
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void necrozd$drawStartupEye(DrawContext context, int mouseX, int mouseY,
                                        float delta, CallbackInfo info) {
        float progress = ((SplashOverlayAccessor) this).necrozd$getProgress();
        StartupEye.INSTANCE.renderSplash(context,
                context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                mouseX, mouseY, progress);
    }
}