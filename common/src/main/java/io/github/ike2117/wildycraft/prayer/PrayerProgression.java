package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Prayer XP from bones (buried or offered at an altar) and point restoration at the altar. */
public final class PrayerProgression {
    /** XP for burying a bone in {@code #wildycraft:prayer_bones} that has no entry in {@link #BONE_XP}. */
    public static final double DEFAULT_BONE_XP = 15.0;
    public static final double ALTAR_MULTIPLIER = 2.5;
    public static final int BURY_COOLDOWN_TICKS = 10;
    /** XP per bone by item id, for bone tiers that are worth more than a plain bone. */
    private static final Map<Identifier, Double> BONE_XP = Map.of(Identifier.withDefaultNamespace("bone"), 15.0);

    private PrayerProgression() {
    }

    public static double boneXp(ItemStack stack) {
        Double xp = BONE_XP.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return xp == null ? DEFAULT_BONE_XP : xp;
    }

    /** Right-clicking with a prayer bone buries it. Runs on both sides; only the server changes state. */
    public static InteractionResult onRightClickItem(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(PrayerContent.PRAYER_BONES)) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        PrayerData data = PrayerService.data(serverPlayer);
        if (data.buryCooldownTicks() > 0) {
            return InteractionResult.CONSUME;
        }
        data.setBuryCooldownTicks(BURY_COOLDOWN_TICKS);
        double xp = boneXp(stack);
        stack.consume(1, serverPlayer);
        ServerLevel level = serverPlayer.level();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                serverPlayer.getX(), serverPlayer.getY() + 0.1, serverPlayer.getZ(), 12, 0.3, 0.05, 0.3, 0.05);
        PrayerService.playSound(serverPlayer, SoundEvents.ROOTED_DIRT_PLACE, 0.9F);
        serverPlayer.sendOverlayMessage(Component.translatable("message.wildycraft.prayer.bury", formatXp(xp)));
        addXp(serverPlayer, xp);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Offering a bone on an altar consumes it for {@link #ALTAR_MULTIPLIER} times the burying XP. */
    public static void offerBone(ServerPlayer player, ItemStack stack, BlockPos altar) {
        double xp = boneXp(stack) * ALTAR_MULTIPLIER;
        stack.consume(1, player);
        player.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, altar.getX() + 0.5, altar.getY() + 1.05, altar.getZ() + 0.5,
                10, 0.2, 0.05, 0.2, 0.01);
        PrayerService.playSound(player, SoundEvents.SOUL_ESCAPE, 1.0F);
        player.sendOverlayMessage(Component.translatable("message.wildycraft.prayer.offer", formatXp(xp)));
        addXp(player, xp);
    }

    /** Praying at an altar refills Prayer points and clears the fractional drain. */
    public static void restoreAtAltar(ServerPlayer player, BlockPos altar) {
        PrayerData data = PrayerService.data(player);
        if (data.points() >= data.level() && data.drainAccumulator() == 0.0) {
            player.sendOverlayMessage(Component.translatable("message.wildycraft.prayer.already_full").withStyle(ChatFormatting.GRAY));
            return;
        }
        data.setPoints(data.level());
        data.setDrainAccumulator(0.0);
        player.level().sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5,
                16, 0.3, 0.3, 0.3, 0.02);
        PrayerService.playSound(player, SoundEvents.BEACON_ACTIVATE, 1.2F);
        player.sendOverlayMessage(Component.translatable("message.wildycraft.prayer.restored", data.points())
                .withStyle(ChatFormatting.AQUA));
        PrayerNetwork.sync(player);
    }

    /** Adds Prayer XP; each level gained also grants a point, up to the new maximum. */
    public static void addXp(ServerPlayer player, double amount) {
        PrayerData data = PrayerService.data(player);
        int oldLevel = data.level();
        data.setXp(data.xp() + Math.max(0.0, amount));
        int gained = data.level() - oldLevel;
        if (gained > 0) {
            data.setPoints(data.points() + gained);
            PrayerService.playSound(player, SoundEvents.PLAYER_LEVELUP, 1.1F);
            player.sendSystemMessage(Component.translatable("message.wildycraft.prayer.level_up", data.level())
                    .withStyle(ChatFormatting.GOLD));
            PrayerService.refreshEffects(player, data);
        }
        PrayerNetwork.sync(player);
    }

    private static String formatXp(double xp) {
        return xp == Math.rint(xp) ? Integer.toString((int) xp) : String.format(java.util.Locale.ROOT, "%.1f", xp);
    }
}
