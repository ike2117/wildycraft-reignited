package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.block.MagicLeavesBlock;
import io.github.ike2117.wildycraft.client.SpellBlastRenderer;
import io.github.ike2117.wildycraft.client.WildyClientSetup;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only setup: the Magic Leaves tint and the Magic Sapling's cutout layer. Only loaded on the client. */
final class ForgeClientSetup {
    private ForgeClientSetup() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(ForgeClientSetup::onClientSetup);
        modEventBus.addListener(ForgeClientSetup::onBlockColors);
        modEventBus.addListener(ForgeClientSetup::onItemColors);
        modEventBus.addListener(ForgeClientSetup::onEntityRenderers);
    }

    @SuppressWarnings("removal")
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MAGIC_SAPLING.get(), RenderType.cutout());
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
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> MagicLeavesBlock.COLOR, ModBlocks.MAGIC_LEAVES.get());
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> MagicLeavesBlock.COLOR, ModItems.MAGIC_LEAVES.get());
    }
}
