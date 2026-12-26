package io.github.ike2117.wildycraft.neoforge.client;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.WildycraftClient;
import io.github.ike2117.wildycraft.client.equipment.ScytheClient;
import io.github.ike2117.wildycraft.client.equipment.WeaponModelPack;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
import io.github.ike2117.wildycraft.client.world.LeafTint;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.prayer.OverheadRenderer;
import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
*///?} else {
import java.util.List;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
//?}
import net.minecraft.client.renderer.Sheets;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only entry point; NeoForge constructs it on the physical client only. */
@Mod(value = WildycraftMod.MOD_ID, dist = Dist.CLIENT)
public final class WildycraftNeoForgeClient {
    public WildycraftNeoForgeClient(IEventBus modEventBus) {
        WildycraftClient.init();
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
        /*NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onRenderLevel);
        *///?} else {
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> ScytheSlashRenderer.INSTANCE.submit(
                event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState));
        //?}
        NeoForge.EVENT_BUS.addListener(WildycraftNeoForgeClient::onClick);
    }

    /** While a scythe attack is on its way, the attack key does nothing. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && ScytheClient.ignoresAttackKey()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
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
        ScytheSlashRenderer.INSTANCE.renderWorld(event.getPoseStack(), Minecraft.getInstance().renderBuffers().bufferSource(),
                event.getCamera(), partialTick);
    }
    *///?}
}
