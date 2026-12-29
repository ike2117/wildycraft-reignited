package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheSwing;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerXp;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** The dedicated server of a multiplayer run; see {@link QaPuppet}. */
public final class QaPuppetServer extends QaPuppet {
    private static QaPuppetServer instance;

    private final MinecraftServer server;
    private final List<LivingEntity> mobs = new ArrayList<>();
    private final List<JsonObject> traps = new ArrayList<>();

    private QaPuppetServer(MinecraftServer server) throws IOException {
        this.server = server;
    }

    public static void tick(Object server) throws IOException {
        if (instance == null) {
            instance = new QaPuppetServer((MinecraftServer) server);
        }
        instance.springTraps();
        instance.onTick();
    }

    /** Only the single-player tests need this hook of the bridge, and the next one. */
    public static void beforeTick(Object game) {
    }

    public static void afterServerTick(Object server) {
    }

    /** The bridge looks this up for every runtime; a server has no frames. */
    public static void frame(Object server) {
        throw new IllegalStateException("A server has no frames");
    }

    @Override
    JsonElement handle(String op, JsonObject request) throws Exception {
        return switch (op) {
            case "cmd" -> command(request.get("c").getAsString());
            case "spawn" -> spawn(request);
            case "discard" -> {
                mobs.forEach(Entity::discard);
                mobs.clear();
                yield new JsonArray();
            }
            case "hits" -> new JsonPrimitive(ScytheCombat.hitsForTarget(mobs.get(request.get("index").getAsInt())));
            case "health" -> health(request);
            case "trap" -> {
                traps.add(request);
                yield new JsonArray();
            }
            case "prayer" -> prayer(player(request));
            case "setPrayer" -> setPrayer(player(request), request);
            case "state" -> timedSnapshot();
            case "stop" -> {
                server.halt(false);
                yield new JsonArray();
            }
            default -> throw new IllegalArgumentException("unknown request " + op);
        };
    }

    private ServerPlayer player(JsonObject request) {
        String name = request.get("player").getAsString();
        return Objects.requireNonNull(server.getPlayerList().getPlayerByName(name), "no player " + name);
    }

    /** Runs a console command and returns everything it printed. */
    private JsonArray command(String command) {
        JsonArray lines = new JsonArray();
        CommandSource capture = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                lines.add(message.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSource(capture), command);
        return lines;
    }

    /** A still, unarmored mob; the log follows its health from now on. */
    private JsonElement spawn(JsonObject request) {
        ServerLevel level = server.overworld();
        var type = Objects.requireNonNull(ServerCompat.entityType(request.get("type").getAsString()), "no such entity");
        //? if >=26.1 {
        Entity entity = type.create(level, EntitySpawnReason.COMMAND);
        //?} else {
        /*Entity entity = type.create(level);
        *///?}
        LivingEntity mob = (LivingEntity) Objects.requireNonNull(entity);
        mob.setPos(request.get("x").getAsDouble(), request.get("y").getAsDouble(), request.get("z").getAsDouble());
        mob.setOnGround(true);
        if (mob instanceof Mob brain) {
            brain.setNoAi(true);
            brain.setPersistenceRequired();
        }
        Objects.requireNonNull(mob.getAttribute(Attributes.ARMOR)).setBaseValue(0.0);
        float health = request.get("health").getAsFloat();
        Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health);
        mob.setHealth(health);
        if (!level.addFreshEntity(mob)) {
            throw new IllegalStateException("could not add " + type);
        }
        mobs.add(mob);
        return new JsonPrimitive(mob.getId());
    }

    private JsonElement health(JsonObject request) {
        ServerPlayer player = player(request);
        AttributeInstance most = Objects.requireNonNull(player.getAttribute(Attributes.MAX_HEALTH));
        most.setBaseValue(request.get("health").getAsDouble());
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return new JsonPrimitive(player.getHealth());
    }

    /** Carries out requests in the tick in which a player's swing has reached some age. */
    private void springTraps() {
        for (JsonObject trap : List.copyOf(traps)) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(trap.get("player").getAsString());
            ScytheSwing swing = player == null ? null : ((ScytheSwinger) player).wildycraft$getSwing();
            if (swing != null && elapsed(swing) >= trap.get("elapsed").getAsInt()) {
                traps.remove(trap);
                trap.getAsJsonArray("do").forEach(request -> perform(request.getAsJsonObject()));
            }
        }
    }

    private static int elapsed(ScytheSwing swing) {
        try {
            return (int) QaReflect.call(swing, "elapsed");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---- Prayer ----

    private static JsonElement setPrayer(ServerPlayer player, JsonObject request) {
        PrayerData data = PrayerService.data(player);
        PrayerService.deactivate(player, data, PrayerService.Reason.TOGGLED);
        PrayerPlatform.unequipPrayerBook(player);
        data.copyFrom(PrayerData.createDefault());
        data.setXp(PrayerXp.xpForLevel(request.get("level").getAsInt()));
        data.setPoints(request.get("points").getAsInt());
        if (!PrayerPlatform.tryEquipPrayerBook(player, new ItemStack(PrayerContent.PRAYER_BOOK.get()))) {
            throw new IllegalStateException("could not equip the prayer book");
        }
        PrayerService.onBookChanged(player);
        int preset = request.get("preset").getAsInt();
        PrayerService.updatePreset(player, data, preset, request.get("name").getAsString(), request.get("mask").getAsInt());
        PrayerService.selectPreset(player, data, preset);
        if (request.get("active").getAsBoolean() && !PrayerService.tryActivate(player, data)) {
            throw new IllegalStateException("could not turn the prayers on");
        }
        PrayerService.refreshEffects(player, data);
        PrayerNetwork.sync(player);
        return prayer(player);
    }

    private static JsonElement prayer(ServerPlayer player) {
        return new JsonPrimitive(describe(PrayerPlatform.getPrayerData(player)));
    }

    static String describe(PrayerData data) {
        return "level " + data.level() + ", " + data.points() + " points, " + (data.active() ? "active" : "inactive")
                + ", preset " + data.selectedPreset() + " of " + data.presets().stream()
                .map(preset -> preset.name() + ":" + preset.mask()).toList() + ", book " + data.bookEquipped();
    }

    // ---- State ----

    @Override
    JsonObject snapshot() {
        JsonObject players = new JsonObject();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            players.add(player.getScoreboardName(), describe(player));
        }
        JsonObject health = new JsonObject();
        for (LivingEntity mob : mobs) {
            health.addProperty(Integer.toString(mob.getId()), mob.isRemoved() ? -1.0F : mob.getHealth());
        }
        JsonObject state = new JsonObject();
        state.addProperty("time", players.size() == 0 ? 0 : server.overworld().getGameTime());
        state.add("players", players);
        state.add("mobs", health);
        return state;
    }

    private static JsonObject describe(ServerPlayer player) {
        ScytheSwinger swinger = (ScytheSwinger) player;
        ScytheSwing swing = swinger.wildycraft$getSwing();
        JsonObject state = new JsonObject();
        state.addProperty("id", player.getId());
        state.addProperty("health", player.getHealth());
        state.addProperty("alive", player.isAlive());
        state.addProperty("main", item(player.getMainHandItem()));
        state.addProperty("off", item(player.getOffhandItem()));
        state.addProperty("offDisabled", TwoHanded.offHandDisabled(player));
        state.addProperty("using", player.isUsingItem());
        state.addProperty("blocking", player.isBlocking());
        state.addProperty("charge", Math.round(player.getAttackStrengthScale(0.0F) * 1000) / 1000.0);
        state.addProperty("attackSpeed", player.getAttributeValue(Attributes.ATTACK_SPEED));
        state.addProperty("armor", player.getAttributeValue(Attributes.ARMOR));
        state.addProperty("clicked", swinger.wildycraft$getLastSwing());
        state.addProperty("elapsed", swing == null ? -1 : elapsed(swing));
        state.addProperty("prayer", describe(PrayerPlatform.getPrayerData(player)));
        state.addProperty("durability", player.getMainHandItem().getDamageValue());
        HomeTeleportData teleport = HomeTeleportService.data(player);
        state.addProperty("teleport", teleport.phase().name());
        state.addProperty("teleportAge", teleport.phaseTicks());
        state.addProperty("wayBack", String.valueOf(teleport.returnPoint()));
        state.addProperty("dimension", player.level().dimension().toString());
        state.addProperty("x", player.getX());
        state.addProperty("y", player.getY());
        state.addProperty("z", player.getZ());
        return state;
    }

    static String item(ItemStack stack) {
        return stack.isEmpty() ? "empty" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
