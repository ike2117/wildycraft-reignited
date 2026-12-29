package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.tree.CommandNode;
import dev.architectury.event.events.client.ClientPlayerEvent;
import io.github.ike2117.wildycraft.client.equipment.ScytheAnimations;
import io.github.ike2117.wildycraft.client.equipment.ScytheDrops;
import io.github.ike2117.wildycraft.client.equipment.ScytheSlashRenderer;
import io.github.ike2117.wildycraft.client.prayer.ClientPrayer;
import io.github.ike2117.wildycraft.client.teleport.HomeTeleportClient;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessage;
//?} else {
/*import net.minecraft.client.GuiMessage;
*///?}
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SoundInstance;
//? if >=26.1 {
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
//?} else {
/*import net.minecraft.network.protocol.game.ServerboundInteractPacket;
*///?}
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** One real client of a multiplayer run; see {@link QaPuppet}. Input goes through the key bindings. */
public final class QaPuppetClient extends QaPuppet {
    private static QaPuppetClient instance;

    private final Minecraft mc;
    private final List<Shot> shots = new ArrayList<>();
    private long frames;
    /** How many scythe swings this client has made a sound for. */
    private int sweeps;

    /** A picture of the last frame once a player's swing is this old; without a player, of the third frame from now. */
    private record Shot(String name, String player, float time, long frame) {
    }

    private QaPuppetClient(Minecraft mc) throws IOException {
        this.mc = mc;
        //? if >=1.21 {
        mc.getSoundManager().addListener((sound, events, range) -> heard(sound));
        //?} else {
        /*mc.getSoundManager().addListener((sound, events) -> heard(sound));
        *///?}
        ClientPlayerEvent.CLIENT_PLAYER_JOIN.register(player -> logNewPlayer("join"));
        ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.register((old, player) -> logNewPlayer("respawn"));
    }

    /**
     * What the client shows while it handles the packet that made its new player. The server's resync comes in a later
     * packet, so this is what a tick between the two sees, whether or not one happens to fall there.
     */
    private void logNewPlayer(String after) {
        JsonObject data = new JsonObject();
        data.addProperty("after", after);
        data.addProperty("prayer", prayer());
        log("newPlayer", data);
    }

    private String prayer() {
        PrayerData data = ClientPrayer.data(mc);
        return data == null ? "unknown" : QaPuppetServer.describe(data);
    }

    private void heard(SoundInstance sound) {
        sweeps += ScytheImpactTests.isSweep(sound) ? 1 : 0;
    }

    public static void tick(Object minecraft) throws IOException {
        if (instance == null) {
            instance = new QaPuppetClient((Minecraft) minecraft);
        }
        instance.onTick();
    }

    /** Only the single-player tests need this hook of the bridge, and the next one. */
    public static void beforeTick(Object game) {
    }

    public static void afterServerTick(Object server) {
    }

    public static void frame(Object minecraft) {
        if (instance != null) {
            instance.takeShots();
        }
    }

    @Override
    JsonElement handle(String op, JsonObject request) throws Exception {
        switch (op) {
            case "connect" -> connect("127.0.0.1:" + request.get("port").getAsInt());
            case "quit" -> QaCompat.leaveWorld(mc);
            // What the Title Screen button of the death screen does once it is confirmed.
            case "quitDeathScreen" -> QaReflect.call((DeathScreen) Objects.requireNonNull(mc.screen), "exitToTitleScreen");
            case "respawn" -> mc.player.respawn();
            case "click" -> KeyMapping.click(key(request).getDefaultKey());
            case "hold" -> KeyMapping.set(key(request).getDefaultKey(), request.get("down").getAsBoolean());
            case "look" -> look(request.get("yaw").getAsFloat(), request.get("pitch").getAsFloat());
            case "aim" -> aim(Objects.requireNonNull(mc.level.getEntity(request.get("id").getAsInt()), "no such entity"));
            case "flicker" -> flicker(request);
            case "command" -> mc.player.connection.sendCommand(request.get("c").getAsString());
            case "camera" -> {
                mc.options.setCameraType(CameraType.valueOf(request.get("type").getAsString()));
                mc.options.hideGui = request.get("hideGui").getAsBoolean();
            }
            case "shot" -> shots.add(new Shot(request.get("name").getAsString(), null, 0, frames + 3));
            case "burst" -> request.getAsJsonArray("times").forEach(time -> shots.add(new Shot(request.get("name").getAsString()
                    + "-" + time.getAsInt() + ".png", request.get("player").getAsString(), time.getAsFloat(), 0)));
            case "chat" -> {
                return chat();
            }
            case "commands" -> {
                return commands(request.get("path").getAsString());
            }
            case "prayer" -> {
                return new JsonPrimitive(prayer());
            }
            case "state" -> {
                return timedSnapshot();
            }
            case "stop" -> mc.stop();
            default -> throw new IllegalArgumentException("unknown request " + op);
        }
        return new JsonArray();
    }

    private void connect(String address) {
        //? if >=1.21 {
        ServerData server = new ServerData("Wildycraft QA", address, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), server, false, null);
        //?} else {
        /*ServerData server = new ServerData("Wildycraft QA", address, false);
        ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), server, false);
        *///?}
    }

    private KeyMapping key(JsonObject request) {
        String name = request.get("key").getAsString();
        return switch (name) {
            case "attack" -> mc.options.keyAttack;
            case "use" -> mc.options.keyUse;
            case "swap" -> mc.options.keySwapOffhand;
            default -> mc.options.keyHotbarSlots[Integer.parseInt(name)];
        };
    }

    /** What only a modified client does: switches between two slots and attacks from both, many times in one tick. */
    private void flicker(JsonObject request) {
        Entity target = Objects.requireNonNull(mc.level.getEntity(request.get("id").getAsInt()), "no such entity");
        int back = ServerCompat.selectedSlot(mc.player);
        for (int i = 0; i < request.get("times").getAsInt(); i++) {
            for (int slot : new int[] {request.get("other").getAsInt(), back}) {
                mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
                //? if >=26.1 {
                mc.player.connection.send(new ServerboundAttackPacket(target.getId()));
                //?} else {
                /*mc.player.connection.send(ServerboundInteractPacket.createAttackPacket(target, false));
                *///?}
            }
        }
    }

    private void look(float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.yRotO = yaw;
        mc.player.xRotO = pitch;
    }

    private void aim(Entity target) {
        Vec3 way = target.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
        look((float) (Math.toDegrees(Math.atan2(way.z, way.x)) - 90.0),
                (float) -Math.toDegrees(Math.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z))));
    }

    /** Newest first. */
    private JsonArray chat() throws ReflectiveOperationException {
        JsonArray lines = new JsonArray();
        for (Object message : (List<?>) QaReflect.get(mc.gui.getChat(), "allMessages")) {
            lines.add(((GuiMessage) message).content().getString());
        }
        return lines;
    }

    /** What the server lets this player type after a command, as the client's completion knows it. */
    private JsonArray commands(String path) {
        CommandNode<?> node = mc.player.connection.getCommands().getRoot();
        for (String name : path.split(" ")) {
            node = Objects.requireNonNull(node.getChild(name), "no command " + name);
        }
        JsonArray names = new JsonArray();
        node.getChildren().forEach(child -> names.add(child.getName()));
        return names;
    }

    // ---- State ----

    @Override
    JsonObject snapshot() throws ReflectiveOperationException {
        JsonObject state = new JsonObject();
        state.addProperty("screen", mc.screen == null ? "none" : mc.screen.getClass().getSimpleName() + " "
                + mc.screen.getTitle().getString());
        if (mc.level == null || mc.player == null) {
            return state;
        }
        state.addProperty("loading", mc.getOverlay() != null);
        state.addProperty("target", mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : -1);
        state.addProperty("charge", Math.round(mc.player.getAttackStrengthScale(0.0F) * 1000) / 1000.0);
        state.addProperty("sweeps", sweeps);
        state.addProperty("slot", ServerCompat.selectedSlot(mc.player));
        state.addProperty("prayer", prayer());
        JsonObject players = new JsonObject();
        for (Player player : mc.level.players()) {
            players.add(player.getScoreboardName(), describe(player));
        }
        state.add("players", players);
        JsonArray hurt = new JsonArray();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && living.hurtTime > 0) {
                hurt.add(entity.getId());
            }
        }
        state.add("hurt", hurt);
        state.add("slashes", active(ScytheSlashRenderer.INSTANCE, "arcs", "hits", null));
        state.add("drops", active(ScytheDrops.INSTANCE, "bursts", "count", "id"));
        return state;
    }

    private static JsonObject describe(Player player) throws ReflectiveOperationException {
        JsonObject state = new JsonObject();
        state.addProperty("id", player.getId());
        state.addProperty("health", player.getHealth());
        state.addProperty("alive", player.isAlive());
        state.addProperty("main", QaPuppetServer.item(player.getMainHandItem()));
        state.addProperty("off", QaPuppetServer.item(player.getOffhandItem()));
        state.addProperty("using", player.isUsingItem());
        state.addProperty("useItem", QaPuppetServer.item(player.getUseItem()));
        state.addProperty("swing", swingTime(player));
        teleport(player, state);
        return state;
    }

    /** The stage and the age of the home teleport that this client shows of a player. */
    private static void teleport(Player player, JsonObject state) throws ReflectiveOperationException {
        state.addProperty("busy", HomeTeleportClient.INSTANCE.isBusy(player));
        Object circles = QaReflect.get(HomeTeleportClient.INSTANCE, "circles");
        for (int i = 0; i < Array.getLength(circles); i++) {
            Object circle = Array.get(circles, i);
            if (circle != null && (boolean) QaReflect.call(circle, "isOf", player.getId())) {
                state.addProperty("teleport", String.valueOf(QaReflect.get(circle, "phase")));
                state.addProperty("teleportAge", (int) QaReflect.get(circle, "age"));
                return;
            }
        }
        state.addProperty("teleport", "IDLE");
    }

    private static float swingTime(Player player) throws ReflectiveOperationException {
        Object swing = QaReflect.call(ScytheAnimations.INSTANCE, "running", player);
        return swing == null ? 0 : (float) QaReflect.call(swing, "time", 0.0F);
    }

    /** The effects on screen: each one's hit count, with its entity if it has one. */
    private static JsonArray active(Object owner, String field, String count, String id) throws ReflectiveOperationException {
        JsonArray found = new JsonArray();
        Object slots = QaReflect.get(owner, field);
        for (int i = 0; i < Array.getLength(slots); i++) {
            Object slot = Array.get(slots, i);
            int hits = (int) QaReflect.get(slot, count);
            if (hits > 0) {
                found.add((id == null ? "" : QaReflect.get(slot, id) + ":") + hits);
            }
        }
        return found;
    }

    // ---- Screenshots ----

    private void takeShots() {
        frames++;
        for (Shot shot : List.copyOf(shots)) {
            if (shot.player == null ? frames >= shot.frame : swingAge(shot.player) >= shot.time) {
                shots.remove(shot);
                QaCompat.clearToasts(mc);
                QaCompat.screenshot(mc, new File("."), shot.name, message -> { });
            }
        }
    }

    private float swingAge(String name) {
        if (mc.level == null) {
            return -1;
        }
        try {
            for (Player player : mc.level.players()) {
                if (player.getScoreboardName().equals(name)) {
                    return swingTime(player);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return -1;
    }
}
