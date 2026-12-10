package com.necrozd.client.modules.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

/**
 * Registers the ESP render callback with Fabric's WorldRenderEvents.
 */
public final class EspRenderer {

    private EspRenderer() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register((WorldRenderContext ctx) -> {
            if (ctx.matrixStack() == null || ctx.consumers() == null || ctx.camera() == null) {
                return;
            }
            EspModule.render(ctx.matrixStack(), ctx.consumers(), ctx.camera());
        });
    }
}