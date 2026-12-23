package io.github.ike2117.wildycraft.fabric.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.WildycraftClient;
import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import io.github.ike2117.wildycraft.client.equipment.ScythePack;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.equipment.ScytheClientPlatform;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.minecraft.client.Minecraft;
*///?} else {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
//?}
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public final class WildycraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WildycraftClient.init();
        registerScythePack();
        ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> ScytheClient.ignoresAttackKey());
        //? if <26.1 {
        /*PreparableModelLoadingPlugin.register(
                (resources, executor) -> CompletableFuture.supplyAsync(() -> ScytheClientPlatform.hasHandModel(resources), executor),
                (loaded, context) -> {
                    if (loaded) {
                        context.addModels(ScytheClientPlatform.HAND);
                    }
                });
        // From 26.1 the player renderer draws overhead icons (AvatarRendererMixin); before that, after entities.
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() != null) {
                //? if >=1.21 {
                float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
                //?} else {
                /^float partialTick = context.tickDelta();
                ^///?}
                OverheadRenderer.renderWorld(context.matrixStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                        context.camera(), partialTick);
                ScytheSlashRenderer.INSTANCE.renderWorld(context.matrixStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                        context.camera(), partialTick);
            }
        });
        *///?} else {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> ScytheSlashRenderer.INSTANCE.submit(context.poseStack(),
                context.submitNodeCollector(), context.levelState().cameraRenderState));
        //?}
    }

    private static void registerScythePack() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(WildycraftMod.MOD_ID).orElseThrow();
        //? if >=26.1 {
        boolean registered = ResourceLoader.registerBuiltinPack(WildycraftMod.id(ScythePack.NAME), mod, ScythePack.title(),
                PackActivationType.NORMAL);
        //?} else {
        /*boolean registered = ResourceManagerHelper.registerBuiltinResourcePack(WildycraftMod.id(ScythePack.NAME), mod,
                ScythePack.title(), ResourcePackActivationType.NORMAL);
        *///?}
        if (!registered) {
            WildycraftMod.LOGGER.error("The mod has no {} folder", ScythePack.FOLDER);
        }
    }
}
