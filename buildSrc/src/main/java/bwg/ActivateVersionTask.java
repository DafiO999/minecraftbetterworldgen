package bwg;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/**
 * Rewrites the shared sources in place so that the branches for one Minecraft version and loader are the uncommented ones.
 * This only affects what the IDE shows; every build preprocesses a fresh copy for its own version.
 */
@DisableCachingByDefault(because = "Edits the source tree in place")
public abstract class ActivateVersionTask extends DefaultTask {
    @Internal
    public abstract ConfigurableFileCollection getSourceDirectories();

    @Input
    public abstract Property<String> getMinecraftVersion();

    @Input
    public abstract Property<String> getLoader();

    @TaskAction
    public void run() throws IOException {
        Preprocessor preprocessor = new Preprocessor(this.getMinecraftVersion().get(), this.getLoader().get());
        for (var directory : this.getSourceDirectories().getFiles()) {
            Path path = directory.toPath();
            if (Files.isDirectory(path)) PreprocessTask.transform(path, path, preprocessor);
        }
        this.getLogger().lifecycle("Shared sources now show Minecraft {} on {}", this.getMinecraftVersion().get(), this.getLoader().get());
    }
}
