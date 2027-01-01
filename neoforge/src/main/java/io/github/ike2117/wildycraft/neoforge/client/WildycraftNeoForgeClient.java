package io.github.ike2117.wildycraft.neoforge.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.WildycraftClient;
import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import io.github.ike2117.wildycraft.client.equipment.WeaponModelPack;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.DistantFogPass;
import io.github.ike2117.wildycraft.client.world.LeafTint;
import io.github.ike2117.wildycraft.neoforge.client.compat.ConfigScreenCompat;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
//? if <26.1 {
/*import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import io.github.ike2117.wildycraft.client.world.ArcticWindParticle;
import io.github.ike2117.wildycraft.client.world.GielinorHaze;
import io.github.ike2117.wildycraft.client.world.GielinorSky;
import io.github.ike2117.wildycraft.client.world.MagicStarParticle;
import io.github.ike2117.wildycraft.client.world.MireParticle;
import io.github.ike2117.wildycraft.world.GielinorTints;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.io.IOException;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
*///?} else {
import io.github.ike2117.wildycraft.client.teleport.HomeRenderTypes;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
//?}
import net.minecraft.client.renderer.Sheets;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only entry point; NeoForge constructs it on the physical client only. */
@Mod(value = WildycraftMod.MOD_ID, dist = Dist.CLIENT)
public final class WildycraftNeoForgeClient {
    public WildycraftNeoForgeClient(IEventBus modEventBus, ModContainer container) {
        WildycraftClient.init();
        ConfigScreenCompat.register(container);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(
                () -> GielinorWood.ALL.forEach(wood -> Sheets.addWoodType(wood.type()))));
        //? if <26.1
        /*modEventBus.addListener(GielinorBoatRenderer::onRenderers);*/
        modEventBus.addListener((AddPackFindersEvent event) -> event.addPackFinders(WildycraftMod.id(WeaponModelPack.FOLDER),
                PackType.CLIENT_RESOURCES, WeaponModelPack.title(), PackSource.BUILT_IN, false, Pack.Position.TOP));
        //? if <26.1 {
        /*modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(LeafTint::block,
                GielinorBlocks.WILLOW_LEAVES.get(), GielinorBlocks.PALM_LEAVES.get()));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, index) -> 0xFF000000 | GielinorTints.LEAVES,
                GielinorBlocks.WILLOW_LEAVES.get(), GielinorBlocks.PALM_LEAVES.get()));
        *///?} else {
        modEventBus.addListener((RegisterColorHandlersEvent.BlockTintSources event) -> event.register(List.of(new LeafTint()),
                GielinorBlocks.WILLOW_LEAVES.get(), GielinorBlocks.PALM_LEAVES.get()));
        //?}
        //? if <26.1 {
        /*modEventBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> event.register(GielinorSky.ID, new GielinorSky()));
        modEventBus.addListener(WildycraftNeoForgeClient::onShaders);
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onRenderedLevel);
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onFog);
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onFogColour);
        modEventBus.addListener((RegisterParticleProvidersEvent event) -> {
            event.registerSpriteSet(GielinorWorld.ARCTIC_WIND.get(), ArcticWindParticle::provider);
            event.registerSpriteSet(GielinorWorld.MAGIC_STAR.get(), MagicStarParticle::provider);
            event.registerSpriteSet(GielinorWorld.MIRE_MIST.get(), MireParticle::mist);
            event.registerSpriteSet(GielinorWorld.SWAMP_BUBBLE.get(), MireParticle::bubble);
        });
        *///?} else {
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> ScytheSlashRenderer.INSTANCE.submit(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> HomeTeleportClient.INSTANCE.submit(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> AltarAnimations.INSTANCE.submit(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
        modEventBus.addListener((RegisterRenderPipelinesEvent event) -> {
            event.registerPipeline(DistantFogPass.HALF_PIPELINE);
            event.registerPipeline(DistantFogPass.PIPELINE);
            event.registerPipeline(HomeRenderTypes.OVER);
            event.registerPipeline(HomeRenderTypes.LIGHT);
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterLevel event) -> DistantFog.INSTANCE.render(
                event.getLevelRenderState().cameraRenderState, Minecraft.getInstance().getMainRenderTarget()));
        //?}
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onClick);
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> HomeTeleportClient.INSTANCE.onMovement(event.getInput()));
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (HomeTeleportClient.INSTANCE.holdsCamera()) {
                event.setDistance(HomeTeleportClient.CAMERA_DISTANCE);
            }
        });
    }

    /** While a scythe attack is on its way, the attack key does nothing. During a home teleport no click does. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (HomeTeleportClient.INSTANCE.onClick(event.isAttack()) || event.isAttack() && ScytheClient.ignoresAttackKey()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
    //? if <26.1 {

    /*    /^* The fog of Gielinor's lands. In lava and powder snow the fog stays as it is. ^/
    private static void onFog(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getType() != FogType.NONE && event.getType() != FogType.WATER || level == null) {
            return;
        }
        Vec3 eye = camera.getPosition();
        if (!GielinorHaze.INSTANCE.fog(level, eye)) {
            return;
        }
        if (event.getType() == FogType.WATER) {
            event.setFarPlaneDistance(GielinorHaze.INSTANCE.distances().waterEnd(event.getFarPlaneDistance()));
        } else {
            boolean sky = event.getMode() == FogRenderer.FogMode.FOG_SKY;
            event.setNearPlaneDistance(sky ? event.getNearPlaneDistance() : GielinorHaze.INSTANCE.distances().start(event.getNearPlaneDistance()));
            event.setFarPlaneDistance(GielinorHaze.INSTANCE.distances().end(event.getFarPlaneDistance(), sky));
        }
        // The new distances only count if it is cancelled.
        event.setCanceled(true);
    }

    /^* The colour of the fog over the water, which is that of the lands around it. ^/
    private static void onFogColour(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        ClientLevel level = Minecraft.getInstance().level;
        if (camera.getFluidInCamera() == FogType.NONE && level != null && GielinorHaze.INSTANCE.look(level, camera.getPosition())) {
            event.setRed(event.getRed() * GielinorHaze.INSTANCE.fogRed());
            event.setGreen(event.getGreen() * GielinorHaze.INSTANCE.fogGreen());
            event.setBlue(event.getBlue() * GielinorHaze.INSTANCE.fogBlue());
        }
    }

    private static void onShaders(RegisterShadersEvent event) {
        // The game closes all of its shaders before it loads them again. If one of these fails now, the old ones must not be drawn with.
        DistantFog.INSTANCE.pass().forget();
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), DistantFogPass.SHADER, DefaultVertexFormat.POSITION),
                    DistantFog.INSTANCE.pass()::use);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), DistantFogPass.HALF_SHADER, DefaultVertexFormat.POSITION),
                    DistantFog.INSTANCE.pass()::useHalf);
        } catch (IOException missing) {
            // A resource pack may have a broken one. The game goes on without this fog.
            WildycraftMod.LOGGER.error("Cannot load the shaders of the distant fog", missing);
        }
    }

    private static void onRenderedLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            DistantFog.INSTANCE.render(Minecraft.getInstance(), event.getProjectionMatrix(), event.getModelViewMatrix());
        }
    }

    /^* From 26.1 the player renderer draws overhead icons (AvatarRendererMixin); before that, after entities. ^/
    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        OverheadRenderer.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
        ScytheSlashRenderer.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
        HomeTeleportClient.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
        AltarAnimations.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
    }
    *///?}
}
