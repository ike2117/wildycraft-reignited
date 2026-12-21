package io.github.ike2117.wildycraft.forge.client;

import io.github.ike2117.wildycraft.client.WildycraftClient;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;

/** Client-only setup, called from the mod constructor on the physical client only. */
public final class WildycraftForgeClient {
    private WildycraftForgeClient() {
    }

    public static void init() {
        WildycraftClient.init();
        MinecraftForge.EVENT_BUS.addListener(WildycraftForgeClient::onRenderLevel);
    }

    /** Overhead prayer icons are drawn after entities (from 26.1 the player renderer draws them instead). */
    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        OverheadRenderer.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), event.getPartialTick());
    }
}
