package me.philippheuer.projectcfg.util

import org.gradle.api.Project
import org.gradle.api.logging.LogLevel
import org.gradle.api.tasks.SourceSet
import org.gradle.api.tasks.SourceSetContainer
import java.io.File

class PluginHelper {
    companion object {

        /**
         * managed file
         */
        fun createOrUpdatePropertyFile(
            project: Project,
            defaultPropertyFile: File,
            properties: Map<String, String>,
            managed: Boolean = false,
        ) {
            PluginLogger.log(LogLevel.INFO, "managing config file ${defaultPropertyFile.relativeTo(project.rootDir)}")

            // write config
            val content = StringBuilder()
            if (managed) {
                content.append("# DO NOT EDIT! This file contains defaults and is managed automatically by the project configuration gradle plugin.\n")
            }

            properties.forEach {
                content.append("${it.key}=${it.value}\n")
            }
            defaultPropertyFile.parentFile.mkdirs()
            defaultPropertyFile.writeText(content.toString())
        }

        // read on every call (not cached in a static) so the configuration cache records them as build inputs
        fun isIDEA(): Boolean {
            return System.getProperty("idea.fatal.error.notification") != null
        }

        fun isCI(): Boolean {
            return "true".equals(System.getenv("CI"), true)
        }

        /**
         * adds the directory as source to the main sourceSet resources
         *
         * @param project project
         * @param directory directory
         */
        fun addResourcesSource(project: Project, directory: String) {
            val sourceSets = project.extensions.getByType(SourceSetContainer::class.java)
            sourceSets.named(SourceSet.MAIN_SOURCE_SET_NAME).configure {
                it.resources.srcDir(directory)
            }
        }
    }
}