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
            for (String shader : SHADERS) {
                for (String kind : List.of(".fsh", ".json")) {
                    String text = q.client(() -> read(q, shader + kind));
                    QaContext.check(kind.equals(".fsh") || text.contains(LAYOUT), shader + kind + " no longer has " + LAYOUT);
                    write(folder, shader + kind, kind.equals(".fsh") ? text + "\nbroken\n" : text.replace(LAYOUT, OLD_LAYOUT));
                    String what = (kind.equals(".fsh") ? "a broken " : "an old ") + shader;
                    expectProblem(q, () -> select(q, selected, true));
                    check(q, what, false);
                    Files.delete(file(folder, shader + kind));
                    select(q, selected, false);
                    check(q, what + " that is gone", true);
                }
            }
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

    private static void check(QaContext q, String what, boolean drawn) {
        q.client(() -> {
            Object pass = DistantFog.INSTANCE.pass();
            boolean both = QaReflect.get(pass, "shader") != null && QaReflect.get(pass, "halfShader") != null;
            QaContext.equal(both, drawn, "both shaders with " + what);
            QaContext.equal(DistantFog.INSTANCE.isDrawn(), drawn, "the fog is drawn with " + what);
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
