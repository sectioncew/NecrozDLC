package com.necrozd.client.mixin;

import com.necrozd.client.modules.render.EspModule;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects after vanilla world rendering to draw our ESP outlines.
 * Using the "render" method's TAIL ensures all entities are already on screen.
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRenderEspMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void necrozd$renderEsp(RenderTickCounter tickCounter, boolean renderBlockOutline,
                                   Camera camera, GameRenderer gameRenderer,
                                   MatrixStack matrices, VertexConsumerProvider.Immediate immediate,
                                   CallbackInfo ci) {
        EspModule.render(matrices, immediate, camera);
    }
}