package io.github.ike2117.wildycraft.forge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.WildycraftClient;
import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import io.github.ike2117.wildycraft.client.equipment.WeaponModelPack;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import io.github.ike2117.wildycraft.client.prayer.AltarAnimations;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import io.github.ike2117.wildycraft.client.world.DistantFogPass;
import io.github.ike2117.wildycraft.client.world.GielinorHaze;
import io.github.ike2117.wildycraft.client.world.GielinorSky;
import io.github.ike2117.wildycraft.client.world.LeafTint;
import io.github.ike2117.wildycraft.forge.client.compat.ConfigScreenCompat;
import io.github.ike2117.wildycraft.world.GielinorTints;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.resource.PathPackResources;
import org.joml.Matrix4f;

/** Client-only setup, called from the mod constructor on the physical client only. */
public final class WildycraftForgeClient {
    private WildycraftForgeClient() {
    }

    public static void init(IEventBus modEventBus) {
        WildycraftClient.init();
        ConfigScreenCompat.register();
        modEventBus.addListener(WildycraftForgeClient::onAddPacks);
        modEventBus.addListener(GielinorBoatRenderer::onRenderers);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(
                () -> GielinorWood.ALL.forEach(wood -> Sheets.addWoodType(wood.type()))));
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(LeafTint::block,
                GielinorBlocks.WILLOW_LEAVES.get(), GielinorBlocks.PALM_LEAVES.get()));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, index) -> GielinorTints.LEAVES,
                GielinorBlocks.WILLOW_LEAVES.get(), GielinorBlocks.PALM_LEAVES.get()));
        modEventBus.addListener((RegisterDimensionSpecialEffectsEvent event) -> event.register(GielinorSky.ID, new GielinorSky()));
        modEventBus.addListener(WildycraftForgeClient::onShaders);
        MinecraftForge.EVENT_BUS.addListener(WildycraftForgeClient::onRenderLevel);
        Matrix4f viewRotation = new Matrix4f();
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> onRenderedLevel(event, viewRotation));
        MinecraftForge.EVENT_BUS.addListener(WildycraftForgeClient::onFog);
        MinecraftForge.EVENT_BUS.addListener(WildycraftForgeClient::onFogColour);
        MinecraftForge.EVENT_BUS.addListener(WildycraftForgeClient::onClick);
        MinecraftForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> HomeTeleportClient.INSTANCE.onMovement(event.getInput()));
    }

    /** The fog of Gielinor's lands. In lava and powder snow the fog stays as it is. */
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

    /** The colour of the fog over the water, which is that of the lands around it. */
    private static void onFogColour(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        ClientLevel level = Minecraft.getInstance().level;
        if (camera.getFluidInCamera() == FogType.NONE && level != null && GielinorHaze.INSTANCE.look(level, camera.getPosition())) {
            event.setRed(event.getRed() * GielinorHaze.INSTANCE.fogRed());
            event.setGreen(event.getGreen() * GielinorHaze.INSTANCE.fogGreen());
            event.setBlue(event.getBlue() * GielinorHaze.INSTANCE.fogBlue());
        }
    }

    /** While a scythe attack is on its way, the attack key does nothing. During a home teleport no click does. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (HomeTeleportClient.INSTANCE.onClick(event.isAttack()) || event.isAttack() && ScytheClient.ignoresAttackKey()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static void onAddPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        ModList mods = ModList.get();
        IModFileInfo info = Objects.requireNonNull(mods.getModFileById(WildycraftMod.MOD_ID), "the mod's own file");
        IModFile jar = info.getFile();
        Path folder = jar.findResource("resourcepacks", WeaponModelPack.NAME);
        Pack pack = Pack.readMetaAndCreate("mod/" + WildycraftMod.id(WeaponModelPack.FOLDER), WeaponModelPack.title(), false,
                id -> new PathPackResources(id, true, folder), PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack == null) {
            WildycraftMod.LOGGER.error("The mod has no usable {} folder", WeaponModelPack.FOLDER);
            return;
        }
        event.addRepositorySource(packs -> packs.accept(pack));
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

    /**
     * At the last stage the event has no matrix for the way the camera looks, so this keeps that of the sky. It has all that a shader pack
     * of Oculus moves from the projection into it: the bobbing of the view, the tilt from a hit and nausea.
     */
    private static void onRenderedLevel(RenderLevelStageEvent event, Matrix4f viewRotation) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            viewRotation.set(event.getPoseStack().last().pose());
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            DistantFog.INSTANCE.render(Minecraft.getInstance(), event.getProjectionMatrix(), viewRotation);
        }
    }

    /** Overhead prayer icons are drawn after entities (from 26.1 the player renderer draws them instead). */
    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        OverheadRenderer.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), event.getPartialTick());
        ScytheSlashRenderer.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), event.getPartialTick());
        HomeTeleportClient.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), event.getPartialTick());
        AltarAnimations.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), event.getPartialTick());
    }
}
