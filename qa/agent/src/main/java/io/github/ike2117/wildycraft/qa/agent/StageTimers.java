package io.github.ike2117.wildycraft.qa.agent;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.Map;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Times the stages of chunk generation and every feature, for qa/chunkgen.py. The methods that do a stage's work have the same
 * names in all versions. The few calls to the clock per chunk take less than a thousandth of what a chunk does.
 */
final class StageTimers implements ClassFileTransformer {
    /** Stands for the object itself instead of a stage. */
    private static final String THIS = "this";
    private static final String LEVELGEN = "net/minecraft/world/level/levelgen/";
    private static final String CHUNK = "net/minecraft/world/level/chunk/";
    private static final String SERVER = "net/minecraft/server/level/";
    /** The stage of each method, by class and then by the start of its name and parameters. */
    private static final Map<String, Map<String, String>> STAGES = Map.of(
            CHUNK + "ChunkGenerator", Map.of(
                    "createStructures(", "structures", "createReferences(", "structures", "applyBiomeDecoration(", "features"),
            LEVELGEN + "NoiseBasedChunkGenerator", Map.of(
                    "doCreateBiomes(", "biomes", "doFill(", "noise", "buildSurface(L" + SERVER + "WorldGenRegion;", "surface",
                    "applyCarvers(", "carvers", "spawnOriginalMobs(", "mobs"),
            LEVELGEN + "placement/PlacedFeature", Map.of("placeWithBiomeCheck(", THIS),
            SERVER + "ThreadedLevelLightEngine", Map.of("runUpdate(", "light"),
            SERVER + "ChunkMap", Map.of("save(L" + CHUNK + "ChunkAccess;", "save"),
            CHUNK + "storage/SerializableChunkData", Map.of("write(", "write"));

    private final Instrumentation inst;

    StageTimers(Instrumentation inst) {
        this.inst = inst;
    }

    @Override
    public byte[] transform(Module module, ClassLoader loader, String name, Class<?> redefined, ProtectionDomain domain, byte[] bytes) {
        Map<String, String> stages = name == null || redefined != null ? null : STAGES.get(name);
        if (stages == null) {
            return null;
        }
        try {
            QaAgent.readBridge(inst, module);
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] timed = {0};
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                    MethodVisitor mv = super.visitMethod(access, method, desc, signature, exceptions);
                    String stage = (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) != 0 ? null : stage(stages, method + desc);
                    if (stage == null) {
                        return mv;
                    }
                    timed[0]++;
                    return new Timer(mv, stage);
                }
            }, 0);
            if (timed[0] != stages.size()) {
                throw new IllegalStateException("found " + timed[0] + " of the methods " + stages.keySet());
            }
            return writer.toByteArray();
        } catch (Throwable t) {
            return QaAgent.fail(name, t);
        }
    }

    private static String stage(Map<String, String> stages, String method) {
        for (Map.Entry<String, String> entry : stages.entrySet()) {
            if (method.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** An exception ends the measurement with the server, so only returns stop the clock. */
    private static final class Timer extends MethodVisitor {
        private final String stage;

        Timer(MethodVisitor target, String stage) {
            super(Opcodes.ASM9, target);
            this.stage = stage;
        }

        @Override
        public void visitCode() {
            super.visitCode();
            if (stage.equals(THIS)) {
                mv.visitVarInsn(Opcodes.ALOAD, 0);
            } else {
                mv.visitLdcInsn(stage);
            }
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, QaAgent.BRIDGE, "enter", "(Ljava/lang/Object;)V", false);
        }

        @Override
        public void visitInsn(int opcode) {
            if (opcode >= Opcodes.IRETURN && opcode <= Opcodes.RETURN) {
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, QaAgent.BRIDGE, "exit", "()V", false);
            }
            super.visitInsn(opcode);
        }
    }
}
