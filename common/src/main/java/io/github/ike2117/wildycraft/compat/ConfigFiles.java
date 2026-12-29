package io.github.ike2117.wildycraft.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * Shared atomic JSON read/write helpers for WildyCraft's settings files. Existing files that are corrupt, oversized,
 * or not JSON objects are never overwritten.
 */
public final class ConfigFiles {
    private ConfigFiles() {
    }

    /**
     * The object in a JSON file, a new one if there is no file, or null (after telling {@code problems} why) if there is
     * a file that cannot be used, which must then be left alone.
     */
    @Nullable
    public static JsonObject readObjectOrNew(Path path, long maxBytes, Consumer<String> problems) {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(problems, "problems");
        if (!Files.exists(path)) {
            return new JsonObject();
        }
        try {
            if (Files.size(path) > maxBytes) {
                problems.accept(path + " is larger than " + maxBytes + " bytes; leaving it alone");
                return null;
            }
            JsonElement root = JsonParser.parseString(Files.readString(path));
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
            problems.accept(path + " does not hold a JSON object; leaving it alone");
        } catch (JsonParseException e) {
            // A typo in the file: where it is helps, the rest of the message does not.
            String reason = String.valueOf(e.getMessage()).lines().findFirst().orElse("");
            problems.accept("Could not read " + path + ": " + reason + "; leaving it alone");
        } catch (IOException e) {
            problems.accept("Could not read " + path + ": " + e + "; leaving it alone");
        }
        return null;
    }

    /**
     * Writes {@code content} to {@code path} by way of a temporary file of its own next to it, moved into place in one
     * step where the disk can. False, telling {@code problems} why and leaving the old file as it was, if that fails or
     * the content is more than {@code maxBytes}, which would not be read again.
     */
    public static boolean writeAtomic(Path path, String content, long maxBytes, Consumer<String> problems) {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(problems, "problems");
        Path fileName = Objects.requireNonNull(path.getFileName(), "fileName");
        // Not Files.createTempFile, whose files only their owner may read: the settings would end up that way too.
        Path temporary = path.resolveSibling(fileName + "." + UUID.randomUUID() + ".tmp");
        try {
            // Unlike String.getBytes, this fails for text that UTF-8 cannot hold, instead of changing it.
            ByteBuffer bytes = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(content));
            if (bytes.remaining() > maxBytes) {
                problems.accept("Refusing to save " + bytes.remaining() + " bytes to " + path + ", which may hold "
                        + maxBytes);
                return false;
            }
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            write(temporary, bytes);
            replace(temporary, path);
            return true;
        } catch (IOException e) {
            problems.accept("Could not save " + path + ": " + e);
            discard(temporary);
            return false;
        }
    }

    private static void write(Path temporary, ByteBuffer bytes) throws IOException {
        int size = bytes.remaining();
        try (FileChannel file = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            // A channel for a file on disk takes all of it at once, or fails.
            int written = file.write(bytes);
            if (written != size) {
                throw new IOException("Only " + written + " of " + size + " bytes written");
            }
        }
    }

    private static void replace(Path temporary, Path target) throws IOException {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            WildycraftMod.LOGGER.debug("No atomic move for {}", target, e);
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void discard(Path temporary) {
        try {
            Files.deleteIfExists(temporary);
        } catch (IOException e) {
            WildycraftMod.LOGGER.warn("Could not delete {}", temporary, e);
        }
    }
}
