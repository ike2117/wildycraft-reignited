package io.github.ike2117.wildycraft.fabric.client;

import io.github.ike2117.wildycraft.client.WildycraftClient;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
*///?}
import net.fabricmc.api.ClientModInitializer;

public final class WildycraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WildycraftClient.init();
        //? if <26.1 {
        /*// From 26.1 the player renderer draws overhead icons (AvatarRendererMixin); before that, after entities.
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() != null) {
                //? if >=1.21 {
                float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
                //?} else {
                /^float partialTick = context.tickDelta();
                ^///?}
                OverheadRenderer.renderWorld(context.matrixStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                        context.camera(), partialTick);
            }
        });
        *///?}
    }
}
