package me.philippheuer.projectcfg.modules.features

import me.philippheuer.projectcfg.ProjectConfigurationExtension
import me.philippheuer.projectcfg.domain.IProjectContext
import me.philippheuer.projectcfg.domain.PluginModule
import me.philippheuer.projectcfg.domain.ProjectType
import me.philippheuer.projectcfg.util.PluginLogger
import me.philippheuer.projectcfg.util.applyPlugin
import me.philippheuer.projectcfg.util.isRootProjectWithoutSubprojectsOrSubproject
import org.gradle.api.Project
import org.gradle.api.logging.LogLevel
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPom
import org.gradle.api.publish.maven.MavenPublication

class PublishFeature(override var ctx: IProjectContext) : PluginModule {
    override fun check(): Boolean {
        return ctx.project.isRootProjectWithoutSubprojectsOrSubproject() && ctx.isProjectType(ProjectType.LIBRARY)
    }

    override fun run() {
        configurePublish(ctx.project, ctx.config)
    }

    companion object {
        private fun configurePom(project: Project, config: ProjectConfigurationExtension, pom: MavenPom) {
            pom.name.set(config.artifactDisplayName.getOrElse(project.displayName))
            pom.description.set(config.artifactDescription.getOrElse(""))

            val licenses = config.artifactLicenses.get()
            if (licenses.isNotEmpty()) {
                PluginLogger.log(LogLevel.INFO, "pom licenses for ${project.name}: ${licenses.joinToString { it.spdxId }}")
                pom.licenses { spec ->
                    licenses.forEach { license ->
                        spec.license { l ->
                            l.name.set(license.licenseName)
                            l.url.set(license.url)
                        }
                    }
                }
            }

            // customize pom
            config.pom.invoke(pom)
        }

        fun configurePublish(project: Project, config: ProjectConfigurationExtension) {
            // plugin
            project.applyPlugin("maven-publish")

            // create publication
            project.extensions.configure(PublishingExtension::class.java) { publish ->
                if (publish.publications.isEmpty()) {
                    publish.publications.create("main", MavenPublication::class.java) { pub ->
                        if (project.pluginManager.hasPlugin("java-platform")) {
                            pub.from(project.components.getByName("javaPlatform")) // BOM
                        } else if (project.pluginManager.hasPlugin("version-catalog")) {
                            pub.from(project.components.getByName("versionCatalog")) // Gradle Version Catalog
                        } else {
                            pub.from(project.components.getByName("java"))
                        }

                        pub.groupId = config.artifactGroupId.get()
                        pub.artifactId = config.artifactId.get()
                        pub.version = config.artifactVersion.get()
                        pub.pom { pom ->
                            if (project.pluginManager.hasPlugin("java-platform")) {
                                pom.packaging = "pom"
                            }

                            configurePom(project, config, pom)
                        }

                        PluginLogger.log(LogLevel.INFO, "configured artifact: ${pub.groupId}:${pub.artifactId}:${pub.version}")
                    }
                }

                // kotlin multiplatform support
                if (project.pluginManager.hasPlugin("org.jetbrains.kotlin.multiplatform")) {
                    val multiplatformPublications = mapOf(
                        "kotlinMultiplatform" to "",
                        "jvm" to "-jvm",
                        "js" to "-js",
                        "wasmJs" to "-wasm",
                        "iosArm64" to "-ios-arm64",
                        "iosSimulatorArm64" to "-ios-sim",
                        "macosArm64" to "-macos-arm64",
                        "macosX64" to "-macos-x64",
                        "linuxX64" to "-linux-x64",
                        "mingwX64" to "-mingw-x64"
                    )

                    multiplatformPublications.forEach { (pubName, suffix) ->
                        publish.publications.findByName(pubName) ?: return@forEach

                        val pub = publish.publications.findByName(pubName) as? MavenPublication ?: run {
                            PluginLogger.log(LogLevel.WARN, "Publication '$pubName' exists but is not a MavenPublication, skipping.")
                            return@forEach
                        }

                        pub.groupId = config.artifactGroupId.get()
                        pub.artifactId = config.artifactId.get() + suffix
                        pub.version = config.artifactVersion.get()
                        pub.pom { pom ->
                            configurePom(project, config, pom)
                        }

                        PluginLogger.log(LogLevel.INFO, "configured kotlin-multiplatform artifact for ${pubName}: ${pub.groupId}:${pub.artifactId}:${pub.version}")
                    }
                }
            }
        }
    }
}