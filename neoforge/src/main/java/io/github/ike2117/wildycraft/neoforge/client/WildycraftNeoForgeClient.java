package io.github.ike2117.wildycraft.neoforge.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.WildycraftClient;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
*///?}
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Client-only entry point; NeoForge constructs it on the physical client only. */
@Mod(value = WildycraftMod.MOD_ID, dist = Dist.CLIENT)
public final class WildycraftNeoForgeClient {
    public WildycraftNeoForgeClient() {
        WildycraftClient.init();
        //? if <26.1 {
        /*NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onRenderLevel);
        *///?}
    }
    //? if <26.1 {

    /*/^* From 26.1 the player renderer draws overhead icons (AvatarRendererMixin); before that, after entities. ^/
    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        OverheadRenderer.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
    }
    *///?}
}
