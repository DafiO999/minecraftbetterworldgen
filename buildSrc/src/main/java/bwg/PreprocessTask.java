package bwg;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

/** Copies a source directory, resolving {@code //#if MC ...} and {@code //#if LOADER ...} blocks for one build target. */
@CacheableTask
public abstract class PreprocessTask extends DefaultTask {
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSource();

    @OutputDirectory
    public abstract DirectoryProperty getOutput();

    @Input
    public abstract Property<String> getMinecraftVersion();

    @Input
    public abstract Property<String> getLoader();

    @TaskAction
    public void run() throws IOException {
        Path source = this.getSource().get().getAsFile().toPath();
        Path output = this.getOutput().get().getAsFile().toPath();
        deleteRecursively(output);
        transform(source, output, new Preprocessor(this.getMinecraftVersion().get(), this.getLoader().get()));
    }

    static void transform(Path source, Path output, Preprocessor preprocessor) throws IOException {
        try (Stream<Path> files = Files.walk(source)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                Path target = output.resolve(source.relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else if (file.toString().endsWith(".java")) {
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    String processed = preprocessor.process(text, source.relativize(file).toString());
                    if (!source.equals(output) || !processed.equals(text)) {
                        Files.createDirectories(target.getParent());
                        Files.writeString(target, processed, StandardCharsets.UTF_8);
                    }
                } else if (!source.equals(output) && file.toString().endsWith(".json")) {
                    String text = Files.readString(file, StandardCharsets.UTF_8);
                    Files.createDirectories(target.getParent());
                    Files.writeString(target, preprocessor.processStripped(text, source.relativize(file).toString()), StandardCharsets.UTF_8);
                } else if (!source.equals(output)) {
                    Files.createDirectories(target.getParent());
                    Files.copy(file, target);
                }
            }
        }
    }

    static void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) return;
        try (Stream<Path> files = Files.walk(path)) {
            files.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(file -> {
                try {
                    Files.delete(file);
                } catch (IOException exception) {
                    throw new UncheckedIOException(exception);
                }
            });
        }
    }
}
