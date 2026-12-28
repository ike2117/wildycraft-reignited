package io.github.ike2117.wildycraft.world.teleport;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportSyncPayload;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;

/**
 * What the server knows about one player's home teleport, stored in a per-player attachment that survives death. Only
 * the first two fields are saved. The rest is about the teleport in progress, which ends when its player leaves.
 */
public final class HomeTeleportData {
    /** Where a player left for Gielinor, and where the way back leads. */
    public record SavedReturn(String dimension, double x, double y, double z, float yaw, float pitch) {
        public static final Codec<SavedReturn> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dimension").forGetter(SavedReturn::dimension),
                Codec.DOUBLE.fieldOf("x").forGetter(SavedReturn::x),
                Codec.DOUBLE.fieldOf("y").forGetter(SavedReturn::y),
                Codec.DOUBLE.fieldOf("z").forGetter(SavedReturn::z),
                Codec.FLOAT.optionalFieldOf("yaw", 0.0F).forGetter(SavedReturn::yaw),
                Codec.FLOAT.optionalFieldOf("pitch", 0.0F).forGetter(SavedReturn::pitch)
        ).apply(i, SavedReturn::new));

        boolean isFinite() {
            return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && Float.isFinite(yaw) && Float.isFinite(pitch);
        }
    }

    public static final MapCodec<HomeTeleportData> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.optionalFieldOf("cooldown_until", 0L).forGetter(HomeTeleportData::cooldownUntil),
            SavedReturn.CODEC.optionalFieldOf("return").forGetter(data -> Optional.ofNullable(data.returnPoint))
    ).apply(i, HomeTeleportData::fromSaved));
    public static final Codec<HomeTeleportData> CODEC = MAP_CODEC.codec();

    private long cooldownUntil;
    @Nullable
    private SavedReturn returnPoint;

    // Runtime state, never saved.
    /** The end of the cooldown that the game shows on the item, or 0 if it shows none. */
    private long shownCooldown;
    /** A cast that was broken off cannot start again before this game time. */
    private long restUntil;
    private HomeTeleportPhase phase = HomeTeleportPhase.IDLE;
    private int phaseTicks;
    /** Tells this cast and its arrival from all others of its player while the server runs. */
    private int castId;
    private double anchorX;
    private double anchorY;
    private double anchorZ;
    private float anchorYaw;
    private float anchorPitch;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private int slot;
    /** Set while the teleport itself moves its player to another dimension, which does not count as leaving some other way. */
    private boolean travelling;

    public static HomeTeleportData createDefault() {
        return new HomeTeleportData();
    }

    private static HomeTeleportData fromSaved(long cooldownUntil, Optional<SavedReturn> returnPoint) {
        HomeTeleportData data = new HomeTeleportData();
        data.cooldownUntil = cooldownUntil;
        data.returnPoint = returnPoint.filter(SavedReturn::isFinite).orElse(null);
        return data;
    }

    /** Copies the saved fields. A teleport in progress is not carried over to a new player. */
    public void copyFrom(HomeTeleportData other) {
        cooldownUntil = other.cooldownUntil;
        returnPoint = other.returnPoint;
    }

    /** The game time of the overworld at which the cooldown is over. */
    public long cooldownUntil() {
        return cooldownUntil;
    }

    public void setCooldownUntil(long gameTime) {
        cooldownUntil = gameTime;
    }

    @Nullable
    public SavedReturn returnPoint() {
        return returnPoint;
    }

    public void setReturnPoint(@Nullable SavedReturn point) {
        returnPoint = point;
    }

    public HomeTeleportPhase phase() {
        return phase;
    }

    public int phaseTicks() {
        return phaseTicks;
    }

    /** Moves on to a stage from its start. */
    void begin(HomeTeleportPhase next) {
        phase = next;
        phaseTicks = 0;
    }

    int castId() {
        return castId;
    }

    void setCastId(int id) {
        castId = id;
    }

    void count() {
        phaseTicks++;
    }

    /** The circle's middle and where its player looked, which is also where the way back leads. */
    void anchor(ServerPlayer player) {
        moveAnchor(player);
        anchorYaw = player.getYRot();
        anchorPitch = player.getXRot();
    }

    void moveAnchor(ServerPlayer player) {
        anchorX = player.getX();
        anchorY = player.getY();
        anchorZ = player.getZ();
    }

    double distanceToSqr(ServerPlayer player) {
        return player.distanceToSqr(anchorX, anchorY, anchorZ);
    }

    double horizontalDistanceToSqr(ServerPlayer player) {
        double x = player.getX() - anchorX;
        double z = player.getZ() - anchorZ;
        return x * x + z * z;
    }

    double heightFrom(ServerPlayer player) {
        return Math.abs(player.getY() - anchorY);
    }

    float anchorYaw() {
        return anchorYaw;
    }

    SavedReturn here(String dimension) {
        return new SavedReturn(dimension, anchorX, anchorY, anchorZ, anchorYaw, anchorPitch);
    }

    /** Which hand and slot hold the book that is read. */
    void hold(InteractionHand with, int selected) {
        hand = with;
        slot = selected;
    }

    InteractionHand hand() {
        return hand;
    }

    int slot() {
        return slot;
    }

    long restUntil() {
        return restUntil;
    }

    void restUntil(long gameTime) {
        restUntil = gameTime;
    }

    long shownCooldown() {
        return shownCooldown;
    }

    void shownCooldown(long gameTime) {
        shownCooldown = gameTime;
    }

    boolean isTravelling() {
        return travelling;
    }

    void setTravelling(boolean now) {
        travelling = now;
    }

    /** What clients are told of it. */
    public HomeTeleportSyncPayload payload(int entityId) {
        return new HomeTeleportSyncPayload(entityId, castId, phase.ordinal(), phaseTicks, anchorX, anchorY, anchorZ, anchorYaw);
    }
}
