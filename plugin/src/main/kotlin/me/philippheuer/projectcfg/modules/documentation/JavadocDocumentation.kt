package me.philippheuer.projectcfg.modules.documentation

import io.freefair.gradle.plugins.lombok.tasks.Delombok
import me.philippheuer.projectcfg.ProjectConfigurationExtension
import me.philippheuer.projectcfg.domain.IProjectContext
import me.philippheuer.projectcfg.domain.PluginModule
import me.philippheuer.projectcfg.domain.ProjectLanguage
import me.philippheuer.projectcfg.domain.ProjectType
import me.philippheuer.projectcfg.util.DependencyUtils
import me.philippheuer.projectcfg.util.JavadocIOUtils
import me.philippheuer.projectcfg.util.PluginLogger
import me.philippheuer.projectcfg.util.isRootProject
import me.philippheuer.projectcfg.util.isRootProjectWithSubprojects
import me.philippheuer.projectcfg.util.isRootProjectWithoutSubprojectsOrSubproject
import org.gradle.api.Action
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.logging.LogLevel
import org.gradle.api.plugins.JavaBasePlugin
import org.gradle.api.plugins.JavaPlugin
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.external.javadoc.StandardJavadocDocletOptions

/**
 * Javadoc Module
 *
 * @param ctx plugin context
 * @constructor Creates a new instance of this module
 */
class JavadocDocumentation constructor(override var ctx: IProjectContext) : PluginModule {
    override fun check(): Boolean {
        return ctx.isProjectLanguage(ProjectLanguage.JAVA) && ctx.isProjectType(ProjectType.LIBRARY)
    }

    override fun run() {
        // javadoc task
        if (ctx.project.isRootProjectWithoutSubprojectsOrSubproject()) {
            configureJavadocTask(ctx.project, ctx.config)
        }

        // javadoc aggregate task
        if (ctx.project.isRootProjectWithSubprojects()) {
            configureJavadocAggregateTask(ctx.project, ctx.config)
        }
    }

    companion object {
        fun configureJavadocTask(project: Project, config: ProjectConfigurationExtension) {
            project.run {
                tasks.withType(Javadoc::class.java).configureEach {
                    val javadocOptions = it.options as StandardJavadocDocletOptions

                    // options
                    configureJavadocOptions(project, it, config)

                    // javadoc auto-linking via javadoc.io
                    if (config.javadocAutoLinking.get()) {
                        DependencyUtils.getDependencies(it.project, listOf("implementation", "api", "default")).forEach { dep ->
                            if (dep.version != null) {
                                JavadocIOUtils.getLinkForDependency(project, dep.group, dep.name, dep.version)?.let { link ->
                                    PluginLogger.log(LogLevel.DEBUG,"append [tasks.javadoc.options.links] element [${link}]")
                                    javadocOptions.links?.add(link)
                                }
                            }
                        }
                    }

                    // groups
                    config.javadocGroups.get().run {
                        if (isNotEmpty()) {
                            values.distinct().forEach { groupName ->
                                PluginLogger.log(LogLevel.DEBUG, "set [tasks.javadoc.group.{$groupName}] to [${filter { e -> e.value == groupName }.map { e -> e.key}}]")
                                javadocOptions.group(groupName, filter { e -> e.value == groupName }.map { e -> e.key})
                            }
                        }
                    }

                    // custom templates
                    if (config.javadocOverviewTemplate.isPresent) {
                        it.options.overview = file(config.javadocOverviewTemplate.get()).absolutePath
                        PluginLogger.log(LogLevel.INFO, "set [tasks.${it.name}.options.overview] to [${it.options.overview}]")
                    }

                    // others
                    clearOutputFirst(it)
                    jdk11ElementListBackwardsCompat(it, project)
                    lombokSource(it, project)
                }
            }
        }

        fun lombokSource(javadocTask: Javadoc, project: Project) {
            if (!project.tasks.names.contains("delombok")) {
                return
            }

            val delombok = project.tasks.named("delombok", Delombok::class.java)

            javadocTask.dependsOn(delombok)
            javadocTask.setSource(delombok.get().target)
        }

        private fun jdk11ElementListBackwardsCompat(it: Javadoc, project: Project) {
            if (JavaVersion.current() >= JavaVersion.VERSION_11) {
                it.doLast(object : Action<Task> {
                    // this can not be a lambda! see https://docs.gradle.org/7.3.1/userguide/validation_problems.html#implementation_unknown
                    override fun execute(t: Task) {
                        // no Project access at execution time (configuration cache)
                        val destinationDir = (t as Javadoc).destinationDir ?: return
                        val elementList = destinationDir.resolve("element-list")
                        if (elementList.exists()) {
                            elementList.copyTo(destinationDir.resolve("package-list"), overwrite = true)
                        }
                    }
                })
            }
        }

        private fun clearOutputFirst(it: Javadoc) {
            it.doFirst(object : Action<Task> {
                // this can not be a lambda! see https://docs.gradle.org/7.3.1/userguide/validation_problems.html#implementation_unknown
                override fun execute(t: Task) {
                    val destinationDir = (t as Javadoc).destinationDir
                    if (destinationDir?.exists() == true) {
                        destinationDir.deleteRecursively()
                    }
                }
            })
        }

        fun configureJavadocOptions(project: Project, javadocTask: Javadoc, config: ProjectConfigurationExtension) {
            val javadocOptions = javadocTask.options as StandardJavadocDocletOptions

            javadocOptions.encoding = "UTF-8"
            javadocOptions.docEncoding = "UTF-8"
            javadocOptions.charSet = "UTF-8"
            PluginLogger.log(LogLevel.INFO, "set [tasks.${javadocTask.name}.options.encoding] to [${javadocTask.options.encoding}]")

            javadocTask.options.locale(config.javadocLocale.get())
            PluginLogger.log(LogLevel.INFO, "set [tasks.${javadocTask.name}.options.locale] to [${config.javadocLocale.get()}]")

            // Javadoc title
            var title = "${project.rootProject.name} (v${project.version}) - ${project.name}"
            if (config.javadocTitle.isPresent) {
                title = config.javadocTitle.get()
            }
            javadocOptions.windowTitle = title
            PluginLogger.log(LogLevel.INFO, "set [tasks.${javadocTask.name}.options.windowTitle] to [$title]")

            javadocOptions.docTitle = title
            PluginLogger.log(LogLevel.INFO, "set [tasks.${javadocTask.name}.options.docTitle] to [$title]")

            // Disable timestamps for reproducibility
            javadocOptions.noTimestamp(true)

            // Additional Javadoc tags
            javadocOptions.tags = listOf(
                "apiNote:a:API Note:",
                "implSpec:a:Implementation Requirements:",
                "implNote:a:Implementation Note:"
            )

            // lint
            config.javadocLint.get().forEach { lint ->
                javadocOptions.addBooleanOption("Xdoclint:$lint", true)
            }
            PluginLogger.log(LogLevel.INFO, "set [tasks.javadoc.options.doclint] to [${config.javadocLint.get().joinToString(",")}]")

            // links
            if (config.javadocLinks.get().isNotEmpty()) {
                PluginLogger.log(LogLevel.INFO, "set [tasks.javadoc.options.links] to [${config.javadocLinks.get()}]")
                javadocOptions.links(*config.javadocLinks.get().toTypedArray())
            }

            // html5 for jdk9+
            if (JavaVersion.current().isJava9Compatible) {
                PluginLogger.log(LogLevel.INFO, "set [tasks.javadoc.options.html5] to [true]")
                javadocOptions.addBooleanOption("html5", true)
            }

            // customizations
            config.javadocCustomize.invoke(javadocOptions)
        }

        /**
         * configures a javadoc aggregation task, must be applied on the root project
         */
        fun configureJavadocAggregateTask(project: Project, config: ProjectConfigurationExtension) {
            if (ProjectType.LIBRARY == config.type.get() && project.subprojects.isNotEmpty()) {
                val subprojects = project.subprojects.toList()

                project.tasks.register("aggregateJavadoc", Javadoc::class.java) { aj ->
                    aj.enabled = JavaVersion.current().isJava9Compatible
                    aj.group = JavaBasePlugin.DOCUMENTATION_GROUP
                    aj.description = "Generates aggregated Javadocs for all subprojects"
                    aj.destinationDir = project.file("${project.rootDir}/build/javadoc-aggregate")

                    // sources
                    val javadocTasks = mutableListOf<Javadoc>()
                    subprojects.forEach { sp ->
                        sp.plugins.withType(JavaPlugin::class.java) {
                            val main = sp.extensions.getByType(JavaPluginExtension::class.java).sourceSets.getByName("main")
                            val javadoc = sp.tasks.named(main.javadocTaskName, Javadoc::class.java).get()

                            val classesTask = sp.tasks.findByName(JavaPlugin.CLASSES_TASK_NAME)
                            if (classesTask == null) {
                                PluginLogger.log(LogLevel.INFO, "subproject [${sp.name}] does not have a classes task, skipping javadoc aggregation for this subproject")
                                return@withType
                            }
                            aj.dependsOn(classesTask)
                            javadocTasks.add(javadoc)
                        }
                    }
                    aj.source(javadocTasks.map { it.source })
                    aj.classpath = project.files(javadocTasks.map { it.classpath })

                    // options
                    configureJavadocOptions(project, aj, config)
                    val javadocOptions = aj.options as StandardJavadocDocletOptions

                    // custom templates
                    if (config.javadocOverviewAggregateTemplate.isPresent) {
                        aj.options.overview = project.file(config.javadocOverviewAggregateTemplate.get()).absolutePath
                        PluginLogger.log(LogLevel.INFO, "set [tasks.${aj.name}.options.overview] to [${aj.options.overview}]")
                    }

                    // merge options
                    subprojects.forEach { sp ->
                        sp.tasks.withType(Javadoc::class.java).configureEach { spj ->
                            // combine links
                            (spj.options as StandardJavadocDocletOptions).links?.forEach {
                                if (javadocOptions.links!!.contains(it)) {
                                    javadocOptions.links!!.add(it)
                                }
                            }

                            // combine offline links
                            (spj.options as StandardJavadocDocletOptions).linksOffline?.forEach {
                                if (javadocOptions.linksOffline!!.contains(it)) {
                                    javadocOptions.linksOffline!!.add(it)
                                }
                            }

                            // combine jflags
                            (spj.options as StandardJavadocDocletOptions).jFlags?.forEach {
                                if (javadocOptions.jFlags!!.contains(it)) {
                                    javadocOptions.jFlags!!.add(it)
                                }
                            }
                        }
                    }

                    // customizations
                    config.javadocAggregateCustomize.invoke(javadocOptions)

                    // others
                    clearOutputFirst(aj)
                    jdk11ElementListBackwardsCompat(aj, project)
                }
            }
        }
    }
}
