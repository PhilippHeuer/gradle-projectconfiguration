package me.philippheuer.projectcfg.util

import me.philippheuer.projectcfg.domain.IProjectLicense
import me.philippheuer.projectcfg.domain.ProjectLicense
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import java.io.File

/**
 * Detects the project license from the heading of a LICENSE file.
 *
 * Only licenses whose text unambiguously identifies a single SPDX id are detected.
 * GPL-family licenses are not detected, because the LICENSE file can't tell `-only` from `-or-later`.
 */
object LicenseDetector {
    private val FILE_NAMES = listOf("LICENSE", "LICENSE.md", "LICENSE.txt")

    // number of non-blank lines to inspect, Apache-2.0 spreads its title over two lines
    private const val HEAD_LINES = 3

    private val RULES: List<Pair<String, IProjectLicense>> = listOf(
        "mit license" to ProjectLicense.MIT,
        "the mit license" to ProjectLicense.MIT,
        "apache license version 2.0" to ProjectLicense.APACHE_2_0,
        "bsd 2-clause license" to ProjectLicense.BSD_2_CLAUSE,
        "bsd 3-clause license" to ProjectLicense.BSD_3_CLAUSE,
        "eclipse public license - v 2.0" to ProjectLicense.EPL_2_0,
        "mozilla public license version 2.0" to ProjectLicense.MPL_2_0,
        "this is free and unencumbered software released into the public domain" to ProjectLicense.UNLICENSE,
    )

    /**
     * Lazily detects the license of the first LICENSE file found in [dirs] (in order).
     *
     * Files are read through [ProviderFactory.fileContents], so the configuration cache tracks every candidate
     * (including missing ones) as a build configuration input and invalidates when a LICENSE file changes.
     *
     * @return a provider with the detected license, or an empty list if no file is found or recognized
     */
    fun detect(providers: ProviderFactory, objects: ObjectFactory, vararg dirs: File): Provider<List<IProjectLicense>> {
        val candidates = dirs.distinct().flatMap { dir ->
            FILE_NAMES.map { name -> providers.fileContents(objects.fileProperty().fileValue(File(dir, name))).asText }
        }

        return candidates
            .reduce { first, next -> first.orElse(next) }
            .map { text -> listOfNotNull(detectFromText(text)) }
            .orElse(emptyList())
    }

    /**
     * Returns the license matching the heading of the given license text, or null if not recognized.
     */
    fun detectFromText(text: String): IProjectLicense? {
        val head = text.lineSequence()
            .map { it.trim().trimStart('#').trim() } // markdown headings
            .filter { it.isNotEmpty() }
            .take(HEAD_LINES)
            .joinToString(" ")
            .replace(Regex("\\s+"), " ")
            .lowercase()

        return RULES.firstOrNull { (prefix, _) -> head.startsWith(prefix) }?.second
    }
}
