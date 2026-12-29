package io.github.ike2117.wildycraft.prototype;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.registry.registries.DeferredRegister;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * THROWAWAY PROTOTYPE of three ways into Gielinor, each in three looks. Single-player only: the client recognises what the player does and
 * tells the integrated server to move them. {@code /portalproto 1A} to {@code 3C} picks which one is on.
 */
public final class PortalPrototypes {
    public static volatile String variant = "1A";
    /** Where one arrives and which way one looks; found by a search near the origin unless set. */
    public static volatile Vec3 river;
    public static volatile float riverYaw;
    public static volatile Vec3 meadow;
    public static volatile float meadowYaw;
    public static Item chalk;

    private PortalPrototypes() {
    }

    public static void register() {
        DeferredRegister<Item> items = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
        items.register("runic_chalk", () -> chalk = new Chalk(new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id("runic_chalk"))).stacksTo(1)));
        items.register();
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> dispatcher.register(Commands.literal("portalproto")
                .then(Commands.argument("variant", StringArgumentType.word()).executes(context -> {
                    variant = StringArgumentType.getString(context, "variant");
                    context.getSource().sendSuccess(() -> Component.literal("Portal prototype " + variant), false);
                    return 1;
                }))));
    }

    private static final class Chalk extends Item {
        Chalk(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }

        @Override
        public ItemUseAnimation getUseAnimation(ItemStack stack) {
            return ItemUseAnimation.BRUSH;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity user) {
            return 72_000;
        }
    }

    /** On the server thread. */
    static void send(MinecraftServer server, boolean byBoat, Vec3 from) {
        ServerLevel to = server.getLevel(GielinorWorld.GIELINOR);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        find(to, byBoat);
        if (byBoat && player.getVehicle() instanceof AbstractBoat boat) {
            Vec3 speed = Vec3.directionFromRotation(0, riverYaw).scale(0.3);
            boat.teleport(new TeleportTransition(to, river, speed, riverYaw, 0, TeleportTransition.DO_NOTHING));
            return;
        }
        List<Sheep> company = player.level().getEntitiesOfClass(Sheep.class, player.getBoundingBox().inflate(2.6, 9, 2.6));
        Vec3 arrive = meadow;
        for (Entity sheep : company) {
            Vec3 at = arrive.add(sheep.getX() - from.x, Math.max(0, sheep.getY() - from.y), sheep.getZ() - from.z);
            sheep.teleport(new TeleportTransition(to, at, Vec3.ZERO, sheep.getYRot(), 0, TeleportTransition.DO_NOTHING));
        }
        double high = company.isEmpty() ? 0 : Math.max(0, player.getY() - from.y);
        player.teleportTo(to, arrive.x, arrive.y + high, arrive.z, Set.of(), meadowYaw, 0, false);
    }

    /** The nearest wide water or even land to the origin. */
    private static void find(ServerLevel level, boolean water) {
        if (water ? river != null : meadow != null) {
            return;
        }
        for (int ring = 0; ring < 60; ring++) {
            for (int i = 0; i < 24; i++) {
                int x = (int) (Math.cos(i * Math.PI / 12) * ring * 8);
                int z = (int) (Math.sin(i * Math.PI / 12) * ring * 8);
                int wet = 0;
                for (int k = 0; k < 9; k++) {
                    wet += height(level, x + (k % 3 - 1) * 5, z + (k / 3 - 1) * 5, Heightmap.Types.WORLD_SURFACE_WG)
                            > height(level, x + (k % 3 - 1) * 5, z + (k / 3 - 1) * 5, Heightmap.Types.OCEAN_FLOOR_WG) ? 1 : 0;
                }
                if (wet == (water ? 9 : 0)) {
                    Vec3 at = new Vec3(x + 0.5, level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1, z + 0.5);
                    if (water) {
                        river = at;
                    } else {
                        meadow = at;
                    }
                    return;
                }
            }
        }
    }

    private static int height(ServerLevel level, int x, int z, Heightmap.Types type) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, type, level, level.getChunkSource().randomState());
    }
}
