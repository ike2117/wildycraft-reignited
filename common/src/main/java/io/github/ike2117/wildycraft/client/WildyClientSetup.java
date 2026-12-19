package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.entity.MagicArrowEntity;
import io.github.ike2117.wildycraft.entity.RuneArrowEntity;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.1 {
import net.minecraft.client.renderer.entity.FishingHookRenderer;
//?}
//? if <1.21.4 {
/*import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
*///?}

/** Client registrations shared by every loader for the stage 5 entities and items. Only loaded on the client. */
public final class WildyClientSetup {
    public static final String RUNE_ARROW_TEXTURE = "textures/entity/rune_arrow.png";
    public static final String MAGIC_ARROW_TEXTURE = "textures/entity/magic_arrow.png";

    private WildyClientSetup() {
    }

    /** A loader's entity renderer registration. */
    public interface RendererRegistrar {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider);
    }

    public static void registerEntityRenderers(RendererRegistrar registrar) {
        registrar.<RuneArrowEntity>register(ModEntities.RUNE_ARROW.get(),
                ctx -> new WildyArrowRenderer<>(ctx, RUNE_ARROW_TEXTURE));
        registrar.<MagicArrowEntity>register(ModEntities.MAGIC_ARROW.get(),
                ctx -> new WildyArrowRenderer<>(ctx, MAGIC_ARROW_TEXTURE));
        registrar.register(ModEntities.CHINCHOMPA_PROJECTILE.get(), ChinchompaProjectileRenderer::new);
        //? if >=26.1 {
        registrar.register(ModEntities.BAITED_FISH_HOOK.get(), FishingHookRenderer::new);
        //?} else {
        /*registrar.register(ModEntities.BAITED_FISH_HOOK.get(), BaitedFishHookRenderer::new);
        *///?}
    }

    //? if <1.21.4 {
    /*/^* A loader's item property registration. ^/
    public interface PropertyRegistrar {
        void register(Item item, ResourceLocation id, ClampedItemPropertyFunction function);
    }

    /^* The bows' {@code pull}/{@code pulling} and the Baited Fishing Rod's {@code cast} model properties. ^/
    public static void registerItemProperties(PropertyRegistrar registrar) {
        ResourceLocation pull = vanillaId("pull");
        ResourceLocation pulling = vanillaId("pulling");
        for (Item bow : new Item[] {ModItems.MAGIC_SHORT_BOW.get(), ModItems.ZARYTE_BOW.get()}) {
            registrar.register(bow, pull, (stack, level, entity, seed) -> {
                if (entity == null || entity.getUseItem() != stack) {
                    return 0.0F;
                }
                //? if >=1.20.5 {
                return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20.0F;
                //?} else {
                /^return (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
                ^///?}
            });
            registrar.register(bow, pulling, (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        }
        // Vanilla's fishing rod "cast" property.
        registrar.register(ModItems.BAITED_FISHING_ROD.get(), vanillaId("cast"), (stack, level, entity, seed) -> {
            if (entity == null) {
                return 0.0F;
            }
            boolean main = entity.getMainHandItem() == stack;
            boolean off = entity.getOffhandItem() == stack;
            if (entity.getMainHandItem().getItem() instanceof FishingRodItem) {
                off = false;
            }
            return (main || off) && entity instanceof Player player && player.fishing != null ? 1.0F : 0.0F;
        });
    }

    @SuppressWarnings("removal")
    private static ResourceLocation vanillaId(String path) {
        //? if >=1.21 {
        return ResourceLocation.withDefaultNamespace(path);
        //?} else {
        /^return new ResourceLocation(path);
        ^///?}
    }
    *///?}
}
