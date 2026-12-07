package net.edu.cinercia.plugin;

import net.edu.cinercia.plugin.task.TransformClassesTask;
import net.edu.cinercia.plugin.task.ValidateImplsTask;
import net.edu.cinercia.plugin.util.PluginMessages;
import net.edu.cinercia.plugin.util.PluginProperties;
import org.gradle.api.Project;
import org.gradle.api.Plugin;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;

import java.io.File;

public class CinerciaPlugin implements Plugin<Project> {

    @Override
    public void apply(Project project) {
        project.getPlugins().withId("java", unused -> {
            addAnnotationsDependency(project);

            String platform = project.getName();
            if (!PluginProperties.PLATFORMS.contains(platform)) {
                return;
            }

            project.getExtensions().getByType(SourceSetContainer.class)
                    .configureEach(set -> register(project, set, platform));
        });
    }

    // javac writes to build/untransformed/wathever and the transform writes the final build/classes
    private static void register(Project project, SourceSet set, String platform) {
        Provider<Directory> raw = project.getLayout().getBuildDirectory().dir("untransformed/" + set.getName());
        TaskProvider<JavaCompile> compile = project.getTasks().named(set.getCompileJavaTaskName(), JavaCompile.class);
        compile.configure(task -> task.getDestinationDirectory().set(raw));
        Provider<Directory> compiled = compile.flatMap(JavaCompile::getDestinationDirectory);

        TaskProvider<ValidateImplsTask> validate = project.getTasks().register(
                set.getTaskName("cinerciaValidate", ""), ValidateImplsTask.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks the platform Impl classes of " + set.getName());
                    task.getSourceDir().set(compiled);
                    task.getPlatform().set(platform);
                    task.getOutputs().upToDateWhen(t -> true);
                });

        TaskProvider<TransformClassesTask> transform = project.getTasks().register(
                set.getTaskName("cinerciaTransform", ""), TransformClassesTask.class, task -> {
                    task.setGroup("build");
                    task.setDescription("Transforms the Cinercia annotations in " + set.getName());
                    task.getSourceDir().set(compiled);
                    task.getOutputDir().set(set.getJava().getDestinationDirectory());
                    task.getPlatform().set(platform);
                });

        ((ConfigurableFileCollection) set.getOutput().getClassesDirs()).builtBy(transform);
        project.getTasks().named(set.getClassesTaskName())
                .configure(task -> task.dependsOn(validate, transform));
    }

    private static void addAnnotationsDependency(Project project) {
        File self;
        try {
            self = new File(CinerciaPlugin.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (Exception e) {
            project.getLogger().warn(PluginMessages.PREFIX + "Could not find the plugin jar: {}", String.valueOf(e));
            return;
        }

        Configuration annotations = project.getConfigurations().create("cinerciaPlugin", config -> {
            config.setCanBeConsumed(false);
            config.defaultDependencies(deps -> deps.add(project.getDependencies().create(project.files(self))));
        });

        project.getExtensions().getByType(SourceSetContainer.class).configureEach(set ->
                project.getConfigurations().getByName(set.getCompileOnlyConfigurationName())
                        .extendsFrom(annotations));
    }
}