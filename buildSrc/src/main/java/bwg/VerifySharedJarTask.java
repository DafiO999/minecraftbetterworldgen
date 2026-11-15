package bwg;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

/**
 * Checks that the mod compiled against this Minecraft version is byte-for-byte the same as the classes in another
 * version's released jar. Identical bytecode means every method and field the mod references has the same signature in
 * both versions, so the released jar can declare support for this version too. (Mixin targets are checked at runtime
 * by scripts/smoke-test.sh.)
 */
public abstract class VerifySharedJarTask extends DefaultTask {
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getClasses();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getReleasedClasses();

    @Input
    public abstract Property<String> getReleasedVersion();

    @OutputFile
    public abstract RegularFileProperty getReport();

    @TaskAction
    public void run() throws IOException {
        Path own = this.getClasses().get().getAsFile().toPath();
        Path released = this.getReleasedClasses().get().getAsFile().toPath();
        TreeSet<String> names = new TreeSet<>(list(own));
        names.addAll(list(released));
        List<String> different = new ArrayList<>();
        for (String name : names) {
            Path a = own.resolve(name);
            Path b = released.resolve(name);
            if (!Files.isRegularFile(a) || !Files.isRegularFile(b) || !Arrays.equals(Files.readAllBytes(a), Files.readAllBytes(b))) {
                different.add(name);
            }
        }
        if (!different.isEmpty()) {
            throw new GradleException("Classes differ from the Minecraft " + this.getReleasedVersion().get()
                + " jar, so that jar cannot claim this version. Release a separate jar or remove the difference:\n  "
                + String.join("\n  ", different));
        }
        Files.writeString(this.getReport().get().getAsFile().toPath(),
            names.size() + " classes identical to the Minecraft " + this.getReleasedVersion().get() + " jar\n");
    }

    private static List<String> list(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).map(file -> root.relativize(file).toString()).toList();
        }
    }
}
