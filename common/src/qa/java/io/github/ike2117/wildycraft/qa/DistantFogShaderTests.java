package io.github.ike2117.wildycraft.qa;
//? if <26.1 {

/*import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.world.DistantFog;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.packs.repository.PackRepository;
import org.lwjgl.opengl.GL33C;

/^*
 * Resource packs with a shader for the distant fog that does not compile, or is one of another version of the mod. The game goes on without
 * that fog, and has it again after the pack is gone. From 26.1 on, the game itself checks the shaders of a pack.
 ^/
final class DistantFogShaderTests {
    private static final String PACK = "wildycraft_qa_fog";
    private static final List<String> SHADERS = List.of("distant_fog", "distant_fog_half");
    private static final String LAYOUT = "\"count\": 92";
    private static final String OLD_LAYOUT = "\"count\": 88";

    private DistantFogShaderTests() {
    }

    static void otherPacks(QaContext q) throws IOException {
        Path folder = q.client(() -> q.mc.getResourcePackDirectory()).resolve(PACK);
        List<String> selected = q.client(() -> List.copyOf(q.mc.getResourcePackRepository().getSelectedIds()));
        try {
            // The game loads the half shader last, so the other one is there already when it fails.
            String broken = q.client(() -> read(q, "distant_fog_half.fsh")) + "\nbroken\n";
            write(folder, "distant_fog_half.fsh", broken);
            expectProblem(q, () -> select(q, selected, true));
            check(q, "a broken shader", true, false);
            Files.delete(file(folder, "distant_fog_half.fsh"));
            // One at a time: the game loads the other one, and the fog must not be drawn with it alone.
            for (String shader : SHADERS) {
                String text = q.client(() -> read(q, shader + ".json"));
                QaContext.check(text.contains(LAYOUT), shader + ".json no longer has " + LAYOUT);
                write(folder, shader + ".json", text.replace(LAYOUT, OLD_LAYOUT));
                expectProblem(q, () -> select(q, selected, true));
                boolean first = shader.equals("distant_fog");
                check(q, "an old " + shader, !first, first);
                Files.delete(file(folder, shader + ".json"));
            }
            select(q, selected, false);
            check(q, "the pack gone", true, true);
        } finally {
            for (String shader : SHADERS) {
                Files.deleteIfExists(file(folder, shader + ".fsh"));
                Files.deleteIfExists(file(folder, shader + ".json"));
            }
            q.client(() -> q.mc.getResourcePackRepository().setSelected(selected));
        }
    }

    /^* The log is written by the thread that loads the shaders. ^/
    private static void expectProblem(QaContext q, Runnable steps) {
        q.client(() -> WildycraftMod.LOGGER.info("QA expect begin fog-shaders {}", PACK));
        steps.run();
        q.client(() -> WildycraftMod.LOGGER.info("QA expect end fog-shaders {}", PACK));
    }

    private static void check(QaContext q, String what, boolean shader, boolean half) {
        q.client(() -> {
            Object pass = DistantFog.INSTANCE.pass();
            QaContext.equal(QaReflect.get(pass, "shader") != null, shader, "the pass has its shader with " + what);
            QaContext.equal(QaReflect.get(pass, "halfShader") != null, half, "the pass has its shader for half the size with " + what);
            QaContext.equal(DistantFog.INSTANCE.isDrawn(), shader && half, "the fog is drawn with " + what);
            QaContext.equal(GL33C.glGetError(), GL33C.GL_NO_ERROR, "the graphics card's error with " + what);
        });
    }

    private static void select(QaContext q, List<String> others, boolean ours) {
        q.client(() -> {
            PackRepository packs = q.mc.getResourcePackRepository();
            packs.reload();
            List<String> all = new ArrayList<>(others);
            if (ours) {
                all.add("file/" + PACK);
            }
            packs.setSelected(all);
            QaContext.equal(packs.getSelectedIds().contains("file/" + PACK), ours, "the pack " + PACK + " is in use");
        });
        DistantFogHalfTests.reload(q);
    }

    private static String read(QaContext q, String name) {
        try (InputStream in = q.mc.getResourceManager().open(WildycraftMod.id("shaders/core/" + name))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path file(Path folder, String name) {
        return folder.resolve("assets/" + WildycraftMod.MOD_ID + "/shaders/core/" + name);
    }

    private static void write(Path folder, String name, String text) throws IOException {
        Files.createDirectories(file(folder, name).getParent());
        Files.writeString(folder.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":15,\"description\":\"For a test\"}}");
        Files.writeString(file(folder, name), text);
    }
}
*///?}
