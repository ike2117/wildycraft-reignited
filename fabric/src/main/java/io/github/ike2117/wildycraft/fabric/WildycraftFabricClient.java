package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.client.SpellBlastRenderer;
import io.github.ike2117.wildycraft.client.WildyClientSetup;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.fabric.mixin.BlockEntityRenderersAccessor;
import io.github.ike2117.wildycraft.fabric.mixin.EntityRenderersAccessor;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
//? if <1.21.4 {
/*import io.github.ike2117.wildycraft.fabric.mixin.ItemPropertiesAccessor;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
*///?}

/** Client-only Fabric setup using only {@code fabric-loader} (no Fabric API). */
public final class WildycraftFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderersAccessor.wildycraft$register(ModEntities.MAGIC_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.FIRE));
        EntityRenderersAccessor.wildycraft$register(ModEntities.ICE_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.ICE));
        EntityRenderersAccessor.wildycraft$register(ModEntities.AIR_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.AIR));
        EntityRenderersAccessor.wildycraft$register(ModEntities.EARTH_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.EARTH));
        EntityRenderersAccessor.wildycraft$register(ModEntities.WEAKEN_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.WEAKEN));
        EntityRenderersAccessor.wildycraft$register(ModEntities.DEATH_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.DEATH));
        EntityRenderersAccessor.wildycraft$register(ModEntities.POLYPORE_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.POLYPORE));
        EntityRenderersAccessor.wildycraft$register(ModEntities.BLOOD_BLAST.get(), ctx -> new SpellBlastRenderer(ctx, SpellElement.BLOOD));
        WildyClientSetup.registerEntityRenderers(EntityRenderersAccessor::wildycraft$register);
        WildyClientSetup.registerBlockEntityRenderers(BlockEntityRenderersAccessor::wildycraft$register);

        //? if <1.21.4 {
        /*ResourceLocation pull = vanillaId("pull");
        ResourceLocation pulling = vanillaId("pulling");
        for (Supplier<? extends MagicStaffItem> staff : ModItems.pullingStaves()) {
            MagicStaffItem item = staff.get();
            ItemPropertiesAccessor.wildycraft$register(item, pull, (stack, level, entity, seed) -> {
                if (entity == null || entity.getUseItem() != stack) {
                    return 0.0F;
                }
                //? if >=1.20.5 {
                return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
                //?} else {
                /^return (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
                ^///?}
            });
            ItemPropertiesAccessor.wildycraft$register(item, pulling, (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        }
        WildyClientSetup.registerItemProperties(ItemPropertiesAccessor::wildycraft$register);
        *///?}
    }

    //? if <1.21.4 {
    /*private static ResourceLocation vanillaId(String path) {
        //? if >=1.21 {
        return ResourceLocation.withDefaultNamespace(path);
        //?} else {
        /^return new ResourceLocation(path);
        ^///?}
    }
    *///?}
}
