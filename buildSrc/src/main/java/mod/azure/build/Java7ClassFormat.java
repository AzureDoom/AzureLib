package mod.azure.build;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class Java7ClassFormat {

    private static final int JAVA_7 = 51;

    private static final int JAVA_8 = 52;

    private Java7ClassFormat() {}

    public static void convert(File directory) {
        List<String> problems = new ArrayList<>();

        try {
            convert(directory, problems);
        } catch (IOException e) {
            throw new IllegalStateException("Could not convert classes in " + directory, e);
        }

        if (!problems.isEmpty()) {
            throw new IllegalStateException(
                "These can't be expressed in Java 7 class files, which Forge 1.6.4's ASM 4.1 requires:\n  "
                    + String.join("\n  ", problems)
            );
        }
    }

    private static void convert(File file, List<String> problems) throws IOException {
        File[] children = file.listFiles();

        if (children != null) {
            for (File child : children) {
                convert(child, problems);
            }
            return;
        }

        if (!file.getName().endsWith(".class")) {
            return;
        }

        byte[] bytes = Files.readAllBytes(file.toPath());
        int version = (bytes[6] & 0xFF) << 8 | bytes[7] & 0xFF;

        if (version > JAVA_8) {
            problems.add(file.getName() + ": class version " + version + ", expected at most " + JAVA_8);
            return;
        }

        new ClassReader(bytes).accept(new Checker(problems), ClassReader.SKIP_FRAMES);

        if (version == JAVA_8) {
            bytes[7] = JAVA_7;
            Files.write(file.toPath(), bytes);
        }
    }

    private static final class Checker extends ClassVisitor {

        private final List<String> problems;

        private String name;

        private boolean isInterface;

        private Checker(List<String> problems) {
            super(Opcodes.ASM9);
            this.problems = problems;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String parent, String[] interfaces) {
            this.name = name;
            this.isInterface = (access & Opcodes.ACC_INTERFACE) != 0;
        }

        @Override
        public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] thrown) {
            String where = name + "#" + method;

            if (isInterface && (access & Opcodes.ACC_ABSTRACT) == 0 && !method.equals("<clinit>")) {
                problems.add(where + ": method body in an interface (default, static or a lambda in a constant)");
            }

            return new MethodVisitor(Opcodes.ASM9) {

                @Override
                public void visitMethodInsn(int opcode, String owner, String target, String d, boolean itf) {
                    if (itf && opcode != Opcodes.INVOKEINTERFACE) {
                        problems.add(where + ": static or super call to interface method " + owner + "#" + target);
                    }
                }

                @Override
                public void visitInvokeDynamicInsn(String target, String d, Handle bootstrap, Object... args) {
                    for (Object arg : args) {
                        if (
                            arg instanceof Handle && ((Handle) arg).isInterface()
                                && ((Handle) arg).getTag() != Opcodes.H_INVOKEINTERFACE
                        ) {
                            problems.add(where + ": reference to static interface method " + arg);
                        }
                    }

                    if (d.contains(")Lnet/minecraft/") || d.contains(")Lcpw/mods/")) {
                        problems.add(where + ": lambda for " + d.substring(d.indexOf(')') + 1) + " can't be reobfuscated");
                    }
                }
            };
        }
    }
}
