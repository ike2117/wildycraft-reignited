package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.client.TreasureTrailScreen;
import io.github.ike2117.wildycraft.client.RsInventoryScreen;
import io.github.ike2117.wildycraft.client.SpellBlastRenderer;
import io.github.ike2117.wildycraft.client.WildyAccessoryLayer;
import io.github.ike2117.wildycraft.client.WildyArmorModelLayer;
import io.github.ike2117.wildycraft.client.WildyClientSetup;
import io.github.ike2117.wildycraft.client.WildyKeyMappings;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModMenus;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only setup: the Magic Leaves tint, the Magic Sapling's cutout layer, entity renderers, and the Runescape
 * inventory screen, key binding and worn accessory layer. Only loaded on the client.
 */
final class ForgeClientSetup {
    private ForgeClientSetup() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(ForgeClientSetup::onClientSetup);
        modEventBus.addListener(ForgeClientSetup::onBlockColors);
        modEventBus.addListener(ForgeClientSetup::onItemColors);
        modEventBus.addListener(ForgeClientSetup::onEntityRenderers);
        modEventBus.addListener(ForgeClientSetup::onAddLayers);
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> event.register(WildyKeyMappings.RS_INVENTORY));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent event) ->
                io.github.ike2117.wildycraft.client.BaneTuneTooltip.append(event.getItemStack(), event.getToolTip()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                WildyKeyMappings.tick(Minecraft.getInstance());
            }
        });
    }

    @SuppressWarnings("removal")
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGIC_SAPLING.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGLE_MOB_SPAWNER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.RS_PORTAL.get(), RenderType.translucent());
            MenuScreens.register(ModMenus.TREASURE_TRAIL.get(), TreasureTrailScreen::new);
            MenuScreens.register(ModMenus.RS_INVENTORY.get(), RsInventoryScreen::new);
            ResourceLocation pull = new ResourceLocation("pull");
            ResourceLocation pulling = new ResourceLocation("pulling");
            for (Supplier<? extends MagicStaffItem> staff : ModItems.pullingStaves()) {
                MagicStaffItem item = staff.get();
                ItemProperties.register(item, pull, (stack, level, entity, seed) -> {
                    if (entity == null || entity.getUseItem() != stack) {
                        return 0.0F;
                    }
                    return (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
                });
                ItemProperties.register(item, pulling, (stack, level, entity, seed) ->
                        entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            }
            WildyClientSetup.registerItemProperties(ItemProperties::register);
        });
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

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new WildyAccessoryLayer(renderer));
                renderer.addLayer(new WildyArmorModelLayer(renderer));
            }
        }
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
}
