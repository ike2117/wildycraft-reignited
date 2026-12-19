package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.block.BoxTrapBlockEntity;
import io.github.ike2117.wildycraft.block.BrazierBlockEntity;
import io.github.ike2117.wildycraft.block.TrophyBlock;
import io.github.ike2117.wildycraft.block.TrophyBlockEntity;
import io.github.ike2117.wildycraft.client.block.EncounterBlockModels;
import io.github.ike2117.wildycraft.client.block.EncounterBlockRenderer;
import io.github.ike2117.wildycraft.client.mob.*;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import io.github.ike2117.wildycraft.entity.MagicArrowEntity;
import io.github.ike2117.wildycraft.entity.RuneArrowEntity;
import io.github.ike2117.wildycraft.registry.ModEntities;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if >=26.1 {
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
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
        io.github.ike2117.wildycraft.item.MonsterExamineBookItem.openScreen = stack ->
                net.minecraft.client.Minecraft.getInstance().setScreen(new MonsterExamineScreen(stack));
        registrar.register(ModEntities.IMP.get(), ctx -> new WildyMobRenderer<>(ctx, new ImpMobModel(),
                mob -> "textures/entity/mob/imp.png", 0.25F));
        registrar.register(ModEntities.IMP_HUNTER.get(), ctx -> new WildyMobRenderer<>(ctx, new ImpHunterMobModel(),
                mob -> "textures/entity/mob/imp_hunter.png", 0.3F));
        registrar.register(ModEntities.TOP_HAT_CREEPER.get(), ctx -> new WildyMobRenderer<>(ctx, new TopHatCreeperMobModel(),
                mob -> "textures/entity/mob/top_hat_creeper.png", 0.3F, 1F, (mob, anim) -> {
                    float fuse = Math.min(1F, mob.getSwelling(0));
                    anim.scale = (1F + (float) Math.sin(fuse * 100) * fuse * 0.01F)
                            * (1F + fuse * fuse * fuse * fuse * 0.4F);
                }, false));
        registrar.register(ModEntities.WHITE_KNIGHT.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/white_knight.png", 0.3F));
        registrar.register(ModEntities.GREEN_DRAGON.get(), ctx -> new WildyMobRenderer<>(ctx, new RSDragonMobModel(),
                mob -> "textures/entity/mob/green_dragon.png", 0.65F));
        registrar.register(ModEntities.TURTLE.get(), ctx -> new WildyMobRenderer<>(ctx, new TurtleMobModel(),
                mob -> "textures/entity/mob/turtle.png", 0.45F));
        registrar.register(ModEntities.UNICORN.get(), ctx -> new WildyMobRenderer<>(ctx, new UnicornMobModel(),
                mob -> "textures/entity/mob/unicorn.png", 0.45F));
        registrar.register(ModEntities.CHINCHOMPA.get(), ctx -> new WildyMobRenderer<>(ctx, new ChinchompaMobModel(),
                mob -> "textures/entity/mob/chinchompa.png", 0.15F));
        registrar.register(ModEntities.SCORPION.get(), ctx -> new WildyMobRenderer<>(ctx, new ScorpionMobModel(),
                mob -> "textures/entity/mob/scorpion.png", 0.65F));
        registrar.register(ModEntities.UGTHANKI_CAMEL.get(), ctx -> new WildyMobRenderer<>(ctx, new CamelMobModel(),
                mob -> "textures/entity/mob/ugthanki_camel.png", 0.45F));
        registrar.register(ModEntities.RS_MUMMY.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/rs_mummy.png", 0.3F));
        registrar.register(ModEntities.SCARAB_SWARM.get(), ctx -> new WildyMobRenderer<>(ctx, new ScarabSwarmMobModel(),
                mob -> "textures/entity/mob/scarab_swarm.png", 0.4F));
        registrar.register(ModEntities.DESERT_WOLF.get(), ctx -> new WildyMobRenderer<>(ctx, new DesertWolfMobModel(),
                mob -> "textures/entity/mob/desert_wolf.png", 0.5F));
        registrar.register(ModEntities.DESERT_LIZARD.get(), ctx -> new WildyMobRenderer<>(ctx, new DesertLizardMobModel(),
                mob -> "textures/entity/mob/desert_lizard.png", 0.5F, 1F, (mob, anim) -> anim.scale = mob.renderScale(), false));
        registrar.register(ModEntities.RS_GHOUL.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/rs_ghoul.png", 0.3F));
        registrar.register(ModEntities.WEREWOLF.get(), ctx -> new WildyMobRenderer<>(ctx, new WerewolfMobModel(),
                mob -> "textures/entity/mob/werewolf.png", 0.3F, 1F, (mob, anim) -> anim.flagA = mob.isTransformed(), false));
        registrar.register(ModEntities.LESSER_DEMON.get(), ctx -> new WildyMobRenderer<>(ctx, new LesserDemonMobModel(),
                mob -> "textures/entity/mob/lesser_demon.png", 0.5F));
        registrar.register(ModEntities.GREATER_DEMON.get(), ctx -> new WildyMobRenderer<>(ctx, new GreaterDemonMobModel(),
                mob -> "textures/entity/mob/greater_demon.png", 0.5F));
        registrar.register(ModEntities.BLACK_DEMON.get(), ctx -> new WildyMobRenderer<>(ctx, new GreaterDemonMobModel(),
                mob -> "textures/entity/mob/black_demon.png", 0.5F, 1.2F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.HELLHOUND.get(), ctx -> new WildyMobRenderer<>(ctx, new HellhoundMobModel(),
                mob -> "textures/entity/mob/hellhound.png", 0.5F));
        registrar.register(ModEntities.RS_GHAST.get(), ctx -> new WildyMobRenderer<>(ctx, new RSDragonMobModel(),
                mob -> "textures/entity/mob/rs_ghast.png", 0.65F));
        registrar.register(ModEntities.BLACK_KNIGHT.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/black_knight.png", 0.3F));
        registrar.register(ModEntities.DARK_ARCHER.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/dark_archer.png", 0.3F));
        registrar.register(ModEntities.PLAYER_KILLER.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/player_killer_" + mob.variant() + ".png", 0.3F));
        registrar.register(ModEntities.DARK_MAGE.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/dark_mage.png", 0.3F));
        registrar.register(ModEntities.MAXED_PLAYER.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/maxed_player.png", 0.3F));
        registrar.register(ModEntities.ROGUE_ARCHER.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/rogue_archer.png", 0.3F));
        registrar.register(ModEntities.ABYSSAL_DEMON.get(), ctx -> new WildyMobRenderer<>(ctx, new AbyssalDemonMobModel(),
                mob -> "textures/entity/mob/abyssal_demon.png", 0.3F));
        registrar.register(ModEntities.TORMENTED_DEMON.get(), ctx -> new WildyMobRenderer<>(ctx, new TormentedDemonMobModel(),
                mob -> "textures/entity/mob/tormented_demon.png", 0.65F, 1F, (mob, anim) -> {
                    anim.customFloat = mob.attackTimer();
                    anim.variant = mob.attackStyle();
                    anim.attackAnim = mob.animationTimer();
                }, false));
        registrar.register(ModEntities.DAGANNOTH.get(), ctx -> new WildyMobRenderer<>(ctx, new DagannothMobModel(),
                mob -> "textures/entity/mob/dagannoth.png", 0.3F));
        registrar.register(ModEntities.ROCK_CRAB.get(), ctx -> new WildyMobRenderer<>(ctx, new RockCrabMobModel(),
                mob -> "textures/entity/mob/rock_crab.png", 0.65F, 1F, (mob, anim) -> anim.flagA = mob.variant() != 0, false));
        registrar.register(ModEntities.BLUE_DRAGON.get(), ctx -> new WildyMobRenderer<>(ctx, new RSDragonMobModel(),
                mob -> "textures/entity/mob/blue_dragon.png", 0.65F));
        registrar.register(ModEntities.YAK.get(), ctx -> new WildyMobRenderer<>(ctx, new YakMobModel(),
                mob -> "textures/entity/mob/yak.png", 0.45F));
        registrar.register(ModEntities.FREMENNIK_VILLAGER.get(), ctx -> new WildyMobRenderer<>(ctx, new RSVillagerMobModel(),
                mob -> "textures/entity/mob/fremennik_villager.png", 0.3F));
        registrar.register(ModEntities.CRAWLING_HAND.get(), ctx -> new WildyMobRenderer<>(ctx, new CrawlingHandMobModel(),
                mob -> "textures/entity/mob/crawling_hand.png", 0.4F, 1F, (mob, anim) -> anim.scale = mob.variant() == 1 ? 0.5F : mob.variant() == 2 ? 1.5F : 1F, false));
        registrar.register(ModEntities.BANSHEE.get(), ctx -> new WildyMobRenderer<>(ctx, new BansheeMobModel(),
                mob -> "textures/entity/mob/banshee.png", 0.3F, 1F, (mob, anim) -> {}, true));
        registrar.register(ModEntities.INFERNAL_MAGE.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/infernal_mage.png", 0.3F));
        registrar.register(ModEntities.BLOODVELD.get(), ctx -> new WildyMobRenderer<>(ctx, new BloodveldMobModel(),
                mob -> "textures/entity/mob/bloodveld.png", 0.6F));
        registrar.register(ModEntities.ABERRANT_SPECTRE.get(), SpectreRenderer::new);
        registrar.register(ModEntities.GARGOYLE.get(), ctx -> new WildyMobRenderer<>(ctx, new GargoyleMobModel(),
                mob -> "textures/entity/mob/gargoyle.png", 0.3F));
        registrar.register(ModEntities.NECHRYAEL.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/nechryael.png", 0.3F));
        registrar.register(ModEntities.DEATH_SPAWN.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/death_spawn.png", 0.2F, 0.5F));
        registrar.register(ModEntities.DARK_WIZARD.get(), ctx -> new WildyHumanoidMobRenderer<>(ctx,
                mob -> "textures/entity/mob/dark_wizard.png", 0.3F));
        registrar.register(ModEntities.SUQAH.get(), ctx -> new WildyMobRenderer<>(ctx, new SuqahMobModel(),
                mob -> "textures/entity/mob/suqah.png", 0.65F));
        registrar.register(ModEntities.LUNAR_VILLAGER.get(), ctx -> new WildyMobRenderer<>(ctx, new RSVillagerMobModel(),
                mob -> "textures/entity/mob/lunar_villager.png", 0.3F));
        registrar.register(ModEntities.CYRISUS.get(), ctx -> new WildyMobRenderer<>(ctx, new RSVillagerMobModel(),
                mob -> "textures/entity/mob/cyrisus.png", 0.3F));
        registrar.register(ModEntities.TABLET_SPELL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        registrar.register(ModEntities.MONSTER_EXAMINE_SPELL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        registrar.register(ModEntities.RS_FIREBALL.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        registrar.register(ModEntities.DAGANNOTH_MOTHER.get(), ctx -> new WildyMobRenderer<>(ctx, new DagannothMotherMobModel(),
                mob -> mob.texture(), 0.5F, 1F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.GENERAL_GRAARDOR.get(), ctx -> new WildyMobRenderer<>(ctx, new GeneralGraadorMobModel(),
                mob -> "textures/entity/mob/general_graardor.png", 0.5F, 1F, (mob, anim) -> anim.customFloat = mob.variant(), false));
        registrar.register(ModEntities.KRIL_TSUTSAROTH.get(), ctx -> new WildyMobRenderer<>(ctx, new KrilTsutsarothMobModel(),
                mob -> "textures/entity/mob/kril_tsutsaroth.png", 0.5F, 1F, (mob, anim) -> {
                    anim.customFloat = mob.attackTimer();
                    anim.variant = mob.hand();
                }, false));
        registrar.register(ModEntities.DELRITH.get(), ctx -> new WildyMobRenderer<>(ctx, new LesserDemonMobModel(),
                mob -> "textures/entity/mob/delrith.png", 0.5F, 1F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.THE_INADEQUACY.get(), ctx -> new WildyMobRenderer<>(ctx, new InadequacyMobModel(),
                mob -> "textures/entity/mob/the_inadequacy.png", 0.5F, 1.8F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.A_DOUBT.get(), ctx -> new WildyMobRenderer<>(ctx, new ADoubtMobModel(),
                mob -> "textures/entity/mob/a_doubt.png", 0.5F, 1.8F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.THE_EVERLASTING.get(), ctx -> new WildyMobRenderer<>(ctx, new EverlastingMobModel(),
                mob -> "textures/entity/mob/the_everlasting.png", 0.5F, 1.4F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.THE_UNTOUCHABLE.get(), ctx -> new WildyMobRenderer<>(ctx, new UntouchableMobModel(),
                mob -> "textures/entity/mob/the_untouchable.png", 0.5F, 1.4F, (mob, anim) -> {}, true));
        registrar.register(ModEntities.THE_ILLUSIVE.get(), ctx -> new WildyMobRenderer<>(ctx, new IllusiveMobModel(),
                mob -> "textures/entity/mob/the_illusive.png", 0.5F, 1.2F, (mob, anim) -> {}, false));
        registrar.register(ModEntities.SPIRIT_WOLF.get(), ctx -> new WildyMobRenderer<>(ctx, new SpiritWolfMobModel(),
                mob -> "textures/entity/mob/spirit_wolf.png", 0.5F, 1F, (mob, anim) -> {
                    anim.flagA = mob.isInSittingPose();
                    anim.flagB = mob.isAggressive();
                    anim.customFloat = (0.55F - (80 - mob.getHealth()) * 0.005F) * (float)Math.PI;
                }, false));
        registrar.register(ModEntities.DREADFOWL.get(), ctx -> new WildyMobRenderer<>(ctx, new DreadFowlMobModel(),
                mob -> "textures/entity/mob/dreadfowl.png", 0.5F, 1F, (mob, anim) -> anim.customFloat = mob.wingRotation(), false));
        registrar.register(ModEntities.SPIRIT_BEAVER.get(), ctx -> new WildyMobRenderer<>(ctx, new BeaverMobModel(),
                mob -> "textures/entity/mob/spirit_beaver.png", 0.5F, 1F, (mob, anim) -> anim.flagA = mob.isInSittingPose(), false));
        registrar.register(ModEntities.PYRELORD.get(), ctx -> new WildyMobRenderer<>(ctx, new PyrelordMobModel(),
                mob -> "textures/entity/mob/pyrelord.png", 0.5F, 1F, (mob, anim) -> anim.flagA = mob.isInSittingPose(), false));
        registrar.register(ModEntities.WAR_TORTOISE.get(), ctx -> new WildyMobRenderer<>(ctx, new WarTortoiseMobModel(),
                mob -> "textures/entity/mob/war_tortoise.png", 0.5F, 1F, (mob, anim) -> anim.flagA = mob.isInSittingPose(), false));
        registrar.register(ModEntities.PACK_YAK.get(), ctx -> new WildyMobRenderer<>(ctx, new PackYakMobModel(),
                mob -> "textures/entity/mob/pack_yak.png", 0.5F, 1F, (mob, anim) -> anim.flagA = mob.isInSittingPose(), false));
        registrar.register(ModEntities.INADEQUACY_BLAST.get(), InadequacyBlastRenderer::new);
        registrar.register(ModEntities.TD_SPLASH.get(), TDSplashRenderer::new);
        registrar.register(ModEntities.DRAGONFIRE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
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

    /** A loader's block entity renderer registration. */
    public interface BlockEntityRendererRegistrar {
        //? if >=26.1 {
        <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<? extends T> type,
                                                                                BlockEntityRendererProvider<T, S> provider);
        //?} else {
        /*<T extends BlockEntity> void register(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider);
        *///?}
    }

    /** Block entity renderers of the encounter blocks (TileEntityBoxTrapRenderer, -BrazierRenderer, -TrophyRenderer). */
    public static void registerBlockEntityRenderers(BlockEntityRendererRegistrar registrar) {
        registrar.register(ModBlockEntities.BOX_TRAP.get(), ctx -> new EncounterBlockRenderer<BoxTrapBlockEntity>(
                EncounterBlockModels.boxTrap().bakeRoot(), EncounterBlockModels::poseBoxTrap,
                new EncounterBlockRenderer.Look<>() {
                    public String texture(BoxTrapBlockEntity trap) {
                        return trap.isAdmin() ? "textures/entity/block/admin_box_trap.png" : "textures/entity/block/box_trap.png";
                    }

                    public float anim(BoxTrapBlockEntity trap) {
                        return trap.closeTime();
                    }
                }, 1.5F, 1F));
        registrar.register(ModBlockEntities.BRAZIER.get(), ctx -> new EncounterBlockRenderer<BrazierBlockEntity>(
                EncounterBlockModels.brazier().bakeRoot(), (root, anim) -> {}, brazier -> "textures/entity/block/brazier.png",
                1.5F, 1F));
        // The Trophy draws The Inadequacy unposed at a fifth of its size (renderModel(0.0125F)), turned to face its placer.
        registrar.register(ModBlockEntities.TROPHY.get(), ctx -> new EncounterBlockRenderer<TrophyBlockEntity>(
                InadequacyMobModel.layer().bakeRoot(), (root, anim) -> {}, new EncounterBlockRenderer.Look<>() {
                    public String texture(TrophyBlockEntity trophy) {
                        return "textures/entity/mob/the_inadequacy.png";
                    }

                    public float yRot(TrophyBlockEntity trophy) {
                        return 180F - 90F * trophy.getBlockState().getValue(TrophyBlock.FACING).get2DDataValue();
                    }
                }, 0.3F, 0.2F));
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
