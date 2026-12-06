package me.philippheuer.projectcfg.modules.report

import me.philippheuer.projectcfg.domain.IProjectContext
import me.philippheuer.projectcfg.domain.PluginModule
import me.philippheuer.projectcfg.domain.ProjectType
import org.cyclonedx.Version
import org.cyclonedx.model.Component
import org.cyclonedx.gradle.BaseCyclonedxTask
import org.cyclonedx.gradle.CyclonedxDirectTask

/**
 * Applies the CycloneDX plugin to the root project and configures the SBOM tasks.
 * <p>
 * Applying the plugin to the root project registers `cyclonedxBom` (aggregate) on the root project and `cyclonedxDirectBom`
 * on the root project and all subprojects, so the tasks can exist in projects that don't have the plugin applied themselves.
 */
class CycloneDXSBOM(override var ctx: IProjectContext) : PluginModule {
    companion object {
        const val PLUGIN_ID = "org.cyclonedx.bom"
        val SBOM_TASKS = setOf("cyclonedxBom", "cyclonedxDirectBom")
    }

    override fun init() {
        // applied early (not in run / afterEvaluate), so the tasks exist when the build script configures them; no-op if already applied
        ctx.project.rootProject.pluginManager.apply(PLUGIN_ID)
    }

    override fun check(): Boolean {
        return true
    }

    override fun run() {
        // shared by cyclonedxDirectBom and cyclonedxBom (aggregate), values are not inherited between the tasks
        ctx.project.tasks.withType(BaseCyclonedxTask::class.java).configureEach {
            if (ctx.isProjectType(ProjectType.LIBRARY)) {
                it.projectType.set(Component.Type.LIBRARY)
            } else {
                it.projectType.set(Component.Type.APPLICATION)
            }

            // the plugin default is still 1.6
            it.schemaVersion.set(Version.VERSION_17)
            it.includeLicenseText.set(true)
            it.includeBomSerialNumber.set(false)
            it.includeBuildSystem.set(false)
        }

        ctx.project.tasks.withType(CyclonedxDirectTask::class.java).configureEach {
            it.includeConfigs.set(listOf("runtimeClasspath", "compileClasspath"))
            it.skipConfigs.set(listOf("testCompileClasspath", ".*test.*", ".*Test.*"))
        }
    }
}
