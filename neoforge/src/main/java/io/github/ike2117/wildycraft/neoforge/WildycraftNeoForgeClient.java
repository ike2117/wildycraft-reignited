package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.client.TreasureTrailScreen;
import io.github.ike2117.wildycraft.client.RsInventoryScreen;
import io.github.ike2117.wildycraft.client.SpellBlastRenderer;
import io.github.ike2117.wildycraft.client.WildyAccessoryLayer;
import io.github.ike2117.wildycraft.client.WildyArmorModelLayer;
import io.github.ike2117.wildycraft.client.WildyClientSetup;
import io.github.ike2117.wildycraft.client.WildyKeyMappings;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
//? if >=26.1 {
import java.util.List;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.PlayerModelType;
//?} else {
/*import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
*///?}

/**
 * Client-only setup: the Magic Leaves tint and, before 26.1, the Magic Sapling's cutout layer and the leaves item tint.
 * From 26.1 the chunk layer follows the texture's transparency and the item definition carries the item tint. Also the
 * Runescape inventory screen, key binding and worn accessory layer.
 */
@Mod(value = WildycraftMod.MOD_ID, dist = Dist.CLIENT)
public final class WildycraftNeoForgeClient {
    public WildycraftNeoForgeClient(IEventBus modEventBus) {
        modEventBus.addListener(WildycraftNeoForgeClient::onEntityRenderers);
        modEventBus.addListener(WildycraftNeoForgeClient::onAddLayers);
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.TREASURE_TRAIL.get(), TreasureTrailScreen::new));
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.RS_INVENTORY.get(), RsInventoryScreen::new));
        modEventBus.addListener(WildycraftNeoForgeClient::onKeyMappings);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) ->
                io.github.ike2117.wildycraft.client.BaneTuneTooltip.append(event.getItemStack(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> WildyKeyMappings.tick(Minecraft.getInstance()));
        //? if >=26.1 {
        modEventBus.addListener(WildycraftNeoForgeClient::onBlockTints);
        //?} else {
        /*modEventBus.addListener(WildycraftNeoForgeClient::onClientSetup);
        modEventBus.addListener(WildycraftNeoForgeClient::onBlockColors);
        modEventBus.addListener(WildycraftNeoForgeClient::onItemColors);
        *///?}
    }

    private static void onEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MAGIC_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.FIRE));
        event.registerEntityRenderer(ModEntities.ICE_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.ICE));
        event.registerEntityRenderer(ModEntities.AIR_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.AIR));
        event.registerEntityRenderer(ModEntities.EARTH_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.EARTH));
        event.registerEntityRenderer(ModEntities.WEAKEN_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.WEAKEN));
        event.registerEntityRenderer(ModEntities.DEATH_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.DEATH));
        event.registerEntityRenderer(ModEntities.POLYPORE_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.POLYPORE));
        event.registerEntityRenderer(ModEntities.BLOOD_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.BLOOD));
        WildyClientSetup.registerEntityRenderers(event::registerEntityRenderer);
        WildyClientSetup.registerBlockEntityRenderers(event::registerBlockEntityRenderer);
    }

    private static void onKeyMappings(RegisterKeyMappingsEvent event) {
        //? if >=26.1 {
        event.registerCategory(WildyKeyMappings.CATEGORY);
        //?}
        event.register(WildyKeyMappings.RS_INVENTORY);
    }

    //? if >=26.1 {
    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<?> renderer = event.getPlayerRenderer(skin);
            if (renderer != null) {
                renderer.addLayer(new WildyAccessoryLayer(renderer));
                renderer.addLayer(new WildyArmorModelLayer(renderer));
            }
        }
    }

    private static void onBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.constant(MagicLeavesBlock.COLOR)), ModBlocks.MAGIC_LEAVES.get());
    }
    //?} else {
    /*private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new WildyAccessoryLayer(renderer));
                renderer.addLayer(new WildyArmorModelLayer(renderer));
            }
        }
    }

    @SuppressWarnings("deprecation")
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGIC_SAPLING.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGLE_MOB_SPAWNER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.RS_PORTAL.get(), RenderType.translucent());
            ResourceLocation pull = ResourceLocation.withDefaultNamespace("pull");
            ResourceLocation pulling = ResourceLocation.withDefaultNamespace("pulling");
            for (Supplier<? extends MagicStaffItem> staff : ModItems.pullingStaves()) {
                MagicStaffItem item = staff.get();
                ItemProperties.register(item, pull, (stack, level, entity, seed) -> {
                    if (entity == null || entity.getUseItem() != stack) {
                        return 0.0F;
                    }
                    return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
                });
                ItemProperties.register(item, pulling, (stack, level, entity, seed) ->
                        entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            }
            WildyClientSetup.registerItemProperties(ItemProperties::register);
        });
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
    *///?}
}
