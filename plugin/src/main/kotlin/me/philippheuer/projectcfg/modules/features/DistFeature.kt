package me.philippheuer.projectcfg.modules.features

import me.philippheuer.projectcfg.domain.IProjectContext
import me.philippheuer.projectcfg.domain.PluginModule
import me.philippheuer.projectcfg.modules.report.CycloneDXSBOM
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.tasks.TaskCollection
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Registers a `dist` lifecycle task on the root project, intended as the single entry point for CI.
 * <p>
 * It runs, across all projects:
 * - `assemble`
 * - the CycloneDX SBOM tasks (`cyclonedxBom`, `cyclonedxDirectBom`)
 * - finally the publication bundle of the root project (`createProjectPublicationBundle` for multi-module builds, `createPublicationBundle` for single-module builds), if present
 */
class DistFeature(override var ctx: IProjectContext) : PluginModule {
    override fun check(): Boolean {
        return true
    }

    override fun run() {
        registerDistTask(ctx.project.rootProject)
    }

    companion object {
        const val DIST_TASK = "dist"

        val BUNDLE_TASKS = setOf(PublicationBundleFeature.PROJECT_BUNDLE_TASK, PublicationBundleFeature.MODULE_BUNDLE_TASK)

        fun registerDistTask(rootProject: Project) {
            if (rootProject.tasks.findByName(DIST_TASK) != null) {
                return
            }

            // live collections, subprojects might not be evaluated yet
            val buildTasks: List<TaskCollection<Task>> = rootProject.allprojects.map { p ->
                p.tasks.matching { it.name == LifecycleBasePlugin.ASSEMBLE_TASK_NAME || it.name in CycloneDXSBOM.SBOM_TASKS }
            }
            val bundleTasks = rootProject.tasks.matching { it.name in BUNDLE_TASKS }

            // the bundle runs last
            bundleTasks.configureEach { it.mustRunAfter(buildTasks) }

            rootProject.tasks.register(DIST_TASK) { task ->
                task.group = LifecycleBasePlugin.BUILD_GROUP
                task.description = "Assembles all projects, generates the SBOMs and creates the publication bundle."
                task.dependsOn(buildTasks)
                task.dependsOn(bundleTasks)
            }
        }
    }
}
