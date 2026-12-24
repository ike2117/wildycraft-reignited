package wildycraft.qa;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** The release jar as a file, read without loading any of its classes. */
final class ReleaseJar implements AutoCloseable {
    private final JarFile jar;

    ReleaseJar(Path path) throws IOException {
        jar = new JarFile(path.toFile());
    }

    List<String> names() {
        return jar.stream().filter(entry -> !entry.isDirectory()).map(ZipEntry::getName).sorted().toList();
    }

    boolean has(String name) {
        ZipEntry entry = jar.getEntry(name);
        return entry != null && entry.getSize() > 0;
    }

    byte[] read(String name) throws IOException {
        ZipEntry entry = jar.getEntry(name);
        if (entry == null) {
            throw new IOException("the release jar has no " + name);
        }
        try (InputStream in = jar.getInputStream(entry)) {
            return in.readAllBytes();
        }
    }

    ClassNode node(String classFile) throws IOException {
        ClassNode node = new ClassNode();
        new ClassReader(read(classFile)).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }

    @Override
    public void close() throws IOException {
        jar.close();
    }
}
